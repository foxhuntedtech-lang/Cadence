package com.cadence.app.service

import com.cadence.app.data.AppSettings
import com.cadence.app.data.PermissionMode

object SessionManager {

    private data class ActiveSession(
        val packageName: String,
        val mode: PermissionMode,
        val grantedAtMillis: Long,
        val expiresAtMillis: Long,
        var leftAppAtMillis: Long? = null
    )

    private val sessions = HashMap<String, ActiveSession>()
    private var pendingLaunchPackage: String? = null
    private var pendingLaunchStartedAt: Long = 0L
    private var visibleInterventionPackage: String? = null
    private var dismissCooldownPackage: String? = null
    private var dismissCooldownUntil: Long = 0L

    @Synchronized
    fun markInterventionLaunching(packageName: String, now: Long = System.currentTimeMillis()) {
        pendingLaunchPackage = packageName
        pendingLaunchStartedAt = now
    }

    @Synchronized
    fun onInterventionResumed(packageName: String) {
        visibleInterventionPackage = packageName
        if (pendingLaunchPackage == packageName) {
            pendingLaunchPackage = null
            pendingLaunchStartedAt = 0L
        }
    }

    @Synchronized
    fun onInterventionStopped(packageName: String) {
        if (visibleInterventionPackage == packageName) {
            visibleInterventionPackage = null
        }
        if (pendingLaunchPackage == packageName) {
            pendingLaunchPackage = null
            pendingLaunchStartedAt = 0L
        }
    }

    @Synchronized
    fun isInterventionAlreadyActive(packageName: String, now: Long = System.currentTimeMillis()): Boolean {
        if (visibleInterventionPackage == packageName) {
            return true
        }
        if (pendingLaunchPackage == packageName && (now - pendingLaunchStartedAt) < 2_500L) {
            return true
        }
        if (dismissCooldownPackage == packageName && now < dismissCooldownUntil) {
            return true
        }
        return false
    }

    @Synchronized
    fun markDismissGoingHome(packageName: String, now: Long = System.currentTimeMillis()) {
        sessions.remove(packageName)
        onInterventionStopped(packageName)
        dismissCooldownPackage = packageName
        dismissCooldownUntil = now + 1_200L
    }

    @Synchronized
    fun grantAccess(
        packageName: String,
        settings: AppSettings,
        overrideMinutes: Int? = null,
        now: Long = System.currentTimeMillis()
    ) {
        onInterventionStopped(packageName)
        val minutes = (overrideMinutes ?: settings.timedLimitMinutes).coerceIn(1, 120)
        val expiresAt = when (settings.permissionMode) {
            PermissionMode.TIMED_LIMIT -> now + minutes * 60_000L
            PermissionMode.WHILE_OPEN -> Long.MAX_VALUE
        }
        sessions[packageName] = ActiveSession(
            packageName = packageName,
            mode = settings.permissionMode,
            grantedAtMillis = now,
            expiresAtMillis = expiresAt,
            leftAppAtMillis = null
        )
    }

    @Synchronized
    fun evaluateForegroundPackage(
        packageName: String,
        settings: AppSettings,
        now: Long = System.currentTimeMillis()
    ): Pair<Boolean, Boolean> {
        for ((pkg, session) in sessions) {
            if (pkg != packageName && session.leftAppAtMillis == null) {
                session.leftAppAtMillis = now
            }
        }

        if (!settings.isMasterEnabled || packageName !in settings.interceptedPackages) {
            return false to false
        }

        if (isInterventionAlreadyActive(packageName, now)) {
            return false to false
        }

        val session = sessions[packageName] ?: return true to false

        return when (session.mode) {
            PermissionMode.TIMED_LIMIT -> {
                if (now >= session.expiresAtMillis) {
                    sessions.remove(packageName)
                    true to true
                } else if (settings.revokeTimedOnExit &&
                    session.leftAppAtMillis != null &&
                    (now - (session.leftAppAtMillis ?: now)) > 4_000L
                ) {
                    sessions.remove(packageName)
                    true to false
                } else {
                    session.leftAppAtMillis = null
                    false to false
                }
            }

            PermissionMode.WHILE_OPEN -> {
                val leftAt = session.leftAppAtMillis
                val graceMillis = settings.whileOpenExitGraceSeconds * 1_000L
                if (leftAt != null && (now - leftAt) > graceMillis) {
                    sessions.remove(packageName)
                    true to false
                } else {
                    session.leftAppAtMillis = null
                    false to false
                }
            }
        }
    }

    @Synchronized
    fun hasActiveTimedSession(packageName: String): Boolean {
        val s = sessions[packageName] ?: return false
        return s.mode == PermissionMode.TIMED_LIMIT && s.expiresAtMillis != Long.MAX_VALUE
    }

    @Synchronized
    fun onScreenTurnedOff(now: Long = System.currentTimeMillis()) {
        val iterator = sessions.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val s = entry.value
            if (s.mode == PermissionMode.WHILE_OPEN || now >= s.expiresAtMillis) {
                iterator.remove()
            } else {
                s.leftAppAtMillis = now
            }
        }
    }

    @Synchronized
    fun clearAllSessions() {
        sessions.clear()
        pendingLaunchPackage = null
        pendingLaunchStartedAt = 0L
        visibleInterventionPackage = null
    }
}
