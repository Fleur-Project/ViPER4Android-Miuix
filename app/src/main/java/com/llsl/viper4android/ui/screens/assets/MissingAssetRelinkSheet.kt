package com.llsl.viper4android.ui.screens.assets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.screens.preset.PresetAssetKind
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MissingAssetRelinkSheet(
    show: Boolean,
    missingFile: MissingAudioFile?,
    installedFiles: List<String>,
    onRelink: (
        kind: PresetAssetKind,
        missingKey: String,
        selectedOwners: Set<MissingAssetOwner>,
        replacementFileName: String?,
        sourceUri: Uri?,
        onDone: (Int) -> Unit,
    ) -> Unit,
    onResult: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    var selectedOwners by remember { mutableStateOf<Set<MissingAssetOwner>>(emptySet()) }
    var selectedInstalled by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(show, missingFile) {
        if (show) {
            selectedOwners = missingFile?.owners?.toSet() ?: emptySet()
            selectedInstalled = null
            busy = false
        }
    }

    val kind = missingFile?.kind
    val missingKey = missingFile?.key.orEmpty()
    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val windowHeightDp = with(LocalDensity.current) { containerHeightPx.toDp() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val pickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val currentKind = kind ?: return@rememberLauncherForActivityResult
            val owners = selectedOwners
            if (owners.isEmpty()) return@rememberLauncherForActivityResult
            busy = true
            onRelink(currentKind, missingKey, owners, null, uri) { changed ->
                busy = false
                onResult(changed)
            }
        }

    val kindLabel =
        when (kind) {
            PresetAssetKind.KERNEL -> stringResource(R.string.assets_tab_kernels)
            PresetAssetKind.DDC -> stringResource(R.string.assets_tab_ddc)
            null -> ""
        }

    GlassBottomSheet(
        onDismissRequest = { if (!busy) onDismissRequest() },
        show = show,
        backdrop = LocalViperBackdrop.current,
        progressiveBlur = true,
        title = stringResource(R.string.assets_relink_title),
        startAction = {
            GlassIconButton(onClick = { if (!busy) onDismissRequest() }) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription = stringResource(R.string.action_close),
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                )
            }
        },
        onDismissFinished = onDismissFinished,
    ) { sheetPadding ->
        ScrollableDialogBody(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = windowHeightDp * 0.78f)
                    .padding(
                        top = sheetPadding.calculateTopPadding(),
                        bottom = maxOf(sheetPadding.calculateBottomPadding(), navBottomInset) + UiDimens.Standard,
                    ),
        ) {
            val file = missingFile
            if (file != null) {
                if (busy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                }

                GlassCard {
                    BasicComponent(
                        title = file.displayName,
                        summary = kindLabel,
                    )
                }

                Spacer(modifier = Modifier.height(UiDimens.Medium))
                DialogSectionLabel(label = stringResource(R.string.assets_relink_owners))
                GlassCard {
                    file.owners.forEachIndexed { index, owner ->
                        val ownerKindLabel =
                            stringResource(
                                when (owner.kind) {
                                    MissingAssetOwnerKind.PRESET -> R.string.assets_missing_owner_preset
                                    MissingAssetOwnerKind.DEVICE_PROFILE -> R.string.assets_missing_owner_device
                                },
                            )
                        CheckboxPreference(
                            title = owner.name,
                            summary = ownerKindLabel,
                            checked = owner in selectedOwners,
                            enabled = !busy,
                            onCheckedChange = { checked ->
                                selectedOwners =
                                    if (checked) {
                                        selectedOwners + owner
                                    } else {
                                        selectedOwners - owner
                                    }
                            },
                        )
                        if (index != file.owners.lastIndex) RowDivider()
                    }
                }

                Spacer(modifier = Modifier.height(UiDimens.Medium))
                DialogSectionLabel(label = stringResource(R.string.assets_relink_replacement))
                if (installedFiles.isEmpty()) {
                    GlassCard {
                        Text(
                            text = stringResource(R.string.assets_relink_installed_empty, kindLabel),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(UiDimens.Standard),
                        )
                    }
                } else {
                    GlassCard {
                        installedFiles.forEachIndexed { index, fileName ->
                            RadioButtonPreference(
                                title = fileName,
                                selected = selectedInstalled == fileName,
                                enabled = !busy,
                                onClick = { selectedInstalled = fileName },
                            )
                            if (index != installedFiles.lastIndex) RowDivider()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(UiDimens.Large))
                Column {
                    Button(
                        onClick = {
                            val currentKind = kind ?: return@Button
                            val fileName = selectedInstalled ?: return@Button
                            if (selectedOwners.isEmpty()) return@Button
                            busy = true
                            onRelink(currentKind, missingKey, selectedOwners, fileName, null) { changed ->
                                busy = false
                                onResult(changed)
                            }
                        },
                        enabled = !busy && selectedOwners.isNotEmpty() && selectedInstalled != null,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.assets_relink_apply),
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    Row {
                        Button(
                            onClick = {
                                val mimeTypes =
                                    if (kind == PresetAssetKind.DDC) {
                                        arrayOf("*/*")
                                    } else {
                                        arrayOf("audio/*", "application/octet-stream", "*/*")
                                    }
                                pickerLauncher.launch(mimeTypes)
                            },
                            enabled = !busy && selectedOwners.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.assets_relink_choose_file),
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                    }
                }
            }
        }
    }
}
