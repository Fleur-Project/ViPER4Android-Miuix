package com.llsl.viper4android.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.llsl.viper4android.data.model.CloudPresetSource
import kotlinx.coroutines.flow.Flow

@Dao
interface CloudPresetSourceDao {
    @Query("SELECT * FROM cloud_preset_sources")
    fun getAll(): Flow<List<CloudPresetSource>>

    @Query("SELECT * FROM cloud_preset_sources")
    suspend fun getAllList(): List<CloudPresetSource>

    @Query("SELECT * FROM cloud_preset_sources WHERE preset_id = :presetId")
    suspend fun getByPresetId(presetId: Long): CloudPresetSource?

    @Query("SELECT * FROM cloud_preset_sources WHERE source_path = :sourcePath")
    suspend fun getBySourcePath(sourcePath: String): List<CloudPresetSource>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(source: CloudPresetSource)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sources: List<CloudPresetSource>)

    @Query("DELETE FROM cloud_preset_sources WHERE preset_id = :presetId")
    suspend fun deleteByPresetId(presetId: Long)

    @Query("DELETE FROM cloud_preset_sources")
    suspend fun deleteAll()
}
