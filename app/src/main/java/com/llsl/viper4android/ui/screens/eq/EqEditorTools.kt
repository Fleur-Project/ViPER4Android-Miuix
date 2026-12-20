package com.llsl.viper4android.ui.screens.eq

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
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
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
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.AutoEqParser
import com.llsl.viper4android.ui.components.ActionRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EqToolsSheet(
    show: Boolean,
    onNormalize: () -> Unit,
    onInvert: () -> Unit,
    onSmooth: () -> Unit,
    onTilt: (Double) -> Unit,
    onShift: (Double) -> Unit,
    onReset: () -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val windowHeightDp = with(LocalDensity.current) { containerHeightPx.toDp() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassBottomSheet(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = LocalViperBackdrop.current,
        progressiveBlur = true,
        title = stringResource(R.string.eq_tools_title),
        startAction = {
            GlassIconButton(onClick = onDismissRequest) {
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
                    .heightIn(max = windowHeightDp * 0.7f)
                    .padding(
                        top = sheetPadding.calculateTopPadding(),
                        bottom = maxOf(sheetPadding.calculateBottomPadding(), navBottomInset) + UiDimens.Standard,
                    ),
        ) {
            GlassCard {
                ActionRow(
                    label = stringResource(R.string.eq_tool_normalize),
                    subtitle = stringResource(R.string.eq_tool_normalize_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onNormalize()
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_invert),
                    subtitle = stringResource(R.string.eq_tool_invert_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onInvert()
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_smooth),
                    subtitle = stringResource(R.string.eq_tool_smooth_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onSmooth()
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_tilt_warm),
                    subtitle = stringResource(R.string.eq_tool_tilt_warm_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onTilt(-2.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_tilt_bright),
                    subtitle = stringResource(R.string.eq_tool_tilt_bright_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onTilt(2.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_shift_down),
                    subtitle = stringResource(R.string.eq_tool_shift_down_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onShift(-1.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_shift_up),
                    subtitle = stringResource(R.string.eq_tool_shift_up_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onShift(1.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.action_reset),
                    subtitle = stringResource(R.string.eq_tool_reset_desc),
                    symbol = MiuixIcons.Symbol.Reset,
                    onClick = {
                        onReset()
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

@Composable
internal fun AutoEqImportDialog(
    show: Boolean,
    bandCount: Int,
    onImport: (List<Double>) -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val textState = remember { TextFieldState() }
    var showError by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (show) {
            textState.clearText()
            showError = false
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = stringResource(R.string.eq_autoeq_title),
        summary = stringResource(R.string.eq_autoeq_hint, bandCount),
        onDismissFinished = onDismissFinished,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            GlassTextField(
                state = textState,
                label = stringResource(R.string.eq_autoeq_field_label),
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 6),
                modifier = Modifier.fillMaxWidth(),
            )
            if (showError) {
                Spacer(modifier = Modifier.height(UiDimens.Small))
                Text(
                    text = stringResource(R.string.eq_autoeq_invalid),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                )
            }
            Spacer(modifier = Modifier.height(UiDimens.Large))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                ViperGlassDialogButton(
                    text = stringResource(R.string.eq_autoeq_apply),
                    onClick = {
                        val parsed = AutoEqParser.parseGraphicEq(textState.text.toString(), bandCount).getOrNull()
                        if (parsed == null) {
                            showError = true
                        } else {
                            onImport(parsed)
                            onDismiss()
                        }
                    },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
