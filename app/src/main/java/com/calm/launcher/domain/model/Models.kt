package com.calm.launcher.domain.model

/** Built-in categories. Their enum names are the ids of the seeded, editable [CategoryDef] rows. */
enum class AppCategory(val label: String, val icon: String) {
    COMMUNICATION("Communication", "💬"),
    SOCIAL("Social", "👥"),
    PRODUCTIVITY("Productivity", "📝"),
    ENTERTAINMENT("Entertainment", "🎬"),
    GAMES("Games", "🎮"),
    FINANCE("Finance", "💳"),
    SHOPPING("Shopping", "🛒"),
    PHOTOGRAPHY("Photography", "📷"),
    TRAVEL("Travel", "✈"),
    NAVIGATION("Navigation", "🧭"),
    TOOLS("Tools", "🔧"),
    HEALTH_FITNESS("Health & Fitness", "❤"),
    EDUCATION("Education", "🎓"),
    OTHER("Other", "•");

    companion object {
        fun fromName(name: String?): AppCategory? = entries.firstOrNull { it.name == name }
    }
}

/** A user-visible category (built-in or custom). */
data class CategoryDef(
    val id: String,
    val name: String,
    val icon: String,
    val color: Int?,
    val position: Int,
    val builtIn: Boolean,
)

const val UNCATEGORIZED_ID = "__uncategorized__"

/** A launchable app as reported by Android. Primitives only, so the domain stays platform-free. */
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    /** android.content.pm.ApplicationInfo.category, or -1 if undefined. */
    val systemCategory: Int,
    val isGame: Boolean,
)

/** An app plus the launcher's classification of it (may belong to several categories, or none). */
data class AppEntry(
    val app: AppInfo,
    val categoryIds: Set<String>,
    val categoryOverridden: Boolean,
) {
    val packageName: String get() = app.packageName
}

data class Catalog(
    val visible: List<AppEntry> = emptyList(),
    val hidden: List<AppEntry> = emptyList(),
    val categories: List<CategoryDef> = emptyList(),
)

data class AppShortcut(val id: String, val packageName: String, val label: String)

/** [categoryIds] null = automatic; empty = deliberately uncategorised; otherwise the chosen categories. */
data class AppOverride(val packageName: String, val categoryIds: Set<String>?, val hidden: Boolean)

data class LaunchStat(val packageName: String, val count: Int, val lastLaunch: Long)

/** A deep link into Android system settings, searchable by title and keywords. */
data class SettingsShortcut(val id: String, val title: String, val keywords: String, val action: String)

data class ContactResult(val id: Long, val lookupKey: String, val name: String)

data class NotificationAction(val index: Int, val title: String, val isReply: Boolean)

/** In-memory only; never persisted or transmitted. */
data class NotificationItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val time: Long,
    val clearable: Boolean,
    val contentHidden: Boolean,
    val actions: List<NotificationAction>,
)

data class AppNotifications(val packageName: String, val items: List<NotificationItem>)

data class WidgetPlacement(val appWidgetId: Int, val provider: String, val position: Int, val heightDp: Int)

data class IconPackInfo(val packageName: String, val label: String)
