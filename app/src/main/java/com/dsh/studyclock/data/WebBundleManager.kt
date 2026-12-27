package com.dsh.studyclock.data

import android.content.Context
import android.util.Log
import android.webkit.WebResourceResponse
import com.dsh.studyclock.BuildConfig
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** 热更新检查结果。 */
sealed class BundleUpdateResult {
    data class Updated(val newVersion: Int, val notes: String) : BundleUpdateResult()
    data class UpToDate(val version: Int) : BundleUpdateResult()
    data class Failed(val message: String) : BundleUpdateResult()
}

/** 当前生效的资源包信息。 */
data class BundleStatus(
    val bundleId: String,
    val effectiveVersion: Int,
    val source: String, // "builtin" or "hot"
    val lastCheckAt: Long,
    val lastError: String?,
)

/**
 * 通用离线 WebView Bundle 热更新引擎：
 * - 内置兜底：assets/web/<bundleId>/（离线永不白屏）
 * - 热更包：filesDir/web_bundles/<bundleId>/current/，由 GitHub prerelease（标签 codex-bundle）下发
 * - 安全校验：sha256 digest、zip-slip 路径拦截、解压体积上限、minAppVersion 兼容检查
 * - 故障回滚：JS 必须在启动后调用 markReady(version)；连续 2 次未完成握手或报错即自动回滚并拉黑该版本
 * - 虚拟域拦截：仅响应 https://<bundleId>.local/，阻断全部外网请求并附严格 CSP
 */
object WebBundleManager {

    const val CODEX_ID = "codex"
    const val CODEX_ORIGIN = "https://codex.local"
    const val CODEX_INDEX_URL = "$CODEX_ORIGIN/index.html"
    const val BUILTIN_CODEX_VERSION = 1

    const val AUTO_CHECK_INTERVAL_MS = 2 * 60 * 60 * 1000L
    private const val MAX_UNCOMPRESSED_BYTES = 8L * 1024 * 1024
    private const val MAX_ZIP_BYTES = 4L * 1024 * 1024
    private const val MAX_BOOT_ATTEMPTS = 2
    private const val TAG = "WebBundleManager"
    private const val PREFS = "studyclock_web_bundle"
    private const val GITHUB_REPO = "david0702/studyclock"
    private const val RELEASE_TAG = "codex-bundle"

    private val API_URLS = listOf(
        "https://api.github.com/repos/$GITHUB_REPO/releases/tags/$RELEASE_TAG",
        "https://gh-proxy.com/https://api.github.com/repos/$GITHUB_REPO/releases/tags/$RELEASE_TAG",
    )
    private val MIRRORS = listOf("https://gh-proxy.com/", "https://ghfast.top/")

    @Volatile
    var manifestUrlOverride: String? = null

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun rootDir(context: Context, bundleId: String) =
        File(context.filesDir, "web_bundles/$bundleId")

    private fun currentDir(context: Context, bundleId: String) =
        File(rootDir(context, bundleId), "current")

    private fun previousDir(context: Context, bundleId: String) =
        File(rootDir(context, bundleId), "previous")

    private fun stagingDir(context: Context, bundleId: String) =
        File(rootDir(context, bundleId), "staging")

    private fun builtinVersion(bundleId: String): Int =
        if (bundleId == CODEX_ID) BUILTIN_CODEX_VERSION else 1

    fun status(context: Context, bundleId: String = CODEX_ID): BundleStatus {
        val p = prefs(context)
        val activeVer = p.getInt("${bundleId}_active_ver", 0)
        val hasCurrent = File(currentDir(context, bundleId), "index.html").isFile
        val effectiveHot = activeVer > builtinVersion(bundleId) && hasCurrent
        return BundleStatus(
            bundleId = bundleId,
            effectiveVersion = if (effectiveHot) activeVer else builtinVersion(bundleId),
            source = if (effectiveHot) "hot" else "builtin",
            lastCheckAt = p.getLong("${bundleId}_last_check", 0L),
            lastError = p.getString("${bundleId}_last_error", null)?.takeIf { it.isNotBlank() },
        )
    }

    fun shouldAutoCheck(context: Context, bundleId: String = CODEX_ID): Boolean {
        val last = prefs(context).getLong("${bundleId}_last_check", 0L)
        return System.currentTimeMillis() - last > AUTO_CHECK_INTERVAL_MS
    }

    /** 每次 WebView 开始加载时调用；若热更包连续 2 次未确认启动成功，自动回滚。 */
    fun onBootStart(context: Context, bundleId: String = CODEX_ID): BundleStatus {
        val st = status(context, bundleId)
        if (st.source != "hot") return st
        val p = prefs(context)
        val verified = p.getInt("${bundleId}_verified_ver", 0)
        if (verified == st.effectiveVersion) return st

        val attempts = p.getInt("${bundleId}_boot_attempts", 0) + 1
        if (attempts > MAX_BOOT_ATTEMPTS) {
            Log.w(TAG, "Hot bundle v${st.effectiveVersion} failed boot watchdog; rolling back")
            rollback(context, bundleId, badVersion = st.effectiveVersion, reason = "热更新启动校验超时，已自动回退")
            return status(context, bundleId)
        }
        p.edit().putInt("${bundleId}_boot_attempts", attempts).apply()
        return st
    }

    /** JS 成功渲染后回调确认当前版本健康。 */
    fun markReady(context: Context, bundleId: String = CODEX_ID, version: Int) {
        val st = status(context, bundleId)
        if (st.source == "hot" && version == st.effectiveVersion) {
            prefs(context).edit()
                .putInt("${bundleId}_verified_ver", version)
                .putInt("${bundleId}_boot_attempts", 0)
                .remove("${bundleId}_last_error")
                .apply()
        }
    }

    /** JS 致命报错或渲染进程异常时触发回滚。 */
    fun rollback(
        context: Context,
        bundleId: String = CODEX_ID,
        badVersion: Int? = null,
        reason: String = "已回退至内置版本",
    ) {
        val p = prefs(context)
        val bad = HashSet(p.getStringSet("${bundleId}_bad_vers", emptySet()) ?: emptySet())
        if (badVersion != null && badVersion > builtinVersion(bundleId)) {
            bad.add(badVersion.toString())
        }
        val cur = currentDir(context, bundleId)
        val prev = previousDir(context, bundleId)
        val prevVer = p.getInt("${bundleId}_prev_ver", 0)
        runCatching { cur.deleteRecursively() }

        val restoredPrev = prevVer > builtinVersion(bundleId) &&
            !bad.contains(prevVer.toString()) &&
            File(prev, "index.html").isFile &&
            prev.renameTo(cur)

        val editor = p.edit()
            .putStringSet("${bundleId}_bad_vers", bad)
            .putInt("${bundleId}_boot_attempts", 0)
            .putString("${bundleId}_last_error", reason)
        if (restoredPrev) {
            editor.putInt("${bundleId}_active_ver", prevVer)
                .putInt("${bundleId}_prev_ver", 0)
                .putInt("${bundleId}_verified_ver", prevVer)
        } else {
            runCatching { prev.deleteRecursively() }
            editor.putInt("${bundleId}_active_ver", 0)
                .putInt("${bundleId}_prev_ver", 0)
                .putInt("${bundleId}_verified_ver", 0)
        }
        editor.apply()
    }

    /** 手动重置回内置兜底包（同时清空黑名单，方便重试拉取）。 */
    fun resetToBuiltin(context: Context, bundleId: String = CODEX_ID) {
        runCatching { rootDir(context, bundleId).deleteRecursively() }
        prefs(context).edit()
            .putInt("${bundleId}_active_ver", 0)
            .putInt("${bundleId}_prev_ver", 0)
            .putInt("${bundleId}_verified_ver", 0)
            .putInt("${bundleId}_boot_attempts", 0)
            .remove("${bundleId}_bad_vers")
            .remove("${bundleId}_last_error")
            .apply()
    }

    /** 检查并原子安装新版本热更包（须在后台 IO 线程调用）。 */
    fun checkAndInstall(context: Context, bundleId: String = CODEX_ID): BundleUpdateResult {
        val now = System.currentTimeMillis()
        val current = status(context, bundleId)
        val manifest = runCatching { fetchManifest() }.getOrElse { e ->
            val msg = "热更新检查失败：${e.message ?: e.javaClass.simpleName}".take(120)
            prefs(context).edit()
                .putLong("${bundleId}_last_check", now)
                .putString("${bundleId}_last_error", msg)
                .apply()
            return BundleUpdateResult.Failed(msg)
        }

        val badVers = prefs(context).getStringSet("${bundleId}_bad_vers", emptySet()) ?: emptySet()
        val canApply = BundleMath.shouldApplyUpdate(
            candidateVersion = manifest.bundleVersion,
            currentVersion = current.effectiveVersion,
            minAppVersion = manifest.minAppVersion,
            hostAppVersion = BuildConfig.VERSION_NAME,
            isBadVersion = badVers.contains(manifest.bundleVersion.toString()),
        )
        if (!canApply) {
            prefs(context).edit()
                .putLong("${bundleId}_last_check", now)
                .remove("${bundleId}_last_error")
                .apply()
            return BundleUpdateResult.UpToDate(current.effectiveVersion)
        }

        return runCatching {
            val tmpZip = File(rootDir(context, bundleId), "download-${manifest.bundleVersion}.zip")
            tmpZip.parentFile?.mkdirs()
            downloadZip(manifest, tmpZip)

            if (manifest.sha256.isNullOrBlank()) {
                tmpZip.delete()
                error("缺少 sha256 校验值")
            }
            val actualSha = sha256(tmpZip)
            if (!actualSha.equals(manifest.sha256, ignoreCase = true)) {
                tmpZip.delete()
                error("资源包 sha256 校验不匹配")
            }

            val stage = stagingDir(context, bundleId)
            if (stage.exists()) stage.deleteRecursively()
            stage.mkdirs()
            unzipSafely(tmpZip, stage)
            tmpZip.delete()

            if (!File(stage, "index.html").isFile) {
                stage.deleteRecursively()
                error("资源包缺少 index.html")
            }

            // 原子替换：current -> previous，staging -> current
            val cur = currentDir(context, bundleId)
            val prev = previousDir(context, bundleId)
            if (prev.exists()) prev.deleteRecursively()
            val oldActiveVer = prefs(context).getInt("${bundleId}_active_ver", 0)
            if (cur.exists()) {
                if (!cur.renameTo(prev)) {
                    cur.deleteRecursively()
                }
            }
            if (!stage.renameTo(cur)) {
                error("切换新资源包目录失败")
            }

            prefs(context).edit()
                .putInt("${bundleId}_prev_ver", if (oldActiveVer > 0) oldActiveVer else 0)
                .putInt("${bundleId}_active_ver", manifest.bundleVersion)
                .putInt("${bundleId}_verified_ver", 0)
                .putInt("${bundleId}_boot_attempts", 0)
                .putLong("${bundleId}_last_check", now)
                .remove("${bundleId}_last_error")
                .apply()

            BundleUpdateResult.Updated(manifest.bundleVersion, manifest.notes)
        }.getOrElse { e ->
            Log.w(TAG, "bundle update failed", e)
            val msg = "热更新失败：${e.message ?: e.javaClass.simpleName}".take(120)
            prefs(context).edit()
                .putLong("${bundleId}_last_check", now)
                .putString("${bundleId}_last_error", msg)
                .apply()
            BundleUpdateResult.Failed(msg)
        }
    }

    /** 拦截 https://codex.local/ 请求：只读当前已验证目录或内置 assets，阻断全部外网。 */
    fun interceptCodexRequest(context: Context, urlString: String): WebResourceResponse {
        val parsed = runCatching { URL(urlString) }.getOrNull()
        if (parsed == null || parsed.protocol != "https" || parsed.host != "codex.local") {
            return forbiddenResponse()
        }
        val rawPath = (parsed.path ?: "/").removePrefix("/").ifBlank { "index.html" }
        if (!BundleMath.isSafeEntryPath(rawPath)) {
            return forbiddenResponse()
        }
        val mime = mimeOf(rawPath)
        val headers = mapOf(
            "Cache-Control" to "no-store",
            "X-Content-Type-Options" to "nosniff",
            "Content-Security-Policy" to
                "default-src 'self' $CODEX_ORIGIN; script-src 'self' $CODEX_ORIGIN; style-src 'self' 'unsafe-inline' $CODEX_ORIGIN; img-src 'self' data: $CODEX_ORIGIN; connect-src 'self' $CODEX_ORIGIN; object-src 'none'; base-uri 'none'",
        )

        val st = status(context, CODEX_ID)
        if (st.source == "hot") {
            val base = currentDir(context, CODEX_ID).canonicalFile
            val file = File(base, rawPath).canonicalFile
            if (file.path.startsWith(base.path + File.separator) && file.isFile) {
                return WebResourceResponse(mime, "UTF-8", 200, "OK", headers, FileInputStream(file))
            }
        }
        // 回退读取内置 assets/web/codex/
        return runCatching {
            val stream = context.assets.open("web/codex/$rawPath")
            WebResourceResponse(mime, "UTF-8", 200, "OK", headers, stream)
        }.getOrElse {
            WebResourceResponse(
                "text/plain",
                "UTF-8",
                404,
                "Not Found",
                headers,
                ByteArrayInputStream("Not Found".toByteArray(Charsets.UTF_8)),
            )
        }
    }

    private fun forbiddenResponse(): WebResourceResponse =
        WebResourceResponse(
            "text/plain",
            "UTF-8",
            403,
            "Blocked",
            emptyMap(),
            ByteArrayInputStream("Blocked".toByteArray(Charsets.UTF_8)),
        )

    private fun mimeOf(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js", "mjs" -> "application/javascript"
        "json" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        else -> "application/octet-stream"
    }

    private data class BundleManifest(
        val bundleVersion: Int,
        val minAppVersion: String,
        val notes: String,
        val zipUrl: String,
        val sha256: String?,
        val size: Long,
    )

    private fun fetchManifest(): BundleManifest {
        val override = manifestUrlOverride?.takeIf { it.isNotBlank() }
        if (override != null) {
            return parseDirectManifest(JSONObject(httpGet(override)))
        }
        val errors = ArrayList<String>()
        for (api in API_URLS) {
            val m = runCatching { parseGithubRelease(JSONObject(httpGet(api))) }
                .onFailure { errors += (it.message ?: it.javaClass.simpleName) }
                .getOrNull()
            if (m != null) return m
        }
        error("连不上热更新源：" + errors.joinToString(" / ").take(100))
    }

    private fun parseDirectManifest(json: JSONObject): BundleManifest {
        val ver = json.optInt("bundleVersion", 0)
        val zipUrl = json.optString("zipUrl", "")
        if (ver <= 0 || zipUrl.isBlank()) error("manifest 缺少 bundleVersion 或 zipUrl")
        return BundleManifest(
            bundleVersion = ver,
            minAppVersion = json.optString("minAppVersion", ""),
            notes = json.optString("notes", "").take(300),
            zipUrl = zipUrl,
            sha256 = json.optString("sha256", "").removePrefix("sha256:").takeIf { it.isNotBlank() },
            size = json.optLong("size", 0L),
        )
    }

    private fun parseGithubRelease(json: JSONObject): BundleManifest {
        val assets = json.optJSONArray("assets") ?: error("Release 缺少 assets")
        var zipUrl = ""
        var zipSha: String? = null
        var zipSize = 0L
        var manifestUrl = ""
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name", "")
            when {
                name.equals("codex-bundle.zip", ignoreCase = true) -> {
                    zipUrl = a.optString("browser_download_url", "")
                    zipSha = a.optString("digest", "").removePrefix("sha256:").takeIf { it.isNotBlank() }
                    zipSize = a.optLong("size", 0L)
                }
                name.equals("codex-manifest.json", ignoreCase = true) -> {
                    manifestUrl = a.optString("browser_download_url", "")
                }
            }
        }
        if (zipUrl.isBlank()) error("Release 里没有 codex-bundle.zip")

        var bundleVersion = 0
        var minAppVersion = ""
        var notes = json.optString("body", "").take(300)
        if (manifestUrl.isNotBlank()) {
            val mJson = runCatching { JSONObject(httpGetWithMirrors(manifestUrl)) }.getOrNull()
            if (mJson != null) {
                bundleVersion = mJson.optInt("bundleVersion", 0)
                minAppVersion = mJson.optString("minAppVersion", "")
                if (mJson.optString("notes").isNotBlank()) notes = mJson.optString("notes").take(300)
                if (zipSha.isNullOrBlank()) {
                    zipSha = mJson.optString("sha256", "").removePrefix("sha256:").takeIf { it.isNotBlank() }
                }
            }
        }
        if (bundleVersion <= 0) error("manifest 缺少有效的 bundleVersion")
        return BundleManifest(bundleVersion, minAppVersion, notes, zipUrl, zipSha, zipSize)
    }

    private fun downloadZip(manifest: BundleManifest, target: File) {
        val candidates = ArrayList<String>()
        candidates += manifest.zipUrl
        MIRRORS.forEach { m -> candidates += m + manifest.zipUrl }
        val errors = ArrayList<String>()
        for (url in candidates) {
            if (url == manifest.zipUrl && !hostReachable(url)) {
                errors += "直连不可达"
                continue
            }
            val ok = runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "studyclock-android")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) error("HTTP $code")
                    var read = 0L
                    conn.inputStream.use { input ->
                        target.outputStream().use { out ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                read += n
                                if (read > MAX_ZIP_BYTES) error("资源包体积超限")
                                out.write(buf, 0, n)
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
                true
            }.onFailure {
                errors += (it.message ?: it.javaClass.simpleName)
            }.getOrDefault(false)
            if (ok) return
        }
        error(errors.joinToString(" / ").take(100))
    }

    private fun unzipSafely(zipFile: File, destDir: File) {
        val destCanonical = destDir.canonicalFile
        var total = 0L
        ZipInputStream(FileInputStream(zipFile)).use { zis ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!BundleMath.isSafeEntryPath(entry.name)) {
                    error("非法压缩包路径：${entry.name}")
                }
                val outFile = File(destCanonical, entry.name).canonicalFile
                if (!outFile.path.startsWith(destCanonical.path + File.separator)) {
                    error("检测到路径穿越：${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { out ->
                        while (true) {
                            val n = zis.read(buf)
                            if (n <= 0) break
                            total += n
                            if (total > MAX_UNCOMPRESSED_BYTES) error("解压后体积超限")
                            out.write(buf, 0, n)
                        }
                    }
                }
                zis.closeEntry()
            }
        }
    }

    private fun httpGetWithMirrors(url: String): String {
        val candidates = listOf(url) + MIRRORS.map { it + url }
        var lastErr: Exception? = null
        for (u in candidates) {
            if (u == url && !hostReachable(u)) continue
            try {
                return httpGet(u)
            } catch (e: Exception) {
                lastErr = e
            }
        }
        throw lastErr ?: IllegalStateException("无法获取 $url")
    }

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/vnd.github+json, application/json")
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "studyclock-android")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun hostReachable(url: String, timeoutMs: Int = 2500): Boolean = runCatching {
        val parsed = URL(url)
        val port = if (parsed.port > 0) parsed.port else if (parsed.protocol == "https") 443 else 80
        Socket().use { it.connect(InetSocketAddress(parsed.host, port), timeoutMs) }
        true
    }.getOrDefault(false)

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
