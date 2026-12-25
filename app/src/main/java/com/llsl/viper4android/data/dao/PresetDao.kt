package com.llsl.viper4android.data.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.llsl.viper4android.data.model.Preset
import kotlinx.coroutines.flow.Flow

data class PresetMeta(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,
)

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY name COLLATE NOCASE ASC")
    fun getAll(): Flow<List<Preset>>

    @Query("SELECT * FROM presets WHERE is_favorite = 1 ORDER BY name COLLATE NOCASE ASC")
    fun getFavorites(): Flow<List<Preset>>

    @Query("SELECT * FROM presets WHERE is_favorite = 1 ORDER BY name COLLATE NOCASE ASC")
    suspend fun getFavoritesList(): List<Preset>

    @Query("UPDATE presets SET is_favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(
        id: Long,
        favorite: Boolean,
    )

    @Query("SELECT id, name, created_at, is_favorite FROM presets")
    suspend fun getAllMeta(): List<PresetMeta>

    @Query("SELECT * FROM presets WHERE id = :id")
    suspend fun getById(id: Long): Preset?

    @Query("SELECT * FROM presets WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Preset?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: Preset): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<Preset>): List<Long>

    @Update
    suspend fun update(preset: Preset)

    @Update
    suspend fun updateAll(presets: List<Preset>)

    @Transaction
    suspend fun upsertBatch(
        toInsert: List<Preset>,
        toUpdate: List<Preset>,
    ): List<Long> {
        val insertedIds = if (toInsert.isNotEmpty()) insertAll(toInsert) else emptyList()
        if (toUpdate.isNotEmpty()) updateAll(toUpdate)
        return insertedIds
    }

    @Delete
    suspend fun delete(preset: Preset)

    @Query("DELETE FROM presets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM presets")
    suspend fun deleteAll()
}
