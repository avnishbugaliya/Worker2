package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.execution.NotificationHelper
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.OutputDetailScreen
import com.example.ui.screens.PermissionsChecklistScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskEditorScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.ChronoMintDim
import com.example.ui.theme.ChronoPromptTheme
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.viewmodel.ChronoViewModel
import com.example.ui.viewmodel.TaskDraft
import com.example.util.TimeUtils

private object Routes {
    const val SCHEDULE = "schedule"
    const val ACTIVITY = "activity"
    const val VAULT = "vault"
    const val SETTINGS = "settings"
    const val EDITOR = "editor"
    const val PERMISSIONS = "permissions"
    const val OUTPUT_DETAIL = "output_detail/{outputId}"

    fun outputDetail(id: Long): String = "output_detail/$id"
}

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_TABS = listOf(
    NavTab(Routes.SCHEDULE, R.string.nav_schedule, Icons.Filled.Schedule, Icons.Outlined.Schedule, "tab_schedule"),
    NavTab(Routes.ACTIVITY, R.string.nav_activity, Icons.Filled.Timeline, Icons.Outlined.Timeline, "tab_activity"),
    NavTab(Routes.VAULT, R.string.nav_vault, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "tab_vault"),
    NavTab(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "tab_settings"),
)

class MainActivity : ComponentActivity() {
    private val viewModel: ChronoViewModel by viewModels()
    private val pendingOpenOutputId = mutableStateOf<Long?>(null)
    private val pendingOpenTab = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.BLACK),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.BLACK),
        )
        handleLaunchIntent(intent)
        setContent {
            ChronoPromptTheme {
                ChronoPromptRoot(
                    viewModel = viewModel,
                    pendingOutputId = pendingOpenOutputId.value,
                    pendingTab = pendingOpenTab.value,
                    onConsumeDeepLink = {
                        pendingOpenOutputId.value = null
                        pendingOpenTab.value = null
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val outId = intent.getLongExtra(NotificationHelper.EXTRA_OPEN_OUTPUT_ID, -1L)
        if (outId > 0L) {
            pendingOpenOutputId.value = outId
        }
        val tab = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)
        if (!tab.isNullOrBlank()) {
            pendingOpenTab.value = tab
        }
    }
}

@Composable
private fun ChronoPromptRoot(
    viewModel: ChronoViewModel,
    pendingOutputId: Long?,
    pendingTab: String?,
    onConsumeDeepLink: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.SCHEDULE

    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val outputs by viewModel.outputs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val permissionHealth by viewModel.permissionHealth.collectAsStateWithLifecycle()
    val isTestingConnection by viewModel.isTestingConnection.collectAsStateWithLifecycle()
    val connectionTestResult by viewModel.connectionTestResult.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeDraft by remember { mutableStateOf(TaskDraft()) }

    // Refresh permission statuses whenever returning from Android System Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(pendingOutputId, pendingTab) {
        if (pendingOutputId != null) {
            navController.navigate(Routes.outputDetail(pendingOutputId))
            onConsumeDeepLink()
        } else if (!pendingTab.isNullOrBlank()) {
            val dest = when (pendingTab) {
                "activity" -> Routes.ACTIVITY
                "vault" -> Routes.VAULT
                "settings" -> Routes.SETTINGS
                else -> Routes.SCHEDULE
            }
            navController.navigate(dest) {
                popUpTo(Routes.SCHEDULE) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeDeepLink()
        }
    }

    val isTopLevelRoute = NAV_TABS.any { it.route == currentRoute }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack),
    ) {
        val useNavRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && isTopLevelRoute) {
                NavigationRail(
                    containerColor = SurfaceLow,
                    contentColor = SlateTextPrimary,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    NAV_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(Routes.SCHEDULE) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ChronoMint,
                                selectedTextColor = ChronoMint,
                                indicatorColor = ChronoMintDim,
                                unselectedIconColor = SlateTextMuted,
                                unselectedTextColor = SlateTextMuted,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = AmoledBlack,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = SurfaceElevated,
                            contentColor = SlateTextPrimary,
                            actionColor = ChronoMint,
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                },
                floatingActionButton = {
                    if (currentRoute == Routes.SCHEDULE) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                val provider = settings.lastSelectedProvider
                                activeDraft = TaskDraft(
                                    provider = provider,
                                    modelName = settings.defaultModelFor(provider),
                                    scheduledTimeMillis = TimeUtils.nextOccurrenceMillis(1, 48),
                                    maxRetries = settings.defaultMaxRetries,
                                )
                                navController.navigate(Routes.EDITOR)
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.add_task_cd),
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            text = {
                                Text(
                                    text = "New Task",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            containerColor = ChronoMint,
                            contentColor = AmoledBlack,
                            shape = RoundedCornerShape(16.dp),
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                            modifier = Modifier.testTag("fab_new_task"),
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail && isTopLevelRoute) {
                        Box {
                            HorizontalDivider(color = OutlineSubtle, thickness = 1.dp)
                            NavigationBar(
                                containerColor = AmoledBlack,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                NAV_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(Routes.SCHEDULE) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ChronoMint,
                                            selectedTextColor = ChronoMint,
                                            indicatorColor = ChronoMintDim,
                                            unselectedIconColor = SlateTextMuted,
                                            unselectedTextColor = SlateTextMuted,
                                        ),
                                        modifier = Modifier.testTag(tab.testTag),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.SCHEDULE,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    composable(Routes.SCHEDULE) {
                        ScheduleScreen(
                            tasks = tasks,
                            nowMillis = nowMillis,
                            permissionHealth = permissionHealth,
                            onCreateTask = { template ->
                                val provider = template?.provider ?: settings.lastSelectedProvider
                                activeDraft = template ?: TaskDraft(
                                    provider = provider,
                                    modelName = settings.defaultModelFor(provider),
                                    scheduledTimeMillis = TimeUtils.nextOccurrenceMillis(1, 48),
                                    maxRetries = settings.defaultMaxRetries,
                                )
                                navController.navigate(Routes.EDITOR)
                            },
                            onEditTask = { task ->
                                activeDraft = TaskDraft(
                                    id = task.id,
                                    title = task.title,
                                    provider = com.example.data.model.AiProvider.fromName(task.provider),
                                    modelName = task.modelName,
                                    systemPrompt = task.systemPrompt,
                                    mainPrompt = task.mainPrompt,
                                    scheduledTimeMillis = task.scheduledTimeMillis,
                                    repeatDaily = task.repeatDaily,
                                    maxRetries = task.maxRetries,
                                    dependsOnTaskId = task.dependsOnTaskId,
                                )
                                navController.navigate(Routes.EDITOR)
                            },
                            onRunNow = { viewModel.runNow(it) },
                            onTogglePause = { viewModel.togglePause(it) },
                            onDuplicate = { viewModel.duplicateTask(it) },
                            onDelete = { viewModel.deleteTask(it) },
                            onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                        )
                    }

                    composable(Routes.ACTIVITY) {
                        ActivityScreen(
                            logs = logs,
                            permissionHealth = permissionHealth,
                            onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                            onClearLogs = { viewModel.clearLogs() },
                        )
                    }

                    composable(Routes.VAULT) {
                        VaultScreen(
                            outputs = outputs,
                            onOpenOutput = { entry ->
                                navController.navigate(Routes.outputDetail(entry.id))
                            },
                            onDeleteOutput = { viewModel.deleteOutput(it) },
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            permissionHealth = permissionHealth,
                            isTestingConnection = isTestingConnection,
                            connectionTestResult = connectionTestResult,
                            onSaveProvider = { provider, key, url, model ->
                                viewModel.saveProviderSettings(provider, key, url, model)
                            },
                            onSaveEngine = { retries, silent, timeoutMin ->
                                viewModel.saveEngineSettings(retries, silent, timeoutMin)
                            },
                            onTestConnection = { provider, key, url ->
                                viewModel.testConnection(provider, key, url)
                            },
                            onClearConnectionResult = { viewModel.clearConnectionResult() },
                            onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                        )
                    }

                    composable(Routes.EDITOR) {
                        TaskEditorScreen(
                            initialDraft = activeDraft,
                            existingTasks = tasks,
                            onSave = { draft ->
                                viewModel.saveTask(draft) {
                                    navController.popBackStack()
                                }
                            },
                            onCancel = { navController.popBackStack() },
                        )
                    }

                    composable(Routes.PERMISSIONS) {
                        PermissionsChecklistScreen(
                            health = permissionHealth,
                            onRefresh = { viewModel.refreshPermissions() },
                            onDone = {
                                viewModel.markOnboardingSeen()
                                navController.popBackStack()
                            },
                        )
                    }

                    composable(
                        route = Routes.OUTPUT_DETAIL,
                        arguments = listOf(navArgument("outputId") { type = NavType.LongType }),
                    ) { entry ->
                        val outputId = entry.arguments?.getLong("outputId") ?: -1L
                        val item = outputs.firstOrNull { it.id == outputId }
                        if (item != null) {
                            OutputDetailScreen(
                                entry = item,
                                onBack = { navController.popBackStack() },
                                onMessage = { viewModel.postMessage(it) },
                            )
                        } else {
                            LaunchedEffect(outputId) {
                                navController.popBackStack()
                            }
                        }
                    }
                }
            }
        }
    }
}
