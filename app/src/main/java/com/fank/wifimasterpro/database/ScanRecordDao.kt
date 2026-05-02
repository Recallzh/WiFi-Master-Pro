package com.fank.wifimasterpro.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanRecordDao {
    // 1. 插入一条新快照
    @Insert
    suspend fun insertRecord(record: ScanRecord)

    // 2. 查询所有历史记录，按时间倒序排列 (最新的在最上面)，并作为 Flow 流返回，让 UI 自动刷新
    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<ScanRecord>>

    // 3. 删除某一条快照
    @Delete
    suspend fun deleteRecord(record: ScanRecord)

    // 4. 清空所有记录
    @Query("DELETE FROM scan_history")
    suspend fun clearAll()
}