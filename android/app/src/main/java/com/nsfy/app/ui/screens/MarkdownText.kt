package com.nsfy.app.ui.screens

import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nsfy.app.ui.theme.AccentDark
import com.nsfy.app.ui.theme.Ink2
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin

@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val textColor = Ink2.toArgb()
    val linkColor = AccentDark.toArgb()
    val markwon = remember(context) {
        Markwon.builder(context.applicationContext)
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(context.applicationContext))
            .build()
    }
    val tableColumns = remember(markdown) {
        markdown.lineSequence()
            .filter { it.count { char -> char == '|' } >= 2 }
            .maxOfOrNull { (it.count { char -> char == '|' } - 1).coerceAtLeast(2) }
            ?: 0
    }
    val view: @Composable (Modifier) -> Unit = { viewModifier ->
        AndroidView(
            modifier = viewModifier,
            factory = { viewContext ->
                TextView(viewContext).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                    textSize = 13.5f
                    setLineSpacing(0f, 1.18f)
                    setTextIsSelectable(true)
                    linksClickable = false
                }
            },
            update = { view ->
                view.setTextColor(textColor)
                view.setLinkTextColor(linkColor)
                markwon.setMarkdown(view, markdown)
            },
        )
    }
    if (tableColumns > 0) {
        val tableWidth = (tableColumns * 104).coerceIn(360, 936).dp
        Box(modifier = modifier.horizontalScroll(rememberScrollState())) {
            view(Modifier.width(tableWidth))
        }
    } else {
        view(modifier)
    }
}
