package com.nsfy.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.NsfyApp
import com.nsfy.app.data.model.*
import com.nsfy.app.data.repository.NsfyRepository
import com.nsfy.app.service.WebSocketService
import com.nsfy.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AndroidAdvancedSettings(value: MobilePreferences, onChange: (MobilePreferences) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val repository = remember { NsfyRepository(NsfyApp.instance.database) }
    val topics by repository.getAllTopics().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var backupText by remember { mutableStateOf("") }
    var includeTokens by remember { mutableStateOf(false) }
    var backupError by remember { mutableStateOf("") }

    SectionCard(title = "定时勿扰") {
        SettingSwitch("按时间自动进入勿扰", value.dndScheduleEnabled) {
            onChange(value.copy(dndScheduleEnabled = it))
        }
        if (value.dndScheduleEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value.dndStart,
                    { onChange(value.copy(dndStart = it)) },
                    label = { Text("开始") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value.dndEnd,
                    { onChange(value.copy(dndEnd = it)) },
                    label = { Text("结束") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                (1..7).forEach { day ->
                    CompactChip(
                        label = listOf("一", "二", "三", "四", "五", "六", "日")[day - 1],
                        selected = day in value.dndDays,
                        onClick = {
                            onChange(
                                value.copy(
                                    dndDays = if (day in value.dndDays) value.dndDays - day else value.dndDays + day,
                                ),
                            )
                        },
                    )
                }
            }
        }
    }

    SectionCard(title = "隐私与声音") {
        SettingSwitch("通知中显示消息正文", value.showPreview) { onChange(value.copy(showPreview = it)) }
        SettingSwitch("播放通知声音", value.soundEnabled) { onChange(value.copy(soundEnabled = it)) }
        SettingSwitch("紧急消息使用明显声音", value.urgentSoundEnabled) {
            onChange(value.copy(urgentSoundEnabled = it))
        }
        Text("锁屏内容仍受 Android 系统隐私设置控制。", fontSize = 11.sp, color = Ink4)
    }

    SectionCard(title = "消息保留") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberSetting("收件箱（天）", value.retentionDays, Modifier.weight(1f)) {
                onChange(value.copy(retentionDays = it))
            }
            NumberSetting("回收站（天）", value.trashRetentionDays, Modifier.weight(1f)) {
                onChange(value.copy(trashRetentionDays = it))
            }
        }
        OutlinedButton(
            onClick = { scope.launch { repository.trashAll() } },
            shape = RoundedCornerShape(7.dp),
            border = BorderStroke(1.dp, LineStrong),
        ) {
            Text("清理消息缓存到回收站", fontSize = 12.sp, color = Ink2)
        }
    }

    SectionCard(title = "网络与连接状态") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactChip("跟随系统代理", value.proxyMode == "system", { onChange(value.copy(proxyMode = "system")) })
            CompactChip("直接连接", value.proxyMode == "direct", { onChange(value.copy(proxyMode = "direct")) })
        }
        if (topics.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Canvas,
                border = BorderStroke(1.dp, Line),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    topics.forEach { topic ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (topic.isConnected) Ok else Ink4, CircleShape),
                            )
                            Text(topic.name, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Ink1, modifier = Modifier.weight(1f))
                            Text(
                                text = (if (topic.isConnected) "LIVE" else "OFF") +
                                    if (topic.lastConnectedAt > 0) " · ${java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(topic.lastConnectedAt)}" else "",
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (topic.isConnected) Ok else Ink4,
                            )
                        }
                    }
                }
            }
        }
        OutlinedButton(
            onClick = {
                context.stopService(Intent(context, WebSocketService::class.java))
                val intent = Intent(context, WebSocketService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent) else context.startService(intent)
            },
            shape = RoundedCornerShape(7.dp),
            border = BorderStroke(1.dp, LineStrong),
        ) {
            Text("立即重新连接", fontSize = 12.sp, color = Ink2)
        }
    }

    if (topics.isNotEmpty()) {
        SectionCard(title = "主题通知规则") {
            topics.forEach { topic ->
                val key = topicRuleKey(topic.serverUrl, topic.name)
                val rule = value.topicRules[key] ?: TopicRule()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Canvas,
                    border = BorderStroke(1.dp, Line),
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(topic.name, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Ink1)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("normal" to "正常", "high" to "仅高优", "mute" to "静音").forEach { option ->
                                CompactChip(
                                    label = option.second,
                                    selected = rule.mode == option.first,
                                    onClick = {
                                        onChange(value.copy(topicRules = value.topicRules + (key to rule.copy(mode = option.first))))
                                    },
                                )
                            }
                        }
                        SettingSwitch("可越过勿扰", rule.bypassDnd) {
                            onChange(value.copy(topicRules = value.topicRules + (key to rule.copy(bypassDnd = it))))
                        }
                    }
                }
            }
        }
    }

    SectionCard(title = "备份与恢复") {
        SettingSwitch("导出时包含访问令牌", includeTokens) { includeTokens = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    backupText = exportPreferences(prefs, includeTokens)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("nsfy config", backupText))
                },
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, LineStrong),
            ) { Text("导出并复制", fontSize = 12.sp, color = Ink2) }
            OutlinedButton(
                enabled = backupText.isNotBlank(),
                onClick = {
                    try { importPreferences(prefs, backupText); backupError = "导入成功，请重新打开设置" }
                    catch (error: Exception) { backupError = error.message ?: "导入失败" }
                },
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, LineStrong),
            ) { Text("导入", fontSize = 12.sp, color = Ink2) }
        }
        OutlinedTextField(
            backupText,
            { backupText = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp),
            label = { Text("配置 JSON") },
        )
        if (backupError.isNotEmpty()) Text(backupError, fontSize = 11.5.sp, color = Danger)
        OutlinedButton(
            onClick = { onChange(MobilePreferences()) },
            shape = RoundedCornerShape(7.dp),
            border = BorderStroke(1.dp, Danger.copy(alpha = 0.35f)),
        ) { Text("恢复高级设置默认值", fontSize = 12.sp, color = Danger) }
        Text("Android 端不注册桌面式全局键盘快捷键。", fontSize = 10.5.sp, color = Ink4)
    }
}

@Composable
internal fun SettingSwitch(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 12.5.sp, color = Ink1, modifier = Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun NumberSetting(
    text: String,
    value: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit,
) {
    OutlinedTextField(
        value.toString(),
        { input -> input.toIntOrNull()?.let { onChange(it.coerceIn(1, 3650)) } },
        label = { Text(text) },
        modifier = modifier,
        singleLine = true,
    )
}
