package com.llsl.viper4android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.llsl.viper4android.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

private val DialogButtonSpacing = UiDimens.Medium
private val DialogDividerPadding = UiDimens.Standard
private val DialogEmptyVerticalPadding = UiDimens.IconLarge
private val DialogIconActionPadding = UiDimens.Medium
private val DialogIconActionSpacing = UiDimens.XSmall
private val DialogIndicatorSize = UiDimens.Medium
private val DialogLeadingIconSize = UiDimens.IconLarge
private val DialogListMaxHeight = UiDimens.DialogListMaxHeight
private val DialogRowHorizontalPadding = UiDimens.Standard
private val DialogListItemVerticalPadding = UiDimens.Medium
private val DialogRowIconSpacing = UiDimens.Large
private val DialogSmallIconSize = UiDimens.IconMedium

@Composable
fun MiuixBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.action_close),
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Symbol(
            symbol = MiuixIcons.Symbol.Back,
            contentDescription = contentDescription,
            weight = SymbolWeights.Medium,
            tint = MiuixTheme.colorScheme.onBackground,
            modifier =
                Modifier
                    .size(UiDimens.IconLarge)
                    .graphicsLayer {
                        if (isRtl) scaleX = -1f
                    },
        )
    }
}

@Composable
fun DialogSectionLabel(label: String) {
    SmallTitle(
        text = label,
        modifier = Modifier.padding(top = UiDimens.Medium),
    )
}

@Composable
fun DialogCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column { content() }
    }
}

@Composable
fun DialogListCard(
    maxHeight: Dp = DialogListMaxHeight,
    content: LazyListScope.() -> Unit,
) {
    DialogCard {
        DialogList(maxHeight = maxHeight, content = content)
    }
}

@Composable
fun DialogList(
    maxHeight: Dp = DialogListMaxHeight,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier =
            Modifier
                .heightIn(max = maxHeight)
                .overScrollVertical(),
        content = content,
    )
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

@Composable
fun DialogButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DialogButtonSpacing),
        content = content,
    )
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
fun DialogListItemRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = UiDimens.MinTouchTarget)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                ).padding(horizontal = DialogRowHorizontalPadding, vertical = DialogListItemVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DialogRowIconSpacing),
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
    SwitchPreference(
        title = label,
        summary = subtitle,
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
    )
}

@Composable
fun NavRow(
    label: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    statusColor: Color? = null,
) {
    ArrowPreference(
        title = label,
        summary = subtitle,
        startAction =
            when {
                leadingIcon != null -> {
                    {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(DialogLeadingIconSize),
                        )
                    }
                }

                statusColor != null -> {
                    {
                        Canvas(modifier = Modifier.size(DialogIndicatorSize)) {
                            drawCircle(statusColor)
                        }
                    }
                }

                else -> null
            },
        onClick = onClick,
    )
}

@Composable
fun NavRow(
    label: String,
    onClick: () -> Unit,
    leadingSymbol: VariableSymbol,
    subtitle: String? = null,
    statusColor: Color? = null,
) {
    ArrowPreference(
        title = label,
        summary = subtitle,
        startAction = {
            Symbol(
                symbol = leadingSymbol,
                contentDescription = null,
                weight = SymbolWeights.Regular,
                tint = statusColor ?: MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(DialogLeadingIconSize),
            )
        },
        onClick = onClick,
    )
}

@Composable
fun ActionRow(
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    BasicComponent(
        title = label,
        summary = subtitle,
        startAction = {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(DialogSmallIconSize),
                )
            } else {
                Symbol(
                    symbol = top.yukonga.miuix.kmp.icon.MiuixIcons.Symbol.Download,
                    contentDescription = null,
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(DialogSmallIconSize),
                )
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
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            modifier
                .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                .clickable(enabled = enabled, role = Role.Button) { onClick() }
                .padding(DialogIconActionPadding),
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(DialogSmallIconSize), tint = tint)
        Spacer(modifier = Modifier.height(DialogIconActionSpacing))
        Text(label, style = MiuixTheme.textStyles.footnote1, color = tint)
    }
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            modifier
                .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                .clickable(enabled = enabled, role = Role.Button) { onClick() }
                .padding(DialogIconActionPadding),
    ) {
        Symbol(
            symbol = symbol,
            contentDescription = label,
            weight = SymbolWeights.Medium,
            tint = tint,
            modifier = Modifier.size(DialogSmallIconSize),
        )
        Spacer(modifier = Modifier.height(DialogIconActionSpacing))
        Text(label, style = MiuixTheme.textStyles.footnote1, color = tint)
    }
}
