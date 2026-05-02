package com.fank.wifimasterpro.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch

@Composable
fun PingScreen(navController: NavController, viewModel: WifiViewModel = viewModel()) {
    val currentConnection by viewModel.currentConnection.collectAsState()
    val isPinging by viewModel.isPinging.collectAsState()
    val pingLogs by viewModel.pingLogs.collectAsState()

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pingLogs.size) {
        if (pingLogs.isNotEmpty()) {
            coroutineScope.launch {
                listState.animateScrollToItem(pingLogs.size - 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        // --- 顶部带返回键的 Header ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { navController.popBackStack() }, // 点击返回上一页
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "返回")
            }
            Text(
                text = "Ping 测试",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // --- 核心控制台卡片 ---
        Card(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp), // 让卡片占满剩余空间
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(20.dp).fillMaxSize()) {
                val gatewayIp = currentConnection?.gatewayIp ?: "0.0.0.0"
                val canPing = gatewayIp != "0.0.0.0" && !isPinging

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("目标网关 IP", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(gatewayIp, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Monospace)
                    }

                    Button(
                        onClick = { viewModel.pingGateway() },
                        enabled = canPing,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isPinging) "探测中..." else "开始 Ping")
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 极客终端日志窗口 (填满剩余高度)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A))
                        .padding(12.dp)
                ) {
                    if (pingLogs.isEmpty()) {
                        Text("等待指令输入...", color = Color.Gray, fontFamily = FontFamily.Monospace)
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(pingLogs) { log ->
                                Text(
                                    text = log,
                                    color = Color(0xFF10B981),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}