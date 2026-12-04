package com.calm.launcher.core.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings

/**
 * Opens the system notification shade. There is no public SDK API for this; the long-standing
 * approach is StatusBarManager via reflection (needs the normal EXPAND_STATUS_BAR permission).
 * It can fail on some OEM builds, so callers get a boolean instead of a crash.
 */
fun Context.expandNotificationShade(): Boolean = try {
    val service = getSystemService("statusbar") ?: return false
    Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(service)
    true
} catch (t: Throwable) {
    false
}

fun Context.openSettingsAction(action: String): Boolean = try {
    startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: ActivityNotFoundException) {
    false
} catch (e: SecurityException) {
    false
}

fun Context.openWeb(url: String): Boolean = try {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: ActivityNotFoundException) {
    false
}

@Suppress("DEPRECATION")
fun Context.isDefaultLauncher(): Boolean {
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
    return resolved?.activityInfo?.packageName == packageName
}

fun Context.openDefaultLauncherSettings(): Boolean =
    openSettingsAction(Settings.ACTION_HOME_SETTINGS) || openSettingsAction(Settings.ACTION_SETTINGS)

fun Context.isNotificationAccessGranted(): Boolean =
    androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)

fun Context.openNotificationAccessSettings(): Boolean =
    openSettingsAction(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
