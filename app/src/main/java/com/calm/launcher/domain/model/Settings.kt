package com.calm.launcher.domain.model

enum class ThemeMode(val label: String) { SYSTEM("Follow system"), LIGHT("Pure white"), DARK_GREY("Dark grey"), BLACK("Pure black") }
enum class DrawerLayout(val label: String) { CHIPS("Category chips"), SECTIONS("Expandable sections"), ALPHABETICAL("Alphabetical list") }
enum class HomeAlignment(val label: String) { START("Left"), CENTER("Center"), END("Right") }
enum class HomeVertical(val label: String) { TOP("Top"), CENTER("Center"), BOTTOM("Bottom") }
enum class FontStyle(val label: String) { SANS("Sans-serif"), SERIF("Serif"), MONO("Monospace") }
enum class GestureAction(val label: String) {
    NONE("Do nothing"), DRAWER("App drawer"), SEARCH("Search"), NOTIFICATIONS("Notification shade"), SETTINGS("Launcher settings")
}
enum class GestureSensitivity(val label: String, val thresholdDp: Int) {
    LOW("Low (long swipe)", 140), MEDIUM("Medium", 90), HIGH("High (short swipe)", 55)
}
enum class IconShape(val label: String) { DEVICE("Device default"), CIRCLE("Circle"), ROUNDED("Rounded square"), SQUARE("Square") }
enum class WebEngine(val label: String, val urlTemplate: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s"),
}

data class LauncherSettings(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val accentColor: Int = 0xFF4F8BFF.toInt(),
    val fontStyle: FontStyle = FontStyle.SANS,
    val fontScale: Float = 1f,
    val reduceMotion: Boolean = false,
    // Home
    val iconSizeDp: Int = 44,
    val showLabels: Boolean = true,
    val itemSpacingDp: Int = 14,
    val homeAlignment: HomeAlignment = HomeAlignment.START,
    val homeVertical: HomeVertical = HomeVertical.BOTTOM,
    val showClock: Boolean = true,
    val showSearchPill: Boolean = true,
    val showFrequent: Boolean = true,
    val showRecent: Boolean = false,
    val homeSeeded: Boolean = false,
    // Drawer
    val drawerLayout: DrawerLayout = DrawerLayout.CHIPS,
    val lastCategory: String? = null,
    // Gestures
    val swipeUp: GestureAction = GestureAction.DRAWER,
    val swipeDown: GestureAction = GestureAction.NOTIFICATIONS,
    val doubleTap: GestureAction = GestureAction.NONE,
    val sensitivity: GestureSensitivity = GestureSensitivity.MEDIUM,
    val haptics: Boolean = true,
    val swipeLeft: GestureAction = GestureAction.NONE,
    val swipeRight: GestureAction = GestureAction.NONE,
    // Drawer extras
    val drawerGrid: Boolean = false,
    val drawerShowLabels: Boolean = true,
    // Icons
    val iconPack: String = "",
    val iconShape: IconShape = IconShape.DEVICE,
    // Notifications (all off until the user opts in and grants access)
    val notifPreviews: Boolean = false,
    val notifIndicators: Boolean = false,
    val notifMuted: Set<String> = emptySet(),
    // Search
    val searchContacts: Boolean = false,
    val searchSettings: Boolean = true,
    val searchWeb: Boolean = false,
    val webEngine: WebEngine = WebEngine.DUCKDUCKGO,
    val saveSearchHistory: Boolean = true,
)
