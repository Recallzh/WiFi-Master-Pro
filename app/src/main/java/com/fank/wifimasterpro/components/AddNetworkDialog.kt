package com.fank.wifimasterpro.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNetworkDialog(
    onDismiss: () -> Unit,
    // 将用户填写的表单数据回调给父页面
    onConfirm: (ssid: String, security: String, password: String) -> Unit
) {
    // 表单状态
    var ssid by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // 下拉菜单状态
    val securityOptions = listOf("无密码", "WEP", "WPA/WPA2/WPA3")
    var expanded by remember { mutableStateOf(false) }
    var selectedSecurity by remember { mutableStateOf(securityOptions[2]) } // 默认选 WPA

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加隐藏网络") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // 1. SSID 输入框
                OutlinedTextField(
                    value = ssid,
                    onValueChange = { ssid = it },
                    label = { Text("网络名称 (SSID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. 安全性下拉菜单
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedSecurity,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("安全性") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        securityOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    selectedSecurity = option
                                    expanded = false
                                    // 如果选了无密码，自动清空密码框
                                    if (option == "无密码") password = ""
                                }
                            )
                        }
                    }
                }

                // 3. 密码输入框 (如果选择了无密码则隐藏)
                if (selectedSecurity != "无密码") {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("密码") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = image, contentDescription = "切换密码可见性")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(ssid, selectedSecurity, password) },
                // 简单的表单校验：SSID不能为空，有密码选项时密码也不能为空
                enabled = ssid.isNotBlank() && (selectedSecurity == "无密码" || password.isNotBlank())
            ) {
                Text("连接")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}