package com.fank.wifimasterpro.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fank.wifimasterpro.model.WifiNetwork

@Entity(tableName = "scan_history")
data class ScanRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,                     // 数据库自增主键
    val timestamp: Long = System.currentTimeMillis(), // 扫描保存的时间戳

    // 当时的连接状态快照
    val connectedSsid: String,
    val connectedIp: String,
    val connectedSignal: Int,

// 当时扫描到的周围环境 (这本来是个 List，但借助转换器，Room 会把它当字符串存)
    val networks: List<WifiNetwork>
)