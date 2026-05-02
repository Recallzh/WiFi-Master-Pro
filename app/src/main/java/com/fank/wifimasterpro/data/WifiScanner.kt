package com.fank.wifimasterpro.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.fank.wifimasterpro.model.ConnectionInfo
import com.fank.wifimasterpro.model.WifiNetwork
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class WifiScanner(private val context: Context) {

    // 获取系统底层的 WifiManager 服务
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    /**
     * 获取当前连接的 Wi-Fi 详细信息 (IP, 网关, 信道, 速率, 协议等)
     */
    fun getCurrentConnection(): ConnectionInfo? {
        val wifiInfo = wifiManager.connectionInfo

        // networkId 为 -1 通常代表当前没有连接任何 Wi-Fi
        if (wifiInfo.networkId == -1) return null

        // 1. 处理 SSID (去除系统自带的冗余双引号)
        val rawSsid = wifiInfo.ssid ?: ""
        val ssid = if (rawSsid == "<unknown ssid>") "未知/隐藏" else rawSsid.removeSurrounding("\"")

        // 2. 获取协议 (WiFi 4/5/6/7) - 注意：此 API 需要 Android 11 (API 30) 及以上
        val protocol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (wifiInfo.wifiStandard) {
                ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4 (n)"
                ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5 (ac)"
                ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6 (ax)"
                ScanResult.WIFI_STANDARD_11BE -> "Wi-Fi 7 (be)"
                else -> "Standard"
            }
        } else {
            "Wi-Fi" // 低版本 Android 无法直接从 WifiInfo 获取标准
        }

        // 3. 获取速率与信号
        val linkSpeed = "${wifiInfo.linkSpeed} Mbps"
        val signal = wifiInfo.rssi

        // 4. 获取 DHCP 路由信息并格式化 IP 和 DNS
        val dhcpInfo = wifiManager.dhcpInfo
        val localIp = formatIpAddress(dhcpInfo.ipAddress)
        val gatewayIp = formatIpAddress(dhcpInfo.gateway)
        val dns = formatIpAddress(dhcpInfo.dns1)

        // 5. 获取 MAC 地址
        // 注意：Android 6.0+ 本机 MAC 会被系统随机化或隐藏返回 02:00:00:00:00:00
        val bssid = wifiInfo.bssid ?: "00:00:00:00:00:00"
        val deviceMac = "隐私保护"

        return ConnectionInfo(
            ssid = ssid,
            channel = calculateChannel(wifiInfo.frequency),
            localIp = localIp,
            gatewayIp = gatewayIp,
            dns = dns,
            deviceMac = deviceMac,
            bssid = bssid,
            linkSpeed = linkSpeed,
            protocol = protocol,
            signal = signal
        )
    }

    /**
     * 辅助计算信道
     */
    private fun calculateChannel(freq: Int): Int = when {
        freq in 2412..2484 -> (freq - 2407) / 5
        freq in 5170..5825 -> (freq - 5000) / 5
        else -> 0
    }

    /**
     * 将 Android 底层的 Int 型 IP 转换为人类可读的 x.x.x.x 字符串
     */
    private fun formatIpAddress(ipInt: Int): String {
        if (ipInt == 0) return "0.0.0.0"
        return "${ipInt and 0xFF}.${ipInt shr 8 and 0xFF}.${ipInt shr 16 and 0xFF}.${ipInt shr 24 and 0xFF}"
    }

    /**
     * 将系统的 Wi-Fi 扫描广播封装成 Kotlin Flow 流
     * 这样 UI 层只需要 collect 这个流，就能自动响应数据变化
     */
    fun startScanAndListen(): Flow<List<WifiNetwork>> = callbackFlow {
        // 定义一个广播接收器来监听扫描完成的信号
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val success = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false) ?: false
                if (success) {
                    Log.d("WifiScanner", "扫描成功，正在解析数据...")
                    trySend(getFormattedResults())
                } else {
                    // 如果扫描节流或失败，返回之前的旧缓存数据
                    Log.w("WifiScanner", "扫描未更新 (可能被系统节流)，返回缓存数据")
                    trySend(getFormattedResults())
                }
            }
        }

        // 注册广播接收器
        val intentFilter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        context.registerReceiver(receiver, intentFilter)

        // 触发一次主动扫描 (注意：系统可能会忽略此请求并节流)
        val scanStarted = wifiManager.startScan()
        if (!scanStarted) {
            Log.e("WifiScanner", "触发扫描失败！系统可能正在节流。")
            // 即使失败，也把现有的缓存发出去，保证 UI 不会一直空着
            trySend(getFormattedResults())
        }

        // 当 Flow 被取消收集时 (比如页面销毁)，自动注销广播，防止内存泄漏
        awaitClose {
            context.unregisterReceiver(receiver)
        }
    }

    /**
     * 获取系统原始的 ScanResult，并转换为我们的 UI 模型 WifiNetwork
     */
    private fun getFormattedResults(): List<WifiNetwork> {
        val rawResults: List<ScanResult> = try {
            wifiManager.scanResults
        } catch (e: SecurityException) {
            Log.e("WifiScanner", "缺少精确位置权限导致获取失败", e)
            emptyList()
        }

        // 映射数据结构，并按信号强度从强到弱排序
        return rawResults.map { scanResult ->
            WifiNetwork(
                // 兼容较新版本的 SSID 获取方式
                ssid = scanResult.SSID ?: "",
                bssid = scanResult.BSSID ?: "",
                signalLevel = scanResult.level,
                frequency = scanResult.frequency,
                security = parseSecurity(scanResult.capabilities)
            )
        }.sortedByDescending { it.signalLevel } // 信号强的排在前面
    }

    /**
     * 简单的加密方式解析器
     */
    private fun parseSecurity(capabilities: String): String {
        return when {
            capabilities.contains("WPA3") -> "WPA3"
            capabilities.contains("WPA2") -> "WPA2"
            capabilities.contains("WPA") -> "WPA"
            capabilities.contains("WEP") -> "WEP"
            capabilities.contains("ESS") || capabilities.isEmpty() -> "开放网络" // 无密码
            else -> "未知"
        }
    }
}