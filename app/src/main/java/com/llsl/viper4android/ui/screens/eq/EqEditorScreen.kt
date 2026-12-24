package com.llsl.viper4android.ui.screens.eq

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.effect.AbPreviewSlot
import com.llsl.viper4android.effect.AbPreviewState
import com.llsl.viper4android.effect.AutoEqParser
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.components.EqEditorContent
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.LocalViperContentBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.screens.preset.AbPreviewBar
import com.llsl.viper4android.ui.screens.preset.AbPreviewEndedSnackbarEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.FabPosition
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PlainTooltip
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TooltipAnchorPosition
import top.yukonga.miuix.kmp.basic.TooltipBox
import top.yukonga.miuix.kmp.basic.TooltipDefaults
import top.yukonga.miuix.kmp.basic.rememberTooltipState
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Import
import top.yukonga.miuix.kmp.icon.symbol.Redo
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

private const val MAX_EQ_HISTORY = 30
private const val HISTORY_COALESCE_MS = 350L
private val EqToolbarBottomClearance = 84.dp
private val EqPreviewGroupKeys = setOf(Effects.equalizer.effectKey)

@Composable
fun EqEditorScreen(
    bands: List<Float>,
    onBandsChange: (List<Double>) -> Unit,
    presetId: Long?,
    presets: List<EqPreset>,
    onPresetSelect: (Long) -> Unit,
    onPresetAdd: (String) -> Unit,
    onPresetDelete: (Long) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    currentState: EffectState,
    bandCount: Int = 10,
    abPreviewState: AbPreviewState = AbPreviewState(),
    onPreviewSlotChanged: (
        slot: AbPreviewSlot,
        target: EffectState,
        selectedKeys: Set<String>,
        blockedKeys: Set<String>,
        label: String,
    ) -> Unit = { _, _, _, _, _ -> },
    onPreviewEndedReasonConsumed: () -> Unit = {},
    onCancelPreview: () -> Unit = {},
    onApplyPreview: (target: EffectState, onComplete: (Boolean) -> Unit) -> Unit = { _, onComplete ->
        onComplete(false)
    },
) {
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snackbarHostState by remember { mutableStateOf<SnackbarHostState?>(null) }

    val undoStack = remember { mutableStateListOf<List<Double>>() }
    val redoStack = remember { mutableStateListOf<List<Double>>() }
    var lastHistoryPushMs by remember { mutableLongStateOf(0L) }

    var showToolsSheet by remember { mutableStateOf(false) }
    var mountToolsSheet by remember { mutableStateOf(false) }
    var showAutoEqDialog by remember { mutableStateOf(false) }
    var mountAutoEqDialog by remember { mutableStateOf(false) }
    var pendingExportText by remember { mutableStateOf<String?>(null) }

    val autoEqLabel = stringResource(R.string.eq_autoeq_title)
    val autoEqImportedStr = stringResource(R.string.eq_autoeq_imported)
    val normalizedStr = stringResource(R.string.eq_tool_normalized)
    val exportSuccessStr = stringResource(R.string.eq_export_success)
    val exportFailedStr = stringResource(R.string.eq_export_failed)
    val previewBands =
        if (abPreviewState.active && abPreviewState.label == autoEqLabel) {
            abPreviewState.candidateB?.eq?.bands
        } else {
            null
        }
    val previewActive = abPreviewState.active && previewBands != null

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val content = pendingExportText
            pendingExportText = null
            if (uri == null || content == null) return@rememberLauncherForActivityResult
            scope.launch {
                val ok = writeGraphicEqFile(context, uri, content)
                scope.showViperSnackbar(snackbarHostState, if (ok) exportSuccessStr else exportFailedStr)
            }
        }

    fun currentDoubleBands(): List<Double> = List(bandCount) { index -> bands.getOrElse(index) { 0f }.toDouble() }

    fun cancelPreview() {
        if (abPreviewState.active) {
            onCancelPreview()
        }
    }

    fun bandsDiffer(
        first: List<Double>,
        second: List<Double>,
    ): Boolean =
        first.size != second.size ||
            first.indices.any { abs(first[it] - second[it]) > 0.01 }

    fun previewTargetState(previewBands: List<Double>): EffectState {
        val currentBands = currentDoubleBands()
        return currentState.copy(
            eq =
                currentState.eq.copy(
                    bandCount = previewBands.size,
                    bands = previewBands,
                    presetId = if (bandsDiffer(currentBands, previewBands)) null else currentState.eq.presetId,
                ),
        )
    }

    fun pushUndoSnapshot(snapshot: List<Double>) {
        if (undoStack.lastOrNull() == snapshot) return
        if (undoStack.size >= MAX_EQ_HISTORY) {
            undoStack.removeAt(0)
        }
        undoStack.add(snapshot)
    }

    fun applyBandsWithUndo(
        next: List<Double>,
        forceSnapshot: Boolean = false,
    ) {
        val current = currentDoubleBands()
        if (!bandsDiffer(current, next)) return

        val now = System.currentTimeMillis()
        if (forceSnapshot || now - lastHistoryPushMs > HISTORY_COALESCE_MS) {
            pushUndoSnapshot(current)
            lastHistoryPushMs = now
        }
        redoStack.clear()
        onBandsChange(next)
    }

    fun applyEditedBands(next: List<Double>) {
        cancelPreview()
        applyBandsWithUndo(next)
    }

    fun selectPreset(id: Long) {
        cancelPreview()
        pushUndoSnapshot(currentDoubleBands())
        redoStack.clear()
        lastHistoryPushMs = 0L
        onPresetSelect(id)
    }

    fun resetBands() {
        cancelPreview()
        pushUndoSnapshot(currentDoubleBands())
        redoStack.clear()
        lastHistoryPushMs = 0L
        onReset()
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        val current = currentDoubleBands()
        if (redoStack.size >= MAX_EQ_HISTORY) {
            redoStack.removeAt(0)
        }
        redoStack.add(current)
        lastHistoryPushMs = 0L
        onBandsChange(previous)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        pushUndoSnapshot(currentDoubleBands())
        lastHistoryPushMs = 0L
        onBandsChange(next)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)

        ViperGlassScaffold(
            title = stringResource(R.string.section_equalizer),
            expandable = !isWideWindow,
            isContentScrolled = listState.canScrollBackward,
            navigationIcon = { MiuixBackButton(onClick = onBack) },
            floatingActionButtonPosition = FabPosition.Center,
            floatingActionButton = {
                if (!previewActive) {
                    val blurEnabled = LocalViperBlurEnabled.current
                    val toolbarBackdrop = if (blurEnabled) LocalViperContentBackdrop.current else null
                    GlassFloatingToolbar(
                        backdrop = toolbarBackdrop,
                        outSidePadding = PaddingValues(horizontal = UiDimens.Large, vertical = UiDimens.Medium),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(UiDimens.XSmall),
                            modifier = Modifier.padding(horizontal = UiDimens.Medium, vertical = UiDimens.XSmall),
                        ) {
                            EqToolbarIconButton(
                                symbol = MiuixIcons.Symbol.Undo,
                                contentDescription = stringResource(R.string.eq_action_undo),
                                enabled = undoStack.isNotEmpty(),
                                onClick = ::undo,
                            )
                            EqToolbarIconButton(
                                symbol = MiuixIcons.Symbol.Redo,
                                contentDescription = stringResource(R.string.eq_action_redo),
                                enabled = redoStack.isNotEmpty(),
                                onClick = ::redo,
                            )
                            EqToolbarIconButton(
                                symbol = MiuixIcons.Symbol.Tune,
                                contentDescription = stringResource(R.string.eq_tools_title),
                                enabled = true,
                                onClick = {
                                    mountToolsSheet = true
                                    showToolsSheet = true
                                },
                            )
                            EqToolbarIconButton(
                                symbol = MiuixIcons.Symbol.Import,
                                contentDescription = stringResource(R.string.eq_autoeq_title),
                                enabled = true,
                                onClick = {
                                    mountAutoEqDialog = true
                                    showAutoEqDialog = true
                                },
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (previewActive) {
                    AutoEqPreviewBottomBar(
                        abPreviewState = abPreviewState,
                        onSelectSlot = { slot ->
                            val activePreviewBands = previewBands
                            onPreviewSlotChanged(
                                slot,
                                previewTargetState(activePreviewBands),
                                EqPreviewGroupKeys,
                                emptySet(),
                                autoEqLabel,
                            )
                        },
                        onCancel = {
                            onCancelPreview()
                        },
                        onApply = {
                            val activePreviewBands = previewBands
                            val snapshot = currentDoubleBands()
                            onApplyPreview(previewTargetState(activePreviewBands)) { ok ->
                                if (ok) {
                                    if (bandsDiffer(snapshot, activePreviewBands)) {
                                        pushUndoSnapshot(snapshot)
                                        redoStack.clear()
                                        lastHistoryPushMs = 0L
                                    }
                                    scope.showViperSnackbar(snackbarHostState, autoEqImportedStr)
                                }
                            }
                        },
                    )
                }
            },
            overlay = {
                val currentHost = LocalViperSnackbarHostState.current
                LaunchedEffect(currentHost) { snackbarHostState = currentHost }
                AbPreviewEndedSnackbarEffect(
                    endedReason = abPreviewState.endedReason,
                    onConsumed = onPreviewEndedReasonConsumed,
                )
            },
            dialogs = {
                if (mountToolsSheet) {
                    EqToolsSheet(
                        show = showToolsSheet,
                        onNormalize = {
                            applyBandsWithUndo(
                                AutoEqParser.normalizeHeadroom(currentDoubleBands()),
                                forceSnapshot = true,
                            )
                            scope.showViperSnackbar(snackbarHostState, normalizedStr)
                        },
                        onInvert = {
                            applyBandsWithUndo(
                                AutoEqParser.invertBands(currentDoubleBands()),
                                forceSnapshot = true,
                            )
                        },
                        onSmooth = {
                            applyBandsWithUndo(
                                AutoEqParser.smoothBands(currentDoubleBands()),
                                forceSnapshot = true,
                            )
                        },
                        onTilt = { slope ->
                            applyBandsWithUndo(
                                AutoEqParser.tiltBands(currentDoubleBands(), slope),
                                forceSnapshot = true,
                            )
                        },
                        onShift = { delta ->
                            applyBandsWithUndo(
                                AutoEqParser.shiftBands(currentDoubleBands(), delta),
                                forceSnapshot = true,
                            )
                        },
                        onExportGraphicEq = {
                            pendingExportText = AutoEqParser.formatGraphicEq(currentDoubleBands(), bandCount)
                            exportLauncher.launch("viper4android-$bandCount-band-graphic-eq.txt")
                        },
                        onReset = {
                            pushUndoSnapshot(currentDoubleBands())
                            redoStack.clear()
                            lastHistoryPushMs = 0L
                            onReset()
                        },
                        onDismissRequest = { showToolsSheet = false },
                        onDismissFinished = {
                            if (!showToolsSheet) mountToolsSheet = false
                        },
                    )
                }

                if (mountAutoEqDialog) {
                    AutoEqImportDialog(
                        show = showAutoEqDialog,
                        bandCount = bandCount,
                        currentBands = currentDoubleBands(),
                        onPreview = { blendedBands ->
                            onPreviewSlotChanged(
                                AbPreviewSlot.B,
                                previewTargetState(blendedBands),
                                EqPreviewGroupKeys,
                                emptySet(),
                                autoEqLabel,
                            )
                        },
                        onDismiss = { showAutoEqDialog = false },
                        onDismissFinished = {
                            if (!showAutoEqDialog) mountAutoEqDialog = false
                        },
                    )
                }
            },
        ) { paddingValues, scrollModifier ->
            val layoutDirection = LocalLayoutDirection.current
            val basePadding =
                PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                    end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + EqToolbarBottomClearance,
                )
            if (isWideWindow) {
                EqEditorContent(
                    bands = bands,
                    onBandsChange = ::applyEditedBands,
                    presetId = presetId,
                    presets = presets,
                    onPresetSelect = ::selectPreset,
                    onPresetAdd = { name ->
                        cancelPreview()
                        onPresetAdd(name)
                    },
                    onPresetDelete = { id ->
                        cancelPreview()
                        onPresetDelete(id)
                    },
                    onReset = ::resetBands,
                    bandCount = bandCount,
                    twoPane = true,
                    listState = listState,
                    contentPadding = basePadding,
                    scrollModifier = scrollModifier,
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = basePadding,
                    overscrollEffect = null,
                    modifier = scrollModifier,
                ) {
                    item(key = "eq_editor_content", contentType = "eq_editor") {
                        EqEditorContent(
                            bands = bands,
                            onBandsChange = ::applyEditedBands,
                            presetId = presetId,
                            presets = presets,
                            onPresetSelect = ::selectPreset,
                            onPresetAdd = { name ->
                                cancelPreview()
                                onPresetAdd(name)
                            },
                            onPresetDelete = { id ->
                                cancelPreview()
                                onPresetDelete(id)
                            },
                            onReset = ::resetBands,
                            bandCount = bandCount,
                            scrollableBands = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoEqPreviewBottomBar(
    abPreviewState: AbPreviewState,
    onSelectSlot: (AbPreviewSlot) -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit,
) {
    ViperGlassBottomBar {
        Column(
            verticalArrangement = Arrangement.spacedBy(UiDimens.Medium),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
        ) {
            AbPreviewBar(
                abPreviewState = abPreviewState,
                canPreviewB = true,
                onSelectSlot = onSelectSlot,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val cancelColors = ButtonDefaults.buttonColors()
                val applyColors = ButtonDefaults.buttonColorsPrimary()
                Button(
                    onClick = onCancel,
                    colors = cancelColors,
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = UiDimens.MinTouchTarget),
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                        color = cancelColors.contentColor,
                        style = MiuixTheme.textStyles.button,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onApply,
                    colors = applyColors,
                    modifier =
                        Modifier
                            .weight(1.4f)
                            .defaultMinSize(minHeight = UiDimens.MinTouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.eq_autoeq_apply),
                        color = applyColors.contentColor,
                        style = MiuixTheme.textStyles.button,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private suspend fun writeGraphicEqFile(
    context: Context,
    uri: Uri,
    text: String,
): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(text.toByteArray(Charsets.UTF_8))
            } != null
        }.getOrDefault(false)
    }

@Composable
private fun EqToolbarIconButton(
    symbol: VariableSymbol,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(text = contentDescription)
            }
        },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier =
                Modifier.semantics {
                    role = Role.Button
                    if (!enabled) disabled()
                },
        ) {
            Symbol(
                symbol = symbol,
                contentDescription = contentDescription,
                weight = SymbolWeights.Medium,
                tint =
                    if (enabled) {
                        MiuixTheme.colorScheme.onSurface
                    } else {
                        MiuixTheme.colorScheme.disabledOnSurface
                    },
                modifier = Modifier.size(UiDimens.IconMedium),
            )
        }
    }
}
