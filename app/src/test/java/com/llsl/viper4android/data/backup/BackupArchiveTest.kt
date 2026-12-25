package com.llsl.viper4android.data.backup

import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.DsPreset
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.data.model.Preset
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupArchiveTest {
    @Test
    fun roundTripsFullArchiveAndSkipsBuiltins() {
        val payload =
            BackupPayload(
                appVersion = "2.1.2",
                createdAt = 123456789L,
                presets =
                    listOf(
                        Preset(
                            name = "Daily",
                            settingsJson = "{\"schemaVersion\":2.1}",
                            createdAt = 1L,
                            updatedAt = 2L,
                            isFavorite = true,
                        ),
                    ),
                eqPresets =
                    listOf(
                        EqPreset(name = "BuiltIn", nameKey = "eq_preset_flat", bandCount = 10, bands = "0,0"),
                        EqPreset(name = "CustomEq", nameKey = null, bandCount = 10, bands = "1,2"),
                    ),
                dsPresets =
                    listOf(
                        DsPreset(
                            name = "BuiltInDs",
                            nameKey = "ds_v2",
                            xLow = 1,
                            xHigh = 2,
                            yLow = 3,
                            yHigh = 4,
                            sideGainLow = 0.5f,
                            sideGainHigh = 0.5f,
                        ),
                        DsPreset(
                            name = "CustomDs",
                            nameKey = null,
                            xLow = 10,
                            xHigh = 20,
                            yLow = 30,
                            yHigh = 40,
                            sideGainLow = 0.25f,
                            sideGainHigh = 0.75f,
                        ),
                    ),
                deviceProfiles =
                    listOf(
                        DeviceSettings(
                            deviceId = "bt:1",
                            deviceName = "Headphones",
                            isHeadphone = true,
                            settingsJson = "{}",
                            lastConnected = 5L,
                        ),
                    ),
                preferences =
                    BackupPreferencesSnapshot(
                        quickControls = listOf("eq", "bass"),
                        themeMode = "dark",
                        dynamicColor = false,
                        blurEnabled = true,
                        keyColor = "blue",
                        paletteStyle = "Vibrant",
                        colorSpec = "Spec2025",
                        squircleEnabled = false,
                        liquidBottomBar = true,
                        densityScale = 0.95f,
                        autoStart = true,
                        globalMode = false,
                        appFilterMode = "exclude",
                        excludedApps = setOf("com.example.a"),
                        includedApps = setOf("com.example.b"),
                    ),
                ddcFiles = mapOf("test.vdc" to "SR_48000:1.0".toByteArray()),
                kernelFiles = mapOf("room.irs" to byteArrayOf(1, 2, 3, 4)),
            )

        val out = ByteArrayOutputStream()
        val written = BackupArchive.writeArchive(out, payload, BackupSelection(assets = true))
        assertEquals(1, written.presetCount)
        assertEquals(1, written.eqPresetCount)
        assertEquals(1, written.dsPresetCount)
        assertEquals(1, written.deviceProfileCount)
        assertEquals(1, written.ddcFileCount)
        assertEquals(1, written.kernelFileCount)

        val parsed = BackupArchive.readArchive(ByteArrayInputStream(out.toByteArray())).getOrThrow()
        assertEquals(BACKUP_ARCHIVE_VERSION, parsed.manifest.version)
        assertTrue(
            parsed.payload.presets
                .single()
                .isFavorite,
        )
        assertEquals(
            "Daily",
            parsed.payload.presets
                .single()
                .name,
        )
        assertEquals(
            "CustomEq",
            parsed.payload.eqPresets
                .single()
                .name,
        )
        assertEquals(
            "CustomDs",
            parsed.payload.dsPresets
                .single()
                .name,
        )
        assertEquals(
            "Headphones",
            parsed.payload.deviceProfiles
                .single()
                .deviceName,
        )
        assertEquals(listOf("eq", "bass"), parsed.payload.preferences?.quickControls)
        assertEquals("blue", parsed.payload.preferences?.keyColor)
        assertEquals("Vibrant", parsed.payload.preferences?.paletteStyle)
        assertEquals("Spec2025", parsed.payload.preferences?.colorSpec)
        assertEquals(false, parsed.payload.preferences?.squircleEnabled)
        assertEquals(true, parsed.payload.preferences?.liquidBottomBar)
        assertEquals(0.95f, parsed.payload.preferences?.densityScale ?: 0f, 0.0001f)
        assertEquals(setOf("com.example.a"), parsed.payload.preferences?.excludedApps)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4), parsed.payload.kernelFiles["room.irs"])
    }

    @Test
    fun readLegacyPreferencesDefaultsNewAppearanceFieldsToNull() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            zip.write("""{"version":2,"hasPreferences":true}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("preferences.json"))
            zip.write("""{"themeMode":"dark","blurEnabled":true}""".toByteArray())
            zip.closeEntry()
        }
        val prefs =
            BackupArchive
                .readArchive(ByteArrayInputStream(out.toByteArray()))
                .getOrThrow()
                .payload.preferences
        assertEquals(true, prefs?.blurEnabled)
        assertEquals(null, prefs?.keyColor)
        assertEquals(null, prefs?.paletteStyle)
        assertEquals(null, prefs?.colorSpec)
        assertEquals(null, prefs?.squircleEnabled)
        assertEquals(null, prefs?.liquidBottomBar)
        assertEquals(null, prefs?.densityScale)
    }

    @Test
    fun rejectsZipSlipEntries() {
        assertFalse(BackupArchive.isSafeZipEntryName("../evil.json"))
        assertFalse(BackupArchive.isSafeZipEntryName("/etc/passwd"))
        assertFalse(BackupArchive.isSafeZipEntryName("ddc/..\\evil.vdc"))
        assertTrue(BackupArchive.isSafeZipEntryName("ddc/Sony WH-1000XM4.vdc"))

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("../evil.json"))
            zip.write("{}".toByteArray())
            zip.closeEntry()
        }
        assertTrue(BackupArchive.readArchive(ByteArrayInputStream(out.toByteArray())).isFailure)
    }

    @Test
    fun rejectsUnsupportedManifestVersion() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            zip.write("""{"version":99}""".toByteArray())
            zip.closeEntry()
        }
        assertTrue(BackupArchive.readArchive(ByteArrayInputStream(out.toByteArray())).isFailure)
    }

    @Test
    fun readsLegacyVersion1ArchiveWithoutFavoriteField() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            zip.write("""{"version":1,"presetCount":1}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(ENTRY_PRESETS))
            zip.write(
                """[{"name":"Legacy","settingsJson":"{\"schemaVersion\":2.1}","createdAt":1,"updatedAt":2}]"""
                    .toByteArray(),
            )
            zip.closeEntry()
        }

        val parsed = BackupArchive.readArchive(ByteArrayInputStream(out.toByteArray())).getOrThrow()
        assertEquals(LEGACY_BACKUP_ARCHIVE_VERSION, parsed.manifest.version)
        assertEquals(
            "Legacy",
            parsed.payload.presets
                .single()
                .name,
        )
        assertFalse(
            parsed.payload.presets
                .single()
                .isFavorite,
        )
        assertEquals(
            0L,
            parsed.payload.presets
                .single()
                .id,
        )
        assertTrue(parsed.payload.favoriteOrders.isEmpty())
    }

    @Test
    fun roundTripsPresetIdsAndFavoriteOrders() {
        val payload =
            BackupPayload(
                appVersion = "2.1.2",
                presets =
                    listOf(
                        Preset(id = 11L, name = "A", settingsJson = "{}", isFavorite = true),
                        Preset(id = 22L, name = "B", settingsJson = "{}", isFavorite = true),
                    ),
                favoriteOrders =
                    mapOf(
                        "speaker" to listOf(22L, 11L),
                        "AA:BB:CC:DD:EE:FF" to listOf(11L, 22L),
                    ),
            )

        val out = ByteArrayOutputStream()
        val manifest = BackupArchive.writeArchive(out, payload, BackupSelection(presets = true, deviceProfiles = true))
        assertEquals(2, manifest.favoriteOrderCount)

        val parsed = BackupArchive.readArchive(ByteArrayInputStream(out.toByteArray())).getOrThrow()
        assertEquals(listOf(11L, 22L), parsed.payload.presets.map { it.id })
        assertEquals(listOf(22L, 11L), parsed.payload.favoriteOrders["speaker"])
        assertEquals(listOf(11L, 22L), parsed.payload.favoriteOrders["AA:BB:CC:DD:EE:FF"])
    }

    @Test
    fun omitsHardwareFavoriteOrdersWhenDeviceProfilesExcluded() {
        val payload =
            BackupPayload(
                appVersion = "2.1.2",
                presets =
                    listOf(
                        Preset(id = 1L, name = "A", settingsJson = "{}", isFavorite = true),
                        Preset(id = 2L, name = "B", settingsJson = "{}", isFavorite = true),
                    ),
                favoriteOrders =
                    mapOf(
                        "speaker" to listOf(2L, 1L),
                        "wired_headphone" to listOf(1L, 2L),
                        "android_auto" to listOf(2L, 1L),
                        "AA:BB:CC:DD:EE:FF" to listOf(1L, 2L),
                        "usb:product:Qudelix-5K" to listOf(2L, 1L),
                    ),
            )

        val out = ByteArrayOutputStream()
        val manifest =
            BackupArchive.writeArchive(
                out,
                payload,
                BackupSelection(presets = true, deviceProfiles = false),
            )
        assertEquals(3, manifest.favoriteOrderCount)

        val parsed = BackupArchive.readArchive(ByteArrayInputStream(out.toByteArray())).getOrThrow()
        assertEquals(
            setOf("speaker", "wired_headphone", "android_auto"),
            parsed.payload.favoriteOrders.keys,
        )
    }

    @Test
    fun readsLegacyVersion2ArchiveWithoutIdsOrFavoriteOrders() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
            zip.write("""{"version":2,"presetCount":1}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(ENTRY_PRESETS))
            zip.write(
                """[{"name":"OldV2","settingsJson":"{\"schemaVersion\":2.1}","createdAt":1,"updatedAt":2,"isFavorite":true}]"""
                    .toByteArray(),
            )
            zip.closeEntry()
        }

        val parsed = BackupArchive.readArchive(ByteArrayInputStream(out.toByteArray())).getOrThrow()
        assertEquals(BACKUP_ARCHIVE_VERSION, parsed.manifest.version)
        assertEquals(0, parsed.manifest.favoriteOrderCount)
        val preset = parsed.payload.presets.single()
        assertEquals(0L, preset.id)
        assertEquals("OldV2", preset.name)
        assertTrue(preset.isFavorite)
        assertTrue(parsed.payload.favoriteOrders.isEmpty())
    }
}
