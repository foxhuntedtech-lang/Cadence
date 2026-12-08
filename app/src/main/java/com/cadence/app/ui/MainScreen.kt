package com.cadence.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cadence.app.R
import com.cadence.app.config.ProjectLinks
import com.cadence.app.data.AppSettings
import com.cadence.app.data.DailyStats
import com.cadence.app.data.InstalledAppInfo
import com.cadence.app.data.PermissionMode
import com.cadence.app.data.PreferencesRepository
import com.cadence.app.data.SculpturePalette
import com.cadence.app.service.SessionManager
import com.cadence.app.ui.components.BentoDarkCard
import com.cadence.app.ui.components.BentoSageCard
import com.cadence.app.ui.components.CadenceLogoMark
import com.cadence.app.ui.components.CadencePillSwitch
import com.cadence.app.ui.components.ConnectedAppsNodeTimeline
import com.cadence.app.ui.components.MicrographicWireframeGraphic
import com.cadence.app.ui.components.PillOutlineButton
import com.cadence.app.ui.components.VerticalMicroBarChart
import com.cadence.app.ui.components.WeeklyReportStrip
import com.cadence.app.ui.theme.CarbonBg
import com.cadence.app.ui.theme.CardBorder
import com.cadence.app.ui.theme.CardDark
import com.cadence.app.ui.theme.CardDarkElevated
import com.cadence.app.ui.theme.InkOnSage
import com.cadence.app.ui.theme.MutedOnSage
import com.cadence.app.ui.theme.PillBorder
import com.cadence.app.ui.theme.SageBright
import com.cadence.app.ui.theme.SageMid
import com.cadence.app.ui.theme.SageSurface
import com.cadence.app.ui.theme.TextLight
import com.cadence.app.ui.theme.TextMuted
import com.cadence.app.ui.theme.WarmAlert
import com.cadence.app.util.AppCatalogHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

@Composable
fun MainScreen(repository: PreferencesRepository) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val settings by repository.settingsFlow.collectAsState(initial = AppSettings())
    val stats by repository.dailyStatsFlow.collectAsState(initial = DailyStats())

    var selectedTab by remember { mutableIntStateOf(0) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }

    var hasAccessibilityInSettings by remember {
        mutableStateOf(AppCatalogHelper.isAccessibilityEnabledInSettings(context))
    }
    var isServiceConnected by remember {
        mutableStateOf(AppCatalogHelper.isAccessibilityServiceRunning())
    }
    var hasOverlay by remember {
        mutableStateOf(AppCatalogHelper.canDrawOverlays(context))
    }

    var currentTimeString by remember { mutableStateOf(formatCurrentTime(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeString = formatCurrentTime(context)
            delay(15_000L)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                repository.refreshCurrentDate()
                currentTimeString = formatCurrentTime(context)
                hasAccessibilityInSettings = AppCatalogHelper.isAccessibilityEnabledInSettings(context)
                isServiceConnected = AppCatalogHelper.isAccessibilityServiceRunning()
                hasOverlay = AppCatalogHelper.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        installedApps = AppCatalogHelper.loadLaunchableApps(context)
        isLoadingApps = false
    }

    Scaffold(
        containerColor = CarbonBg,
        topBar = {
            // Minimalist Architectural Header Bar matching the uploaded dashboard screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CadenceLogoMark(size = 26.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        color = TextLight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp
                    )
                }

                // Inline architectural top navigation tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        0 to stringResource(R.string.nav_overview),
                        1 to "${stringResource(R.string.nav_apps)} · ${settings.interceptedPackages.size}",
                        2 to stringResource(R.string.nav_settings)
                    )
                    tabs.forEach { (idx, label) ->
                        val active = selectedTab == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (active) TextLight else TextMuted,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 16.dp else 0.dp)
                                    .height(1.5.dp)
                                    .background(SageSurface)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            when (selectedTab) {
                0 -> OverviewBentoTab(
                    settings = settings,
                    stats = stats,
                    installedApps = installedApps,
                    currentTime = currentTimeString,
                    hasAccessibilityInSettings = hasAccessibilityInSettings,
                    isServiceConnected = isServiceConnected,
                    hasOverlay = hasOverlay,
                    onToggleMaster = { enabled ->
                        scope.launch {
                            repository.setMasterEnabled(enabled)
                            if (!enabled) SessionManager.clearAllSessions()
                        }
                    },
                    onGoToAppsTab = { selectedTab = 1 },
                    onGoToSettingsTab = { selectedTab = 2 },
                    onLaunchPreview = {
                        val intent = Intent(context, InterventionActivity::class.java).apply {
                            putExtra(InterventionActivity.EXTRA_IS_PREVIEW, true)
                        }
                        context.startActivity(intent)
                    }
                )

                1 -> AppsSelectionTab(
                    installedApps = installedApps,
                    isLoading = isLoadingApps,
                    interceptedPackages = settings.interceptedPackages,
                    perAppAttemptsToday = stats.perAppAttemptsToday,
                    onToggleApp = { pkg, enabled ->
                        scope.launch {
                            repository.toggleInterceptedPackage(pkg, enabled)
                        }
                    }
                )

                2 -> SettingsAndDonateTab(
                    settings = settings,
                    repository = repository
                )
            }
        }
    }
}

@Composable
private fun OverviewBentoTab(
    settings: AppSettings,
    stats: DailyStats,
    installedApps: List<InstalledAppInfo>,
    currentTime: String,
    hasAccessibilityInSettings: Boolean,
    isServiceConnected: Boolean,
    hasOverlay: Boolean,
    onToggleMaster: (Boolean) -> Unit,
    onGoToAppsTab: () -> Unit,
    onGoToSettingsTab: () -> Unit,
    onLaunchPreview: () -> Unit
) {
    val context = LocalContext.current
    var showRestrictedGuide by remember { mutableStateOf(false) }
    val hasAccessibility = isServiceConnected || hasAccessibilityInSettings
    val needsServiceReconnect = hasAccessibilityInSettings && !isServiceConnected

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Section Header: "Overview" on left, "11:37 AM Time" on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = stringResource(R.string.nav_overview),
                color = TextLight,
                fontSize = 26.sp,
                fontWeight = FontWeight.Light
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = currentTime,
                    color = TextLight,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.header_time_label),
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }

        // Setup / Permissions Bento Card (only expanded if missing permissions)
        if (!hasAccessibility || !hasOverlay || needsServiceReconnect) {
            BentoDarkCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = WarmAlert.copy(alpha = 0.55f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = WarmAlert,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (needsServiceReconnect) {
                                stringResource(R.string.perm_reconnect_needed)
                            } else {
                                stringResource(R.string.perm_setup_needed)
                            },
                            color = TextLight,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                    }

                    PermissionStepRow(
                        title = stringResource(R.string.perm_acc_title),
                        subtitle = if (needsServiceReconnect) {
                            stringResource(R.string.perm_acc_reconnect_desc)
                        } else {
                            stringResource(R.string.perm_acc_desc)
                        },
                        isGranted = isServiceConnected,
                        buttonLabel = if (needsServiceReconnect) {
                            stringResource(R.string.btn_reconnect)
                        } else {
                            stringResource(R.string.btn_enable)
                        },
                        onClick = { openAccessibilitySettings(context) }
                    )

                    PermissionStepRow(
                        title = stringResource(R.string.perm_overlay_title),
                        subtitle = stringResource(R.string.perm_overlay_desc),
                        isGranted = hasOverlay,
                        buttonLabel = stringResource(R.string.btn_allow),
                        onClick = { openOverlaySettings(context) }
                    )

                    if (!hasAccessibility) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CardDarkElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRestrictedGuide = !showRestrictedGuide }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = null,
                                            tint = SageSurface,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.restricted_help_title),
                                            color = SageSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showRestrictedGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = SageSurface
                                    )
                                }

                                AnimatedVisibility(visible = showRestrictedGuide) {
                                    Column(modifier = Modifier.padding(top = 10.dp)) {
                                        Text(
                                            text = stringResource(R.string.restricted_help_steps),
                                            color = TextMuted,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        PillOutlineButton(
                                            text = stringResource(R.string.btn_open_app_info),
                                            onClick = { openAppDetailsSettings(context) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // BENTO HERO CARD: Daily Rhythm + 3 Vertical Micro-Bar Equalizer Columns
        BentoDarkCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.bento_pulse_title),
                        color = TextLight,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    )
                    PillOutlineButton(
                        text = stringResource(R.string.btn_test_pause),
                        onClick = onLaunchPreview
                    )
                }

                // 3 Micro-bar Waveform Columns (Pauses | Avoided | Guarded)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WaveformMetricColumn(
                        modifier = Modifier.weight(1f),
                        title = "${stringResource(R.string.metric_pauses)} ↑",
                        values = stats.hourlyAttemptsToday,
                        bigValue = "%02d".format(stats.attemptsToday),
                        unit = stringResource(R.string.unit_today)
                    )
                    WaveformMetricColumn(
                        modifier = Modifier.weight(1f),
                        title = "${stringResource(R.string.metric_avoided)} ↓",
                        values = stats.hourlyAvoidedToday,
                        bigValue = "%02d".format(stats.avoidedToday),
                        unit = stringResource(R.string.unit_today)
                    )
                    val guardedBars = remember(settings.interceptedPackages.size) {
                        val n = settings.interceptedPackages.size
                        List(16) { i -> if (i >= 16 - (n.coerceAtMost(16))) 2 else 0 }
                    }
                    WaveformMetricColumn(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onGoToAppsTab() },
                        title = "${stringResource(R.string.metric_guarded)} →",
                        values = guardedBars,
                        bigValue = "%02d".format(settings.interceptedPackages.size),
                        unit = stringResource(R.string.unit_apps_selected)
                    )
                }
            }
        }

        // BENTO ASYMMETRIC ROW: Left = High-Contrast Pale-Sage Card | Right = Dark Wireframe Protection Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Solid Pale Sage-Mint (#DCE7DC) Card ("Tracking" card equivalent)
            val mindfulPct = if (stats.attemptsToday > 0) {
                ((stats.avoidedToday.toFloat() / stats.attemptsToday.toFloat()) * 100f)
                    .toInt()
                    .coerceIn(0, 100)
            } else {
                100
            }

            BentoSageCard(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.bento_mindful_title),
                            color = InkOnSage,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.bento_mindful_subtitle),
                            color = MutedOnSage,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Column {
                        Text(
                            text = "$mindfulPct%",
                            color = InkOnSage,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Light
                        )
                        Text(
                            text = stringResource(R.string.bento_total_avoided, stats.totalAvoidedAllTime),
                            color = MutedOnSage,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Right: Dark Wireframe Status Card ("Green connections" card equivalent)
            BentoDarkCard(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.isMasterEnabled) {
                                    stringResource(R.string.status_active)
                                } else {
                                    stringResource(R.string.status_paused)
                                },
                                color = TextLight,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isServiceConnected) "100%" else "—",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        CadencePillSwitch(
                            checked = settings.isMasterEnabled,
                            onCheckedChange = onToggleMaster
                        )
                    }

                    MicrographicWireframeGraphic(
                        active = settings.isMasterEnabled && isServiceConnected
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGoToSettingsTab() },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (settings.permissionMode == PermissionMode.TIMED_LIMIT) {
                                stringResource(R.string.bento_mode_timed, settings.timedLimitMinutes)
                            } else {
                                stringResource(R.string.bento_mode_while_open)
                            },
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${settings.breathDurationSeconds}s",
                            color = TextLight,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                }
            }
        }

        // BENTO WEEKLY REPORT CARD ("Detailed report" 7-day strip equivalent)
        if (stats.last7Days.isNotEmpty()) {
            BentoDarkCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.bento_weekly_title),
                                color = TextLight,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = stringResource(R.string.bento_weekly_subtitle),
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, PillBorder, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.bento_weekly_pill),
                                color = TextLight,
                                fontSize = 11.sp
                            )
                        }
                    }

                    WeeklyReportStrip(days = stats.last7Days)
                }
            }
        }

        // BOTTOM WIDE PALE-SAGE BENTO CARD ("Green energy usage" connected node timeline equivalent)
        val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }
        val timelineItems = remember(settings.interceptedPackages, stats.perAppAttemptsToday, appMap) {
            val selected = settings.interceptedPackages.map { pkg ->
                val name = appMap[pkg]?.appName ?: pkg.substringAfterLast('.')
                name to (stats.perAppAttemptsToday[pkg] ?: 0)
            }.sortedByDescending { it.second }
            selected
        }

        BentoSageCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onGoToAppsTab
        ) {
            if (timelineItems.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.bento_top_apps_title),
                            color = InkOnSage,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.bento_top_apps_empty),
                            color = MutedOnSage,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    PillOutlineButton(
                        text = stringResource(R.string.bento_choose_apps),
                        onClick = onGoToAppsTab,
                        selected = true,
                        onSageBackground = true
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.bento_top_apps_title),
                                color = InkOnSage,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = stringResource(
                                    R.string.bento_app_stat,
                                    stats.attemptsToday,
                                    stats.avoidedToday
                                ),
                                color = MutedOnSage,
                                fontSize = 12.sp
                            )
                        }
                        PillOutlineButton(
                            text = stringResource(R.string.bento_choose_apps),
                            onClick = onGoToAppsTab,
                            onSageBackground = true
                        )
                    }

                    ConnectedAppsNodeTimeline(items = timelineItems)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun WaveformMetricColumn(
    modifier: Modifier = Modifier,
    title: String,
    values: List<Int>,
    bigValue: String,
    unit: String
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            color = TextMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(12.dp))
        VerticalMicroBarChart(
            values = values,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = bigValue,
            color = TextLight,
            fontSize = 28.sp,
            fontWeight = FontWeight.Light
        )
        Text(
            text = unit,
            color = TextMuted,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PermissionStepRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isGranted) SageSurface else TextLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        if (isGranted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = SageSurface,
                modifier = Modifier.size(22.dp)
            )
        } else {
            PillOutlineButton(
                text = buttonLabel,
                selected = true,
                onClick = onClick
            )
        }
    }
}

@Composable
private fun AppsSelectionTab(
    installedApps: List<InstalledAppInfo>,
    isLoading: Boolean,
    interceptedPackages: Set<String>,
    perAppAttemptsToday: Map<String, Int>,
    onToggleApp: (String, Boolean) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showOnlySelected by remember { mutableStateOf(false) }

    val filteredApps = remember(installedApps, searchQuery, showOnlySelected, interceptedPackages) {
        installedApps
            .filter { app ->
                val matchesFilter = !showOnlySelected || app.packageName in interceptedPackages
                val matchesQuery = searchQuery.isBlank() ||
                    app.appName.contains(searchQuery, ignoreCase = true) ||
                    app.packageName.contains(searchQuery, ignoreCase = true)
                matchesFilter && matchesQuery
            }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { it.packageName in interceptedPackages }
                    .thenBy { it.appName.lowercase() }
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Text(
            text = stringResource(R.string.apps_title),
            color = TextLight,
            fontSize = 24.sp,
            fontWeight = FontWeight.Light
        )
        Text(
            text = stringResource(R.string.apps_subtitle),
            color = TextMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.apps_search_hint), color = TextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = null, tint = TextMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark,
                focusedBorderColor = SageSurface,
                unfocusedBorderColor = CardBorder,
                focusedTextColor = TextLight,
                unfocusedTextColor = TextLight
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillOutlineButton(
                text = stringResource(R.string.apps_filter_all, installedApps.size),
                selected = !showOnlySelected,
                onClick = { showOnlySelected = false }
            )
            PillOutlineButton(
                text = stringResource(R.string.apps_filter_active, interceptedPackages.size),
                selected = showOnlySelected,
                onClick = { showOnlySelected = true }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SageSurface, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(stringResource(R.string.apps_loading), color = TextMuted, fontSize = 13.sp)
                }
            }
        } else if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (showOnlySelected) {
                        stringResource(R.string.apps_empty_active)
                    } else {
                        stringResource(R.string.apps_empty_search)
                    },
                    color = TextMuted,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isSelected = app.packageName in interceptedPackages
                    val attemptsToday = perAppAttemptsToday[app.packageName] ?: 0
                    BentoDarkCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isSelected) SageMid.copy(alpha = 0.55f) else CardBorder,
                        padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                        onClick = { onToggleApp(app.packageName, !isSelected) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LazyAppRowIcon(
                                packageName = app.packageName,
                                appName = app.appName,
                                initialIcon = app.icon
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    color = TextLight,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (attemptsToday > 0) {
                                        stringResource(R.string.apps_attempts_today, attemptsToday)
                                    } else {
                                        app.packageName
                                    },
                                    color = if (attemptsToday > 0) SageMid else TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            CadencePillSwitch(
                                checked = isSelected,
                                onCheckedChange = { checked -> onToggleApp(app.packageName, checked) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsAndDonateTab(
    settings: AppSettings,
    repository: PreferencesRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val localizedDefaultPrompt = stringResource(R.string.default_reflective_prompt)
    var promptDraft by remember(settings.customPrompt) {
        mutableStateOf(settings.customPrompt)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            color = TextLight,
            fontSize = 24.sp,
            fontWeight = FontWeight.Light
        )

        // 1. Access Mode Bento Card
        BentoDarkCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.settings_access_section),
                    color = TextLight,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                )

                // Option 1: Timed Session
                ModeOptionBlock(
                    selected = settings.permissionMode == PermissionMode.TIMED_LIMIT,
                    title = stringResource(R.string.mode_timed_title),
                    description = stringResource(R.string.mode_timed_desc),
                    onClick = {
                        scope.launch {
                            SessionManager.clearAllSessions()
                            repository.setPermissionMode(PermissionMode.TIMED_LIMIT)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.mode_timed_default_label),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 3, 5, 10, 15, 30).forEach { mins ->
                            PillOutlineButton(
                                text = stringResource(R.string.unit_min_short, mins),
                                selected = settings.timedLimitMinutes == mins,
                                onClick = { scope.launch { repository.setTimedLimitMinutes(mins) } }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.mode_timed_revoke_exit),
                            color = TextLight,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        CadencePillSwitch(
                            checked = settings.revokeTimedOnExit,
                            onCheckedChange = { checked ->
                                scope.launch { repository.setRevokeTimedOnExit(checked) }
                            }
                        )
                    }
                }

                // Option 2: Free While Open
                ModeOptionBlock(
                    selected = settings.permissionMode == PermissionMode.WHILE_OPEN,
                    title = stringResource(R.string.mode_open_title),
                    description = stringResource(R.string.mode_open_desc),
                    onClick = {
                        scope.launch {
                            SessionManager.clearAllSessions()
                            repository.setPermissionMode(PermissionMode.WHILE_OPEN)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.mode_open_grace_label),
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 15, 30, 60).forEach { sec ->
                            PillOutlineButton(
                                text = stringResource(R.string.unit_sec_short, sec),
                                selected = settings.whileOpenExitGraceSeconds == sec,
                                onClick = { scope.launch { repository.setWhileOpenGraceSeconds(sec) } }
                            )
                        }
                    }
                }
            }
        }

        // 2. Breathing Cadence Bento Card
        BentoDarkCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.settings_breath_section),
                    color = TextLight,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                )

                Text(stringResource(R.string.breath_duration_label), color = TextMuted, fontSize = 12.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4, 6, 8, 10).forEach { sec ->
                        PillOutlineButton(
                            text = stringResource(R.string.unit_sec_short, sec),
                            selected = settings.breathDurationSeconds == sec,
                            onClick = { scope.launch { repository.setBreathDurationSeconds(sec) } }
                        )
                    }
                }

                Text(stringResource(R.string.breath_cycles_label), color = TextMuted, fontSize = 12.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3).forEach { cycles ->
                        PillOutlineButton(
                            text = stringResource(R.string.breath_cycles_item, cycles),
                            selected = settings.breathCycles == cycles,
                            onClick = { scope.launch { repository.setBreathCycles(cycles) } }
                        )
                    }
                }

                Text(stringResource(R.string.sculpture_palette_label), color = TextMuted, fontSize = 12.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        SculpturePalette.ABSTRACT_VIOLET to stringResource(R.string.palette_violet),
                        SculpturePalette.MINERAL_SAGE to stringResource(R.string.palette_sage),
                        SculpturePalette.MONOLITH_CHROME to stringResource(R.string.palette_chrome)
                    ).forEach { (pal, label) ->
                        PillOutlineButton(
                            text = label,
                            selected = settings.sculpturePalette == pal,
                            onClick = { scope.launch { repository.setSculpturePalette(pal) } }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.breath_haptic_title), color = TextLight, fontSize = 13.sp)
                        Text(stringResource(R.string.breath_haptic_desc), color = TextMuted, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    CadencePillSwitch(
                        checked = settings.hapticEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { repository.setHapticEnabled(enabled) }
                        }
                    )
                }

                Text(stringResource(R.string.breath_prompt_label), color = TextMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    placeholder = { Text(localizedDefaultPrompt, color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardDarkElevated,
                        unfocusedContainerColor = CardDarkElevated,
                        focusedBorderColor = SageSurface,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextLight,
                        unfocusedTextColor = TextLight
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            scope.launch { repository.setCustomPrompt(promptDraft) }
                        }
                    )
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (promptDraft != settings.customPrompt) {
                        PillOutlineButton(
                            text = stringResource(R.string.btn_save),
                            selected = true,
                            onClick = {
                                focusManager.clearFocus()
                                scope.launch { repository.setCustomPrompt(promptDraft) }
                            }
                        )
                    }
                    if (settings.customPrompt.isNotEmpty() || promptDraft.isNotEmpty()) {
                        PillOutlineButton(
                            text = stringResource(R.string.btn_reset_default),
                            onClick = {
                                focusManager.clearFocus()
                                promptDraft = ""
                                scope.launch { repository.setCustomPrompt("") }
                            }
                        )
                    }
                }
            }
        }

        // 3. Signature Pale Sage-Mint (#DCE7DC) Open Source & PayPal Donation Bento Card
        BentoSageCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.donate_card_tag, ProjectLinks.LICENSE_NAME),
                    color = MutedOnSage,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = stringResource(R.string.donate_card_title),
                    color = InkOnSage,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = stringResource(R.string.donate_card_desc),
                    color = MutedOnSage,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { openExternalUrl(context, ProjectLinks.PAYPAL_DONATE_URL) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = InkOnSage,
                            contentColor = SageSurface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_donate_paypal),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { openExternalUrl(context, ProjectLinks.GITHUB_REPO_URL) },
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            InkOnSage.copy(alpha = 0.35f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkOnSage)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_github_repo),
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { openExternalUrl(context, ProjectLinks.buildFeedbackUrl()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        InkOnSage.copy(alpha = 0.28f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkOnSage)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_send_feedback),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun ModeOptionBlock(
    selected: Boolean,
    title: String,
    description: String,
    onClick: () -> Unit,
    expandedContent: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) CardDarkElevated else CarbonBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (selected) SageSurface.copy(alpha = 0.7f) else CardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = TextLight,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        color = TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (selected) SageSurface else Color.Transparent)
                        .border(1.2.dp, if (selected) SageSurface else PillBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(InkOnSage)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = selected) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    expandedContent()
                }
            }
        }
    }
}

@Composable
private fun LazyAppRowIcon(
    packageName: String,
    appName: String,
    initialIcon: androidx.compose.ui.graphics.ImageBitmap?
) {
    val context = LocalContext.current
    var bitmap by remember(packageName) {
        mutableStateOf(initialIcon ?: AppCatalogHelper.getCachedIcon(packageName))
    }

    LaunchedEffect(packageName) {
        if (bitmap == null) {
            bitmap = AppCatalogHelper.loadAppIcon(context, packageName)
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = appName,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CardDarkElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Apps, contentDescription = null, tint = SageSurface)
        }
    }
}

private fun formatCurrentTime(context: Context): String {
    return runCatching {
        DateFormat.getTimeFormat(context).format(Date())
    }.getOrDefault("12:00")
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun openAccessibilitySettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun openOverlaySettings(context: Context) {
    runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun openAppDetailsSettings(context: Context) {
    runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
