package com.llsl.viper4android.ui.screens.debug

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.DialogEmptyState
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.IconActionItem
import com.llsl.viper4android.ui.components.LocalViperContentBackdrop
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.theme.ViperSemanticColors
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ArrowDown
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogSourceFilter { ALL, APP, DRIVER }

private enum class LogLevelFilter { ALL, INFO, DEBUG, WARN, ERROR }

private enum class DebugDialog { EXPORT, CLEAR, DISABLE }

@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun DebugLogScreen(
    onDisableDebug: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val state = remember { DebugLogState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var sourceFilter by rememberSaveable { mutableStateOf(LogSourceFilter.ALL) }
    var levelFilter by rememberSaveable { mutableStateOf(LogLevelFilter.ALL) }
    val searchState = rememberTextFieldState()
    var activeDialog by remember { mutableStateOf<DebugDialog?>(null) }
    var mountedDialogs by remember { mutableStateOf(emptySet<DebugDialog>()) }
    var exportTimestamp by remember { mutableStateOf("") }
    val semanticColors = ViperThemeTokens.semanticColors
    val clearedStr = stringResource(R.string.debug_cleared)
    val logCopiedStr = stringResource(R.string.debug_log_copied)
    val logCopyClipLabel = stringResource(R.string.debug_log_copy_label)

    fun openDialog(dialog: DebugDialog) {
        mountedDialogs = mountedDialogs + dialog
        activeDialog = dialog
    }

    fun copyLogEntry(
        rawText: String,
        snackbarHostState: SnackbarHostState?,
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(logCopyClipLabel, rawText))
        scope.showViperSnackbar(snackbarHostState, logCopiedStr)
    }

    DisposableEffect(state) {
        state.start(includeFileHistory = true)
        onDispose { state.shutdown() }
    }

    val filteredEntries by remember(state) {
        derivedStateOf {
            val query = searchState.text.toString()
            state.visibleEntries.filter { entry ->
                matchesSource(entry, sourceFilter) &&
                    matchesLevel(entry, levelFilter) &&
                    (query.isEmpty() || entry.raw.contains(query, ignoreCase = true))
            }
        }
    }

    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            if (last == null || info.totalItemsCount == 0) {
                true
            } else {
                last.index >= info.totalItemsCount - 1 &&
                    last.offset + last.size <= info.viewportEndOffset + 4
            }
        }
    }

    val lastEntryId = filteredEntries.lastOrNull()?.id
    LaunchedEffect(lastEntryId) {
        if (lastEntryId != null && isAtBottom) {
            listState.animateScrollToItem(filteredEntries.size, scrollOffset = Int.MAX_VALUE)
        }
    }

    ViperGlassScaffold(
        title = stringResource(R.string.debug_log_title),
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        bottomBar = {
            ViperGlassBottomBar {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Small),
                ) {
                    IconActionItem(
                        symbol = MiuixIcons.Symbol.Clear,
                        label = stringResource(R.string.action_clear),
                        enabled = state.totalCount > 0,
                        onClick = { openDialog(DebugDialog.CLEAR) },
                        modifier = Modifier.weight(1f),
                    )
                    IconActionItem(
                        symbol = MiuixIcons.Symbol.Download,
                        label = stringResource(R.string.debug_export_action),
                        enabled = state.totalCount > 0,
                        onClick = {
                            exportTimestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                            openDialog(DebugDialog.EXPORT)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    IconActionItem(
                        symbol = MiuixIcons.Symbol.Close1,
                        label = stringResource(R.string.debug_disable_debug),
                        onClick = { openDialog(DebugDialog.DISABLE) },
                        tint = MiuixTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !isAtBottom && filteredEntries.isNotEmpty(),
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f),
            ) {
                GlassFloatingActionButton(
                    onClick = {
                        scope.launch {
                            listState.animateScrollToItem(filteredEntries.size, scrollOffset = Int.MAX_VALUE)
                        }
                    },
                    backdrop = LocalViperContentBackdrop.current,
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.ArrowDown,
                        contentDescription = stringResource(R.string.debug_jump_to_latest),
                        weight = SymbolWeights.Regular,
                        tint = MiuixTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(UiDimens.IconMedium),
                    )
                }
            }
        },
        dialogs = {
            val snackbarHostState = LocalViperSnackbarHostState.current
            if (DebugDialog.EXPORT in mountedDialogs) {
                ConfirmDialog(
                    title = stringResource(R.string.debug_export_title),
                    body =
                        stringResource(
                            R.string.debug_export_confirm,
                            "$exportTimestamp.app.log",
                            "$exportTimestamp.driver.log",
                        ),
                    confirmLabel = stringResource(R.string.debug_export_action),
                    onConfirm = {
                        val entriesSnapshot = state.visibleEntries.toList()
                        val appContext = context.applicationContext
                        val timestamp = exportTimestamp
                        if (activeDialog == DebugDialog.EXPORT) activeDialog = null
                        scope.launch {
                            val exportedDir =
                                withContext(Dispatchers.IO) {
                                    exportLogs(appContext, entriesSnapshot, timestamp)
                                }
                            scope.showViperSnackbar(
                                hostState = snackbarHostState,
                                message =
                                    if (exportedDir != null) {
                                        appContext.getString(R.string.debug_export_done, exportedDir)
                                    } else {
                                        appContext.getString(R.string.debug_export_failed)
                                    },
                                duration = if (exportedDir != null) SnackbarDuration.Long else SnackbarDuration.Short,
                            )
                        }
                    },
                    onDismiss = { if (activeDialog == DebugDialog.EXPORT) activeDialog = null },
                    show = activeDialog == DebugDialog.EXPORT,
                    onDismissFinished = {
                        if (activeDialog != DebugDialog.EXPORT) mountedDialogs = mountedDialogs - DebugDialog.EXPORT
                    },
                )
            }
            if (DebugDialog.CLEAR in mountedDialogs) {
                ConfirmDialog(
                    title = stringResource(R.string.debug_clear_title),
                    body = stringResource(R.string.debug_clear_confirm),
                    confirmLabel = stringResource(R.string.action_clear),
                    destructive = true,
                    onConfirm = {
                        state.clear()
                        if (activeDialog == DebugDialog.CLEAR) activeDialog = null
                        scope.showViperSnackbar(snackbarHostState, clearedStr)
                    },
                    onDismiss = { if (activeDialog == DebugDialog.CLEAR) activeDialog = null },
                    show = activeDialog == DebugDialog.CLEAR,
                    onDismissFinished = {
                        if (activeDialog != DebugDialog.CLEAR) mountedDialogs = mountedDialogs - DebugDialog.CLEAR
                    },
                )
            }
            if (DebugDialog.DISABLE in mountedDialogs) {
                ConfirmDialog(
                    title = stringResource(R.string.debug_disable_confirm_title),
                    body = stringResource(R.string.debug_disable_confirm_body),
                    confirmLabel = stringResource(R.string.debug_disable_debug),
                    destructive = true,
                    onConfirm = {
                        if (activeDialog == DebugDialog.DISABLE) activeDialog = null
                        onDisableDebug()
                    },
                    onDismiss = { if (activeDialog == DebugDialog.DISABLE) activeDialog = null },
                    show = activeDialog == DebugDialog.DISABLE,
                    onDismissFinished = {
                        if (activeDialog != DebugDialog.DISABLE) mountedDialogs = mountedDialogs - DebugDialog.DISABLE
                    },
                )
            }
        },
    ) { paddingValues, scrollModifier ->
        val snackbarHostState = LocalViperSnackbarHostState.current
        val layoutDirection = LocalLayoutDirection.current
        val horizontalStart = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard
        val horizontalEnd = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard
        val horizontalPadding = PaddingValues(start = horizontalStart, end = horizontalEnd)
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val listContentPadding =
            PaddingValues(
                top = paddingValues.calculateTopPadding() + UiDimens.Medium,
                bottom = maxOf(paddingValues.calculateBottomPadding(), imeBottom) + UiDimens.Medium,
            )
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = listContentPadding,
                overscrollEffect = null,
                modifier = scrollModifier,
            ) {
                item(key = "debug_log_controls", contentType = "debug_log_controls") {
                    DebugLogSearchField(
                        state = searchState,
                        onSearchAction = { keyboardController?.hide() },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontalPadding),
                    )

                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    SourceFilterRow(sourceFilter, semanticColors, horizontalPadding) { sourceFilter = it }
                    LevelFilterRow(levelFilter, semanticColors, horizontalPadding) { levelFilter = it }
                    StreamErrorBanner(
                        appError = state.appStreamError,
                        driverError = state.driverStreamError,
                        modifier = Modifier.padding(horizontalPadding),
                    )

                    Text(
                        text = "${filteredEntries.size} / ${state.totalCount}",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier =
                            Modifier
                                .padding(horizontalPadding)
                                .padding(vertical = UiDimens.XSmall),
                    )
                }

                if (filteredEntries.isEmpty()) {
                    item(key = "debug_log_empty", contentType = "empty_state") {
                        Box(modifier = Modifier.padding(horizontalPadding)) {
                            DialogEmptyState(text = stringResource(R.string.debug_log_empty))
                        }
                    }
                } else {
                    itemsIndexed(
                        filteredEntries,
                        key = { _, entry -> entry.id },
                        contentType = { _, _ -> "debug_log_entry" },
                    ) { index, entry ->
                        val isLast = index == filteredEntries.lastIndex
                        GroupedCardRow(
                            isFirst = index == 0,
                            isLast = isLast,
                            modifier = Modifier.padding(horizontalPadding),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClickLabel = logCopyClipLabel,
                                            onClick = { copyLogEntry(entry.raw, snackbarHostState) },
                                            onLongClickLabel = logCopyClipLabel,
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                copyLogEntry(entry.raw, snackbarHostState)
                                            },
                                        ).padding(
                                            start = UiDimens.Large,
                                            end = UiDimens.Large,
                                            top = if (index == 0) UiDimens.Large else UiDimens.Tiny,
                                            bottom = if (isLast) UiDimens.Large else UiDimens.Tiny,
                                        ),
                            ) {
                                Text(
                                    text = entry.raw,
                                    style = MiuixTheme.textStyles.footnote2,
                                    fontFamily = FontFamily.Monospace,
                                    color = colorForEntry(entry, semanticColors),
                                )
                            }
                        }
                    }
                }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                trackPadding = listContentPadding,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun DebugLogSearchField(
    state: TextFieldState,
    onSearchAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasQuery = state.text.isNotEmpty()
    TextField(
        state = state,
        label = stringResource(R.string.debug_search_hint),
        useLabelAsPlaceholder = true,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearchAction() },
        leadingIcon = {
            Symbol(
                symbol = MiuixIcons.Symbol.Search,
                contentDescription = null,
                weight = SymbolWeights.Regular,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier =
                    Modifier
                        .padding(start = UiDimens.Standard, end = UiDimens.Medium)
                        .size(UiDimens.IconMedium),
            )
        },
        trailingIcon =
            if (hasQuery) {
                {
                    SearchClearButton(
                        onClick = { state.clearText() },
                        contentDescription = stringResource(R.string.action_clear),
                        modifier =
                            Modifier.defaultMinSize(
                                minWidth = UiDimens.MinTouchTarget,
                                minHeight = UiDimens.MinTouchTarget,
                            ),
                    )
                }
            } else {
                null
            },
        modifier = modifier,
    )
}

@Composable
private fun SourceFilterRow(
    selected: LogSourceFilter,
    semanticColors: ViperSemanticColors,
    contentPadding: PaddingValues,
    onSelect: (LogSourceFilter) -> Unit,
) {
    FilterRow(contentPadding = contentPadding) {
        LogSourceFilter.entries.forEach { option ->
            FilterChipButton(
                label = sourceLabel(option),
                isSelected = selected == option,
                accentColor = colorForSource(option, semanticColors),
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun LevelFilterRow(
    selected: LogLevelFilter,
    semanticColors: ViperSemanticColors,
    contentPadding: PaddingValues,
    onSelect: (LogLevelFilter) -> Unit,
) {
    FilterRow(contentPadding = contentPadding) {
        LogLevelFilter.entries.forEach { option ->
            FilterChipButton(
                label = levelLabel(option),
                isSelected = selected == option,
                accentColor = colorForLevel(option, semanticColors),
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun FilterChipButton(
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val bgColor =
        when {
            !isSelected -> MiuixTheme.colorScheme.surfaceContainer
            accentColor == Color.Unspecified -> MiuixTheme.colorScheme.secondaryVariant
            else -> accentColor.copy(alpha = 0.14f)
        }
    val textColor =
        when {
            !isSelected -> MiuixTheme.colorScheme.onSurfaceVariantSummary
            accentColor == Color.Unspecified -> MiuixTheme.colorScheme.onSecondaryVariant
            else -> accentColor
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                .squircleSurface(color = bgColor, cornerRadius = UiDimens.Large)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = UiDimens.Large, vertical = UiDimens.Medium),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            color = textColor,
        )
    }
}

@Composable
private fun FilterRow(
    contentPadding: PaddingValues,
    content: @Composable () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(contentPadding)
                .selectableGroup()
                .padding(bottom = UiDimens.XSmall),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Compact),
    ) { content() }
}

@Composable
private fun StreamErrorBanner(
    appError: DebugStreamError?,
    driverError: DebugStreamError?,
    modifier: Modifier = Modifier,
) {
    if (appError == null && driverError == null) return
    Card(
        insideMargin = PaddingValues(UiDimens.Large),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(bottom = UiDimens.XSmall),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Symbol(
                symbol = MiuixIcons.Symbol.Info,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.error,
                modifier = Modifier.size(UiDimens.IconMedium),
            )
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Tiny)) {
                appError?.let {
                    Text(
                        text = stringResource(R.string.debug_stream_error_app, it.toLocalizedMessage()),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
                driverError?.let {
                    Text(
                        text = stringResource(R.string.debug_stream_error_driver, it.toLocalizedMessage()),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugStreamError.toLocalizedMessage(): String =
    when (this) {
        DebugStreamError.RootRequired -> stringResource(R.string.debug_error_root_required)
        DebugStreamError.SuDenied -> stringResource(R.string.debug_error_su_denied)
        is DebugStreamError.IoError -> detail ?: stringResource(R.string.debug_error_io)
    }

@Composable
private fun sourceLabel(option: LogSourceFilter): String =
    when (option) {
        LogSourceFilter.ALL -> stringResource(R.string.debug_filter_all)
        LogSourceFilter.APP -> stringResource(R.string.debug_filter_app)
        LogSourceFilter.DRIVER -> stringResource(R.string.debug_filter_driver)
    }

@Composable
private fun levelLabel(option: LogLevelFilter): String =
    when (option) {
        LogLevelFilter.ALL -> stringResource(R.string.debug_filter_all)
        LogLevelFilter.INFO -> stringResource(R.string.debug_filter_info)
        LogLevelFilter.DEBUG -> stringResource(R.string.debug_filter_debug)
        LogLevelFilter.WARN -> stringResource(R.string.debug_filter_warn)
        LogLevelFilter.ERROR -> stringResource(R.string.debug_filter_error)
    }

private fun matchesSource(
    entry: LogEntry,
    filter: LogSourceFilter,
): Boolean =
    when (filter) {
        LogSourceFilter.ALL -> true
        LogSourceFilter.APP -> entry.source == LogSource.APP
        LogSourceFilter.DRIVER -> entry.source == LogSource.DRIVER
    }

private fun matchesLevel(
    entry: LogEntry,
    filter: LogLevelFilter,
): Boolean =
    when (filter) {
        LogLevelFilter.ALL -> true
        LogLevelFilter.INFO -> entry.level == LogLevel.INFO
        LogLevelFilter.DEBUG -> entry.level == LogLevel.DEBUG
        LogLevelFilter.WARN -> entry.level == LogLevel.WARN
        LogLevelFilter.ERROR -> entry.level == LogLevel.ERROR
    }

private fun colorForSource(
    source: LogSourceFilter,
    colors: ViperSemanticColors,
): Color =
    when (source) {
        LogSourceFilter.ALL -> Color.Unspecified
        LogSourceFilter.APP -> colors.logSourceApp
        LogSourceFilter.DRIVER -> colors.logSourceDriver
    }

private fun colorForLevel(
    level: LogLevelFilter,
    colors: ViperSemanticColors,
): Color =
    when (level) {
        LogLevelFilter.ALL -> Color.Unspecified
        LogLevelFilter.INFO -> colors.logLevelInfo
        LogLevelFilter.DEBUG -> colors.logLevelDebug
        LogLevelFilter.WARN -> colors.logLevelWarn
        LogLevelFilter.ERROR -> colors.logLevelError
    }

@Composable
private fun colorForEntry(
    entry: LogEntry,
    colors: ViperSemanticColors,
): Color =
    when (entry.level) {
        LogLevel.ERROR -> colors.logLevelError
        LogLevel.WARN -> colors.logLevelWarn
        LogLevel.INFO -> colors.logLevelInfo
        LogLevel.DEBUG -> colors.logLevelDebug
        LogLevel.UNKNOWN -> MiuixTheme.colorScheme.onSurface
    }

private fun exportLogs(
    context: Context,
    entries: List<LogEntry>,
    timestamp: String,
): String? {
    val externalFilesDir = context.getExternalFilesDir(null) ?: return null
    val dir = File(externalFilesDir, "logs")
    return try {
        dir.mkdirs()
        File(dir, "$timestamp.app.log").writeText(
            entries.filter { it.source == LogSource.APP }.joinToString("\n") { it.raw },
        )
        File(dir, "$timestamp.driver.log").writeText(
            entries.filter { it.source == LogSource.DRIVER }.joinToString("\n") { it.raw },
        )
        dir.absolutePath
    } catch (_: Exception) {
        null
    }
}
