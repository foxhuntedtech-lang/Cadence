package com.cadence.app.data

import androidx.compose.ui.graphics.ImageBitmap
import java.time.LocalDate

enum class PermissionMode {
    TIMED_LIMIT,
    WHILE_OPEN
}

enum class SculpturePalette {
    ABSTRACT_VIOLET,
    MINERAL_SAGE,
    MONOLITH_CHROME
}

data class AppSettings(
    val isMasterEnabled: Boolean = true,
    val interceptedPackages: Set<String> = emptySet(),
    val permissionMode: PermissionMode = PermissionMode.TIMED_LIMIT,
    val timedLimitMinutes: Int = 5,
    val revokeTimedOnExit: Boolean = false,
    val whileOpenExitGraceSeconds: Int = 15,
    val breathDurationSeconds: Int = 6,
    val breathCycles: Int = 1,
    val hapticEnabled: Boolean = true,
    val sculpturePalette: SculpturePalette = SculpturePalette.ABSTRACT_VIOLET,
    /** Empty string means automatic localized default prompt from strings.xml */
    val customPrompt: String = ""
)

data class DayActivityPoint(
    val date: LocalDate,
    val attempts: Int,
    val avoided: Int,
    val isToday: Boolean
)

data class DailyStats(
    val attemptsToday: Int = 0,
    val avoidedToday: Int = 0,
    val totalAvoidedAllTime: Int = 0,
    val perAppAttemptsToday: Map<String, Int> = emptyMap(),
    val perAppAvoidedToday: Map<String, Int> = emptyMap(),
    val hourlyAttemptsToday: List<Int> = List(24) { 0 },
    val hourlyAvoidedToday: List<Int> = List(24) { 0 },
    val last7Days: List<DayActivityPoint> = emptyList()
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val icon: ImageBitmap?
)
