package com.example.util

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

object WebViewPool {
    private val webViews = mutableListOf<WebView>()
    var onErrorListener: ((tabIndex: Int, errorCode: Int, description: String) -> Unit)? = null

    fun init(context: Context) {
        if (webViews.isEmpty()) {
            for (i in 0 until 5) {
                val wv = WebView(context.applicationContext).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                val code = error?.errorCode ?: -1
                                val desc = error?.description?.toString() ?: "Unknown error"
                                onErrorListener?.invoke(i, code, desc)
                            }
                        }
                    }
                }
                webViews.add(wv)
            }
        }
    }

    fun getWebView(index: Int): WebView? = webViews.getOrNull(index)

    fun getAll(): List<WebView> = webViews

    fun clearAllCaches() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
        } catch (e: Exception) {}
        webViews.forEach { wv ->
            try {
                wv.clearCache(true)
                wv.clearHistory()
            } catch (e: Exception) {}
        }
    }
}
