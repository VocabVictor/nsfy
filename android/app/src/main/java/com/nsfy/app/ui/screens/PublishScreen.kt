package com.nsfy.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.data.model.normalizeServerUrl
import com.nsfy.app.data.model.nsfyHttpClient
import com.nsfy.app.ui.theme.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

private val PRIORITY_OPTIONS = listOf(
    5 to "P5 紧急",
    4 to "P4 高",
    3 to "P3 普通",
    1 to "P1 低",
)

@Composable
fun PublishScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE) }
    val servers = remember {
        val urls = prefs.getStringSet("servers", emptySet()).orEmpty()
        if (urls.isEmpty()) listOf(ServerItem("http://localhost:8419", "Local"))
        else urls.map { ServerItem(it, prefs.getString("server_name_$it", it) ?: it) }
    }
    var serverUrl by remember { mutableStateOf(servers.first().url) }
    var topicName by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var categoryPath by remember { mutableStateOf("") }
    var priority by remember { mutableIntStateOf(3) }
    var popup by remember { mutableStateOf(false) }
    var bypassDnd by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val client = remember { nsfyHttpClient(prefs) }
    val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun publish() {
        if (message.isBlank() || serverUrl.isBlank()) return
        val normalized = try {
            normalizeServerUrl(serverUrl)
        } catch (error: IllegalArgumentException) {
            status = error.message ?: "服务器地址无效"
            return
        }
        val t = topicName.ifBlank { "default" }
        val body = JSONObject().apply {
            put("title", title)
            put("message", message)
            put("priority", priority)
            put("popup", popup)
            put("bypassDnd", bypassDnd)
            put("tags", org.json.JSONArray())
            put(
                "category",
                org.json.JSONArray(categoryPath.split('/').map { it.trim() }.filter { it.isNotEmpty() }),
            )
        }
        val request = com.nsfy.app.data.model.authenticated(
            Request.Builder().url("$normalized/$t"), normalized, prefs,
        ).post(body.toString().toRequestBody(jsonMediaType)).build()
        status = "发布中…"
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {
                status = "发布失败:${e.message}"
            }
            override fun onResponse(call: Call, response: Response) {
                status = if (response.isSuccessful) "已发布" else "发布失败:${response.code}"
                if (response.isSuccessful) {
                    message = ""
                    title = ""
                    categoryPath = ""
                    popup = false
                    bypassDnd = false
                }
            }
        })
    }

    Column(modifier = Modifier.fillMaxSize().background(Canvas)) {
        ConsoleTopBar(title = "发布消息", badge = "HTTP POST")
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionCard(title = "目标路由") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        servers.forEach { server ->
                            CompactChip(
                                label = server.name,
                                selected = serverUrl == server.url,
                                onClick = { serverUrl = server.url },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = topicName,
                        onValueChange = { topicName = it },
                        label = { Text("主题名") },
                        placeholder = { Text("默认 default") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SectionCard(title = "消息内容") {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("标题") },
                        placeholder = { Text("一句话说明发生了什么") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = categoryPath,
                        onValueChange = { categoryPath = it },
                        label = { Text("多级分类") },
                        placeholder = { Text("工作/Agent/Codex") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("正文（支持 Markdown）") },
                        placeholder = { Text("磁盘清理脚本已执行，/var 回落至 71%…") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                    )
                }

                SectionCard(title = "优先级与送达策略") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PRIORITY_OPTIONS.forEach { (value, label) ->
                            CompactChip(
                                label = label,
                                selected = priority == value,
                                onClick = { priority = value },
                                accentColor = when (value) { 5 -> Danger; 4 -> Warn; else -> AccentDark },
                                accentBg = when (value) { 5 -> DangerBg; 4 -> WarnBg; else -> AccentDim },
                                accentBorder = when (value) {
                                    5 -> Danger.copy(alpha = 0.35f)
                                    4 -> Warn.copy(alpha = 0.35f)
                                    else -> AccentBorder
                                },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = popup,
                                onCheckedChange = { popup = it; if (!it) bypassDnd = false },
                            )
                            Text("弹窗通知", fontSize = 12.5.sp, color = Ink1)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = bypassDnd,
                                onCheckedChange = { bypassDnd = it },
                                enabled = popup,
                            )
                            Text("无视勿扰", fontSize = 12.5.sp, color = if (popup) Ink1 else Ink4)
                        }
                    }
                }

                Button(
                    onClick = { publish() },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(8.dp),
                    enabled = message.isNotBlank() && serverUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                ) {
                    Text("发送推送", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }

                status?.let {
                    Text(
                        it,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = when {
                            it == "已发布" -> Ok
                            it.startsWith("发布失败") -> Danger
                            else -> Ink3
                        },
                    )
                }
            }
        }
    }
}
