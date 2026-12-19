package com.example.data

data class TargetLink(
    val id: String,
    val url: String,
    val active: Boolean = true
)

data class ProxyNode(
    val id: String,
    val label: String,
    val country: String,
    val host: String,
    val port: Int,
    val protocol: String, // SOCKS5, HTTP, HTTPS
    val type: String, // Paid Pro, Free ISP, Private
    val pingMs: Int,
    val isConnected: Boolean = false,
    val relayInfo: String = "1 relay"
)

data class ScheduleItem(
    val id: String,
    val title: String,
    val targetLink: String,
    val time: String,
    val enabled: Boolean = true,
    val repeat: String = "Daily"
)

data class AutomationRule(
    val id: String,
    val name: String,
    val triggerType: String, // Timed Session, Scheduled Check, Proxy Rotation
    val actionDetails: String,
    val enabled: Boolean = true
)

data class ActiveTask(
    val id: String,
    val name: String,
    val targetUrl: String,
    val status: String, // "Running", "Paused"
    val durationSeconds: Int,
    val progress: Float // 0.0 to 1.0
)

data class AgentSettings(
    val rootAccess: Boolean = true,
    val sessionIdentity: String = "Mixed", // Mixed, Mobile, Desktop
    val sessionTimerSeconds: Int = 60,
    val scrollAndRefresh: Boolean = true,
    val residentialIpAuto: Boolean = true
)
