package com.cadence.app.util

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.text.TextUtils
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.cadence.app.data.InstalledAppInfo
import com.cadence.app.service.AppInterceptorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object AppCatalogHelper {

    val PROTECTED_SYSTEM_PACKAGES = setOf(
        "com.android.settings",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.android.incallui",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.emergency",
        "com.google.android.apps.safetyhub",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller"
    )

    // Bounded thread-safe LruCache capped at 110 icons (~3.8 MB max RAM even with 300+ installed apps)
    private val iconCache = object : LruCache<String, ImageBitmap>(110) {}
    private val labelCache = ConcurrentHashMap<String, String>()

    fun isAccessibilityEnabledInSettings(context: Context): Boolean {
        val expectedComponent = ComponentName(context, AppInterceptorService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentStr = splitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentStr)
            if (enabledComponent != null && enabledComponent == expectedComponent) {
                return true
            }
        }
        return false
    }

    fun isAccessibilityServiceRunning(): Boolean {
        return AppInterceptorService.isServiceRunning()
    }

    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = synchronized(iconCache) {
        iconCache.get(packageName)
    }

    private fun putCachedIcon(packageName: String, bitmap: ImageBitmap) = synchronized(iconCache) {
        iconCache.put(packageName, bitmap)
    }

    fun resolveAppLabelFast(context: Context, packageName: String): String {
        return labelCache[packageName] ?: runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(packageName).also { labelCache[packageName] = it }
    }

    /**
     * Fast metadata-only catalog scan (~35ms even on budget phones).
     * App icons are decoded lazily on-demand only for visible rows!
     */
    suspend fun loadLaunchableApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val ownPackage = context.packageName

        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homePackages = queryActivitiesCompat(pm, homeIntent)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()

        val defaultDialer = runCatching {
            (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage
        }.getOrNull()

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = queryActivitiesCompat(pm, launcherIntent)

        val uniqueApps = LinkedHashMap<String, InstalledAppInfo>()
        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == ownPackage ||
                pkg in homePackages ||
                pkg in PROTECTED_SYSTEM_PACKAGES ||
                pkg == defaultDialer
            ) {
                continue
            }
            if (uniqueApps.containsKey(pkg)) continue

            val label = labelCache[pkg] ?: runCatching {
                ri.loadLabel(pm).toString().trim().ifEmpty { pkg }
            }.getOrDefault(pkg).also { labelCache[pkg] = it }

            uniqueApps[pkg] = InstalledAppInfo(
                packageName = pkg,
                appName = label,
                icon = getCachedIcon(pkg)
            )
        }

        uniqueApps.values.sortedBy { it.appName.lowercase() }
    }

    suspend fun loadAppIcon(context: Context, packageName: String): ImageBitmap? {
        getCachedIcon(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedIcon(packageName)?.let { return@withContext it }
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val iconPx = if (am?.isLowRamDevice == true) 76 else 96
            runCatching {
                drawableToSquareBitmap(context.packageManager.getApplicationIcon(packageName), sizePx = iconPx)
            }.getOrNull()?.also { putCachedIcon(packageName, it) }
        }
    }

    private fun queryActivitiesCompat(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

    private fun drawableToSquareBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: sizePx
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: sizePx

        val scale = minOf(sizePx.toFloat() / intrinsicW, sizePx.toFloat() / intrinsicH)
        val drawW = (intrinsicW * scale).toInt().coerceAtLeast(1)
        val drawH = (intrinsicH * scale).toInt().coerceAtLeast(1)
        val left = (sizePx - drawW) / 2
        val top = (sizePx - drawH) / 2

        val oldBounds = Rect(drawable.bounds)
        drawable.setBounds(left, top, left + drawW, top + drawH)
        drawable.draw(canvas)
        drawable.bounds = oldBounds
        return bitmap.asImageBitmap()
    }
}
