package com.calm.launcher.data.backup

import com.calm.launcher.domain.model.AppOverride
import com.calm.launcher.domain.model.CategoryDef
import com.calm.launcher.domain.repository.SettingsRepository
import com.calm.launcher.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports/imports settings, pinned apps, categories (incl. custom ones) and per-app category/hidden
 * overrides as a small JSON file. Never includes launch history, search history or notification data.
 * Widgets are not included: Android widget ids are only valid on the device that allocated them.
 */
@Singleton
class BackupManager @Inject constructor(
    private val settings: SettingsRepository,
    private val userData: UserDataRepository,
) {
    suspend fun export(): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("settings", JSONObject(settings.exportRaw()))
        root.put("pinned", JSONArray(userData.pinned.first()))

        val categories = JSONArray()
        userData.categories.first().forEach { c ->
            categories.put(
                JSONObject().put("id", c.id).put("name", c.name).put("icon", c.icon)
                    .put("color", c.color ?: JSONObject.NULL).put("position", c.position).put("builtIn", c.builtIn)
            )
        }
        root.put("categories", categories)

        val overrides = JSONArray()
        userData.overrides.first().values.forEach { o ->
            overrides.put(
                JSONObject().put("package", o.packageName)
                    .put("categories", o.categoryIds?.let { JSONArray(it.toList()) } ?: JSONObject.NULL)
                    .put("hidden", o.hidden)
            )
        }
        root.put("overrides", overrides)
        return root.toString(2)
    }

    /** Accepts versions 1 (single category per app, no category list) and 2. Throws IllegalArgumentException if invalid. */
    suspend fun import(json: String) {
        val root = try { JSONObject(json) } catch (e: Exception) { throw IllegalArgumentException("Not a valid backup file") }
        val version = root.optInt("version", -1)
        require(version == 1 || version == VERSION) { "Unsupported backup version" }

        val rawSettings = mutableMapOf<String, Any>()
        root.optJSONObject("settings")?.let { s ->
            s.keys().forEach { key -> s.opt(key)?.takeIf { it != JSONObject.NULL }?.let { rawSettings[key] = it } }
        }
        val pinned = root.optJSONArray("pinned")
            ?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotBlank() } } }.orEmpty()

        val categories = root.optJSONArray("categories")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                CategoryDef(
                    id = id, name = name.take(40), icon = o.optString("icon", "•").take(8),
                    color = if (o.isNull("color")) null else o.optInt("color"),
                    position = o.optInt("position", i), builtIn = o.optBoolean("builtIn", false),
                )
            }
        }

        val overrides = root.optJSONArray("overrides")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val pkg = o.optString("package").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val ids: Set<String>? = when {
                    o.optJSONArray("categories") != null -> o.getJSONArray("categories").let { arr -> (0 until arr.length()).map { arr.getString(it) }.toSet() }
                    !o.isNull("category") && o.optString("category").isNotBlank() -> setOf(o.getString("category")) // v1
                    else -> null
                }
                AppOverride(pkg, ids, o.optBoolean("hidden", false))
            }
        }.orEmpty()

        settings.importRaw(rawSettings)
        userData.replacePinned(pinned)
        if (categories != null) userData.replaceCategories(categories)
        userData.replaceOverrides(overrides)
    }

    private companion object {
        const val VERSION = 2
    }
}
