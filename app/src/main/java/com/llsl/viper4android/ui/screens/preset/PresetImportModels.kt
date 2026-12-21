package com.llsl.viper4android.ui.screens.preset

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.PRESET_SCHEMA_VERSION
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.effect.serializeEffectPrefs
import org.json.JSONObject

@Immutable
enum class PresetImportFailureReason {
    UNSUPPORTED_EXTENSION,
    READ_FAILED,
    INVALID_JSON,
    EMPTY_NAME,
}

@Immutable
data class PresetImportFailure(
    val fileName: String,
    val reason: PresetImportFailureReason,
)

@Immutable
data class PresetImportCandidate(
    val displayName: String,
    val sourceFileName: String,
    val schemaVersion: Double?,
    val schemaLabel: String?,
    val settingsJson: String,
    val parsedState: EffectState,
    val createdAt: Long,
    val inspection: PresetInspection,
)

@Immutable
data class PresetImportReviewState(
    val loading: Boolean = false,
    val candidate: PresetImportCandidate? = null,
    val failure: PresetImportFailure? = null,
    val saving: Boolean = false,
) {
    val hasContent: Boolean get() = loading || candidate != null || failure != null
}

@Immutable
data class PresetBatchImportSummary(
    val show: Boolean = false,
    val totalCount: Int = 0,
    val savedCount: Int = 0,
    val failures: List<PresetImportFailure> = emptyList(),
)

@Immutable
data class RawPresetImportFile(
    val fileName: String,
    val extensionAllowed: Boolean,
    val rawText: String?,
)

sealed interface PresetImportParseResult {
    data class Success(
        val candidate: PresetImportCandidate,
    ) : PresetImportParseResult

    data class Failure(
        val failure: PresetImportFailure,
    ) : PresetImportParseResult
}

internal fun parsePresetImportJson(
    rawJson: String,
    sourceFileName: String,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
    baseState: EffectState,
    fallbackCreatedAt: Long = System.currentTimeMillis(),
): PresetImportParseResult {
    val root =
        runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return PresetImportParseResult.Failure(
                PresetImportFailure(
                    fileName = sourceFileName,
                    reason = PresetImportFailureReason.INVALID_JSON,
                ),
            )

    val rawSchema = root.optDouble("schemaVersion", 0.0)
    val schemaVersion = rawSchema.takeIf { !it.isNaN() && it > 0.0 }
    val schemaLabel = parseSchemaLabel(rawSchema)
    val parsedState = deserializeEffectPrefs(root, baseState)
    val fallbackName = sourceFileName.substringBeforeLast('.')
    val displayName = root.optString("name", "").trim().ifBlank { fallbackName.trim() }
    if (displayName.isBlank()) {
        return PresetImportParseResult.Failure(
            PresetImportFailure(
                fileName = sourceFileName,
                reason = PresetImportFailureReason.EMPTY_NAME,
            ),
        )
    }

    val createdAt =
        root
            .optLong("createdAt", fallbackCreatedAt)
            .takeIf { it > 0L } ?: fallbackCreatedAt
    val normalizedJson = serializeEffectPrefs(parsedState).toString()
    val inspection =
        buildPresetInspection(
            state = parsedState,
            schemaLabel = schemaLabel,
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
        )

    return PresetImportParseResult.Success(
        PresetImportCandidate(
            displayName = displayName,
            sourceFileName = sourceFileName,
            schemaVersion = schemaVersion ?: PRESET_SCHEMA_VERSION,
            schemaLabel = schemaLabel,
            settingsJson = normalizedJson,
            parsedState = parsedState,
            createdAt = createdAt,
            inspection = inspection,
        ),
    )
}

internal suspend fun saveReviewedPresetImport(
    candidate: PresetImportCandidate,
    applyAfterSave: Boolean,
    savePreset: suspend (Preset) -> Long,
    onApply: suspend (savedId: Long, candidate: PresetImportCandidate) -> Unit,
): Long {
    val savedId =
        savePreset(
            Preset(
                name = candidate.displayName,
                settingsJson = candidate.settingsJson,
                createdAt = candidate.createdAt,
            ),
        )
    if (applyAfterSave) {
        onApply(savedId, candidate)
    }
    return savedId
}

internal suspend fun importPresetBatch(
    files: List<RawPresetImportFile>,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
    baseState: EffectState,
    saveCandidate: suspend (PresetImportCandidate, Long) -> Unit,
    onProgress: suspend (completed: Int, total: Int) -> Unit = { _, _ -> },
    savePreset: suspend (Preset) -> Long,
): PresetBatchImportSummary {
    val total = files.size
    var savedCount = 0
    val failures = mutableListOf<PresetImportFailure>()

    for ((index, file) in files.withIndex()) {
        when {
            !file.extensionAllowed -> {
                failures += PresetImportFailure(file.fileName, PresetImportFailureReason.UNSUPPORTED_EXTENSION)
            }

            file.rawText == null -> {
                failures += PresetImportFailure(file.fileName, PresetImportFailureReason.READ_FAILED)
            }

            else -> {
                when (
                    val parsed =
                        parsePresetImportJson(
                            rawJson = file.rawText,
                            sourceFileName = file.fileName,
                            installedVdcFiles = installedVdcFiles,
                            installedKernelFiles = installedKernelFiles,
                            baseState = baseState,
                        )
                ) {
                    is PresetImportParseResult.Failure -> {
                        failures += parsed.failure
                    }

                    is PresetImportParseResult.Success -> {
                        val candidate = parsed.candidate
                        val savedId =
                            savePreset(
                                Preset(
                                    name = candidate.displayName,
                                    settingsJson = candidate.settingsJson,
                                    createdAt = candidate.createdAt,
                                ),
                            )
                        saveCandidate(candidate, savedId)
                        savedCount++
                    }
                }
            }
        }
        onProgress(index + 1, total)
    }

    return PresetBatchImportSummary(
        show = true,
        totalCount = total,
        savedCount = savedCount,
        failures = failures,
    )
}
