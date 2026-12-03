package com.nsfy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.data.model.*
import com.nsfy.app.ui.theme.*

@Composable
fun MessageQueryControls(
    query: MessageQuery,
    onChange: (MessageQuery) -> Unit,
    resultCount: Int,
    totalCount: Int,
    topicOptions: List<String> = emptyList(),
    showRead: Boolean = true,
) {
    var showDialog by remember { mutableStateOf(false) }
    val active = query.activeFilterCount(showRead)
    val hasAny = query.text.isNotEmpty() || active > 0 || query.sort != MessageSort.NEWEST

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Compact macOS-style search bar
        Surface(
            modifier = Modifier.fillMaxWidth().height(36.dp),
            shape = RoundedCornerShape(8.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, Line),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "搜索",
                    modifier = Modifier.size(16.dp),
                    tint = Ink4,
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.text.isEmpty()) {
                        Text("搜索标题、正文、标签、分类…", fontSize = 12.5.sp, color = Ink4)
                    }
                    BasicTextField(
                        value = query.text,
                        onValueChange = { onChange(query.copy(text = it)) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.5.sp, color = Ink1),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.text.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "清空搜索",
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onChange(query.copy(text = "")) },
                        tint = Ink3,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Subtle,
                ) {
                    Text(
                        text = "$resultCount/$totalCount",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Ink3,
                    )
                }
            }
        }

        // Single-row quick filter pills
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showRead) {
                CompactChip(
                    label = "未读",
                    selected = query.read == ReadFilter.UNREAD,
                    onClick = {
                        onChange(
                            query.copy(
                                read = if (query.read == ReadFilter.UNREAD) ReadFilter.ALL else ReadFilter.UNREAD,
                            ),
                        )
                    },
                )
            }
            val priLabel = when (query.priority) {
                5 -> "P5 紧急"
                4 -> "P4 高优"
                else -> "高优"
            }
            val isUrgent = query.priority == 5
            CompactChip(
                label = priLabel,
                selected = query.priority == 4 || query.priority == 5,
                onClick = {
                    val next = when (query.priority) {
                        4 -> 5
                        5 -> null
                        else -> 4
                    }
                    onChange(query.copy(priority = next))
                },
                accentColor = if (isUrgent) Danger else AccentDark,
                accentBg = if (isUrgent) DangerBg else AccentDim,
                accentBorder = if (isUrgent) Danger.copy(alpha = 0.32f) else AccentBorder,
            )
            CompactChip(
                label = if (active == 0) "筛选 · ${query.sort.label}" else "筛选 $active · ${query.sort.label}",
                selected = active > 0 || query.sort != MessageSort.NEWEST,
                onClick = { showDialog = true },
            )
            if (hasAny) {
                Text(
                    text = "重置",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = AccentDark,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onChange(MessageQuery()) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
    }

    if (showDialog) {
        QueryDialog(
            query = query,
            onChange = onChange,
            topicOptions = topicOptions,
            showRead = showRead,
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun QueryDialog(
    query: MessageQuery,
    onChange: (MessageQuery) -> Unit,
    topicOptions: List<String>,
    showRead: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("筛选与排序", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink1) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OptionRow("排序", MessageSort.entries, query.sort, { it.label }) { onChange(query.copy(sort = it)) }
                if (showRead) OptionRow("状态", ReadFilter.entries, query.read, { it.label }) {
                    onChange(query.copy(read = it))
                }
                OptionRow("优先级", listOf(null, 5, 4, 3, 2, 1), query.priority, {
                    when (it) { null -> "全部"; 5 -> "P5 紧急"; 4 -> "P4 高"; 3 -> "P3 普通"; 2 -> "P2 低"; else -> "P1 最低" }
                }) { onChange(query.copy(priority = it)) }
                OptionRow("时间", TimeFilter.entries, query.time, { it.label }) { onChange(query.copy(time = it)) }
                OptionRow("通知", DeliveryFilter.entries, query.delivery, { it.label }) {
                    onChange(query.copy(delivery = it))
                }
                if (topicOptions.size > 1) OptionRow(
                    "主题", listOf("") + topicOptions, query.topic,
                    { it.ifEmpty { "全部主题" } },
                ) { onChange(query.copy(topic = it)) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成", color = AccentDark, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = { onChange(MessageQuery(text = query.text)) }) {
                Text("重置筛选", color = Ink3)
            }
        },
    )
}

@Composable
private fun <T> OptionRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Ink3)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            options.forEach { option ->
                CompactChip(
                    label = label(option),
                    selected = option == selected,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}
