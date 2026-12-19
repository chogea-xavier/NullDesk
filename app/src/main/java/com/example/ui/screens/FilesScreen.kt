package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FilesSubTab
import com.example.model.SimulatorUiState
import com.example.model.VirtualFile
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

@Composable
fun FilesScreen(
    state: SimulatorUiState,
    onSelectSubTab: (FilesSubTab) -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleScanlines: (Boolean) -> Unit,
    onToggleFastTyping: (Boolean) -> Unit,
    onResetSimulator: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                FilesSubTab.LOOT to "LOOT (${state.exfiltratedFiles.size})",
                FilesSubTab.LOGS to "LOGS",
                FilesSubTab.DOSSIER to "DOSSIER",
            ).forEach { (tab, label) ->
                val active = state.filesSubTab == tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("files_subtab_${tab.name.lowercase()}")
                        .clickable { onSelectSubTab(tab) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) PhosphorEmerald.copy(alpha = 0.16f) else DeckElevated,
                    border = BorderStroke(1.dp, if (active) PhosphorEmerald else DeckBorder),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) PhosphorEmerald else TextSecondary)
                    }
                }
            }
        }

        when (state.filesSubTab) {
            FilesSubTab.LOOT -> LootLockerView(files = state.exfiltratedFiles)
            FilesSubTab.LOGS -> AuditLogsView(state = state)
            FilesSubTab.DOSSIER -> OperatorDossierView(
                state = state,
                onUpdateCallsign = onUpdateCallsign,
                onToggleHaptics = onToggleHaptics,
                onToggleScanlines = onToggleScanlines,
                onToggleFastTyping = onToggleFastTyping,
                onResetSimulator = onResetSimulator,
            )
        }
    }
}

@Composable
private fun LootLockerView(files: List<VirtualFile>) {
    var openFileId by remember { mutableStateOf<String?>(null) }

    if (files.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = TacticalCyan,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("LOOT LOCKER EMPTY", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Connect to a target node in TERM, exploit a port, then run `exfil <filename>` to collect fictional archives here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(files, key = { it.id }) { file ->
            val expanded = openFileId == file.id
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openFileId = if (expanded) null else file.id },
                shape = MaterialTheme.shapes.large,
                color = DeckElevated,
                border = BorderStroke(1.dp, if (expanded) PhosphorEmerald else DeckBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = PhosphorEmerald, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(file.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                Text("${file.nodeId.uppercase()} • ${file.sizeKb} KB", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                        StatusPill(file.classification, if (file.classification == "APEX") AlertCrimson else WarningAmber)
                    }
                    if (expanded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianVoid, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = file.content,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = PhosphorEmerald,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogsView(state: SimulatorUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(state.auditLogs, key = { it.id }) { log ->
            val catColor = when (log.category) {
                "BREACH" -> PhosphorEmerald
                "SCAN" -> TacticalCyan
                "CIPHER" -> WarningAmber
                "EXFIL" -> PhosphorEmerald
                "PROXY" -> TacticalCyan
                else -> TextSecondary
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = DeckSurface,
                border = BorderStroke(1.dp, if (log.isAlert) AlertCrimson.copy(alpha = 0.6f) else DeckBorder),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatusPill(log.category, catColor)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Text(log.timestamp, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun OperatorDossierView(
    state: SimulatorUiState,
    onUpdateCallsign: (String) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleScanlines: (Boolean) -> Unit,
    onToggleFastTyping: (Boolean) -> Unit,
    onResetSimulator: () -> Unit,
) {
    var callsignDraft by remember(state.settings.operatorCallsign) { mutableStateOf(state.settings.operatorCallsign) }
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = DeckElevated,
            title = { Text("Reset Simulation?", color = TextPrimary) },
            text = { Text("This clears all breached nodes, loot files, upgrades, credits, and mission progress in the sandbox.", color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetSimulator()
                    },
                ) { Text("RESET", color = AlertCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("CANCEL", color = TextSecondary) }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Profile Header
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_operator_avatar_1797723161866),
                        contentDescription = stringResource(R.string.cd_operator_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, PhosphorEmerald, CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.settings.operatorCallsign, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("${state.rankTitle} • LVL ${state.rankLevel}", style = MaterialTheme.typography.labelMedium, color = PhosphorEmerald)
                        Text("${state.xp} Total XP • ${state.credits} CR", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = callsignDraft,
                        onValueChange = { if (it.length <= 14) callsignDraft = it.uppercase() },
                        label = { Text("Callsign") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("dossier_callsign_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PhosphorEmerald,
                            unfocusedBorderColor = DeckBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = PhosphorEmerald,
                            unfocusedLabelColor = TextMuted,
                        ),
                    )
                    Button(
                        onClick = { onUpdateCallsign(callsignDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.height(52.dp).testTag("dossier_save_callsign_btn"),
                    ) {
                        Text("SAVE", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Stats Grid
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Text("SIMULATION STATS", style = MaterialTheme.typography.labelLarge, color = TacticalCyan)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCell("SCANS", state.stats.scansRun.toString(), Modifier.weight(1f))
                    StatCell("EXPLOITS", state.stats.portsExploited.toString(), Modifier.weight(1f))
                    StatCell("CIPHERS", state.stats.ciphersSolved.toString(), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCell("EXFILS", state.stats.filesExfiltrated.toString(), Modifier.weight(1f))
                    StatCell("SCRUBS", state.stats.logsScrubbed.toString(), Modifier.weight(1f))
                    StatCell("SIGNALS", state.stats.signalsTuned.toString(), Modifier.weight(1f))
                }
            }
        }

        // Badges
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                    Text("OPERATOR BADGES", style = MaterialTheme.typography.labelLarge, color = WarningAmber)
                }
                Spacer(modifier = Modifier.height(8.dp))
                state.badges.forEach { badge ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(badge.title, style = MaterialTheme.typography.labelMedium, color = if (badge.unlocked) PhosphorEmerald else TextMuted)
                            Text(badge.description, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        StatusPill(if (badge.unlocked) "UNLOCKED" else "LOCKED", if (badge.unlocked) PhosphorEmerald else TextMuted)
                    }
                }
            }
        }

        // Settings
        item {
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Text("SIMULATOR SETTINGS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow("Haptic Feedback", "Subtle pulse during hex breaches & signal lock", state.settings.hapticsEnabled, onToggleHaptics)
                SettingToggleRow("CRT Scanline Overlay", "Subtle phosphor line texture across deck", state.settings.scanlinesEnabled, onToggleScanlines)
                SettingToggleRow("Turbo Terminal Speed", "Speed up simulated scans and exploits", state.settings.fastTyping, onToggleFastTyping)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("settings_reset_sim_btn"),
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RESET SANDBOX PROGRESS", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianVoid,
        border = BorderStroke(1.dp, DeckBorder),
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = PhosphorEmerald)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = PhosphorEmerald,
                uncheckedTrackColor = DeckSurface,
                uncheckedBorderColor = DeckBorder,
            ),
        )
    }
}
