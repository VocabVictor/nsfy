package com.nsfy.app.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nsfy.app.NsfyApp
import com.nsfy.app.data.db.MessageWithTopic
import com.nsfy.app.data.model.*
import com.nsfy.app.data.repository.NsfyRepository
import com.nsfy.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TimelineScreen(
    expanded: Boolean = false,
    onOpenPublish: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val db = NsfyApp.instance.database
    val repo = remember { NsfyRepository(db) }
    val rows by repo.getAllMessagesWithTopic().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showTrash by remember { mutableStateOf(false) }
    var showManageMenu by remember { mutableStateOf(false) }
    var dnd by remember { mutableStateOf(prefs.getBoolean(KEY_DO_NOT_DISTURB, false)) }
    var inspecting by remember { mutableStateOf<MessageWithTopic?>(null) }
    var query by remember { mutableStateOf(MessageQuery()) }

    val categories = remember(rows) {
        rows.flatMap { row ->
            val parts = categorySegments(row.msg.category)
            (1..parts.size).map { depth -> parts.take(depth).joinToString("/") }
        }.distinct().sorted()
    }

    LaunchedEffect(categories, query.category) {
        if (query.category.isNotEmpty() && query.category !in categories) {
            query = query.copy(category = "")
        }
    }

    val fresh = rows.count { !it.msg.read }
    val visible = queryTimeline(rows, query)

    Scaffold(
        containerColor = Canvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (onOpenPublish != null) {
                FloatingActionButton(
                    onClick = onOpenPublish,
                    containerColor = Accent,
                    contentColor = CardSurface,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "发布消息")
                }
            }
        },
        topBar = {
            ConsoleTopBar(
                title = "信鸽频道流",
                badge = if (fresh > 0) "$fresh 未读" else "全部已读",
                actions = {
                    TopBarActionButton(
                        label = if (dnd) "勿扰开" else "勿扰",
                        accent = dnd,
                        onClick = {
                            dnd = !dnd
                            prefs.edit().putBoolean(KEY_DO_NOT_DISTURB, dnd).apply()
                            scope.launch {
                                snackbarHostState.showSnackbar(if (dnd) "已开启勿扰模式" else "已恢复正常提醒")
                            }
                        },
                    )
                    TopBarActionButton(
                        label = "全部已读",
                        enabled = fresh > 0,
                        accent = fresh > 0,
                        onClick = { scope.launch { repo.markAllRead() } },
                    )
                    Box {
                        TopBarActionButton(label = "更多", onClick = { showManageMenu = true })
                        DropdownMenu(
                            expanded = showManageMenu,
                            onDismissRequest = { showManageMenu = false },
                            containerColor = CardSurface,
                        ) {
                            DropdownMenuItem(
                                text = { Text("查看回收站", style = MaterialTheme.typography.bodyMedium, color = Ink1) },
                                onClick = { showManageMenu = false; showTrash = true },
                            )
                            DropdownMenuItem(
                                text = { Text("清空到回收站", style = MaterialTheme.typography.bodyMedium, color = if (rows.isNotEmpty()) Danger else Ink4) },
                                enabled = rows.isNotEmpty(),
                                onClick = {
                                    showManageMenu = false
                                    scope.launch { repo.trashAll() }
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = if (expanded) Modifier.fillMaxSize().widthIn(max = 1040.dp)
                else Modifier.fillMaxSize(),
            ) {
                MessageQueryControls(
                    query = query,
                    onChange = { query = it },
                    resultCount = visible.size,
                    totalCount = rows.size,
                    topicOptions = rows.map { it.topicName }.distinct().sorted(),
                )
                if (categories.isNotEmpty()) {
                    CategoryFilter(
                        paths = categories,
                        selected = query.category,
                        onSelected = { query = query.copy(category = it) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }

                if (visible.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                if (rows.isEmpty()) "当前没有推送消息" else "没有符合条件的消息",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink2,
                            )
                            Text(
                                if (rows.isEmpty()) "订阅频道后，服务器推送卡片将实时呈现在这里" else "可点击上方“重置”清除筛选条件",
                                style = MaterialTheme.typography.bodySmall,
                                color = Ink3,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(visible, key = { row -> row.msg.id }) { row ->
                            MessageCard(
                                msg = row.msg,
                                topicName = row.topicName,
                                onClick = {
                                    if (!row.msg.read) scope.launch { repo.markRead(row.msg) }
                                    inspecting = row
                                },
                                onRead = { scope.launch { repo.markRead(row.msg) } },
                                onCopied = { scope.launch { snackbarHostState.showSnackbar("已复制到剪贴板") } },
                                onTrash = {
                                    scope.launch {
                                        repo.trash(row.msg)
                                        snackbarHostState.showSnackbar("已移入回收站")
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    inspecting?.let { row ->
        MessageDetailSheet(
            msg = row.msg,
            topicName = row.topicName,
            onDismiss = { inspecting = null },
            onCopied = { scope.launch { snackbarHostState.showSnackbar("消息内容已复制到剪贴板") } },
            onRead = { scope.launch { repo.markRead(row.msg) } },
            onTrash = {
                scope.launch {
                    repo.trash(row.msg)
                    snackbarHostState.showSnackbar("已移入回收站")
                }
            },
        )
    }

    if (showTrash) TrashDialog(repo) { showTrash = false }
}
