package com.llsl.viper4android.ui.screens.preset

import androidx.compose.runtime.Immutable
import com.llsl.viper4android.data.presetpack.PresetPackConflictSummary
import com.llsl.viper4android.data.presetpack.PresetPackFailureReason

@Immutable
data class PresetPackImportFailure(
    val fileName: String,
    val reason: PresetPackFailureReason,
)

@Immutable
data class PresetPackImportPreview(
    val fileName: String,
    val presetNames: List<String>,
    val ddcFileNames: List<String>,
    val kernelFileNames: List<String>,
    val conflictSummary: PresetPackConflictSummary,
) {
    val presetCount: Int get() = presetNames.size
    val ddcFileCount: Int get() = ddcFileNames.size
    val kernelFileCount: Int get() = kernelFileNames.size
}

@Immutable
data class PresetPackImportState(
    val loading: Boolean = false,
    val preview: PresetPackImportPreview? = null,
    val failure: PresetPackImportFailure? = null,
    val saving: Boolean = false,
) {
    val hasContent: Boolean get() = loading || preview != null || failure != null
}
