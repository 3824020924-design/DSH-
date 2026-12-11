package com.chengji.rootsuite.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.command.FeatureDef
import com.chengji.rootsuite.core.command.Risk
import com.chengji.rootsuite.ui.theme.LocalGlass

/** 图标名 → 矢量图标。名字来自 Catalog。 */
fun iconFor(name: String): ImageVector = when (name) {
    "memory", "data" -> Icons.Rounded.Memory
    "storage", "disk" -> Icons.Rounded.Storage
    "extension" -> Icons.Rounded.Extension
    else -> Icons.Rounded.Build
}

/** 单张功能卡。点开后由外部决定是进子页面还是直接执行。 */
@Composable
fun FeatureTile(
    feature: FeatureDef,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val riskColor = when (feature.risk) {
        Risk.SAFE -> pal.success
        Risk.READONLY -> pal.accent
        Risk.CAUTION -> pal.warning
        Risk.DANGEROUS -> pal.danger
    }

    GlassCard(modifier = modifier, clickable = true, onClick = onClick) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(riskColor.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        iconFor(feature.icon),
                        contentDescription = null,
                        tint = riskColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.size(9.dp))
                RiskBadge(feature.risk.label, riskColor)
            }
            Spacer(Modifier.height(11.dp))
            Text(
                feature.title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                feature.subtitle,
                fontSize = 10.5.sp,
                color = pal.textSecondary,
                maxLines = 2,
                lineHeight = 14.sp,
            )
        }
    }
}
