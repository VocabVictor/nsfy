package com.nsfy.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nsfy.app.NsfyApp
import com.nsfy.app.data.model.normalizeServerUrl
import com.nsfy.app.ui.theme.*

@Composable
fun AddTopicDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var server by remember { mutableStateOf("https://") }
    var name by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                "订阅频道",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Ink1,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = server, onValueChange = { server = it },
                    label = { Text("服务器地址") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage.isNotEmpty()) {
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = Danger)
                }
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("频道名称") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = token, onValueChange = { token = it },
                    label = { Text("访问令牌（可选）") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalized = try {
                        normalizeServerUrl(server)
                    } catch (error: IllegalArgumentException) {
                        errorMessage = error.message ?: "服务器地址无效"
                        return@TextButton
                    }
                    if (token.isNotBlank()) {
                        NsfyApp.instance
                            .getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                            .edit().putString("server_token_$normalized", token.trim()).apply()
                    }
                    onAdd(normalized, name)
                },
                enabled = server.isNotBlank() && name.isNotBlank(),
            ) {
                Text("确认订阅", color = Accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = Ink3) }
        },
    )
}
