package com.example.model

enum class SimTab(val route: String) {
    OPS("ops"),
    TERMINAL("terminal"),
    NETWORK("network"),
    TOOLS("tools"),
    FILES("files"),
}

enum class ToolSubTab {
    SCANNER,
    CIPHER,
    CRACKER,
    UPGRADES,
}

enum class NetSubTab {
    TOPOLOGY,
    SNIFFER,
}

enum class FilesSubTab {
    LOOT,
    LOGS,
    DOSSIER,
}

enum class NodeKind {
    LOCALHOST,
    PROXY,
    TARGET,
}

enum class NodeStatus {
    LOCKED,
    SCANNED,
    BREACHED,
    ROOT,
}

enum class TerminalTone {
    NORMAL,
    COMMAND,
    SUCCESS,
    CYAN,
    AMBER,
    ERROR,
    MUTED,
    ASCII,
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val tone: TerminalTone = TerminalTone.NORMAL,
    val timestamp: String = "",
)

data class SimPort(
    val number: Int,
    val service: String,
    val version: String,
    val requiredToolId: String,
    val isOpen: Boolean = true,
    val isExploited: Boolean = false,
)

data class VirtualFile(
    val id: String,
    val path: String,
    val name: String,
    val nodeId: String,
    val sizeKb: Int,
    val classification: String,
    val content: String,
    val isPayload: Boolean = false,
    val isEncrypted: Boolean = false,
    val rewardCredits: Int = 0,
    val exfiltrated: Boolean = false,
)

data class NetworkNode(
    val id: String,
    val codename: String,
    val domain: String,
    val ip: String,
    val organization: String,
    val region: String,
    val kind: NodeKind,
    val tier: Int,
    val mapX: Float, // 0f..1f normalized
    val mapY: Float, // 0f..1f normalized
    val firewallStrength: Int, // 0..100
    val traceRatePerSec: Float,
    val cipherLocked: Boolean = false,
    val passwordHash: String = "",
    val plainPassword: String = "",
    val ports: List<SimPort> = emptyList(),
    val files: List<VirtualFile> = emptyList(),
    val neighbors: List<String> = emptyList(),
    val isScanned: Boolean = false,
    val isCipherBypassed: Boolean = false,
    val isPasswordCracked: Boolean = false,
    val isLogsScrubbed: Boolean = false,
    val status: NodeStatus = NodeStatus.LOCKED,
)

data class MissionStep(
    val id: String,
    val label: String,
    val hint: String,
    val completed: Boolean = false,
)

data class MissionContract(
    val id: String,
    val code: String,
    val title: String,
    val targetNodeId: String,
    val difficulty: String,
    val rewardCredits: Int,
    val rewardXp: Int,
    val briefing: String,
    val steps: List<MissionStep>,
    val isCompleted: Boolean = false,
)

data class DeckUpgrade(
    val id: String,
    val name: String,
    val shortCode: String,
    val description: String,
    val effectLabel: String,
    val level: Int,
    val maxLevel: Int,
    val baseCost: Int,
) {
    val nextCost: Int get() = baseCost * (level + 1)
    val isMaxed: Boolean get() = level >= maxLevel
}

data class PacketFrame(
    val id: Long,
    val timestamp: String,
    val protocol: String, // TCP, TLS, UDP, ICE, DNS
    val sourceIp: String,
    val destIp: String,
    val lengthBytes: Int,
    val info: String,
    val hexPreview: String,
    val flagged: Boolean = false,
)

data class AuditLogEntry(
    val id: Long,
    val timestamp: String,
    val category: String, // BREACH, SCAN, CIPHER, PROXY, EXFIL, SYSTEM, TRACE
    val message: String,
    val isAlert: Boolean = false,
)

data class SimSettings(
    val hapticsEnabled: Boolean = true,
    val scanlinesEnabled: Boolean = true,
    val fastTyping: Boolean = false,
    val freeplayMode: Boolean = false,
    val operatorCallsign: String = "GHOST-09",
)

data class OperatorStats(
    val scansRun: Int = 0,
    val portsExploited: Int = 0,
    val ciphersSolved: Int = 0,
    val signalsTuned: Int = 0,
    val filesExfiltrated: Int = 0,
    val logsScrubbed: Int = 0,
    val packetsCaptured: Int = 0,
    val tracesEvaded: Int = 0,
)

data class SimBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
)

data class MatrixRainEvent(
    val active: Boolean = false,
    val token: Int = 0,
)

data class SimulatorUiState(
    val activeTab: SimTab = SimTab.OPS,
    val netSubTab: NetSubTab = NetSubTab.TOPOLOGY,
    val toolSubTab: ToolSubTab = ToolSubTab.SCANNER,
    val filesSubTab: FilesSubTab = FilesSubTab.LOOT,
    val credits: Int = 450,
    val xp: Int = 120,
    val traceLevel: Float = 0f, // 0f..100f
    val traceLockedOut: Boolean = false,
    val cpuLoad: Float = 0.24f,
    val signalDb: Int = -54,
    val telemetryHistory: List<Float> = List(28) { 0.18f },
    val nodes: List<NetworkNode> = emptyList(),
    val selectedNodeId: String = "helion",
    val connectedNodeId: String? = null,
    val currentDir: String = "~",
    val proxyChain: List<String> = listOf("proxy_a"),
    val missions: List<MissionContract> = emptyList(),
    val activeMissionId: String = "m_helion",
    val upgrades: List<DeckUpgrade> = emptyList(),
    val terminalLines: List<TerminalLine> = emptyList(),
    val commandHistory: List<String> = emptyList(),
    val isCommandBusy: Boolean = false,
    val activeScanProgress: Float? = null,
    val activeScanLabel: String = "",
    val packets: List<PacketFrame> = emptyList(),
    val packetFilter: String = "ALL",
    val selectedPacketId: Long? = null,
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val stats: OperatorStats = OperatorStats(),
    val settings: SimSettings = SimSettings(),
    val matrixRain: MatrixRainEvent = MatrixRainEvent(),
    val statusBanner: String? = null,
    val bootComplete: Boolean = false,
) {
    val rankLevel: Int get() = (xp / 350) + 1
    val rankTitle: String
        get() = when {
            xp < 350 -> "SCRIPT KIDDIE"
            xp < 800 -> "RECON ANALYST"
            xp < 1400 -> "BREACH ARCHITECT"
            xp < 2200 -> "GHOST RUNNER"
            else -> "APEX PHANTOM"
        }
    val xpIntoRank: Int get() = xp % 350
    val xpForNextRank: Int get() = 350

    val selectedNode: NetworkNode? get() = nodes.firstOrNull { it.id == selectedNodeId }
    val connectedNode: NetworkNode? get() = connectedNodeId?.let { id -> nodes.firstOrNull { it.id == id } }
    val activeMission: MissionContract? get() = missions.firstOrNull { it.id == activeMissionId }
    val exfiltratedFiles: List<VirtualFile>
        get() = nodes.flatMap { it.files }.filter { it.exfiltrated }
    val completedMissionsCount: Int get() = missions.count { it.isCompleted }
    val breachedNodesCount: Int
        get() = nodes.count { it.kind == NodeKind.TARGET && (it.status == NodeStatus.BREACHED || it.status == NodeStatus.ROOT) }
    val totalTargetNodes: Int get() = nodes.count { it.kind == NodeKind.TARGET }
    val stealthMultiplier: Float
        get() {
            val proxyFactor = (1f - proxyChain.size * 0.22f).coerceAtLeast(0.28f)
            val stealthLvl = upgrades.firstOrNull { it.id == "stealth" }?.level ?: 0
            val rigFactor = (1f - stealthLvl * 0.14f).coerceAtLeast(0.42f)
            return (proxyFactor * rigFactor).coerceAtLeast(0.16f)
        }
    val scanSpeedMultiplier: Float
        get() {
            val cpuLvl = upgrades.firstOrNull { it.id == "cpu" }?.level ?: 0
            return 1f + cpuLvl * 0.35f
        }
    val badges: List<SimBadge>
        get() = listOf(
            SimBadge("first_scan", "PING SWEEP", "Scan your first fictional node", stats.scansRun >= 1),
            SimBadge("first_root", "ROOT ACCESS", "Compromise a target system", breachedNodesCount >= 1),
            SimBadge("hex_breaker", "HEX SAVANT", "Solve a Cipher Matrix breach", stats.ciphersSolved >= 1),
            SimBadge("wave_rider", "FREQ LOCK", "Align a relay signal waveform", stats.signalsTuned >= 1),
            SimBadge("ghost_hop", "TRIPLE BOUNCE", "Route through all 3 proxy hops", proxyChain.size >= 3),
            SimBadge("data_thief", "COURIER", "Exfiltrate 3 payload files", stats.filesExfiltrated >= 3),
            SimBadge("clean_exit", "NO TRACE", "Scrub intrusion logs cleanly", stats.logsScrubbed >= 1),
            SimBadge("apex_ops", "APEX OP", "Complete 4 mission contracts", completedMissionsCount >= 4),
        )
}
