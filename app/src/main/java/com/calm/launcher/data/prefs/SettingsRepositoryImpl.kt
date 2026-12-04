package com.calm.launcher.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.calm.launcher.domain.model.*
import com.calm.launcher.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_settings")

private object K {
    val theme = stringPreferencesKey("theme_mode")
    val dynamic = booleanPreferencesKey("dynamic_color")
    val accent = intPreferencesKey("accent_color")
    val font = stringPreferencesKey("font_style")
    val fontScale = floatPreferencesKey("font_scale")
    val reduceMotion = booleanPreferencesKey("reduce_motion")
    val iconSize = intPreferencesKey("icon_size_dp")
    val showLabels = booleanPreferencesKey("show_labels")
    val spacing = intPreferencesKey("item_spacing_dp")
    val hAlign = stringPreferencesKey("home_alignment")
    val vAlign = stringPreferencesKey("home_vertical")
    val showClock = booleanPreferencesKey("show_clock")
    val showSearchPill = booleanPreferencesKey("show_search_pill")
    val showFrequent = booleanPreferencesKey("show_frequent")
    val showRecent = booleanPreferencesKey("show_recent")
    val seeded = booleanPreferencesKey("home_seeded")
    val drawerLayout = stringPreferencesKey("drawer_layout")
    val lastCategory = stringPreferencesKey("last_category")
    val swipeUp = stringPreferencesKey("swipe_up")
    val swipeDown = stringPreferencesKey("swipe_down")
    val doubleTap = stringPreferencesKey("double_tap")
    val sensitivity = stringPreferencesKey("gesture_sensitivity")
    val haptics = booleanPreferencesKey("haptics")
    val searchSettings = booleanPreferencesKey("search_settings")
    val searchWeb = booleanPreferencesKey("search_web")
    val webEngine = stringPreferencesKey("web_engine")
    val saveHistory = booleanPreferencesKey("save_search_history")

    val swipeLeft = stringPreferencesKey("swipe_left")
    val swipeRight = stringPreferencesKey("swipe_right")
    val drawerGrid = booleanPreferencesKey("drawer_grid")
    val drawerLabels = booleanPreferencesKey("drawer_show_labels")
    val iconPack = stringPreferencesKey("icon_pack")
    val iconShape = stringPreferencesKey("icon_shape")
    val notifPreviews = booleanPreferencesKey("notif_previews")
    val notifIndicators = booleanPreferencesKey("notif_indicators")
    val notifMuted = stringPreferencesKey("notif_muted")
    val searchContacts = booleanPreferencesKey("search_contacts")

    val bools = listOf(drawerGrid, drawerLabels, notifPreviews, notifIndicators, searchContacts, dynamic, reduceMotion, showLabels, showClock, showSearchPill, showFrequent, showRecent, seeded, haptics, searchSettings, searchWeb, saveHistory).associateBy { it.name }
    val ints = listOf(accent, iconSize, spacing).associateBy { it.name }
    val floats = listOf(fontScale).associateBy { it.name }
    val strings = listOf(swipeLeft, swipeRight, iconPack, iconShape, notifMuted, theme, font, hAlign, vAlign, drawerLayout, lastCategory, swipeUp, swipeDown, doubleTap, sensitivity, webEngine).associateBy { it.name }
}

private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E {
    val stored = this[key] ?: return default
    return enumValues<E>().firstOrNull { it.name == stored } ?: default
}

private fun Preferences.toSettings(): LauncherSettings {
    val d = LauncherSettings()
    return LauncherSettings(
        themeMode = enumOr(K.theme, d.themeMode),
        dynamicColor = this[K.dynamic] ?: d.dynamicColor,
        accentColor = this[K.accent] ?: d.accentColor,
        fontStyle = enumOr(K.font, d.fontStyle),
        fontScale = (this[K.fontScale] ?: d.fontScale).coerceIn(0.8f, 1.4f),
        reduceMotion = this[K.reduceMotion] ?: d.reduceMotion,
        iconSizeDp = (this[K.iconSize] ?: d.iconSizeDp).coerceIn(28, 64),
        showLabels = this[K.showLabels] ?: d.showLabels,
        itemSpacingDp = (this[K.spacing] ?: d.itemSpacingDp).coerceIn(0, 40),
        homeAlignment = enumOr(K.hAlign, d.homeAlignment),
        homeVertical = enumOr(K.vAlign, d.homeVertical),
        showClock = this[K.showClock] ?: d.showClock,
        showSearchPill = this[K.showSearchPill] ?: d.showSearchPill,
        showFrequent = this[K.showFrequent] ?: d.showFrequent,
        showRecent = this[K.showRecent] ?: d.showRecent,
        homeSeeded = this[K.seeded] ?: d.homeSeeded,
        drawerLayout = enumOr(K.drawerLayout, d.drawerLayout),
        lastCategory = this[K.lastCategory],
        swipeUp = enumOr(K.swipeUp, d.swipeUp),
        swipeDown = enumOr(K.swipeDown, d.swipeDown),
        doubleTap = enumOr(K.doubleTap, d.doubleTap),
        sensitivity = enumOr(K.sensitivity, d.sensitivity),
        haptics = this[K.haptics] ?: d.haptics,
        swipeLeft = enumOr(K.swipeLeft, d.swipeLeft),
        swipeRight = enumOr(K.swipeRight, d.swipeRight),
        drawerGrid = this[K.drawerGrid] ?: d.drawerGrid,
        drawerShowLabels = this[K.drawerLabels] ?: d.drawerShowLabels,
        iconPack = this[K.iconPack].orEmpty(),
        iconShape = enumOr(K.iconShape, d.iconShape),
        notifPreviews = this[K.notifPreviews] ?: d.notifPreviews,
        notifIndicators = this[K.notifIndicators] ?: d.notifIndicators,
        notifMuted = this[K.notifMuted].orEmpty().split(',').filter { it.isNotBlank() }.toSet(),
        searchContacts = this[K.searchContacts] ?: d.searchContacts,
        searchSettings = this[K.searchSettings] ?: d.searchSettings,
        searchWeb = this[K.searchWeb] ?: d.searchWeb,
        webEngine = enumOr(K.webEngine, d.webEngine),
        saveSearchHistory = this[K.saveHistory] ?: d.saveSearchHistory,
    )
}

private fun MutablePreferences.write(s: LauncherSettings) {
    this[K.theme] = s.themeMode.name
    this[K.dynamic] = s.dynamicColor
    this[K.accent] = s.accentColor
    this[K.font] = s.fontStyle.name
    this[K.fontScale] = s.fontScale
    this[K.reduceMotion] = s.reduceMotion
    this[K.iconSize] = s.iconSizeDp
    this[K.showLabels] = s.showLabels
    this[K.spacing] = s.itemSpacingDp
    this[K.hAlign] = s.homeAlignment.name
    this[K.vAlign] = s.homeVertical.name
    this[K.showClock] = s.showClock
    this[K.showSearchPill] = s.showSearchPill
    this[K.showFrequent] = s.showFrequent
    this[K.showRecent] = s.showRecent
    this[K.seeded] = s.homeSeeded
    this[K.drawerLayout] = s.drawerLayout.name
    if (s.lastCategory != null) this[K.lastCategory] = s.lastCategory else remove(K.lastCategory)
    this[K.swipeUp] = s.swipeUp.name
    this[K.swipeDown] = s.swipeDown.name
    this[K.doubleTap] = s.doubleTap.name
    this[K.sensitivity] = s.sensitivity.name
    this[K.haptics] = s.haptics
    this[K.swipeLeft] = s.swipeLeft.name
    this[K.swipeRight] = s.swipeRight.name
    this[K.drawerGrid] = s.drawerGrid
    this[K.drawerLabels] = s.drawerShowLabels
    this[K.iconPack] = s.iconPack
    this[K.iconShape] = s.iconShape.name
    this[K.notifPreviews] = s.notifPreviews
    this[K.notifIndicators] = s.notifIndicators
    this[K.notifMuted] = s.notifMuted.sorted().joinToString(",")
    this[K.searchContacts] = s.searchContacts
    this[K.searchSettings] = s.searchSettings
    this[K.searchWeb] = s.searchWeb
    this[K.webEngine] = s.webEngine.name
    this[K.saveHistory] = s.saveSearchHistory
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : SettingsRepository {
    private val store = context.settingsStore

    override val settings: Flow<LauncherSettings> = store.data.map { it.toSettings() }

    override suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        store.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    override suspend fun exportRaw(): Map<String, Any> =
        store.data.first().asMap().entries.associate { it.key.name to it.value }

    /** Only whitelisted keys of the expected type are accepted, so a malformed backup can't corrupt state. */
    override suspend fun importRaw(values: Map<String, Any>) {
        store.edit { prefs ->
            prefs.clear()
            for ((name, v) in values) {
                K.bools[name]?.let { key -> (v as? Boolean)?.let { prefs[key] = it } }
                K.ints[name]?.let { key -> (v as? Number)?.let { prefs[key] = it.toInt() } }
                K.floats[name]?.let { key -> (v as? Number)?.let { prefs[key] = it.toFloat() } }
                K.strings[name]?.let { key -> (v as? String)?.let { prefs[key] = it } }
            }
            // Re-normalise through the typed model (clamps ranges, drops invalid enum values).
            prefs.write(prefs.toSettings())
        }
    }
}
