package com.fank.wifimasterpro.database

import androidx.room.TypeConverter
import com.fank.wifimasterpro.model.WifiNetwork
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()

    // 存入数据库时：把 List 变成一段极客 JSON 字符串
    @TypeConverter
    fun fromWifiList(value: List<WifiNetwork>): String {
        return gson.toJson(value)
    }

    // 读出数据库时：把 JSON 字符串变回我们 UI 认识的 List
    @TypeConverter
    fun toWifiList(value: String): List<WifiNetwork> {
        val listType = object : TypeToken<List<WifiNetwork>>() {}.type
        return gson.fromJson(value, listType)
    }
}