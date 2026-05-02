package com.fank.wifimasterpro.model

data class ConnectionInfo(
    val ssid: String,
    val channel: Int,
    val localIp: String,
    val gatewayIp: String,
    val dns: String,          // 新增：DNS
    val deviceMac: String,    // 新增：本机 MAC
    val bssid: String,        // 新增：路由器 MAC (BSSID)
    val linkSpeed: String,    // 新增：连接速率 (Mbps)
    val protocol: String,     // 新增：协议 (如 WiFi 6)
    val signal: Int           // 新增：信号强度 (dBm)
)