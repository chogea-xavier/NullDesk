package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MissionContract
import com.example.model.SimTab
import com.example.model.SimulatorUiState
import com.example.model.ToolSubTab
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeckBorder
import com.example.ui.theme.DeckElevated
import com.example.ui.theme.DeckSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PhosphorEmerald
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt

@Composable
fun OpsDashboardScreen(
    state: SimulatorUiState,
    onSelectMission: (String) -> Unit,
    onOpenTab: (SimTab) -> Unit,
    onOpenCipherLab: () -> Unit,
    onLaunchTargetInTerminal: (String) -> Unit,
    onToggleFreeplay: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeMission = state.activeMission

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp),
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.35f)),
                color = DeckSurface,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_deck_hero_1797723160706),
                        contentDescription = stringResource(R.string.cd_deck_hero),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianVoid.copy(alpha = 0.96f),
                                        ObsidianVoid.copy(alpha = 0.80f),
                                        ObsidianVoid.copy(alpha = 0.20f),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            StatusPill(
                                text = "LVL ${state.rankLevel} • ${state.rankTitle}",
                                color = PhosphorEmerald,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.settings.operatorCallsign,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${state.breachedNodesCount}/${state.totalTargetNodes} sectors breached • ${state.completedMissionsCount}/${state.missions.size} ops",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(0.68f),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "XP ${state.xpIntoRank}/${state.xpForNextRank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhosphorEmerald,
                                )
                                Text(
                                    text = "${((state.xpIntoRank.toFloat() / state.xpForNextRank) * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { (state.xpIntoRank.toFloat() / state.xpForNextRank).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = PhosphorEmerald,
                                trackColor = DeckBorder,
                            )
                        }
                    }
                }
            }
        }

        // Live Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(
                    label = "CPU LOAD",
                    value = "${(state.cpuLoad * 100).roundToInt()}%",
                    accent = TacticalCyan,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "SIGNAL",
                    value = "${state.signalDb} dB",
                    accent = PhosphorEmerald,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "STEALTH",
                    value = "${(100 - state.stealthMultiplier * 100).roundToInt()}%",
                    accent = WarningAmber,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "PROXIES",
                    value = "${state.proxyChain.size}/3",
                    accent = PhosphorEmerald,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Telemetry Sparkline + Quick Launch
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "SYNTHETIC TRAFFIC TELEMETRY",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalCyan,
                    )
                    Text(
                        text = "${state.stats.packetsCaptured} frames",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                SparklineChart(
                    values = state.telemetryHistory,
                    lineColor = PhosphorEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onOpenTab(SimTab.TERMINAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ops_open_terminal_btn"),
                        border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PhosphorEmerald),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TERM", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onOpenTab(SimTab.NETWORK) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ops_open_net_btn"),
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TacticalCyan),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("NETMAP", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onOpenCipherLab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ops_open_cipher_btn"),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CIPHER", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Active Mission Card
        if (activeMission != null) {
            item {
                ActiveMissionCard(
                    mission = activeMission,
                    onEngage = { onLaunchTargetInTerminal(activeMission.targetNodeId) },
                )
            }
        }

        // Sandbox Freeplay Toggle
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Sandbox Freeplay Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Pause active trace lockouts for relaxed terminal exploration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.settings.freeplayMode,
                        onCheckedChange = onToggleFreeplay,
                        modifier = Modifier.testTag("ops_freeplay_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = PhosphorEmerald,
                            uncheckedTrackColor = DeckSurface,
                            uncheckedBorderColor = DeckBorder,
                        ),
                    )
                }
            }
        }

        // Mission Contracts Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "OPERATION CONTRACTS",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                Text(
                    text = "${state.completedMissionsCount}/${state.missions.size} COMPLETE",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhosphorEmerald,
                )
            }
        }

        // Mission Contract Rows
        items(state.missions, key = { it.id }) { mission ->
            val isSelected = mission.id == state.activeMissionId
            val doneSteps = mission.steps.count { it.completed }
            val diffColor = when (mission.difficulty) {
                "EASY" -> PhosphorEmerald
                "MEDIUM" -> TacticalCyan
                "HARD" -> WarningAmber
                else -> AlertCrimson
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mission_card_${mission.id}")
                    .clickable { onSelectMission(mission.id) },
                shape = MaterialTheme.shapes.medium,
                color = if (isSelected) DeckElevated else DeckSurface,
                border = BorderStroke(
                    1.dp,
                    when {
                        mission.isCompleted -> PhosphorEmerald.copy(alpha = 0.45f)
                        isSelected -> TacticalCyan
                        else -> DeckBorder
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = when {
                            mission.isCompleted -> Icons.Rounded.CheckCircle
                            isSelected -> Icons.AutoMirrored.Rounded.ArrowForward
                            else -> Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        tint = when {
                            mission.isCompleted -> PhosphorEmerald
                            isSelected -> TacticalCyan
                            else -> TextMuted
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${mission.code} • ${mission.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${mission.difficulty} • $doneSteps/${mission.steps.size} steps • +${mission.rewardCredits} CR",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (mission.isCompleted) PhosphorEmerald else diffColor,
                        )
                    }
                    StatusPill(
                        text = if (mission.isCompleted) "DONE" else if (isSelected) "ACTIVE" else "SELECT",
                        color = if (mission.isCompleted) PhosphorEmerald else if (isSelected) TacticalCyan else TextMuted,
                    )
                }
            }
        }

        // Simulation Disclaimer Footer
        item {
            Text(
                text = stringResource(R.string.disclaimer_footer),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = DeckElevated,
        border = BorderStroke(1.dp, DeckBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ActiveMissionCard(
    mission: MissionContract,
    onEngage: () -> Unit,
) {
    TacticalCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = TacticalCyan.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                text = "${mission.code} • ${mission.difficulty}",
                color = if (mission.isCompleted) PhosphorEmerald else TacticalCyan,
            )
            Text(
                text = "+${mission.rewardCredits} CR  +${mission.rewardXp} XP",
                style = MaterialTheme.typography.labelSmall,
                color = WarningAmber,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = mission.title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = mission.briefing,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        mission.steps.forEach { step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = if (step.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (step.completed) PhosphorEmerald else TextMuted,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (step.completed) FontWeight.Normal else FontWeight.Medium,
                        ),
                        color = if (step.completed) PhosphorEmerald else TextPrimary,
                    )
                    if (!step.completed) {
                        Text(
                            text = step.hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onEngage,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ops_engage_target_btn"),
            colors = ButtonDefaults.buttonColors(
                containerColor = PhosphorEmerald,
                contentColor = ObsidianVoid,
            ),
        ) {
            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (mission.isCompleted) "REVISIT TARGET IN TERM" else "ENGAGE ${mission.targetNodeId.uppercase()}",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
