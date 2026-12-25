package com.llsl.viper4android.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cloud_preset_sources",
    indices = [Index(value = ["source_path"])],
)
data class CloudPresetSource(
    @PrimaryKey
    @ColumnInfo(name = "preset_id")
    val presetId: Long,
    @ColumnInfo(name = "source_path")
    val sourcePath: String,
    @ColumnInfo(name = "source_revision")
    val sourceRevision: String,
    @ColumnInfo(name = "last_imported_json")
    val lastImportedJson: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
)
