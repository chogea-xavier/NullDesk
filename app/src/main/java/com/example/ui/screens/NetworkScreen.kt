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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NetSubTab
import com.example.model.NetworkNode
import com.example.model.NodeKind
import com.example.model.NodeStatus
import com.example.model.PacketFrame
import com.example.model.SimulatorUiState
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
import kotlin.math.hypot

@Composable
fun NetworkScreen(
    state: SimulatorUiState,
    onSelectSubTab: (NetSubTab) -> Unit,
    onSelectNode: (String) -> Unit,
    onToggleProxy: (String) -> Unit,
    onQuickScan: (String) -> Unit,
    onLaunchInTerminal: (String) -> Unit,
    onSetPacketFilter: (String) -> Unit,
    onSelectPacket: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Sub-tab switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubTabChip(
                label = "TOPOLOGY MAP",
                selected = state.netSubTab == NetSubTab.TOPOLOGY,
                onClick = { onSelectSubTab(NetSubTab.TOPOLOGY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("net_subtab_topology"),
            )
            SubTabChip(
                label = "PACKET SNIFFER",
                selected = state.netSubTab == NetSubTab.SNIFFER,
                onClick = { onSelectSubTab(NetSubTab.SNIFFER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("net_subtab_sniffer"),
            )
        }

        if (state.netSubTab == NetSubTab.TOPOLOGY) {
            TopologyView(
                state = state,
                onSelectNode = onSelectNode,
                onToggleProxy = onToggleProxy,
                onQuickScan = onQuickScan,
                onLaunchInTerminal = onLaunchInTerminal,
            )
        } else {
            PacketSnifferView(
                state = state,
                onSetFilter = onSetPacketFilter,
                onSelectPacket = onSelectPacket,
            )
        }
    }
}

@Composable
private fun SubTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PhosphorEmerald.copy(alpha = 0.16f) else DeckElevated,
        border = BorderStroke(1.dp, if (selected) PhosphorEmerald else DeckBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) PhosphorEmerald else TextSecondary,
            )
        }
    }
}

@Composable
private fun TopologyView(
    state: SimulatorUiState,
    onSelectNode: (String) -> Unit,
    onToggleProxy: (String) -> Unit,
    onQuickScan: (String) -> Unit,
    onLaunchInTerminal: (String) -> Unit,
) {
    val packetPhase by rememberInfiniteTransition(label = "netFlow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "flowPhase",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Interactive Canvas Graph
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .testTag("network_topology_canvas"),
                shape = MaterialTheme.shapes.extraLarge,
                color = ObsidianVoid,
                border = BorderStroke(1.dp, DeckBorder),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(state.nodes) {
                                detectTapGestures { offset ->
                                    val closest = state.nodes.minByOrNull { n ->
                                        val px = n.mapX * size.width
                                        val py = n.mapY * size.height
                                        hypot(px - offset.x, py - offset.y)
                                    }
                                    if (closest != null) {
                                        val dist = hypot(
                                            closest.mapX * size.width - offset.x,
                                            closest.mapY * size.height - offset.y,
                                        )
                                        if (dist < 110f) onSelectNode(closest.id)
                                    }
                                }
                            },
                    ) {
                        // Grid background
                        val gridStep = 36.dp.toPx()
                        var x = 0f
                        while (x < size.width) {
                            drawLine(Color(0x1100D4FF), Offset(x, 0f), Offset(x, size.height), 1f)
                            x += gridStep
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(Color(0x1100D4FF), Offset(0f, y), Offset(size.width, y), 1f)
                            y += gridStep
                        }

                        val byId = state.nodes.associateBy { it.id }
                        val drawnPairs = mutableSetOf<String>()

                        state.nodes.forEach { node ->
                            val start = Offset(node.mapX * size.width, node.mapY * size.height)
                            node.neighbors.forEach { nid ->
                                val key = listOf(node.id, nid).sorted().joinToString("-")
                                if (!drawnPairs.add(key)) return@forEach
                                val other = byId[nid] ?: return@forEach
                                val end = Offset(other.mapX * size.width, other.mapY * size.height)

                                val isProxyActive = (node.id == "localhost" && state.proxyChain.contains(other.id)) ||
                                    (other.id == "localhost" && state.proxyChain.contains(node.id)) ||
                                    (state.proxyChain.contains(node.id) && state.proxyChain.contains(other.id))
                                val isTargetLink = state.connectedNodeId == node.id || state.connectedNodeId == other.id

                                drawLine(
                                    color = when {
                                        isTargetLink -> PhosphorEmerald.copy(alpha = 0.85f)
                                        isProxyActive -> TacticalCyan.copy(alpha = 0.72f)
                                        else -> Color(0xFF1D3546)
                                    },
                                    start = start,
                                    end = end,
                                    strokeWidth = if (isProxyActive || isTargetLink) 2.5.dp.toPx() else 1.4.dp.toPx(),
                                    pathEffect = if (!isProxyActive && !isTargetLink) PathEffect.dashPathEffect(floatArrayOf(8f, 8f)) else null,
                                )

                                // Moving packet dot along active lines
                                if (isProxyActive || isTargetLink) {
                                    val px = start.x + (end.x - start.x) * packetPhase
                                    val py = start.y + (end.y - start.y) * packetPhase
                                    drawCircle(
                                        color = if (isTargetLink) PhosphorEmerald else TacticalCyan,
                                        radius = 4.dp.toPx(),
                                        center = Offset(px, py),
                                    )
                                }
                            }
                        }

                        // Nodes
                        state.nodes.forEach { node ->
                            val center = Offset(node.mapX * size.width, node.mapY * size.height)
                            val isSelected = node.id == state.selectedNodeId
                            val isProxied = state.proxyChain.contains(node.id)
                            val color = nodeColor(node, isProxied)

                            if (isSelected) {
                                drawCircle(
                                    color = color.copy(alpha = 0.25f),
                                    radius = 22.dp.toPx(),
                                    center = center,
                                )
                                drawCircle(
                                    color = color,
                                    radius = 18.dp.toPx(),
                                    center = center,
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }

                            drawCircle(
                                color = ObsidianVoid,
                                radius = 12.dp.toPx(),
                                center = center,
                            )
                            drawCircle(
                                color = color,
                                radius = 12.dp.toPx(),
                                center = center,
                                style = Stroke(width = 2.4.dp.toPx()),
                            )
                            drawCircle(
                                color = color.copy(alpha = if (node.status == NodeStatus.BREACHED || node.status == NodeStatus.ROOT) 0.9f else 0.45f),
                                radius = 5.dp.toPx(),
                                center = center,
                            )
                        }
                    }

                    // Legend overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill("PROXY ${state.proxyChain.size}/3", TacticalCyan)
                        StatusPill("TAP NODE", TextMuted)
                    }
                }
            }
        }

        // Selected Node Detail Panel
        state.selectedNode?.let { node ->
            item {
                NodeInspectorCard(
                    node = node,
                    isInProxyChain = state.proxyChain.contains(node.id),
                    isConnected = state.connectedNodeId == node.id,
                    onToggleProxy = { onToggleProxy(node.id) },
                    onQuickScan = { onQuickScan(node.id) },
                    onLaunchInTerminal = { onLaunchInTerminal(node.id) },
                )
            }
        }

        // Quick Node Roster
        item {
            Text(
                text = "ALL NETWORK NODES",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        items(state.nodes.filter { it.kind != NodeKind.LOCALHOST }, key = { it.id }) { node ->
            val isSelected = node.id == state.selectedNodeId
            val isProxied = state.proxyChain.contains(node.id)
            val accent = nodeColor(node, isProxied)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("node_row_${node.id}")
                    .clickable { onSelectNode(node.id) },
                shape = MaterialTheme.shapes.medium,
                color = if (isSelected) DeckElevated else DeckSurface,
                border = BorderStroke(1.dp, if (isSelected) accent else DeckBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = node.codename,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Text(
                            text = "${node.ip} • ${node.region}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                    StatusPill(
                        text = when {
                            node.kind == NodeKind.PROXY && isProxied -> "ROUTED"
                            node.kind == NodeKind.PROXY -> "RELAY"
                            else -> node.status.name
                        },
                        color = accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun NodeInspectorCard(
    node: NetworkNode,
    isInProxyChain: Boolean,
    isConnected: Boolean,
    onToggleProxy: () -> Unit,
    onQuickScan: () -> Unit,
    onLaunchInTerminal: () -> Unit,
) {
    val accent = nodeColor(node, isInProxyChain)
    TacticalCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = accent.copy(alpha = 0.6f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.codename,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "${node.ip} • ${node.organization}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            StatusPill(
                text = if (isConnected) "LINKED" else if (node.kind == NodeKind.PROXY && isInProxyChain) "ACTIVE HOP" else node.status.name,
                color = accent,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "TIER ${node.tier}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Text(
                text = "ICE ${node.firewallStrength}%",
                style = MaterialTheme.typography.labelSmall,
                color = WarningAmber,
            )
            Text(
                text = "REGION ${node.region}",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalCyan,
            )
        }

        if (node.ports.isNotEmpty() && node.isScanned) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                node.ports.forEach { port ->
                    StatusPill(
                        text = "${port.service}:${port.number}" + if (port.isExploited) " ✓" else "",
                        color = if (port.isExploited) PhosphorEmerald else WarningAmber,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (node.kind) {
                NodeKind.PROXY -> {
                    Button(
                        onClick = onToggleProxy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("net_toggle_proxy_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isInProxyChain) DeckSurface else TacticalCyan,
                            contentColor = if (isInProxyChain) AlertCrimson else ObsidianVoid,
                        ),
                        border = if (isInProxyChain) BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)) else null,
                    ) {
                        Icon(Icons.Rounded.AltRoute, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isInProxyChain) "REMOVE BOUNCE HOP" else "ADD TO PROXY CHAIN",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                NodeKind.TARGET -> {
                    OutlinedButton(
                        onClick = onQuickScan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("net_scan_node_btn"),
                        border = BorderStroke(1.dp, TacticalCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TacticalCyan),
                    ) {
                        Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (node.isScanned) "RESCAN" else "SCAN", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onLaunchInTerminal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("net_connect_term_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhosphorEmerald,
                            contentColor = ObsidianVoid,
                        ),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OPEN TERM", style = MaterialTheme.typography.labelMedium)
                    }
                }
                NodeKind.LOCALHOST -> Unit
            }
        }
    }
}

@Composable
private fun PacketSnifferView(
    state: SimulatorUiState,
    onSetFilter: (String) -> Unit,
    onSelectPacket: (Long?) -> Unit,
) {
    val filters = listOf("ALL", "TCP", "TLS", "UDP", "DNS", "ICE")
    val filtered = state.packets.filter { state.packetFilter == "ALL" || it.protocol == state.packetFilter }
    val selected = filtered.firstOrNull { it.id == state.selectedPacketId }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            filters.forEach { proto ->
                val active = state.packetFilter == proto
                val color = protocolColor(proto)
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("packet_filter_$proto")
                        .clickable { onSetFilter(proto) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) color.copy(alpha = 0.16f) else DeckElevated,
                    border = BorderStroke(1.dp, if (active) color else DeckBorder),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(proto, style = MaterialTheme.typography.labelMedium, color = if (active) color else TextSecondary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        selected?.let { pkt ->
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = protocolColor(pkt.protocol).copy(alpha = 0.7f),
                contentPadding = 12.dp,
            ) {
                Text(
                    text = "FRAME #${pkt.id} • ${pkt.protocol} • ${pkt.lengthBytes}B",
                    style = MaterialTheme.typography.labelMedium,
                    color = protocolColor(pkt.protocol),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${pkt.sourceIp} → ${pkt.destIp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                )
                Text(
                    text = "HEX: ${pkt.hexPreview}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = PhosphorEmerald,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filtered, key = { it.id }) { pkt ->
                PacketRow(
                    packet = pkt,
                    isSelected = pkt.id == state.selectedPacketId,
                    onClick = { onSelectPacket(if (pkt.id == state.selectedPacketId) null else pkt.id) },
                )
            }
        }
    }
}

@Composable
private fun PacketRow(
    packet: PacketFrame,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val color = protocolColor(packet.protocol)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) DeckElevated else DeckSurface,
        border = BorderStroke(1.dp, if (packet.flagged) AlertCrimson.copy(alpha = 0.55f) else if (isSelected) color else DeckBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(packet.protocol, color)
                    Text(
                        text = "${packet.sourceIp} → ${packet.destIp}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${packet.lengthBytes}B",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${packet.timestamp}  ${packet.info}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = if (packet.flagged) WarningAmber else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun nodeColor(node: NetworkNode, isProxied: Boolean): Color = when {
    node.kind == NodeKind.LOCALHOST -> PhosphorEmerald
    node.kind == NodeKind.PROXY && isProxied -> TacticalCyan
    node.kind == NodeKind.PROXY -> TextSecondary
    node.status == NodeStatus.ROOT -> PhosphorEmerald
    node.status == NodeStatus.BREACHED -> PhosphorEmerald
    node.status == NodeStatus.SCANNED -> WarningAmber
    else -> AlertCrimson
}

private fun protocolColor(proto: String): Color = when (proto) {
    "TLS" -> PhosphorEmerald
    "TCP" -> TacticalCyan
    "UDP" -> TextSecondary
    "DNS" -> WarningAmber
    "ICE" -> AlertCrimson
    else -> PhosphorEmerald
}
