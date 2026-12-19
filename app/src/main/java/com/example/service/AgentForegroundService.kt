package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.NotificationCompat
import java.util.concurrent.atomic.AtomicInteger

class AgentForegroundService : Service() {
    companion object {
        const val CHANNEL_ID = "autopilot_agent"
        const val NOTIFICATION_ID = 2001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_URLS = "EXTRA_URLS"
        const val EXTRA_TIMER = "EXTRA_TIMER"
        const val EXTRA_IDENTITY = "EXTRA_IDENTITY"
        const val EXTRA_SCROLL = "EXTRA_SCROLL"

        val USER_AGENTS = mapOf(
            "Mobile" to "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36",
            "Motorola" to "Mozilla/5.0 (Linux; Android 13; moto g 5G) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/118.0.0.0 Mobile Safari/537.36",
            "Desktop" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Safari/537.36",
            "Linux Desktop" to "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        )
    }

    private var webView: WebView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var runnable: Runnable? = null
    private var urls: Array<String> = arrayOf("https://example.com")
    private var timerSec: Long = 30L
    private var identity: String = "Mixed"
    private var scrollAndRefresh: Boolean = true
    private val urlIndex = AtomicInteger(0)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                urls = intent.getStringArrayExtra(EXTRA_URLS) ?: arrayOf("https://example.com")
                timerSec = intent.getLongExtra(EXTRA_TIMER, 30L).coerceAtLeast(5L)
                identity = intent.getStringExtra(EXTRA_IDENTITY) ?: "Mixed"
                scrollAndRefresh = intent.getBooleanExtra(EXTRA_SCROLL, true)
                startAgentSession()
            }
            ACTION_STOP -> stopAgentSession()
        }
        return START_STICKY
    }

    private fun startAgentSession() {
        createNotificationChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AutoPilot Agent Active")
            .setContentText("Automating browser sessions & proxy routing...")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(NOTIFICATION_ID, notification)

        handler.post {
            if (webView == null) {
                webView = WebView(applicationContext).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (scrollAndRefresh) {
                                view?.evaluateJavascript("window.scrollBy(0, 600);", null)
                            }
                        }
                    }
                }
            }
            runAutomationLoop()
        }
    }

    private fun runAutomationLoop() {
        if (urls.isEmpty()) return
        val idx = urlIndex.getAndUpdate { (it + 1) % urls.size }
        val targetUrl = urls[idx]

        val uaKey = when (identity) {
            "Mobile" -> "Mobile"
            "Desktop" -> "Desktop"
            else -> if (idx % 2 == 0) "Motorola" else "Linux Desktop"
        }
        val ua = USER_AGENTS[uaKey] ?: USER_AGENTS["Mobile"]
        webView?.settings?.userAgentString = ua
        webView?.clearCache(true)
        webView?.loadUrl(targetUrl)

        runnable = Runnable {
            runAutomationLoop()
        }
        handler.postDelayed(runnable!!, timerSec * 1000L)
    }

    private fun stopAgentSession() {
        runnable?.let { handler.removeCallbacks(it) }
        webView?.destroy()
        webView = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AutoPilot Foreground Service Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopAgentSession()
        super.onDestroy()
    }
}
