package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import java.io.File

data class DeviceTelemetry(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val usedRamMb: Long,
    val ramUsageFraction: Float,
    val totalStorageGb: Float,
    val freeStorageGb: Float,
    val batteryPct: Int,
    val isCharging: Boolean,
    val batteryTempC: Float,
    val cpuCores: Int,
    val primaryAbi: String,
    val androidVersion: String,
    val deviceModel: String,
    val isNetworkOnline: Boolean,
    val networkType: String,
    val appFilesSizeMb: Float
)

/**
 * Reads genuine Android system telemetry with zero simulated values and zero fake RAM-cleaning claims.
 */
object DeviceMonitor {
    fun snapshot(context: Context): DeviceTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)
        val ramFraction = if (totalRamMb > 0) usedRamMb.toFloat() / totalRamMb.toFloat() else 0f

        val stat = StatFs(context.filesDir.absolutePath)
        val totalStorageGb = (stat.totalBytes / (1024f * 1024f * 1024f))
        val freeStorageGb = (stat.availableBytes / (1024f * 1024f * 1024f))

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = network?.let { cm.getNetworkCapabilities(it) }
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        val appBytes = folderSize(context.filesDir)
        return DeviceTelemetry(
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            usedRamMb = usedRamMb,
            ramUsageFraction = ramFraction.coerceIn(0f, 1f),
            totalStorageGb = totalStorageGb,
            freeStorageGb = freeStorageGb,
            batteryPct = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempTenths / 10f,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            isNetworkOnline = online,
            networkType = netType,
            appFilesSizeMb = appBytes / (1024f * 1024f)
        )
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun folderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format("%.1f MB", mb)
        return String.format("%.2f GB", mb / 1024.0)
    }
}
