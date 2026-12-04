package com.calm.launcher.di

import android.content.Context
import androidx.room.Room
import com.calm.launcher.core.common.ApplicationScope
import com.calm.launcher.data.apps.AppsRepositoryImpl
import com.calm.launcher.data.db.LauncherDatabase
import com.calm.launcher.data.prefs.SettingsRepositoryImpl
import com.calm.launcher.data.userdata.UserDataRepositoryImpl
import com.calm.launcher.data.contacts.ContactsRepositoryImpl
import com.calm.launcher.data.notifications.NotificationsRepositoryImpl
import com.calm.launcher.domain.repository.AppsRepository
import com.calm.launcher.domain.repository.ContactsRepository
import com.calm.launcher.domain.repository.NotificationsRepository
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds abstract fun apps(impl: AppsRepositoryImpl): AppsRepository
    @Binds abstract fun userData(impl: UserDataRepositoryImpl): UserDataRepository
    @Binds abstract fun settings(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds abstract fun notifications(impl: NotificationsRepositoryImpl): NotificationsRepository
    @Binds abstract fun contacts(impl: ContactsRepositoryImpl): ContactsRepository
}

@Module
@InstallIn(SingletonComponent::class)
object ProvidersModule {
    @Provides @Singleton @ApplicationScope
    fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): LauncherDatabase =
        Room.databaseBuilder(context, LauncherDatabase::class.java, "launcher.db")
            .fallbackToDestructiveMigrationFrom(1) // v1 was an unreleased preview schema
            .build()

    @Provides fun pinnedDao(db: LauncherDatabase) = db.pinnedDao()
    @Provides fun overrideDao(db: LauncherDatabase) = db.overrideDao()
    @Provides fun launchStatDao(db: LauncherDatabase) = db.launchStatDao()
    @Provides fun searchHistoryDao(db: LauncherDatabase) = db.searchHistoryDao()
    @Provides fun categoryDao(db: LauncherDatabase) = db.categoryDao()
    @Provides fun appCategoryDao(db: LauncherDatabase) = db.appCategoryDao()
    @Provides fun widgetDao(db: LauncherDatabase) = db.widgetDao()
}
