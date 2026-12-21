package com.llsl.viper4android.ui.screens.assets

internal fun activeKernelToReload(
    activeKernelFile: String,
    replacedFileNames: Collection<String>,
): String? {
    val active = activeKernelFile.trim()
    if (active.isEmpty()) return null
    return if (replacedFileNames.any { it.trim() == active }) active else null
}
