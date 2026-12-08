package com.cadence.app.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.cadence.app.data.AppSettings
import com.cadence.app.data.PreferencesRepository
import com.cadence.app.ui.InterventionActivity
import com.cadence.app.util.AppCatalogHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppInterceptorService : AccessibilityService() {

    companion object {
        @Volatile
        private var instance: AppInterceptorService? = null

        fun isServiceRunning(): Boolean = instance != null

        fun notifySessionGranted(targetPackage: String) {
            instance?.onSessionGranted(targetPackage)
        }

        fun navigateHome(context: Context) {
            val performed = instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false
            if (!performed) {
                runCatching {
                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(homeIntent)
                }
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var latestSettings: AppSettings? = null

    @Volatile
    private var currentForegroundPkg: String? = null

    private var timerWatcherJob: Job? = null
    private var cachedKeyboardPackages: Set<String> = emptySet()
    private var lastKeyboardRefreshMillis: Long = 0L

    private val ignoredTransientPackages = setOf(
        "com.android.systemui",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.samsung.android.permissioncontroller",
        "com.miui.securitycenter",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "android"
    )

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    currentForegroundPkg = null
                    timerWatcherJob?.cancel()
                    SessionManager.onScreenTurnedOff()
                }
                Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED -> {
                    PreferencesRepository.getInstance(applicationContext).refreshCurrentDate()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        refreshKeyboardPackages()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val repository = PreferencesRepository.getInstance(applicationContext)
        serviceScope.launch {
            repository.settingsFlow.collectLatest { settings ->
                latestSettings = settings
                if (!settings.isMasterEnabled) {
                    timerWatcherJob?.cancel()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        if (pkg == packageName) return
        if (pkg in ignoredTransientPackages) return
        if (isKeyboardPackage(pkg)) return

        if (pkg in AppCatalogHelper.PROTECTED_SYSTEM_PACKAGES) {
            currentForegroundPkg = pkg
            timerWatcherJob?.cancel()
            return
        }

        val currentSettings = latestSettings
        if (currentSettings != null) {
            handleForegroundPackage(pkg, currentSettings)
        } else {
            val repository = PreferencesRepository.getInstance(applicationContext)
            serviceScope.launch {
                val loaded = repository.getSettingsSnapshot()
                latestSettings = loaded
                handleForegroundPackage(pkg, loaded)
            }
        }
    }

    private fun handleForegroundPackage(pkg: String, settings: AppSettings) {
        currentForegroundPkg = pkg
        val (shouldIntercept, isTimeUp) = SessionManager.evaluateForegroundPackage(pkg, settings)

        if (shouldIntercept) {
            timerWatcherJob?.cancel()
            launchIntervention(pkg, isTimeUp)
        } else if (SessionManager.hasActiveTimedSession(pkg)) {
            startTimedSessionWatcher(pkg)
        } else {
            timerWatcherJob?.cancel()
        }
    }

    private fun onSessionGranted(targetPackage: String) {
        currentForegroundPkg = targetPackage
        if (SessionManager.hasActiveTimedSession(targetPackage)) {
            startTimedSessionWatcher(targetPackage)
        } else {
            timerWatcherJob?.cancel()
        }
    }

    private fun startTimedSessionWatcher(targetPackage: String) {
        timerWatcherJob?.cancel()
        timerWatcherJob = serviceScope.launch {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            while (isActive && currentForegroundPkg == targetPackage) {
                delay(1_000L)
                if (powerManager?.isInteractive == false) break
                if (currentForegroundPkg != targetPackage) break

                val settings = latestSettings ?: continue
                val (shouldIntercept, isTimeUp) = SessionManager.evaluateForegroundPackage(
                    packageName = targetPackage,
                    settings = settings
                )
                if (shouldIntercept) {
                    launchIntervention(targetPackage, isTimeUp)
                    break
                }
                if (!SessionManager.hasActiveTimedSession(targetPackage)) {
                    break
                }
            }
        }
    }

    private fun launchIntervention(targetPackage: String, isTimeUp: Boolean) {
        SessionManager.markInterventionLaunching(targetPackage)
        PreferencesRepository.getInstance(applicationContext).recordAttemptAsync(targetPackage)

        val intent = Intent(this, InterventionActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
            putExtra(InterventionActivity.EXTRA_TARGET_PACKAGE, targetPackage)
            putExtra(InterventionActivity.EXTRA_IS_TIME_UP, isTimeUp)
            putExtra(InterventionActivity.EXTRA_IS_PREVIEW, false)
        }
        runCatching { startActivity(intent) }
    }

    private fun isKeyboardPackage(pkg: String): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastKeyboardRefreshMillis > 60_000L) {
            refreshKeyboardPackages()
        }
        return pkg in cachedKeyboardPackages
    }

    private fun refreshKeyboardPackages() {
        lastKeyboardRefreshMillis = System.currentTimeMillis()
        runCatching {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            cachedKeyboardPackages = imm?.enabledInputMethodList
                ?.map { it.packageName }
                ?.toSet()
                .orEmpty()
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        runCatching { unregisterReceiver(systemReceiver) }
        timerWatcherJob?.cancel()
        serviceScope.cancel()
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }
}
