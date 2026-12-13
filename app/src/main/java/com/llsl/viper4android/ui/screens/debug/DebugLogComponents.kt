package com.llsl.viper4android.ui.screens.debug

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.theme.ViperSemanticColors
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class LogSourceFilter { ALL, APP, DRIVER }

internal enum class LogLevelFilter { ALL, INFO, DEBUG, WARN, ERROR }

@Composable
internal fun DebugLogSearchField(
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
internal fun SourceFilterRow(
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
internal fun LevelFilterRow(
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
internal fun StreamErrorBanner(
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

internal fun matchesSource(
    entry: LogEntry,
    filter: LogSourceFilter,
): Boolean =
    when (filter) {
        LogSourceFilter.ALL -> true
        LogSourceFilter.APP -> entry.source == LogSource.APP
        LogSourceFilter.DRIVER -> entry.source == LogSource.DRIVER
    }

internal fun matchesLevel(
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
internal fun colorForEntry(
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
