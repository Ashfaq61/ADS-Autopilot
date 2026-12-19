package com.example.util

import java.io.File

object RootCheckUtil {
    fun isDeviceRooted(): Boolean {
        return checkTestKeys() || checkSuBinaries() || checkSuperuserApk()
    }

    private fun checkTestKeys(): Boolean {
        val buildTags = android.os.Build.TAGS
        return buildTags != null && buildTags.contains("test-keys")
    }

    private fun checkSuBinaries(): Boolean {
        val paths = arrayOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/su",
            "/system/bin/.ext/.su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su"
        )
        for (path in paths) {
            if (File(path).exists()) return true
        }
        return false
    }

    private fun checkSuperuserApk(): Boolean {
        val paths = arrayOf(
            "/system/app/Superuser.apk",
            "/system/app/SuperSU/SuperSU.apk",
            "/vendor/app/Superuser.apk"
        )
        for (path in paths) {
            if (File(path).exists()) return true
        }
        return false
    }
}
