package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.presentation.CycleCareUiState
import com.example.presentation.CycleCareViewModel
import com.example.presentation.TrackSection
import com.example.presentation.calendar.CalendarScreen
import com.example.presentation.dashboard.HomeDashboardScreen
import com.example.presentation.insights.InsightsScreen
import com.example.presentation.navigation.CycleCareRoute
import com.example.presentation.onboarding.OnboardingScreen
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.tracking.TrackScreen
import com.example.ui.theme.CycleCareTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CycleCareApplication
        setContent {
            val viewModel: CycleCareViewModel = viewModel(
                factory = CycleCareViewModel.Factory(
                    appContext = applicationContext,
                    repository = app.repository,
                    preferencesDataStore = app.preferencesDataStore
                )
            )
            CycleCareAppRoot(viewModel = viewModel)
        }
    }
}

private data class NavTabItem(
    val route: CycleCareRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PrimaryTabs = listOf(
    NavTabItem(
        route = CycleCareRoute.Home,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavTabItem(
        route = CycleCareRoute.Calendar,
        label = "Calendar",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_calendar"
    ),
    NavTabItem(
        route = CycleCareRoute.Track,
        label = "Track",
        selectedIcon = Icons.Filled.AddCircle,
        unselectedIcon = Icons.Outlined.AddCircleOutline,
        testTag = "nav_track"
    ),
    NavTabItem(
        route = CycleCareRoute.Insights,
        label = "Insights",
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_insights"
    ),
    NavTabItem(
        route = CycleCareRoute.Settings,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun CycleCareAppRoot(
    viewModel: CycleCareViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CycleCareTheme(themeMode = uiState.launchPreferences.themeMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (uiState.isLoading) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (!uiState.launchPreferences.onboardingCompleted) {
                OnboardingScreen(
                    initialCycleLength = uiState.settings.averageCycleLength,
                    initialPeriodDuration = uiState.settings.averagePeriodDuration,
                    initialRegularity = uiState.settings.cycleRegularity,
                    onComplete = { start, end, cycleLen, periodDur, reg, pRem, sRem, cRem, discreet ->
                        viewModel.completeOnboarding(
                            lastPeriodStart = start,
                            lastPeriodEnd = end,
                            cycleLength = cycleLen,
                            periodDuration = periodDur,
                            regularity = reg,
                            enablePeriodReminder = pRem,
                            enableDailySymptomReminder = sRem,
                            enableConfirmationReminder = cRem,
                            discreetNotifications = discreet
                        )
                    }
                )
            } else {
                CycleCareMainShell(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun CycleCareMainShell(
    uiState: CycleCareUiState,
    viewModel: CycleCareViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    fun navigateToTab(route: CycleCareRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = CycleCareRoute.Home,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<CycleCareRoute.Home> {
                        HomeDashboardScreen(
                            uiState = uiState,
                            onLogPeriodClick = {
                                viewModel.openTrackForDate(LocalDate.now(), TrackSection.PERIODS)
                                navigateToTab(CycleCareRoute.Track)
                            },
                            onLogSymptomsClick = {
                                viewModel.openTrackForDate(LocalDate.now(), TrackSection.SYMPTOMS)
                                navigateToTab(CycleCareRoute.Track)
                            },
                            onViewCalendarClick = { navigateToTab(CycleCareRoute.Calendar) },
                            onViewInsightsClick = { navigateToTab(CycleCareRoute.Insights) },
                            onConfirmPeriodStarted = { date -> viewModel.confirmPredictedPeriodStarted(date) },
                            onDismissConfirmation = { viewModel.dismissConfirmationPromptForToday() }
                        )
                    }

                    composable<CycleCareRoute.Calendar> {
                        CalendarScreen(
                            uiState = uiState,
                            onSelectDate = { viewModel.selectCalendarDate(it) },
                            onLogPeriodForDate = { date ->
                                viewModel.openTrackForDate(date, TrackSection.PERIODS)
                                navigateToTab(CycleCareRoute.Track)
                            },
                            onLogSymptomsForDate = { date ->
                                viewModel.openTrackForDate(date, TrackSection.SYMPTOMS)
                                navigateToTab(CycleCareRoute.Track)
                            }
                        )
                    }

                    composable<CycleCareRoute.Track> {
                        TrackScreen(
                            uiState = uiState,
                            onSectionChange = { viewModel.setTrackSection(it) },
                            onTrackDateChange = { viewModel.selectTrackDate(it) },
                            onAddPeriod = { start, end, flow, notes ->
                                viewModel.addPeriod(start, end, flow, notes)
                            },
                            onUpdatePeriod = { viewModel.updatePeriod(it) },
                            onDeletePeriod = { viewModel.deletePeriod(it) },
                            onToggleSymptom = { date, type, intensity, logged ->
                                viewModel.toggleSymptom(date, type, intensity, logged)
                            },
                            onSaveSymptom = { date, type, intensity, notes ->
                                viewModel.saveSymptom(date, type, intensity, notes)
                            },
                            onDeleteSymptom = { viewModel.deleteSymptom(it) },
                            onSaveDailyWellness = { date, sleep, energy, appetite, flow, notes ->
                                viewModel.saveDailyWellness(date, sleep, energy, appetite, flow, notes)
                            }
                        )
                    }

                    composable<CycleCareRoute.Insights> {
                        InsightsScreen(uiState = uiState)
                    }

                    composable<CycleCareRoute.Settings> {
                        SettingsScreen(
                            uiState = uiState,
                            onThemeModeChange = { viewModel.setThemeMode(it) },
                            onFirstDayOfWeekChange = { viewModel.setFirstDayOfWeek(it) },
                            onSaveCycleSettings = { viewModel.saveCycleSettings(it) },
                            onSaveReminder = { viewModel.saveReminder(it) },
                            onAddCustomReminder = { label, time ->
                                viewModel.addCustomReminder(label, time)
                            },
                            onDeleteReminder = { viewModel.deleteReminder(it) },
                            onSetAllRemindersEnabled = { viewModel.setAllRemindersEnabled(it) },
                            onDiscreetNotificationsChange = { viewModel.setDiscreetNotifications(it) },
                            onReopenOnboarding = { viewModel.reopenOnboarding() },
                            onExportJson = { viewModel.exportJson() },
                            onExportCsv = { viewModel.exportCsv() },
                            onImportJson = { viewModel.importJson(it) },
                            onDeleteAllRecords = { viewModel.deleteAllHealthRecords() },
                            onResetApplication = { viewModel.resetApplication() },
                            onNotifyFeedback = { viewModel.showFeedback(it) }
                        )
                    }
                }
            }
        }
    }
}
