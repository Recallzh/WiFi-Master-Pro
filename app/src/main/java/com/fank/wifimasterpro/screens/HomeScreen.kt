package com.fank.wifimasterpro.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fank.wifimasterpro.components.AddNetworkDialog
import com.fank.wifimasterpro.components.CurrentConnectionCard
import com.fank.wifimasterpro.components.WifiCard
import com.fank.wifimasterpro.model.ConnectionInfo
import androidx.compose.material.icons.filled.Save

@Composable
fun HomeScreen(
    // 注入 ViewModel，Compose 会自动管理其生命周期
    viewModel: WifiViewModel = viewModel()
) {
    // 监听状态流：周边 Wi-Fi 列表、当前连接状态
    val networks by viewModel.wifiList.collectAsState()
    val currentConnection by viewModel.currentConnection.collectAsState()

    val context = LocalContext.current

    // 1. 检查当前是否已经拥有位置权限 (状态提升)
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // 2. 状态：控制添加隐藏网络弹窗的显示与隐藏
    var showAddNetworkDialog by remember { mutableStateOf(false) }

    // 3. 注册系统权限请求启动器
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // 只要精确位置或模糊位置给了其中一个，我们就视为有权限
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        hasLocationPermission = isGranted
        if (isGranted) {
            // 权限获取成功，通知 ViewModel 重新开启扫描！
            viewModel.refreshScan()
        }
    }

    // 4. 在页面首次加载时，如果没权限，自动弹窗请求
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // 显式指定背景色，跟随系统的浅色/深色主题
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        // --- 顶部 Header ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding() // 自动获取系统状态栏高度，完美适配沉浸式
                .padding(top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "仪表盘",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground // 文字颜色自动适配黑夜模式
            )

            // 操作区：设置按钮与添加按钮并排
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(onClick = {
                    viewModel.saveCurrentSnapshot()
                    android.widget.Toast.makeText(context, "网络快照已保存！", android.widget.Toast.LENGTH_SHORT).show()
                }) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = "保存快照")
                }

                // 添加隐藏网络按钮
                FilledIconButton(onClick = { showAddNetworkDialog = true }) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "添加网络")
                }
            }
        }

        // --- 当前连接看板 (极致纯净的动态信息栅格) ---
        if (currentConnection != null) {
            // 有网络连接时，展示真实数据的卡片
            CurrentConnectionCard(info = currentConnection!!)
        } else {
            // 没有连接 Wi-Fi 时的缺省提示卡片
            val disconnectedInfo = ConnectionInfo(
                ssid = "未连接 Wi-Fi",
                channel = 0,
                localIp = "0.0.0.0",
                gatewayIp = "0.0.0.0",
                dns = "0.0.0.0",
                deviceMac = "00:00:00:00:00:00",
                bssid = "00:00:00:00:00:00",
                linkSpeed = "0 Mbps",
                protocol = "未知",
                signal = -100
            )
            CurrentConnectionCard(info = disconnectedInfo)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- 发现网络列表 / 权限提示区 ---
        Text(
            text = "发现网络 (${networks.size})",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (hasLocationPermission) {
            // 拥有权限，正常展示滑动列表
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(networks) { network ->
                    WifiCard(network = network)
                }
            }
        } else {
            // 没有权限，展示缺省页
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOff,
                    contentDescription = "无权限",
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "需要获取位置权限才能扫描附近 Wi-Fi",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }) {
                    Text("授权位置信息")
                }
            }
        }

        // --- 隐藏网络弹窗挂载区 ---
        if (showAddNetworkDialog) {
            AddNetworkDialog(
                onDismiss = { showAddNetworkDialog = false },
                onConfirm = { ssid, security, password ->
                    // 1. 关闭弹窗
                    showAddNetworkDialog = false
                    // 2. 将表单数据交给 ViewModel 处理真正的连接逻辑
                    viewModel.connectToHiddenNetwork(ssid, security, password)
                }
            )
        }
    }
}