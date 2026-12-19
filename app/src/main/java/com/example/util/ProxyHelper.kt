package com.example.util

import android.util.Log
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors

object ProxyHelper {
    private val executor = Executors.newCachedThreadPool()

    fun checkProxyReachability(host: String, port: Int, timeoutMs: Int = 3500, callback: (Boolean) -> Unit) {
        executor.execute {
            var socket: Socket? = null
            try {
                socket = Socket()
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                callback(true)
            } catch (e: Exception) {
                Log.w("ProxyHelper", "Proxy reachability check failed for $host:$port: ${e.message}")
                callback(false)
            } finally {
                try {
                    socket?.close()
                } catch (e: Exception) {}
            }
        }
    }

    fun applyProxy(host: String, port: Int, callback: (Boolean) -> Unit) {
        checkProxyReachability(host, port, 3500) { reachable ->
            if (!reachable) {
                Log.w("ProxyHelper", "Proxy $host:$port unreachable or dead. Falling back to Direct mode.")
                clearProxy { callback(false) }
                return@checkProxyReachability
            }

            if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                val proxyConfig = ProxyConfig.Builder()
                    .addProxyRule("$host:$port")
                    .build()
                try {
                    ProxyController.getInstance().setProxyOverride(proxyConfig, Executors.newSingleThreadExecutor(), {
                        Log.i("ProxyHelper", "Proxy override applied successfully: $host:$port")
                        callback(true)
                    })
                } catch (e: Exception) {
                    Log.e("ProxyHelper", "Failed to apply proxy override", e)
                    callback(false)
                }
            } else {
                callback(false)
            }
        }
    }

    fun clearProxy(callback: () -> Unit) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            try {
                ProxyController.getInstance().clearProxyOverride(Executors.newSingleThreadExecutor(), {
                    Log.i("ProxyHelper", "Proxy override cleared (Direct mode)")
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
