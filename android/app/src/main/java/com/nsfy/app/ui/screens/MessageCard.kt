package com.nsfy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.data.model.MessageEntity
import com.nsfy.app.data.model.categorySegments
import com.nsfy.app.data.model.fmtTime
import com.nsfy.app.ui.theme.*

private val FencedCodeRegex = Regex("```[^\\n]*\\n([\\s\\S]*?)```")

@Composable
fun MessageCard(
    msg: MessageEntity,
    topicName: String? = null,
    onClick: (() -> Unit)? = null,
    onRead: (() -> Unit)? = null,
    onCopied: (() -> Unit)? = null,
    onTrash: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val firstCode = remember(msg.message) {
        FencedCodeRegex.find(msg.message)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }
    val borderStroke = when {
        msg.priority >= 5 -> BorderStroke(1.dp, Color(0xFFFECACA))
        msg.priority == 4 -> BorderStroke(1.dp, Color(0xFFFDE68A))
        else -> BorderStroke(0.8.dp, Line)
    }
    val shape = RoundedCornerShape(12.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
        shape = shape,
        color = CardSurface,
        border = borderStroke,
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!topicName.isNullOrEmpty()) {
                    val theme = topicTheme(topicName)
                    Surface(shape = RoundedCornerShape(5.dp), color = theme.bg) {
                        Text(
                            text = "# $topicName",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.fg,
                        )
                    }
                }

                if (msg.priority >= 5) {
                    Surface(shape = RoundedCornerShape(5.dp), color = DangerBg) {
                        Text(
                            text = if (msg.bypassDnd) "紧急 P5 · 穿透勿扰" else "紧急 P5",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Danger,
                        )
                    }
                } else if (msg.priority == 4) {
                    Surface(shape = RoundedCornerShape(5.dp), color = WarnBg) {
                        Text(
                            text = "高优 P4",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFB45309),
                        )
                    }
                }

                val category = categorySegments(msg.category)
                if (category.isNotEmpty()) {
                    Text(
                        text = category.joinToString(" / "),
                        fontSize = 11.5.sp,
                        color = Ink3,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (!msg.read) {
                    Surface(modifier = Modifier.size(6.5.dp), shape = CircleShape, color = Accent) {}
                }
                Text(
                    text = if (msg.read) "${fmtTime(msg.time)} · 已读" else fmtTime(msg.time),
                    fontSize = 11.5.sp,
                    color = if (msg.read) Ink4 else Ink3,
                )
            }

            if (msg.title.isNotEmpty()) {
                Text(
                    text = msg.title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink1,
                )
            }

            MarkdownText(msg.message, modifier = Modifier.fillMaxWidth())

            HorizontalDivider(thickness = 0.6.dp, color = Line)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (msg.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        msg.tags.split(",").filter { it.isNotBlank() }.forEach { tag ->
                            Text(
                                text = "#${tag.trim()}",
                                fontSize = 11.5.sp,
                                color = Ink3,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "P${msg.priority} 实时推送",
                        fontSize = 11.5.sp,
                        color = Ink4,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (firstCode.isNotEmpty()) {
                    MiniActionButton(
                        label = "复制代码",
                        accent = true,
                        onClick = {
                            copyTextWithToast(context, "nsfy-code", firstCode)
                            onCopied?.invoke()
                        },
                    )
                } else {
                    MiniActionButton(
                        label = "复制全文",
                        onClick = {
                            copyTextWithToast(context, "nsfy", msg.message.ifBlank { msg.title })
                            onCopied?.invoke()
                        },
                    )
                }

                if (!msg.read && onRead != null) {
                    MiniActionButton(label = "标为已读", onClick = onRead)
                }
                if (onTrash != null) {
                    MiniActionButton(label = "回收", onClick = onTrash, danger = true)
                }
            }
        }
    }
}
