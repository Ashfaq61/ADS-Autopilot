package com.example.util

import android.util.Log
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.util.concurrent.Executors

object ProxyHelper {
    fun applyProxy(host: String, port: Int, callback: (Boolean) -> Unit) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            val proxyConfig = ProxyConfig.Builder()
                .addProxyRule("$host:$port")
                .build()
            try {
                ProxyController.getInstance().setProxyOverride(proxyConfig, Executors.newSingleThreadExecutor(), {
                    Log.i("ProxyHelper", "Proxy override applied: $host:$port")
                    callback(true)
                })
            } catch (e: Exception) {
                Log.e("ProxyHelper", "Failed to apply proxy override", e)
                callback(false)
            }
        } else {
            Log.w("ProxyHelper", "PROXY_OVERRIDE not supported")
            callback(false)
        }
    }

    fun clearProxy(callback: () -> Unit) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            try {
                ProxyController.getInstance().clearProxyOverride(Executors.newSingleThreadExecutor(), {
                    Log.i("ProxyHelper", "Proxy override cleared")
                    callback()
                })
            } catch (e: Exception) {
                callback()
            }
        } else {
            callback()
        }
    }
}
