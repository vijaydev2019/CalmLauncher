package com.calm.launcher.data.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.calm.launcher.data.db.WidgetDao
import com.calm.launcher.data.db.WidgetEntity
import com.calm.launcher.domain.model.WidgetPlacement
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Hosts Android app widgets and persists which ones the user placed, in what order and at what height. */
@Singleton
class WidgetHostManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: WidgetDao,
) {
    private val manager = AppWidgetManager.getInstance(context)
    private val host = AppWidgetHost(context, HOST_ID)
    private val density = context.resources.displayMetrics.density

    val placements: Flow<List<WidgetPlacement>> = dao.observe().map { rows ->
        rows.map { WidgetPlacement(it.appWidgetId, it.provider, it.position, it.heightDp) }
    }

    fun startListening() { try { host.startListening() } catch (e: Exception) { /* widget service unavailable */ } }
    fun stopListening() { try { host.stopListening() } catch (e: Exception) { } }

    fun providers(): List<AppWidgetProviderInfo> = manager.installedProviders
        .filter { (it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0 }
        .sortedBy { it.loadLabel(context.packageManager).lowercase() }

    fun providerLabel(info: AppWidgetProviderInfo): String = info.loadLabel(context.packageManager)

    fun appLabel(info: AppWidgetProviderInfo): String = try {
        context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(info.provider.packageName, 0)).toString()
    } catch (e: Exception) {
        info.provider.packageName
    }

    /** Approximate size in home-screen cells, using the standard (dp + 30) / 70 formula. */
    fun cells(sizePx: Int): Int = (((sizePx / density) + 30) / 70).toInt().coerceAtLeast(1)

    fun allocateId(): Int = host.allocateAppWidgetId()
    fun release(id: Int) { try { host.deleteAppWidgetId(id) } catch (e: Exception) { } }

    fun bindIfAllowed(id: Int, provider: ComponentName): Boolean = manager.bindAppWidgetIdIfAllowed(id, provider)

    fun bindIntent(id: Int, provider: ComponentName): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)

    fun configureIntent(info: AppWidgetProviderInfo, id: Int): Intent? = info.configure?.let {
        Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setComponent(it).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
    }

    suspend fun place(id: Int, provider: ComponentName) {
        val info = manager.getAppWidgetInfo(id)
        val height = info?.let { (it.minHeight / density).toInt() }?.coerceIn(80, 400) ?: 160
        dao.insert(WidgetEntity(id, provider.flattenToString(), dao.maxPosition() + 1, height))
    }

    suspend fun remove(id: Int) { dao.delete(id); release(id) }
    suspend fun setHeight(id: Int, heightDp: Int) = dao.setHeight(id, heightDp)
    suspend fun reorder(ids: List<Int>) = dao.reorder(ids)

    /** Drops placements whose widget is gone (provider uninstalled, host data cleared). */
    suspend fun pruneInvalid() {
        dao.getAll().filter { manager.getAppWidgetInfo(it.appWidgetId) == null }.forEach { dao.delete(it.appWidgetId); release(it.appWidgetId) }
    }

    fun labelFor(placement: WidgetPlacement): String {
        val info = manager.getAppWidgetInfo(placement.appWidgetId) ?: return placement.provider
        return "${providerLabel(info)} · ${appLabel(info)}"
    }

    fun createView(viewContext: Context, id: Int): AppWidgetHostView? {
        val info = manager.getAppWidgetInfo(id) ?: return null
        return try { host.createView(viewContext, id, info) } catch (e: Exception) { null }
    }

    private companion object {
        const val HOST_ID = 0x4341 // "CA"
    }
}
