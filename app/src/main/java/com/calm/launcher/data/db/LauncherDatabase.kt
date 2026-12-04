package com.calm.launcher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        PinnedEntity::class, OverrideEntity::class, CategoryEntity::class, AppCategoryEntity::class,
        LaunchStatEntity::class, SearchHistoryEntity::class, WidgetEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun pinnedDao(): PinnedDao
    abstract fun overrideDao(): OverrideDao
    abstract fun categoryDao(): CategoryDao
    abstract fun appCategoryDao(): AppCategoryDao
    abstract fun launchStatDao(): LaunchStatDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun widgetDao(): WidgetDao
}
