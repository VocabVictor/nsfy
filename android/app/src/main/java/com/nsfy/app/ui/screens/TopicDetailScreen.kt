package com.nsfy.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.NsfyApp
import com.nsfy.app.data.model.*
import com.nsfy.app.data.repository.NsfyRepository
import com.nsfy.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TopicDetailScreen(
    topic: TopicEntity,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
) {
    val db = NsfyApp.instance.database
    val repo = remember { NsfyRepository(db) }
    val topicId = NsfyRepository.topicId(topic.serverUrl, topic.name)
    val messages by repo.getMessages(topicId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showManageMenu by remember { mutableStateOf(false) }
    var inspecting by remember { mutableStateOf<MessageEntity?>(null) }

    var query by remember { mutableStateOf(MessageQuery()) }
    val listState = rememberLazyListState()
    val categories = remember(messages) {
        messages.flatMap { message ->
            val parts = categorySegments(message.category)
            (1..parts.size).map { depth -> parts.take(depth).joinToString("/") }
        }.distinct().sorted()
    }
    val visibleMessages = queryMessages(messages, query)

    LaunchedEffect(topicId) { repo.markTopicRead(topicId) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            repo.markTopicRead(topicId)
            listState.animateScrollToItem(0)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Canvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ConsoleTopBar(
                title = "# ${topic.name}",
                subtitle = topic.serverUrl,
                badge = if (topic.isConnected) "实时在线" else "离线",
                navigation = if (showBack) {
                    { TopBarActionButton(label = "‹", onClick = onBack) }
                } else null,
                actions = {
                    TopBarActionButton(
                        label = "已读",
                        onClick = { scope.launch { repo.markTopicRead(topicId) } },
                    )
                    Box {
                        TopBarActionButton(label = "···", onClick = { showManageMenu = true })
                        DropdownMenu(
                            expanded = showManageMenu,
                            onDismissRequest = { showManageMenu = false },
                            containerColor = CardSurface,
                        ) {
                            DropdownMenuItem(
                                text = { Text("清空到回收站", fontSize = 13.sp, color = if (messages.isNotEmpty()) Danger else Ink4) },
                                enabled = messages.isNotEmpty(),
                                onClick = {
                                    showManageMenu = false
                                    scope.launch { repo.trashTopic(topicId) }
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(Canvas)) {
            MessageQueryControls(
                query = query,
                onChange = { query = it },
                resultCount = visibleMessages.size,
                totalCount = messages.size,
                showRead = false,
            )
            if (categories.isNotEmpty()) {
                CategoryFilter(
                    paths = categories,
                    selected = query.category,
                    onSelected = { query = query.copy(category = it) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                )
            }

            if (visibleMessages.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            if (messages.isEmpty()) "暂无消息" else "没有符合条件的消息",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Ink3,
                        )
                        Text(
                            if (messages.isEmpty()) "等待服务器推送，或使用发布页面发送" else "请调整搜索词或筛选条件",
                            fontSize = 11.5.sp,
                            color = Ink4,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visibleMessages, key = { msg -> msg.id }) { msg ->
                        MessageCard(
                            msg = msg,
                            topicName = null,
                            onClick = { inspecting = msg },
                            onCopied = { scope.launch { snackbarHostState.showSnackbar("已复制到剪贴板") } },
                            onTrash = {
                                scope.launch {
                                    repo.trash(msg)
                                    snackbarHostState.showSnackbar("已移入回收站")
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    inspecting?.let { msg ->
        MessageDetailSheet(
            msg = msg,
            topicName = topic.name,
            onDismiss = { inspecting = null },
            onCopied = { scope.launch { snackbarHostState.showSnackbar("已复制到剪贴板") } },
            onTrash = {
                scope.launch {
                    repo.trash(msg)
                    snackbarHostState.showSnackbar("已移入回收站")
                }
            },
        )
    }
}
