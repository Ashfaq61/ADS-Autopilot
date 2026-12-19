package com.example.util

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

object WebViewPool {
    private val webViews = mutableListOf<WebView>()

    fun init(context: Context) {
        if (webViews.isEmpty()) {
            for (i in 0 until 5) {
                val wv = WebView(context.applicationContext).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            // Optional auto-scroll handled in service/viewmodel or on page finished
                        }
                    }
                }
                webViews.add(wv)
            }
        }
    }

    fun getWebView(index: Int): WebView? {
        return webViews.getOrNull(index)
    }

    fun getAll(): List<WebView> = webViews

    fun clearAllCaches() {
        val cookieManager = CookieManager.getInstance()
        try {
            cookieManager.removeAllCookies(null)
        } catch (e: Exception) {
            // ignore
        }
        webViews.forEach { wv ->
            try {
                wv.clearCache(true)
                wv.clearHistory()
            } catch (e: Exception) {
                // ignore
            }
        }
    }
}
