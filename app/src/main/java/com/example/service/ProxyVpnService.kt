package com.example.service

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.IOException

class ProxyVpnService : VpnService() {
    companion object {
        const val ACTION_CONNECT = "com.example.service.START_VPN"
        const val ACTION_DISCONNECT = "com.example.service.STOP_VPN"
        private const val TAG = "ProxyVpnService"
    }

    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> connectVpn()
            ACTION_DISCONNECT -> disconnectVpn()
        }
        return START_STICKY
    }

    private fun connectVpn() {
        try {
            val builder = Builder()
                .setSession("AutoPilot Residential Proxy")
                .addAddress("10.0.0.2", 24)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("8.8.8.8")

            vpnInterface = builder.establish()
            Log.i(TAG, "VPN interface established successfully. (Integrates tun2socks / Xray core in native production)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to establish VPN interface", e)
        }
    }

    private fun disconnectVpn() {
        try {
            vpnInterface?.close()
            vpnInterface = null
            Log.i(TAG, "VPN interface disconnected.")
        } catch (e: IOException) {
            Log.e(TAG, "Error closing VPN interface", e)
        }
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        disconnectVpn()
    }
}
