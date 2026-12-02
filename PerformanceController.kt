package com.stancode.lab

import android.app.Activity
import android.os.Build
import android.os.PowerManager
import android.view.Display
import android.view.WindowManager

const val PREFS_NAME = "stan_performance"

enum class PerformanceProfile(val title: String, val description: String) {
    POWER_SAVER("Power Saver", "Prioritises lower heat and battery use"),
    BALANCED("Balanced", "A practical everyday setting"),
    PERFORMANCE("Performance", "Keeps the app responsive while monitoring heat"),
    EXTREME("Extreme", "Requests the selected display rate; no CPU/GPU overclock")
}

data class DeviceSnapshot(
    val displayRate: Float,
    val supportedRates: List<Float>,
    val memoryAvailableMb: Long,
    val memoryTotalMb: Long,
    val batteryPercent: Int?,
    val thermalStatus: Int?,
    val powerSave: Boolean
)

class PerformanceController(private val activity: Activity) {
    private val powerManager = activity.getSystemService(PowerManager::class.java)

    fun supportedRefreshRates(): List<Float> {
        val display = activity.windowManager.defaultDisplay
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            display.supportedModes.map { it.refreshRate }.distinct().sorted()
        } else {
            listOf(display.refreshRate)
        }
    }

    fun applyRefreshRequest(requestedFps: Int, thermalProtection: Boolean): Float {
        val rates = supportedRefreshRates()
        val currentThermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) powerManager.currentThermalStatus else 0
        val safeTarget = if (thermalProtection && currentThermal >= PowerManager.THERMAL_STATUS_SEVERE) {
            minOf(requestedFps.toFloat(), 60f)
        } else if (thermalProtection && currentThermal >= PowerManager.THERMAL_STATUS_MODERATE) {
            minOf(requestedFps.toFloat(), 90f)
        } else {
            requestedFps.toFloat()
        }
        val selected = rates.minByOrNull { kotlin.math.abs(it - safeTarget) } ?: activity.display?.refreshRate ?: 60f
        val params = activity.window.attributes
        params.preferredRefreshRate = selected
        activity.window.attributes = params
        return selected
    }

    fun snapshot(): DeviceSnapshot {
        val display = activity.windowManager.defaultDisplay
        val memory = android.app.ActivityManager.MemoryInfo()
        activity.getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(memory)
        val battery = activity.getSystemService(android.os.BatteryManager::class.java)
            .getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 }
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) powerManager.currentThermalStatus else null
        return DeviceSnapshot(
            displayRate = display.refreshRate,
            supportedRates = supportedRefreshRates(),
            memoryAvailableMb = memory.availMem / (1024L * 1024L),
            memoryTotalMb = memory.totalMem / (1024L * 1024L),
            batteryPercent = battery,
            thermalStatus = thermal,
            powerSave = powerManager.isPowerSaveMode
        )
    }
}

fun thermalLabel(status: Int?): String = when (status) {
    null -> "Not available on this Android version"
    PowerManager.THERMAL_STATUS_NONE -> "Normal"
    PowerManager.THERMAL_STATUS_LIGHT -> "Light"
    PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
    PowerManager.THERMAL_STATUS_SEVERE -> "Severe — rate request reduced"
    PowerManager.THERMAL_STATUS_CRITICAL -> "Critical — reduce workload"
    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown threshold"
    else -> "Unknown"
}
