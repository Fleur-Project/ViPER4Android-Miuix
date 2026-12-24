package com.llsl.viper4android.ui.screens.preset

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.data.presetpack.PRESET_PACK_EXTENSION
import com.llsl.viper4android.data.presetpack.PRESET_PACK_MIME_TYPE
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PresetPackShareSheet(
    show: Boolean,
    presets: List<Preset>,
    onSharePack: (Collection<Long>, (Uri?, String?) -> Unit) -> Unit,
    onExportPack: (Collection<Long>, Uri, (Boolean) -> Unit) -> Unit,
    onNotify: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val context = LocalContext.current
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingExportIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (show) {
            busy = false
            selectedIds = presets.mapTo(HashSet()) { it.id }
            pendingExportIds = emptySet()
        }
    }

    val presetIds = remember(presets) { presets.mapTo(HashSet()) { it.id } }
    val effectiveSelectedIds = remember(selectedIds, presetIds) { selectedIds.filter { it in presetIds }.toSet() }
    val allSelected = presets.isNotEmpty() && effectiveSelectedIds.size == presets.size

    val shareTitle = stringResource(R.string.preset_pack_share_title)
    val shareFailedStr = stringResource(R.string.preset_pack_share_failed)
    val exportSuccessStr = stringResource(R.string.preset_pack_export_success)
    val exportFailedStr = stringResource(R.string.preset_pack_export_failed)

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PRESET_PACK_MIME_TYPE)) { uri ->
            if (uri == null) {
                busy = false
                return@rememberLauncherForActivityResult
            }
            val ids = pendingExportIds
            onExportPack(ids, uri) { ok ->
                busy = false
                if (ok) {
                    onNotify(exportSuccessStr)
                    onDismissRequest()
                } else {
                    onNotify(exportFailedStr)
                }
            }
        }

    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val windowHeightDp = with(LocalDensity.current) { containerHeightPx.toDp() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassBottomSheet(
        onDismissRequest = { if (!busy) onDismissRequest() },
        show = show,
        backdrop = LocalViperBackdrop.current,
        progressiveBlur = true,
        title = shareTitle,
        startAction = {
            GlassIconButton(
                onClick = { if (!busy) onDismissRequest() },
            ) {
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
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                CheckboxPreference(
                    title = stringResource(R.string.preset_pack_select_all),
                    summary = stringResource(R.string.preset_selected_count, effectiveSelectedIds.size),
                    checked = allSelected,
                    enabled = !busy && presets.isNotEmpty(),
                    onCheckedChange = { checked ->
                        selectedIds = if (checked) presetIds else emptySet()
                    },
                )
                RowDivider()
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
                    presets.forEachIndexed { index, preset ->
                        if (index > 0) RowDivider()
                        CheckboxPreference(
                            title = preset.name,
                            checked = preset.id in effectiveSelectedIds,
                            enabled = !busy,
                            onCheckedChange = { checked ->
                                selectedIds =
                                    if (checked) {
                                        selectedIds + preset.id
                                    } else {
                                        selectedIds - preset.id
                                    }
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(UiDimens.Large))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
            ) {
                Button(
                    onClick = {
                        val ids = effectiveSelectedIds
                        if (ids.isEmpty() || busy) return@Button
                        val selectedPresets = presets.filter { it.id in ids }
                        val suggestedName =
                            if (selectedPresets.size == 1) {
                                val base =
                                    selectedPresets
                                        .single()
                                        .name
                                        .trim()
                                        .replace(Regex("""[\\/:*?"<>|]"""), "_")
                                        .ifBlank { "preset" }
                                "$base.$PRESET_PACK_EXTENSION"
                            } else {
                                "viper4android-presets.$PRESET_PACK_EXTENSION"
                            }
                        busy = true
                        pendingExportIds = ids
                        exportLauncher.launch(suggestedName)
                    },
                    enabled = !busy && effectiveSelectedIds.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.preset_pack_action_export),
                        style = MiuixTheme.textStyles.button,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = {
                        val ids = effectiveSelectedIds
                        if (ids.isEmpty() || busy) return@Button
                        busy = true
                        onSharePack(ids) { uri, name ->
                            busy = false
                            if (uri == null) {
                                onNotify(shareFailedStr)
                                return@onSharePack
                            }
                            val shareIntent =
                                Intent(Intent.ACTION_SEND).apply {
                                    type = PRESET_PACK_MIME_TYPE
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, name ?: shareTitle)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, shareTitle))
                            }.onSuccess {
                                onDismissRequest()
                            }.onFailure {
                                onNotify(shareFailedStr)
                            }
                        }
                    },
                    enabled = !busy && effectiveSelectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.preset_pack_action_share),
                        style = MiuixTheme.textStyles.button,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
