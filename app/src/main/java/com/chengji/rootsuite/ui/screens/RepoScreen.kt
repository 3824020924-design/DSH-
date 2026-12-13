package com.chengji.rootsuite.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.RootSuiteApp
import com.chengji.rootsuite.core.prefs.Personalization
import com.chengji.rootsuite.core.repo.RepoClient
import com.chengji.rootsuite.core.repo.RepoEntry
import com.chengji.rootsuite.core.repo.RepoKind
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlinx.coroutines.launch
import java.io.File

/**
 * 模块仓库。
 *
 * 只拉取、不上报。
 *
 * 默认源是 GitHub 搜索（topic 标签），因为第三方索引站实测已全部 404。
 * 用户可以在设置里指定下载目录，下载完**不自动安装** ——
 * 模块 zip 里是可以开机执行的任意脚本，这台机器 BL 锁着，装错起不来救不回。
 */
@Composable
fun RepoScreen() {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val prefs = RootSuiteApp.instance.prefs
    val pv by prefs.personalization.collectAsState(initial = Personalization())

    var kind by remember { mutableStateOf(RepoKind.KSU) }
    var list by remember { mutableStateOf<List<RepoEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf<String?>(null) }
    var lastSaved by remember { mutableStateOf<String?>(null) }
    var loadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    // 应用专属目录不需要任何存储权限，公共 Download 在 targetSdk 35 下写不进去
    fun defaultDir(): String =
        (ctx.getExternalFilesDir("modules") ?: File(ctx.filesDir, "modules")).absolutePath

    fun downloadDir(): String = pv.downloadDir.ifBlank { defaultDir() }

    suspend fun load(k: RepoKind) {
        loading = true
        hint = null
        val r = RepoClient.searchGithub(k)
        list = r
        loading = false
        if (r.isEmpty()) {
            hint = "没有取到条目。可能是网络不通，或 GitHub 限流（每小时 60 次），稍后再试。"
        }
    }

    // 用 scope 而不是 LaunchedEffect：切页时主动取消，不让在途请求拖住切换动画
    LaunchedEffect(kind) {
        loadJob?.cancel()
        loadJob = scope.launch { load(kind) }
    }
    // 离开仓库页立刻掐断请求，避免占用连接、也避免回来时拿到过期结果
    DisposableEffect(Unit) {
        onDispose { loadJob?.cancel() }
    }

    val shown = list.filter {
        query.isBlank() ||
            it.name.contains(query, true) ||
            it.summary.contains(query, true) ||
            it.author.contains(query, true)
    }

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("仓库", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Text(
                        "模块与扩展 · 只下载，不自动安装",
                        fontSize = 10.5.sp,
                        color = pal.textSecondary,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = pal.surfaceHi.copy(alpha = 0.55f),
                    modifier = Modifier.size(34.dp),
                    onClick = { scope.launch { load(kind) } },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新",
                            tint = pal.textSecondary, modifier = Modifier.size(17.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RepoKind.entries.forEach { k ->
                    val on = k == kind
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (on) pal.accent else pal.surfaceHi.copy(alpha = 0.5f),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clickable { kind = k },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                k.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (on) pal.background else pal.textSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(9.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索名称 / 作者 / 说明", fontSize = 12.sp, color = pal.textSecondary) },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null,
                        tint = pal.textSecondary, modifier = Modifier.size(17.dp))
                },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = pal.textPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = pal.accent,
                    unfocusedBorderColor = pal.textPrimary.copy(alpha = 0.12f),
                    focusedContainerColor = pal.surfaceHi.copy(alpha = 0.4f),
                    unfocusedContainerColor = pal.surfaceHi.copy(alpha = 0.3f),
                    cursorColor = pal.accent,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
            )

            Spacer(Modifier.height(7.dp))
            Text(
                "默认下载到 " + downloadDir(),
                fontSize = 9.5.sp,
                color = pal.textSecondary.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )

            if (lastSaved != null) {
                Spacer(Modifier.height(5.dp))
                Text("已保存 · " + lastSaved!!, fontSize = 10.sp, color = pal.success,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }

            Spacer(Modifier.height(7.dp))

            if (loading && list.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = pal.accent, modifier = Modifier.size(26.dp))
                }
            } else {
                if (hint != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(hint!!, modifier = Modifier.padding(13.dp),
                            fontSize = 11.5.sp, color = pal.warning)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(shown, key = { it.id }) { e ->
                        RepoCard(
                            entry = e,
                            downloading = downloading == e.id,
                            onDownload = {
                                scope.launch {
                                    downloading = e.id
                                    hint = null
                                    var zip = e.zipUrl
                                    if (zip.isNullOrBlank()) {
                                        // 搜索结果没附件，现查 release
                                        zip = RepoClient.resolveZip(e.id)
                                    }
                                    if (zip.isNullOrBlank()) {
                                        hint = "没找到可下载的 zip，打开项目页手动取包"
                                        downloading = null
                                    } else {
                                        val name = e.name.ifBlank { "module" } + "-" + (e.version.ifBlank { "latest" }) + ".zip"
                                        val f: File? = RepoClient.download(zip, downloadDir(), name)
                                        downloading = null
                                        if (f != null) {
                                            lastSaved = f.absolutePath
                                        } else {
                                            hint = "下载失败，检查网络或下载目录是否可写"
                                        }
                                    }
                                }
                            },
                        )
                    }
                    item { Spacer(Modifier.height(96.dp)) }
                }
            }
        }
    }
}

@Composable
private fun RepoCard(entry: RepoEntry, downloading: Boolean, onDownload: () -> Unit) {
    val pal = LocalGlass.current.palette
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(50), color = pal.accent.copy(alpha = 0.16f)) {
                    Text(
                        "★ " + entry.stars,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        fontSize = 9.5.sp,
                        color = pal.accent,
                    )
                }
            }
            if (entry.author.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(entry.author, fontSize = 10.sp, color = pal.textSecondary)
            }
            if (entry.summary.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    entry.summary,
                    fontSize = 11.sp,
                    color = pal.textSecondary,
                    maxLines = 3,
                    lineHeight = 15.sp,
                )
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = pal.accent,
                    modifier = Modifier
                        .height(32.dp)
                        .clickable(enabled = !downloading) { onDownload() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (downloading) {
                            CircularProgressIndicator(
                                color = pal.background,
                                strokeWidth = 1.6.dp,
                                modifier = Modifier.size(13.dp),
                            )
                        } else {
                            Icon(
                                Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = pal.background,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (downloading) "下载中" else "下载",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = pal.background,
                        )
                    }
                }
                Text(
                    entry.source,
                    modifier = Modifier.align(Alignment.CenterVertically),
                    fontSize = 9.5.sp,
                    color = pal.textSecondary.copy(alpha = 0.7f),
                )
            }
        }
    }
}
