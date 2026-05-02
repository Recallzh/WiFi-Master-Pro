package com.fank.wifimasterpro.model

data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val signalLevel: Int, // 信号强度 dBm
    val frequency: Int,   // 频率 MHz (例如 2412 或 5220)
    val security: String
) {
    // 辅助计算属性，方便 UI 直接调用
    val band: String get() = if (frequency > 5000) "5G" else "2.4G"

    val channel: Int get() = when (frequency) {
        // 简单的频率转信道公式 (真实场景可后续完善)
        in 2412..2484 -> (frequency - 2407) / 5
        in 5170..5825 -> (frequency - 5000) / 5
        else -> 0
    }

    // 根据信号强度返回对应的十六进制颜色 (绿、黄、红)
    val signalStrengthColor: Long get() = when {
        signalLevel >= -50 -> 0xFF10B981 // 极佳 (Emerald)
        signalLevel >= -70 -> 0xFFF59E0B // 一般 (Amber)
        else -> 0xFFEF4444 // 极弱 (Rose)
    }
}