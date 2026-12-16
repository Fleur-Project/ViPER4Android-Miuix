package com.llsl.viper4android.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangle
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.liquid.LocalLiquidBackgroundBackdrop
import com.llsl.viper4android.ui.components.liquid.LocalLiquidContentBackdrop
import com.llsl.viper4android.ui.components.liquid.ViperLiquidButton
import com.llsl.viper4android.ui.components.liquid.ViperLiquidIconButton
import com.llsl.viper4android.ui.components.liquid.ViperLiquidSwitch
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import com.llsl.viper4android.ui.components.liquid.viperLiquidSurface
import com.llsl.viper4android.ui.theme.LocalViperLiquidPalette
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical

private val DialogDividerPadding = UiDimens.Standard
private val DialogEmptyVerticalPadding = UiDimens.IconLarge
private val DialogIconActionPadding = UiDimens.Medium
private val DialogIconActionSpacing = UiDimens.XSmall
private val DialogIndicatorSize = UiDimens.Medium
private val DialogLeadingIconSize = UiDimens.IconLarge
private val DialogRowHorizontalPadding = UiDimens.Standard
private val DialogListItemVerticalPadding = UiDimens.Medium
private val DialogSmallIconSize = UiDimens.IconMedium

@Composable
fun MiuixBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.action_back),
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val iconContent: @Composable () -> Unit = {
        Symbol(
            symbol = MiuixIcons.Symbol.Back,
            contentDescription = contentDescription,
            weight = SymbolWeights.Medium,
            tint = MiuixTheme.colorScheme.onSurface,
            modifier =
                Modifier
                    .size(UiDimens.GlassTopBarIcon)
                    .graphicsLayer {
                        if (isRtl) scaleX = -1f
                    },
        )
    }
    if (isLiquidGlassSelected()) {
        ViperLiquidIconButton(
            onClick = onClick,
            backdrop = LocalLiquidContentBackdrop.current,
            modifier = modifier.semantics { role = Role.Button },
            content = iconContent,
        )
    } else {
        GlassIconButton(
            onClick = onClick,
            inheritTopBarMaterial = true,
            modifier = modifier.semantics { role = Role.Button },
            content = iconContent,
        )
    }
}

@Composable
fun DialogSectionLabel(
    label: String,
    modifier: Modifier = Modifier.padding(top = UiDimens.Medium),
) {
    SmallTitle(
        text = label,
        insideMargin = PaddingValues(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
        modifier = modifier,
    )
}

@Composable
fun DialogCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ViperCard(modifier = modifier.fillMaxWidth()) {
        content()
    }
}

/** Shared surface card switching cleanly between Miuix [Card] and Liquid Glass card styling. */
@Composable
fun ViperCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickRole: Role = Role.Button,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.Sink,
    showIndication: Boolean = true,
    insideMargin: PaddingValues = PaddingValues(UiDimens.None),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (isLiquidGlassSelected()) {
        CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onSurface) {
            Column(
                modifier =
                    modifier
                        .viperLiquidSurface(
                            backdrop = LocalLiquidBackgroundBackdrop.current,
                            shape = RoundedRectangle(UiDimens.Standard),
                            blurRadius = 10.dp,
                            refractionHeight = 8.dp,
                            refractionAmount = 14.dp,
                            highlight = { Highlight.Ambient.copy(alpha = 0.55f) },
                            shadow = { Shadow(radius = 10.dp, color = Color.Black.copy(alpha = 0.06f)) },
                        ).then(
                            if (onClick != null) {
                                Modifier.clickable(role = clickRole, onClick = onClick)
                            } else {
                                Modifier
                            },
                        ).padding(insideMargin),
                content = content,
            )
        }
    } else if (onClick != null) {
        Card(
            onClick = onClick,
            pressFeedbackType = pressFeedbackType,
            showIndication = showIndication,
            insideMargin = insideMargin,
            modifier = modifier,
            content = content,
        )
    } else {
        Card(
            insideMargin = insideMargin,
            modifier = modifier,
            content = content,
        )
    }
}

/** Vertically scrollable dialog/sheet body with explicit over-scroll and disabled default overscroll factory. */
@Composable
fun ScrollableDialogBody(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        Column(
            modifier =
                modifier
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState()),
        ) {
            content()
        }
    }
}

@Composable
fun GroupedCardRow(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (isLiquidGlassSelected()) {
        val rowShape =
            RoundedCornerShape(
                topStart = if (isFirst) UiDimens.Standard else UiDimens.None,
                topEnd = if (isFirst) UiDimens.Standard else UiDimens.None,
                bottomEnd = if (isLast) UiDimens.Standard else UiDimens.None,
                bottomStart = if (isLast) UiDimens.Standard else UiDimens.None,
            )
        CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onSurface) {
            Box(
                modifier =
                    modifier
                        .fillMaxWidth()
                        .viperLiquidSurface(
                            backdrop = LocalLiquidBackgroundBackdrop.current,
                            shape = rowShape,
                            blurRadius = 10.dp,
                            refractionHeight = 0.dp,
                            refractionAmount = 0.dp,
                            highlight = { Highlight.Ambient.copy(alpha = 0.35f) },
                            shadow = { null },
                        ),
            ) {
                content()
            }
        }
        return
    }
    val color = CardDefaults.defaultColors().color
    val seamBleed =
        if (!isLast && color.alpha == 1f) {
            Modifier.drawBehind {
                // Extend opaque bottom edge by 2px so 0.5x downscaled RenderNode rasterization cannot AA-bleed black.
                val bleedTop = (size.height - 2f).coerceAtLeast(0f)
                drawRect(
                    color = color,
                    topLeft = Offset(0f, bleedTop),
                    size = Size(size.width, size.height - bleedTop + 2f),
                )
            }
        } else {
            Modifier
        }
    CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onSurfaceContainer) {
        Box(
            modifier =
                modifier
                    .fillMaxWidth()
                    .then(seamBleed)
                    .squircleSurface(
                        color = color,
                        topStart = if (isFirst) UiDimens.Standard else UiDimens.None,
                        topEnd = if (isFirst) UiDimens.Standard else UiDimens.None,
                        bottomEnd = if (isLast) UiDimens.Standard else UiDimens.None,
                        bottomStart = if (isLast) UiDimens.Standard else UiDimens.None,
                    ),
        ) {
            content()
        }
    }
}

/** Shared compact status/metadata pill matching Miuix tag metrics (`10.dp`/`6.dp`). */
@Composable
fun ViperCompactTag(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MiuixTheme.colorScheme.onTertiaryContainer,
    leadingSymbol: VariableSymbol? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .clip(CircleShape)
                .background(containerColor)
                .padding(horizontal = UiDimens.ListItemGap, vertical = UiDimens.Compact),
    ) {
        if (leadingSymbol != null) {
            Symbol(
                symbol = leadingSymbol,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(UiDimens.XSmall))
        }
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DialogEmptyState(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = DialogEmptyVerticalPadding, horizontal = DialogRowHorizontalPadding),
    )
}

/** Centered scrollable empty-state item filling the lazy list viewport. */
fun LazyListScope.centeredEmptyItem(
    @StringRes textRes: Int,
) {
    item {
        Box(
            modifier = Modifier.fillParentMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            DialogEmptyState(text = stringResource(textRes))
        }
    }
}

/** Centered scrollable loading-state item filling the lazy list viewport. */
fun LazyListScope.centeredLoadingItem(
    @StringRes textRes: Int,
) {
    item {
        Box(
            modifier = Modifier.fillParentMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
                modifier = Modifier.padding(horizontal = DialogRowHorizontalPadding),
            ) {
                InfiniteProgressIndicator()
                Text(
                    text = stringResource(textRes),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun DialogIconActionRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = DialogListItemVerticalPadding),
        horizontalArrangement = Arrangement.SpaceEvenly,
        content = content,
    )
}

@Composable
fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = DialogDividerPadding),
    )
}

@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    if (isLiquidGlassSelected()) {
        BasicComponent(
            title = label,
            summary = subtitle,
            enabled = enabled,
            endActions = {
                ViperLiquidSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    enabled = enabled,
                )
            },
            onClick = {
                if (enabled) onCheckedChange(!checked)
            },
        )
    } else {
        SwitchPreference(
            title = label,
            summary = subtitle,
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
fun NavRow(
    label: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    leadingSymbol: VariableSymbol? = null,
    statusColor: Color? = null,
    enabled: Boolean = true,
) {
    ArrowPreference(
        title = label,
        summary = subtitle,
        enabled = enabled,
        startAction =
            when {
                leadingSymbol != null -> {
                    {
                        Symbol(
                            symbol = leadingSymbol,
                            contentDescription = null,
                            weight = SymbolWeights.Regular,
                            tint =
                                if (!enabled) {
                                    MiuixTheme.colorScheme.disabledOnSurface
                                } else {
                                    statusColor ?: MiuixTheme.colorScheme.onSurfaceVariantSummary
                                },
                            modifier = Modifier.size(DialogLeadingIconSize),
                        )
                    }
                }

                statusColor != null -> {
                    {
                        val dotColor = if (!enabled) MiuixTheme.colorScheme.disabledOnSurface else statusColor
                        Canvas(modifier = Modifier.size(DialogIndicatorSize)) {
                            drawCircle(dotColor)
                        }
                    }
                }

                else -> {
                    null
                }
            },
        onClick = onClick,
    )
}

@Composable
fun ActionRow(
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    symbol: VariableSymbol,
) {
    BasicComponent(
        title = label,
        summary = subtitle,
        startAction = {
            Symbol(
                symbol = symbol,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(DialogSmallIconSize),
            )
        },
        onClick = onClick,
    )
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    BasicComponent(
        title = label,
        endActions = {
            Text(
                text = value,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun IndicatorInfoRow(
    label: String,
    indicatorColor: Color,
    statusLabel: String? = null,
) {
    BasicComponent(
        title = label,
        endActions = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (statusLabel != null) {
                    Text(
                        text = statusLabel,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(modifier = Modifier.width(UiDimens.Medium))
                }
                Canvas(modifier = Modifier.size(DialogIndicatorSize)) {
                    drawCircle(indicatorColor)
                }
            }
        },
    )
}

@Composable
fun IconActionItem(
    symbol: VariableSymbol,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    val resolvedTint = if (enabled) tint else MiuixTheme.colorScheme.disabledOnSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            modifier
                .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                .squircleClip(UiDimens.Large)
                .clickable(enabled = enabled, role = Role.Button) { onClick() }
                .padding(DialogIconActionPadding),
    ) {
        Symbol(
            symbol = symbol,
            contentDescription = null,
            weight = SymbolWeights.Medium,
            tint = resolvedTint,
            modifier = Modifier.size(DialogSmallIconSize),
        )
        Spacer(modifier = Modifier.height(DialogIconActionSpacing))
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = resolvedTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PresetActionButtonsRow(
    canDelete: Boolean,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
    ) {
        SingleLineActionButton(
            text = stringResource(R.string.action_save),
            onClick = onSave,
            colors = ButtonDefaults.buttonColorsPrimary(),
            modifier = Modifier.weight(1f),
        )
        SingleLineActionButton(
            text = stringResource(R.string.action_delete),
            onClick = onDelete,
            enabled = canDelete,
            modifier = Modifier.weight(1f),
        )
        SingleLineActionButton(
            text = stringResource(R.string.action_reset),
            onClick = onReset,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SingleLineActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
) {
    if (isLiquidGlassSelected()) {
        val palette = LocalViperLiquidPalette.current
        val isPrimary = colors.containerColor == MiuixTheme.colorScheme.primary
        val tint = if (isPrimary) palette.accent else Color.Unspecified
        val textColor =
            when {
                !enabled -> MiuixTheme.colorScheme.disabledOnSurface
                isPrimary -> palette.onAccent
                else -> MiuixTheme.colorScheme.onSurface
            }
        ViperLiquidButton(
            onClick = onClick,
            backdrop = LocalLiquidBackgroundBackdrop.current,
            enabled = enabled,
            tint = tint,
            modifier = modifier,
        ) {
            Text(
                text = text,
                color = textColor,
                style = MiuixTheme.textStyles.button,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        insideMargin =
            PaddingValues(
                horizontal = UiDimens.Large,
                vertical = ButtonDefaults.InsideMargin.calculateTopPadding(),
            ),
        modifier = modifier,
    ) {
        Text(
            text = text,
            color = if (enabled) colors.contentColor else colors.disabledContentColor,
            style = MiuixTheme.textStyles.button,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
