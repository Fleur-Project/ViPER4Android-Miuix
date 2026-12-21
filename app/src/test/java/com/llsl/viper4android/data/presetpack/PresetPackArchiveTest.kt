package com.llsl.viper4android.data.presetpack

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

class PresetPackArchiveTest {
    private fun preset(
        name: String,
        ddc: String? = null,
        kernel: String? = null,
        favorite: Boolean = false,
    ): Preset {
        val ddcPart = ddc?.let { ""","ddc":{"device":"$it"}""" }.orEmpty()
        val kernelPart = kernel?.let { ""","convolver":{"kernelFile":"$it"}""" }.orEmpty()
        return Preset(
            id = 1L,
            name = name,
            settingsJson = """{"schemaVersion":2.1$ddcPart$kernelPart}""",
            createdAt = 10L,
            updatedAt = 20L,
            isFavorite = favorite,
        )
    }

    @Test
    fun bundlesOnlyReferencedAssetsAndDeduplicatesSharedKernel() {
        val presets =
            listOf(
                preset("Warm", ddc = "Sony WH-1000XM4", kernel = "room.irs"),
                preset("Bright", ddc = "Sony WH-1000XM4.vdc", kernel = "room.irs"),
            )
        val payload =
            buildPresetPackPayload(
                selectedPresets = presets,
                installedDdcFiles =
                    mapOf(
                        "Sony WH-1000XM4.vdc" to "sony".toByteArray(),
                        "Unused.vdc" to "unused".toByteArray(),
                    ),
                installedKernelFiles =
                    mapOf(
                        "room.irs" to byteArrayOf(1, 2, 3),
                        "unused.wav" to byteArrayOf(9),
                    ),
            )

        assertEquals(2, payload.presets.size)
        assertEquals(setOf("Sony WH-1000XM4.vdc"), payload.ddcFiles.keys)
        assertEquals(setOf("room.irs"), payload.kernelFiles.keys)
        assertArrayEquals("sony".toByteArray(), payload.ddcFiles["Sony WH-1000XM4.vdc"])
        assertArrayEquals(byteArrayOf(1, 2, 3), payload.kernelFiles["room.irs"])

        val out = ByteArrayOutputStream()
        val manifest = writePresetPack(out, payload, createdAt = 123L)
        assertEquals(2, manifest.presetCount)
        assertEquals(1, manifest.ddcFileCount)
        assertEquals(1, manifest.kernelFileCount)

        val parsed = readPresetPack(ByteArrayInputStream(out.toByteArray())).getOrThrow()
        assertEquals(123L, parsed.manifest.createdAt)
        assertEquals(listOf("Warm", "Bright"), parsed.payload.presets.map { it.name })
        assertFalse(
            parsed.payload.presets
                .single { it.name == "Warm" }
                .isFavorite,
        )
        assertEquals(setOf("Sony WH-1000XM4.vdc"), parsed.payload.ddcFiles.keys)
        assertEquals(setOf("room.irs"), parsed.payload.kernelFiles.keys)
    }

    @Test
    fun resolvesDdcReferencesWithAndWithoutSuffixFromOneFile() {
        val payload =
            buildPresetPackPayload(
                selectedPresets =
                    listOf(
                        preset("A", ddc = "Sony WH-1000XM4"),
                        preset("B", ddc = "Sony WH-1000XM4.vdc"),
                    ),
                installedDdcFiles = mapOf("Sony WH-1000XM4.vdc" to "sony".toByteArray()),
                installedKernelFiles = emptyMap(),
            )

        assertEquals(1, payload.ddcFiles.size)
        assertEquals("Sony WH-1000XM4.vdc", payload.ddcFiles.keys.single())
    }

    @Test
    fun rejectsZipSlipAndUnknownEntries() {
        assertFalse(isSafePresetPackEntryName("../evil.json"))
        assertFalse(isSafePresetPackEntryName("/etc/passwd"))
        assertFalse(isSafePresetPackEntryName("ddc/..\\evil.vdc"))
        assertTrue(isSafePresetPackEntryName("ddc/Sony WH-1000XM4.vdc"))

        val slip = ByteArrayOutputStream()
        ZipOutputStream(slip).use { zip ->
            zip.putNextEntry(ZipEntry("../evil.json"))
            zip.write("{}".toByteArray())
            zip.closeEntry()
        }
        assertEquals(
            PresetPackFailureReason.UNSAFE_PATH,
            readPresetPack(ByteArrayInputStream(slip.toByteArray())).failureReason(),
        )

        val unknown = ByteArrayOutputStream()
        ZipOutputStream(unknown).use { zip ->
            zip.putNextEntry(ZipEntry("device_profiles.json"))
            zip.write("[]".toByteArray())
            zip.closeEntry()
        }
        assertEquals(
            PresetPackFailureReason.UNKNOWN_ENTRY,
            readPresetPack(ByteArrayInputStream(unknown.toByteArray())).failureReason(),
        )
    }

    @Test
    fun rejectsUnsupportedVersionAndInvalidAssetType() {
        val payload =
            PresetPackPayload(
                presets = listOf(preset("One")),
                kernelFiles = mapOf("room.irs" to byteArrayOf(1)),
            )
        val out = ByteArrayOutputStream()
        writePresetPack(out, payload, createdAt = 1L)
        val validBytes = out.toByteArray()

        val parsed = readPresetPack(ByteArrayInputStream(validBytes)).getOrThrow()
        assertEquals(1, parsed.payload.presets.size)

        val badVersion = ByteArrayOutputStream()
        ZipOutputStream(badVersion).use { zip ->
            zip.putNextEntry(ZipEntry(PACK_ENTRY_MANIFEST))
            zip.write(
                (
                    """{"format":"viper4android-preset-pack","version":99,""" +
                        """"presetCount":0,"ddcFileCount":0,"kernelFileCount":0}"""
                ).toByteArray(),
            )
            zip.closeEntry()
        }
        assertEquals(
            PresetPackFailureReason.UNSUPPORTED_VERSION,
            readPresetPack(ByteArrayInputStream(badVersion.toByteArray())).failureReason(),
        )

        val badAsset = ByteArrayOutputStream()
        ZipOutputStream(badAsset).use { zip ->
            zip.putNextEntry(ZipEntry(PACK_ENTRY_MANIFEST))
            zip.write(
                """{"format":"viper4android-preset-pack","version":1,"presetCount":1,"ddcFileCount":0,"kernelFileCount":1}""".toByteArray(),
            )
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(PACK_ENTRY_PRESETS))
            zip.write("""[{"name":"One","settingsJson":"{}"}]""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("${PACK_DIR_KERNELS}evil.exe"))
            zip.write(byteArrayOf(1))
            zip.closeEntry()
        }
        assertEquals(
            PresetPackFailureReason.INVALID_ASSET_TYPE,
            readPresetPack(ByteArrayInputStream(badAsset.toByteArray())).failureReason(),
        )
    }

    @Test
    fun rejectsDuplicateEntriesAndPresetNameConflicts() {
        val validManifest =
            """{"format":"viper4android-preset-pack","version":1,"presetCount":1,"ddcFileCount":0,"kernelFileCount":0}""".toByteArray()
        val duplicateEntry = storedZipOf("manifest.json" to validManifest, "manifest.json" to validManifest)
        assertEquals(
            PresetPackFailureReason.DUPLICATE_ENTRY,
            readPresetPack(ByteArrayInputStream(duplicateEntry)).failureReason(),
        )

        val duplicateName = ByteArrayOutputStream()
        ZipOutputStream(duplicateName).use { zip ->
            zip.putNextEntry(ZipEntry(PACK_ENTRY_MANIFEST))
            zip.write(
                """{"format":"viper4android-preset-pack","version":1,"presetCount":2,"ddcFileCount":0,"kernelFileCount":0}""".toByteArray(),
            )
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(PACK_ENTRY_PRESETS))
            zip.write("""[{"name":"Same","settingsJson":"{}"},{"name":"Same","settingsJson":"{}"}]""".toByteArray())
            zip.closeEntry()
        }
        assertEquals(
            PresetPackFailureReason.DUPLICATE_PRESET_NAME,
            readPresetPack(ByteArrayInputStream(duplicateName.toByteArray())).failureReason(),
        )
    }

    @Test
    fun rejectsOversizedAndCorruptArchive() {
        val corrupt = readPresetPack(ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)))
        assertEquals(PresetPackFailureReason.INVALID_ARCHIVE, corrupt.failureReason())

        val large = ByteArrayOutputStream()
        ZipOutputStream(large).use { zip ->
            zip.putNextEntry(ZipEntry(PACK_ENTRY_MANIFEST))
            zip.write(ByteArray(MAX_PACK_JSON_ENTRY_BYTES + 1) { 'a'.code.toByte() })
            zip.closeEntry()
        }
        assertEquals(
            PresetPackFailureReason.ENTRY_TOO_LARGE,
            readPresetPack(ByteArrayInputStream(large.toByteArray())).failureReason(),
        )
    }

    private fun storedZipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        val central = ByteArrayOutputStream()
        entries.forEach { (name, bytes) ->
            val nameBytes = name.toByteArray(Charsets.UTF_8)
            val crc =
                java.util.zip
                    .CRC32()
                    .apply { update(bytes) }
                    .value
            writeLe32(out, 0x04034b50L)
            writeLe16(out, 20)
            writeLe16(out, 0)
            writeLe16(out, 0)
            writeLe16(out, 0)
            writeLe16(out, 0)
            writeLe32(out, crc)
            writeLe32(out, bytes.size.toLong())
            writeLe32(out, bytes.size.toLong())
            writeLe16(out, nameBytes.size)
            writeLe16(out, 0)
            out.write(nameBytes)
            out.write(bytes)

            writeLe32(central, 0x02014b50L)
            writeLe16(central, 20)
            writeLe16(central, 20)
            writeLe16(central, 0)
            writeLe16(central, 0)
            writeLe16(central, 0)
            writeLe16(central, 0)
            writeLe32(central, crc)
            writeLe32(central, bytes.size.toLong())
            writeLe32(central, bytes.size.toLong())
            writeLe16(central, nameBytes.size)
            writeLe16(central, 0)
            writeLe16(central, 0)
            writeLe16(central, 0)
            writeLe16(central, 0)
            writeLe32(central, 0)
            writeLe32(central, 0)
            central.write(nameBytes)
        }
        val centralBytes = central.toByteArray()
        val centralOffset = out.size().toLong()
        out.write(centralBytes)
        writeLe32(out, 0x06054b50L)
        writeLe16(out, 0)
        writeLe16(out, 0)
        writeLe16(out, entries.size)
        writeLe16(out, entries.size)
        writeLe32(out, centralBytes.size.toLong())
        writeLe32(out, centralOffset)
        writeLe16(out, 0)
        return out.toByteArray()
    }

    private fun writeLe16(
        out: ByteArrayOutputStream,
        value: Int,
    ) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun writeLe32(
        out: ByteArrayOutputStream,
        value: Long,
    ) {
        repeat(4) { shift -> out.write(((value ushr (shift * 8)) and 0xFF).toInt()) }
    }

    private fun Result<ParsedPresetPack>.failureReason(): PresetPackFailureReason? = (exceptionOrNull() as? PresetPackException)?.reason
}
