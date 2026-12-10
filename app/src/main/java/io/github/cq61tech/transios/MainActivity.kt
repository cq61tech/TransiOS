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
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import io.github.cq61tech.transios.ui.DockTabItem
import io.github.cq61tech.transios.ui.FrozenTopBar
import io.github.cq61tech.transios.ui.HomeScreen
import io.github.cq61tech.transios.ui.IosColors
import io.github.cq61tech.transios.ui.SettingsScreen
import io.github.cq61tech.transios.ui.StatusBarScreen
import io.github.cq61tech.transios.ui.TransiOSDock
import io.github.cq61tech.transios.util.RootShell
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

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

    var selectedTab by remember { mutableIntStateOf(0) }
    var dockVisible by remember { mutableStateOf(true) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backdropTick by remember { mutableLongStateOf(0L) }

    val contentLayer = rememberGraphicsLayer()

    LaunchedEffect(selectedTab, config, serviceState, watchdogTripped, backProgress) {
        backdropTick++
    }

    PredictiveBackHandler(enabled = selectedTab != 0) { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
            backProgress = 0f
            selectedTab = 0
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
        DockTabItem(stringResource(R.string.tab_statusbar), Icons.Rounded.SignalCellularAlt),
        DockTabItem(stringResource(R.string.tab_settings), Icons.Rounded.Settings)
    )

    val restartUi: () -> Unit = {
        scope.launch(Dispatchers.IO) {
            RootShell.restartSystemUI()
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
                    topPadding = contentTopPadding,
                    bottomPadding = contentBottomPadding,
                    onUpdateConfig = { app.updateConfig(it) },
                    onReenableWatchdog = {
                        app.clearWatchdogAndReenable()
                        restartUi()
                    },
                    onRestartSystemUI = restartUi
                )
                1 -> StatusBarScreen(
                    config = config,
                    topPadding = contentTopPadding,
                    bottomPadding = contentBottomPadding,
                    onUpdateConfig = { app.updateConfig(it) }
                )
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
                selectedTab = idx
                dockVisible = true
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}
