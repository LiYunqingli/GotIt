package com.gotit.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gotit.app.data.WorkSession
import com.gotit.app.domain.HOUR_MS
import com.gotit.app.domain.clock
import com.gotit.app.domain.money
import com.gotit.app.domain.timeOfDay
import com.gotit.app.ui.components.ConfettiBurst
import com.gotit.app.ui.components.Divider
import com.gotit.app.ui.components.PillTag
import com.gotit.app.ui.components.PrimaryButton
import com.gotit.app.ui.components.RollingMoney
import com.gotit.app.ui.theme.Card
import com.gotit.app.ui.theme.Night
import com.gotit.app.ui.theme.Accent
import com.gotit.app.ui.theme.Stroke
import com.gotit.app.ui.theme.TextHi
import com.gotit.app.ui.theme.TextLo
import com.gotit.app.ui.theme.TextMid
import com.gotit.app.ui.theme.Violet

@Composable
fun FinishDialog(
    session: WorkSession,
    currency: String,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            ConfettiBurst(trigger = session.id)

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Card)
                    .border(1.dp, Stroke, RoundedCornerShape(26.dp))
                    .padding(22.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillTag("下班打卡", Accent, dot = true)
                    Text(
                        text = session.endAt?.let { "结束于 ${timeOfDay(it)}" } ?: "已结束",
                        color = TextLo,
                        fontSize = 10.sp,
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "这班一共赚了",
                    color = TextLo,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                )
                Spacer(Modifier.height(8.dp))
                RollingMoney(
                    value = session.totalEarned,
                    currency = currency,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.5).sp,
                    ),
                    digitHeight = 48.dp,
                    color = Accent,
                )

                Spacer(Modifier.height(18.dp))
                Divider()
                Spacer(Modifier.height(14.dp))

                SummaryRow("在岗时长", clock(session.netWorkedMs))
                SummaryRow(
                    "折算时薪",
                    "$currency${money(if (session.netWorkedMs > 0) session.totalEarned / (session.netWorkedMs / HOUR_MS) else 0.0, 2)}",
                )
                if (session.nightWorkedMs > 60_000L) {
                    SummaryRow("夜班时长", clock(session.nightWorkedMs), Night)
                    SummaryRow("夜班津贴", "+$currency${money(session.allowanceEarned, 4)}", Violet)
                }
                if (session.pausedMs > 60_000L) {
                    SummaryRow("累计暂停", clock(session.pausedMs), TextMid)
                }
                SummaryRow("起止时间", "${timeOfDay(session.startAt)} → ${session.endAt?.let { timeOfDay(it) } ?: "-"}")

                Spacer(Modifier.height(20.dp))

                PrimaryButton(
                    text = "收工，明天继续",
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, color: androidx.compose.ui.graphics.Color = TextHi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = TextLo, fontSize = 11.sp)
        Text(
            text = value,
            color = color,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
        )
    }
}
