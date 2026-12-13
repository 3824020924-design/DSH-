package com.chengji.rootsuite.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.command.FeatureRunner
import com.chengji.rootsuite.core.command.LogBus
import com.chengji.rootsuite.core.command.PendingCommand
import com.chengji.rootsuite.core.command.ScriptKind
import com.chengji.rootsuite.core.prefs.PrefsRepository
import com.chengji.rootsuite.core.shell.ExecMode
import com.chengji.rootsuite.core.shell.ExecUser
import com.chengji.rootsuite.core.shell.ShellEngine
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.LogConsole
import com.chengji.rootsuite.ui.subscreens.ProcessScreen
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 交互终端。
 *
 * 关键改动：不再是「一条命令起一个进程」。
 * 现在开的是常驻 shell 会话，命令写进同一个 stdin，
 * 环境变量、cd、export 全部留着 —— 这才是终端。
 *
 * 三种模式都是真终端：
 *   PTY    真伪终端，isatty() 为真，支持交互式程序
 *   PIPESO setsid 独立会话，su 退出不连带杀子进程
 *   PIPE   双管道，最稳的兜底
 *
 * Ctrl-C 直接往会话写 0x03，中断当前前台命令，不用重启会话。
 */
@Composable
fun TerminalScreen() {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { PrefsRepository(context.applicationContext) }

    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(ExecMode.PTY) }
    var session by remember { mutableStateOf<ShellEngine.Session?>(null) }
    var running by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var showProcess by remember { mutableStateOf(false) }
    var ptyOk by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf<String?>(null) }

    var pendingRun by remember { mutableStateOf<String?>(null) }
    var pickedName by remember { mutableStateOf("") }
    var pickedPath by remember { mutableStateOf("") }
    var pickedKind by remember { mutableStateOf(ScriptKind.UNKNOWN) }
    var pickError by remember { mutableStateOf<String?>(null) }

    // 启动时读回上次选的模式
    LaunchedEffect(Unit) {
        ptyOk = ShellEngine.isPtyAvailable()
        val pv = prefs.personalization.first()
        val saved = ExecMode.entries.firstOrNull { it.name == pv.execMode } ?: ExecMode.PTY
        mode = if (saved == ExecMode.PTY && !ptyOk) ExecMode.PIPE else saved

        // 别的页面投递过来的命令，进来就跑
        val pending = PendingCommand.take()
        if (pending != null) pendingRun = pending
    }

    /** 关掉当前会话。切模式、离页都要调。 */
    fun closeSession() {
        session?.close()
        session = null
        running = false
    }

    /** 确保有一个活着的会话，没有就开一个。 */
    fun ensureSession(): ShellEngine.Session? {
        val s = session
        if (s != null && s.isAlive()) return s
        closeSession()
        val fresh = ShellEngine.openSession(mode, ExecUser.ROOT)
        if (fresh == null) {
            LogBus.err("  ! 终端会话开不起来，已退回一次性执行")
            return null
        }
        session = fresh
        LogBus.info("  ● 已连接 · " + mode.label + " · pid " + fresh.pid)
        ShellEngine.pumpSession(
            session = fresh,
            onLine = { LogBus.out(it) },
            onClosed = { running = false },
        )
        return fresh
    }

    // 切页离开时关会话，避免泄漏
    DisposableEffect(Unit) {
        onDispose { session?.close() }
    }

    // 切模式：先关旧会话，下次执行自动开新的
    LaunchedEffect(mode) {
        // 首次不动，避免刚进来就弹连接信息
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val (name, size) = describe(context, uri)
        val real = copyToCache(context, uri, name)
        if (real == null) {
            pickError = "无法读取该文件，请换一个位置再试"
            return@rememberLauncherForActivityResult
        }
        val kind = ScriptKind.of(java.io.File(real))
        pickedName = name
        pickedPath = real
        pickedKind = kind
        pickError = if (kind == ScriptKind.UNKNOWN) {
            "无法识别文件类型，仍会尝试按 sh 执行"
        } else null
        LogBus.info("已选择 " + kind.label + " · " + name + " (" + readableSize(size) + ")")
    }

    fun rememberMode(m: ExecMode) {
        if (m == mode) return
        closeSession()
        mode = m
        notice = null
        scope.launch { prefs.setExecMode(m.name) }
        LogBus.info("  已切换到「" + m.label + "」，下次执行重建会话")
    }

    /** 往终端发一条命令。优先走常驻会话。 */
    fun submit(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isEmpty()) return
        LogBus.cmd("$ " + trimmed)
        val s = ensureSession()
        if (s == null) {
            // 会话开不起来才退回一次性执行
            scope.launch {
                ShellEngine.execute(
                    com.chengji.rootsuite.core.shell.ExecRequest(
                        command = trimmed, mode = mode, user = ExecUser.ROOT,
                    )
                ).collect { ev ->
                    when (ev) {
                        is com.chengji.rootsuite.core.shell.ShellEvent.Stdout -> LogBus.out(ev.text)
                        is com.chengji.rootsuite.core.shell.ShellEvent.Stderr -> LogBus.err(ev.text)
                        is com.chengji.rootsuite.core.shell.ShellEvent.Exited -> LogBus.ok("  ✓ exit " + ev.code)
                        is com.chengji.rootsuite.core.shell.ShellEvent.Failed -> LogBus.err("  ! " + ev.message)
                        else -> {}
                    }
                }
            }
            return
        }
        s.send(trimmed)
    }

    // 有外部投递的命令就执行一次
    LaunchedEffect(pendingRun) {
        val cmd = pendingRun ?: return@LaunchedEffect
        pendingRun = null
        submit(cmd)
    }

    fun runPicked() {
        if (pickedPath.isBlank()) {
            LogBus.warn("请选择文件喵喵喵")
            LogBus.info("  ↑ 先点上方「选择文件」，支持 .sh 与 .ko")
            return
        }
        running = true
        job = scope.launch {
            FeatureRunner.runFile(
                path = pickedPath,
                mode = mode,
                onModeFallback = { m ->
                    notice = "已自动降级为「" + m.label + "」"
                    val fell = m.name
                    scope.launch { prefs.setExecMode(fell) }
                },
            )
            running = false
        }
    }

    /** 终止：先 Ctrl-C 中断前台命令，会话还活着就保留。 */
    fun stop() {
        val s = session
        if (s != null && s.isAlive()) {
            s.interrupt()
            LogBus.warn("  ■ 已发送中断信号")
        } else {
            job?.cancel()
            closeSession()
            LogBus.warn("  ■ 已终止")
        }
        running = false
    }

    if (showProcess) {
        ProcessScreen(onBack = { showProcess = false })
        return
    }

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("交互终端", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Text(
                        if (session?.isAlive() == true) "会话在线 · pid " + session!!.pid else "尚未连接",
                        fontSize = 10.5.sp,
                        color = if (session?.isAlive() == true) pal.success else pal.textSecondary,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = pal.surfaceHi.copy(alpha = 0.6f),
                    modifier = Modifier.size(34.dp),
                    onClick = { LogBus.clear() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Delete, contentDescription = "清屏", tint = pal.textSecondary, modifier = Modifier.size(17.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionDivider("脚本执行")

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                clickable = true,
                onClick = { picker.launch(arrayOf("*/*")) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (pickedName.isBlank()) "选择文件" else pickedName,
                            fontSize = 12.5.sp,
                            fontWeight = if (pickedName.isBlank()) FontWeight.Normal else FontWeight.Medium,
                            color = if (pickedName.isBlank()) pal.textSecondary else pal.textPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Text(
                            if (pickedName.isBlank()) "自动识别二进制 / 脚本 / .ko 模块"
                            else pickedKind.label + " · 已就绪",
                            fontSize = 10.sp,
                            color = when (pickedKind) {
                                ScriptKind.MODULE -> pal.warning
                                ScriptKind.BINARY -> pal.accent
                                else -> pal.textSecondary
                            },
                        )
                    }
                }
            }

            if (pickError != null) {
                Spacer(Modifier.height(4.dp))
                Text(pickError!!, fontSize = 10.5.sp, color = pal.danger)
            }

            Spacer(Modifier.height(9.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExecMode.entries.forEach { m ->
                    val active = m == mode
                    val enabled = !(m == ExecMode.PTY && !ptyOk)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            active -> pal.accent
                            enabled -> pal.surfaceHi.copy(alpha = 0.5f)
                            else -> pal.surfaceHi.copy(alpha = 0.22f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clickable(enabled = enabled) { rememberMode(m) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                m.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    active -> pal.background
                                    enabled -> pal.textSecondary
                                    else -> pal.textSecondary.copy(alpha = 0.4f)
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (running) pal.surfaceHi.copy(alpha = 0.45f) else pal.accent,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clickable(enabled = !running) { runPicked() },
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.PlayArrow, contentDescription = null,
                            tint = if (running) pal.textSecondary.copy(alpha = 0.5f) else pal.background,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "执行",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (running) pal.textSecondary.copy(alpha = 0.5f) else pal.background,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (running || session?.isAlive() == true) pal.danger.copy(alpha = 0.9f) else pal.surfaceHi.copy(alpha = 0.45f),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clickable { stop() },
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Stop, contentDescription = null,
                            tint = if (running || session?.isAlive() == true) Color.Black else pal.textSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "终止",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (running || session?.isAlive() == true) Color.Black else pal.textSecondary.copy(alpha = 0.5f),
                        )
                    }
                }
            }

            if (notice != null) {
                Spacer(Modifier.height(4.dp))
                Text(notice!!, fontSize = 10.5.sp, color = pal.warning)
            }

            Spacer(Modifier.height(9.dp))
            SectionDivider("输出")

            Box(modifier = Modifier.weight(1f)) {
                LogConsole(modifier = Modifier.fillMaxSize(), height = 0.dp)
            }

            Spacer(Modifier.height(9.dp))
            SectionDivider("手动输入")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("输入指令，回车发送…", fontSize = 12.5.sp, color = pal.textSecondary) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 13.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = pal.textPrimary,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = pal.accent,
                        unfocusedBorderColor = pal.textPrimary.copy(alpha = 0.12f),
                        focusedContainerColor = pal.surfaceHi.copy(alpha = 0.4f),
                        unfocusedContainerColor = pal.surfaceHi.copy(alpha = 0.3f),
                        cursorColor = pal.accent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        submit(input)
                        input = ""
                    }),
                )
                Surface(
                    shape = CircleShape,
                    color = pal.accent,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable {
                            submit(input)
                            input = ""
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "发送",
                            tint = pal.background,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(9.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = pal.surfaceHi.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clickable { LogBus.clear() },
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Delete, contentDescription = "清屏", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("清屏", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = pal.textSecondary)
                }
            }

            Spacer(Modifier.height(9.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                clickable = true,
                onClick = { showProcess = true },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("进程检测", fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = pal.textPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("查看 SU 相关进程并终止", fontSize = 10.5.sp, color = pal.textSecondary)
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun SectionDivider(title: String) {
    val pal = LocalGlass.current.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f).height(1.dp).background(pal.textPrimary.copy(alpha = 0.10f)))
        Text(
            title,
            modifier = Modifier.padding(horizontal = 9.dp),
            fontSize = 10.5.sp,
            color = pal.textSecondary.copy(alpha = 0.8f),
            letterSpacing = 0.5.sp,
        )
        Box(modifier = Modifier.weight(1f).height(1.dp).background(pal.textPrimary.copy(alpha = 0.10f)))
    }
}

private fun describe(context: android.content.Context, uri: Uri): Pair<String, Long> {
    var name = uri.lastPathSegment ?: "unknown"
    var size = 0L
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val si = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                if (ni >= 0) name = c.getString(ni) ?: name
                if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
            }
        }
    } catch (_: Exception) {
    }
    return name to size
}

private fun copyToCache(context: android.content.Context, uri: Uri, name: String): String? = try {
    val dir = java.io.File(context.cacheDir, "picked").apply { mkdirs() }
    val dst = java.io.File(dir, name)
    context.contentResolver.openInputStream(uri)?.use { ins ->
        dst.outputStream().use { out -> ins.copyTo(out) }
    }
    dst.absolutePath
} catch (_: Exception) {
    null
}

private fun readableSize(bytes: Long): String = when {
    bytes <= 0L -> "大小未知"
    bytes < 1024 -> bytes.toString() + " B"
    bytes < 1024 * 1024 -> (bytes / 1024).toString() + " KB"
    else -> String.format("%.1f MB", bytes / 1024.0 / 1024.0)
}
