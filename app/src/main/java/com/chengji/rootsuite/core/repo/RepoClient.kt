package com.chengji.rootsuite.core.repo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 一条仓库条目。 */
data class RepoEntry(
    val id: String,
    val name: String,
    val author: String,
    val summary: String,
    val stars: Int,
    val source: String,
    val zipUrl: String?,
    val pageUrl: String,
    val version: String,
    val kind: RepoKind,
)

/** 条目类别，决定筛选按钮。 */
enum class RepoKind(val label: String) {
    KSU("KernelSU"),
    MAGISK("Magisk"),
    LSPOSED("LSPosed"),
}

/**
 * 仓库数据层。
 *
 * 只拉取，不上报。
 *
 * 两种源：
 *   1. 索引 JSON —— 结构规范，但社区索引站换了好几轮，实测 kernelsu.org
 *      的 modules.json 和 Magisk-Modules-Repo 都已 404。所以它只作可选的自定义源。
 *   2. GitHub 搜索 —— 用 topic 标签检索仓库，按 star 排序。不依赖任何第三方
 *      维护者，项目自己更新就自动跟上，是默认主源。
 *
 * 下载一律落到用户指定的目录，且**不自动安装**。模块 zip 里是可以开机执行的
 * 任意脚本，这台机器 BL 锁着，装错起不来基本没法救。
 */
object RepoClient {

    private const val UA = "YXRootManager/1.0"

    /** 单次请求超时，毫秒。 */
    private const val TIMEOUT = 15000

    /** GitHub 未认证每小时 60 次，这里只发 3 个请求，够用。 */
    suspend fun searchGithub(kind: RepoKind): List<RepoEntry> = withContext(Dispatchers.IO) {
      try {
        val topic = when (kind) {
            RepoKind.KSU -> "kernelsu-module"
            RepoKind.MAGISK -> "magisk-module"
            RepoKind.LSPOSED -> "lsposed"
        }
        val q = URLEncoder.encode("topic:" + topic, "UTF-8")
        val url = "https://api.github.com/search/repositories?q=" + q +
            "&sort=stars&order=desc&per_page=40"
        val body = httpGet(url) ?: return@withContext emptyList()
        val arr = JSONObject(body).getJSONArray("items")
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val full = o.optString("full_name")
            if (full.isBlank()) return@mapNotNull null
            RepoEntry(
                id = full,
                name = o.optString("name"),
                author = o.optJSONObject("owner")?.optString("login").orEmpty(),
                summary = o.optString("description").orEmpty(),
                stars = o.optInt("stargazers_count"),
                source = "GitHub",
                zipUrl = null,
                pageUrl = o.optString("html_url"),
                version = o.optString("default_branch", "main"),
                kind = kind,
            )
        }
      } catch (t: Throwable) {
        emptyList()
      }
    }

    /**
     * 解析仓库的 zip 直链。
     *
     * GitHub 搜索结果只有仓库信息，没有附件地址。这里查最新 release，
     * 优先取 .zip 资产；没有 release 就退回源码 zipball —— 后者虽然也能装，
     * 但通常缺 META-INF，只作兜底并会在界面上提示。
     */
    suspend fun resolveZip(fullName: String): String? = withContext(Dispatchers.IO) {
        val release = httpGet("https://api.github.com/repos/" + fullName + "/releases/latest")
        if (release != null) {
            try {
                val assets = JSONObject(release).optJSONArray("assets")
                if (assets != null) {
                    var best: String? = null
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val n = a.optString("name")
                        val u = a.optString("browser_download_url")
                        if (n.endsWith(".zip", true) && u.isNotBlank()) {
                            // 优先名字里带模块关键词的，否则取第一个 zip
                            if (best == null) best = u
                            val low = n.lowercase()
                            if (low.contains("module") || low.contains("magisk") || low.contains("ksu")) {
                                best = u
                                break
                            }
                        }
                    }
                    if (best != null) return@withContext best
                }
            } catch (t: Throwable) {
            }
        }
        // 兜底：源码 zipball
        try {
            val info = httpGet("https://api.github.com/repos/" + fullName) ?: return@withContext null
            JSONObject(info).optString("default_branch").ifBlank { "main" }.let { br ->
                "https://github.com/" + fullName + "/archive/refs/heads/" + br + ".zip"
            }
        } catch (t: Throwable) {
            null
        }
    }

    /** 自定义索引 JSON。结构不规范的条目直接跳过，不让一条坏数据毁掉整页。 */
    suspend fun loadIndex(url: String): List<RepoEntry> = withContext(Dispatchers.IO) {
      try {
        val body = httpGet(url) ?: return@withContext emptyList()
        val root = JSONObject(body)
        val arr = root.optJSONArray("modules") ?: return@withContext emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("name")
            val zip = o.optString("zipUrl")
            if (name.isBlank()) return@mapNotNull null
            RepoEntry(
                id = o.optString("id", name),
                name = name,
                author = o.optString("author").orEmpty(),
                summary = o.optString("description").orEmpty(),
                stars = 0,
                source = "索引",
                zipUrl = zip.ifBlank { null },
                pageUrl = o.optString("homepage", url),
                version = o.optString("version").orEmpty(),
                kind = RepoKind.MAGISK,
            )
        }
      } catch (t: Throwable) {
        emptyList()
      }
    }

    /**
     * 下载到指定目录。
     *
     * @return 落地文件；失败返回 null。已存在同名文件时加序号，不覆盖。
     */
    suspend fun download(url: String, dir: String, fileName: String): File? = withContext(Dispatchers.IO) {
        try {
            val folder = File(dir)
            if (!folder.exists()) folder.mkdirs()
            if (!folder.isDirectory || !folder.canWrite()) return@withContext null

            var target = File(folder, fileName)
            var n = 1
            while (target.exists() && n < 100) {
                val base = fileName.substringBeforeLast('.', fileName)
                val ext = fileName.substringAfterLast('.', "")
                target = File(folder, if (ext.isBlank()) base + "(" + n + ")" else base + "(" + n + ")." + ext)
                n++
            }

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = TIMEOUT
                readTimeout = 30000
                setRequestProperty("User-Agent", UA)
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.use { ins -> target.outputStream().use { out -> ins.copyTo(out) } }
            } finally {
                conn.disconnect()
            }
            if (target.length() > 0) target else null
        } catch (t: Throwable) {
            null
        }
    }

    private fun httpGet(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = TIMEOUT
                readTimeout = TIMEOUT
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { ins ->
                val buf = ByteArrayOutputStream()
                val tmp = ByteArray(8192)
                while (true) {
                    val n = ins.read(tmp)
                    if (n <= 0) break
                    buf.write(tmp, 0, n)
                    if (buf.size() > 4 * 1024 * 1024) return null
                }
                buf.toString("UTF-8")
            }
        } catch (t: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
