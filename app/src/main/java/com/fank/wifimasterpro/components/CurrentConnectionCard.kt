package com.fank.wifimasterpro.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fank.wifimasterpro.model.ConnectionInfo

@Composable
fun CurrentConnectionCard(info: ConnectionInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    // 【去除呼吸动效】：恢复纯净、静态的渐变蓝底色
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF2563EB), Color(0xFF1E40AF))
                    )
                )
                .padding(20.dp)
        ) {
            // 1. 顶部：SSID + 协议标签
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("当前网络", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(info.ssid, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                // 协议与信号标签
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Badge(containerColor = Color.White.copy(alpha = 0.2f)) {
                        Text(info.protocol, color = Color.White, modifier = Modifier.padding(4.dp))
                    }
                    Badge(containerColor = Color.White.copy(alpha = 0.2f)) {
                        // 【保留核心需求】：信号强度的滚轮切换动画
                        AnimatedContent(
                            targetState = info. signal,
                            transitionSpec = {
                                slideInVertically { height -> height } + fadeIn() togetherWith
                                        slideOutVertically { height -> -height } + fadeOut()
                            },
                            label ="signal"
                        ) { targetSignal ->
                            Text("$targetSignal dBm", color = Color.White, modifier = Modifier.padding(4.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. 信息栅格布局 (2列)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    StaticInfoItem("本机 IP", info.localIp, Modifier.weight(1f))
                    StaticInfoItem("网关", info.gatewayIp, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth()) {
                    StaticInfoItem("DNS 服务器", info.dns, Modifier.weight(1f))
                    // 【保留核心需求】：连接速率是高频变化数据，使用动画 Item
                    AnimatedInfoItem("连接速率", info.linkSpeed, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth()) {
                    StaticInfoItem("AP MAC (BSSID)", info.bssid, Modifier.weight(1f))
                    StaticInfoItem("本机 MAC", info.deviceMac, Modifier.weight(1f))
                }
            }
        }
    }
}

// 静态数据的 Item (不需要动画，节省性能)
@Composable
private fun StaticInfoItem(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// 动态数据的 Item (比如速率，使用滚轮数字动画)
@Composable
private fun AnimatedInfoItem(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                slideInVertically { height -> height } + fadeIn() togetherWith
                        slideOutVertically { height -> -height } + fadeOut()
            },
            label ="value"
        ) { targetValue ->
            Text(targetValue, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}