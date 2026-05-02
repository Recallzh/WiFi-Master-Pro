package com.fank.wifimasterpro.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fank.wifimasterpro.data.PingHelper
import com.fank.wifimasterpro.data.WifiScanner
import com.fank.wifimasterpro.database.AppDatabase
import com.fank.wifimasterpro.database.ScanRecord
import com.fank.wifimasterpro.model.ConnectionInfo
import com.fank.wifimasterpro.model.WifiNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class WifiViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner = WifiScanner(application)
    private val pingHelper = PingHelper()

    // 👇 初始化数据库 DAO
    private val scanRecordDao = AppDatabase.getDatabase(application).scanRecordDao()

    // --- 状态流 ---
    private val _wifiList = MutableStateFlow<List<WifiNetwork>>(emptyList())
    val wifiList: StateFlow<List<WifiNetwork>> = _wifiList.asStateFlow()

    private val _currentConnection = MutableStateFlow<ConnectionInfo?>(null)
    val currentConnection: StateFlow<ConnectionInfo?> = _currentConnection.asStateFlow()

    private val _isPinging = MutableStateFlow(false)
    val isPinging: StateFlow<Boolean> = _isPinging.asStateFlow()

    private val _pingLogs = MutableStateFlow<List<String>>(emptyList())
    val pingLogs: StateFlow<List<String>> = _pingLogs.asStateFlow()

    // 👇 新增：从数据库读取的所有历史快照，直接转化为可被 UI 监听的 StateFlow
    val historyRecords: StateFlow<List<ScanRecord>> = scanRecordDao.getAllRecords()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private var scanJob: Job? = null

    init {
        startScanning()
        startRealTimeDashboardMonitor()
    }

    fun refreshScan() {
        startScanning()
    }

    private fun startScanning() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            scanner.startScanAndListen().collect { networks ->
                _wifiList.value = networks
            }
        }
    }

    private fun startRealTimeDashboardMonitor() {
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                _currentConnection.value = scanner.getCurrentConnection()
                delay(1000L)
            }
        }
    }

    fun connectToHiddenNetwork(ssid: String, security: String, password: String) {
        println("准备连接隐藏网络 -> SSID: $ssid, 安全性: $security, 密码: $password")
    }

    fun pingGateway() {
        val gateway = _currentConnection.value?.gatewayIp ?: return
        if (gateway == "0.0.0.0" || _isPinging.value) return

        viewModelScope.launch {
            _isPinging.value = true
            _pingLogs.value = listOf(
                "WIFI MASTER PRO TERMINAL v1.0",
                "Initializing ping sequence to Gateway: $gateway...",
                "--------------------------------------------------"
            )
            pingHelper.startPing(gateway).collect { logLine ->
                _pingLogs.value = _pingLogs.value + logLine
            }
            _pingLogs.value = _pingLogs.value + "--------------------------------------------------"
            _pingLogs.value = _pingLogs.value + "Ping sequence terminated."
            _isPinging.value = false
        }
    }

    /**
     * 【新增核心功能】：将当前仪表盘的数据瞬间保存到 Room 数据库
     */
    fun saveCurrentSnapshot() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentConn = _currentConnection.value
            val currentNetworks = _wifiList.value

            val record = ScanRecord(
                connectedSsid = currentConn?.ssid ?: "未连接",
                connectedIp = currentConn?.localIp ?: "0.0.0.0",
                connectedSignal = currentConn?.signal ?: 0,
                networks = currentNetworks
            )

            // 写入本地数据库
            scanRecordDao.insertRecord(record)
        }
    }
}