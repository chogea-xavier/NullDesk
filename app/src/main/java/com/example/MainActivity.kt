package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Terminal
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.SimTab
import com.example.model.SimulatorUiState
import com.example.model.ToolSubTab
import com.example.ui.components.MatrixRainOverlay
import com.example.ui.components.ScanlineOverlay
import com.example.ui.components.SimHudHeader
import com.example.ui.components.StatusToastBanner
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.OpsDashboardScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.DeckBorder
import com.example.ui.theme.DeckSurface
import com.example.ui.theme.NullDeckTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.PhosphorEmeraldContainer
import com.example.ui.theme.TextMuted
import com.example.viewmodel.SimulatorViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: SimulatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            NullDeckTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                NullDeckAppShell(state = state, viewModel = viewModel)
            }
        }
    }
}

private data class NavEntry(
    val tab: SimTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navEntries = listOf(
    NavEntry(SimTab.OPS, R.string.nav_ops, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavEntry(SimTab.TERMINAL, R.string.nav_terminal, Icons.Rounded.Terminal, Icons.Outlined.Terminal),
    NavEntry(SimTab.NETWORK, R.string.nav_network, Icons.Rounded.Hub, Icons.Outlined.Hub),
    NavEntry(SimTab.TOOLS, R.string.nav_tools, Icons.Rounded.Build, Icons.Outlined.Build),
    NavEntry(SimTab.FILES, R.string.nav_files, Icons.Rounded.Folder, Icons.Outlined.Folder),
)

@Composable
private fun NullDeckAppShell(
    state: SimulatorUiState,
    viewModel: SimulatorViewModel,
) {
    BackHandler(enabled = state.matrixRain.active || state.activeTab != SimTab.OPS) {
        if (state.matrixRain.active) {
            viewModel.triggerMatrixRain(false)
        } else {
            viewModel.selectTab(SimTab.OPS)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    NavigationRail(
                        containerColor = DeckSurface,
                        contentColor = PhosphorEmerald,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        navEntries.forEach { entry ->
                            val selected = state.activeTab == entry.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(entry.tab) },
                                modifier = Modifier.testTag("nav_${entry.tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = stringResource(entry.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(entry.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PhosphorEmerald,
                                    selectedTextColor = PhosphorEmerald,
                                    indicatorColor = PhosphorEmeraldContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 860.dp),
                        ) {
                            SimHudHeader(state = state)
                            HorizontalDivider(color = DeckBorder)
                            StatusToastBanner(
                                message = state.statusBanner,
                                onDismiss = viewModel::dismissBanner,
                            )
                            ScreenContentHost(
                                state = state,
                                viewModel = viewModel,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = ObsidianVoid,
                    contentWindowInsets = WindowInsets.navigationBars,
                    topBar = {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            SimHudHeader(state = state)
                            HorizontalDivider(color = DeckBorder)
                        }
                    },
                    bottomBar = {
                        Column {
                            HorizontalDivider(color = DeckBorder)
                            NavigationBar(
                                containerColor = DeckSurface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                navEntries.forEach { entry ->
                                    val selected = state.activeTab == entry.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(entry.tab) },
                                        modifier = Modifier.testTag("nav_${entry.tab.route}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                                contentDescription = stringResource(entry.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(entry.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = PhosphorEmerald,
                                            selectedTextColor = PhosphorEmerald,
                                            indicatorColor = PhosphorEmeraldContainer,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted,
                                        ),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        ScreenContentHost(
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize(),
                        )
                        StatusToastBanner(
                            message = state.statusBanner,
                            onDismiss = viewModel::dismissBanner,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
            }
        }

        if (state.settings.scanlinesEnabled) {
            ScanlineOverlay()
        }

        AnimatedVisibility(
            visible = state.matrixRain.active,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            MatrixRainOverlay(
                onDismiss = { viewModel.triggerMatrixRain(false) },
            )
        }
    }
}

@Composable
private fun ScreenContentHost(
    state: SimulatorUiState,
    viewModel: SimulatorViewModel,
    modifier: Modifier = Modifier,
) {
    Crossfade(
        targetState = state.activeTab,
        label = "tabCrossfade",
        modifier = modifier,
    ) { tab ->
        when (tab) {
            SimTab.OPS -> OpsDashboardScreen(
                state = state,
                onSelectMission = viewModel::selectMission,
                onOpenTab = viewModel::selectTab,
                onOpenCipherLab = {
                    viewModel.selectToolSubTab(ToolSubTab.CIPHER)
                    viewModel.selectTab(SimTab.TOOLS)
                },
                onLaunchTargetInTerminal = viewModel::launchNodeInTerminal,
                onToggleFreeplay = { viewModel.updateSettings(freeplayMode = it) },
            )
            SimTab.TERMINAL -> TerminalScreen(
                state = state,
                onSubmitCommand = viewModel::submitCommand,
                onClear = viewModel::clearTerminal,
            )
            SimTab.NETWORK -> NetworkScreen(
                state = state,
                onSelectSubTab = viewModel::selectNetSubTab,
                onSelectNode = viewModel::selectNode,
                onToggleProxy = viewModel::toggleProxyNode,
                onQuickScan = viewModel::runQuickScan,
                onLaunchInTerminal = viewModel::launchNodeInTerminal,
                onSetPacketFilter = viewModel::setPacketFilter,
                onSelectPacket = viewModel::selectPacket,
            )
            SimTab.TOOLS -> ToolsScreen(
                state = state,
                onSelectSubTab = viewModel::selectToolSubTab,
                onSelectNode = viewModel::selectNode,
                onQuickScan = viewModel::runQuickScan,
                onQuickExploit = viewModel::runQuickExploit,
                onCipherSolved = viewModel::onCipherSolved,
                onSignalTuned = viewModel::onSignalTuned,
                onPurchaseUpgrade = viewModel::purchaseUpgrade,
            )
            SimTab.FILES -> FilesScreen(
                state = state,
                onSelectSubTab = viewModel::selectFilesSubTab,
                onUpdateCallsign = { viewModel.updateSettings(operatorCallsign = it) },
                onToggleHaptics = { viewModel.updateSettings(hapticsEnabled = it) },
                onToggleScanlines = { viewModel.updateSettings(scanlinesEnabled = it) },
                onToggleFastTyping = { viewModel.updateSettings(fastTyping = it) },
                onResetSimulator = viewModel::resetSimulator,
            )
        }
    }
}
