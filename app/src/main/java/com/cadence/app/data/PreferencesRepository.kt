package com.cadence.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cadence_prefs")

class PreferencesRepository private constructor(private val context: Context) {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val currentDateFlow = MutableStateFlow(LocalDate.now().toString())

    companion object {
        @Volatile
        private var INSTANCE: PreferencesRepository? = null

        fun getInstance(context: Context): PreferencesRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PreferencesRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        private val KEY_MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        private val KEY_INTERCEPTED_PACKAGES = stringSetPreferencesKey("intercepted_packages")
        private val KEY_PERMISSION_MODE = stringPreferencesKey("permission_mode")
        private val KEY_TIMED_MINUTES = intPreferencesKey("timed_limit_minutes")
        private val KEY_REVOKE_TIMED_ON_EXIT = booleanPreferencesKey("revoke_timed_on_exit")
        private val KEY_WHILE_OPEN_GRACE_SEC = intPreferencesKey("while_open_exit_grace_sec")
        private val KEY_BREATH_DURATION_SEC = intPreferencesKey("breath_duration_sec")
        private val KEY_BREATH_CYCLES = intPreferencesKey("breath_cycles")
        private val KEY_HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        private val KEY_SCULPTURE_PALETTE = stringPreferencesKey("sculpture_palette")
        private val KEY_CUSTOM_PROMPT = stringPreferencesKey("custom_prompt")
        private val KEY_TOTAL_AVOIDED_ALL_TIME = intPreferencesKey("total_avoided_all_time")
        private val KEY_LAST_PRUNED_DATE = stringPreferencesKey("last_pruned_date")
    }

    init {
        repoScope.launch {
            pruneOldDailyKeysIfNeeded()
        }
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        parseSettings(prefs)
    }

    val settingsState: StateFlow<AppSettings?> = settingsFlow.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    suspend fun getSettingsSnapshot(): AppSettings {
        return settingsState.value ?: settingsFlow.first()
    }

    fun refreshCurrentDate() {
        val nowDate = LocalDate.now().toString()
        if (currentDateFlow.value != nowDate) {
            currentDateFlow.value = nowDate
            repoScope.launch { pruneOldDailyKeysIfNeeded() }
        }
    }

    val dailyStatsFlow: Flow<DailyStats> = combine(
        context.dataStore.data,
        currentDateFlow
    ) { prefs, _ ->
        val todayDate = LocalDate.now()
        val effectiveDate = todayDate.toString()

        val attemptsPrefix = "pkg_attempts_${effectiveDate}_"
        val avoidedPrefix = "pkg_avoided_${effectiveDate}_"

        val perAppAttempts = mutableMapOf<String, Int>()
        val perAppAvoided = mutableMapOf<String, Int>()

        for ((key, value) in prefs.asMap()) {
            val name = key.name
            if (name.startsWith(attemptsPrefix) && value is Int) {
                perAppAttempts[name.removePrefix(attemptsPrefix)] = value
            } else if (name.startsWith(avoidedPrefix) && value is Int) {
                perAppAvoided[name.removePrefix(avoidedPrefix)] = value
            }
        }

        val hourlyAttempts = List(24) { hour ->
            prefs[intPreferencesKey("hr_att_${effectiveDate}_$hour")] ?: 0
        }
        val hourlyAvoided = List(24) { hour ->
            prefs[intPreferencesKey("hr_avd_${effectiveDate}_$hour")] ?: 0
        }

        val last7 = (6 downTo 0).map { daysAgo ->
            val d = todayDate.minusDays(daysAgo.toLong())
            val ds = d.toString()
            DayActivityPoint(
                date = d,
                attempts = prefs[intPreferencesKey("attempts_$ds")] ?: 0,
                avoided = prefs[intPreferencesKey("avoided_$ds")] ?: 0,
                isToday = daysAgo == 0
            )
        }

        DailyStats(
            attemptsToday = prefs[intPreferencesKey("attempts_$effectiveDate")] ?: 0,
            avoidedToday = prefs[intPreferencesKey("avoided_$effectiveDate")] ?: 0,
            totalAvoidedAllTime = prefs[KEY_TOTAL_AVOIDED_ALL_TIME] ?: 0,
            perAppAttemptsToday = perAppAttempts,
            perAppAvoidedToday = perAppAvoided,
            hourlyAttemptsToday = hourlyAttempts,
            hourlyAvoidedToday = hourlyAvoided,
            last7Days = last7
        )
    }

    private fun parseSettings(prefs: Preferences): AppSettings {
        val modeStr = prefs[KEY_PERMISSION_MODE] ?: PermissionMode.TIMED_LIMIT.name
        val mode = runCatching { PermissionMode.valueOf(modeStr) }.getOrDefault(PermissionMode.TIMED_LIMIT)
        val palStr = prefs[KEY_SCULPTURE_PALETTE] ?: SculpturePalette.ABSTRACT_VIOLET.name
        val palette = runCatching { SculpturePalette.valueOf(palStr) }.getOrDefault(SculpturePalette.ABSTRACT_VIOLET)
        return AppSettings(
            isMasterEnabled = prefs[KEY_MASTER_ENABLED] ?: true,
            interceptedPackages = prefs[KEY_INTERCEPTED_PACKAGES] ?: emptySet(),
            permissionMode = mode,
            timedLimitMinutes = (prefs[KEY_TIMED_MINUTES] ?: 5).coerceIn(1, 120),
            revokeTimedOnExit = prefs[KEY_REVOKE_TIMED_ON_EXIT] ?: false,
            whileOpenExitGraceSeconds = (prefs[KEY_WHILE_OPEN_GRACE_SEC] ?: 15).coerceIn(3, 300),
            breathDurationSeconds = (prefs[KEY_BREATH_DURATION_SEC] ?: 6).coerceIn(3, 20),
            breathCycles = (prefs[KEY_BREATH_CYCLES] ?: 1).coerceIn(1, 5),
            hapticEnabled = prefs[KEY_HAPTIC_ENABLED] ?: true,
            sculpturePalette = palette,
            customPrompt = prefs[KEY_CUSTOM_PROMPT].orEmpty()
        )
    }

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MASTER_ENABLED] = enabled }
    }

    suspend fun toggleInterceptedPackage(packageName: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_INTERCEPTED_PACKAGES] ?: emptySet()
            prefs[KEY_INTERCEPTED_PACKAGES] = if (enabled) current + packageName else current - packageName
        }
    }

    suspend fun setPermissionMode(mode: PermissionMode) {
        context.dataStore.edit { it[KEY_PERMISSION_MODE] = mode.name }
    }

    suspend fun setTimedLimitMinutes(minutes: Int) {
        context.dataStore.edit { it[KEY_TIMED_MINUTES] = minutes.coerceIn(1, 120) }
    }

    suspend fun setRevokeTimedOnExit(revoke: Boolean) {
        context.dataStore.edit { it[KEY_REVOKE_TIMED_ON_EXIT] = revoke }
    }

    suspend fun setWhileOpenGraceSeconds(seconds: Int) {
        context.dataStore.edit { it[KEY_WHILE_OPEN_GRACE_SEC] = seconds.coerceIn(3, 300) }
    }

    suspend fun setBreathDurationSeconds(seconds: Int) {
        context.dataStore.edit { it[KEY_BREATH_DURATION_SEC] = seconds.coerceIn(3, 20) }
    }

    suspend fun setBreathCycles(cycles: Int) {
        context.dataStore.edit { it[KEY_BREATH_CYCLES] = cycles.coerceIn(1, 5) }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTIC_ENABLED] = enabled }
    }

    suspend fun setSculpturePalette(palette: SculpturePalette) {
        context.dataStore.edit { it[KEY_SCULPTURE_PALETTE] = palette.name }
    }

    suspend fun setCustomPrompt(prompt: String) {
        context.dataStore.edit {
            it[KEY_CUSTOM_PROMPT] = prompt.trim()
        }
    }

    fun recordAttemptAsync(packageName: String) {
        refreshCurrentDate()
        repoScope.launch {
            val today = LocalDate.now().toString()
            val hour = LocalTime.now().hour
            val totalKey = intPreferencesKey("attempts_$today")
            val pkgKey = intPreferencesKey("pkg_attempts_${today}_$packageName")
            val hrKey = intPreferencesKey("hr_att_${today}_$hour")
            context.dataStore.edit { prefs ->
                prefs[totalKey] = (prefs[totalKey] ?: 0) + 1
                prefs[pkgKey] = (prefs[pkgKey] ?: 0) + 1
                prefs[hrKey] = (prefs[hrKey] ?: 0) + 1
            }
        }
    }

    fun recordAvoidedAsync(packageName: String) {
        refreshCurrentDate()
        repoScope.launch {
            val today = LocalDate.now().toString()
            val hour = LocalTime.now().hour
            val totalTodayKey = intPreferencesKey("avoided_$today")
            val pkgAvoidedKey = intPreferencesKey("pkg_avoided_${today}_$packageName")
            val hrKey = intPreferencesKey("hr_avd_${today}_$hour")
            context.dataStore.edit { prefs ->
                prefs[totalTodayKey] = (prefs[totalTodayKey] ?: 0) + 1
                prefs[pkgAvoidedKey] = (prefs[pkgAvoidedKey] ?: 0) + 1
                prefs[hrKey] = (prefs[hrKey] ?: 0) + 1
                prefs[KEY_TOTAL_AVOIDED_ALL_TIME] = (prefs[KEY_TOTAL_AVOIDED_ALL_TIME] ?: 0) + 1
            }
        }
    }

    private suspend fun pruneOldDailyKeysIfNeeded() {
        val today = LocalDate.now()
        val todayStr = today.toString()
        val cutoff = today.minusDays(14)

        context.dataStore.edit { prefs ->
            if (prefs[KEY_LAST_PRUNED_DATE] == todayStr) return@edit
            val keysToRemove = mutableListOf<Preferences.Key<*>>()
            val dateRegex = Regex("""^(?:pkg_attempts|pkg_avoided|attempts|avoided|hr_att|hr_avd)_(\d{4}-\d{2}-\d{2})""")

            for (key in prefs.asMap().keys) {
                val match = dateRegex.find(key.name) ?: continue
                val keyDate = runCatching { LocalDate.parse(match.groupValues[1]) }.getOrNull() ?: continue
                if (keyDate.isBefore(cutoff)) {
                    keysToRemove.add(key)
                }
            }
            keysToRemove.forEach { prefs.remove(it) }
            prefs[KEY_LAST_PRUNED_DATE] = todayStr
        }
    }
}
