package com.gotit.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gotit.app.ui.calendar.CalendarScreen
import com.gotit.app.ui.components.AppBackground
import com.gotit.app.ui.home.HomeScreen
import com.gotit.app.ui.settings.SettingsScreen
import com.gotit.app.ui.stats.StatsScreen
import com.gotit.app.ui.theme.Mint
import com.gotit.app.ui.theme.Stroke
import com.gotit.app.ui.theme.TextHi
import com.gotit.app.ui.theme.TextLo

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("上班", Icons.Filled.PlayArrow),
    CALENDAR("日历", Icons.Filled.DateRange),
    STATS("统计", Icons.Filled.BarChart),
    SETTINGS("设置", Icons.Filled.Settings),
}

@Composable
fun GotItApp(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val finished by vm.justFinished.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(Tab.HOME) }

    BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }

    AppBackground {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).statusBarsPadding()) {
                Crossfade(targetState = tab, animationSpec = tween(220), label = "tab") { current ->
                    when (current) {
                        Tab.HOME -> HomeScreen(
                            state = state,
                            onStart = vm::startWork,
                            onPause = vm::pauseWork,
                            onResume = vm::resumeWork,
                            onFinish = vm::finishWork,
                        )
                        Tab.CALENDAR -> CalendarScreen(state = state)
                        Tab.STATS -> StatsScreen(state = state)
                        Tab.SETTINGS -> SettingsScreen(
                            state = state,
                            onEdit = vm::editSettings,
                            onClearAll = vm::clearAll,
                        )
                    }
                }
            }
            BottomBar(current = tab, onSelect = { tab = it })
        }

        finished?.let { session ->
            FinishDialog(
                session = session,
                currency = state.settings.currency,
                onClose = vm::dismissFinished,
            )
        }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Stroke.copy(alpha = 0.6f)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Tab.entries.forEach { tab ->
                BarItem(
                    tab = tab,
                    selected = tab == current,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun BarItem(
    tab: Tab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = if (selected) Mint else TextLo,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tab.label,
            color = if (selected) TextHi else TextLo,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) Mint else Color.Transparent)
        )
    }
}
