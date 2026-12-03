package com.nsfy.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.NsfyApp
import com.nsfy.app.data.model.TopicEntity
import com.nsfy.app.data.model.fmtTime
import com.nsfy.app.data.repository.NsfyRepository
import com.nsfy.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

@Composable
fun TopicListScreen(expanded: Boolean = false) {
    val db = NsfyApp.instance.database
    val repo = remember { NsfyRepository(db) }
    val topics by repo.getAllTopics().collectAsState(initial = emptyList())
    val allMessages by repo.getAllMessagesWithTopic().collectAsState(initial = emptyList())

    val unreadByTopic = remember(allMessages) {
        allMessages.filter { !it.msg.read }.groupingBy { it.msg.topicId }.eachCount()
    }
    val urgentByTopic = remember(allMessages) {
        allMessages.filter { !it.msg.read && it.msg.priority >= 4 }.map { it.msg.topicId }.toSet()
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTopic by remember { mutableStateOf<TopicEntity?>(null) }

    BackHandler(enabled = !expanded && selectedTopic != null) {
        selectedTopic = null
    }

    LaunchedEffect(expanded, topics) {
        if (expanded && selectedTopic == null && topics.isNotEmpty()) selectedTopic = topics.first()
    }

    val onlineCount = topics.count { it.isConnected }

    if (!expanded && selectedTopic != null) {
        TopicDetailScreen(
            topic = selectedTopic!!,
            onBack = { selectedTopic = null },
        )
    } else {
        Column(modifier = Modifier.fillMaxSize().background(CardSurface)) {
            ConsoleTopBar(
                title = "订阅频道",
                badge = "$onlineCount/${topics.size} 在线",
                actions = {
                    TopBarActionButton(
                        label = "+ 订阅",
                        accent = true,
                        onClick = { showAddDialog = true },
                    )
                },
            )

            if (expanded && topics.isNotEmpty()) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    TopicCollection(
                        topics = topics,
                        unreadByTopic = unreadByTopic,
                        urgentByTopic = urgentByTopic,
                        selectedId = selectedTopic?.id,
                        onSelect = { selectedTopic = it },
                        modifier = Modifier.width(292.dp).fillMaxHeight().background(CardSurface),
                    )
                    VerticalDivider(Modifier.fillMaxHeight().width(1.dp), color = Line)
                    selectedTopic?.let { topic ->
                        TopicDetailScreen(
                            topic = topic,
                            onBack = {},
                            showBack = false,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            } else if (topics.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().background(Canvas),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("暂无已订阅频道", style = MaterialTheme.typography.titleSmall, color = Ink2)
                        Text("点击右上角“+ 订阅”添加推送频道", style = MaterialTheme.typography.bodySmall, color = Ink3)
                    }
                }
            } else {
                TopicCollection(
                    topics = topics,
                    unreadByTopic = unreadByTopic,
                    urgentByTopic = urgentByTopic,
                    selectedId = null,
                    onSelect = { selectedTopic = it },
                    modifier = Modifier.weight(1f).fillMaxWidth().background(CardSurface),
                )
            }
        }
    }

    if (showAddDialog) {
        AddTopicDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { server, name ->
                GlobalScope.launch(Dispatchers.Main) {
                    repo.addTopic(server, name)
                    val intent = android.content.Intent(
                        NsfyApp.instance,
                        com.nsfy.app.service.WebSocketService::class.java,
                    )
                    NsfyApp.instance.startService(intent)
                }
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun TopicCollection(
    topics: List<TopicEntity>,
    unreadByTopic: Map<String, Int>,
    urgentByTopic: Set<String>,
    selectedId: String?,
    onSelect: (TopicEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(topics, key = { it.id }) { topic ->
            TopicCard(
                topic = topic,
                unreadCount = unreadByTopic[topic.id] ?: 0,
                hasUrgent = topic.id in urgentByTopic,
                selected = topic.id == selectedId,
                onClick = { onSelect(topic) },
            )
        }
    }
}

@Composable
fun TopicCard(
    topic: TopicEntity,
    unreadCount: Int = 0,
    hasUrgent: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val theme = topicTheme(topic.name)
    val shape = RoundedCornerShape(10.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) AccentDim else Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = theme.bg,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = theme.glyph,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.fg,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "# ${topic.name}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                color = if (topic.isConnected) Ok else Ink4,
                                shape = CircleShape,
                            ),
                    )
                    Spacer(Modifier.weight(1f))
                    if (topic.lastMessageTime > 0) {
                        Text(
                            text = fmtTime(topic.lastMessageTime),
                            style = MaterialTheme.typography.labelSmall,
                            color = Ink3,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = topic.lastMessagePreview.ifEmpty { topic.serverUrl },
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (unreadCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (hasUrgent) Danger else Accent,
                        ) {
                            Text(
                                text = unreadCount.toString(),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}
