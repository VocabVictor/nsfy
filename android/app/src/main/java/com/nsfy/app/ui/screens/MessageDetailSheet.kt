package com.nsfy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nsfy.app.data.model.MessageEntity
import com.nsfy.app.data.model.categorySegments
import com.nsfy.app.data.model.fmtTime
import com.nsfy.app.data.model.priorityLabel
import com.nsfy.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CODE_FENCE_RE = Regex("```[\\s\\S]*?```")
private val MD_SYMBOL_RE = Regex("[`*_#>-]")
private val WHITESPACE_RE = Regex("\\s+")

fun messageSnippet(raw: String): String =
    raw.replace(CODE_FENCE_RE, "[代码片段]")
        .replace(MD_SYMBOL_RE, " ")
        .replace(WHITESPACE_RE, " ")
        .trim()

@Composable
fun MessageListRow(
    msg: MessageEntity,
    topicName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotColor = when {
        msg.priority >= 5 -> Danger
        msg.priority == 4 -> Warn
        !msg.read -> Accent
        else -> Color.Transparent
    }
    val category = categorySegments(msg.category)
    val snippet = messageSnippet(msg.message)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .background(CardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Crisp unread dot + 5-segment PrioritySignalPip (no zero-offset halo!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.5.dp)
                    .background(dotColor, CircleShape),
            )
            PrioritySignalPip(priority = msg.priority)
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = msg.title.ifBlank { snippet },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (!msg.read) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (!msg.read) Ink1 else Ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = fmtTime(msg.time),
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink3,
                )
            }

            if (msg.title.isNotBlank() && snippet.isNotEmpty()) {
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!topicName.isNullOrEmpty() || category.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!topicName.isNullOrEmpty()) {
                        Text(
                            text = topicName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = topicColor(topicName),
                        )
                    }
                    if (category.isNotEmpty()) {
                        Text(
                            text = category.joinToString(" / "),
                            style = MaterialTheme.typography.labelSmall,
                            color = Ink3,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageDetailSheet(
    msg: MessageEntity,
    topicName: String,
    onDismiss: () -> Unit,
    onCopied: (() -> Unit)? = null,
    onRead: (() -> Unit)? = null,
    onTrash: () -> Unit,
) {
    val context = LocalContext.current
    val fullTime = SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault()).format(Date(msg.time * 1000L))
    val category = categorySegments(msg.category)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = LineStrong) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (msg.title.isNotEmpty()) {
                Text(
                    text = msg.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink1,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(topicColor(topicName), CircleShape),
                )
                Text(topicName, style = MaterialTheme.typography.labelMedium, color = Ink1)
                Text("·", style = MaterialTheme.typography.labelMedium, color = Ink4)
                Text(priorityLabel(msg.priority), style = MaterialTheme.typography.labelMedium, color = priorityColor(msg.priority))
                if (category.isNotEmpty()) {
                    Text("·", style = MaterialTheme.typography.labelMedium, color = Ink4)
                    Text(
                        category.joinToString(" / "),
                        style = MaterialTheme.typography.labelMedium,
                        color = Ink3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(fullTime, style = MaterialTheme.typography.labelSmall, color = Ink3)
            }

            HorizontalDivider(color = Line)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                MarkdownText(msg.message, modifier = Modifier.fillMaxWidth())
            }

            if (msg.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    msg.tags.split(",").filter { it.isNotBlank() }.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Subtle,
                        ) {
                            Text(
                                text = "#${tag.trim()}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Ink2,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Line)

            // 48dp Material 3 action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        copyToClipboard(context, "nsfy", msg.message.ifBlank { msg.title })
                        onCopied?.invoke()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, LineStrong),
                ) { Text("复制全文", style = MaterialTheme.typography.labelLarge, color = Ink1) }

                if (!msg.read && onRead != null) {
                    Button(
                        onClick = { onRead(); onDismiss() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    ) { Text("标为已读", style = MaterialTheme.typography.labelLarge) }
                }

                OutlinedButton(
                    onClick = { onTrash(); onDismiss() },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFFECACA)),
                ) { Text("回收", style = MaterialTheme.typography.labelLarge, color = Danger) }
            }
        }
    }
}
