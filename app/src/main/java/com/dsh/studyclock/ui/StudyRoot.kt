package com.dsh.studyclock.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.dsh.studyclock.BuildConfig
import com.dsh.studyclock.TimerService
import com.dsh.studyclock.data.AppSettings
import com.dsh.studyclock.data.AutoBackup
import com.dsh.studyclock.data.BundleUpdateResult
import com.dsh.studyclock.data.CodexRepo
import com.dsh.studyclock.data.CsvExporter
import com.dsh.studyclock.data.HabitRepo
import com.dsh.studyclock.data.SegmentRepo
import com.dsh.studyclock.data.ServerSync
import com.dsh.studyclock.data.UpdateChecker
import com.dsh.studyclock.data.UpdateInfo
import com.dsh.studyclock.data.UpdateState
import com.dsh.studyclock.data.WebBundleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudyRoot(
    repo: SegmentRepo,
    habits: HabitRepo,
    codex: CodexRepo,
    settings: AppSettings,
    initialTab: Int = -1,
    openSettingsOnStart: Boolean = false,
    checkUpdateOnStart: Boolean = false,
    debugUpdateUrl: String? = null,
    debugCodexBundleUrl: String? = null,
    debugCheckCodexUpdate: Boolean = false,
    debugTriggerCheckIn: Boolean = false,
) {
    val state = remember { AppState(repo, habits, codex, settings).also { it.refresh() } }
    var tab by rememberSaveable { mutableIntStateOf(if (initialTab in 0..3) initialTab else 0) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ---- 图鉴 WebView 资源包热更新 ----
    var codexBundleStatus by remember { mutableStateOf(WebBundleManager.status(context)) }
    var codexUpdating by remember { mutableStateOf(false) }
    var codexReloadKey by remember { mutableIntStateOf(0) }

    val checkCodexHotUpdate: (Boolean) -> Unit = { showToast ->
        if (!codexUpdating) {
            scope.launch {
                codexUpdating = true
                val result = withContext(Dispatchers.IO) { WebBundleManager.checkAndInstall(context) }
                codexBundleStatus = WebBundleManager.status(context)
                codexUpdating = false
                when (result) {
                    is BundleUpdateResult.Updated -> {
                        codexReloadKey++
                        Toast.makeText(
                            context,
                            "图鉴已热更新至 v${result.newVersion}（免重装）",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    is BundleUpdateResult.UpToDate -> {
                        if (showToast) {
                            Toast.makeText(context, "图鉴资源已是最新 v${result.version}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    is BundleUpdateResult.Failed -> {
                        if (showToast) {
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    // ---- APK 应用内更新 ----
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    var updateDialogFor by remember { mutableStateOf<UpdateInfo?>(null) }

    val startInstall: (UpdateInfo) -> Unit = { info ->
        scope.launch {
            updateState = UpdateState.Downloading(0)
            val result = withContext(Dispatchers.IO) {
                UpdateChecker.download(context, info) { st -> updateState = st }
            }
            updateState = result
            if (result is UpdateState.ReadyToInstall) {
                if (!UpdateChecker.install(context, result.apk)) {
                    updateState = UpdateState.Failed("无法拉起系统安装器")
                }
            }
        }
    }

    val checkUpdateNow: () -> Unit = {
        scope.launch {
            updateState = UpdateState.Checking
            val result = withContext(Dispatchers.IO) { UpdateChecker.check() }
            updateState = result
            settings.lastUpdateCheckAt = System.currentTimeMillis()
            if (result is UpdateState.Available) updateDialogFor = result.info
        }
    }

    LaunchedEffect(Unit) {
        if (!debugCodexBundleUrl.isNullOrBlank()) {
            WebBundleManager.manifestUrlOverride = debugCodexBundleUrl
        }
        if (debugCheckCodexUpdate) {
            checkCodexHotUpdate(true)
        } else if (WebBundleManager.shouldAutoCheck(context)) {
            checkCodexHotUpdate(false)
        }
    }

    LaunchedEffect(Unit) {
        val due = System.currentTimeMillis() - settings.lastUpdateCheckAt >
            AppSettings.UPDATE_CHECK_INTERVAL_MS
        if (due) {
            val result = withContext(Dispatchers.IO) { UpdateChecker.check() }
            updateState = result
            settings.lastUpdateCheckAt = System.currentTimeMillis()
            if (result is UpdateState.Available) updateDialogFor = result.info
        }
    }

    LaunchedEffect(Unit) {
        if (!debugUpdateUrl.isNullOrBlank()) UpdateChecker.urlOverride = debugUpdateUrl
        if (openSettingsOnStart) showSettings = true
        if (checkUpdateOnStart) checkUpdateNow()
        if (debugTriggerCheckIn && state.running != null) {
            TimerService.triggerCheckInNow(context)
        }
    }

    var backupTick by remember { mutableIntStateOf(0) }
    val pickBackupFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            AutoBackup.setFolder(context, uri)
            val dayMathRef = state.dayMath
            scope.launch {
                withContext(Dispatchers.IO) { AutoBackup.saveNow(context, repo, dayMathRef, codex) }
                backupTick++
            }
        }
    }

    LaunchedEffect(Unit) { state.refresh() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            state.tick()
        }
    }

    LaunchedEffect(state.version, context) {
        if (state.version > 0 && AutoBackup.isConfigured(context)) {
            delay(1500L)
            val dayMathRef = state.dayMath
            withContext(Dispatchers.IO) { AutoBackup.saveNow(context, repo, dayMathRef, codex) }
            backupTick++
        }
    }

    var syncTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.version, context) {
        if (state.version > 0 && ServerSync.isEnabled(context)) {
            delay(2000L)
            val dayMathRef = state.dayMath
            withContext(Dispatchers.IO) { ServerSync.upload(context, repo, dayMathRef) }
            syncTick++
        }
    }

    LaunchedEffect(
        state.running?.id,
        state.running?.confirmCount,
        state.checkInIntervalMin,
        state.unconfirmedAlertMin,
        state.checkInAlertVibrate,
    ) {
        if (state.running != null) TimerService.start(context) else TimerService.stop(context)
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                state.refresh()
                val needsReview = intent?.getBooleanExtra(TimerService.EXTRA_NEEDS_REVIEW, false) == true
                val pausedId = intent?.getLongExtra(TimerService.EXTRA_PAUSED_ID, -1L) ?: -1L
                if (needsReview && pausedId > 0L) {
                    state.openReviewFor(pausedId)
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(TimerService.ACTION_TIMER_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val hasPendingCodex = (state.codexSnapshot?.pendingCount ?: 0) > 0

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    label = { Text("计时") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                    label = { Text("周历") },
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
                    label = { Text("清单") },
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = {
                        Box(
                            modifier = Modifier.semantics {
                                if (hasPendingCodex) contentDescription = "图鉴有新条目待登记"
                            }
                        ) {
                            CodexNavGlyph(size = 22.dp, tint = LocalContentColor.current)
                            if (hasPendingCodex) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-2).dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(CodexColors.noticeDot())
                                )
                            }
                        }
                    },
                    label = { Text("图鉴") },
                )
            }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            when (tab) {
                0 -> ClockPage(
                    state = state,
                    onOpenSettings = { showSettings = true },
                    onEditSegment = { editingId = it },
                )

                1 -> WeekPage(
                    state = state,
                    onEditSegment = { editingId = it },
                )

                2 -> HabitPage(
                    repo = habits,
                    dayMath = state.dayMath,
                    now = state.now,
                    onDataChanged = { state.refresh() },
                )

                else -> CodexWebView(
                    snapshot = state.codexSnapshot,
                    bundleStatus = codexBundleStatus,
                    bundleReloadKey = codexReloadKey,
                    onAcknowledge = { state.acknowledgeCodex(it) },
                    onTogglePin = { state.togglePinCodex(it) },
                    onRequestHotUpdate = { checkCodexHotUpdate(true) },
                    onBundleRolledBack = {
                        codexBundleStatus = WebBundleManager.status(context)
                        Toast.makeText(context, "检测到异常，已自动回退内置图鉴", Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
    }

    val editingSegment = remember(editingId, state.version) {
        editingId?.let { state.segment(it) }
    }
    if (editingSegment != null) {
        val knownCategories = remember(state.version) { state.recentCategories() }
        SegmentEditSheet(
            segment = editingSegment,
            now = state.now,
            dayMath = state.dayMath,
            knownCategories = knownCategories,
            hasOverlap = { s, e -> state.hasOverlap(editingSegment.id, s, e) },
            onDismiss = { editingId = null },
            onSave = { category, note, startMs, endMs, timeChanged ->
                state.saveSegmentEdit(editingSegment.id, category, note, startMs, endMs, timeChanged)
                editingId = null
            },
            onDelete = {
                state.delete(editingSegment.id)
                editingId = null
            },
        )
    } else if (editingId != null) {
        LaunchedEffect(editingId) { editingId = null }
    }

    state.reviewingSegment?.let { seg ->
        ReviewSegmentDialog(
            segment = seg,
            now = state.now,
            onTrimTo = { targetEnd -> state.resolveReviewTrim(seg, targetEnd) },
            onKeepAll = { state.resolveReviewKeep(seg) },
            onEditManual = {
                state.reviewingSegment = null
                editingId = seg.id
            },
            onDelete = { state.resolveReviewDelete(seg) },
            onDismiss = { state.reviewingSegment = null },
        )
    }

    if (showSettings) {
        val backupFolder = remember(backupTick, state.version) { AutoBackup.folderName(context) }
        val backupLast = remember(backupTick, state.version) { AutoBackup.lastSavedAt(context) }
        val syncEnabled = remember(syncTick) { ServerSync.isEnabled(context) }
        val syncLastOk = remember(syncTick) { ServerSync.lastOkAt(context) }
        val syncLastError = remember(syncTick) { ServerSync.lastError(context) }
        SettingsSheet(
            rolloverHour = state.rolloverHour,
            checkInIntervalMin = state.checkInIntervalMin,
            unconfirmedAlertMin = state.unconfirmedAlertMin,
            checkInAlertVibrate = state.checkInAlertVibrate,
            appVersion = BuildConfig.VERSION_NAME,
            updateState = updateState,
            codexBundleStatus = codexBundleStatus,
            codexUpdating = codexUpdating,
            syncConfigured = ServerSync.isConfigured(context),
            syncEnabled = syncEnabled,
            syncEndpoint = ServerSync.endpoint(context),
            syncLastOk = syncLastOk,
            syncLastError = syncLastError,
            backupFolder = backupFolder,
            backupLastSaved = backupLast,
            onRolloverChange = { state.setRollover(it) },
            onCheckInIntervalChange = { state.setCheckInInterval(it) },
            onUnconfirmedAlertChange = { state.setUnconfirmedAlert(it) },
            onCheckInVibrateChange = { state.setCheckInVibrate(it) },
            onToggleSync = {
                ServerSync.setEnabled(context, it)
                syncTick++
                if (it) {
                    val dayMathRef = state.dayMath
                    scope.launch {
                        withContext(Dispatchers.IO) { ServerSync.upload(context, repo, dayMathRef) }
                        syncTick++
                    }
                }
            },
            onUploadNow = {
                val dayMathRef = state.dayMath
                scope.launch {
                    withContext(Dispatchers.IO) { ServerSync.upload(context, repo, dayMathRef) }
                    syncTick++
                }
            },
            onExport = {
                val uri = CsvExporter.export(context, repo, state.dayMath)
                if (uri != null) {
                    runCatching { context.startActivity(CsvExporter.shareIntent(uri)) }
                }
                showSettings = false
            },
            onPickBackupFolder = { pickBackupFolder.launch(null) },
            onBackupNow = {
                val dayMathRef = state.dayMath
                scope.launch {
                    withContext(Dispatchers.IO) { AutoBackup.saveNow(context, repo, dayMathRef, codex) }
                    backupTick++
                }
            },
            onClearBackupFolder = {
                AutoBackup.clearFolder(context)
                backupTick++
            },
            onCheckUpdate = checkUpdateNow,
            onUpdateAction = {
                when (val s = updateState) {
                    is UpdateState.Available -> startInstall(s.info)
                    is UpdateState.ReadyToInstall -> UpdateChecker.install(context, s.apk)
                    else -> checkUpdateNow()
                }
            },
            onCheckCodexUpdate = { checkCodexHotUpdate(true) },
            onResetCodexBundle = {
                WebBundleManager.resetToBuiltin(context)
                codexBundleStatus = WebBundleManager.status(context)
                codexReloadKey++
                Toast.makeText(context, "已回退至内置图鉴底包", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSettings = false },
        )
    }

    updateDialogFor?.let { info ->
        AlertDialog(
            onDismissRequest = { updateDialogFor = null },
            title = { Text("发现新版本 v${info.versionName}") },
            text = { Text(info.notes.ifBlank { "包含一些修复与改进。" }) },
            confirmButton = {
                TextButton(
                    onClick = {
                        updateDialogFor = null
                        startInstall(info)
                    }
                ) { Text("下载并安装") }
            },
            dismissButton = {
                TextButton(onClick = { updateDialogFor = null }) { Text("以后再说") }
            },
        )
    }
}
