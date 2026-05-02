package com.fank.wifimasterpro.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.BufferedReader
import java.io.InputStreamReader

class PingHelper {
    /**
     * 执行 Ping 命令并实时返回每一行输出
     */
    fun startPing(ipAddress: String): Flow<String> = flow {
        try {
            // 执行系统 ping 命令，-c 4 表示发送 4 个数据包，防止无限执行
            val process = Runtime.getRuntime().exec("ping -c 4 $ipAddress")

            // 抓取命令行的标准输出流
            val reader = BufferedReader(InputStreamReader(process.inputStream))

            var line: String?
            // 只要命令行还有输出，就一行一行读出来
            while (reader.readLine().also { line = it } != null) {
                emit(line!!) // 发射给 UI 层
            }

            process.waitFor() // 等待进程彻底结束
            emit("--- Ping 测试完成 ---")

        } catch (e: Exception) {
            emit("Ping 失败: ${e.message}")
        }
    }.flowOn(Dispatchers.IO) // 核心！强制在 IO 线程池执行，绝对不卡主线程
}