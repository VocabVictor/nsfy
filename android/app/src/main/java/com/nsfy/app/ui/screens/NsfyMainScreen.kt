package com.nsfy.app.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nsfy.app.ui.theme.*

enum class Screen(val label: String, val icon: ImageVector) {
    Inbox("消息", Icons.Filled.Email),
    Topics("频道", Icons.AutoMirrored.Filled.List),
    Publish("发布", Icons.AutoMirrored.Filled.Send),
    Settings("设置", Icons.Filled.Settings),
}

enum class TimelineTab(val label: String, val icon: ImageVector) {
    Timeline("消息", Icons.Filled.Email),
    Subs("频道", Icons.AutoMirrored.Filled.List),
    Settings("设置", Icons.Filled.Settings),
}

const val PREFS_NAME = "nsfy_prefs"
const val KEY_LAYOUT_MODE = "layout_mode"

@Composable
fun NsfyMainScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var layoutMode by remember {
        mutableStateOf(prefs.getString(KEY_LAYOUT_MODE, "split") ?: "split")
    }
    val setLayoutMode: (String) -> Unit = {
        layoutMode = it
        prefs.edit().putString(KEY_LAYOUT_MODE, it).apply()
    }

    if (layoutMode == "timeline") {
        TimelineShell(modifier, onLayoutChange = setLayoutMode)
    } else {
        SplitShell(modifier, onLayoutChange = setLayoutMode)
    }
}

@Composable
private fun SplitShell(modifier: Modifier = Modifier, onLayoutChange: (String) -> Unit) {
    var current by remember { mutableStateOf(Screen.Inbox) }
    AdaptiveNavigation(
        modifier = modifier,
        destinations = Screen.entries.map { Destination(it, it.label, it.icon) },
        current = current,
        onSelect = { current = it },
    ) { expanded ->
        when (current) {
            Screen.Inbox -> TimelineScreen(expanded, onOpenPublish = { current = Screen.Publish })
            Screen.Topics -> TopicListScreen(expanded)
            Screen.Publish -> PublishScreen()
            Screen.Settings -> SettingsScreen(
                onLayoutChange = onLayoutChange,
                onSaved = { current = Screen.Inbox },
            )
        }
    }
}

@Composable
private fun TimelineShell(modifier: Modifier = Modifier, onLayoutChange: (String) -> Unit) {
    var current by remember { mutableStateOf(TimelineTab.Timeline) }

    AdaptiveNavigation(
        modifier = modifier,
        destinations = TimelineTab.entries.map { Destination(it, it.label, it.icon) },
        current = current,
        onSelect = { current = it },
    ) { expanded ->
        when (current) {
            TimelineTab.Timeline -> TimelineScreen(expanded)
            TimelineTab.Subs -> TopicListScreen(expanded)
            TimelineTab.Settings -> SettingsScreen(
                onLayoutChange = onLayoutChange,
                onSaved = { current = TimelineTab.Timeline },
            )
        }
    }
}

private data class Destination<T>(val value: T, val label: String, val icon: ImageVector)

@Composable
private fun <T> AdaptiveNavigation(
    destinations: List<Destination<T>>,
    current: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Boolean) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.background(Canvas)) {
        val useRail = isRailLayout(maxWidth.value.toInt())
        if (useRail) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(containerColor = Color(0xFFEFF1F5)) {
                    Spacer(Modifier.height(12.dp))
                    destinations.forEach { item ->
                        NavigationRailItem(
                            selected = current == item.value,
                            onClick = { onSelect(item.value) },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                            alwaysShowLabel = true,
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Accent,
                                selectedTextColor = Ink1,
                                indicatorColor = CardSurface,
                                unselectedIconColor = Ink3,
                                unselectedTextColor = Ink3,
                            ),
                        )
                    }
                }
                VerticalDivider(Modifier.fillMaxHeight().width(1.dp), color = Line)
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().background(Canvas),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(Modifier.fillMaxSize().widthIn(max = 1200.dp)) { content(true) }
                }
            }
        } else {
            // Standard Material 3 NavigationBar with 48dp+ touch targets per android.md
            Scaffold(
                containerColor = Canvas,
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 1.dp, color = Line)
                        NavigationBar(
                            containerColor = CardSurface,
                            tonalElevation = 0.dp,
                        ) {
                            destinations.forEach { item ->
                                NavigationBarItem(
                                    selected = current == item.value,
                                    onClick = { onSelect(item.value) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Accent,
                                        selectedTextColor = Accent,
                                        indicatorColor = AccentDim,
                                        unselectedIconColor = Ink3,
                                        unselectedTextColor = Ink3,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) { content(false) }
            }
        }
    }
}
