package com.example.util

import android.content.Context
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.util.concurrent.Executors

object ProxyHelper {
    fun applyProxy(context: Context, host: String, port: Int, callback: (Boolean) -> Unit) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            val proxyConfig = ProxyConfig.Builder()
                .addProxyRule("$host:$port")
                .build()
            ProxyController.getInstance().setProxyOverride(proxyConfig, Executors.newSingleThreadExecutor(), {
                callback(true)
            })
        } else {
            callback(false)
        }
    }

    fun clearProxy(context: Context, callback: () -> Unit) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            ProxyController.getInstance().clearProxyOverride(Executors.newSingleThreadExecutor(), {
                callback()
            })
        } else {
            callback()
        }
    }
}
