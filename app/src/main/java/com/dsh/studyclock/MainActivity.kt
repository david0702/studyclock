package com.dsh.studyclock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dsh.studyclock.data.AppSettings
import com.dsh.studyclock.data.CodexRepo
import com.dsh.studyclock.data.HabitRepo
import com.dsh.studyclock.data.SegmentRepo
import com.dsh.studyclock.data.StudyDb
import com.dsh.studyclock.ui.StudyClockTheme
import com.dsh.studyclock.ui.StudyRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = StudyDb(applicationContext)
        val repo = SegmentRepo(db)
        val habits = HabitRepo(db)
        val codex = CodexRepo(db)
        val settings = AppSettings(applicationContext)

        val debug = BuildConfig.DEBUG
        val startTab = if (debug) intent.getIntExtra("tab", -1) else -1
        val openSettings = debug && intent.getBooleanExtra("show_settings", false)
        val checkUpdate = debug && intent.getBooleanExtra("check_update", false)
        val triggerCheckIn = debug && intent.getBooleanExtra("trigger_checkin", false)
        val updateUrl = if (debug) intent.getStringExtra("update_url") else null
        val codexBundleUrl = if (debug) intent.getStringExtra("codex_bundle_url") else null
        val checkCodexUpdate = debug && intent.getBooleanExtra("check_codex_update", false)

        setContent {
            StudyClockTheme {
                StudyRoot(
                    repo = repo,
                    habits = habits,
                    codex = codex,
                    settings = settings,
                    initialTab = startTab,
                    openSettingsOnStart = openSettings,
                    checkUpdateOnStart = checkUpdate,
                    debugUpdateUrl = updateUrl,
                    debugCodexBundleUrl = codexBundleUrl,
                    debugCheckCodexUpdate = checkCodexUpdate,
                    debugTriggerCheckIn = triggerCheckIn,
                )
            }
        }
    }
}
