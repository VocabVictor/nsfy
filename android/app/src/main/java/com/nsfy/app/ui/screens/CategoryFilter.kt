package com.nsfy.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CategoryFilter(
    paths: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val segments = remember(selected) { selected.split('/').filter { it.isNotEmpty() } }
    val parent = remember(segments) { segments.dropLast(1).joinToString("/") }
    val children = remember(paths, selected) {
        paths.filter { path ->
            val depth = path.count { it == '/' } + 1
            depth == segments.size + 1 && (selected.isEmpty() || path.startsWith("$selected/"))
        }
    }

    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (selected.isEmpty()) {
            CompactChip(
                label = "全部分类",
                selected = true,
                onClick = { onSelected("") },
            )
        } else {
            CompactChip(
                label = "‹ ${segments.dropLast(1).lastOrNull() ?: "全部分类"}",
                selected = false,
                onClick = { onSelected(parent) },
            )
            CompactChip(
                label = segments.last(),
                selected = true,
                onClick = {},
            )
        }
        children.forEach { path ->
            CompactChip(
                label = path.substringAfterLast('/'),
                selected = false,
                onClick = { onSelected(path) },
            )
        }
    }
}
