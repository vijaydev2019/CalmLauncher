package com.calm.launcher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PinnedDao {
    @Query("SELECT * FROM pinned ORDER BY position ASC")
    abstract fun observe(): Flow<List<PinnedEntity>>

    @Query("SELECT * FROM pinned ORDER BY position ASC")
    abstract suspend fun getAll(): List<PinnedEntity>

    @Query("SELECT COUNT(*) FROM pinned WHERE packageName = :pkg")
    abstract suspend fun count(pkg: String): Int

    @Query("SELECT COALESCE(MAX(position), -1) FROM pinned")
    abstract suspend fun maxPosition(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(entity: PinnedEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(entities: List<PinnedEntity>)

    @Query("DELETE FROM pinned WHERE packageName = :pkg")
    abstract suspend fun delete(pkg: String)

    @Query("DELETE FROM pinned")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun pin(pkg: String) {
        if (count(pkg) == 0) insert(PinnedEntity(pkg, maxPosition() + 1))
    }

    @Transaction
    open suspend fun replaceAll(entities: List<PinnedEntity>) {
        deleteAll()
        insertAll(entities)
    }
}

@Dao
abstract class OverrideDao {
    @Query("SELECT * FROM overrides")
    abstract fun observe(): Flow<List<OverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(entity: OverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(entities: List<OverrideEntity>)

    @Query("DELETE FROM overrides WHERE packageName = :pkg")
    abstract suspend fun delete(pkg: String)

    @Query("DELETE FROM overrides")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(entities: List<OverrideEntity>) {
        deleteAll()
        insertAll(entities)
    }
}

@Dao
abstract class CategoryDao {
    @Query("SELECT * FROM categories ORDER BY position ASC")
    abstract fun observe(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    abstract suspend fun get(id: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    abstract suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(position), -1) FROM categories")
    abstract suspend fun maxPosition(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(entity: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(entities: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    abstract suspend fun delete(id: String)

    @Query("DELETE FROM categories WHERE builtIn = 0")
    abstract suspend fun deleteCustom()

    @Query("UPDATE categories SET position = :position WHERE id = :id")
    abstract suspend fun setPosition(id: String, position: Int)

    @Transaction
    open suspend fun reorder(ids: List<String>) {
        ids.forEachIndexed { index, id -> setPosition(id, index) }
    }

    @Transaction
    open suspend fun resetTo(defaults: List<CategoryEntity>) {
        deleteCustom()
        upsertAll(defaults)
    }
}

@Dao
abstract class AppCategoryDao {
    @Query("SELECT * FROM app_categories")
    abstract fun observe(): Flow<List<AppCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(rows: List<AppCategoryEntity>)

    @Query("DELETE FROM app_categories WHERE packageName = :pkg")
    abstract suspend fun deleteForApp(pkg: String)

    @Query("DELETE FROM app_categories WHERE categoryId = :categoryId")
    abstract suspend fun deleteForCategory(categoryId: String)

    @Query("DELETE FROM app_categories")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun setForApp(pkg: String, ids: Set<String>?) {
        deleteForApp(pkg)
        if (ids != null) {
            val rows = if (ids.isEmpty()) listOf(AppCategoryEntity(pkg, "")) else ids.map { AppCategoryEntity(pkg, it) }
            insertAll(rows)
        }
    }

    @Transaction
    open suspend fun replaceAll(rows: List<AppCategoryEntity>) {
        deleteAll()
        insertAll(rows)
    }
}

@Dao
abstract class WidgetDao {
    @Query("SELECT * FROM widgets ORDER BY position ASC")
    abstract fun observe(): Flow<List<WidgetEntity>>

    @Query("SELECT * FROM widgets ORDER BY position ASC")
    abstract suspend fun getAll(): List<WidgetEntity>

    @Query("SELECT COALESCE(MAX(position), -1) FROM widgets")
    abstract suspend fun maxPosition(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(entity: WidgetEntity)

    @Query("DELETE FROM widgets WHERE appWidgetId = :id")
    abstract suspend fun delete(id: Int)

    @Query("UPDATE widgets SET heightDp = :height WHERE appWidgetId = :id")
    abstract suspend fun setHeight(id: Int, height: Int)

    @Query("UPDATE widgets SET position = :position WHERE appWidgetId = :id")
    abstract suspend fun setPosition(id: Int, position: Int)

    @Transaction
    open suspend fun reorder(ids: List<Int>) {
        ids.forEachIndexed { index, id -> setPosition(id, index) }
    }
}

@Dao
abstract class LaunchStatDao {
    @Query("SELECT * FROM launch_stats")
    abstract fun observe(): Flow<List<LaunchStatEntity>>

    @Query("SELECT * FROM launch_stats WHERE packageName = :pkg")
    abstract suspend fun get(pkg: String): LaunchStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(entity: LaunchStatEntity)

    @Transaction
    open suspend fun record(pkg: String, now: Long) {
        val current = get(pkg)
        upsert(LaunchStatEntity(pkg, (current?.launchCount ?: 0) + 1, now))
    }
}

@Dao
abstract class SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT :limit")
    abstract fun observeRecent(limit: Int): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE text = :text")
    abstract suspend fun delete(text: String)

    @Query("DELETE FROM search_history")
    abstract suspend fun clear()

    @Query("DELETE FROM search_history WHERE text NOT IN (SELECT text FROM search_history ORDER BY timestamp DESC LIMIT :keep)")
    abstract suspend fun trim(keep: Int)

    @Transaction
    open suspend fun add(text: String, now: Long, keep: Int) {
        upsert(SearchHistoryEntity(text, now))
        trim(keep)
    }
}
