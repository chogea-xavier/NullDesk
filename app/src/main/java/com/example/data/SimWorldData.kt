package com.example.data

import com.example.model.DeckUpgrade
import com.example.model.MissionContract
import com.example.model.MissionStep
import com.example.model.NetworkNode
import com.example.model.NodeKind
import com.example.model.NodeStatus
import com.example.model.SimPort
import com.example.model.VirtualFile

object SimWorldData {

    fun initialNodes(): List<NetworkNode> = listOf(
        NetworkNode(
            id = "localhost",
            codename = "NULLDECK",
            domain = "deck.local",
            ip = "10.0.4.12",
            organization = "Operator Rig",
            region = "LOCAL",
            kind = NodeKind.LOCALHOST,
            tier = 0,
            mapX = 0.14f,
            mapY = 0.50f,
            firewallStrength = 100,
            traceRatePerSec = 0f,
            neighbors = listOf("proxy_a", "proxy_b"),
            isScanned = true,
            status = NodeStatus.ROOT,
        ),
        NetworkNode(
            id = "proxy_a",
            codename = "RELAY-01",
            domain = "hop-rejk.simnet",
            ip = "198.51.100.14",
            organization = "Nordic Ghost Mesh",
            region = "REYKJAVIK",
            kind = NodeKind.PROXY,
            tier = 1,
            mapX = 0.31f,
            mapY = 0.27f,
            firewallStrength = 40,
            traceRatePerSec = 0f,
            neighbors = listOf("localhost", "proxy_c", "helion", "aether"),
            isScanned = true,
            status = NodeStatus.SCANNED,
        ),
        NetworkNode(
            id = "proxy_b",
            codename = "RELAY-02",
            domain = "hop-osaka.simnet",
            ip = "203.0.113.42",
            organization = "Pacific Bounce Array",
            region = "OSAKA",
            kind = NodeKind.PROXY,
            tier = 1,
            mapX = 0.31f,
            mapY = 0.73f,
            firewallStrength = 45,
            traceRatePerSec = 0f,
            neighbors = listOf("localhost", "proxy_c", "synth", "aether"),
            isScanned = true,
            status = NodeStatus.SCANNED,
        ),
        NetworkNode(
            id = "proxy_c",
            codename = "RELAY-03",
            domain = "hop-zurich.simnet",
            ip = "192.0.2.88",
            organization = "Alpine Dark Node",
            region = "ZURICH",
            kind = NodeKind.PROXY,
            tier = 2,
            mapX = 0.50f,
            mapY = 0.50f,
            firewallStrength = 60,
            traceRatePerSec = 0f,
            neighbors = listOf("proxy_a", "proxy_b", "helion", "kronos", "nexus", "synth"),
            isScanned = true,
            status = NodeStatus.SCANNED,
        ),
        NetworkNode(
            id = "helion",
            codename = "HELION-RELAY",
            domain = "edge.helion-sim.net",
            ip = "198.51.100.77",
            organization = "Helion Telecom",
            region = "BERLIN",
            kind = NodeKind.TARGET,
            tier = 1,
            mapX = 0.58f,
            mapY = 0.19f,
            firewallStrength = 30,
            traceRatePerSec = 1.6f,
            cipherLocked = false,
            passwordHash = "SHA256::9A4F...22C1",
            plainPassword = "PULSE",
            ports = listOf(
                SimPort(22, "SSH", "OpenSSH 9.1-sim", "ssh_crack"),
                SimPort(80, "HTTP", "HelionEdge 2.4", "tls_bypass"),
            ),
            files = listOf(
                VirtualFile(
                    id = "helion_readme",
                    path = "/home/ops/readme.txt",
                    name = "readme.txt",
                    nodeId = "helion",
                    sizeKb = 4,
                    classification = "INTERNAL",
                    content = """
                        [HELION TELECOM — RELAY NOTICE]
                        Operator shift change at 03:00 UTC.
                        Remember to rotate backup routing keys before
                        linking with AETHER-GRID uplink sector 7.
                        Signal beacon passphrase cached: PULSE
                    """.trimIndent(),
                ),
                VirtualFile(
                    id = "helion_manifest",
                    path = "/var/data/relay_manifest.dat",
                    name = "relay_manifest.dat",
                    nodeId = "helion",
                    sizeKb = 128,
                    classification = "PAYLOAD",
                    isPayload = true,
                    rewardCredits = 260,
                    content = """
                        RELAY_ID: HLN-BER-09
                        UPLINK_FREQ: 433.92 MHz (SIM)
                        NEXT_HOP: 203.0.113.105 (AETHER-GRID)
                        STATUS: ROUTING TABLE EXTRACTED
                        CHECKSUM: 0x4F2A-88C1-B009
                    """.trimIndent(),
                ),
                VirtualFile(
                    id = "helion_log",
                    path = "/var/log/access.log",
                    name = "access.log",
                    nodeId = "helion",
                    sizeKb = 32,
                    classification = "SYSTEM",
                    content = """
                        00:14:02 [INFO] daemon initialized on port 22
                        00:18:45 [WARN] unauthorized probe from proxy mesh
                        00:19:01 [INFO] heartbeat OK — trace sensor idle
                    """.trimIndent(),
                ),
            ),
            neighbors = listOf("proxy_a", "proxy_c", "kronos"),
        ),
        NetworkNode(
            id = "aether",
            codename = "AETHER-GRID",
            domain = "grid.aether-sim.net",
            ip = "203.0.113.105",
            organization = "Aether Power Grid",
            region = "SINGAPORE",
            kind = NodeKind.TARGET,
            tier = 2,
            mapX = 0.63f,
            mapY = 0.68f,
            firewallStrength = 52,
            traceRatePerSec = 2.4f,
            cipherLocked = true,
            passwordHash = "SHA256::C71B...E402",
            plainPassword = "VOLT7",
            ports = listOf(
                SimPort(22, "SSH", "AetherShell 4.0", "ssh_crack"),
                SimPort(443, "TLS", "GridTLS 1.3-sim", "tls_bypass"),
                SimPort(3306, "SQL", "GridDB 8.0", "sql_inject"),
            ),
            files = listOf(
                VirtualFile(
                    id = "aether_memo",
                    path = "/etc/grid/dispatch.memo",
                    name = "dispatch.memo",
                    nodeId = "aether",
                    sizeKb = 12,
                    classification = "RESTRICTED",
                    content = """
                        TO: Substation Engineers
                        FROM: Aether Central Control
                        The sector balancer firmware is flagged for audit.
                        Do NOT share the diagnostic override code (VOLT7)
                        over unencrypted channels.
                    """.trimIndent(),
                ),
                VirtualFile(
                    id = "aether_schema",
                    path = "/var/data/grid_topology.json",
                    name = "grid_topology.json",
                    nodeId = "aether",
                    sizeKb = 412,
                    classification = "PAYLOAD",
                    isPayload = true,
                    isEncrypted = true,
                    rewardCredits = 420,
                    content = """
                        {
                          "network": "AETHER-APAC-GRID",
                          "substations": 14,
                          "backup_routing": "ENABLED",
                          "simulation_key": "AE-9910-X7",
                          "linked_sat": "KRONOS-SAT"
                        }
                    """.trimIndent(),
                ),
            ),
            neighbors = listOf("proxy_a", "proxy_b", "nexus"),
        ),
        NetworkNode(
            id = "synth",
            codename = "SYNTH-LABS",
            domain = "bio.synth-sim.net",
            ip = "192.0.2.150",
            organization = "Synth Robotics",
            region = "KYOTO",
            kind = NodeKind.TARGET,
            tier = 2,
            mapX = 0.45f,
            mapY = 0.85f,
            firewallStrength = 58,
            traceRatePerSec = 2.8f,
            cipherLocked = true,
            passwordHash = "SHA256::19DD...88FA",
            plainPassword = "HELIX",
            ports = listOf(
                SimPort(80, "HTTP", "SynthPortal 3.1", "tls_bypass"),
                SimPort(3306, "SQL", "LabIndex 5.7", "sql_inject"),
                SimPort(8080, "API", "DroneRPC 1.9", "zero_day"),
            ),
            files = listOf(
                VirtualFile(
                    id = "synth_notes",
                    path = "/lab/notes/prototype_v4.txt",
                    name = "prototype_v4.txt",
                    nodeId = "synth",
                    sizeKb = 64,
                    classification = "RESTRICTED",
                    content = """
                        [LAB NOTE — DRONE CHASSIS MK-IV]
                        Optical stealth mesh passed thermal range test.
                        Servo calibration logs moved to encrypted archive.
                        Bench passcode: HELIX
                    """.trimIndent(),
                ),
                VirtualFile(
                    id = "synth_blueprint",
                    path = "/lab/archive/stealth_mesh.bin",
                    name = "stealth_mesh.bin",
                    nodeId = "synth",
                    sizeKb = 840,
                    classification = "PAYLOAD",
                    isPayload = true,
                    isEncrypted = true,
                    rewardCredits = 520,
                    content = """
                        [BINARY BLUEPRINT DECODED]
                        MODULE: ADAPTIVE_OPTIC_WEAVE
                        REFLECTANCE: 0.004% (SIM)
                        POWER_DRAW: 1.8W
                        VERIFIED: SYNTH-LABS ARCHIVE
                    """.trimIndent(),
                ),
            ),
            neighbors = listOf("proxy_b", "proxy_c", "aether"),
        ),
        NetworkNode(
            id = "kronos",
            codename = "KRONOS-SAT",
            domain = "uplink.kronos-sim.net",
            ip = "198.51.100.201",
            organization = "Kronos Orbital",
            region = "LEO ORBIT",
            kind = NodeKind.TARGET,
            tier = 3,
            mapX = 0.80f,
            mapY = 0.23f,
            firewallStrength = 74,
            traceRatePerSec = 3.5f,
            cipherLocked = true,
            passwordHash = "SHA256::FA03...91E8",
            plainPassword = "ORBIT",
            ports = listOf(
                SimPort(22, "SSH", "SatShell 7.2", "ssh_crack"),
                SimPort(443, "TLS", "OrbitalTLS 2.0", "tls_bypass"),
                SimPort(9090, "UPLINK", "KronosBeam 4.4", "zero_day"),
            ),
            files = listOf(
                VirtualFile(
                    id = "kronos_ephem",
                    path = "/sat/telemetry/orbit_map.dat",
                    name = "orbit_map.dat",
                    nodeId = "kronos",
                    sizeKb = 1024,
                    classification = "CLASSIFIED",
                    isPayload = true,
                    isEncrypted = true,
                    rewardCredits = 720,
                    content = """
                        [KRONOS-SAT ORBITAL EPHEMERIS]
                        INCLINATION: 51.64 DEG
                        TRANSPONDER: KU-BAND SIM
                        HANDOFF_NODE: NEXUS-VAULT
                        STATUS: FULL CONSTELLATION SYNC
                    """.trimIndent(),
                ),
                VirtualFile(
                    id = "kronos_warn",
                    path = "/sat/logs/watchdog.log",
                    name = "watchdog.log",
                    nodeId = "kronos",
                    sizeKb = 48,
                    classification = "SYSTEM",
                    content = """
                        04:01:12 [SAT-ICE] Active counter-trace online
                        04:02:44 [INFO] Beam pass over Zurich relay nominal
                        04:03:00 [AUTH] Beacon lock phrase: ORBIT
                    """.trimIndent(),
                ),
            ),
            neighbors = listOf("proxy_c", "helion", "obsidian"),
        ),
        NetworkNode(
            id = "nexus",
            codename = "NEXUS-VAULT",
            domain = "vault.nexus-sim.net",
            ip = "203.0.113.220",
            organization = "Nexus Archives",
            region = "TORONTO",
            kind = NodeKind.TARGET,
            tier = 3,
            mapX = 0.80f,
            mapY = 0.72f,
            firewallStrength = 82,
            traceRatePerSec = 4.2f,
            cipherLocked = true,
            passwordHash = "SHA256::7E2C...0F71",
            plainPassword = "CIPHR",
            ports = listOf(
                SimPort(22, "SSH", "VaultSSH 9.8", "ssh_crack"),
                SimPort(3306, "SQL", "VaultDB 11.2", "sql_inject"),
                SimPort(9090, "VAULT", "ColdStore 3.0", "zero_day"),
            ),
            files = listOf(
                VirtualFile(
                    id = "nexus_key",
                    path = "/vault/keys/obsidian_shard.key",
                    name = "obsidian_shard.key",
                    nodeId = "nexus",
                    sizeKb = 256,
                    classification = "CLASSIFIED",
                    isPayload = true,
                    isEncrypted = true,
                    rewardCredits = 880,
                    content = """
                        -----BEGIN SIMULATED ACCESS SHARD-----
                        NODE: OBSIDIAN-CORE
                        SHARD_A: 7F-1A-9C-44-EE-02-B8-D1
                        ISSUED_BY: NEXUS-VAULT
                        VALIDITY: SIMULATION SANDBOX ONLY
                        -----END SIMULATED ACCESS SHARD-----
                    """.trimIndent(),
                ),
                VirtualFile(
                    id = "nexus_audit",
                    path = "/vault/audit/index.txt",
                    name = "index.txt",
                    nodeId = "nexus",
                    sizeKb = 19,
                    classification = "INTERNAL",
                    content = """
                        Cold archive replication scheduled weekly.
                        Emergency decryption mnemonic: CIPHR
                        Note: Always scrub trace pointers after audit.
                    """.trimIndent(),
                ),
            ),
            neighbors = listOf("proxy_c", "aether", "obsidian"),
        ),
        NetworkNode(
            id = "obsidian",
            codename = "OBSIDIAN-CORE",
            domain = "core.obsidian-sim.net",
            ip = "192.0.2.250",
            organization = "Obsidian AI Consortium",
            region = "GENEVA",
            kind = NodeKind.TARGET,
            tier = 4,
            mapX = 0.89f,
            mapY = 0.47f,
            firewallStrength = 96,
            traceRatePerSec = 5.4f,
            cipherLocked = true,
            passwordHash = "SHA256::0000...APEX",
            plainPassword = "APEX9",
            ports = listOf(
                SimPort(22, "SSH", "CoreSSH 12.0", "ssh_crack"),
                SimPort(443, "TLS", "QuantumTLS 3.0", "tls_bypass"),
                SimPort(3306, "SQL", "CoreGraph 6.1", "sql_inject"),
                SimPort(9090, "CORE", "KernelBus 9.9", "zero_day"),
            ),
            files = listOf(
                VirtualFile(
                    id = "obsidian_core_dump",
                    path = "/core/root/project_phantom.arc",
                    name = "project_phantom.arc",
                    nodeId = "obsidian",
                    sizeKb = 4096,
                    classification = "APEX",
                    isPayload = true,
                    isEncrypted = true,
                    rewardCredits = 1600,
                    content = """
                        ╔════════════════════════════════════════╗
                        ║  PROJECT PHANTOM — SIMULATION ARCHIVE  ║
                        ╠════════════════════════════════════════╣
                        ║  ALL 6 SECTORS BREACHED CLEANLY.       ║
                        ║  STATUS: APEX PHANTOM CLEARANCE.       ║
                        ║  SIGNATURE: NULLDECK // VER 4.0        ║
                        ╚════════════════════════════════════════╝
                    """.trimIndent(),
                ),
            ),
            neighbors = listOf("kronos", "nexus"),
        ),
    )

    fun initialMissions(): List<MissionContract> = listOf(
        MissionContract(
            id = "m_helion",
            code = "OP-01",
            title = "Ghost in the Relay",
            targetNodeId = "helion",
            difficulty = "EASY",
            rewardCredits = 400,
            rewardXp = 220,
            briefing = "Sweep Helion Telecom's Berlin relay, exploit an open port, exfiltrate the routing manifest, and scrub your access logs.",
            steps = listOf(
                MissionStep("scan_helion", "Scan HELION-RELAY ports", "Run `scan helion` in TERM or tap Scan on NET."),
                MissionStep("exploit_helion", "Exploit an open service", "Run `exploit 22` after connecting, or use TOOLS → Scanner."),
                MissionStep("exfil_helion", "Exfiltrate relay_manifest.dat", "Connect to helion and run `exfil relay_manifest.dat`."),
                MissionStep("scrub_helion", "Scrub intrusion logs", "Run `scrub` in TERM to erase your trace."),
            ),
        ),
        MissionContract(
            id = "m_aether",
            code = "OP-02",
            title = "Grid Shadow",
            targetNodeId = "aether",
            difficulty = "MEDIUM",
            rewardCredits = 650,
            rewardXp = 320,
            briefing = "Bypass Aether Power Grid's hex cipher lock, breach their database port, and retrieve the APAC topology blueprint.",
            steps = listOf(
                MissionStep("scan_aether", "Scan AETHER-GRID", "Run `scan aether` in TERM or select on NET."),
                MissionStep("cipher_aether", "Bypass Cipher Matrix lock", "Open TOOLS → Cipher and solve the hex buffer."),
                MissionStep("exploit_aether", "Exploit GridDB or TLS", "Exploit port 443 or 3306 on AETHER-GRID."),
                MissionStep("exfil_aether", "Exfiltrate grid_topology.json", "Download the payload file from aether."),
            ),
        ),
        MissionContract(
            id = "m_synth",
            code = "OP-03",
            title = "Stealth Prototype",
            targetNodeId = "synth",
            difficulty = "MEDIUM",
            rewardCredits = 780,
            rewardXp = 360,
            briefing = "Infiltrate Synth Robotics in Kyoto. Crack the lab password hash or tune the relay frequency, then pull the stealth mesh blueprint.",
            steps = listOf(
                MissionStep("scan_synth", "Scan SYNTH-LABS", "Run `scan synth` in TERM."),
                MissionStep("crack_synth", "Crack auth or tune signal", "Use TOOLS → Cracker to align the waveform or brute-force."),
                MissionStep("exfil_synth", "Exfiltrate stealth_mesh.bin", "Pull the blueprint from /lab/archive/."),
                MissionStep("scrub_synth", "Scrub lab audit logs", "Run `scrub` while connected to synth."),
            ),
        ),
        MissionContract(
            id = "m_kronos",
            code = "OP-04",
            title = "Orbital Handshake",
            targetNodeId = "kronos",
            difficulty = "HARD",
            rewardCredits = 1050,
            rewardXp = 480,
            briefing = "Route through at least 3 relay proxies to mask your signal, break Kronos Orbital's cipher wall, and extract the satellite ephemeris.",
            steps = listOf(
                MissionStep("proxy_3", "Enable 3 proxy bounce hops", "Tap RELAY-01, 02, and 03 in NET to chain proxies."),
                MissionStep("scan_kronos", "Scan KRONOS-SAT", "Run `scan kronos` in TERM."),
                MissionStep("exploit_kronos", "Breach Orbital Uplink", "Exploit any 2 open ports on KRONOS-SAT."),
                MissionStep("exfil_kronos", "Exfiltrate orbit_map.dat", "Extract orbit_map.dat from /sat/telemetry/."),
            ),
        ),
        MissionContract(
            id = "m_nexus",
            code = "OP-05",
            title = "Cold Archive",
            targetNodeId = "nexus",
            difficulty = "HARD",
            rewardCredits = 1300,
            rewardXp = 540,
            briefing = "Crack into Nexus Archives in Toronto to recover the simulated Obsidian Core access shard.",
            steps = listOf(
                MissionStep("scan_nexus", "Scan NEXUS-VAULT", "Run `scan nexus` in TERM."),
                MissionStep("cipher_nexus", "Clear Nexus cipher lock", "Solve the Hex Matrix in TOOLS → Cipher."),
                MissionStep("exfil_nexus", "Exfiltrate obsidian_shard.key", "Download the key shard from nexus."),
            ),
        ),
        MissionContract(
            id = "m_obsidian",
            code = "OP-06",
            title = "Project Phantom",
            targetNodeId = "obsidian",
            difficulty = "APEX",
            rewardCredits = 2400,
            rewardXp = 900,
            briefing = "Final simulation breach: compromise Obsidian Core in Geneva, breach its KernelBus, extract project_phantom.arc, and vanish.",
            steps = listOf(
                MissionStep("scan_obsidian", "Scan OBSIDIAN-CORE", "Run `scan obsidian`."),
                MissionStep("exploit_obsidian", "Exploit KernelBus (9090)", "Upgrade Zero-Day and breach port 9090."),
                MissionStep("exfil_obsidian", "Exfiltrate project_phantom.arc", "Pull the final archive file."),
                MissionStep("scrub_obsidian", "Scrub Core logs", "Erase all forensic traces cleanly."),
            ),
        ),
    )

    fun initialUpgrades(): List<DeckUpgrade> = listOf(
        DeckUpgrade(
            id = "cpu",
            name = "CPU Overclock",
            shortCode = "CLK-X4",
            description = "Accelerates port sweeps, exploit payloads, and brute-force threads.",
            effectLabel = "+35% speed / lvl",
            level = 0,
            maxLevel = 4,
            baseCost = 280,
        ),
        DeckUpgrade(
            id = "stealth",
            name = "Stealth Proxy Matrix",
            shortCode = "GHOST-V",
            description = "Rotates synthetic packet headers to suppress active trace rates.",
            effectLabel = "-14% trace / lvl",
            level = 0,
            maxLevel = 4,
            baseCost = 320,
        ),
        DeckUpgrade(
            id = "ssh_crack",
            name = "SSH-Breaker Toolkit",
            shortCode = "SSH-22",
            description = "Dictionary & timing injector tailored for simulated port 22.",
            effectLabel = "Unlocks SSH exploits",
            level = 1,
            maxLevel = 3,
            baseCost = 220,
        ),
        DeckUpgrade(
            id = "tls_bypass",
            name = "TLS-Phantom Suite",
            shortCode = "TLS-443",
            description = "Synthetic handshake downgrade tool for HTTP/TLS services.",
            effectLabel = "Unlocks HTTP/TLS",
            level = 1,
            maxLevel = 3,
            baseCost = 300,
        ),
        DeckUpgrade(
            id = "sql_inject",
            name = "Query-Specter Engine",
            shortCode = "SQL-3306",
            description = "Structured query fuzzer for bypassing simulated database nodes.",
            effectLabel = "Unlocks SQL port 3306",
            level = 0,
            maxLevel = 3,
            baseCost = 340,
        ),
        DeckUpgrade(
            id = "zero_day",
            name = "Zero-Day Framework",
            shortCode = "ZDAY-99",
            description = "High-tier exploit module for API, Orbital Uplink, Vault, and Core ports.",
            effectLabel = "Unlocks API/CORE ports",
            level = 0,
            maxLevel = 3,
            baseCost = 520,
        ),
    )

    val bootBannerLines = listOf(
        "╔══════════════════════════════════════╗",
        "║   NULLDECK OS v4.8 // TACTICAL SIM   ║",
        "║   MODE: OFFLINE SANDBOX SIMULATION   ║",
        "╚══════════════════════════════════════╝",
        "[OK] Virtual kernel mounted (0 real sockets)",
        "[OK] Proxy mesh initialized: RELAY-01 active",
        "[OK] Mission contracts loaded: 6 operations",
        "Type `help` for commands or `hint` for next step.",
    )
}
