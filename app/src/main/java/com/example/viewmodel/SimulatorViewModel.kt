package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SimPersistence
import com.example.data.SimWorldData
import com.example.model.AuditLogEntry
import com.example.model.FilesSubTab
import com.example.model.MatrixRainEvent
import com.example.model.MissionContract
import com.example.model.NetSubTab
import com.example.model.NetworkNode
import com.example.model.NodeKind
import com.example.model.NodeStatus
import com.example.model.PacketFrame
import com.example.model.SimPort
import com.example.model.SimTab
import com.example.model.SimulatorUiState
import com.example.model.TerminalLine
import com.example.model.TerminalTone
import com.example.model.ToolSubTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

class SimulatorViewModel(application: Application) : AndroidViewModel(application) {

    private val persistence = SimPersistence(application)
    private var nextLineId = 1L
    private var nextPacketId = 1L
    private var nextLogId = 1L
    private var tickCount = 0

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

    init {
        startTelemetryLoop()
        appendBootSequence()
    }

    private fun buildInitialState(): SimulatorUiState {
        val base = SimulatorUiState(
            nodes = SimWorldData.initialNodes(),
            missions = SimWorldData.initialMissions(),
            upgrades = SimWorldData.initialUpgrades(),
            auditLogs = listOf(
                AuditLogEntry(nextLogId++, nowShort(), "SYSTEM", "NullDeck sandbox kernel initialized"),
                AuditLogEntry(nextLogId++, nowShort(), "PROXY", "Default bounce active: RELAY-01 (Reykjavik)"),
            ),
            packets = (1..8).map { makePacket(forcedProto = if (it % 3 == 0) "TLS" else "TCP") },
        )
        return persistence.restoreInto(base)
    }

    private fun appendBootSequence() {
        val lines = SimWorldData.bootBannerLines.mapIndexed { idx, txt ->
            val tone = when {
                idx <= 3 -> TerminalTone.ASCII
                txt.startsWith("[OK]") -> TerminalTone.SUCCESS
                else -> TerminalTone.CYAN
            }
            TerminalLine(nextLineId++, txt, tone, nowShort())
        }
        _uiState.update { it.copy(terminalLines = lines, bootComplete = true) }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (true) {
                delay(900L)
                tickCount++
                _uiState.update { state ->
                    val connected = state.connectedNode
                    val isTargeting = connected != null && connected.kind == NodeKind.TARGET && !state.settings.freeplayMode
                    val nextTrace = when {
                        state.traceLockedOut -> (state.traceLevel - 14f).coerceAtLeast(0f)
                        isTargeting && !connected.isLogsScrubbed -> {
                            val delta = connected.traceRatePerSec * 0.45f * state.stealthMultiplier
                            (state.traceLevel + delta).coerceAtMost(100f)
                        }
                        else -> (state.traceLevel - 2.6f).coerceAtLeast(0f)
                    }

                    val lockedOutNow = nextTrace >= 100f
                    val clearedLockout = state.traceLockedOut && nextTrace <= 15f
                    val loadBase = if (state.isCommandBusy || isTargeting) 0.56f else 0.22f
                    val newLoad = (loadBase + Random.nextFloat() * 0.26f).coerceIn(0.08f, 0.96f)
                    val newDb = (-48 - Random.nextInt(14) + state.proxyChain.size * 2).coerceIn(-88, -32)
                    val nextHistory = (state.telemetryHistory.drop(1) + newLoad)

                    val addPacket = tickCount % 2 == 0
                    val nextPackets = if (addPacket) {
                        (listOf(makePacket(targetNode = connected)) + state.packets).take(60)
                    } else state.packets

                    val banner = when {
                        lockedOutNow && !state.traceLockedOut -> "TRACE 100% — Emergency disconnect executed. Cooling relays..."
                        clearedLockout -> "Relays cooled. Signal signature clean."
                        else -> state.statusBanner
                    }

                    state.copy(
                        traceLevel = nextTrace,
                        traceLockedOut = when {
                            lockedOutNow -> true
                            clearedLockout -> false
                            else -> state.traceLockedOut
                        },
                        connectedNodeId = if (lockedOutNow) null else state.connectedNodeId,
                        currentDir = if (lockedOutNow) "~" else state.currentDir,
                        cpuLoad = newLoad,
                        signalDb = newDb,
                        telemetryHistory = nextHistory,
                        packets = nextPackets,
                        statusBanner = banner,
                        stats = if (addPacket) state.stats.copy(packetsCaptured = state.stats.packetsCaptured + 1) else state.stats,
                    )
                }
            }
        }
    }

    private fun makePacket(targetNode: NetworkNode? = null, forcedProto: String? = null): PacketFrame {
        val proto = forcedProto ?: listOf("TCP", "TLS", "UDP", "DNS", "ICE").random()
        val src = if (Random.nextBoolean()) "10.0.4.12" else (targetNode?.ip ?: "198.51.100.${Random.nextInt(12, 240)}")
        val dst = if (src == "10.0.4.12") (targetNode?.ip ?: "203.0.113.${Random.nextInt(20, 230)}") else "10.0.4.12"
        val info = when (proto) {
            "TLS" -> "ClientHello [ALPN h2] SIM_SNI=relay.mesh"
            "ICE" -> "KeepAlive Counter-Trace Probe #${Random.nextInt(100, 999)}"
            "DNS" -> "QUERY A ${targetNode?.domain ?: "hop-rejk.simnet"}"
            "UDP" -> "QUIC Stream Frame seq=${Random.nextInt(10, 999)}"
            else -> "SYN/ACK Win=${Random.nextInt(1024, 65535)} Len=${Random.nextInt(40, 1460)}"
        }
        val hex = (1..8).joinToString(" ") { Random.nextInt(0, 256).toString(16).uppercase().padStart(2, '0') }
        return PacketFrame(
            id = nextPacketId++,
            timestamp = nowMillis(),
            protocol = proto,
            sourceIp = src,
            destIp = dst,
            lengthBytes = Random.nextInt(64, 1420),
            info = info,
            hexPreview = hex,
            flagged = proto == "ICE",
        )
    }

    private fun persist() {
        persistence.save(_uiState.value)
    }

    private fun nowShort(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    private fun nowMillis(): String = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())

    private fun addLine(text: String, tone: TerminalTone = TerminalTone.NORMAL) {
        _uiState.update { state ->
            val updated = (state.terminalLines + TerminalLine(nextLineId++, text, tone, nowShort())).takeLast(220)
            state.copy(terminalLines = updated)
        }
    }

    private fun addAudit(category: String, message: String, isAlert: Boolean = false) {
        _uiState.update { state ->
            val updated = (listOf(AuditLogEntry(nextLogId++, nowShort(), category, message, isAlert)) + state.auditLogs).take(100)
            state.copy(auditLogs = updated)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun selectTab(tab: SimTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectNetSubTab(sub: NetSubTab) {
        _uiState.update { it.copy(netSubTab = sub) }
    }

    fun selectToolSubTab(sub: ToolSubTab) {
        _uiState.update { it.copy(toolSubTab = sub) }
    }

    fun selectFilesSubTab(sub: FilesSubTab) {
        _uiState.update { it.copy(filesSubTab = sub) }
    }

    fun selectNode(nodeId: String) {
        _uiState.update { it.copy(selectedNodeId = nodeId) }
        persist()
    }

    fun selectMission(missionId: String) {
        val targetId = _uiState.value.missions.firstOrNull { it.id == missionId }?.targetNodeId
        _uiState.update {
            it.copy(
                activeMissionId = missionId,
                selectedNodeId = targetId ?: it.selectedNodeId,
            )
        }
        persist()
    }

    fun setPacketFilter(filter: String) {
        _uiState.update { it.copy(packetFilter = filter) }
    }

    fun selectPacket(packetId: Long?) {
        _uiState.update { it.copy(selectedPacketId = packetId) }
    }

    fun toggleProxyNode(nodeId: String) {
        val node = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        if (node.kind != NodeKind.PROXY) return
        var added = false
        var newSize = 0
        _uiState.update { state ->
            val chain = state.proxyChain.toMutableList()
            added = if (chain.contains(nodeId)) {
                chain.remove(nodeId)
                false
            } else {
                chain.add(nodeId)
                true
            }
            newSize = chain.size
            state.copy(
                proxyChain = chain,
                statusBanner = if (added) "${node.codename} added to bounce chain" else "${node.codename} removed from chain",
            )
        }
        addAudit("PROXY", "${if (added) "Routed" else "Removed"} ${node.codename} ($newSize hops active)")
        evaluateMissions()
        persist()
    }

    fun updateSettings(
        hapticsEnabled: Boolean? = null,
        scanlinesEnabled: Boolean? = null,
        fastTyping: Boolean? = null,
        freeplayMode: Boolean? = null,
        operatorCallsign: String? = null,
    ) {
        _uiState.update { state ->
            state.copy(
                settings = state.settings.copy(
                    hapticsEnabled = hapticsEnabled ?: state.settings.hapticsEnabled,
                    scanlinesEnabled = scanlinesEnabled ?: state.settings.scanlinesEnabled,
                    fastTyping = fastTyping ?: state.settings.fastTyping,
                    freeplayMode = freeplayMode ?: state.settings.freeplayMode,
                    operatorCallsign = operatorCallsign?.trim()?.take(14)?.ifBlank { state.settings.operatorCallsign }
                        ?: state.settings.operatorCallsign,
                ),
            )
        }
        persist()
    }

    fun purchaseUpgrade(upgradeId: String) {
        var logMessage: String? = null
        _uiState.update { state ->
            val upgrade = state.upgrades.firstOrNull { it.id == upgradeId } ?: return@update state
            if (upgrade.isMaxed) return@update state.copy(statusBanner = "${upgrade.name} is already maxed.")
            val cost = upgrade.nextCost
            if (state.credits < cost) {
                return@update state.copy(statusBanner = "Need $cost CR to upgrade ${upgrade.name}.")
            }
            val updatedUpgrades = state.upgrades.map {
                if (it.id == upgradeId) it.copy(level = it.level + 1) else it
            }
            logMessage = "Upgraded ${upgrade.name} to Lv.${upgrade.level + 1} (-$cost CR)"
            state.copy(
                credits = state.credits - cost,
                xp = state.xp + 40,
                upgrades = updatedUpgrades,
                statusBanner = "${upgrade.name} upgraded to Lv.${upgrade.level + 1}!",
            )
        }
        logMessage?.let { addAudit("SYSTEM", it) }
        persist()
    }

    fun triggerMatrixRain(active: Boolean) {
        _uiState.update { it.copy(matrixRain = MatrixRainEvent(active = active, token = it.matrixRain.token + 1)) }
    }

    fun clearTerminal() {
        _uiState.update { it.copy(terminalLines = emptyList()) }
        addLine("Terminal buffer cleared. Type `help` for commands.", TerminalTone.MUTED)
    }

    fun resetSimulator() {
        persistence.clear()
        nextLineId = 1L
        nextLogId = 1L
        val fresh = SimulatorUiState(
            nodes = SimWorldData.initialNodes(),
            missions = SimWorldData.initialMissions(),
            upgrades = SimWorldData.initialUpgrades(),
            auditLogs = listOf(
                AuditLogEntry(nextLogId++, nowShort(), "SYSTEM", "Simulator reset to factory sandbox state"),
            ),
            packets = (1..6).map { makePacket() },
            statusBanner = "Simulation reset complete.",
        )
        _uiState.value = fresh
        appendBootSequence()
    }

    fun launchNodeInTerminal(nodeId: String) {
        selectNode(nodeId)
        selectTab(SimTab.TERMINAL)
        val node = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        submitCommand(if (!node.isScanned) "scan ${node.id}" else "connect ${node.id}")
    }

    fun runQuickScan(nodeId: String) {
        viewModelScope.launch {
            performScan(nodeId, logToTerminal = true)
        }
    }

    fun runQuickExploit(nodeId: String, portNumber: Int) {
        viewModelScope.launch {
            performExploit(nodeId, portNumber)
        }
    }

    fun onCipherSolved(nodeId: String) {
        var codename = nodeId
        _uiState.update { state ->
            val nodes = state.nodes.map { n ->
                if (n.id == nodeId) n.copy(isCipherBypassed = true, isScanned = true, status = maxStatus(n.status, NodeStatus.SCANNED)) else n
            }
            codename = nodes.firstOrNull { it.id == nodeId }?.codename ?: nodeId
            state.copy(
                nodes = nodes,
                credits = state.credits + 200,
                xp = state.xp + 90,
                stats = state.stats.copy(ciphersSolved = state.stats.ciphersSolved + 1),
                statusBanner = "Cipher bypassed on $codename! +200 CR",
            )
        }
        addAudit("CIPHER", "Hex Matrix bypassed on $codename (+200 CR)")
        addLine("[CIPHER] Hex buffer matched on $codename. Lock bypassed (+200 CR, +90 XP).", TerminalTone.SUCCESS)
        evaluateMissions()
        persist()
    }

    fun onSignalTuned(nodeId: String) {
        var codename = nodeId
        var key = "OK"
        _uiState.update { state ->
            val nodes = state.nodes.map { n ->
                if (n.id == nodeId) n.copy(isPasswordCracked = true, isCipherBypassed = true, isScanned = true) else n
            }
            val node = nodes.firstOrNull { it.id == nodeId }
            codename = node?.codename ?: nodeId
            key = node?.plainPassword ?: "OK"
            state.copy(
                nodes = nodes,
                credits = state.credits + 180,
                xp = state.xp + 85,
                stats = state.stats.copy(signalsTuned = state.stats.signalsTuned + 1),
                statusBanner = "Signal locked on $codename! +180 CR",
            )
        }
        addAudit("CIPHER", "Signal frequency locked & hash cracked on $codename (+180 CR)")
        addLine("[FREQ] Carrier wave locked for $codename. Key: $key (+180 CR).", TerminalTone.SUCCESS)
        evaluateMissions()
        persist()
    }

    fun submitCommand(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.isCommandBusy) {
            addLine("[BUSY] Active task in progress — wait a moment...", TerminalTone.AMBER)
            return
        }

        _uiState.update { state ->
            val hist = (state.commandHistory + trimmed).takeLast(30)
            state.copy(commandHistory = hist)
        }

        val prompt = promptPrefix()
        addLine("$prompt $trimmed", TerminalTone.COMMAND)

        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts.first().lowercase(Locale.US)
        val args = parts.drop(1)

        viewModelScope.launch {
            when (cmd) {
                "help", "?" -> showHelp()
                "clear", "cls" -> clearTerminal()
                "whoami" -> addLine("${_uiState.value.settings.operatorCallsign} (uid=0 simulated root, role=${_uiState.value.rankTitle})", TerminalTone.CYAN)
                "uname" -> addLine("NullDeck-OS 4.8.2-sandbox arm64 #SIM-ONLY", TerminalTone.MUTED)
                "date" -> addLine(SimpleDateFormat("EEE MMM dd HH:mm:ss 'UTC' yyyy", Locale.US).format(Date()), TerminalTone.MUTED)
                "echo" -> addLine(args.joinToString(" "), TerminalTone.NORMAL)
                "history" -> {
                    val hist = _uiState.value.commandHistory
                    hist.forEachIndexed { i, h -> addLine(" ${i + 1}  $h", TerminalTone.MUTED) }
                }
                "status" -> showStatus()
                "missions", "ops" -> showMissions()
                "hint" -> showHint()
                "ifconfig", "netstat", "proxies" -> showNetworkInfo()
                "ping" -> runPing(args.firstOrNull())
                "scan", "nmap" -> {
                    val target = resolveNode(args.firstOrNull() ?: _uiState.value.connectedNodeId ?: _uiState.value.selectedNodeId)
                    if (target == null) addLine("Usage: scan <target>  (e.g., scan helion)", TerminalTone.AMBER)
                    else performScan(target.id, logToTerminal = true)
                }
                "probe" -> {
                    val target = resolveNode(args.firstOrNull() ?: _uiState.value.connectedNodeId ?: _uiState.value.selectedNodeId)
                    if (target == null) addLine("Target not found. Try: probe helion", TerminalTone.AMBER)
                    else showProbe(target)
                }
                "route", "bounce" -> {
                    val name = args.firstOrNull()
                    if (name == null) {
                        addLine("Active bounce chain: ${_uiState.value.proxyChain.joinToString(" -> ") { it.uppercase() }.ifEmpty { "DIRECT (high trace!)" }}", TerminalTone.CYAN)
                        addLine("Toggle hops: route relay-01 | relay-02 | relay-03", TerminalTone.MUTED)
                    } else {
                        val node = resolveNode(name)
                        if (node == null || node.kind != NodeKind.PROXY) {
                            addLine("Unknown proxy. Choose: proxy_a, proxy_b, proxy_c", TerminalTone.AMBER)
                        } else {
                            toggleProxyNode(node.id)
                            addLine("Bounce chain updated (${_uiState.value.proxyChain.size} hops, stealth ${(100 - _uiState.value.stealthMultiplier * 100).roundToInt()}%).", TerminalTone.SUCCESS)
                        }
                    }
                }
                "connect", "ssh" -> {
                    val target = resolveNode(args.firstOrNull() ?: _uiState.value.selectedNodeId)
                    if (target == null) addLine("Node not found. Available: helion, aether, synth, kronos, nexus, obsidian", TerminalTone.AMBER)
                    else connectToNode(target)
                }
                "disconnect", "exit", "logout" -> {
                    val cur = _uiState.value.connectedNode
                    if (cur == null) addLine("Already on LOCALHOST.", TerminalTone.MUTED)
                    else {
                        _uiState.update { it.copy(connectedNodeId = null, currentDir = "~") }
                        addLine("Closed simulated tunnel to ${cur.codename}.", TerminalTone.CYAN)
                    }
                }
                "exploit", "pwn" -> {
                    val connected = _uiState.value.connectedNode ?: _uiState.value.selectedNode
                    if (connected == null || connected.kind != NodeKind.TARGET) {
                        addLine("Connect to a target node first (e.g., connect helion).", TerminalTone.AMBER)
                    } else {
                        val portNum = args.firstOrNull()?.toIntOrNull()
                            ?: connected.ports.firstOrNull { !it.isExploited }?.number
                            ?: connected.ports.firstOrNull()?.number
                        if (portNum == null) addLine("No targetable ports.", TerminalTone.AMBER)
                        else performExploit(connected.id, portNum)
                    }
                }
                "pwd" -> addLine(_uiState.value.currentDir, TerminalTone.NORMAL)
                "ls", "dir" -> listFiles()
                "cd" -> {
                    val dir = args.firstOrNull() ?: "/"
                    _uiState.update { it.copy(currentDir = dir) }
                    addLine("cwd -> $dir", TerminalTone.MUTED)
                }
                "cat", "read" -> readFile(args.firstOrNull())
                "exfil", "download", "scp" -> exfilFile(args.firstOrNull())
                "scrub" -> scrubLogs()
                "rm" -> {
                    if (args.any { it.contains("log", ignoreCase = true) }) scrubLogs()
                    else addLine("Usage: rm logs  (clears simulated intrusion logs)", TerminalTone.AMBER)
                }
                "crack" -> {
                    val node = _uiState.value.connectedNode ?: _uiState.value.selectedNode
                    if (node == null || node.kind != NodeKind.TARGET) {
                        addLine("Select a target node to crack.", TerminalTone.AMBER)
                    } else {
                        addLine("[HINT] Opening TOOLS → Cracker or Cipher for ${node.codename}...", TerminalTone.CYAN)
                        _uiState.update { it.copy(activeTab = SimTab.TOOLS, toolSubTab = if (node.cipherLocked && !node.isCipherBypassed) ToolSubTab.CIPHER else ToolSubTab.CRACKER) }
                    }
                }
                "matrix" -> {
                    triggerMatrixRain(true)
                    addLine("[FX] Phosphor rain stream enabled (tap overlay to dismiss).", TerminalTone.SUCCESS)
                }
                "hack", "autopwn" -> runHollywoodSequence()
                "nodes" -> {
                    addLine("KNOWN SIMULATION TARGETS:", TerminalTone.CYAN)
                    _uiState.value.nodes.filter { it.kind == NodeKind.TARGET }.forEach { n ->
                        addLine("  • ${n.id.padEnd(9)} ${n.ip.padEnd(16)} T${n.tier} [${n.status.name}]", if (n.status == NodeStatus.ROOT || n.status == NodeStatus.BREACHED) TerminalTone.SUCCESS else TerminalTone.NORMAL)
                    }
                }
                else -> addLine("Unknown command: `$cmd`. Type `help` for available commands.", TerminalTone.ERROR)
            }
        }
    }

    private fun promptPrefix(): String {
        val state = _uiState.value
        val host = state.connectedNode?.codename?.lowercase(Locale.US) ?: "nulldeck"
        return "root@$host:${state.currentDir}#"
    }

    private fun resolveNode(query: String?): NetworkNode? {
        if (query.isNullOrBlank()) return null
        val q = query.lowercase(Locale.US).trim()
        return _uiState.value.nodes.firstOrNull {
            it.id.equals(q, true) ||
                it.codename.equals(q, true) ||
                it.codename.lowercase(Locale.US).contains(q) ||
                it.ip == q ||
                it.domain.lowercase(Locale.US).contains(q)
        }
    }

    private fun showHelp() {
        val entries = listOf(
            "nodes              List all fictional target systems",
            "scan [target]      Run simulated Nmap port sweep",
            "probe [target]     Inspect firewall ICE & cipher lock",
            "connect [target]   Open encrypted tunnel to node",
            "disconnect         Return to LOCALHOST",
            "route [proxy]      Toggle proxy hop (relay-01..03)",
            "exploit [port]     Deploy matching toolkit exploit",
            "ls / cat <file>    Inspect virtual filesystem",
            "exfil <file>       Download payload to loot locker",
            "scrub / rm logs    Erase intrusion trace logs",
            "crack              Open Cipher / Cracker mini-game",
            "hint               Next objective for active mission",
            "missions / status  Show contracts & deck telemetry",
            "ping <target>      Simulated ICMP latency test",
            "matrix / autopwn   FX rain & cinematic breach demo",
            "clear              Clear terminal scrollback",
        )
        addLine("── NULLDECK COMMAND REFERENCE ──", TerminalTone.CYAN)
        entries.forEach { addLine("  $it", TerminalTone.NORMAL) }
    }

    private fun showStatus() {
        val s = _uiState.value
        addLine("CALLSIGN: ${s.settings.operatorCallsign} | RANK: ${s.rankTitle} (Lv.${s.rankLevel})", TerminalTone.CYAN)
        addLine("CREDITS: ${s.credits} CR | XP: ${s.xp} | TRACE: ${s.traceLevel.roundToInt()}%", TerminalTone.SUCCESS)
        addLine("PROXY CHAIN: ${s.proxyChain.size} hops | STEALTH: ${(100 - s.stealthMultiplier * 100).roundToInt()}%", TerminalTone.NORMAL)
        addLine("BREACHED: ${s.breachedNodesCount}/${s.totalTargetNodes} | MISSIONS: ${s.completedMissionsCount}/${s.missions.size}", TerminalTone.NORMAL)
    }

    private fun showMissions() {
        addLine("── ACTIVE CONTRACTS ──", TerminalTone.CYAN)
        _uiState.value.missions.forEach { m ->
            val mark = if (m.isCompleted) "[DONE]" else if (m.id == _uiState.value.activeMissionId) "[ACTV]" else "[OPEN]"
            val tone = if (m.isCompleted) TerminalTone.SUCCESS else if (m.id == _uiState.value.activeMissionId) TerminalTone.AMBER else TerminalTone.NORMAL
            addLine("  $mark ${m.code} ${m.title} (${m.rewardCredits} CR)", tone)
        }
    }

    private fun showHint() {
        val mission = _uiState.value.activeMission
        if (mission == null) {
            addLine("All contracts loaded! Open OPS to pick a mission.", TerminalTone.CYAN)
            return
        }
        val next = mission.steps.firstOrNull { !it.completed }
        if (next == null) {
            addLine("Contract ${mission.code} complete! Select a new mission in OPS.", TerminalTone.SUCCESS)
        } else {
            addLine("[${mission.code}] Next: ${next.label}", TerminalTone.CYAN)
            addLine("  → ${next.hint}", TerminalTone.AMBER)
        }
    }

    private fun showNetworkInfo() {
        val s = _uiState.value
        addLine("eth0: inet 10.0.4.12/24 (SANDBOX VIRTUAL INTERFACE)", TerminalTone.NORMAL)
        addLine("tun0: ${if (s.connectedNode != null) "CONNECTED -> ${s.connectedNode?.ip}" else "IDLE"}", TerminalTone.CYAN)
        addLine("route: localhost -> ${s.proxyChain.joinToString(" -> ").ifEmpty { "DIRECT" }}", TerminalTone.SUCCESS)
    }

    private suspend fun runPing(targetArg: String?) {
        val node = resolveNode(targetArg ?: _uiState.value.selectedNodeId)
        val ip = node?.ip ?: "198.51.100.14"
        addLine("PING $ip (simulated): 56 data bytes", TerminalTone.MUTED)
        for (seq in 1..3) {
            delay(200L)
            addLine("64 bytes from $ip: icmp_seq=$seq ttl=54 time=${Random.nextInt(14, 48)}.${Random.nextInt(1, 9)} ms", TerminalTone.SUCCESS)
        }
    }

    private suspend fun performScan(nodeId: String, logToTerminal: Boolean) {
        val node = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        val stepDelay = if (_uiState.value.settings.fastTyping) 110L else (340L / _uiState.value.scanSpeedMultiplier).toLong()
        _uiState.update { it.copy(isCommandBusy = true, activeScanProgress = 0.05f, activeScanLabel = "Scanning ${node.codename}...", selectedNodeId = nodeId) }
        if (logToTerminal) addLine("Starting Nmap-SIM sweep on ${node.codename} (${node.ip})...", TerminalTone.CYAN)

        for (step in listOf(0.25f, 0.55f, 0.82f, 1.0f)) {
            delay(stepDelay)
            _uiState.update { it.copy(activeScanProgress = step) }
        }

        _uiState.update { state ->
            val nodes = state.nodes.map { n ->
                if (n.id == nodeId) n.copy(isScanned = true, status = maxStatus(n.status, NodeStatus.SCANNED)) else n
            }
            state.copy(
                nodes = nodes,
                isCommandBusy = false,
                activeScanProgress = null,
                activeScanLabel = "",
                stats = state.stats.copy(scansRun = state.stats.scansRun + 1),
                xp = state.xp + 25,
                statusBanner = "Scan complete: ${node.codename} (${node.ports.size} ports open)",
            )
        }
        addAudit("SCAN", "Scanned ${node.codename} (${node.ip}) — ${node.ports.size} services exposed")

        if (logToTerminal) {
            addLine("PORT     STATE   SERVICE   VERSION", TerminalTone.MUTED)
            node.ports.forEach { p ->
                val stateLabel = if (p.isExploited) "PWNED" else "OPEN "
                val tone = if (p.isExploited) TerminalTone.SUCCESS else TerminalTone.AMBER
                addLine("${p.number.toString().padEnd(8)} $stateLabel   ${p.service.padEnd(9)} ${p.version}", tone)
            }
            if (node.cipherLocked && !node.isCipherBypassed) {
                addLine("[ICE] Cipher Matrix lock detected! Run `crack` or open TOOLS → Cipher.", TerminalTone.ERROR)
            }
        }
        evaluateMissions()
        persist()
    }

    private fun showProbe(node: NetworkNode) {
        addLine("── ICE PROBE: ${node.codename} ──", TerminalTone.CYAN)
        addLine("IP: ${node.ip} | TIER: ${node.tier} | REGION: ${node.region}", TerminalTone.NORMAL)
        addLine("Firewall Integrity: ${node.firewallStrength}% | Trace Rate: ${node.traceRatePerSec}/s", TerminalTone.AMBER)
        addLine("Cipher Lock: ${if (node.cipherLocked && !node.isCipherBypassed) "ACTIVE (use TOOLS → Cipher)" else "BYPASSED / NONE"}", if (node.cipherLocked && !node.isCipherBypassed) TerminalTone.ERROR else TerminalTone.SUCCESS)
        addLine("Logs Scrubbed: ${if (node.isLogsScrubbed) "CLEAN" else "PENDING"}", TerminalTone.MUTED)
    }

    private suspend fun connectToNode(node: NetworkNode) {
        if (node.kind == NodeKind.PROXY) {
            toggleProxyNode(node.id)
            addLine("Toggled proxy hop ${node.codename}.", TerminalTone.CYAN)
            return
        }
        if (node.kind == NodeKind.LOCALHOST) {
            _uiState.update { it.copy(connectedNodeId = null, currentDir = "~") }
            addLine("Returned to LOCALHOST.", TerminalTone.MUTED)
            return
        }
        addLine("Negotiating encrypted tunnel via ${_uiState.value.proxyChain.size} hops...", TerminalTone.MUTED)
        delay(280L)
        _uiState.update {
            it.copy(
                connectedNodeId = node.id,
                selectedNodeId = node.id,
                currentDir = "/",
                statusBanner = "Connected to ${node.codename}",
            )
        }
        addLine("CONNECTED -> ${node.codename} (${node.ip})", TerminalTone.SUCCESS)
        addLine("Tip: run `ls`, `exploit`, `exfil <file>`, or `scrub`.", TerminalTone.MUTED)
        persist()
    }

    private suspend fun performExploit(nodeId: String, portNumber: Int) {
        val state = _uiState.value
        val node = state.nodes.firstOrNull { it.id == nodeId } ?: return
        val port = node.ports.firstOrNull { it.number == portNumber }
        if (port == null) {
            addLine("Port $portNumber not open on ${node.codename}. Run `scan` first.", TerminalTone.AMBER)
            return
        }
        if (port.isExploited) {
            addLine("Port $portNumber (${port.service}) is already exploited.", TerminalTone.SUCCESS)
            return
        }
        val tool = state.upgrades.firstOrNull { it.id == port.requiredToolId }
        if (tool != null && tool.level == 0) {
            addLine("[LOCKED] Requires ${tool.name} (${tool.shortCode}). Buy in TOOLS → Upgrades (${tool.nextCost} CR).", TerminalTone.ERROR)
            _uiState.update { it.copy(statusBanner = "Buy ${tool.name} (${tool.nextCost} CR) in TOOLS → Upgrades") }
            return
        }

        val stepDelay = if (state.settings.fastTyping) 130L else (380L / state.scanSpeedMultiplier).toLong()
        _uiState.update { it.copy(isCommandBusy = true, activeScanProgress = 0.1f, activeScanLabel = "Exploiting ${port.service}:$portNumber...") }
        addLine("[EXPLOIT] Launching ${tool?.shortCode ?: "PAYLOAD"} against ${node.codename}:$portNumber...", TerminalTone.CYAN)
        for (p in listOf(0.32f, 0.64f, 0.88f, 1.0f)) {
            delay(stepDelay)
            _uiState.update { it.copy(activeScanProgress = p) }
        }

        _uiState.update { cur ->
            val updatedNodes = cur.nodes.map { n ->
                if (n.id != nodeId) n else {
                    val ports = n.ports.map { if (it.number == portNumber) it.copy(isExploited = true) else it }
                    val allPwned = ports.all { it.isExploited }
                    n.copy(
                        ports = ports,
                        isScanned = true,
                        status = if (allPwned) NodeStatus.ROOT else maxStatus(n.status, NodeStatus.BREACHED),
                    )
                }
            }
            val nextTrace = (cur.traceLevel + if (cur.settings.freeplayMode) 0f else 12f * cur.stealthMultiplier).coerceAtMost(100f)
            cur.copy(
                nodes = updatedNodes,
                connectedNodeId = nodeId,
                selectedNodeId = nodeId,
                isCommandBusy = false,
                activeScanProgress = null,
                activeScanLabel = "",
                credits = cur.credits + 120,
                xp = cur.xp + 75,
                traceLevel = nextTrace,
                stats = cur.stats.copy(portsExploited = cur.stats.portsExploited + 1),
                statusBanner = "Exploited ${node.codename}:$portNumber (${port.service})! +120 CR",
            )
        }
        addAudit("BREACH", "Exploited ${node.codename}:${port.service}/$portNumber (+120 CR)")
        addLine("[SUCCESS] Shell injected on ${port.service}:$portNumber! (+120 CR, +75 XP)", TerminalTone.SUCCESS)
        evaluateMissions()
        persist()
    }

    private fun listFiles() {
        val node = _uiState.value.connectedNode
        if (node == null) {
            addLine("LOCAL ~/deck:  exploits/  loot/  logs/  missions.md", TerminalTone.CYAN)
            val loot = _uiState.value.exfiltratedFiles
            if (loot.isNotEmpty()) {
                loot.forEach { addLine("  loot/${it.name} (${it.sizeKb} KB)", TerminalTone.SUCCESS) }
            }
            return
        }
        addLine("INDEX OF ${node.codename} (${node.files.size} files):", TerminalTone.CYAN)
        node.files.forEach { f ->
            val tag = when {
                f.exfiltrated -> "[EXFIL]"
                f.isPayload -> "[DATA] "
                else -> "[FILE] "
            }
            val tone = if (f.isPayload) TerminalTone.AMBER else TerminalTone.NORMAL
            addLine("  $tag ${f.name.padEnd(22)} ${f.sizeKb} KB", tone)
        }
    }

    private fun readFile(fileName: String?) {
        if (fileName.isNullOrBlank()) {
            addLine("Usage: cat <filename>", TerminalTone.AMBER)
            return
        }
        val pool = _uiState.value.connectedNode?.files ?: _uiState.value.exfiltratedFiles
        val file = pool.firstOrNull { it.name.equals(fileName, true) || it.path.endsWith(fileName, true) }
        if (file == null) {
            addLine("File not found: $fileName (run `ls` to list files)", TerminalTone.ERROR)
            return
        }
        addLine("── ${file.path} [${file.classification}] ──", TerminalTone.CYAN)
        file.content.lines().forEach { addLine(it, TerminalTone.NORMAL) }
    }

    private suspend fun exfilFile(fileName: String?) {
        val node = _uiState.value.connectedNode
        if (node == null) {
            addLine("Connect to a target node first (e.g., connect helion).", TerminalTone.AMBER)
            return
        }
        if (node.ports.none { it.isExploited }) {
            addLine("[DENIED] Exploit at least one open port before exfiltrating files.", TerminalTone.ERROR)
            return
        }
        val file = if (fileName.isNullOrBlank()) {
            node.files.firstOrNull { it.isPayload && !it.exfiltrated } ?: node.files.firstOrNull()
        } else {
            node.files.firstOrNull { it.name.equals(fileName, true) || it.name.lowercase(Locale.US).contains(fileName.lowercase(Locale.US)) }
        }
        if (file == null) {
            addLine("File not found on ${node.codename}. Run `ls`.", TerminalTone.ERROR)
            return
        }
        if (file.exfiltrated) {
            addLine("${file.name} is already stored in your FILES loot locker.", TerminalTone.SUCCESS)
            return
        }

        _uiState.update { it.copy(isCommandBusy = true, activeScanProgress = 0.12f, activeScanLabel = "Exfiltrating ${file.name}...") }
        addLine("[SCP] Extracting ${file.name} (${file.sizeKb} KB) through ${_uiState.value.proxyChain.size} hops...", TerminalTone.CYAN)
        for (p in listOf(0.4f, 0.72f, 1.0f)) {
            delay(260L)
            _uiState.update { it.copy(activeScanProgress = p) }
        }

        val reward = file.rewardCredits.coerceAtLeast(80)
        _uiState.update { state ->
            val nodes = state.nodes.map { n ->
                if (n.id != node.id) n else {
                    n.copy(files = n.files.map { if (it.id == file.id) it.copy(exfiltrated = true) else it })
                }
            }
            state.copy(
                nodes = nodes,
                isCommandBusy = false,
                activeScanProgress = null,
                activeScanLabel = "",
                credits = state.credits + reward,
                xp = state.xp + 110,
                stats = state.stats.copy(filesExfiltrated = state.stats.filesExfiltrated + 1),
                statusBanner = "Exfiltrated ${file.name}! +$reward CR",
            )
        }
        addAudit("EXFIL", "Downloaded ${file.name} from ${node.codename} (+$reward CR)")
        addLine("[EXFIL OK] Saved to FILES → Loot Locker (+$reward CR, +110 XP)", TerminalTone.SUCCESS)
        evaluateMissions()
        persist()
    }

    private fun scrubLogs() {
        val target = _uiState.value.connectedNode ?: _uiState.value.selectedNode
        val prevTrace = _uiState.value.traceLevel
        _uiState.update { state ->
            val nodes = if (target != null && target.kind == NodeKind.TARGET) {
                state.nodes.map { if (it.id == target.id) it.copy(isLogsScrubbed = true) else it }
            } else state.nodes
            val newTrace = (state.traceLevel - 55f).coerceAtLeast(0f)
            state.copy(
                nodes = nodes,
                traceLevel = newTrace,
                xp = state.xp + 40,
                stats = state.stats.copy(
                    logsScrubbed = state.stats.logsScrubbed + 1,
                    tracesEvaded = if (prevTrace >= 30f) state.stats.tracesEvaded + 1 else state.stats.tracesEvaded,
                ),
                statusBanner = "Intrusion logs scrubbed. Trace dropped to ${newTrace.roundToInt()}%.",
            )
        }
        addAudit("SYSTEM", "Scrubbed logs on ${target?.codename ?: "LOCALHOST"} (trace reduced)")
        addLine("[SCRUB] /var/log/access.log zeroed. Trace reduced to ${_uiState.value.traceLevel.roundToInt()}%.", TerminalTone.SUCCESS)
        evaluateMissions()
        persist()
    }

    private suspend fun runHollywoodSequence() {
        val lines = listOf(
            "[*] Initializing synthetic exploit bus..." to TerminalTone.CYAN,
            "[*] Injecting decoy TLS frames across 3 relays..." to TerminalTone.MUTED,
            "[*] Running hex collision solver: 0xDEADBEEF -> MATCH" to TerminalTone.AMBER,
            "[*] Kernel sandbox flag verified: SIMULATION_ONLY" to TerminalTone.SUCCESS,
            "[+] Access demo complete! Try `scan helion` to run real missions." to TerminalTone.SUCCESS,
        )
        _uiState.update { it.copy(isCommandBusy = true) }
        for ((text, tone) in lines) {
            delay(230L)
            addLine(text, tone)
        }
        _uiState.update { it.copy(isCommandBusy = false) }
    }

    private fun evaluateMissions() {
        val completedEvents = mutableListOf<Triple<String, Int, Int>>()
        _uiState.update { state ->
            val nodesById = state.nodes.associateBy { it.id }
            var bonusCredits = 0
            var bonusXp = 0

            val updatedMissions = state.missions.map { m ->
                val target = nodesById[m.targetNodeId]
                val updatedSteps = m.steps.map { step ->
                    val done = step.completed || isStepSatisfied(step.id, target, state)
                    step.copy(completed = done)
                }
                val nowComplete = updatedSteps.all { it.completed }
                if (nowComplete && !m.isCompleted) {
                    bonusCredits += m.rewardCredits
                    bonusXp += m.rewardXp
                    completedEvents.add(Triple("${m.code}: ${m.title}", m.rewardCredits, m.rewardXp))
                }
                m.copy(steps = updatedSteps, isCompleted = m.isCompleted || nowComplete)
            }

            val nextActive = if (updatedMissions.firstOrNull { it.id == state.activeMissionId }?.isCompleted == true) {
                updatedMissions.firstOrNull { !it.isCompleted }?.id ?: state.activeMissionId
            } else state.activeMissionId

            state.copy(
                missions = updatedMissions,
                activeMissionId = nextActive,
                credits = state.credits + bonusCredits,
                xp = state.xp + bonusXp,
                statusBanner = if (completedEvents.isNotEmpty()) {
                    "MISSION COMPLETE: ${completedEvents.first().first} (+$bonusCredits CR)"
                } else state.statusBanner,
            )
        }
        completedEvents.forEach { (title, cr, xp) ->
            addAudit("BREACH", "Mission Completed — $title (+$cr CR)")
            addLine("★ MISSION COMPLETE: $title (+$cr CR, +$xp XP)", TerminalTone.SUCCESS)
        }
    }

    private fun isStepSatisfied(stepId: String, target: NetworkNode?, state: SimulatorUiState): Boolean {
        if (stepId == "proxy_3") return state.proxyChain.size >= 3
        if (target == null) return false
        return when (stepId) {
            "scan_helion", "scan_aether", "scan_synth", "scan_kronos", "scan_nexus", "scan_obsidian" -> target.isScanned
            "exploit_helion" -> target.ports.any { it.isExploited }
            "exploit_aether" -> target.ports.any { (it.number == 443 || it.number == 3306) && it.isExploited }
            "exploit_kronos" -> target.ports.count { it.isExploited } >= 2
            "exploit_obsidian" -> target.ports.any { it.number == 9090 && it.isExploited }
            "cipher_aether", "cipher_nexus" -> target.isCipherBypassed
            "crack_synth" -> target.isPasswordCracked || target.isCipherBypassed
            "exfil_helion" -> target.files.any { it.id == "helion_manifest" && it.exfiltrated }
            "exfil_aether" -> target.files.any { it.id == "aether_schema" && it.exfiltrated }
            "exfil_synth" -> target.files.any { it.id == "synth_blueprint" && it.exfiltrated }
            "exfil_kronos" -> target.files.any { it.id == "kronos_ephem" && it.exfiltrated }
            "exfil_nexus" -> target.files.any { it.id == "nexus_key" && it.exfiltrated }
            "exfil_obsidian" -> target.files.any { it.id == "obsidian_core_dump" && it.exfiltrated }
            "scrub_helion", "scrub_synth", "scrub_obsidian" -> target.isLogsScrubbed
            else -> false
        }
    }

    private fun maxStatus(a: NodeStatus, b: NodeStatus): NodeStatus = if (a.ordinal >= b.ordinal) a else b
}
