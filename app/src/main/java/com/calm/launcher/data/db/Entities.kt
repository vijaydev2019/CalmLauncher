package com.calm.launcher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pinned")
data class PinnedEntity(@PrimaryKey val packageName: String, val position: Int)

/** Only the hidden flag lives here; category assignments are in [AppCategoryEntity]. */
@Entity(tableName = "overrides")
data class OverrideEntity(@PrimaryKey val packageName: String, val hidden: Boolean)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val color: Int?,
    val position: Int,
    val builtIn: Boolean,
    /** Built-in categories are never physically deleted, so they can be restored. */
    val deleted: Boolean,
)

/** categoryId == "" means "explicitly in no category". No rows for an app means automatic. */
@Entity(tableName = "app_categories", primaryKeys = ["packageName", "categoryId"])
data class AppCategoryEntity(val packageName: String, val categoryId: String)

@Entity(tableName = "launch_stats")
data class LaunchStatEntity(@PrimaryKey val packageName: String, val launchCount: Int, val lastLaunch: Long)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(@PrimaryKey val text: String, val timestamp: Long)

@Entity(tableName = "widgets")
data class WidgetEntity(@PrimaryKey val appWidgetId: Int, val provider: String, val position: Int, val heightDp: Int)
