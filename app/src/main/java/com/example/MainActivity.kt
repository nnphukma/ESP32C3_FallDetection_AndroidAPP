package com.example

import android.content.res.Configuration
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppContainer
import com.example.domain.model.AppLanguage
import com.example.ui.contact.EmergencyContactScreen
import com.example.ui.contact.EmergencyContactViewModel
import com.example.ui.history.EventHistoryScreen
import com.example.ui.history.EventHistoryViewModel
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.navigation.AppDestination
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.FallDetectionTheme
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as FallDetectionApp).container
        setContent {
            val activeLanguage by appContainer.languageRepository
                .observeSelectedLanguage()
                .collectAsStateWithLifecycle(initialValue = null)

            LocalizedAppRoot(
                activeLanguage = activeLanguage,
                appContainer = appContainer
            )
        }
    }
}

@Composable
fun LocalizedAppRoot(
    activeLanguage: AppLanguage?,
    appContainer: AppContainer
) {
    if (activeLanguage == null) {
        FallDetectionTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {}
        }
        return
    }

    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val targetLocale = remember(activeLanguage) { Locale.forLanguageTag(activeLanguage.tag) }

    val localizedConfiguration = remember(baseConfiguration, targetLocale) {
        Configuration(baseConfiguration).apply {
            setLocale(targetLocale)
            setLocales(LocaleList(targetLocale))
        }
    }

    val localizedContext = remember(baseContext, localizedConfiguration) {
        baseContext.createConfigurationContext(localizedConfiguration)
    }

    SideEffect {
        Locale.setDefault(targetLocale)
    }

    val providedLocals = buildList {
        add(LocalContext provides localizedContext)
        add(LocalConfiguration provides localizedConfiguration)
        activityResultRegistryOwner?.let { add(LocalActivityResultRegistryOwner provides it) }
        onBackPressedDispatcherOwner?.let { add(LocalOnBackPressedDispatcherOwner provides it) }
    }.toTypedArray()

    CompositionLocalProvider(*providedLocals) {
        FallDetectionTheme {
            FallDetectionMainShell(appContainer = appContainer)
        }
    }
}

@Composable
fun FallDetectionMainShell(appContainer: AppContainer) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showSnackbar: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    BottomNavBar(
                        currentRoute = currentDestination?.route,
                        isRouteSelected = { route ->
                            currentDestination?.hierarchy?.any { it.route == route } == true
                        },
                        onSelectDestination = { destination ->
                            navigateToTopLevel(navController, destination)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    SideNavRail(
                        isRouteSelected = { route ->
                            currentDestination?.hierarchy?.any { it.route == route } == true
                        },
                        onSelectDestination = { destination ->
                            navigateToTopLevel(navController, destination)
                        }
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppDestination.HOME.route,
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 720.dp)
                    ) {
                        composable(AppDestination.HOME.route) {
                            val homeViewModel: HomeViewModel = viewModel(
                                factory = HomeViewModel.Factory(
                                    bleWearableClient = appContainer.bleWearableClient,
                                    monitoringController = appContainer.monitoringController,
                                    eventHistoryRepository = appContainer.eventHistoryRepository,
                                    emergencyContactRepository = appContainer.emergencyContactRepository
                                )
                            )
                            HomeScreen(
                                viewModel = homeViewModel,
                                onNavigateToContacts = {
                                    navigateToTopLevel(navController, AppDestination.CONTACTS)
                                },
                                onNavigateToHistory = {
                                    navigateToTopLevel(navController, AppDestination.HISTORY)
                                }
                            )
                        }

                        composable(AppDestination.CONTACTS.route) {
                            val contactViewModel: EmergencyContactViewModel = viewModel(
                                factory = EmergencyContactViewModel.Factory(
                                    contactRepository = appContainer.emergencyContactRepository
                                )
                            )
                            EmergencyContactScreen(
                                viewModel = contactViewModel,
                                onShowSnackbar = showSnackbar
                            )
                        }

                        composable(AppDestination.HISTORY.route) {
                            val historyViewModel: EventHistoryViewModel = viewModel(
                                factory = EventHistoryViewModel.Factory(
                                    eventHistoryRepository = appContainer.eventHistoryRepository
                                )
                            )
                            EventHistoryScreen(viewModel = historyViewModel)
                        }

                        composable(AppDestination.SETTINGS.route) {
                            val settingsViewModel: SettingsViewModel = viewModel(
                                factory = SettingsViewModel.Factory(
                                    permissionChecker = appContainer.permissionChecker,
                                    languageRepository = appContainer.languageRepository
                                )
                            )
                            SettingsScreen(viewModel = settingsViewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    currentRoute: String?,
    isRouteSelected: (String) -> Boolean,
    onSelectDestination: (AppDestination) -> Unit
) {
    androidx.compose.foundation.layout.Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            AppDestination.entries.forEach { destination ->
                val selected = isRouteSelected(destination.route)
                val label = stringResource(destination.labelRes)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectDestination(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = label
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag(destination.testTag)
                )
            }
        }
    }
}

@Composable
private fun SideNavRail(
    isRouteSelected: (String) -> Boolean,
    onSelectDestination: (AppDestination) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        AppDestination.entries.forEach { destination ->
            val selected = isRouteSelected(destination.route)
            val label = stringResource(destination.labelRes)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectDestination(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = label
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(destination.testTag)
            )
        }
    }
}

private fun navigateToTopLevel(
    navController: NavHostController,
    destination: AppDestination
) {
    navController.navigate(destination.route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
