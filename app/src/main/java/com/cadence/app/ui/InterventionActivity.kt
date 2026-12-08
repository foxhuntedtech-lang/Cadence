package com.cadence.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.R
import com.cadence.app.data.AppSettings
import com.cadence.app.data.DailyStats
import com.cadence.app.data.PermissionMode
import com.cadence.app.data.PreferencesRepository
import com.cadence.app.data.SculpturePalette
import com.cadence.app.service.AppInterceptorService
import com.cadence.app.service.SessionManager
import com.cadence.app.ui.components.AbstractBreathingSculpture3D
import com.cadence.app.ui.components.CadenceLogoMark
import com.cadence.app.ui.theme.CadenceTheme
import com.cadence.app.ui.theme.WarmAlert
import com.cadence.app.util.AppCatalogHelper
import kotlinx.coroutines.delay

private val VoidBlack = Color(0xFF040406)
private val EditorialWhite = Color(0xFFF5F5FA)
private val EditorialMuted = Color(0xFF8C8C9E)
private val HairlineDark = Color(0xFF23232E)

class InterventionActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_IS_TIME_UP = "extra_is_time_up"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
    }

    private var targetPackageState by mutableStateOf("")
    private var isTimeUpState by mutableStateOf(false)
    private var isPreviewState by mutableStateOf(false)
    private var interventionRunId by mutableIntStateOf(0)
    private var decisionHandled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        suppressWindowTransitions()
        enableEdgeToEdge()
        readExtras(intent)

        val repository = PreferencesRepository.getInstance(applicationContext)

        setContent {
            CadenceTheme {
                val loadedSettings by repository.settingsState.collectAsState()
                val dailyStats by repository.dailyStatsFlow.collectAsState(initial = DailyStats())

                val activeSettings = loadedSettings
                if (activeSettings != null) {
                    InterventionScreen(
                        runId = interventionRunId,
                        targetPackage = targetPackageState,
                        isTimeUp = isTimeUpState,
                        isPreview = isPreviewState,
                        settings = activeSettings,
                        dailyStats = dailyStats,
                        onDismissApp = {
                            decisionHandled = true
                            if (isPreviewState) {
                                closeSilently()
                            } else {
                                val pkg = targetPackageState
                                SessionManager.markDismissGoingHome(pkg)
                                repository.recordAvoidedAsync(pkg)
                                AppInterceptorService.navigateHome(this@InterventionActivity)
                                closeSilently()
                            }
                        },
                        onContinueToApp = { chosenMinutes ->
                            decisionHandled = true
                            if (isPreviewState) {
                                closeSilently()
                            } else {
                                val pkg = targetPackageState
                                SessionManager.grantAccess(
                                    packageName = pkg,
                                    settings = activeSettings,
                                    overrideMinutes = chosenMinutes
                                )
                                AppInterceptorService.notifySessionGranted(pkg)
                                closeSilently()
                            }
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(VoidBlack)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
    }

    override fun onResume() {
        super.onResume()
        if (!isPreviewState && targetPackageState.isNotEmpty()) {
            SessionManager.onInterventionResumed(targetPackageState)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!decisionHandled && !isPreviewState) {
            val pkg = targetPackageState
            if (pkg.isNotEmpty()) {
                SessionManager.onInterventionStopped(pkg)
            }
            closeSilently()
        }
    }

    override fun onStop() {
        if (!isPreviewState && targetPackageState.isNotEmpty()) {
            SessionManager.onInterventionStopped(targetPackageState)
        }
        super.onStop()
    }

    private fun readExtras(intent: Intent?) {
        decisionHandled = false
        val previousPkg = targetPackageState
        val newPkg = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        if (previousPkg.isNotEmpty() && previousPkg != newPkg) {
            SessionManager.onInterventionStopped(previousPkg)
        }
        targetPackageState = newPkg
        isTimeUpState = intent?.getBooleanExtra(EXTRA_IS_TIME_UP, false) ?: false
        isPreviewState = intent?.getBooleanExtra(EXTRA_IS_PREVIEW, false) ?: false
        interventionRunId++
    }

    private fun closeSilently() {
        finishAndRemoveTask()
        suppressWindowTransitions()
    }

    private fun suppressWindowTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}

private enum class BreathPhase {
    INHALE,
    HOLD,
    EXHALE,
    COMPLETE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InterventionScreen(
    runId: Int,
    targetPackage: String,
    isTimeUp: Boolean,
    isPreview: Boolean,
    settings: AppSettings,
    dailyStats: DailyStats,
    onDismissApp: () -> Unit,
    onContinueToApp: (Int?) -> Unit
) {
    val context = LocalContext.current

    BackHandler {
        onDismissApp()
    }

    val sampleAppLabel = stringResource(R.string.preview_app_name)
    var appName by remember(targetPackage, isPreview, sampleAppLabel) {
        mutableStateOf(
            if (isPreview || targetPackage.isBlank()) sampleAppLabel
            else AppCatalogHelper.resolveAppLabelFast(context, targetPackage)
        )
    }
    var appIcon by remember(targetPackage, isPreview) {
        mutableStateOf<ImageBitmap?>(
            if (isPreview || targetPackage.isBlank()) null
            else AppCatalogHelper.getCachedIcon(targetPackage)
        )
    }

    LaunchedEffect(targetPackage, isPreview) {
        if (!isPreview && targetPackage.isNotBlank() && appIcon == null) {
            appIcon = AppCatalogHelper.loadAppIcon(context, targetPackage)
        }
    }

    val pkgAttemptsToday = if (isPreview) {
        4
    } else {
        (dailyStats.perAppAttemptsToday[targetPackage] ?: 1).coerceAtLeast(1)
    }

    val pkgAvoidedToday = if (isPreview) {
        3
    } else {
        dailyStats.perAppAvoidedToday[targetPackage] ?: 0
    }

    val cycleMillis = (settings.breathDurationSeconds * 1_000L).coerceAtLeast(3_000L)
    val totalCycles = settings.breathCycles.coerceAtLeast(1)
    val totalDurationMillis = cycleMillis * totalCycles

    var breathFinished by remember(runId) { mutableStateOf(false) }
    var currentCycle by remember(runId) { mutableIntStateOf(1) }
    var phase by remember(runId) { mutableStateOf(BreathPhase.INHALE) }
    var selectedMinutes by remember(runId, settings.timedLimitMinutes) {
        mutableIntStateOf(settings.timedLimitMinutes)
    }

    // Event-driven phase scheduler: triggers ONLY 3 Compose recompositions per breath cycle
    // instead of 60 per second! OpenGL animates its 3D VBOs independently on the GL thread.
    LaunchedEffect(runId, cycleMillis, totalCycles) {
        breathFinished = false
        val inhaleMs = (cycleMillis * 0.44f).toLong()
        val holdMs = (cycleMillis * 0.12f).toLong()
        val exhaleMs = (cycleMillis - inhaleMs - holdMs).coerceAtLeast(100L)

        for (cycle in 1..totalCycles) {
            currentCycle = cycle
            phase = BreathPhase.INHALE
            if (settings.hapticEnabled) triggerGentleHaptic(context, strong = false)
            delay(inhaleMs)

            phase = BreathPhase.HOLD
            delay(holdMs)

            phase = BreathPhase.EXHALE
            if (settings.hapticEnabled) triggerGentleHaptic(context, strong = false)
            delay(exhaleMs)
        }

        phase = BreathPhase.COMPLETE
        breathFinished = true
        if (settings.hapticEnabled) {
            triggerGentleHaptic(context, strong = true)
        }
    }

    val heroWord = when (phase) {
        BreathPhase.INHALE -> stringResource(R.string.phase_word_inhale)
        BreathPhase.HOLD -> stringResource(R.string.phase_word_hold)
        BreathPhase.EXHALE -> stringResource(R.string.phase_word_exhale)
        BreathPhase.COMPLETE -> stringResource(R.string.phase_word_ready)
    }

    val subtitleGuidance = when (phase) {
        BreathPhase.INHALE -> stringResource(R.string.phase_inhale)
        BreathPhase.HOLD -> stringResource(R.string.phase_hold)
        BreathPhase.EXHALE -> stringResource(R.string.phase_exhale)
        BreathPhase.COMPLETE -> settings.customPrompt.ifBlank {
            stringResource(R.string.default_reflective_prompt)
        }
    }

    val accentTint = when (settings.sculpturePalette) {
        SculpturePalette.ABSTRACT_VIOLET -> Color(0xFF9B8CFF)
        SculpturePalette.MINERAL_SAGE -> Color(0xFFDCE7DC)
        SculpturePalette.MONOLITH_CHROME -> Color(0xFFD8DCE6)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .systemBarsPadding()
    ) {
        val screenHeight = maxHeight
        val sculptureSize = if (screenHeight < 680.dp) 248.dp else 312.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = screenHeight)
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP EDITORIAL HEADER
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        val iconBitmap = appIcon
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = appName,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            CadenceLogoMark(size = 20.dp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = (if (isPreview) stringResource(R.string.preview_badge) else appName).uppercase(),
                            color = EditorialWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditorialTopPill(
                            text = "%02d %s".format(
                                pkgAttemptsToday,
                                stringResource(R.string.metric_pauses).uppercase()
                            ),
                            filled = false
                        )
                        EditorialTopPill(
                            text = "%02d ✓".format(pkgAvoidedToday),
                            filled = true
                        )
                    }
                }

                if (isTimeUp) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WarmAlert.copy(alpha = 0.14f),
                        modifier = Modifier.border(1.dp, WarmAlert.copy(alpha = 0.4f), RoundedCornerShape(50))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HourglassBottom,
                                contentDescription = null,
                                tint = WarmAlert,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.time_up_badge).uppercase(),
                                color = WarmAlert,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = heroWord,
                    color = EditorialWhite,
                    fontSize = if (heroWord.length > 7) 40.sp else 50.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Draw-phase-only hairline progress bar (0 Compose recompositions per frame!)
                DrawOnlyHairlineProgress(
                    runId = runId,
                    totalDurationMillis = totalDurationMillis,
                    trackColor = HairlineDark,
                    fillColor = accentTint
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sculpture_drag_hint),
                        color = EditorialMuted,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp
                    )
                    Text(
                        text = stringResource(R.string.cycle_progress, currentCycle, totalCycles),
                        color = EditorialMuted,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp
                    )
                }
            }

            // 2. CENTER HERO: Static-VBO GPU-Driven 3D Sculpture
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                AbstractBreathingSculpture3D(
                    runId = runId,
                    cycleDurationMillis = cycleMillis,
                    totalCycles = totalCycles,
                    palette = settings.sculpturePalette,
                    modifier = Modifier.size(sculptureSize)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = subtitleGuidance,
                    color = if (breathFinished) EditorialWhite else EditorialMuted,
                    fontSize = if (breathFinished) 17.sp else 14.sp,
                    fontWeight = if (breathFinished) FontWeight.Normal else FontWeight.Light,
                    textAlign = TextAlign.Center,
                    lineHeight = 23.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // 3. BOTTOM CONTROLS
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = breathFinished,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 })
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (settings.permissionMode == PermissionMode.TIMED_LIMIT) {
                            val options = remember(settings.timedLimitMinutes) {
                                (listOf(1, 5, 10, 15) + settings.timedLimitMinutes)
                                    .distinct()
                                    .sorted()
                            }
                            Text(
                                text = stringResource(R.string.choose_session_time),
                                color = EditorialMuted,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                options.forEach { mins ->
                                    val selected = selectedMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) EditorialWhite else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (selected) EditorialWhite else HairlineDark,
                                                RoundedCornerShape(50)
                                            )
                                            .clickable { selectedMinutes = mins }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.unit_min_short, mins),
                                            color = if (selected) VoidBlack else EditorialWhite,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        } else {
                            Text(
                                text = stringResource(R.string.while_open_caption, appName),
                                color = EditorialMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismissApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorialWhite,
                        contentColor = VoidBlack
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isPreview -> stringResource(R.string.btn_close_preview)
                            isTimeUp -> stringResource(R.string.btn_exit_app_now, appName)
                            else -> stringResource(R.string.btn_dont_open_app, appName)
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (breathFinished) {
                    OutlinedButton(
                        onClick = {
                            val mins = if (settings.permissionMode == PermissionMode.TIMED_LIMIT) {
                                selectedMinutes
                            } else {
                                null
                            }
                            onContinueToApp(mins)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, HairlineDark),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = EditorialMuted
                        )
                    ) {
                        val suffix = if (settings.permissionMode == PermissionMode.TIMED_LIMIT) {
                            " (${stringResource(R.string.unit_min_short, selectedMinutes)})"
                        } else {
                            ""
                        }
                        Text(
                            text = if (isPreview) {
                                stringResource(R.string.btn_continue_preview, suffix)
                            } else {
                                stringResource(R.string.btn_continue_app, appName, suffix)
                            },
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Air,
                                contentDescription = null,
                                tint = accentTint.copy(alpha = 0.8f),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.complete_breath_hint),
                                color = EditorialMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animates smoothly via Compose DrawScope without triggering Composition or Layout passes!
 */
@Composable
private fun DrawOnlyHairlineProgress(
    runId: Int,
    totalDurationMillis: Long,
    trackColor: Color,
    fillColor: Color
) {
    var progress by remember(runId) { mutableFloatStateOf(0f) }

    LaunchedEffect(runId, totalDurationMillis) {
        val start = SystemClock.elapsedRealtime()
        val total = totalDurationMillis.coerceAtLeast(1L)
        while (true) {
            withFrameMillis {
                val elapsed = SystemClock.elapsedRealtime() - start
                progress = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            }
            if (progress >= 1f) break
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.2.dp)
    ) {
        drawRect(color = trackColor, size = size)
        drawRect(
            color = fillColor,
            size = Size(width = size.width * progress, height = size.height)
        )
    }
}

@Composable
private fun EditorialTopPill(
    text: String,
    filled: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) EditorialWhite else Color.Transparent)
            .border(1.dp, if (filled) EditorialWhite else HairlineDark, RoundedCornerShape(50))
            .padding(horizontal = 11.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (filled) VoidBlack else EditorialWhite,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp
        )
    }
}

private fun triggerGentleHaptic(context: Context, strong: Boolean) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (vibrator.hasVibrator()) {
            val duration = if (strong) 45L else 22L
            val amplitude = if (strong) 120 else 60
            vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
        }
    }
}
