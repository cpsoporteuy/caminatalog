package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.WalkExporter
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.GoalEditorSheet
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.WalkScreen
import com.example.ui.theme.CaminataLogTheme
import com.example.util.WalkMotivator
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CaminataLogTheme {
                CaminataLogApp()
            }
        }
    }
}

@Composable
fun CaminataLogApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showGoalSheet by remember { mutableStateOf(false) }

    // Return to Walk tab on Back press from secondary tabs
    BackHandler(enabled = selectedTab != AppTab.WALK) {
        viewModel.selectTab(AppTab.WALK)
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // SAF CreateDocument launcher for zero-permission CSV export
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(context, uri)
        }
    }

    // Runtime permission launcher for Activity Recognition + Post Notifications
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val activityGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            results[Manifest.permission.ACTIVITY_RECOGNITION] == true ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (activityGranted) {
            viewModel.startWalk()
        } else {
            viewModel.emitMessage("Se necesita permiso de Actividad física para contar pasos con la pantalla apagada.")
        }
    }

    val requestStartWalk = {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (needed.isEmpty()) {
            viewModel.startWalk()
        } else {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    val navItems = listOf(
        Triple(
            AppTab.WALK,
            stringResource(R.string.nav_walk),
            Icons.AutoMirrored.Rounded.DirectionsWalk to Icons.AutoMirrored.Outlined.DirectionsWalk
        ),
        Triple(
            AppTab.CHARTS,
            stringResource(R.string.nav_charts),
            Icons.Rounded.BarChart to Icons.Outlined.BarChart
        ),
        Triple(
            AppTab.HISTORY,
            stringResource(R.string.nav_history),
            Icons.Rounded.History to Icons.Outlined.History
        )
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = selectedTab,
                        label = "tab_content"
                    ) { tab ->
                        when (tab) {
                            AppTab.WALK -> WalkScreen(
                                uiState = uiState,
                                onStartWalk = requestStartWalk,
                                onStopWalk = viewModel::stopWalk,
                                onOpenGoals = { showGoalSheet = true },
                                onDismissCelebration = viewModel::dismissCelebration,
                                onDismissSavedSummary = viewModel::dismissSavedWalkSummary,
                                onDismissError = viewModel::dismissError,
                                onGoToCharts = { viewModel.selectTab(AppTab.CHARTS) }
                            )
                            AppTab.CHARTS -> ChartsScreen(
                                uiState = uiState,
                                onSelectChartDays = viewModel::setChartDays,
                                onStartWalking = { viewModel.selectTab(AppTab.WALK) }
                            )
                            AppTab.HISTORY -> HistoryScreen(
                                uiState = uiState,
                                onSetFilter = viewModel::setHistoryFilter,
                                onExportCsv = {
                                    createCsvLauncher.launch(WalkExporter.suggestedCsvFileName())
                                },
                                onShareCsv = {
                                    scope.launch {
                                        viewModel.buildShareCsvIntent(context)
                                            .onSuccess { intent ->
                                                context.startActivity(
                                                    Intent.createChooser(intent, "Compartir CSV de CaminataLog")
                                                )
                                            }
                                            .onFailure { err ->
                                                viewModel.emitMessage(
                                                    err.localizedMessage ?: "No se pudo compartir el archivo"
                                                )
                                            }
                                    }
                                },
                                onShareSummary = {
                                    val streak = WalkMotivator.computeCurrentStreakDays(
                                        uiState.sessions,
                                        uiState.settings.dailyGoalSteps
                                    )
                                    val intent = WalkExporter.createShareSummaryIntent(uiState.sessions, streak)
                                    context.startActivity(
                                        Intent.createChooser(intent, "Compartir resumen de CaminataLog")
                                    )
                                },
                                onUpdateNote = viewModel::updateSessionNote,
                                onDeleteSession = viewModel::deleteSession,
                                onStartWalking = { viewModel.selectTab(AppTab.WALK) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGoalSheet) {
        GoalEditorSheet(
            currentSettings = uiState.settings,
            onSave = { newSettings ->
                viewModel.updateSettings(newSettings)
                showGoalSheet = false
            },
            onDismiss = { showGoalSheet = false }
        )
    }
}
