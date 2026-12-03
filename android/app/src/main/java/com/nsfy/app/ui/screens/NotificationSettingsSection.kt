package com.nsfy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsfy.app.data.model.NotificationMode
import com.nsfy.app.ui.theme.*

private val modes = listOf(
    NotificationMode.Silent to ("静默" to "只进收件箱"),
    NotificationMode.System to ("系统通知" to "进入通知中心"),
    NotificationMode.Temporary to ("临时横幅" to "五秒后消失"),
    NotificationMode.Persistent to ("持续提醒" to "手动关闭前保留"),
)

@Composable
fun NotificationSettingsSection(
    doNotDisturb: Boolean,
    onDoNotDisturbChange: (Boolean) -> Unit,
    allowedPriorities: Set<Int>,
    onAllowedPrioritiesChange: (Set<Int>) -> Unit,
    mode: NotificationMode,
    onModeChange: (NotificationMode) -> Unit,
    forceOpenOnNotify: Boolean,
    onForceOpenOnNotifyChange: (Boolean) -> Unit,
) {
    SectionCard(title = "窗口与通知") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("勿扰模式", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink1)
                Text("开启后消息仍静默进入收件箱", fontSize = 11.sp, color = Ink3)
            }
            Switch(checked = doNotDisturb, onCheckedChange = onDoNotDisturbChange)
        }

        Text("勿扰时仍允许弹窗", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Ink2)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            listOf(5 to "P5 紧急", 4 to "P4 高", 3 to "P3 普通", 2 to "P2 低", 1 to "P1 最低").forEach { item ->
                CompactChip(
                    label = item.second,
                    selected = item.first in allowedPriorities,
                    onClick = {
                        onAllowedPrioritiesChange(
                            if (item.first in allowedPriorities) allowedPriorities - item.first
                            else allowedPriorities + item.first,
                        )
                    },
                )
            }
        }

        HorizontalDivider(color = Line)

        Text("通知样式", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Ink2)
        modes.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (value, text) ->
                    val selected = mode == value
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onModeChange(value) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) AccentDim else Canvas,
                        border = BorderStroke(1.dp, if (selected) AccentBorder else Line),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(
                                text.first,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) AccentDark else Ink1,
                            )
                            Text(text.second, fontSize = 10.5.sp, color = Ink3)
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Line)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("收到消息时立即打开信鸽", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink1)
                Text("会从当前应用直接切换到信鸽", fontSize = 11.sp, color = Ink3)
            }
            Switch(checked = forceOpenOnNotify, onCheckedChange = onForceOpenOnNotifyChange)
        }
    }
}
