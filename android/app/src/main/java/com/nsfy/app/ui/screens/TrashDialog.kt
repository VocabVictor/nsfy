package com.nsfy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.data.repository.NsfyRepository
import com.nsfy.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TrashDialog(repository: NsfyRepository, onDismiss: () -> Unit) {
    val messages by repository.getTrashWithTopic().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("回收站 (${messages.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink1) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (messages.isEmpty()) item {
                    Text("回收站为空", fontSize = 12.5.sp, color = Ink4)
                }
                items(messages, key = { "trash-${it.msg.id}" }) { row ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Canvas,
                        border = BorderStroke(1.dp, Line),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(row.topicName, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = AccentDark)
                            Text(
                                row.msg.title.ifEmpty { row.msg.message },
                                fontSize = 12.5.sp,
                                color = Ink1,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                            ) {
                                Spacer(Modifier.weight(1f))
                                MiniActionButton(
                                    label = "恢复",
                                    accent = true,
                                    onClick = { scope.launch { repository.restore(row.msg) } },
                                )
                                MiniActionButton(
                                    label = "永久删除",
                                    danger = true,
                                    onClick = { scope.launch { repository.purge(row.msg) } },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = AccentDark, fontWeight = FontWeight.SemiBold) }
        },
    )
}
