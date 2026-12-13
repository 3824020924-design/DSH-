package com.chengji.rootsuite.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.command.Catalog
import com.chengji.rootsuite.core.command.FeatureDef
import com.chengji.rootsuite.core.command.FeatureRunner
import com.chengji.rootsuite.core.root.BootLock
import com.chengji.rootsuite.core.root.RootDetector
import com.chengji.rootsuite.core.root.RootStatus
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.RiskBadge
import com.chengji.rootsuite.ui.components.FeatureTile
import com.chengji.rootsuite.ui.nav.Tab
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onOpenTab: (Tab) -> Unit,

) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(RootStatus()) }
    var loading by remember { mutableStateOf(true) }

    fun refresh() {
        loading = true
        scope.launch {
            status = RootDetector.detect()
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    GlassBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("YX ROOT管理器", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                        Text("Root 管理中心", fontSize = 12.sp, color = pal.textSecondary)
                    }
                    Surface(
                        shape = CircleShape,
                        color = pal.surfaceHi.copy(alpha = 0.6f),
                        modifier = Modifier.size(38.dp),
                        onClick = { refresh() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "刷新",
                                tint = pal.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }

            item {
                PermissionMaskCard(status = status, loading = loading, onRefresh = { refresh() })
            }

            item {
                DeviceInfoCard(status, onRunSe = { cmd ->
                    com.chengji.rootsuite.core.command.PendingCommand.set(cmd)
                    onOpenTab(Tab.TERMINAL)
                })
            }

            item { SectionDivider("快捷设置") }

            item {
                QuickSettingsGrid(onOpenTab = onOpenTab)
            }

            item { SectionDivider("基础功能") }

            item {
                CoreFeatures(onRun = { f -> scope.launch { FeatureRunner.run(f) } })
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

@Composable
private fun PermissionMaskCard(
    status: RootStatus,
    loading: Boolean,
    onRefresh: () -> Unit,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val ok = status.isDetected
    val accent = if (ok) pal.success else pal.danger

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .background(accent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (loading) "检测中…" else status.riskLabel,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                    Text(
                        if (ok) status.kind.label else "未检测到 su 通道",
                        fontSize = 12.sp,
                        color = pal.textSecondary,
                    )
                }
                RiskBadge(
                    if (status.bootLock == BootLock.LOCKED) "BL 锁定" else status.bootLock.label,
                    if (status.bootLock == BootLock.LOCKED) pal.warning else pal.accent,
                )
            }

            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(pal.textPrimary.copy(alpha = 0.08f), RoundedCornerShape(50)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (ok) 1f else 0.22f)
                        .height(6.dp)
                        .background(accent, RoundedCornerShape(50)),
                )
            }
            Spacer(Modifier.height(9.dp))
            Text(
                if (ok) "su 通道可用 · SELinux " + status.selinux
                else "点击重新检测，或确认 Root 管理器已授权本应用",
                fontSize = 11.5.sp,
                color = pal.textSecondary,
            )
        }
    }
}

/** 把 getenforce 的原始值翻成人话。 */
private fun selinuxLabel(raw: String): String = when (raw.trim().lowercase()) {
    "enforcing" -> "强制 Enforcing"
    "permissive" -> "宽容 Permissive"
    "disabled" -> "已关闭"
    else -> raw.ifBlank { "未知" }
}

/** 分组分割线。左右两条淡线夹一个标题，间距压到最小。 */
@Composable
private fun SectionDivider(title: String) {
    val pal = LocalGlass.current.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(pal.textPrimary.copy(alpha = 0.10f)),
        )
        Text(
            title,
            modifier = Modifier.padding(horizontal = 10.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = pal.textSecondary.copy(alpha = 0.85f),
            letterSpacing = 0.6.sp,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(pal.textPrimary.copy(alpha = 0.10f)),
        )
    }
}

@Composable
private fun DeviceInfoCard(status: RootStatus, onRunSe: (String) -> Unit) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val rows = listOf(
        "系统" to ("Android " + status.androidVersion + " (SDK " + status.sdkInt + ")"),
        "内核" to status.kernelVersion,
        "架构" to status.abi,
        "Root" to status.kind.label,
        "SE 状态" to selinuxLabel(status.selinux),
        "验证启动" to status.verifiedBoot,
    )

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("设备信息", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
            Spacer(Modifier.height(10.dp))
            rows.forEach { (k, v) ->
                val seRow = k == "SE 状态"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (seRow) Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable {
                                    onRunSe("getenforce; echo '---'; getenforce | grep -qi permissive && echo permissive || echo enforcing")
                                }
                                .padding(vertical = 3.dp, horizontal = 4.dp)
                            else Modifier.padding(vertical = 3.dp)
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(k, fontSize = 12.sp, color = pal.textSecondary, modifier = Modifier.width(64.dp))
                    Text(
                        v.ifBlank { "—" },
                        fontSize = 12.sp,
                        color = if (seRow) pal.accent else pal.textPrimary,
                        fontWeight = if (seRow) FontWeight.Medium else FontWeight.Normal,
                    )
                    if (seRow) {
                        Spacer(Modifier.weight(1f))
                        Text("点此跳转终端", fontSize = 9.5.sp, color = pal.textSecondary.copy(alpha = 0.75f))
                    }
                }
            }
        }
    }
}

private data class QuickItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val tab: Tab)

@Composable
private fun QuickSettingsGrid(onOpenTab: (Tab) -> Unit) {
    val items = listOf(
        QuickItem("终端执行", Icons.Rounded.Terminal, Tab.TERMINAL),
        QuickItem("临时 ROOT", Icons.Rounded.Bolt, Tab.FEATURE),
        QuickItem("永久 ROOT", Icons.Rounded.Lock, Tab.FEATURE),
        QuickItem("SE 模式", Icons.Rounded.Shield, Tab.FEATURE),
    )
    val cols = 2
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(cols).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { item ->
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        clickable = true,
                        onClick = { onOpenTab(item.tab) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(item.icon, contentDescription = null, tint = LocalGlass.current.palette.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(item.label, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = LocalGlass.current.palette.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoreFeatures(onRun: (FeatureDef) -> Unit) {
    val pal = LocalGlass.current.palette
    val list = listOf(
        Catalog.seStatus, Catalog.seEnforcing, Catalog.sePermissive,
        Catalog.deviceInfo, Catalog.kernelInfo, Catalog.mountInfo,
        Catalog.processList, Catalog.suCheck, Catalog.storageCheck, Catalog.moduleList,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        list.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { f ->
                    FeatureTile(
                        feature = f,
                        modifier = Modifier.weight(1f),
                        onClick = { onRun(f) },
                    )
                }
            }
        }
    }
}
