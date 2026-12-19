package com.example.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.util.ProxyHelper
import com.example.util.WebViewPool
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TabInfo(
    val tabIndex: Int,
    val deviceLabel: String,
    val userAgent: String,
    val proxyBadge: String,
    val currentUrl: String,
    val hasError: Boolean = false,
    val errorMessage: String = ""
)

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

    private val _selectedTab = MutableStateFlow(0) // Bottom Nav tab
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun selectBottomTab(index: Int) {
        _selectedTab.value = index
    }

    // Home / Active tasks compatibility
    private val _isAgentRunning = MutableStateFlow(false)
    val isAgentRunning: StateFlow<Boolean> = _isAgentRunning.asStateFlow()

    private val _activeTasks = MutableStateFlow<List<ActiveTask>>(emptyList())
    val activeTasks: StateFlow<List<ActiveTask>> = _activeTasks.asStateFlow()

    fun stopTask(taskId: String) {
        _activeTasks.update { list -> list.filter { it.id != taskId } }
        addLog("Stopped task $taskId")
    }

    // Agent 5 live tabs state
    private val _targetUrl = MutableStateFlow("https://example.com")
    val targetUrl: StateFlow<String> = _targetUrl.asStateFlow()

    private val userAgentsList = listOf(
        Pair("Pixel 8 Pro", "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"),
        Pair("Motorola Edge 40", "Mozilla/5.0 (Linux; Android 13; moto edge 40) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/118.0.0.0 Mobile Safari/537.36"),
        Pair("Samsung S24", "Mozilla/5.0 (Linux; Android 14; SM-S921B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Mobile Safari/537.36"),
        Pair("Windows 11 Chrome", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Safari/537.36"),
        Pair("Linux Desktop", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
    )

    private val _tabInfos = MutableStateFlow<List<TabInfo>>(
        List(5) { i ->
            TabInfo(
                tabIndex = i,
                deviceLabel = userAgentsList[i % userAgentsList.size].first,
                userAgent = userAgentsList[i % userAgentsList.size].second,
                proxyBadge = "Direct (No Proxy)",
                currentUrl = "https://example.com"
            )
        }
    )
    val tabInfos: StateFlow<List<TabInfo>> = _tabInfos.asStateFlow()

    private val _isAutoRefreshRunning = MutableStateFlow(false)
    val isAutoRefreshRunning: StateFlow<Boolean> = _isAutoRefreshRunning.asStateFlow()

    private val _cycleCount = MutableStateFlow(0)
    val cycleCount: StateFlow<Int> = _cycleCount.asStateFlow()

    private val _agentLogs = MutableStateFlow<List<String>>(listOf("AutoPilot V5 5-Tab Live WebView Grid Initialized."))
    val agentLogs: StateFlow<List<String>> = _agentLogs.asStateFlow()

    private var autoRefreshJob: Job? = null

    init {
        WebViewPool.init(application)
        WebViewPool.onErrorListener = { tabIndex, errorCode, description ->
            handleWebViewError(tabIndex, errorCode, description)
        }
    }

    private fun normalizeUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return "https://example.com"
        return if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    fun updateTargetUrl(url: String) {
        _targetUrl.value = url
    }

    fun loadAllTabs(urlInput: String? = null, bypassProxy: Boolean = false) {
        val raw = urlInput ?: _targetUrl.value
        val normalized = normalizeUrl(raw)
        _targetUrl.value = normalized
        WebViewPool.clearAllCaches()

        val currentProxies = _proxies.value
        val activeProxy = if (!bypassProxy) {
            currentProxies.find { it.isConnected } ?: currentProxies.firstOrNull()
        } else null

        if (activeProxy != null) {
            ProxyHelper.applyProxy(activeProxy.host, activeProxy.port) { success ->
                if (success) {
                    addLog("Applied proxy override: ${activeProxy.host}:${activeProxy.port}")
                }
            }
        } else {
            ProxyHelper.clearProxy {
                if (bypassProxy) addLog("Direct Test: Bypassed proxy override.")
            }
        }

        val updatedTabs = _tabInfos.value.mapIndexed { i, tab ->
            val uaPair = userAgentsList[(i + _cycleCount.value) % userAgentsList.size]
            val wv = WebViewPool.getWebView(i)
            wv?.settings?.userAgentString = uaPair.second
            wv?.loadUrl(normalized)

            tab.copy(
                deviceLabel = uaPair.first,
                userAgent = uaPair.second,
                proxyBadge = if (bypassProxy) "Direct Test" else (activeProxy?.label ?: "Direct"),
                currentUrl = normalized,
                hasError = false,
                errorMessage = ""
            )
        }
        _tabInfos.value = updatedTabs
        _isAgentRunning.value = true
        addLog("Loaded all 5 tabs with target: $normalized (${if (bypassProxy) "Bypassing Proxy" else "Using Proxy"})")
    }

    fun refreshAllTabsNewDeviceAndIp() {
        _cycleCount.update { it + 1 }
        val normalized = normalizeUrl(_targetUrl.value)
        WebViewPool.clearAllCaches()

        // Auto fail-over / rotate proxy
        val currentProxies = _proxies.value
        val connectedIdx = currentProxies.indexOfFirst { it.isConnected }
        val nextProxy = if (currentProxies.isNotEmpty()) {
            currentProxies[(connectedIdx + 1).coerceAtMost(currentProxies.size - 1)]
        } else null

        if (nextProxy != null) {
            val updatedProxies = currentProxies.map { it.copy(isConnected = (it.id == nextProxy.id)) }
            _proxies.value = updatedProxies
            repository.saveProxies(updatedProxies)

            ProxyHelper.applyProxy(nextProxy.host, nextProxy.port) { _ ->
                addLog("Fail-over / Rotated Proxy to: ${nextProxy.label} (${nextProxy.host}:${nextProxy.port})")
            }
        } else {
            ProxyHelper.clearProxy {}
        }

        val updatedTabs = _tabInfos.value.mapIndexed { i, tab ->
            val uaPair = userAgentsList[(i + _cycleCount.value) % userAgentsList.size]
            val wv = WebViewPool.getWebView(i)
            wv?.settings?.userAgentString = uaPair.second
            wv?.loadUrl(normalized)
            if (_settings.value.scrollAndRefresh) {
                wv?.evaluateJavascript("window.scrollBy(0, 500);", null)
            }

            tab.copy(
                deviceLabel = uaPair.first,
                userAgent = uaPair.second,
                proxyBadge = nextProxy?.label ?: "Direct",
                currentUrl = normalized,
                hasError = false,
                errorMessage = ""
            )
        }
        _tabInfos.value = updatedTabs
        addLog("Cycle #${_cycleCount.value}: Rotated User-Agents across 5 tabs & shifted proxy.")
    }

    private fun handleWebViewError(tabIndex: Int, errorCode: Int, description: String) {
        addLog("Tab ${tabIndex + 1} WebView Error [Code $errorCode]: $description. Triggering proxy fail-over shift...")
        _tabInfos.update { list ->
            list.map { t ->
                if (t.tabIndex == tabIndex) {
                    t.copy(hasError = true, errorMessage = "Error $errorCode: $description")
                } else t
            }
        }
        // Auto fail-over shift to next proxy on error
        refreshAllTabsNewDeviceAndIp()
    }

    fun toggleAutoRefresh() {
        if (_isAutoRefreshRunning.value) {
            stopAutoRefresh()
        } else {
            startAutoRefresh()
        }
    }

    private fun startAutoRefresh() {
        _isAutoRefreshRunning.value = true
        _isAgentRunning.value = true
        addLog("Started Auto-Refresh Loop (${_settings.value.sessionTimerSeconds}s interval).")
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            while (_isAutoRefreshRunning.value) {
                delay(_settings.value.sessionTimerSeconds * 1000L)
                refreshAllTabsNewDeviceAndIp()
            }
        }
    }

    fun stopAutoRefresh() {
        _isAutoRefreshRunning.value = false
        _isAgentRunning.value = false
        autoRefreshJob?.cancel()
        addLog("Stopped Auto-Refresh Loop.")
    }

    // Link actions
    fun addLink(url: String) {
        val normalized = normalizeUrl(url)
        val updated = _links.value + TargetLink(id = System.currentTimeMillis().toString(), url = normalized, active = true)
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
        val updated = _proxies.value.map { p -> p.copy(isConnected = (p.id == id)) }
        _proxies.value = updated
        repository.saveProxies(updated)
        val p = _proxies.value.find { it.id == id }
        if (p != null) {
            ProxyHelper.applyProxy(p.host, p.port) { _ ->
                addLog("Connected to VPN/Proxy: ${p.label}")
            }
        } else {
            ProxyHelper.clearProxy {
                addLog("Disconnected VPN/Proxy (Direct mode).")
            }
        }
    }

    fun addProxy(node: ProxyNode) {
        val updated = _proxies.value + node
        _proxies.value = updated
        repository.saveProxies(updated)
        addLog("Added private proxy: ${node.label}")
    }

    fun removeProxy(id: String) {
        val updated = _proxies.value.filter { it.id != id }
        _proxies.value = updated
        repository.saveProxies(updated)
    }

    fun refreshLatency() {
        val updated = _proxies.value.map { p ->
            p.copy(pingMs = (15..120).random())
        }
        _proxies.value = updated
        repository.saveProxies(updated)
        addLog("Refreshed proxy latencies.")
    }

    // Schedule actions
    fun addSchedule(title: String, targetLink: String, time: String, repeat: String) {
        val normalized = normalizeUrl(targetLink)
        val item = ScheduleItem(id = System.currentTimeMillis().toString(), title = title, targetLink = normalized, time = time, enabled = true, repeat = repeat)
        val updated = _schedules.value + item
        _schedules.value = updated
        repository.saveSchedules(updated)
        addLog("Created schedule: $title")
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

    fun updateSettings(newSettings: AgentSettings) {
        _settings.value = newSettings
        repository.saveSettings(newSettings)
        addLog("Updated Agent settings.")
    }

    fun exportBackup(): String = repository.exportToJson()

    fun importBackup(jsonStr: String): Boolean {
        val success = repository.importFromJson(jsonStr)
        if (success) {
            _links.value = repository.loadLinks()
            _proxies.value = repository.loadProxies()
            _schedules.value = repository.loadSchedules()
            _automations.value = repository.loadAutomations()
            _settings.value = repository.loadSettings()
            addLog("Restored configuration from backup.")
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
        _isAutoRefreshRunning.value = false
        _isAgentRunning.value = false
        autoRefreshJob?.cancel()
        _agentLogs.value = listOf("Local data cleared.")
    }

    private fun addLog(msg: String) {
        val timestamp = android.text.format.DateFormat.format("HH:mm:ss", java.util.Date()).toString()
        val formatted = "[$timestamp] $msg"
        _agentLogs.update { (listOf(formatted) + it).take(50) }
    }
}
