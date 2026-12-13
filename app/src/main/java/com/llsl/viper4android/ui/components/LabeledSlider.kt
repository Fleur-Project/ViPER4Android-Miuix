package com.llsl.viper4android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.llsl.viper4android.R
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Remove1
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

data class SliderEdit(
    val displayValue: Double,
    val displayRange: ClosedFloatingPointRange<Double>,
    val decimals: Int,
    val onCommit: (Double) -> Unit,
    val unit: String = "",
)

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    valueLabel: String? = null,
    edit: SliderEdit? = null,
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var mountEditDialog by remember { mutableStateOf(false) }
    val canEdit = enabled && edit != null

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = UiDimens.XSmall),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                color =
                    if (enabled) {
                        MiuixTheme.colorScheme.onSurface
                    } else {
                        MiuixTheme.colorScheme.disabledOnSurface
                    },
                modifier = Modifier.weight(1f),
            )
            val resolvedValueText = valueLabel ?: value.roundToInt().toString()
            val valueModifier =
                if (canEdit) {
                    Modifier
                        .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                        .squircleClip(UiDimens.Medium)
                        .semantics {
                            contentDescription = "$label, $resolvedValueText"
                        }.clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.action_edit_value, label),
                        ) {
                            mountEditDialog = true
                            showEditDialog = true
                        }
                } else {
                    Modifier
                }.padding(horizontal = UiDimens.Medium, vertical = UiDimens.XSmall)
            Box(
                modifier = valueModifier,
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = resolvedValueText,
                    style = MiuixTheme.textStyles.body2,
                    color =
                        if (canEdit) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = label
                        if (valueLabel != null) {
                            stateDescription = valueLabel
                        }
                    },
        )
    }

    if (edit != null && mountEditDialog) {
        NumberInputDialog(
            label = label,
            edit = edit,
            show = showEditDialog,
            onDismiss = { showEditDialog = false },
            onDismissFinished = {
                if (!showEditDialog) mountEditDialog = false
            },
        )
    }
}

internal fun formatSliderValue(
    value: Double,
    decimals: Int,
): String =
    if (decimals <= 0) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.${decimals}f", value)
    }

internal fun parseDecimalInput(text: String): Double? =
    text
        .trim()
        .replace(',', '.')
        .toDoubleOrNull()
        ?.takeIf { it.isFinite() }

internal fun stepSliderValue(
    current: Double,
    delta: Double,
    range: ClosedFloatingPointRange<Double>,
    decimals: Int,
): String = formatSliderValue((current + delta).coerceIn(range.start, range.endInclusive), decimals)

@Composable
fun NumberInputDialog(
    label: String,
    edit: SliderEdit,
    onDismiss: () -> Unit,
    show: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
) {
    val min = edit.displayRange.start
    val max = edit.displayRange.endInclusive

    val initialText = formatSliderValue(edit.displayValue, edit.decimals)
    val state = remember { TextFieldState(initialText) }
    val latestInitialText by rememberUpdatedState(initialText)
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(show) {
        if (show) {
            state.setTextAndPlaceCursorAtEnd(latestInitialText)
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    val parsed = parseDecimalInput(state.text.toString())
    val isValidNumber = parsed != null
    val isInRange = isValidNumber && parsed in min..max
    val stepSize = remember(edit.decimals) { 10.0.pow(-edit.decimals.coerceAtLeast(0)) }
    val stepBaseValue = parsed ?: edit.displayValue.coerceIn(min, max)
    val canDecrement = stepBaseValue > min + stepSize * 1e-4
    val canIncrement = stepBaseValue < max - stepSize * 1e-4

    fun stepBy(delta: Double) {
        state.setTextAndPlaceCursorAtEnd(
            stepSliderValue(stepBaseValue, delta, edit.displayRange, edit.decimals),
        )
    }

    val rangeHint =
        if (edit.unit.isNotEmpty()) {
            stringResource(
                R.string.dialog_value_range_unit,
                formatSliderValue(min, edit.decimals),
                formatSliderValue(max, edit.decimals),
                edit.unit,
            )
        } else {
            stringResource(
                R.string.dialog_value_range,
                formatSliderValue(min, edit.decimals),
                formatSliderValue(max, edit.decimals),
            )
        }
    val statusHint =
        when {
            !isValidNumber -> "${stringResource(R.string.dialog_invalid_number)} ($rangeHint)"
            !isInRange -> "${stringResource(R.string.dialog_out_of_range)} ($rangeHint)"
            else -> rangeHint
        }

    fun submitValue() {
        if (isInRange) {
            edit.onCommit(parsed.coerceIn(min, max))
            onDismiss()
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = label,
        onDismissFinished = onDismissFinished,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
            ) {
                IconButton(
                    onClick = { stepBy(-stepSize) },
                    enabled = canDecrement,
                    minWidth = UiDimens.MinTouchTarget,
                    minHeight = UiDimens.MinTouchTarget,
                    cornerRadius = UiDimens.Large,
                    backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Remove1,
                        contentDescription = stringResource(R.string.action_decrease_value),
                        weight = SymbolWeights.Medium,
                        tint =
                            if (canDecrement) {
                                MiuixTheme.colorScheme.onSecondaryContainer
                            } else {
                                MiuixTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f)
                            },
                        modifier = Modifier.size(UiDimens.IconMedium),
                    )
                }
                GlassTextField(
                    state = state,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    label = edit.unit,
                    useLabelAsPlaceholder = edit.unit.isNotEmpty(),
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                    onKeyboardAction = { submitValue() },
                    modifier =
                        Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                )
                IconButton(
                    onClick = { stepBy(stepSize) },
                    enabled = canIncrement,
                    minWidth = UiDimens.MinTouchTarget,
                    minHeight = UiDimens.MinTouchTarget,
                    cornerRadius = UiDimens.Large,
                    backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Add,
                        contentDescription = stringResource(R.string.action_increase_value),
                        weight = SymbolWeights.Medium,
                        tint =
                            if (canIncrement) {
                                MiuixTheme.colorScheme.onSecondaryContainer
                            } else {
                                MiuixTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f)
                            },
                        modifier = Modifier.size(UiDimens.IconMedium),
                    )
                }
            }
            Spacer(modifier = Modifier.height(UiDimens.Medium))
            Text(
                text = statusHint,
                style = MiuixTheme.textStyles.footnote1,
                color =
                    if (isInRange) {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    } else {
                        MiuixTheme.colorScheme.error
                    },
            )
            Spacer(modifier = Modifier.height(UiDimens.Standard))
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
                    text = stringResource(android.R.string.ok),
                    onClick = ::submitValue,
                    enabled = isInRange,
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }
}
