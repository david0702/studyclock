package com.dsh.studyclock.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.dsh.studyclock.BuildConfig
import com.dsh.studyclock.data.BundleStatus
import com.dsh.studyclock.data.CodexCatalog
import com.dsh.studyclock.data.CodexEntryState
import com.dsh.studyclock.data.CodexSnapshot
import com.dsh.studyclock.data.WebBundleManager
import org.json.JSONArray
import org.json.JSONObject

/**
 * 热更新图鉴页容器（原生 WebView + 虚拟域 https://codex.local/ + 安全 JS 桥接）：
 * - 全部图鉴数据仍来自本地 SQLite（经 Kotlin 单向推送）；
 * - 界面资源（HTML/CSS/SVG/JS）支持秒级热更新，且具备 4.5s 启动握手与自动回滚保护。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CodexWebView(
    snapshot: CodexSnapshot?,
    bundleStatus: BundleStatus,
    bundleReloadKey: Int,
    onAcknowledge: (CodexEntryState) -> Unit,
    onTogglePin: (String) -> Unit,
    onRequestHotUpdate: () -> Unit,
    onBundleRolledBack: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val latestSnapshot by rememberUpdatedState(snapshot)
    val latestDark by rememberUpdatedState(isDark)
    val latestBundleStatus by rememberUpdatedState(bundleStatus)
    val latestAck by rememberUpdatedState(onAcknowledge)
    val latestPin by rememberUpdatedState(onTogglePin)
    val latestUpdate by rememberUpdatedState(onRequestHotUpdate)
    val latestRollback by rememberUpdatedState(onBundleRolledBack)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var activeBootVersion by remember { mutableStateOf(bundleStatus.effectiveVersion) }
    var readyConfirmed by remember { mutableStateOf(false) }

    fun buildStateJson(): String {
        val snap = latestSnapshot
        val st = latestBundleStatus
        val root = JSONObject()
        root.put("isDark", latestDark)
        root.put("bundleVersion", st.effectiveVersion)
        root.put("bundleSource", st.source)
        root.put("appVersion", BuildConfig.VERSION_NAME)
        root.put("lastError", st.lastError ?: "")
        if (snap == null) {
            root.put("ready", false)
            return root.toString()
        }
        root.put("ready", true)
        root.put("totalCollected", snap.totalCollected)
        root.put("totalTrimmed", snap.totalTrimmed)
        root.put("totalCount", snap.totalCount)
        root.put("pendingCount", snap.pendingCount)
        root.put("pinnedId", snap.pinnedEntry?.def?.id ?: "")

        val setsArr = JSONArray()
        snap.sets.forEach { setSummary ->
            setsArr.put(JSONObject().apply {
                put("key", setSummary.set.name)
                put("code", setSummary.set.code)
                put("title", setSummary.set.title)
                put("collectedCount", setSummary.collectedCount)
                put("trimmedCount", setSummary.trimmedCount)
                put("totalCount", setSummary.entries.size)
                put("allCollected", setSummary.allCollected)
                put("allTrimmed", setSummary.allTrimmed)
            })
        }
        root.put("sets", setsArr)

        val entriesArr = JSONArray()
        snap.entries.forEach { e ->
            val recDateText = if (e.recordDateMs > 0L) Fmt.date(e.recordDateMs) else ""
            entriesArr.put(JSONObject().apply {
                put("id", e.def.id)
                put("number", e.def.number)
                put("name", e.def.name)
                put("setKey", e.def.set.name)
                put("setTitle", e.def.set.title)
                put("tier", e.def.tier.code)
                put("tierLabel", e.def.tier.label)
                put("hidden", e.def.hidden)
                put("seenTarget", e.def.seenTarget)
                put("collectTarget", e.def.collectTarget)
                put("trimTarget", e.def.trimTarget)
                put("unit", e.def.unit)
                put("clue", e.def.clue)
                put("seenNote", e.def.seenNote)
                put("fullNote", e.def.fullNote)
                put("trimNote", e.def.trimNote)
                put("current", e.current)
                put("liveStage", e.liveStage.rank)
                put("displayStage", e.displayStage.rank)
                put("stageLabel", e.displayStage.label)
                put("hasPendingReveal", e.hasPendingReveal)
                put("progress", e.progressFraction.toDouble())
                put("bestMetric", e.bestMetric)
                put("firstDateText", recDateText)
                put("pinned", e.record.pinned)
            })
        }
        root.put("entries", entriesArr)
        return root.toString()
    }

    fun pushState(wv: WebView?) {
        wv ?: return
        val jsonLiteral = JSONObject.quote(buildStateJson())
        wv.evaluateJavascript("window.__codexReceiveState && window.__codexReceiveState($jsonLiteral);", null)
    }

    // 数据或主题或包状态变化时同步推给 WebView
    LaunchedEffect(snapshot, isDark, bundleStatus) {
        pushState(webViewRef)
    }

    // 热更版本切换时重新加载虚拟入口
    LaunchedEffect(bundleReloadKey) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (bundleReloadKey > 0) {
            readyConfirmed = false
            val st = WebBundleManager.onBootStart(context)
            activeBootVersion = st.effectiveVersion
            wv.loadUrl(WebBundleManager.CODEX_INDEX_URL)
        }
    }

    // 启动看门狗：热更包 4.5s 内未调用 markReady() 则自动回滚到稳定版
    LaunchedEffect(activeBootVersion, bundleReloadKey) {
        val st = WebBundleManager.status(context)
        if (st.source == "hot" && !readyConfirmed) {
            kotlinx.coroutines.delay(4500L)
            if (!readyConfirmed) {
                Log.w("CodexWebView", "Hot bundle v${st.effectiveVersion} boot timeout -> rollback")
                WebBundleManager.rollback(
                    context,
                    badVersion = st.effectiveVersion,
                    reason = "新版图鉴启动超时，已自动回退",
                )
                latestRollback()
                webViewRef?.loadUrl(WebBundleManager.CODEX_INDEX_URL)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                wv.removeJavascriptInterface("StudyClockBridge")
                wv.stopLoading()
                wv.destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val bootStatus = WebBundleManager.onBootStart(ctx)
            activeBootVersion = bootStatus.effectiveVersion

            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                overScrollMode = WebView.OVER_SCROLL_NEVER
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    databaseEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    setSupportZoom(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    textZoom = 100
                }

                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun getStateJson(): String = buildStateJson()

                        @JavascriptInterface
                        fun acknowledge(entryId: String) {
                            if (CodexCatalog.byId(entryId) == null) return
                            mainHandler.post {
                                val entry = latestSnapshot?.entries?.firstOrNull { it.def.id == entryId }
                                if (entry != null && entry.hasPendingReveal) {
                                    latestAck(entry)
                                }
                            }
                        }

                        @JavascriptInterface
                        fun togglePin(entryId: String) {
                            if (CodexCatalog.byId(entryId) == null) return
                            mainHandler.post { latestPin(entryId) }
                        }

                        @JavascriptInterface
                        fun haptic(kind: String) {
                            mainHandler.post {
                                val code = when (kind) {
                                    "reveal" -> HapticFeedbackConstants.LONG_PRESS
                                    "confirm" -> HapticFeedbackConstants.CONTEXT_CLICK
                                    else -> HapticFeedbackConstants.CLOCK_TICK
                                }
                                performHapticFeedback(code)
                            }
                        }

                        @JavascriptInterface
                        fun markReady(version: Int) {
                            mainHandler.post {
                                readyConfirmed = true
                                WebBundleManager.markReady(ctx, version = version)
                            }
                        }

                        @JavascriptInterface
                        fun reportError(msg: String) {
                            Log.w("CodexWebView", "JS error: $msg")
                            mainHandler.post {
                                val st = WebBundleManager.status(ctx)
                                if (st.source == "hot" && !readyConfirmed) {
                                    WebBundleManager.rollback(
                                        ctx,
                                        badVersion = st.effectiveVersion,
                                        reason = "新版图鉴脚本异常，已自动回退",
                                    )
                                    latestRollback()
                                    loadUrl(WebBundleManager.CODEX_INDEX_URL)
                                }
                            }
                        }

                        @JavascriptInterface
                        fun requestHotUpdate() {
                            mainHandler.post { latestUpdate() }
                        }
                    },
                    "StudyClockBridge",
                )

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                        if (msg.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                            Log.w("CodexWebView", "console error: ${msg.message()} @${msg.lineNumber()}")
                        }
                        return true
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse = WebBundleManager.interceptCodexRequest(ctx, request.url.toString())

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        // 只允许留在虚拟本地域
                        return !(request.url.scheme == "https" && request.url.host == "codex.local")
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        pushState(view)
                    }

                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        error: WebResourceError,
                    ) {
                        if (request.isForMainFrame) {
                            Log.w("CodexWebView", "load error: ${error.description}")
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: RenderProcessGoneDetail,
                    ): Boolean {
                        val st = WebBundleManager.status(ctx)
                        if (st.source == "hot") {
                            WebBundleManager.rollback(
                                ctx,
                                badVersion = st.effectiveVersion,
                                reason = "渲染进程异常，已自动回退",
                            )
                            latestRollback()
                        }
                        return true
                    }
                }

                loadUrl(WebBundleManager.CODEX_INDEX_URL)
                webViewRef = this
            }
        },
        update = { wv ->
            webViewRef = wv
        },
    )
}
