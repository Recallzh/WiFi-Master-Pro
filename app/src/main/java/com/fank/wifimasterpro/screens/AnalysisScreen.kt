package com.fank.wifimasterpro.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fank.wifimasterpro.model.WifiNetwork
import kotlinx.coroutines.launch
import kotlin.math.abs

// 极客感专属的多元色彩库 (Tailwind 风格)
val GraphPalette = listOf(
    Color(0xFF3B82F6), // Blue
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber
    Color(0xFFEF4444), // Red
    Color(0xFF8B5CF6), // Violet
    Color(0xFFEC4899), // Pink
    Color(0xFF14B8A6), // Teal
    Color(0xFFF97316)  // Orange
)

@Composable
fun AnalysisScreen(viewModel: WifiViewModel = viewModel()) {
    val networks by viewModel.wifiList.collectAsState()

    val bands = listOf("2.4G", "5G", "6G")
    var selectedBand by remember { mutableStateOf(bands[0]) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // --- 顶部 Header ---
        Text(
            text = "信道分析",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 48.dp, bottom = 16.dp)
        )

        // --- 频段切换 Tab ---
        val selectedTabIndex = bands.indexOf(selectedBand)
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            bands.forEach { band ->
                Tab(
                    selected = selectedBand == band,
                    onClick = { selectedBand = band },
                    text = { Text("$band${if(band != "2.4G") "Hz" else ""}", fontWeight = FontWeight.Bold) },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        val filteredNetworks = networks.filter { it.band == selectedBand }

        // --- 图表绘制区 ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .background(Color(0xFF0F172A), RoundedCornerShape(24.dp))
                .padding(top = 24.dp, bottom = 16.dp, start = 8.dp, end = 8.dp)
        ) {
            // 这里不再显示"未发现网络"的文本，因为我们有了缩地动画，让空画布自己保持干净即可
            ChannelCanvasGraph(networks = filteredNetworks, band = selectedBand)
        }
    }
}

@Composable
fun ChannelCanvasGraph(networks: List<WifiNetwork>, band: String) {
    val textMeasurer = rememberTextMeasurer()
    val coroutineScope = rememberCoroutineScope()

    val minDbm = -100f // 地平线

    // 【核心黑科技 1：状态追踪器】
    // activeNetworks 用于保存网络信息，animatedLevels 用于保存它的动画进度
    val activeNetworks = remember { mutableStateMapOf<String, WifiNetwork>() }
    val animatedLevels = remember { mutableStateMapOf<String, Animatable<Float, AnimationVector1D>>() }

    // 【核心黑科技 2：动画控制器】
    LaunchedEffect(networks, band) {
        val currentBssids = networks.map { it.bssid }.toSet()

        // 1. 处理新增和更新的 Wi-Fi
        networks.forEach { net ->
            activeNetworks[net.bssid] = net
            if (!animatedLevels.containsKey(net.bssid)) {
                // 如果是新发现的，从 -100dBm (地底) 开始
                animatedLevels[net.bssid] = Animatable(minDbm)
            }
            // 触发动画，长到它真实的信号高度 (Spring 弹簧动画，更生动)
            coroutineScope.launch {
                animatedLevels[net.bssid]?.animateTo(
                    targetValue = net.signalLevel.toFloat(),
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                )
            }
        }

        // 2. 处理消失 (走丢) 的 Wi-Fi
        val removedBssids = activeNetworks.keys - currentBssids
        removedBssids.forEach { bssid ->
            coroutineScope.launch {
                // 让它缩回 -100dBm (地底)
                animatedLevels[bssid]?.animateTo(
                    targetValue = minDbm,
                    animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                )
                // 动画彻底结束后，才从画布中销毁它
                activeNetworks.remove(bssid)
                animatedLevels.remove(bssid)
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val canvasWidth = size.width
        val canvasHeight = size.height

        val paddingX = 60f
        val paddingYBottom = 60f
        val paddingYTop = 60f

        val graphWidth = canvasWidth - paddingX * 2
        val graphHeight = canvasHeight - paddingYBottom - paddingYTop

        val maxDbm = -30f
        val dbmRange = maxDbm - minDbm

        val (baseMinChannel, baseMaxChannel, displayChannels) = when (band) {
            "2.4G" -> Triple(1f, 14f, (1..14).toList())
            "5G" -> Triple(36f, 165f, listOf(36, 44, 52, 60, 100, 149, 161))
            else -> Triple(1f, 233f, listOf(1, 37, 69, 101, 133, 165, 197, 229))
        }

        val channelWidthSpan = if (band == "2.4G") 4f else 12f

        val logicalMinChannel = baseMinChannel - channelWidthSpan / 2f
        val logicalMaxChannel = baseMaxChannel + channelWidthSpan / 2f
        val channelRange = logicalMaxChannel - logicalMinChannel

        fun getX(channel: Float): Float {
            if (channelRange <= 0) return paddingX + graphWidth / 2
            return paddingX + ((channel - logicalMinChannel) / channelRange) * graphWidth
        }

        // 1. 绘制 Y 轴
        listOf(-90, -70, -50, -30).forEach { dbm ->
            val y = paddingYTop + graphHeight - ((dbm - minDbm) / dbmRange) * graphHeight
            drawLine(
                color = Color.White.copy(alpha = 0.1f),
                start = Offset(paddingX, y),
                end = Offset(canvasWidth - paddingX, y),
                strokeWidth = 2f
            )
            drawText(
                textMeasurer = textMeasurer, text = "$dbm",
                style = TextStyle(color = Color.Gray, fontSize = 10.sp),
                topLeft = Offset(10f, y - 15f)
            )
        }

        // 2. 绘制 X 轴
        displayChannels.forEach { ch ->
            val x = getX(ch.toFloat())
            drawText(
                textMeasurer = textMeasurer, text = ch.toString(),
                style = TextStyle(color = Color.Gray, fontSize = 10.sp),
                topLeft = Offset(x - 15f, canvasHeight - paddingYBottom + 10f)
            )
        }

        // 3. 遍历动画状态列表进行绘制
        val activeBssids = activeNetworks.keys.toList()
        activeBssids.forEach { bssid ->
            val network = activeNetworks[bssid] ?: return@forEach
            // 防止切换 Tab 时出现频段重影的抛物线
            if (network.band != band) return@forEach

            // 获取该网络此刻的【动画高度】
            val currentAnimatedSignal = animatedLevels[bssid]?.value ?: minDbm

            // 如果已经贴近地平线，通过 alpha 让它优雅渐隐，并跳过绘制以节省性能
            val alphaFactor = ((currentAnimatedSignal - minDbm) / 10f).coerceIn(0f, 1f)
            if (alphaFactor <= 0f) return@forEach

            val peakX = getX(network.channel.toFloat())
            val peakY = paddingYTop + graphHeight - ((currentAnimatedSignal - minDbm) / dbmRange) * graphHeight

            val startX = getX(network.channel - channelWidthSpan / 2)
            val endX = getX(network.channel + channelWidthSpan / 2)

            val path = Path().apply {
                val baseY = paddingYTop + graphHeight
                moveTo(startX, baseY)
                val controlY = 2 * peakY - baseY
                quadraticBezierTo(peakX, controlY, endX, baseY)
            }

            // 【专属色彩分配】基于 MAC 地址 Hash，同信道再多也不会乱
            val colorIndex = abs(network.bssid.hashCode()) % GraphPalette.size
            val exclusiveColor = GraphPalette[colorIndex].copy(alpha = alphaFactor)

            // 绘制抛物线
            drawPath(path = path, color = exclusiveColor.copy(alpha = 0.2f * alphaFactor))
            drawPath(path = path, color = exclusiveColor, style = Stroke(width = 4f))

            // 绘制顶点文字
            val displayName = if (network.ssid.isEmpty()) "隐藏" else network.ssid
            val textLayoutResult = textMeasurer.measure(
                text = displayName,
                style = TextStyle(color = exclusiveColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )
            drawText(
                textLayoutResult = textLayoutResult,
                topLeft = Offset(
                    x = peakX - textLayoutResult.size.width / 2f,
                    y = peakY - textLayoutResult.size.height - 4f
                )
            )
        }
    }
}