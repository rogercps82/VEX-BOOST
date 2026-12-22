package com.vexboost.app.monitoring

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.StatFs
import android.app.ActivityManager
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import kotlin.math.max

data class SystemSnapshot(
    val cpuPercent: Int?,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val storageUsedGb: Double,
    val storageTotalGb: Double,
    val batteryPercent: Int?,
    val batteryTemperatureC: Double?
)

object SystemMonitor {
    suspend fun read(context: Context): SystemSnapshot = withContext(Dispatchers.IO) {
        val memory = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        val totalRam = memory.totalMem / (1024L * 1024L)
        val freeRam = memory.availMem / (1024L * 1024L)

        val dataStats = StatFs(context.filesDir.absolutePath)
        val totalBytes = dataStats.totalBytes
        val availableBytes = dataStats.availableBytes
        val totalGb = totalBytes / 1_000_000_000.0
        val usedGb = max(0L, totalBytes - availableBytes) / 1_000_000_000.0

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val battery = if (level >= 0 && scale > 0) (level * 100 / scale) else null
        val tempRaw = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val temperature = if (tempRaw >= 0) tempRaw / 10.0 else null

        val cpu = readCpuPercent()
        SystemSnapshot(
            cpuPercent = cpu,
            ramUsedMb = max(0L, totalRam - freeRam),
            ramTotalMb = totalRam,
            storageUsedGb = usedGb,
            storageTotalGb = totalGb,
            batteryPercent = battery,
            batteryTemperatureC = temperature
        )
    }

    private suspend fun readCpuPercent(): Int? {
        return try {
            val first = readCpuCounters() ?: return null
            delay(400)
            val second = readCpuCounters() ?: return null
            val totalDelta = second.first - first.first
            val idleDelta = second.second - first.second
            if (totalDelta <= 0L) null
            else (((totalDelta - idleDelta).toDouble() / totalDelta) * 100.0)
                .toInt().coerceIn(0, 100)
        } catch (_: Exception) {
            null
        }
    }

    private fun readCpuCounters(): Pair<Long, Long>? {
        val line = BufferedReader(FileReader(File("/proc/stat"))).use { it.readLine() } ?: return null
        val values = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (values.size < 4) return null
        val total = values.sum()
        val idle = values[3] + (values.getOrNull(4) ?: 0L)
        return total to idle
    }
}
