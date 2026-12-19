package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AutoPilotRepository(context: Context) {
    private val prefs = context.getSharedPreferences("autopilot_prefs", Context.MODE_PRIVATE)

    fun loadLinks(): MutableList<TargetLink> {
        val jsonStr = prefs.getString("links", null) ?: return defaultLinks()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<TargetLink>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    TargetLink(
                        id = obj.getString("id"),
                        url = obj.getString("url"),
                        active = obj.optBoolean("active", true)
                    )
                )
            }
            if (list.isEmpty()) defaultLinks() else list
        } catch (e: Exception) {
            defaultLinks()
        }
    }

    fun saveLinks(links: List<TargetLink>) {
        val arr = JSONArray()
        for (l in links) {
            val obj = JSONObject().apply {
                put("id", l.id)
                put("url", l.url)
                put("active", l.active)
            }
            arr.put(obj)
        }
        prefs.edit().putString("links", arr.toString()).apply()
    }

    fun loadProxies(): MutableList<ProxyNode> {
        val jsonStr = prefs.getString("proxies", null) ?: return defaultProxies()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<ProxyNode>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ProxyNode(
                        id = obj.getString("id"),
                        label = obj.getString("label"),
                        country = obj.getString("country"),
                        host = obj.getString("host"),
                        port = obj.getInt("port"),
                        protocol = obj.getString("protocol"),
                        type = obj.getString("type"),
                        pingMs = obj.getInt("pingMs"),
                        isConnected = obj.optBoolean("isConnected", false),
                        relayInfo = obj.optString("relayInfo", "1 relay")
                    )
                )
            }
            if (list.isEmpty()) defaultProxies() else list
        } catch (e: Exception) {
            defaultProxies()
        }
    }

    fun saveProxies(proxies: List<ProxyNode>) {
        val arr = JSONArray()
        for (p in proxies) {
            val obj = JSONObject().apply {
                put("id", p.id)
                put("label", p.label)
                put("country", p.country)
                put("host", p.host)
                put("port", p.port)
                put("protocol", p.protocol)
                put("type", p.type)
                put("pingMs", p.pingMs)
                put("isConnected", p.isConnected)
                put("relayInfo", p.relayInfo)
            }
            arr.put(obj)
        }
        prefs.edit().putString("proxies", arr.toString()).apply()
    }

    fun loadSchedules(): MutableList<ScheduleItem> {
        val jsonStr = prefs.getString("schedules", null) ?: return defaultSchedules()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<ScheduleItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ScheduleItem(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        targetLink = obj.getString("targetLink"),
                        time = obj.getString("time"),
                        enabled = obj.optBoolean("enabled", true),
                        repeat = obj.optString("repeat", "Daily")
                    )
                )
            }
            if (list.isEmpty()) defaultSchedules() else list
        } catch (e: Exception) {
            defaultSchedules()
        }
    }

    fun saveSchedules(schedules: List<ScheduleItem>) {
        val arr = JSONArray()
        for (s in schedules) {
            val obj = JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("targetLink", s.targetLink)
                put("time", s.time)
                put("enabled", s.enabled)
                put("repeat", s.repeat)
            }
            arr.put(obj)
        }
        prefs.edit().putString("schedules", arr.toString()).apply()
    }

    fun loadAutomations(): MutableList<AutomationRule> {
        val jsonStr = prefs.getString("automations", null) ?: return defaultAutomations()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<AutomationRule>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    AutomationRule(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        triggerType = obj.getString("triggerType"),
                        actionDetails = obj.getString("actionDetails"),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
            if (list.isEmpty()) defaultAutomations() else list
        } catch (e: Exception) {
            defaultAutomations()
        }
    }

    fun saveAutomations(automations: List<AutomationRule>) {
        val arr = JSONArray()
        for (a in automations) {
            val obj = JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("triggerType", a.triggerType)
                put("actionDetails", a.actionDetails)
                put("enabled", a.enabled)
            }
            arr.put(obj)
        }
        prefs.edit().putString("automations", arr.toString()).apply()
    }

    fun loadSettings(): AgentSettings {
        val rootAccess = prefs.getBoolean("setting_root", true)
        val identity = prefs.getString("setting_identity", "Mixed") ?: "Mixed"
        val timer = prefs.getInt("setting_timer", 60)
        val scroll = prefs.getBoolean("setting_scroll", true)
        val residential = prefs.getBoolean("setting_residential", true)
        return AgentSettings(rootAccess, identity, timer, scroll, residential)
    }

    fun saveSettings(settings: AgentSettings) {
        prefs.edit()
            .putBoolean("setting_root", settings.rootAccess)
            .putString("setting_identity", settings.sessionIdentity)
            .putInt("setting_timer", settings.sessionTimerSeconds)
            .putBoolean("setting_scroll", settings.scrollAndRefresh)
            .putBoolean("setting_residential", settings.residentialIpAuto)
            .apply()
    }

    fun exportToJson(): String {
        val root = JSONObject()
        root.put("links", JSONArray(prefs.getString("links", "[]")))
        root.put("proxies", JSONArray(prefs.getString("proxies", "[]")))
        root.put("schedules", JSONArray(prefs.getString("schedules", "[]")))
        root.put("automations", JSONArray(prefs.getString("automations", "[]")))
        return root.toString(2)
    }

    fun importFromJson(jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)
            if (root.has("links")) prefs.edit().putString("links", root.getJSONArray("links").toString()).apply()
            if (root.has("proxies")) prefs.edit().putString("proxies", root.getJSONArray("proxies").toString()).apply()
            if (root.has("schedules")) prefs.edit().putString("schedules", root.getJSONArray("schedules").toString()).apply()
            if (root.has("automations")) prefs.edit().putString("automations", root.getJSONArray("automations").toString()).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun defaultLinks() = mutableListOf(
        TargetLink("1", "https://example.com", true),
        TargetLink("2", "https://github.com", true),
        TargetLink("3", "https://httpbin.org/ip", true)
    )

    private fun defaultProxies() = mutableListOf(
        ProxyNode("p1", "Hungary Residential Pro", "Hungary", "185.220.101.5", 1080, "SOCKS5", "Paid Pro", 24, true, "1 relay"),
        ProxyNode("p2", "Vietnam High-Speed ISP", "Vietnam", "14.232.112.45", 8080, "SOCKS5", "Paid Pro", 38, false, "2 relays"),
        ProxyNode("p3", "Viettel Broadband Node", "Vietnam", "113.160.2.12", 3128, "HTTP", "Free ISP", 45, false, "Direct"),
        ProxyNode("p4", "INETACADEMY Node", "United States", "64.104.28.10", 1080, "SOCKS5", "Free ISP", 62, false, "Direct"),
        ProxyNode("p5", "V-T KOM Ipari Node", "Germany", "89.144.2.90", 80, "HTTPS", "Free ISP", 75, false, "Direct")
    )

    private fun defaultSchedules() = mutableListOf(
        ScheduleItem("s1", "Morning Session Check", "https://example.com", "08:30 AM", true, "Daily"),
        ScheduleItem("s2", "IP Rotation & Ping", "https://httpbin.org/ip", "12:00 PM", true, "Hourly"),
        ScheduleItem("s3", "Nightly Workflow Audit", "https://github.com", "11:00 PM", false, "Weekly")
    )

    private fun defaultAutomations() = mutableListOf(
        AutomationRule("a1", "Timed Session Worker", "Timed Session", "Runs 60s active browser emulation", true),
        AutomationRule("a2", "Scheduled Check Rule", "Scheduled Check", "Pings targets and verifies residential IP", true),
        AutomationRule("a3", "Proxy Rotation Rule", "Proxy Rotation", "Auto-switches to lowest ping node on failure", false)
    )
}
