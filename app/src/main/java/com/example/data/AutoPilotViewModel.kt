package com.example.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AutoPilotViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AutoPilotRepository(application)

    private val _links = MutableStateFlow<List<TargetLink>>(repository.loadLinks())
    val links: StateFlow<List<TargetLink>> = _links.asStateFlow()

    private val _proxies = MutableStateFlow<List<ProxyNode>>(repository.loadProxies())
    val proxies: StateFlow<List<ProxyNode>> = _proxies.asStateFlow()

    private val _schedules = MutableStateFlow<List<ScheduleItem>>(repository.loadSchedules())
    val schedules: StateFlow<List<ScheduleItem>> = _schedules.asStateFlow()

    private val _automations = MutableStateFlow<List<AutomationRule>>(repository.loadAutomations())
    val automations: StateFlow<List<AutomationRule>> = _automations.asStateFlow()

    private val _settings = MutableStateFlow(repository.loadSettings())
    val settings: StateFlow<AgentSettings> = _settings.asStateFlow()

    // Agent live simulation state
    private val _isAgentRunning = MutableStateFlow(false)
    val isAgentRunning: StateFlow<Boolean> = _isAgentRunning.asStateFlow()

    private val _activeTasks = MutableStateFlow<List<ActiveTask>>(emptyList())
    val activeTasks: StateFlow<List<ActiveTask>> = _activeTasks.asStateFlow()

    private val _agentLogs = MutableStateFlow<List<String>>(listOf("System initialized. Ready for AutoPilot execution."))
    val agentLogs: StateFlow<List<String>> = _agentLogs.asStateFlow()

    private val _cycleCount = MutableStateFlow(0)
    val cycleCount: StateFlow<Int> = _cycleCount.asStateFlow()

    private val _activeTimerSeconds = MutableStateFlow(0)
    val activeTimerSeconds: StateFlow<Int> = _activeTimerSeconds.asStateFlow()

    private val _selectedTab = MutableStateFlow(0) // 0: Home, 1: Agent, 2: Automate, 3: VPN, 4: Profile
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private var agentJob: Job? = null

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    // Link actions
    fun addLink(url: String) {
        if (url.isBlank()) return
        val updated = _links.value + TargetLink(id = System.currentTimeMillis().toString(), url = url.trim(), active = true)
        _links.value = updated
        repository.saveLinks(updated)
    }

    fun removeLink(id: String) {
        val updated = _links.value.filter { it.id != id }
        _links.value = updated
        repository.saveLinks(updated)
    }

    fun toggleLinkActive(id: String) {
        val updated = _links.value.map { if (it.id == id) it.copy(active = !it.active) else it }
        _links.value = updated
        repository.saveLinks(updated)
    }

    // Proxy actions
    fun connectProxy(id: String) {
        val updated = _proxies.value.map { p ->
            p.copy(isConnected = (p.id == id))
        }
        _proxies.value = updated
        repository.saveProxies(updated)
        addLog("Connected to proxy node: ${_proxies.value.find { it.id == id }?.label ?: id}")
    }

    fun addProxy(node: ProxyNode) {
        val updated = _proxies.value + node
        _proxies.value = updated
        repository.saveProxies(updated)
        addLog("Added new private proxy: ${node.label} (${node.host}:${node.port})")
    }

    fun removeProxy(id: String) {
        val updated = _proxies.value.filter { it.id != id }
        _proxies.value = updated
        repository.saveProxies(updated)
    }

    fun refreshLatency() {
        val updated = _proxies.value.map { p ->
            val jitter = (-5..8).random()
            val newPing = (p.pingMs + jitter).coerceIn(12, 180)
            p.copy(pingMs = newPing)
        }
        _proxies.value = updated
        repository.saveProxies(updated)
        addLog("Refreshed latency for all VPN & proxy nodes.")
    }

    // Schedule actions
    fun addSchedule(title: String, targetLink: String, time: String, repeat: String) {
        val item = ScheduleItem(id = System.currentTimeMillis().toString(), title = title, targetLink = targetLink, time = time, enabled = true, repeat = repeat)
        val updated = _schedules.value + item
        _schedules.value = updated
        repository.saveSchedules(updated)
        addLog("Created schedule: $title at $time")
    }

    fun toggleSchedule(id: String) {
        val updated = _schedules.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        _schedules.value = updated
        repository.saveSchedules(updated)
    }

    fun removeSchedule(id: String) {
        val updated = _schedules.value.filter { it.id != id }
        _schedules.value = updated
        repository.saveSchedules(updated)
    }

    // Automation actions
    fun addAutomation(name: String, triggerType: String, actionDetails: String) {
        val rule = AutomationRule(id = System.currentTimeMillis().toString(), name = name, triggerType = triggerType, actionDetails = actionDetails, enabled = true)
        val updated = _automations.value + rule
        _automations.value = updated
        repository.saveAutomations(updated)
        addLog("Created automation rule: $name")
    }

    fun toggleAutomation(id: String) {
        val updated = _automations.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        _automations.value = updated
        repository.saveAutomations(updated)
    }

    fun removeAutomation(id: String) {
        val updated = _automations.value.filter { it.id != id }
        _automations.value = updated
        repository.saveAutomations(updated)
    }

    // Settings actions
    fun updateSettings(newSettings: AgentSettings) {
        _settings.value = newSettings
        repository.saveSettings(newSettings)
        addLog("Updated Agent settings (Root: ${newSettings.rootAccess}, Identity: ${newSettings.sessionIdentity})")
    }

    // Backup & Restore
    fun exportBackup(): String = repository.exportToJson()

    fun importBackup(jsonStr: String): Boolean {
        val success = repository.importFromJson(jsonStr)
        if (success) {
            _links.value = repository.loadLinks()
            _proxies.value = repository.loadProxies()
            _schedules.value = repository.loadSchedules()
            _automations.value = repository.loadAutomations()
            _settings.value = repository.loadSettings()
            addLog("Successfully restored configuration from backup.")
        }
        return success
    }

    fun clearLocalData() {
        repository.clearAll()
        _links.value = repository.loadLinks()
        _proxies.value = repository.loadProxies()
        _schedules.value = repository.loadSchedules()
        _automations.value = repository.loadAutomations()
        _settings.value = repository.loadSettings()
        _activeTasks.value = emptyList()
        _agentLogs.value = listOf("Local data cleared and reset to defaults.")
        _isAgentRunning.value = false
        agentJob?.cancel()
    }

    // Agent Simulation Control
    fun toggleAgent() {
        if (_isAgentRunning.value) {
            stopAgent()
        } else {
            startAgent()
        }
    }

    private fun startAgent() {
        _isAgentRunning.value = true
        addLog("Starting AutoPilot Popup Agent session...")
        
        val activeLinks = _links.value.filter { it.active }
        val tasks = activeLinks.mapIndexed { index, link ->
            ActiveTask(
                id = "task_$index",
                name = "Session #${index + 1}",
                targetUrl = link.url,
                status = "Running",
                durationSeconds = _settings.value.sessionTimerSeconds,
                progress = 0.1f
            )
        }
        _activeTasks.value = tasks

        agentJob?.cancel()
        agentJob = viewModelScope.launch {
            var timer = 0
            while (_isAgentRunning.value) {
                delay(1000L)
                timer++
                _activeTimerSeconds.value = timer
                if (timer % 5 == 0) {
                    _cycleCount.update { it + 1 }
                    addLog("Cycle #${_cycleCount.value}: Emulating identity [${_settings.value.sessionIdentity}], scrolling & refreshing tabs...")
                }
                _activeTasks.update { list ->
                    list.map { t ->
                        val newProg = (t.progress + 0.05f).coerceAtMost(1.0f)
                        t.copy(progress = if (newProg >= 1.0f) 0.1f else newProg)
                    }
                }
            }
        }
    }

    fun stopAgent() {
        _isAgentRunning.value = false
        agentJob?.cancel()
        _activeTasks.value = emptyList()
        addLog("AutoPilot Agent stopped.")
    }

    fun stopTask(taskId: String) {
        _activeTasks.update { list -> list.filter { it.id != taskId } }
        addLog("Stopped task $taskId")
        if (_activeTasks.value.isEmpty()) {
            stopAgent()
        }
    }

    private fun addLog(msg: String) {
        val timestamp = android.text.format.DateFormat.format("HH:mm:ss", java.util.Date()).toString()
        val formatted = "[$timestamp] $msg"
        _agentLogs.update { (listOf(formatted) + it).take(50) }
    }
}
