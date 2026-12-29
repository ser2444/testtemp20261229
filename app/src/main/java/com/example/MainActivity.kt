package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.CheckInRecord
import com.example.ui.components.CheckInSuccessDialog
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.RecordScreen
import com.example.ui.state.JournalViewModel
import com.example.ui.theme.YuanqiTheme
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_CHECKIN = "checkin"
const val ROUTE_RECORD = "record"
const val ROUTE_PLANS = "plans"

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val bottomTabs = listOf(
    BottomNavTab(
        route = ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home_tab",
    ),
    BottomNavTab(
        route = ROUTE_CHECKIN,
        labelRes = R.string.nav_checkin,
        selectedIcon = Icons.Rounded.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        testTag = "nav_checkin_tab",
    ),
    BottomNavTab(
        route = ROUTE_RECORD,
        labelRes = R.string.nav_record,
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_record_tab",
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as YuanqiApp).container

        setContent {
            YuanqiTheme {
                val journalViewModel: JournalViewModel = viewModel(
                    factory = JournalViewModel.Factory(appContainer.journalRepository),
                )
                YuanqiJournalApp(viewModel = journalViewModel)
            }
        }
    }
}

@Composable
private fun YuanqiJournalApp(viewModel: JournalViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var viewingPhotoRecord by remember { mutableStateOf<CheckInRecord?>(null) }

    val completedSnackFormat = stringResource(R.string.home_plan_completed_snack)
    val addPhotoActionLabel = stringResource(R.string.home_snack_add_photo)

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showBottomBar = currentRoute != ROUTE_PLANS

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    state = state,
                    onQuickCheckInClick = {
                        viewModel.resetDraft()
                        navigateToTab(ROUTE_CHECKIN)
                    },
                    onCheckInWithPlan = { plan ->
                        viewModel.prefillDraftFromPlan(plan)
                        navigateToTab(ROUTE_CHECKIN)
                    },
                    onTogglePlanComplete = { item ->
                        viewModel.quickTogglePlan(item) { createdRecord ->
                            scope.launch {
                                val res = snackbarHostState.showSnackbar(
                                    message = String.format(completedSnackFormat, item.plan.title),
                                    actionLabel = addPhotoActionLabel,
                                    duration = SnackbarDuration.Short,
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    viewModel.prefillDraftToAttachPhoto(createdRecord)
                                    navigateToTab(ROUTE_CHECKIN)
                                }
                            }
                        }
                    },
                    onManagePlansClick = {
                        navController.navigate(ROUTE_PLANS) { launchSingleTop = true }
                    },
                    onSavePlan = viewModel::savePlan,
                    onAddStarterTemplates = viewModel::addStarterPlanTemplates,
                    onNextQuote = viewModel::nextQuote,
                    onSeeAllRecords = { navigateToTab(ROUTE_RECORD) },
                    onViewPhoto = { viewingPhotoRecord = it },
                )
            }

            composable(ROUTE_CHECKIN) {
                CheckInScreen(
                    state = state,
                    onTitleChange = viewModel::updateDraftTitle,
                    onCategoryChange = viewModel::updateDraftCategory,
                    onMoodChange = viewModel::updateDraftMood,
                    onNoteChange = viewModel::updateDraftNote,
                    onSelectPlan = viewModel::prefillDraftFromPlan,
                    onCreateCameraCapture = viewModel::createCameraCaptureUri,
                    onCameraResult = viewModel::handleCameraResult,
                    onGallerySelected = viewModel::handleGalleryUri,
                    onRemovePhoto = viewModel::removeDraftPhoto,
                    onSubmitCheckIn = viewModel::submitCheckIn,
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                )
            }

            composable(ROUTE_RECORD) {
                RecordScreen(
                    state = state,
                    onCategoryFilterChange = viewModel::setCategoryFilter,
                    onToggleDateFilter = viewModel::toggleDateFilter,
                    onViewPhoto = { viewingPhotoRecord = it },
                    onAttachPhoto = { record ->
                        viewModel.prefillDraftToAttachPhoto(record)
                        navigateToTab(ROUTE_CHECKIN)
                    },
                    onUpdateRecord = viewModel::updateRecord,
                    onDeleteRecord = viewModel::deleteRecord,
                    onGoCheckIn = {
                        viewModel.resetDraft()
                        navigateToTab(ROUTE_CHECKIN)
                    },
                )
            }

            composable(ROUTE_PLANS) {
                PlansScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSavePlan = viewModel::savePlan,
                    onDeletePlan = viewModel::deletePlan,
                    onAddStarterTemplates = viewModel::addStarterPlanTemplates,
                    onCheckInWithPlan = { plan ->
                        viewModel.prefillDraftFromPlan(plan)
                        navigateToTab(ROUTE_CHECKIN)
                    },
                )
            }
        }
    }

    state.successEvent?.let { event ->
        CheckInSuccessDialog(
            title = event.title,
            totalPoints = event.totalPoints,
            onContinue = { viewModel.dismissSuccessEvent() },
            onViewRecords = {
                viewModel.dismissSuccessEvent()
                navigateToTab(ROUTE_RECORD)
            },
        )
    }

    viewingPhotoRecord?.let { record ->
        PhotoViewerDialog(
            record = record,
            onDismiss = { viewingPhotoRecord = null },
        )
    }
}
