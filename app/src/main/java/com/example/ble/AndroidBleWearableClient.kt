package com.example.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import com.example.ble.protocol.BleFragmentReassembler
import com.example.ble.protocol.BlePacketStats
import com.example.ble.protocol.BleProtocolV2Decoder
import com.example.ble.protocol.BleTelemetry
import com.example.ble.protocol.FallEventType
import com.example.ble.protocol.FallState
import com.example.domain.model.BleConnectionState
import com.example.domain.model.BleDiscoveredDevice
import com.example.domain.model.BleErrorReason
import com.example.domain.model.BleScanState
import com.example.domain.model.EmergencyEventType
import java.util.UUID
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

/**
 * Real Android Bluetooth LE client for the ESP32-C3 fall detection wearable.
 *
 * Responsibilities:
 * - Scans for `FallDetector_ESP32C3` by Service UUID and/or device name.
 * - Connects via [BluetoothGatt], requests MTU 247 (with graceful fallback to MTU 23),
 *   discovers GATT services, validates the expected service & characteristic UUIDs,
 *   and subscribes to notifications via both `setCharacteristicNotification()` and CCCD.
 * - Reassembles fragmented BLE frames and decodes 67-byte Protocol V2 payloads off the main thread.
 * - Throttles UI state publication (~10 Hz) while flushing immediately on FSM state/event transitions.
 */
class AndroidBleWearableClient(
    context: Context,
    private val decoder: BleProtocolV2Decoder = BleProtocolV2Decoder(),
    private val reassembler: BleFragmentReassembler = BleFragmentReassembler(),
    private val nowMs: () -> Long = System::currentTimeMillis
) : BleWearableClient {

    private val appContext: Context = context.applicationContext

    private val bleDispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "FallSOS-BLE-Worker").apply { isDaemon = true }
    }.asCoroutineDispatcher()

    private val scope = CoroutineScope(SupervisorJob() + bleDispatcher)

    private val _connectionState =
        MutableStateFlow<BleConnectionState>(BleConnectionState.Disconnected)
    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _scanState = MutableStateFlow<BleScanState>(BleScanState.Idle)
    override val scanState: StateFlow<BleScanState> = _scanState.asStateFlow()

    private val _discoveredDevice = MutableStateFlow<BleDiscoveredDevice?>(null)
    override val discoveredDevice: StateFlow<BleDiscoveredDevice?> = _discoveredDevice.asStateFlow()

    private val _latestTelemetry = MutableStateFlow<BleTelemetry?>(null)
    override val latestTelemetry: StateFlow<BleTelemetry?> = _latestTelemetry.asStateFlow()

    private val _packetStats = MutableStateFlow(BlePacketStats())
    override val packetStats: StateFlow<BlePacketStats> = _packetStats.asStateFlow()

    // Milestone 2 exposes decoded events via telemetry without triggering Milestone 3 emergency workflows.
    override val incomingEvents: Flow<EmergencyEventType> = emptyFlow()

    // Mutable internal state accessed exclusively on `bleDispatcher`
    private var activeScanner: BluetoothLeScanner? = null
    private var activeScanCallback: ScanCallback? = null
    private var scanTimeoutJob: Job? = null
    private var mtuTimeoutJob: Job? = null
    private var activeGatt: BluetoothGatt? = null
    private var activeDeviceName: String = BleConstants.DEVICE_NAME
    private var currentMtu: Int = BleConstants.DEFAULT_MTU
    private var serviceDiscoveryTriggered: Boolean = false
    private var connectAfterDiscovery: Boolean = false
    private var userInitiatedDisconnect: Boolean = false

    private var statsSnapshot = BlePacketStats()
    private var lastUiPublishMs: Long = 0L
    private var lastPublishedState: FallState? = null
    private var pendingStatsFlushJob: Job? = null

    override suspend fun startScan() {
        scope.launch {
            startScanInternal(autoConnect = false)
        }.join()
    }

    override suspend fun stopScan() {
        scope.launch {
            stopScanInternal()
            if (_connectionState.value is BleConnectionState.Scanning) {
                _connectionState.value = BleConnectionState.Disconnected
            }
            if (_scanState.value is BleScanState.Scanning) {
                _scanState.value = BleScanState.Idle
            }
        }.join()
    }

    override suspend fun connect() {
        scope.launch {
            val current = _connectionState.value
            if (current is BleConnectionState.Scanning ||
                current is BleConnectionState.Connecting ||
                current is BleConnectionState.DiscoveringServices ||
                current is BleConnectionState.SubscribingNotifications ||
                current is BleConnectionState.Connected
            ) {
                return@launch
            }
            userInitiatedDisconnect = false
            startScanInternal(autoConnect = true)
        }.join()
    }

    override suspend fun disconnect() {
        scope.launch {
            userInitiatedDisconnect = true
            connectAfterDiscovery = false
            stopScanInternal()
            closeGattInternal()
            resetTelemetrySession()
            _scanState.value = BleScanState.Idle
            _connectionState.value = BleConnectionState.Disconnected
        }.join()
    }

    private fun resolveReadyAdapter(requireConnectPermission: Boolean): BluetoothAdapter? {
        if (!appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) {
            emitError(BleErrorReason.BLE_UNSUPPORTED, null)
            return null
        }

        val bluetoothManager =
            appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bluetoothManager?.adapter
        if (adapter == null) {
            emitError(BleErrorReason.BLE_UNSUPPORTED, null)
            return null
        }

        val hasPermissions = if (requireConnectPermission) {
            BlePermissionHelper.hasAllRequiredBlePermissions(appContext)
        } else {
            BlePermissionHelper.hasBleScanPermissions(appContext)
        }
        if (!hasPermissions) {
            emitError(BleErrorReason.MISSING_PERMISSIONS, null)
            return null
        }

        if (!adapter.isEnabled) {
            emitError(BleErrorReason.BLUETOOTH_DISABLED, null)
            return null
        }

        return adapter
    }

    @SuppressLint("MissingPermission")
    private fun startScanInternal(autoConnect: Boolean) {
        stopScanInternal()

        val adapter = resolveReadyAdapter(requireConnectPermission = autoConnect) ?: return
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            emitError(BleErrorReason.BLUETOOTH_DISABLED, "BLE scanner unavailable")
            return
        }

        connectAfterDiscovery = autoConnect
        _discoveredDevice.value = null
        _scanState.value = BleScanState.Scanning
        if (autoConnect) {
            resetTelemetrySession()
            _connectionState.value = BleConnectionState.Scanning
        }

        // Match either the firmware GATT Service UUID or the advertised device name (logical OR).
        val filters = listOf(
            ScanFilter.Builder()
                .setServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
                .build(),
            ScanFilter.Builder()
                .setDeviceName(BleConstants.DEVICE_NAME)
                .build()
        )
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                scope.launch {
                    handleScanResult(result)
                }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                scope.launch {
                    results.forEach { result ->
                        if (activeScanCallback != null) {
                            handleScanResult(result)
                        }
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                scope.launch {
                    stopScanInternal()
                    val detail = "Scan error code $errorCode"
                    _scanState.value = BleScanState.Failed(BleErrorReason.SCAN_FAILED, detail)
                    if (connectAfterDiscovery) {
                        connectAfterDiscovery = false
                        _connectionState.value = BleConnectionState.Error(
                            reason = BleErrorReason.SCAN_FAILED,
                            detail = detail
                        )
                    }
                }
            }
        }

        activeScanner = scanner
        activeScanCallback = callback

        try {
            scanner.startScan(filters, settings, callback)
        } catch (se: SecurityException) {
            activeScanner = null
            activeScanCallback = null
            emitError(BleErrorReason.MISSING_PERMISSIONS, se.message)
            return
        } catch (e: IllegalStateException) {
            activeScanner = null
            activeScanCallback = null
            emitError(BleErrorReason.BLUETOOTH_DISABLED, e.message)
            return
        }

        scanTimeoutJob = scope.launch {
            delay(BleConstants.SCAN_TIMEOUT_MS)
            if (activeScanCallback === callback) {
                stopScanInternal()
                _scanState.value = BleScanState.Failed(BleErrorReason.DEVICE_NOT_FOUND)
                if (connectAfterDiscovery) {
                    connectAfterDiscovery = false
                    _connectionState.value = BleConnectionState.Error(BleErrorReason.DEVICE_NOT_FOUND)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleScanResult(result: ScanResult) {
        if (activeScanCallback == null) return

        val device = result.device ?: return
        val advertisedName = result.scanRecord?.deviceName ?: runCatching { device.name }.getOrNull()
        val hasServiceUuid = result.scanRecord?.serviceUuids
            ?.any { it.uuid == BleConstants.SERVICE_UUID } == true
        val matchesName = advertisedName == BleConstants.DEVICE_NAME

        if (!hasServiceUuid && !matchesName) {
            return
        }

        val resolvedName = advertisedName?.takeIf { it.isNotBlank() } ?: BleConstants.DEVICE_NAME
        val discovered = BleDiscoveredDevice(
            name = resolvedName,
            address = device.address.orEmpty(),
            rssi = result.rssi
        )

        stopScanInternal()
        _discoveredDevice.value = discovered
        _scanState.value = BleScanState.DeviceFound(discovered)

        if (connectAfterDiscovery) {
            connectAfterDiscovery = false
            connectToDeviceInternal(device, resolvedName)
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScanInternal() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null

        val scanner = activeScanner
        val callback = activeScanCallback
        activeScanner = null
        activeScanCallback = null

        if (scanner != null && callback != null) {
            runCatching { scanner.stopScan(callback) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectToDeviceInternal(device: BluetoothDevice, displayName: String) {
        if (!BlePermissionHelper.hasBleConnectPermissions(appContext)) {
            emitError(BleErrorReason.MISSING_PERMISSIONS, null)
            return
        }

        closeGattInternal()
        resetTelemetrySession()

        activeDeviceName = displayName
        currentMtu = BleConstants.DEFAULT_MTU
        serviceDiscoveryTriggered = false
        _connectionState.value = BleConnectionState.Connecting

        val gatt = try {
            device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (se: SecurityException) {
            emitError(BleErrorReason.MISSING_PERMISSIONS, se.message)
            return
        }

        if (gatt == null) {
            emitError(BleErrorReason.CONNECTION_FAILED, "connectGatt returned null")
            return
        }

        activeGatt = gatt
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            scope.launch {
                handleConnectionStateChange(gatt, status, newState)
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            scope.launch {
                handleMtuChanged(gatt, mtu, status)
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            scope.launch {
                handleServicesDiscovered(gatt, status)
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            scope.launch {
                handleDescriptorWrite(gatt, descriptor, status)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            val copy = value.copyOf()
            val uuid = characteristic.uuid
            scope.launch {
                if (gatt === activeGatt) {
                    handleNotificationBytes(uuid, copy)
                }
            }
        }

        @Deprecated("Deprecated in Android 13 (API 33), retained for API 26–32 compatibility")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            val bytes = characteristic.value?.copyOf() ?: return
            val uuid = characteristic.uuid
            scope.launch {
                if (gatt === activeGatt) {
                    handleNotificationBytes(uuid, bytes)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
        if (gatt !== activeGatt) {
            runCatching { gatt.close() }
            return
        }

        if (status != BluetoothGatt.GATT_SUCCESS) {
            closeGattInternal()
            if (userInitiatedDisconnect) {
                _connectionState.value = BleConnectionState.Disconnected
            } else {
                _connectionState.value = BleConnectionState.Error(
                    reason = BleErrorReason.CONNECTION_FAILED,
                    detail = "GATT status $status"
                )
            }
            return
        }

        when (newState) {
            BluetoothProfile.STATE_CONNECTED -> {
                reassembler.reset()
                currentMtu = BleConstants.DEFAULT_MTU
                serviceDiscoveryTriggered = false
                _connectionState.value = BleConnectionState.DiscoveringServices(activeDeviceName)

                // Request MTU 247 first so NimBLE sends single-fragment notifications when supported;
                // fall back gracefully to MTU 23 and proceed to service discovery if unavailable.
                val mtuRequested = runCatching { gatt.requestMtu(BleConstants.PREFERRED_MTU) }
                    .getOrDefault(false)

                if (mtuRequested) {
                    mtuTimeoutJob?.cancel()
                    mtuTimeoutJob = scope.launch {
                        delay(BleConstants.MTU_REQUEST_TIMEOUT_MS)
                        if (gatt === activeGatt && !serviceDiscoveryTriggered) {
                            triggerServiceDiscovery(gatt)
                        }
                    }
                } else {
                    triggerServiceDiscovery(gatt)
                }
            }

            BluetoothProfile.STATE_DISCONNECTED -> {
                closeGattInternal()
                _connectionState.value = BleConnectionState.Disconnected
            }
        }
    }

    private fun handleMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
        if (gatt !== activeGatt) return
        mtuTimeoutJob?.cancel()
        mtuTimeoutJob = null

        if (status == BluetoothGatt.GATT_SUCCESS && mtu >= BleConstants.DEFAULT_MTU) {
            currentMtu = mtu
        }

        if (!serviceDiscoveryTriggered) {
            triggerServiceDiscovery(gatt)
        }
    }

    @SuppressLint("MissingPermission")
    private fun triggerServiceDiscovery(gatt: BluetoothGatt) {
        if (serviceDiscoveryTriggered) return
        serviceDiscoveryTriggered = true

        val started = try {
            gatt.discoverServices()
        } catch (se: SecurityException) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.MISSING_PERMISSIONS,
                detail = se.message
            )
            return
        }

        if (!started) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.SERVICE_DISCOVERY_FAILED,
                detail = "discoverServices() returned false"
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleServicesDiscovered(gatt: BluetoothGatt, status: Int) {
        if (gatt !== activeGatt) return

        if (status != BluetoothGatt.GATT_SUCCESS) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.SERVICE_DISCOVERY_FAILED,
                detail = "GATT discovery status $status"
            )
            return
        }

        val service = gatt.getService(BleConstants.SERVICE_UUID)
        if (service == null) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.SERVICE_DISCOVERY_FAILED,
                detail = "Expected service UUID not found"
            )
            return
        }

        val characteristic = service.getCharacteristic(BleConstants.DATA_CHARACTERISTIC_UUID)
        if (characteristic == null ||
            (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0
        ) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.CHARACTERISTIC_NOT_FOUND,
                detail = "Expected NOTIFY characteristic not found"
            )
            return
        }

        _connectionState.value = BleConnectionState.SubscribingNotifications(activeDeviceName)

        val localNotificationSet = try {
            gatt.setCharacteristicNotification(characteristic, true)
        } catch (se: SecurityException) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.MISSING_PERMISSIONS,
                detail = se.message
            )
            return
        }

        if (!localNotificationSet) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.NOTIFICATION_SUBSCRIPTION_FAILED,
                detail = "setCharacteristicNotification() failed"
            )
            return
        }

        val cccd = characteristic.getDescriptor(BleConstants.CCCD_UUID)
        if (cccd == null) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.NOTIFICATION_SUBSCRIPTION_FAILED,
                detail = "CCCD descriptor missing"
            )
            return
        }

        val writeInitiated = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) ==
                    BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(cccd)
            }
        } catch (se: SecurityException) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.MISSING_PERMISSIONS,
                detail = se.message
            )
            return
        }

        if (!writeInitiated) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.NOTIFICATION_SUBSCRIPTION_FAILED,
                detail = "CCCD writeDescriptor() failed"
            )
        }
    }

    private fun handleDescriptorWrite(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        status: Int
    ) {
        if (gatt !== activeGatt) return
        if (descriptor.uuid != BleConstants.CCCD_UUID) return

        if (status != BluetoothGatt.GATT_SUCCESS) {
            closeGattInternal()
            _connectionState.value = BleConnectionState.Error(
                reason = BleErrorReason.NOTIFICATION_SUBSCRIPTION_FAILED,
                detail = "CCCD write status $status"
            )
            return
        }

        // Only report Connected after both service discovery and CCCD notification write succeed.
        _connectionState.value = BleConnectionState.Connected(
            deviceName = activeDeviceName,
            deviceAddress = gatt.device?.address.orEmpty(),
            negotiatedMtu = currentMtu
        )
    }

    private fun handleNotificationBytes(characteristicUuid: UUID, frame: ByteArray) {
        if (characteristicUuid != BleConstants.DATA_CHARACTERISTIC_UUID) return

        val reassembly = reassembler.feed(frame)
        if (reassembly.discardedStaleFrames > 0) {
            statsSnapshot = statsSnapshot.copy(
                incompleteFramesDiscarded =
                    statsSnapshot.incompleteFramesDiscarded + reassembly.discardedStaleFrames
            )
        }

        when (reassembly) {
            is BleFragmentReassembler.ReassemblyResult.Incomplete -> {
                if (reassembly.discardedStaleFrames > 0) {
                    scheduleStatsPublish()
                }
            }

            is BleFragmentReassembler.ReassemblyResult.DuplicateFragment -> {
                statsSnapshot = statsSnapshot.copy(
                    duplicateFragments = statsSnapshot.duplicateFragments + 1
                )
                scheduleStatsPublish()
            }

            is BleFragmentReassembler.ReassemblyResult.MalformedFrame -> {
                statsSnapshot = statsSnapshot.copy(
                    malformedFrames = statsSnapshot.malformedFrames + 1
                )
                scheduleStatsPublish()
            }

            is BleFragmentReassembler.ReassemblyResult.Complete -> {
                when (val decoded = decoder.decode(reassembly.payload)) {
                    is BleProtocolV2Decoder.DecodeResult.Success -> {
                        val telemetry = decoded.telemetry
                        statsSnapshot = statsSnapshot.copy(
                            validPackets = statsSnapshot.validPackets + 1,
                            firmwareDroppedPackets = telemetry.droppedPackets
                        )
                        publishTelemetryThrottled(telemetry)
                    }

                    is BleProtocolV2Decoder.DecodeResult.CrcMismatch -> {
                        statsSnapshot = statsSnapshot.copy(
                            crcErrors = statsSnapshot.crcErrors + 1
                        )
                        scheduleStatsPublish()
                    }

                    is BleProtocolV2Decoder.DecodeResult.InvalidLength,
                    is BleProtocolV2Decoder.DecodeResult.UnsupportedVersion -> {
                        statsSnapshot = statsSnapshot.copy(
                            malformedFrames = statsSnapshot.malformedFrames + 1
                        )
                        scheduleStatsPublish()
                    }
                }
            }
        }
    }

    private fun publishTelemetryThrottled(telemetry: BleTelemetry) {
        val now = nowMs()
        val isFirstPacket = _latestTelemetry.value == null
        val stateChanged = lastPublishedState != telemetry.fallStatus.state
        val hasNotableEvent = telemetry.fallStatus.event != FallEventType.NONE
        val throttleElapsed = (now - lastUiPublishMs) >= BleConstants.UI_THROTTLE_INTERVAL_MS

        if (isFirstPacket || stateChanged || hasNotableEvent || throttleElapsed) {
            lastUiPublishMs = now
            lastPublishedState = telemetry.fallStatus.state
            pendingStatsFlushJob?.cancel()
            pendingStatsFlushJob = null
            _latestTelemetry.value = telemetry
            _packetStats.value = statsSnapshot
        }
    }

    private fun scheduleStatsPublish() {
        val now = nowMs()
        if ((now - lastUiPublishMs) >= BleConstants.UI_THROTTLE_INTERVAL_MS) {
            lastUiPublishMs = now
            _packetStats.value = statsSnapshot
            return
        }
        if (pendingStatsFlushJob?.isActive == true) return
        pendingStatsFlushJob = scope.launch {
            delay(BleConstants.UI_THROTTLE_INTERVAL_MS)
            lastUiPublishMs = nowMs()
            _packetStats.value = statsSnapshot
        }
    }

    @SuppressLint("MissingPermission")
    private fun closeGattInternal() {
        mtuTimeoutJob?.cancel()
        mtuTimeoutJob = null
        serviceDiscoveryTriggered = false

        val gatt = activeGatt
        activeGatt = null
        if (gatt != null) {
            runCatching { gatt.disconnect() }
            runCatching { gatt.close() }
        }
        reassembler.reset()
    }

    private fun resetTelemetrySession() {
        pendingStatsFlushJob?.cancel()
        pendingStatsFlushJob = null
        reassembler.reset()
        statsSnapshot = BlePacketStats()
        lastUiPublishMs = 0L
        lastPublishedState = null
        _latestTelemetry.value = null
        _packetStats.value = statsSnapshot
    }

    private fun emitError(reason: BleErrorReason, detail: String?) {
        _scanState.value = BleScanState.Failed(reason, detail)
        _connectionState.value = BleConnectionState.Error(reason, detail)
    }
}
