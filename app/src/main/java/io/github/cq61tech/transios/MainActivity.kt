package io.github.cq61tech.transios

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.cq61tech.transios.ui.CustomizeScreen
import io.github.cq61tech.transios.ui.DockTabItem
import io.github.cq61tech.transios.ui.DynamicIslandScreen
import io.github.cq61tech.transios.ui.FrozenTopBar
import io.github.cq61tech.transios.ui.HomeScreen
import io.github.cq61tech.transios.ui.IosColors
import io.github.cq61tech.transios.ui.LiquidGlassScreen
import io.github.cq61tech.transios.ui.SettingsScreen
import io.github.cq61tech.transios.ui.StatusBarScreen
import io.github.cq61tech.transios.ui.TransiOSDock
import io.github.cq61tech.transios.util.RootShell
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        val app = application as TransiOSApp
        setContent {
            TransiOSRoot(app = app)
        }
    }
}

@Composable
private fun TransiOSRoot(app: TransiOSApp) {
    val config by app.config.collectAsState()
    val serviceState by app.serviceState.collectAsState()
    val watchdogTripped by app.watchdogTripped.collectAsState()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var customizeSubRoute by rememberSaveable { mutableStateOf("") }
    var dockVisible by remember { mutableStateOf(true) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backdropTick by remember { mutableLongStateOf(0L) }
    var rootGranted by remember { mutableStateOf<Boolean?>(null) }

    val contentLayer = rememberGraphicsLayer()

    val verifyRoot: () -> Unit = {
        scope.launch(Dispatchers.IO) {
            val ok = RootShell.checkRootAccess()
            val pausedOnDisk = if (ok) RootShell.isWatchdogPausedOnDisk() else false
            withContext(Dispatchers.Main) {
                rootGranted = ok
                if (pausedOnDisk) {
                    app.syncWatchdogPausedFromDisk(true)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        verifyRoot()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (rootGranted == false) {
                    verifyRoot()
                } else if (rootGranted == true) {
                    scope.launch(Dispatchers.IO) {
                        val paused = RootShell.isWatchdogPausedOnDisk()
                        if (paused) {
                            withContext(Dispatchers.Main) {
                                app.syncWatchdogPausedFromDisk(true)
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(selectedTab, customizeSubRoute, config, serviceState, watchdogTripped, backProgress, rootGranted) {
        backdropTick++
    }

    val canNavigateBack = selectedTab != 0 || customizeSubRoute.isNotEmpty()
    PredictiveBackHandler(enabled = canNavigateBack) { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
            backProgress = 0f
            if (selectedTab == 1 && customizeSubRoute.isNotEmpty()) {
                customizeSubRoute = ""
            } else {
                selectedTab = 0
            }
            dockVisible = true
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val nestedScrollConnection = remember(config.dockHideOnScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y != 0f) {
                    backdropTick++
                }
                if (!config.dockHideOnScroll) {
                    dockVisible = true
                    return Offset.Zero
                }
                if (available.y < -12f) {
                    dockVisible = false
                } else if (available.y > 12f) {
                    dockVisible = true
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (consumed.y != 0f) {
                    backdropTick++
                }
                return Offset.Zero
            }
        }
    }

    val tabs = listOf(
        DockTabItem(stringResource(R.string.tab_home), Icons.Rounded.Home),
        DockTabItem(stringResource(R.string.tab_customize), Icons.Rounded.Tune),
        DockTabItem(stringResource(R.string.tab_settings), Icons.Rounded.Settings)
    )

    val restartUi: () -> Unit = {
        app.prepareManualRestart()
        scope.launch(Dispatchers.IO) {
            val ok = RootShell.restartSystemUI()
            withContext(Dispatchers.Main) {
                rootGranted = ok
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val contentTopPadding = statusBarTop + 68.dp
    val contentBottomPadding = (config.dockHeightDp + config.dockBottomMarginDp + 34).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IosColors.AmoledBg)
            .nestedScroll(nestedScrollConnection)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    contentLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(contentLayer)
                }
                .graphicsLayer {
                    val scale = 1f - (backProgress * 0.045f)
                    scaleX = scale
                    scaleY = scale
                    translationX = backProgress * 44f
                }
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    config = config,
                    serviceState = serviceState,
                    watchdogTripped = watchdogTripped,
                    rootGranted = rootGranted,
                    topPadding = contentTopPadding,
                    bottomPadding = contentBottomPadding,
                    onUpdateConfig = { app.updateConfig(it) },
                    onReenableWatchdog = {
                        app.clearWatchdogAndReenable()
                        restartUi()
                    },
                    onRecheckRoot = verifyRoot,
                    onRestartSystemUI = restartUi
                )
                1 -> {
                    when (customizeSubRoute) {
                        "statusbar" -> StatusBarScreen(
                            config = config,
                            topPadding = contentTopPadding,
                            bottomPadding = contentBottomPadding,
                            onBack = { customizeSubRoute = "" },
                            onUpdateConfig = { app.updateConfig(it) }
                        )
                        "island" -> DynamicIslandScreen(
                            config = config,
                            topPadding = contentTopPadding,
                            bottomPadding = contentBottomPadding,
                            onBack = { customizeSubRoute = "" },
                            onUpdateConfig = { app.updateConfig(it) }
                        )
                        "liquidglass" -> LiquidGlassScreen(
                            config = config,
                            topPadding = contentTopPadding,
                            bottomPadding = contentBottomPadding,
                            onBack = { customizeSubRoute = "" },
                            onUpdateConfig = { app.updateConfig(it) }
                        )
                        else -> CustomizeScreen(
                            config = config,
                            topPadding = contentTopPadding,
                            bottomPadding = contentBottomPadding,
                            onOpenStatusBar = { customizeSubRoute = "statusbar" },
                            onOpenDynamicIsland = { customizeSubRoute = "island" },
                            onOpenLiquidGlass = { customizeSubRoute = "liquidglass" }
                        )
                    }
                }
                else -> SettingsScreen(
                    config = config,
                    topPadding = contentTopPadding,
                    bottomPadding = contentBottomPadding,
                    onUpdateConfig = { app.updateConfig(it) }
                )
            }
        }

        FrozenTopBar(
            title = stringResource(R.string.app_name),
            versionLabel = "v${BuildConfig.VERSION_NAME}",
            actionIcon = Icons.Rounded.Refresh,
            actionContentDesc = stringResource(R.string.restart_systemui),
            backdropLayer = contentLayer,
            backdropTick = backdropTick,
            onActionClick = restartUi,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        TransiOSDock(
            tabs = tabs,
            selectedIndex = selectedTab,
            config = config,
            visible = dockVisible || !config.dockHideOnScroll,
            backdropLayer = contentLayer,
            backdropTick = backdropTick,
            onSelect = { idx ->
                if (idx == 1 && selectedTab == 1 && customizeSubRoute.isNotEmpty()) {
                    customizeSubRoute = ""
                } else {
                    selectedTab = idx
                }
                dockVisible = true
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}
