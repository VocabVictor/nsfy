package com.nsfy.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Plan 3: Nordic Mist Rich Channel Stream — synchronized with Desktop.
val Accent = Color(0xFF2B59C3)
val AccentDark = Color(0xFF22479E)
val AccentDim = Color(0xFFEAF0FB)
val AccentBorder = Color(0xFFC5D6F7)

val SkyBlue = Accent
val SkyBlueDark = AccentDark
val SkyBlueDim = AccentDim

val Shell = Color(0xFFFFFFFF)
val Canvas = Color(0xFFEEF2F6)
val CardSurface = Color(0xFFFFFFFF)
val Card = Color(0xFFF1F5F9)
val Subtle = Color(0xFFF1F5F9)
val HoverBg = Color(0xFFF8FAFC)

val Ink1 = Color(0xFF0F172A)
val Ink2 = Color(0xFF334155)
val Ink3 = Color(0xFF64748B)
val Ink4 = Color(0xFF94A3B8)

val Line = Color(0xFFE2E8F0)
val LineStrong = Color(0xFFCBD5E1)

val Danger = Color(0xFFDC2626)
val DangerBg = Color(0xFFFEE2E2)
val Warn = Color(0xFFD97706)
val WarnBg = Color(0xFFFEF3C7)
val Ok = Color(0xFF15803D)
val OkBg = Color(0xFFDCFCE7)

data class TopicVisualTheme(val fg: Color, val bg: Color, val glyph: String)

private val TopicThemePairs = listOf(
    Color(0xFF2B59C3) to Color(0xFFDBE7FF),
    Color(0xFF15803D) to Color(0xFFDCFCE7),
    Color(0xFF3730A3) to Color(0xFFE0E7FF),
    Color(0xFF0F766E) to Color(0xFFCCFBF1),
    Color(0xFFB45309) to Color(0xFFFEF3C7),
    Color(0xFF9D174D) to Color(0xFFFCE7F3),
    Color(0xFF0369A1) to Color(0xFFE0F2FE),
    Color(0xFF475569) to Color(0xFFF1F5F9),
)

fun topicTheme(name: String): TopicVisualTheme {
    val lower = name.lowercase()
    if ("alert" in lower || "alarm" in lower || "err" in lower || "告警" in name) {
        return TopicVisualTheme(Color(0xFFB91C1C), Color(0xFFFEE2E2), "警")
    }
    if ("agent" in lower || "codex" in lower || "claude" in lower || "ai" in lower) {
        return TopicVisualTheme(Color(0xFF3730A3), Color(0xFFE0E7FF), "智")
    }
    if ("deploy" in lower || "release" in lower || "ci" in lower || "build" in lower) {
        return TopicVisualTheme(Color(0xFF15803D), Color(0xFFDCFCE7), "发")
    }
    if ("backup" in lower || "s3" in lower || "db" in lower || "sql" in lower) {
        return TopicVisualTheme(Color(0xFF0F766E), Color(0xFFCCFBF1), "备")
    }
    if ("sec" in lower || "audit" in lower || "auth" in lower) {
        return TopicVisualTheme(Color(0xFF475569), Color(0xFFF1F5F9), "审")
    }
    var h = 0
    for (c in name) h = h * 31 + c.code
    val idx = ((h % TopicThemePairs.size) + TopicThemePairs.size) % TopicThemePairs.size
    val pair = TopicThemePairs[idx]
    val clean = name.trimStart('#', '/', '@', '_', '-').trim()
    val glyph = if (clean.isNotEmpty()) clean.first().uppercaseChar().toString() else "频"
    return TopicVisualTheme(pair.first, pair.second, glyph)
}

fun topicColor(name: String): Color = topicTheme(name).fg

fun priorityColor(p: Int): Color = when {
    p >= 5 -> Color(0xFFB91C1C)
    p >= 4 -> Color(0xFFB45309)
    p >= 3 -> Ink3
    else -> Ink4
}

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentDim,
    onPrimaryContainer = AccentDark,
    secondary = AccentDark,
    onSecondary = Color.White,
    secondaryContainer = AccentDim,
    onSecondaryContainer = AccentDark,
    background = Canvas,
    onBackground = Ink1,
    surface = CardSurface,
    onSurface = Ink1,
    surfaceVariant = Subtle,
    onSurfaceVariant = Ink3,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
    onError = Color.White,
)

@Composable
fun NsfyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content,
    )
}
