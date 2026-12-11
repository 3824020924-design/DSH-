package com.chengji.rootsuite.core.root

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * ROOT 环境只读探测。全部操作不写系统：读属性、列目录、查文件、跑 id / getenforce。
 */
object RootDetector {

    private const val TIMEOUT_MS = 4000L

    suspend fun detect(): RootStatus = withContext(Dispatchers.IO) {
        val lockProp = readProp("ro.boot.flash.locked")
        val bootLock = when (lockProp) {
            "1" -> BootLock.LOCKED
            "0" -> BootLock.UNLOCKED
            else -> BootLock.UNKNOWN
        }
        val verified = readProp("ro.boot.verifiedbootstate")
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: ""

        val suPath = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su",
            "/su/bin/su", "/debug_ramdisk/su", "/data/adb/ksu/bin/su",
        ).firstOrNull { File(it).exists() } ?: ""

        val kind = detectKind()
        val uid0 = runQuick("id -u")?.trim() == "0"

        RootStatus(
            kind = if (uid0) kind else RootKind.NONE,
            bootLock = bootLock,
            verifiedBoot = when (verified) {
                "green" -> "green 验证正常"
                "orange" -> "orange 已验证已修改"
                "yellow" -> "yellow 自定义密钥"
                "red" -> "red 验证失败"
                else -> verified.ifBlank { "未知" }
            },
            selinux = runQuick("getenforce")?.trim() ?: "未知",
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            kernelVersion = System.getProperty("os.version") ?: readProp("ro.kernel.version"),
            abi = abi,
            suPath = suPath,
            managerPackage = detectManager(),
            isDetected = uid0,
        )
    }

    private fun detectKind(): RootKind = when {
        File("/data/adb/ksu").exists() && File("/data/adb/ksunext").exists() -> RootKind.KSU_NEXT
        File("/data/adb/ksu").exists() -> RootKind.KERNELSU
        File("/data/adb/magisk").exists() -> RootKind.MAGISK
        File("/data/adb/ap").exists() -> RootKind.APATCH
        else -> RootKind.UNKNOWN
    }

    private fun detectManager(): String {
        val candidates = listOf(
            "me.weishu.kernelsu",
            "com.rifsxd.ksunext",
            "com.topjohnwu.magisk",
            "me.bmax.apatch",
        )
        return candidates.firstOrNull { pkg ->
            val out = runQuick("pm path " + pkg)
            out != null && out.contains("package:")
        } ?: ""
    }

    private fun readProp(key: String): String =
        runQuick("getprop " + key)?.trim().orEmpty()

    /** 执行只读命令，超时即放弃，绝不阻塞。 */
    private fun runQuick(cmd: String): String? = try {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val done = p.waitFor(TIMEOUT_MS, TimeUnit.MILLISECONDS)
        if (!done) {
            p.destroyForcibly()
            null
        } else {
            p.inputStream.bufferedReader().readText()
        }
    } catch (e: Exception) {
        null
    }
}
