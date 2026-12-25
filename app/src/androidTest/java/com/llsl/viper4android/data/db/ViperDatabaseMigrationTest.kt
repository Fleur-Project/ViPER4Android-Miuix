package com.llsl.viper4android.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.llsl.viper4android.data.model.CloudPresetSource
import com.llsl.viper4android.data.model.FavoriteOrder
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.model.Preset
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ViperDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "migration_8_9_test.db"

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migratesVersion8ThroughVersion10AndPreservesExistingData() =
        runBlocking {
            createVersion8Database()

            val db =
                Room
                    .databaseBuilder(context, ViperDatabase::class.java, dbName)
                    .addMigrations(ViperDatabase.MIGRATION_8_9, ViperDatabase.MIGRATION_9_10)
                    .build()
            try {
                val favorites = db.presetDao().getFavoritesList()
                assertEquals(1, favorites.size)
                assertEquals("Daily", favorites.single().name)
                assertTrue(favorites.single().isFavorite)

                val savedDevice = db.deviceSettingsDao().getByDeviceId("speaker")
                assertNotNull(savedDevice)
                assertEquals("Speaker", savedDevice?.deviceName)

                val orderDao = db.favoriteOrderDao()
                val legacyOrder =
                    FavoriteOrder(
                        deviceId = "usb_legacy_1",
                        presetIdsJson = FavoriteRotation.encodeIds(listOf(favorites.single().id)),
                    )
                orderDao.upsert(legacyOrder)
                orderDao.migrateDeviceId("usb_legacy_1", "usb:product:TestDAC")
                assertNull(orderDao.getByDeviceId("usb_legacy_1"))
                assertEquals(
                    listOf(favorites.single().id),
                    FavoriteRotation.decodeIds(orderDao.getByDeviceId("usb:product:TestDAC")?.presetIdsJson),
                )

                val insertedIds =
                    db.presetDao().upsertBatch(
                        toInsert =
                            listOf(
                                Preset(name = "Rock", settingsJson = "{}", isFavorite = true),
                                Preset(name = "Jazz", settingsJson = "{}", isFavorite = true),
                            ),
                        toUpdate = emptyList(),
                    )
                assertEquals(2, insertedIds.size)
                assertTrue(insertedIds.all { it > 0L })
                assertEquals("Rock", db.presetDao().getById(insertedIds[0])?.name)
                assertEquals("Jazz", db.presetDao().getById(insertedIds[1])?.name)

                val sourceDao = db.cloudPresetSourceDao()
                val source =
                    CloudPresetSource(
                        presetId = insertedIds[0],
                        sourcePath = "Preset/Rock.json",
                        sourceRevision = "abc1234",
                        lastImportedJson = "{}",
                        updatedAt = 500L,
                    )
                sourceDao.upsert(source)
                assertEquals("abc1234", sourceDao.getByPresetId(insertedIds[0])?.sourceRevision)
                assertEquals(1, sourceDao.getBySourcePath("Preset/Rock.json").size)
                sourceDao.deleteByPresetId(insertedIds[0])
                assertNull(sourceDao.getByPresetId(insertedIds[0]))
            } finally {
                db.close()
            }
        }

    private fun createVersion8Database() {
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `presets` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`settings_json` TEXT NOT NULL, " +
                    "`created_at` INTEGER NOT NULL, " +
                    "`updated_at` INTEGER NOT NULL, " +
                    "`is_favorite` INTEGER NOT NULL DEFAULT 0)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `eq_presets` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`name_key` TEXT, " +
                    "`band_count` INTEGER NOT NULL, " +
                    "`bands` TEXT NOT NULL)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_eq_presets_name_key_band_count` " +
                    "ON `eq_presets` (`name_key`, `band_count`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `ds_presets` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`name_key` TEXT, " +
                    "`x_low` INTEGER NOT NULL, " +
                    "`x_high` INTEGER NOT NULL, " +
                    "`y_low` INTEGER NOT NULL, " +
                    "`y_high` INTEGER NOT NULL, " +
                    "`side_gain_low` REAL NOT NULL, " +
                    "`side_gain_high` REAL NOT NULL)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "`index_ds_presets_name_key` " +
                    "ON `ds_presets` (`name_key`)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `device_settings` (" +
                    "`device_id` TEXT NOT NULL, " +
                    "`device_name` TEXT NOT NULL, " +
                    "`is_headphone` INTEGER NOT NULL, " +
                    "`settings_json` TEXT NOT NULL, " +
                    "`last_connected` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`device_id`))",
            )
            db.execSQL(
                "INSERT INTO `presets` (`name`, `settings_json`, `created_at`, `updated_at`, `is_favorite`) " +
                    "VALUES ('Daily', '{\"schemaVersion\":2.1}', 1, 2, 1)",
            )
            db.execSQL(
                "INSERT INTO `device_settings` (`device_id`, `device_name`, `is_headphone`, `settings_json`, `last_connected`) " +
                    "VALUES ('speaker', 'Speaker', 0, '{}', 100)",
            )
            db.version = 8
        }
    }
}
