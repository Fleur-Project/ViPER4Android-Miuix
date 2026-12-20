package com.llsl.viper4android.ui.screens.eq

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.effect.AutoEqParser
import com.llsl.viper4android.ui.components.EqEditorContent
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.LocalViperContentBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.components.showViperSnackbar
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
    bandCount: Int = 10,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var snackbarHostState by remember { mutableStateOf<SnackbarHostState?>(null) }

    val undoStack = remember { mutableStateListOf<List<Double>>() }
    val redoStack = remember { mutableStateListOf<List<Double>>() }
    var lastHistoryPushMs by remember { mutableLongStateOf(0L) }

    var showToolsSheet by remember { mutableStateOf(false) }
    var mountToolsSheet by remember { mutableStateOf(false) }
    var showAutoEqDialog by remember { mutableStateOf(false) }
    var mountAutoEqDialog by remember { mutableStateOf(false) }

    val autoEqImportedStr = stringResource(R.string.eq_autoeq_imported)
    val normalizedStr = stringResource(R.string.eq_tool_normalized)

    fun currentDoubleBands(): List<Double> = bands.take(bandCount).map { it.toDouble() }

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
        val changed =
            current.size != next.size ||
                current.indices.any { abs(current[it] - next[it]) > 0.01 }
        if (!changed) return

        val now = System.currentTimeMillis()
        if (forceSnapshot || now - lastHistoryPushMs > HISTORY_COALESCE_MS) {
            pushUndoSnapshot(current)
            lastHistoryPushMs = now
        }
        redoStack.clear()
        onBandsChange(next)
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
            },
            overlay = {
                val currentHost = LocalViperSnackbarHostState.current
                LaunchedEffect(currentHost) { snackbarHostState = currentHost }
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
                        onImport = { parsed ->
                            applyBandsWithUndo(parsed, forceSnapshot = true)
                            scope.showViperSnackbar(snackbarHostState, autoEqImportedStr)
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
                    onBandsChange = { next -> applyBandsWithUndo(next) },
                    presetId = presetId,
                    presets = presets,
                    onPresetSelect = { id ->
                        pushUndoSnapshot(currentDoubleBands())
                        redoStack.clear()
                        lastHistoryPushMs = 0L
                        onPresetSelect(id)
                    },
                    onPresetAdd = onPresetAdd,
                    onPresetDelete = onPresetDelete,
                    onReset = {
                        pushUndoSnapshot(currentDoubleBands())
                        redoStack.clear()
                        lastHistoryPushMs = 0L
                        onReset()
                    },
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
                            onBandsChange = { next -> applyBandsWithUndo(next) },
                            presetId = presetId,
                            presets = presets,
                            onPresetSelect = { id ->
                                pushUndoSnapshot(currentDoubleBands())
                                redoStack.clear()
                                lastHistoryPushMs = 0L
                                onPresetSelect(id)
                            },
                            onPresetAdd = onPresetAdd,
                            onPresetDelete = onPresetDelete,
                            onReset = {
                                pushUndoSnapshot(currentDoubleBands())
                                redoStack.clear()
                                lastHistoryPushMs = 0L
                                onReset()
                            },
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
