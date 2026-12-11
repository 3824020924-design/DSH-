package com.chengji.rootsuite.core.prefs

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * 把用户选中的背景图复制到应用私有目录。
 * 直接存 content:// 在重启或原图被删后会失效，复制一份最稳。
 * 返回新文件的绝对路径，失败返回 null。
 */
fun copyBgImage(context: Context, uri: Uri): String? = try {
    val dir = File(context.filesDir, "bg").apply { mkdirs() }
    // 每次只保留一张，先清旧的
    dir.listFiles()?.forEach { it.delete() }
    val dest = File(dir, "custom_bg.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    }
    if (dest.exists() && dest.length() > 0) dest.absolutePath else null
} catch (e: Exception) {
    null
}
