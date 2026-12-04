package com.calm.launcher.data.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.MediaStore
import com.calm.launcher.domain.model.AppInfo
import com.calm.launcher.domain.model.AppShortcut
import com.calm.launcher.domain.repository.AppsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val icons: IconLoader,
) : AppsRepository {

    private val launcherApps: LauncherApps = context.getSystemService(LauncherApps::class.java)
    private val user: UserHandle = Process.myUserHandle()

    /**
     * Event-driven: LauncherApps.Callback fires on install/update/removal, so there is no polling.
     * The callback is only registered while something collects this flow.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val apps: Flow<List<AppInfo>> = callbackFlow<Unit> {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackageAdded(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackageChanged(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { trySend(Unit) }
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { trySend(Unit) }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        trySend(Unit)
        awaitClose { launcherApps.unregisterCallback(callback) }
    }
        .conflate()
        .mapLatest { load() }
        .flowOn(Dispatchers.IO)

    @Suppress("DEPRECATION")
    private fun load(): List<AppInfo> {
        icons.clear()
        return launcherApps.getActivityList(null, user)
            .asSequence()
            .filter { it.componentName.packageName != context.packageName }
            .distinctBy { it.componentName.packageName }
            .map {
                val label = it.label?.toString().orEmpty().ifBlank { it.componentName.packageName }
                AppInfo(
                    packageName = it.componentName.packageName,
                    activityName = it.componentName.className,
                    label = label,
                    systemCategory = it.applicationInfo.category,
                    isGame = (it.applicationInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0,
                )
            }
            .toList()
    }

    override fun launch(app: AppInfo): Boolean = try {
        launcherApps.startMainActivity(ComponentName(app.packageName, app.activityName), user, null, null)
        true
    } catch (e: Exception) {
        false
    }

    override suspend fun shortcuts(packageName: String): List<AppShortcut> = withContext(Dispatchers.IO) {
        try {
            // Only the default home app may read shortcuts; otherwise this returns nothing.
            if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
            val query = LauncherApps.ShortcutQuery()
                .setPackage(packageName)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            launcherApps.getShortcuts(query, user).orEmpty()
                .filter { it.isEnabled }
                .take(5)
                .map { AppShortcut(it.id, packageName, (it.shortLabel ?: it.id).toString()) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override fun startShortcut(shortcut: AppShortcut): Boolean = try {
        launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, user)
        true
    } catch (e: Exception) {
        false
    }

    override fun openAppInfo(app: AppInfo): Boolean = try {
        launcherApps.startAppDetailsActivity(ComponentName(app.packageName, app.activityName), user, null, null)
        true
    } catch (e: Exception) {
        false
    }

    override fun uninstall(packageName: String): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (e: Exception) {
        false
    }

    override fun defaultAppPackages(): List<String> {
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:")),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE),
        )
        return intents
            .mapNotNull { pm.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }
            .filter { it != "android" && it != context.packageName }
            .distinct()
    }
}
