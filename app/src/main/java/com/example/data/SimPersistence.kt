package com.example.data

import android.content.Context
import com.example.model.NodeStatus
import com.example.model.OperatorStats
import com.example.model.SimSettings
import com.example.model.SimulatorUiState
import org.json.JSONArray
import org.json.JSONObject

class SimPersistence(context: Context) {
    private val prefs = context.getSharedPreferences("nulldeck_sim_state_v1", Context.MODE_PRIVATE)

    fun save(state: SimulatorUiState) {
        val root = JSONObject().apply {
            put("credits", state.credits)
            put("xp", state.xp)
            put("activeMissionId", state.activeMissionId)
            put("selectedNodeId", state.selectedNodeId)
            put("proxyChain", JSONArray(state.proxyChain))

            val settingsObj = JSONObject().apply {
                put("hapticsEnabled", state.settings.hapticsEnabled)
                put("scanlinesEnabled", state.settings.scanlinesEnabled)
                put("fastTyping", state.settings.fastTyping)
                put("freeplayMode", state.settings.freeplayMode)
                put("operatorCallsign", state.settings.operatorCallsign)
            }
            put("settings", settingsObj)

            val statsObj = JSONObject().apply {
                put("scansRun", state.stats.scansRun)
                put("portsExploited", state.stats.portsExploited)
                put("ciphersSolved", state.stats.ciphersSolved)
                put("signalsTuned", state.stats.signalsTuned)
                put("filesExfiltrated", state.stats.filesExfiltrated)
                put("logsScrubbed", state.stats.logsScrubbed)
                put("packetsCaptured", state.stats.packetsCaptured)
                put("tracesEvaded", state.stats.tracesEvaded)
            }
            put("stats", statsObj)

            val upgradesObj = JSONObject()
            state.upgrades.forEach { upgradesObj.put(it.id, it.level) }
            put("upgrades", upgradesObj)

            val nodesArr = JSONArray()
            state.nodes.forEach { node ->
                val obj = JSONObject().apply {
                    put("id", node.id)
                    put("isScanned", node.isScanned)
                    put("isCipherBypassed", node.isCipherBypassed)
                    put("isPasswordCracked", node.isPasswordCracked)
                    put("isLogsScrubbed", node.isLogsScrubbed)
                    put("status", node.status.name)
                    put("exploitedPorts", JSONArray(node.ports.filter { it.isExploited }.map { it.number }))
                    put("exfiltratedFiles", JSONArray(node.files.filter { it.exfiltrated }.map { it.id }))
                }
                nodesArr.put(obj)
            }
            put("nodes", nodesArr)

            val missionsArr = JSONArray()
            state.missions.forEach { m ->
                val mObj = JSONObject().apply {
                    put("id", m.id)
                    put("isCompleted", m.isCompleted)
                    put("doneSteps", JSONArray(m.steps.filter { it.completed }.map { it.id }))
                }
                missionsArr.put(mObj)
            }
            put("missions", missionsArr)
        }
        prefs.edit().putString("snapshot", root.toString()).apply()
    }

    fun restoreInto(base: SimulatorUiState): SimulatorUiState {
        val raw = prefs.getString("snapshot", null) ?: return base
        return try {
            val root = JSONObject(raw)
            val credits = root.optInt("credits", base.credits)
            val xp = root.optInt("xp", base.xp)
            val activeMissionId = root.optString("activeMissionId", base.activeMissionId)
            val selectedNodeId = root.optString("selectedNodeId", base.selectedNodeId)

            val proxyArr = root.optJSONArray("proxyChain")
            val proxyChain = if (proxyArr != null) {
                (0 until proxyArr.length()).map { proxyArr.getString(it) }
            } else base.proxyChain

            val settingsObj = root.optJSONObject("settings")
            val settings = if (settingsObj != null) {
                SimSettings(
                    hapticsEnabled = settingsObj.optBoolean("hapticsEnabled", true),
                    scanlinesEnabled = settingsObj.optBoolean("scanlinesEnabled", true),
                    fastTyping = settingsObj.optBoolean("fastTyping", false),
                    freeplayMode = settingsObj.optBoolean("freeplayMode", false),
                    operatorCallsign = settingsObj.optString("operatorCallsign", "GHOST-09"),
                )
            } else base.settings

            val statsObj = root.optJSONObject("stats")
            val stats = if (statsObj != null) {
                OperatorStats(
                    scansRun = statsObj.optInt("scansRun", 0),
                    portsExploited = statsObj.optInt("portsExploited", 0),
                    ciphersSolved = statsObj.optInt("ciphersSolved", 0),
                    signalsTuned = statsObj.optInt("signalsTuned", 0),
                    filesExfiltrated = statsObj.optInt("filesExfiltrated", 0),
                    logsScrubbed = statsObj.optInt("logsScrubbed", 0),
                    packetsCaptured = statsObj.optInt("packetsCaptured", 0),
                    tracesEvaded = statsObj.optInt("tracesEvaded", 0),
                )
            } else base.stats

            val upgradesObj = root.optJSONObject("upgrades")
            val upgrades = base.upgrades.map { u ->
                val lvl = upgradesObj?.optInt(u.id, u.level) ?: u.level
                u.copy(level = lvl.coerceIn(0, u.maxLevel))
            }

            val nodesMap = mutableMapOf<String, JSONObject>()
            val nodesArr = root.optJSONArray("nodes")
            if (nodesArr != null) {
                for (i in 0 until nodesArr.length()) {
                    val obj = nodesArr.getJSONObject(i)
                    nodesMap[obj.getString("id")] = obj
                }
            }
            val nodes = base.nodes.map { node ->
                val obj = nodesMap[node.id] ?: return@map node
                val expArr = obj.optJSONArray("exploitedPorts")
                val exploitedSet = if (expArr != null) {
                    (0 until expArr.length()).map { expArr.getInt(it) }.toSet()
                } else emptySet()
                val exfilArr = obj.optJSONArray("exfiltratedFiles")
                val exfilSet = if (exfilArr != null) {
                    (0 until exfilArr.length()).map { exfilArr.getString(it) }.toSet()
                } else emptySet()
                val statusName = obj.optString("status", node.status.name)
                val status = runCatching { NodeStatus.valueOf(statusName) }.getOrDefault(node.status)
                node.copy(
                    isScanned = obj.optBoolean("isScanned", node.isScanned),
                    isCipherBypassed = obj.optBoolean("isCipherBypassed", node.isCipherBypassed),
                    isPasswordCracked = obj.optBoolean("isPasswordCracked", node.isPasswordCracked),
                    isLogsScrubbed = obj.optBoolean("isLogsScrubbed", node.isLogsScrubbed),
                    status = status,
                    ports = node.ports.map { p -> p.copy(isExploited = exploitedSet.contains(p.number)) },
                    files = node.files.map { f -> f.copy(exfiltrated = exfilSet.contains(f.id)) },
                )
            }

            val missionsMap = mutableMapOf<String, JSONObject>()
            val missionsArr = root.optJSONArray("missions")
            if (missionsArr != null) {
                for (i in 0 until missionsArr.length()) {
                    val obj = missionsArr.getJSONObject(i)
                    missionsMap[obj.getString("id")] = obj
                }
            }
            val missions = base.missions.map { m ->
                val obj = missionsMap[m.id] ?: return@map m
                val doneArr = obj.optJSONArray("doneSteps")
                val doneSet = if (doneArr != null) {
                    (0 until doneArr.length()).map { doneArr.getString(it) }.toSet()
                } else emptySet()
                m.copy(
                    isCompleted = obj.optBoolean("isCompleted", m.isCompleted),
                    steps = m.steps.map { s -> s.copy(completed = doneSet.contains(s.id)) },
                )
            }

            base.copy(
                credits = credits,
                xp = xp,
                activeMissionId = activeMissionId,
                selectedNodeId = selectedNodeId,
                proxyChain = proxyChain,
                settings = settings,
                stats = stats,
                upgrades = upgrades,
                nodes = nodes,
                missions = missions,
            )
        } catch (_: Exception) {
            base
        }
    }

    fun clear() {
        prefs.edit().remove("snapshot").apply()
    }
}
