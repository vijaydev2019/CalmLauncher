package com.calm.launcher.domain.usecase

import com.calm.launcher.core.common.ApplicationScope
import com.calm.launcher.domain.model.AppEntry
import com.calm.launcher.domain.model.Catalog
import com.calm.launcher.domain.repository.AppsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import javax.inject.Inject
import javax.inject.Singleton

/** Single shared stream of "installed apps + user overrides + categories = classified, sorted catalog". */
@Singleton
class ObserveCatalogUseCase @Inject constructor(
    apps: AppsRepository,
    userData: UserDataRepository,
    @ApplicationScope scope: CoroutineScope,
) {
    val catalog: SharedFlow<Catalog> = combine(apps.apps, userData.overrides, userData.categories) { list, overrides, categories ->
        val validIds = categories.map { it.id }.toSet()
        val entries = list.map { app ->
            val o = overrides[app.packageName]
            val auto = AppCategorizer.categorize(app.packageName, app.label, app.systemCategory, app.isGame).name
            AppEntry(app, CategoryResolver.resolve(auto, o?.categoryIds, validIds), o?.categoryIds != null) to (o?.hidden == true)
        }.sortedBy { it.first.app.label.lowercase() }
        Catalog(
            visible = entries.filter { !it.second }.map { it.first },
            hidden = entries.filter { it.second }.map { it.first },
            categories = categories,
        )
    }
        .flowOn(Dispatchers.Default)
        .shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)
}
