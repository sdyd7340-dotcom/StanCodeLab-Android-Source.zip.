package com.stancode.lab

import android.os.Build
import java.io.File
import java.util.Locale

data class ChipInfo(
    val label: String,
    val rawSoc: String,
    val hardware: String,
    val family: String,
    val tier: Int,
    val isSnapdragon: Boolean
)

object CpuDetector {
    fun detect(): ChipInfo {
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL.orEmpty() else ""
        val socVendor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MANUFACTURER.orEmpty() else ""
        val hardware = listOf(Build.HARDWARE, Build.BOARD, Build.DEVICE).filter { it.isNotBlank() }.joinToString(" / ")
        val cpuInfo = runCatching { File("/proc/cpuinfo").readText().take(24_000) }.getOrDefault("")
        val all = "$soc $socVendor $hardware $cpuInfo".lowercase(Locale.ROOT)

        val mappings = listOf(
            Triple("sm8735", "Snapdragon 8s Gen 4", 9),
            Triple("8s gen 4", "Snapdragon 8s Gen 4", 9),
            Triple("sm8750", "Snapdragon 8 Elite", 10),
            Triple("sm8635", "Snapdragon 8s Gen 3", 8),
            Triple("8s gen 3", "Snapdragon 8s Gen 3", 8),
            Triple("8 elite", "Snapdragon 8 Elite", 10),
            Triple("sm8650", "Snapdragon 8 Gen 3", 9),
            Triple("8 gen 3", "Snapdragon 8 Gen 3", 9),
            Triple("sm8550", "Snapdragon 8 Gen 2", 9),
            Triple("8 gen 2", "Snapdragon 8 Gen 2", 9),
            Triple("sm8475", "Snapdragon 8+ Gen 1", 8),
            Triple("8+ gen 1", "Snapdragon 8+ Gen 1", 8),
            Triple("sm8450", "Snapdragon 8 Gen 1", 7),
            Triple("8 gen 1", "Snapdragon 8 Gen 1", 7),
            Triple("sm8350", "Snapdragon 888 family", 6),
            Triple("888", "Snapdragon 888 family", 6),
            Triple("sm8250", "Snapdragon 865/870 family (variant unknown)", 5),
            Triple("870", "Snapdragon 870", 5),
            Triple("865", "Snapdragon 865", 5),
            Triple("sm8150", "Snapdragon 855 family", 4),
            Triple("sm7675", "Snapdragon 7+ Gen 3", 7),
            Triple("7+ gen 3", "Snapdragon 7+ Gen 3", 7),
            Triple("sm7550", "Snapdragon 7 Gen 3", 6),
            Triple("7 gen 3", "Snapdragon 7 Gen 3", 6),
            Triple("sm7635", "Snapdragon 7s Gen 3", 5),
            Triple("7s gen 3", "Snapdragon 7s Gen 3", 5),
            Triple("sm7475", "Snapdragon 7+ Gen 2", 6),
            Triple("7+ gen 2", "Snapdragon 7+ Gen 2", 6),
            Triple("sm7450", "Snapdragon 7 Gen 1 family", 4),
            Triple("7 gen 1", "Snapdragon 7 Gen 1", 4),
            Triple("sm7325", "Snapdragon 778G family", 4),
            Triple("778g", "Snapdragon 778G family", 4),
            Triple("sm6375", "Snapdragon 6 family", 3),
            Triple("sm6450", "Snapdragon 6 Gen 1", 4)
        )
        val hit = mappings.firstOrNull { (key, _, _) -> all.contains(key) }
        if (hit != null) {
            return ChipInfo(hit.second, soc.ifBlank { hit.first }, hardware, "Snapdragon", hit.third, true)
        }
        val isQualcomm = all.contains("qcom") || all.contains("qualcomm") || all.contains("snapdragon")
        return ChipInfo(
            label = if (isQualcomm) "Qualcomm Snapdragon (model not identified)" else "Chipset not identified",
            rawSoc = soc.ifBlank { "Unavailable on this Android version" },
            hardware = hardware,
            family = if (isQualcomm) "Snapdragon" else "Unknown",
            tier = 0,
            isSnapdragon = isQualcomm
        )
    }

    fun recommendedProfile(chip: ChipInfo): PerformanceProfile = when {
        chip.tier >= 9 -> PerformanceProfile.PERFORMANCE
        chip.tier >= 6 -> PerformanceProfile.BALANCED
        chip.tier in 1..5 -> PerformanceProfile.BALANCED
        else -> PerformanceProfile.BALANCED
    }
}
