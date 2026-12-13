package com.chengji.rootsuite.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chengji.rootsuite.core.command.Catalog
import com.chengji.rootsuite.core.root.RootDetector
import com.chengji.rootsuite.core.root.RootStatus
import com.chengji.rootsuite.ui.components.FeatureTile
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.RiskBadge
import com.chengji.rootsuite.ui.subscreens.FeatureDetailScreen
import com.chengji.rootsuite.ui.theme.LocalGlass

/** 功能分组：页面上用细分割线 + 小间距隔开，不堆成一片。 */
internal data class FeatureGroup(val title: String, val ids: List<String>)

internal val TEMP_GROUPS = listOf(
    FeatureGroup("常用特权", listOf("temp_shell_echo", "temp_file_scan", "su_check")),
    FeatureGroup("网络与属性", listOf("temp_net_check", "temp_prop_dump")),
    FeatureGroup("设备与内核", listOf("device_info", "kernel_info", "se_status")),
)

internal val PERM_GROUPS = listOf(
    FeatureGroup("内核与模块", listOf("perm_ksu_status", "perm_module_detail", "module_list")),
    FeatureGroup("挂载与存储", listOf("perm_mount_detail", "mount_info", "storage_check")),
    FeatureGroup("Zygisk 与风控", listOf("perm_zygisk_detail", "perm_danger_check")),
    FeatureGroup("运行状态", listOf("process_list")),
)

/** 功能页的两个分段。临时与永久合并成一页，避免导航栏排六个入口。 */
internal enum class FeatureScope(val label: String) {
    TEMP("临时"),
    PERM("永久"),
}

@Composable
fun FeatureScreen() {
    var scope by remember { mutableStateOf(FeatureScope.TEMP) }
    var status by remember { mutableStateOf(RootStatus()) }
    LaunchedEffect(Unit) { status = RootDetector.detect() }

    FeatureListPage(
        scope = scope,
        onScope = { scope = it },
        status = status,
    )
}

@Composable
internal fun FeatureListPage(
    scope: FeatureScope,
    onScope: (FeatureScope) -> Unit,
    status: RootStatus? = null,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    var opened by remember { mutableStateOf<String?>(null) }
    val perm = scope == FeatureScope.PERM
    val groups = if (perm) PERM_GROUPS else TEMP_GROUPS

    if (opened != null) {
        FeatureDetailScreen(featureId = opened!!, onBack = { opened = null })
        return
    }

    GlassBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                Column {
                    Text("功能", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Text(
                        if (perm) "持久特权环境下的管理功能" else "重启后可能失效的特权能力",
                        fontSize = 12.sp,
                        color = pal.textSecondary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(pal.surfaceHi.copy(alpha = 0.45f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    FeatureScope.entries.forEach { sc ->
                        val on = sc == scope
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(31.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (on) pal.accent else Color.Transparent)
                                .clickable { onScope(sc) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                sc.label,
                                fontSize = 12.sp,
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (on) pal.background else pal.textSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            if (perm && status != null && status.isTemporary) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("检测到越狱态", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = pal.warning)
                                Spacer(Modifier.width(8.dp))
                                RiskBadge("临时 ROOT", pal.warning)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Bootloader " + status.bootLock.label + "、验证启动 " + status.verifiedBoot +
                                    "。此页功能属于持久环境，当前仅部分可用。执行任何操作前，先确认真机的实际形态，不要假定与永久 ROOT 等同。",
                                fontSize = 11.sp,
                                color = pal.textSecondary,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            }

            groups.forEach { group ->
                item(key = "head_" + group.title) {
                    GroupDivider(group.title)
                }
                items(group.ids.size, key = { k -> group.title + "_" + k }) { idx ->
                    val f = Catalog.byId(group.ids[idx]) ?: return@items
                    FeatureTile(
                        feature = f,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { opened = f.id },
                    )
                }
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

/** 分类分割线：细线 + 小字标题，上下留白很小，不撑开页面。 */
@Composable
private fun GroupDivider(title: String) {
    val pal = LocalGlass.current.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 10.5.sp, color = pal.textSecondary.copy(alpha = 0.85f))
        Spacer(Modifier.width(7.dp))
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = pal.textSecondary.copy(alpha = 0.13f),
        )
    }
}
