package com.chengji.rootsuite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.command.LogBus
import com.chengji.rootsuite.core.command.LogLevel
import com.chengji.rootsuite.ui.theme.LocalGlass
import com.chengji.rootsuite.ui.theme.MonoStyle

/** 功能页底部的实时日志窗。订阅 LogBus，自动滚到底。 */
@Composable
fun LogConsole(
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val lines by LogBus.lines.collectAsState()
    val state = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            state.animateScrollToItem(lines.size - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (height > 0.dp) Modifier.height(height) else Modifier.fillMaxSize())
            .background(
                color = Color(0xFF05080F).copy(alpha = 0.86f),
                shape = RoundedCornerShape(tokens.corner * 0.7f),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (lines.isEmpty()) {
            Text(
                text = "等待执行…",
                color = pal.textSecondary.copy(alpha = 0.6f),
                style = MonoStyle,
            )
        } else {
            LazyColumn(state = state) {
                items(lines) { line ->
                    val color = when (line.level) {
                        LogLevel.CMD -> pal.accentAlt
                        LogLevel.OUT -> Color(0xFFD6E4FF)
                        LogLevel.ERR -> pal.danger
                        LogLevel.OK -> pal.success
                        LogLevel.WARN -> pal.warning
                        LogLevel.BLOCK -> pal.danger
                        LogLevel.INFO -> pal.textSecondary
                    }
                    Row(modifier = Modifier.padding(vertical = 1.dp)) {
                        Text(
                            text = line.time + " ",
                            style = MonoStyle,
                            color = pal.textSecondary.copy(alpha = 0.5f),
                        )
                        Text(text = line.text, style = MonoStyle, color = color)
                    }
                }
            }
        }
    }
}

/** 风险徽标。 */
@Composable
fun RiskBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f)),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = color,
        )
    }
}
