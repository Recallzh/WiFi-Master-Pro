package com.fank.wifimasterpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fank.wifimasterpro.screens.MainScreen
import com.fank.wifimasterpro.screens.SettingsViewModel
import com.fank.wifimasterpro.screens.ThemeMode
import com.fank.wifimasterpro.ui.theme.WiFiMasterProTheme // 注意：这里如果是红的，请换成你项目自己的 Theme 导包

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // 1. 在这里获取 ViewModel，它的生命周期跟随 Activity
            val settingsViewModel: SettingsViewModel = viewModel()
            val themeMode by settingsViewModel.themeMode.collectAsState()

            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // 2. 注意：关闭 dynamicColor (动态色彩)，否则 Android 12+ 会优先使用壁纸颜色，导致切换不明显
            WiFiMasterProTheme(darkTheme = darkTheme, dynamicColor = false) {
                // 3. 将 ViewModel 传下去
                MainScreen(settingsViewModel = settingsViewModel)
            }
        }
    }
}