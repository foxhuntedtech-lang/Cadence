package com.cadence.app.config

import android.net.Uri
import android.os.Build

/**
 * Official Open Source, PayPal Donation & GitHub Feedback links for Cadence.
 */
object ProjectLinks {
    const val PAYPAL_DONATE_URL = "https://paypal.me/able0n"
    const val GITHUB_REPO_URL = "https://github.com/foxhuntedtech-lang/Cadence"
    const val LICENSE_NAME = "GPL-3.0"

    fun buildFeedbackUrl(appVersion: String = "1.2.0"): String {
        val deviceInfo = "Cadence v$appVersion · Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}"
        val encodedEnv = Uri.encode(deviceInfo)
        return "$GITHUB_REPO_URL/issues/new?template=feedback.yml&environment=$encodedEnv"
    }
}
