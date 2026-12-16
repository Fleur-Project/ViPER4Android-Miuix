package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.RichText
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCard
import com.llsl.viper4android.ui.components.ViperDialog
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.liquid.ViperLiquidSwitch
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

private val EffectHorizontalPadding = UiDimens.Standard
private val EffectCardVerticalPadding = UiDimens.XSmall
private val EffectContentPadding = EffectHorizontalPadding
private val EffectHeaderIconSize = UiDimens.IconMedium
private val EffectHeaderHorizontalPadding = EffectHorizontalPadding
private val EffectHeaderVerticalPadding = UiDimens.Large

internal fun snapStep5(
    value: Float,
    min: Int,
    max: Int,
): Int = ((value / 5f).roundToInt() * 5).coerceIn(min, max)

internal fun scaleToDb(scale: Number): Double = 20.0 * log10(scale.toDouble())

internal fun dbToScale(db: Double): Float = 10.0.pow(db / 20.0).toFloat()

@Composable
fun EffectSection(
    title: String,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    descriptionRes: Int,
    modifier: Modifier = Modifier,
    icon: VariableSymbol? = null,
    summary: String? = null,
    hasEnableSwitch: Boolean = true,
    toggleOnly: Boolean = false,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    var showHelpDialog by rememberSaveable { mutableStateOf(false) }
    var mountHelpDialog by remember { mutableStateOf(false) }
    val expandedLabel = stringResource(R.string.state_expanded)
    val collapsedLabel = stringResource(R.string.state_collapsed)
    val helpLabel = stringResource(R.string.effect_help_long_press)
    val haptic = LocalHapticFeedback.current
    val chevronRotationState =
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            label = "effect_chevron",
        )

    ViperCard(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = EffectCardVerticalPadding),
    ) {
        Column {
            // Keep click and long-press scoped to the header so expanded sliders do not toggle collapse.
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics {
                            if (toggleOnly) {
                                toggleableState = ToggleableState(enabled)
                            } else {
                                stateDescription = if (expanded) expandedLabel else collapsedLabel
                            }
                        }.combinedClickable(
                            role = if (toggleOnly) Role.Switch else Role.Button,
                            onClick =
                                if (toggleOnly) {
                                    { onEnabledChange(!enabled) }
                                } else {
                                    { expanded = !expanded }
                                },
                            onLongClickLabel = helpLabel,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                mountHelpDialog = true
                                showHelpDialog = true
                            },
                        ),
            ) {
                BasicComponent(
                    title = title,
                    summary = summary,
                    startAction =
                        if (icon != null) {
                            {
                                Symbol(
                                    symbol = icon,
                                    contentDescription = null,
                                    weight = SymbolWeights.Medium,
                                    tint =
                                        if (enabled) {
                                            MiuixTheme.colorScheme.primary
                                        } else {
                                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        },
                                    modifier = Modifier.size(EffectHeaderIconSize),
                                )
                            }
                        } else {
                            null
                        },
                    endActions = {
                        if (hasEnableSwitch) {
                            val switchModifier =
                                if (toggleOnly) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier.semantics { contentDescription = title }
                                }
                            if (isLiquidGlassSelected()) {
                                ViperLiquidSwitch(
                                    checked = enabled,
                                    onCheckedChange = if (toggleOnly) null else onEnabledChange,
                                    modifier = switchModifier,
                                )
                            } else {
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = if (toggleOnly) null else onEnabledChange,
                                    modifier = switchModifier,
                                )
                            }
                        }
                        if (!toggleOnly) {
                            if (hasEnableSwitch) {
                                Spacer(modifier = Modifier.width(UiDimens.Small))
                            }
                            Symbol(
                                symbol = MiuixIcons.Symbol.ExpandMore1,
                                contentDescription = null,
                                weight = SymbolWeights.Medium,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                modifier =
                                    Modifier
                                        .size(UiDimens.IconSmall)
                                        .graphicsLayer { rotationZ = chevronRotationState.value },
                            )
                        }
                    },
                    insideMargin =
                        PaddingValues(
                            horizontal = EffectHeaderHorizontalPadding,
                            vertical = EffectHeaderVerticalPadding,
                        ),
                )
            }

            if (!toggleOnly) {
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = EffectContentPadding,
                                    end = EffectContentPadding,
                                    bottom = EffectContentPadding,
                                ),
                    ) {
                        content()
                    }
                }
            }
        }
    }

    if (mountHelpDialog || showHelpDialog) {
        ViperDialog(
            onDismissRequest = { showHelpDialog = false },
            show = showHelpDialog,
            title = title,
            onDismissFinished = {
                if (!showHelpDialog) mountHelpDialog = false
            },
        ) {
            val maxHeight =
                with(LocalDensity.current) {
                    LocalWindowInfo.current.containerSize.height
                        .toDp() / 2
                }
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f, fill = false)) {
                    ScrollableDialogBody(modifier = Modifier.heightIn(max = maxHeight)) {
                        RichText(text = stringResource(descriptionRes))
                    }
                }
                Spacer(modifier = Modifier.height(UiDimens.Standard))
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.ok),
                    onClick = { showHelpDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }
}
