package com.llsl.viper4android.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.llsl.viper4android.data.model.FavoriteOrder
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteOrderDao {
    @Query("SELECT * FROM favorite_orders")
    fun getAll(): Flow<List<FavoriteOrder>>

    @Query("SELECT * FROM favorite_orders")
    suspend fun getAllList(): List<FavoriteOrder>

    @Query("SELECT * FROM favorite_orders WHERE device_id = :deviceId")
    suspend fun getByDeviceId(deviceId: String): FavoriteOrder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(order: FavoriteOrder)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(orders: List<FavoriteOrder>)

    @Transaction
    suspend fun migrateDeviceId(
        legacyId: String,
        deviceId: String,
    ) {
        if (legacyId == deviceId) return
        val existing = getByDeviceId(legacyId) ?: return
        if (getByDeviceId(deviceId) == null) {
            upsert(existing.copy(deviceId = deviceId))
        }
        deleteByDeviceId(legacyId)
    }

    @Query("DELETE FROM favorite_orders WHERE device_id = :deviceId")
    suspend fun deleteByDeviceId(deviceId: String)

    @Query("DELETE FROM favorite_orders")
    suspend fun deleteAll()
}
