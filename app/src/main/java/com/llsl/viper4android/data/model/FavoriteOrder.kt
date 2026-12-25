package com.llsl.viper4android.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_orders")
data class FavoriteOrder(
    @PrimaryKey
    @ColumnInfo(name = "device_id")
    val deviceId: String,
    @ColumnInfo(name = "preset_ids_json")
    val presetIdsJson: String,
)
