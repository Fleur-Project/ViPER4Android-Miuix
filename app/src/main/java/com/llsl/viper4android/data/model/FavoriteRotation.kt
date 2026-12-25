package com.llsl.viper4android.data.model

import com.llsl.viper4android.audio.AudioDevice
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

object FavoriteRotation {
    val BUILTIN_OUTPUT_IDS: Set<String> =
        setOf(
            AudioDevice.ID_SPEAKER,
            AudioDevice.ID_WIRED,
            AudioDevice.ID_ANDROID_AUTO,
        )

    private val orderJson = Json { ignoreUnknownKeys = true }

    private val alphabeticalComparator: Comparator<Preset> =
        compareBy<Preset> { it.name.lowercase(Locale.ROOT) }.thenBy { it.id }

    fun encodeIds(ids: List<Long>): String {
        val sanitized = sanitizeIds(ids)
        return orderJson.encodeToString(sanitized)
    }

    fun decodeIds(raw: String?): List<Long> {
        if (raw.isNullOrBlank()) return emptyList()
        val parsed = runCatching { orderJson.decodeFromString<List<Long>>(raw) }.getOrNull() ?: return emptyList()
        return sanitizeIds(parsed)
    }

    fun sanitizeIds(ids: List<Long>): List<Long> =
        ids
            .asSequence()
            .filter { it > 0L }
            .distinct()
            .toList()

    fun resolve(
        favorites: List<Preset>,
        savedOrderIds: List<Long>,
    ): List<Preset> {
        if (favorites.isEmpty()) return emptyList()
        val activeFavorites = favorites.filter { it.isFavorite }
        if (activeFavorites.isEmpty()) return emptyList()
        if (savedOrderIds.isEmpty()) return activeFavorites.sortedWith(alphabeticalComparator)

        val byId = activeFavorites.associateBy { it.id }
        val ordered = mutableListOf<Preset>()
        val seen = HashSet<Long>(activeFavorites.size)
        for (id in savedOrderIds) {
            if (id <= 0L || !seen.add(id)) continue
            val match = byId[id] ?: continue
            ordered += match
        }
        val remaining =
            activeFavorites
                .filter { it.id !in seen }
                .sortedWith(alphabeticalComparator)
        ordered += remaining
        return ordered
    }

    fun nextPreset(
        orderedFavorites: List<Preset>,
        currentPresetId: Long?,
    ): Preset? {
        if (orderedFavorites.isEmpty()) return null
        val currentIndex =
            if (currentPresetId != null && currentPresetId > 0L) {
                orderedFavorites.indexOfFirst { it.id == currentPresetId }
            } else {
                -1
            }
        return orderedFavorites[(currentIndex + 1) % orderedFavorites.size]
    }

    fun removePresetId(
        ids: List<Long>,
        presetId: Long,
    ): List<Long> = ids.filterNot { it == presetId }

    fun remapIds(
        backupIds: List<Long>,
        idMap: Map<Long, Long>,
    ): List<Long> =
        backupIds
            .asSequence()
            .mapNotNull { backupId -> idMap[backupId] }
            .filter { it > 0L }
            .distinct()
            .toList()
}
