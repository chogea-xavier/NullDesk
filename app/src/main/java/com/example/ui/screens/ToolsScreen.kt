package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeckUpgrade
import com.example.model.NetworkNode
import com.example.model.NodeKind
import com.example.model.SimulatorUiState
import com.example.model.ToolSubTab
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeckBorder
import com.example.ui.theme.DeckElevated
import com.example.ui.theme.DeckSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ToolsScreen(
    state: SimulatorUiState,
    onSelectSubTab: (ToolSubTab) -> Unit,
    onSelectNode: (String) -> Unit,
    onQuickScan: (String) -> Unit,
    onQuickExploit: (String, Int) -> Unit,
    onCipherSolved: (String) -> Unit,
    onSignalTuned: (String) -> Unit,
    onPurchaseUpgrade: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetNodes = remember(state.nodes) { state.nodes.filter { it.kind == NodeKind.TARGET } }
    val activeNode = state.selectedNode?.takeIf { it.kind == NodeKind.TARGET } ?: targetNodes.first()

    Column(modifier = modifier.fillMaxSize()) {
        // Sub-tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                ToolSubTab.SCANNER to "SCANNER",
                ToolSubTab.CIPHER to "CIPHER",
                ToolSubTab.CRACKER to "CRACKER",
                ToolSubTab.UPGRADES to "UPGRADES",
            ).forEach { (tab, label) ->
                val selected = state.toolSubTab == tab
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tool_subtab_${tab.name.lowercase()}")
                        .clickable { onSelectSubTab(tab) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) PhosphorEmerald.copy(alpha = 0.16f) else DeckElevated,
                    border = BorderStroke(1.dp, if (selected) PhosphorEmerald else DeckBorder),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) PhosphorEmerald else TextSecondary)
                    }
                }
            }
        }

        // Target Selector Strip (for Scanner / Cipher / Cracker)
        if (state.toolSubTab != ToolSubTab.UPGRADES) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                targetNodes.forEach { n ->
                    val isSel = n.id == activeNode.id
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onSelectNode(n.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) TacticalCyan.copy(alpha = 0.18f) else DeckSurface,
                        border = BorderStroke(1.dp, if (isSel) TacticalCyan else DeckBorder),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = n.id.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) TacticalCyan else TextMuted,
                            )
                        }
                    }
                }
            }
        }

        when (state.toolSubTab) {
            ToolSubTab.SCANNER -> ScannerToolView(
                state = state,
                node = activeNode,
                onScan = { onQuickScan(activeNode.id) },
                onExploit = { port -> onQuickExploit(activeNode.id, port) },
                onOpenUpgrades = { onSelectSubTab(ToolSubTab.UPGRADES) },
            )
            ToolSubTab.CIPHER -> CipherMatrixGameView(
                node = activeNode,
                hapticsEnabled = state.settings.hapticsEnabled,
                onSolved = { onCipherSolved(activeNode.id) },
            )
            ToolSubTab.CRACKER -> CrackerAndSignalView(
                node = activeNode,
                hapticsEnabled = state.settings.hapticsEnabled,
                onSignalSolved = { onSignalTuned(activeNode.id) },
            )
            ToolSubTab.UPGRADES -> UpgradesShopView(
                credits = state.credits,
                upgrades = state.upgrades,
                onPurchase = onPurchaseUpgrade,
            )
        }
    }
}

@Composable
private fun ScannerToolView(
    state: SimulatorUiState,
    node: NetworkNode,
    onScan: () -> Unit,
    onExploit: (Int) -> Unit,
    onOpenUpgrades: () -> Unit,
) {
    val sweepAngle by rememberInfiniteTransition(label = "radar").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Canvas(modifier = Modifier.size(96.dp)) {
                        val center = Offset(size.width / 2, size.height / 2)
                        val r = size.minDimension / 2 - 4f
                        drawCircle(ObsidianVoid, r, center)
                        drawCircle(PhosphorEmerald.copy(alpha = 0.25f), r, center, style = Stroke(1.5f))
                        drawCircle(PhosphorEmerald.copy(alpha = 0.18f), r * 0.66f, center, style = Stroke(1f))
                        drawCircle(PhosphorEmerald.copy(alpha = 0.18f), r * 0.33f, center, style = Stroke(1f))
                        val rad = sweepAngle * (PI / 180.0)
                        val end = Offset(center.x + (cos(rad) * r).toFloat(), center.y + (sin(rad) * r).toFloat())
                        drawArc(
                            brush = Brush.sweepGradient(
                                0f to Color.Transparent,
                                0.2f to PhosphorEmerald.copy(alpha = 0.38f),
                                0.21f to Color.Transparent,
                            ),
                            startAngle = sweepAngle - 65f,
                            sweepAngle = 65f,
                            useCenter = true,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                        )
                        drawLine(PhosphorEmerald, center, end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        // Node blips
                        node.ports.forEachIndexed { idx, p ->
                            val a = (idx * 97 + 35) * (PI / 180.0)
                            val d = r * (0.4f + (idx % 3) * 0.2f)
                            drawCircle(
                                color = if (p.isExploited) PhosphorEmerald else WarningAmber,
                                radius = 4.dp.toPx(),
                                center = Offset(center.x + (cos(a) * d).toFloat(), center.y + (sin(a) * d).toFloat()),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(node.codename, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("${node.ip} • T${node.tier}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (node.isScanned) "${node.ports.count { it.isExploited }}/${node.ports.size} ports breached" else "Unscanned target",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (node.isScanned) PhosphorEmerald else WarningAmber,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onScan,
                            enabled = !state.isCommandBusy,
                            modifier = Modifier.fillMaxWidth().testTag("scanner_run_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianVoid),
                        ) {
                            Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (node.isScanned) "RESCAN" else "RUN SWEEP", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (state.activeScanProgress != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(state.activeScanLabel, style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { state.activeScanProgress },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = PhosphorEmerald,
                        trackColor = DeckBorder,
                    )
                }
            }
        }

        item {
            Text(
                text = "EXPLOIT MATRIX",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
            )
        }

        if (!node.isScanned) {
            item {
                TacticalCard(modifier = Modifier.fillMaxWidth(), borderColor = WarningAmber.copy(alpha = 0.5f)) {
                    Text(
                        text = "Run a port sweep to enumerate exposed services on ${node.codename}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarningAmber,
                    )
                }
            }
        } else {
            items(node.ports, key = { "${node.id}_${it.number}" }) { port ->
                val tool = state.upgrades.firstOrNull { it.id == port.requiredToolId }
                val unlocked = tool == null || tool.level > 0
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = DeckElevated,
                    border = BorderStroke(1.dp, if (port.isExploited) PhosphorEmerald.copy(alpha = 0.6f) else if (unlocked) DeckBorder else AlertCrimson.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${port.service} : ${port.number}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (port.isExploited) PhosphorEmerald else TextPrimary,
                                )
                                if (port.isExploited) StatusPill("PWNED", PhosphorEmerald)
                            }
                            Text(port.version, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "Tool: ${tool?.shortCode ?: "STD"}" + if (!unlocked) " (LOCKED)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) TacticalCyan else AlertCrimson,
                            )
                        }
                        if (port.isExploited) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Exploited", tint = PhosphorEmerald, modifier = Modifier.size(24.dp))
                        } else if (!unlocked) {
                            OutlinedButton(
                                onClick = onOpenUpgrades,
                                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                            ) {
                                Text("BUY", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            Button(
                                onClick = { onExploit(port.number) },
                                enabled = !state.isCommandBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = PhosphorEmerald, contentColor = ObsidianVoid),
                                modifier = Modifier.testTag("exploit_port_${port.number}"),
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("BREACH", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CipherMatrixGameView(
    node: NetworkNode,
    hapticsEnabled: Boolean,
    onSolved: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val hexPool = remember { listOf("1C", "55", "BD", "E9", "7A", "FF") }
    var seed by remember(node.id) { mutableIntStateOf(0) }

    val grid = remember(node.id, seed) {
        val rng = Random(node.id.hashCode() + seed * 101)
        List(4) { List(4) { hexPool[rng.nextInt(hexPool.size)] } }
    }
    // Build a guaranteed solvable target sequence of length 3 (row -> col -> row)
    val targetSeq = remember(grid) {
        val rng = Random(node.id.hashCode() + seed * 31 + 7)
        val c0 = rng.nextInt(4)
        val r1 = rng.nextInt(4).let { if (it == 0) 1 else it }
        val c2 = rng.nextInt(4).let { if (it == c0) (it + 1) % 4 else it }
        listOf(grid[0][c0], grid[r1][c0], grid[r1][c2])
    }

    val buffer = remember(node.id, seed) { mutableStateListOf<String>() }
    val usedCells = remember(node.id, seed) { mutableStateListOf<Pair<Int, Int>>() }
    var selectRowMode by remember(node.id, seed) { mutableStateOf(true) }
    var activeIndex by remember(node.id, seed) { mutableIntStateOf(0) }
    var gameStatus by remember(node.id, seed) { mutableStateOf("ACTIVE") } // ACTIVE, WON, FAIL
    var rewardClaimed by remember(node.id, seed) { mutableStateOf(false) }

    val maxBuffer = 5

    fun onPick(r: Int, c: Int) {
        if (gameStatus != "ACTIVE") return
        if (usedCells.contains(r to c)) return
        val allowed = if (selectRowMode) r == activeIndex else c == activeIndex
        if (!allowed) return

        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        buffer.add(grid[r][c])
        usedCells.add(r to c)
        selectRowMode = !selectRowMode
        activeIndex = if (selectRowMode) r else c

        val joined = buffer.joinToString("-")
        if (joined.contains(targetSeq.joinToString("-"))) {
            gameStatus = "WON"
            if (!rewardClaimed) {
                rewardClaimed = true
                onSolved()
            }
        } else if (buffer.size >= maxBuffer) {
            gameStatus = "FAIL"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = when {
                    node.isCipherBypassed || gameStatus == "WON" -> PhosphorEmerald.copy(alpha = 0.7f)
                    gameStatus == "FAIL" -> AlertCrimson.copy(alpha = 0.7f)
                    else -> TacticalCyan.copy(alpha = 0.5f)
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("HEX BREACH MATRIX", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    StatusPill(
                        text = if (node.isCipherBypassed) "BYPASSED" else if (selectRowMode) "ROW ${activeIndex + 1}" else "COL ${activeIndex + 1}",
                        color = if (node.isCipherBypassed || gameStatus == "WON") PhosphorEmerald else TacticalCyan,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Alternate picking from highlighted Row & Column to match the target sequence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Target Sequence + Buffer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("TARGET SEQUENCE", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            targetSeq.forEach { hex ->
                                StatusPill(hex, WarningAmber)
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("BUFFER ${buffer.size}/$maxBuffer", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 0 until maxBuffer) {
                                val v = buffer.getOrNull(i) ?: "--"
                                Text(
                                    text = v,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = if (v == "--") TextMuted else PhosphorEmerald,
                                    modifier = Modifier
                                        .background(ObsidianVoid, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4x4 Hex Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianVoid, MaterialTheme.shapes.large)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (r in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (c in 0 until 4) {
                            val used = usedCells.contains(r to c)
                            val allowed = gameStatus == "ACTIVE" && !used && if (selectRowMode) r == activeIndex else c == activeIndex
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.2f)
                                    .testTag("cipher_cell_${r}_${c}")
                                    .clickable(enabled = allowed) { onPick(r, c) },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    used -> DeckSurface
                                    allowed -> TacticalCyan.copy(alpha = 0.16f)
                                    else -> DeckElevated.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (allowed) 1.5.dp else 1.dp,
                                    color = when {
                                        used -> DeckBorder
                                        allowed -> TacticalCyan
                                        else -> DeckBorder.copy(alpha = 0.45f)
                                    },
                                ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (used) ".." else grid[r][c],
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = when {
                                            used -> TextMuted
                                            allowed -> PhosphorEmerald
                                            else -> TextSecondary.copy(alpha = 0.55f)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Status / Reset button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (gameStatus == "WON") {
                    Text(
                        text = "SEQUENCE MATCHED — +200 CR & LOCK BYPASSED",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhosphorEmerald,
                        modifier = Modifier.weight(1f),
                    )
                } else if (gameStatus == "FAIL") {
                    Text(
                        text = "BUFFER FULL — Sequence missed. Retry!",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlertCrimson,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Text(
                        text = "Target node: ${node.codename}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedButton(
                    onClick = { seed++ },
                    border = BorderStroke(1.dp, TacticalCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TacticalCyan),
                    modifier = Modifier.testTag("cipher_reset_btn"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("NEW GRID", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun CrackerAndSignalView(
    node: NetworkNode,
    hapticsEnabled: Boolean,
    onSignalSolved: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val targetPass = node.plainPassword.ifBlank { "PULSE" }

    // Brute force demo state
    var bruteRunning by remember(node.id) { mutableStateOf(false) }
    var bruteDone by remember(node.id) { mutableStateOf(node.isPasswordCracked) }
    var bruteDisplay by remember(node.id) { mutableStateOf(if (node.isPasswordCracked) targetPass else "*".repeat(targetPass.length)) }
    val charset = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

    LaunchedEffect(bruteRunning, node.id) {
        if (!bruteRunning) return@LaunchedEffect
        val chars = CharArray(targetPass.length) { '*' }
        for (idx in targetPass.indices) {
            for (spin in 0..8) {
                chars[idx] = charset.random()
                bruteDisplay = String(chars)
                delay(55L)
            }
            chars[idx] = targetPass[idx]
            bruteDisplay = String(chars)
        }
        bruteRunning = false
        bruteDone = true
    }

    // Signal Waveform Tuner mini-game
    val targetFreq = remember(node.id) { 2.2f + (abs(node.id.hashCode()) % 18) * 0.1f }
    val targetAmp = remember(node.id) { 0.45f + (abs(node.id.hashCode() / 7) % 10) * 0.04f }
    var userFreq by remember(node.id) { mutableFloatStateOf(1.6f) }
    var userAmp by remember(node.id) { mutableFloatStateOf(0.85f) }
    var waveSolved by remember(node.id) { mutableStateOf(false) }

    val wavePhase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    val matchPct = remember(userFreq, userAmp, targetFreq, targetAmp) {
        val fErr = (abs(userFreq - targetFreq) / 2.5f).coerceIn(0f, 1f)
        val aErr = (abs(userAmp - targetAmp) / 0.6f).coerceIn(0f, 1f)
        ((1f - (fErr * 0.6f + aErr * 0.4f)) * 100f).roundToInt().coerceIn(0, 100)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Brute Force Simulator Card
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Password, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                        Text("HASH BRUTE-FORCER", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    StatusPill(if (bruteDone) "CRACKED" else "LOCKED", if (bruteDone) PhosphorEmerald else WarningAmber)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(node.passwordHash.ifBlank { "SHA256::SIMULATED_KEY" }, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianVoid, RoundedCornerShape(10.dp))
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bruteDisplay.toCharArray().joinToString("  "),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = 2.sp,
                        color = if (bruteDone) PhosphorEmerald else TacticalCyan,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { bruteRunning = true },
                    enabled = !bruteRunning,
                    modifier = Modifier.fillMaxWidth().testTag("cracker_run_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = ObsidianVoid),
                ) {
                    Text(if (bruteDone) "RE-RUN DICTIONARY ATTACK" else if (bruteRunning) "CRACKING..." else "LAUNCH CRACK", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Signal Frequency Tuner Card
        item {
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (matchPct >= 92 || waveSolved) PhosphorEmerald else DeckBorder,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("SIGNAL FREQUENCY TUNER", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    StatusPill("SYNC $matchPct%", if (matchPct >= 92) PhosphorEmerald else TacticalCyan)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Match the cyan carrier wave to the emerald target wave (≥ 92% sync) to earn +180 CR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianVoid),
                ) {
                    val midY = size.height / 2
                    val targetPath = Path()
                    val userPath = Path()
                    val steps = 80
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = t * size.width
                        val ty = midY + sin(t * targetFreq * 2 * PI + wavePhase).toFloat() * (size.height * 0.36f * targetAmp)
                        val uy = midY + sin(t * userFreq * 2 * PI + wavePhase).toFloat() * (size.height * 0.36f * userAmp)
                        if (i == 0) {
                            targetPath.moveTo(x, ty)
                            userPath.moveTo(x, uy)
                        } else {
                            targetPath.lineTo(x, ty)
                            userPath.lineTo(x, uy)
                        }
                    }
                    drawLine(DeckBorder, Offset(0f, midY), Offset(size.width, midY), 1f)
                    drawPath(targetPath, PhosphorEmerald.copy(alpha = 0.65f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(userPath, if (matchPct >= 92) PhosphorEmerald else TacticalCyan, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("FREQUENCY: ${"%.1f".format(userFreq)} GHz", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                Slider(
                    value = userFreq,
                    onValueChange = { userFreq = it },
                    valueRange = 1.0f..4.5f,
                    colors = SliderDefaults.colors(thumbColor = TacticalCyan, activeTrackColor = TacticalCyan, inactiveTrackColor = DeckBorder),
                )
                Text("AMPLITUDE: ${(userAmp * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = PhosphorEmerald)
                Slider(
                    value = userAmp,
                    onValueChange = { userAmp = it },
                    valueRange = 0.25f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = PhosphorEmerald, activeTrackColor = PhosphorEmerald, inactiveTrackColor = DeckBorder),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        if (matchPct >= 92 && !waveSolved) {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            waveSolved = true
                            onSignalSolved()
                        }
                    },
                    enabled = matchPct >= 92 && !waveSolved,
                    modifier = Modifier.fillMaxWidth().testTag("signal_lock_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorEmerald, contentColor = ObsidianVoid),
                ) {
                    Text(
                        text = if (waveSolved) "CARRIER LOCKED (+180 CR)" else if (matchPct >= 92) "LOCK CARRIER SIGNAL" else "ALIGN WAVES (NEED 92%)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpgradesShopView(
    credits: Int,
    upgrades: List<DeckUpgrade>,
    onPurchase: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth(), borderColor = PhosphorEmerald.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = PhosphorEmerald, modifier = Modifier.size(20.dp))
                        Text("CYBER-DECK RIG SHOP", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text("$credits CR", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PhosphorEmerald)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Spend fictional simulation credits earned from contracts & exfils.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        items(upgrades, key = { it.id }) { up ->
            val canAfford = credits >= up.nextCost && !up.isMaxed
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = DeckElevated,
                border = BorderStroke(1.dp, if (up.isMaxed) PhosphorEmerald.copy(alpha = 0.5f) else DeckBorder),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(up.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            StatusPill(up.shortCode, TacticalCyan)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(up.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(up.effectLabel, style = MaterialTheme.typography.labelSmall, color = PhosphorEmerald)
                            Text("LV ${up.level}/${up.maxLevel}", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                        }
                    }

                    if (up.isMaxed) {
                        StatusPill("MAX", PhosphorEmerald)
                    } else {
                        Button(
                            onClick = { onPurchase(up.id) },
                            enabled = canAfford,
                            modifier = Modifier.testTag("upgrade_buy_${up.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhosphorEmerald,
                                contentColor = ObsidianVoid,
                                disabledContainerColor = DeckSurface,
                                disabledContentColor = TextMuted,
                            ),
                        ) {
                            Icon(if (canAfford) Icons.Rounded.ShoppingCart else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${up.nextCost}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
