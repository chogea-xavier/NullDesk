package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SimulatorUiState
import com.example.model.TerminalTone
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
fun TerminalScreen(
    state: SimulatorUiState,
    onSubmitCommand: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var input by remember { mutableStateOf("") }
    var historyCursor by remember { mutableIntStateOf(-1) }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    val cursorAlpha by rememberInfiniteTransition(label = "cursorBlink").animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse),
        label = "blink",
    )

    LaunchedEffect(state.terminalLines.size) {
        if (state.terminalLines.isNotEmpty()) {
            listState.animateScrollToItem(state.terminalLines.lastIndex)
        }
    }

    val quickCommands = remember(state.connectedNodeId) {
        if (state.connectedNodeId == null) {
            listOf("help", "hint", "nodes", "scan helion", "connect helion", "probe helion", "route", "autopwn", "matrix")
        } else {
            listOf("ls", "scan", "exploit", "exfil", "scrub", "hint", "cat readme.txt", "crack", "disconnect")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // Terminal Chrome Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            color = DeckElevated,
            border = BorderStroke(1.dp, DeckBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${state.connectedNode?.codename?.lowercase() ?: "nulldeck"}:${state.currentDir}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhosphorEmerald,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "bash • sim",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            val dump = state.terminalLines.joinToString("\n") { it.text }
                            clipboard.setText(AnnotatedString(dump))
                        },
                        modifier = Modifier.testTag("terminal_copy_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_output),
                            tint = TacticalCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("terminal_clear_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_clear_terminal),
                            tint = WarningAmber,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Scrollable Console Buffer
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(ObsidianVoid)
                .border(1.dp, DeckBorder),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(state.terminalLines, key = { it.id }) { line ->
                    val color = when (line.tone) {
                        TerminalTone.COMMAND -> PhosphorEmerald
                        TerminalTone.SUCCESS -> PhosphorEmerald
                        TerminalTone.CYAN -> TacticalCyan
                        TerminalTone.AMBER -> WarningAmber
                        TerminalTone.ERROR -> AlertCrimson
                        TerminalTone.MUTED -> TextMuted
                        TerminalTone.ASCII -> TacticalCyan
                        TerminalTone.NORMAL -> TextPrimary
                    }
                    Text(
                        text = line.text,
                        color = color,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = if (line.tone == TerminalTone.COMMAND) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        // Active Task Progress
        AnimatedVisibility(visible = state.activeScanProgress != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeckSurface)
                    .border(1.dp, TacticalCyan.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = state.activeScanLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalCyan,
                    )
                    Text(
                        text = "${((state.activeScanProgress ?: 0f) * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhosphorEmerald,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { state.activeScanProgress ?: 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = PhosphorEmerald,
                    trackColor = DeckBorder,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick-Command Chips (48dp touch target)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            quickCommands.forEach { cmd ->
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quick_cmd_${cmd.replace(" ", "_")}")
                        .clickable {
                            historyCursor = -1
                            onSubmitCommand(cmd)
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = DeckElevated,
                    border = BorderStroke(1.dp, DeckBorder),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalCyan,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = DeckElevated,
            border = BorderStroke(1.dp, PhosphorEmerald.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PhosphorEmerald,
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(16.dp)
                        .padding(start = 2.dp)
                        .alpha(if (input.isEmpty()) cursorAlpha else 0f)
                        .background(PhosphorEmerald),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                    if (input.isEmpty()) {
                        Text(
                            text = stringResource(R.string.terminal_prompt_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            color = TextPrimary,
                        ),
                        cursorBrush = SolidColor(PhosphorEmerald),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (input.isNotBlank()) {
                                    onSubmitCommand(input)
                                    input = ""
                                    historyCursor = -1
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("terminal_command_input"),
                    )
                }

                // History arrows
                IconButton(
                    onClick = {
                        val hist = state.commandHistory
                        if (hist.isNotEmpty()) {
                            val nextIdx = if (historyCursor == -1) hist.lastIndex else (historyCursor - 1).coerceAtLeast(0)
                            historyCursor = nextIdx
                            input = hist[nextIdx]
                        }
                    },
                    modifier = Modifier.testTag("terminal_hist_prev_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_history_prev),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = {
                        val hist = state.commandHistory
                        if (hist.isNotEmpty() && historyCursor != -1) {
                            val nextIdx = historyCursor + 1
                            if (nextIdx >= hist.size) {
                                historyCursor = -1
                                input = ""
                            } else {
                                historyCursor = nextIdx
                                input = hist[nextIdx]
                            }
                        }
                    },
                    modifier = Modifier.testTag("terminal_hist_next_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_history_next),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSubmitCommand(input)
                            input = ""
                            historyCursor = -1
                        }
                    },
                    modifier = Modifier.testTag("terminal_send_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_command),
                        tint = PhosphorEmerald,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
