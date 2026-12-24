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
    INVALID_XML,
    UNRECOGNIZED_PRESET,
    AMBIGUOUS_NAMESPACE,
    EMPTY_NAME,
}

@Immutable
enum class PresetImportNamespace {
    Headphone,
    Speaker,
}

@Immutable
enum class PresetImportSourceFormat {
    GroupedJson,
    V1Json,
    LegacyXml,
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
    val sourceFormat: PresetImportSourceFormat = PresetImportSourceFormat.GroupedJson,
    val namespace: PresetImportNamespace? = null,
    val unsupportedFields: List<String> = emptyList(),
)

@Immutable
data class PresetImportNamespaceOptions(
    val headphone: PresetImportCandidate,
    val speaker: PresetImportCandidate,
)

@Immutable
data class PresetImportReviewState(
    val loading: Boolean = false,
    val candidate: PresetImportCandidate? = null,
    val failure: PresetImportFailure? = null,
    val saving: Boolean = false,
    val namespaceOptions: PresetImportNamespaceOptions? = null,
    val selectedNamespace: PresetImportNamespace? = null,
) {
    val hasContent: Boolean get() = loading || candidate != null || failure != null || namespaceOptions != null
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

    data class NeedsNamespaceChoice(
        val headphone: PresetImportCandidate,
        val speaker: PresetImportCandidate,
    ) : PresetImportParseResult

    data class Failure(
        val failure: PresetImportFailure,
    ) : PresetImportParseResult
}

internal fun presetImportCopyFileName(candidate: PresetImportCandidate): String {
    val fileName =
        java.io
            .File(candidate.sourceFileName)
            .name
            .ifBlank { "${candidate.displayName}.json" }
    return if (fileName.endsWith(".json", ignoreCase = true)) {
        fileName
    } else {
        "${fileName.substringBeforeLast('.', fileName)}.json"
    }
}

internal fun parsePresetImportContent(
    rawText: String,
    sourceFileName: String,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
    baseState: EffectState,
    fallbackCreatedAt: Long = System.currentTimeMillis(),
): PresetImportParseResult {
    val cleanedText = rawText.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
    return if (cleanedText.startsWith("<")) {
        parseLegacyXmlContent(
            rawText = cleanedText,
            sourceFileName = sourceFileName,
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
            baseState = baseState,
            fallbackCreatedAt = fallbackCreatedAt,
        )
    } else {
        parsePresetImportJson(
            rawJson = cleanedText,
            sourceFileName = sourceFileName,
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
            baseState = baseState,
            fallbackCreatedAt = fallbackCreatedAt,
        )
    }
}

private fun parseLegacyXmlContent(
    rawText: String,
    sourceFileName: String,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
    baseState: EffectState,
    fallbackCreatedAt: Long,
): PresetImportParseResult {
    if (!isViperLegacyXml(rawText)) {
        return PresetImportParseResult.Failure(
            PresetImportFailure(sourceFileName, PresetImportFailureReason.UNRECOGNIZED_PRESET),
        )
    }
    val conversion =
        runCatching { convertLegacyXmlTo21(rawText) }.getOrElse {
            return PresetImportParseResult.Failure(
                PresetImportFailure(sourceFileName, PresetImportFailureReason.INVALID_XML),
            )
        }
    val fallbackName = sourceFileName.substringBeforeLast('.')
    val displayName = fallbackName.trim()
    if (displayName.isBlank()) {
        return PresetImportParseResult.Failure(
            PresetImportFailure(sourceFileName, PresetImportFailureReason.EMPTY_NAME),
        )
    }
    return PresetImportParseResult.Success(
        buildLegacyCandidate(
            convertedJson = conversion.json,
            displayName = displayName,
            sourceFileName = sourceFileName,
            sourceFormat = PresetImportSourceFormat.LegacyXml,
            namespace = null,
            unsupportedFields = conversion.unsupportedFields,
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
            baseState = baseState,
            createdAt = fallbackCreatedAt,
        ),
    )
}

private fun parseLegacyV1Json(
    root: JSONObject,
    sourceFileName: String,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
    baseState: EffectState,
    fallbackCreatedAt: Long,
): PresetImportParseResult {
    if (!legacyV1HasRecognizableKeys(root)) {
        return PresetImportParseResult.Failure(
            PresetImportFailure(sourceFileName, PresetImportFailureReason.UNRECOGNIZED_PRESET),
        )
    }
    val hasHeadphone = legacyV1HasHeadphoneKeys(root)
    val hasSpeaker = legacyV1HasSpeakerKeys(root)
    val fallbackName = sourceFileName.substringBeforeLast('.')
    val rawName = if (root.isNull("name")) "" else root.optString("name", "")
    val displayName = rawName.trim().ifBlank { fallbackName.trim() }
    if (displayName.isBlank()) {
        return PresetImportParseResult.Failure(
            PresetImportFailure(sourceFileName, PresetImportFailureReason.EMPTY_NAME),
        )
    }
    val createdAt =
        root
            .optLong("createdAt", fallbackCreatedAt)
            .takeIf { it > 0L } ?: fallbackCreatedAt
    val unsupportedFields = unsupportedV1Fields(root)

    fun candidateFor(namespace: PresetImportNamespace): PresetImportCandidate =
        buildLegacyCandidate(
            convertedJson = convertV1JsonTo21(root, namespace),
            displayName = displayName,
            sourceFileName = sourceFileName,
            sourceFormat = PresetImportSourceFormat.V1Json,
            namespace = namespace,
            unsupportedFields = unsupportedFields,
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
            baseState = baseState,
            createdAt = createdAt,
        )

    return when {
        hasHeadphone && hasSpeaker -> {
            PresetImportParseResult.NeedsNamespaceChoice(
                headphone = candidateFor(PresetImportNamespace.Headphone),
                speaker = candidateFor(PresetImportNamespace.Speaker),
            )
        }

        hasSpeaker -> {
            PresetImportParseResult.Success(candidateFor(PresetImportNamespace.Speaker))
        }

        else -> {
            PresetImportParseResult.Success(candidateFor(PresetImportNamespace.Headphone))
        }
    }
}

private fun buildLegacyCandidate(
    convertedJson: JSONObject,
    displayName: String,
    sourceFileName: String,
    sourceFormat: PresetImportSourceFormat,
    namespace: PresetImportNamespace?,
    unsupportedFields: List<String>,
    installedVdcFiles: List<String>,
    installedKernelFiles: List<String>,
    baseState: EffectState,
    createdAt: Long,
): PresetImportCandidate {
    val parsedState = deserializeEffectPrefs(convertedJson, baseState)
    val normalizedJson = serializeEffectPrefs(parsedState).toString()
    val inspection =
        buildPresetInspection(
            state = parsedState,
            schemaLabel = parseSchemaLabel(PRESET_SCHEMA_VERSION),
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
        )
    return PresetImportCandidate(
        displayName = displayName,
        sourceFileName = sourceFileName,
        schemaVersion = PRESET_SCHEMA_VERSION,
        schemaLabel = parseSchemaLabel(PRESET_SCHEMA_VERSION),
        settingsJson = normalizedJson,
        parsedState = parsedState,
        createdAt = createdAt,
        inspection = inspection,
        sourceFormat = sourceFormat,
        namespace = namespace,
        unsupportedFields = unsupportedFields,
    )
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

    val schemaVersion = legacySchemaVersion(root)
    if (schemaVersion < 2.0) {
        return parseLegacyV1Json(
            root = root,
            sourceFileName = sourceFileName,
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
            baseState = baseState,
            fallbackCreatedAt = fallbackCreatedAt,
        )
    }

    val schemaLabel = parseSchemaLabel(schemaVersion)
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
            schemaVersion = schemaVersion,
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
    parseFile: (RawPresetImportFile) -> PresetImportParseResult = { file ->
        parsePresetImportContent(
            rawText = file.rawText.orEmpty(),
            sourceFileName = file.fileName,
            installedVdcFiles = installedVdcFiles,
            installedKernelFiles = installedKernelFiles,
            baseState = baseState,
        )
    },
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
                when (val parsed = parseFile(file)) {
                    is PresetImportParseResult.Failure -> {
                        failures += parsed.failure
                    }

                    is PresetImportParseResult.NeedsNamespaceChoice -> {
                        failures +=
                            PresetImportFailure(
                                fileName = file.fileName,
                                reason = PresetImportFailureReason.AMBIGUOUS_NAMESPACE,
                            )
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
