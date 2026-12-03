package com.nsfy.app.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.NsfyApp
import com.nsfy.app.data.model.*
import com.nsfy.app.service.WebSocketService
import com.nsfy.app.ui.theme.*

data class ServerItem(val url: String, val name: String)

@Composable
fun SettingsScreen(onLayoutChange: (String) -> Unit = {}, onSaved: () -> Unit = {}) {
    val prefs = NsfyApp.instance.getSharedPreferences(
        PREFS_NAME, android.content.Context.MODE_PRIVATE,
    )
    val initialServers = remember {
        val urls = prefs.getStringSet("servers", emptySet()) ?: emptySet()
        urls.map { url ->
            val name = prefs.getString("server_name_$url", url) ?: url
            ServerItem(url, name)
        }
    }
    var servers by remember { mutableStateOf(initialServers) }
    var showAddDialog by remember { mutableStateOf(false) }
    var layoutMode by remember {
        mutableStateOf(prefs.getString(KEY_LAYOUT_MODE, "split") ?: "split")
    }
    var doNotDisturb by remember { mutableStateOf(prefs.getBoolean(KEY_DO_NOT_DISTURB, false)) }
    var allowedPriorities by remember {
        mutableStateOf(
            prefs.getStringSet(KEY_DND_PRIORITIES, emptySet()).orEmpty()
                .mapNotNull { it.toIntOrNull() }.toSet(),
        )
    }
    var notificationMode by remember {
        mutableStateOf(NotificationMode.from(prefs.getString(KEY_NOTIFICATION_MODE, null)))
    }
    var mobilePreferences by remember { mutableStateOf(loadMobilePreferences(prefs)) }

    Column(modifier = Modifier.fillMaxSize().background(Canvas)) {
        ConsoleTopBar(
            title = "偏好设置",
            badge = "v0.1.0",
            actions = {
                TopBarActionButton(
                    label = "保存",
                    accent = true,
                    onClick = {
                        prefs.edit()
                            .putBoolean(KEY_DO_NOT_DISTURB, doNotDisturb)
                            .putStringSet(KEY_DND_PRIORITIES, allowedPriorities.map(Int::toString).toSet())
                            .putString(KEY_NOTIFICATION_MODE, notificationMode.value)
                            .apply()
                        saveMobilePreferences(prefs, mobilePreferences)
                        val service = Intent(NsfyApp.instance, WebSocketService::class.java)
                        NsfyApp.instance.stopService(service)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            NsfyApp.instance.startForegroundService(service)
                        } else NsfyApp.instance.startService(service)
                        onLayoutChange(layoutMode)
                        onSaved()
                    },
                )
            },
        )

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionCard(title = "视图布局与启动") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompactChip(
                            label = "分栏排版",
                            selected = layoutMode == "split",
                            onClick = { layoutMode = "split" },
                        )
                        CompactChip(
                            label = "统一时间线",
                            selected = layoutMode == "timeline",
                            onClick = { layoutMode = "timeline" },
                        )
                    }
                    HorizontalDivider(color = Line)
                    SettingSwitch("开机自动启动并接收消息", mobilePreferences.autoStart) {
                        mobilePreferences = mobilePreferences.copy(autoStart = it)
                    }
                }

                SectionCard(title = "服务器节点") {
                    if (servers.isEmpty()) {
                        Text("暂无已配置服务器", fontSize = 12.sp, color = Ink4)
                    }
                    servers.forEach { server ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = Canvas,
                            border = BorderStroke(1.dp, Line),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(server.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink1)
                                        if (!prefs.getString("server_token_${server.url}", null).isNullOrBlank()) {
                                            Surface(shape = RoundedCornerShape(4.dp), color = AccentDim) {
                                                Text(
                                                    "TOKEN",
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    fontSize = 9.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AccentDark,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        server.url,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Ink3,
                                    )
                                }
                                MiniActionButton(
                                    label = "移除",
                                    danger = true,
                                    onClick = {
                                        servers = servers.filter { it.url != server.url }
                                        prefs.edit().apply {
                                            val urls = servers.map { it.url }.toSet()
                                            putStringSet("servers", urls)
                                            for (s in servers) {
                                                putString("server_name_${s.url}", s.name)
                                            }
                                            apply()
                                        }
                                    },
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, LineStrong),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text("+ 添加服务器", fontSize = 12.sp, color = Ink2)
                    }
                }

                NotificationSettingsSection(
                    doNotDisturb = doNotDisturb,
                    onDoNotDisturbChange = { doNotDisturb = it },
                    allowedPriorities = allowedPriorities,
                    onAllowedPrioritiesChange = { allowedPriorities = it },
                    mode = notificationMode,
                    onModeChange = { notificationMode = it },
                    forceOpenOnNotify = mobilePreferences.forceOpenOnNotify,
                    onForceOpenOnNotifyChange = {
                        mobilePreferences = mobilePreferences.copy(forceOpenOnNotify = it)
                    },
                )

                AndroidAdvancedSettings(mobilePreferences) { mobilePreferences = it }

                Button(
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    onClick = {
                        prefs.edit()
                            .putBoolean(KEY_DO_NOT_DISTURB, doNotDisturb)
                            .putStringSet(KEY_DND_PRIORITIES, allowedPriorities.map(Int::toString).toSet())
                            .putString(KEY_NOTIFICATION_MODE, notificationMode.value)
                            .apply()
                        saveMobilePreferences(prefs, mobilePreferences)
                        val service = Intent(NsfyApp.instance, WebSocketService::class.java)
                        NsfyApp.instance.stopService(service)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            NsfyApp.instance.startForegroundService(service)
                        } else NsfyApp.instance.startService(service)
                        onLayoutChange(layoutMode)
                        onSaved()
                    },
                ) {
                    Text("保存设置", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }

                SectionCard(title = "关于") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("信鸽 · 自托管实时推送终端", fontSize = 12.sp, color = Ink2)
                        Text("android v0.1.0", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Ink4)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var newUrl by remember { mutableStateOf("https://") }
        var newName by remember { mutableStateOf("") }
        var newToken by remember { mutableStateOf("") }
        var addError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = CardSurface,
            title = { Text("添加服务器", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink1) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newUrl, onValueChange = { newUrl = it },
                        label = { Text("服务器地址") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    if (addError.isNotEmpty()) Text(addError, fontSize = 11.5.sp, color = Danger)
                    OutlinedTextField(
                        value = newName, onValueChange = { newName = it },
                        label = { Text("显示名称") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newToken, onValueChange = { newToken = it },
                        label = { Text("访问令牌（可选）") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val normalized = try {
                            normalizeServerUrl(newUrl)
                        } catch (error: IllegalArgumentException) {
                            addError = error.message ?: "服务器地址无效"
                            return@TextButton
                        }
                        servers = servers + ServerItem(normalized, newName)
                        prefs.edit().apply {
                            val urls = servers.map { it.url }.toSet()
                            putStringSet("servers", urls)
                            for (s in servers) {
                                putString("server_name_${s.url}", s.name)
                            }
                            if (newToken.isNotBlank()) {
                                putString("server_token_$normalized", newToken.trim())
                            }
                            apply()
                        }
                        showAddDialog = false
                    },
                    enabled = newUrl.isNotBlank() && newName.isNotBlank(),
                ) {
                    Text("添加", color = AccentDark, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消", color = Ink3) }
            },
        )
    }
}
