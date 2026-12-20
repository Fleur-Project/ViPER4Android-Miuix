package com.llsl.viper4android.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Horizontally scrollable single-choice chip strip matching Miuix rounded pill metrics. */
@Composable
fun ViperFilterRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(contentPadding)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Compact),
        content = content,
    )
}

/** Pill-shaped filter chip meeting 48.dp touch target and radio selection semantics. */
@Composable
fun ViperFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = Color.Unspecified,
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
            modifier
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

/** Pill-shaped toggle chip meeting 48.dp touch target and checkbox semantics. */
@Composable
fun ViperToggleChip(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor =
        if (checked) {
            MiuixTheme.colorScheme.secondaryVariant
        } else {
            MiuixTheme.colorScheme.surfaceContainer
        }
    val contentColor =
        if (checked) {
            MiuixTheme.colorScheme.onSecondaryVariant
        } else {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(UiDimens.XSmall),
        modifier =
            modifier
                .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                .squircleSurface(color = bgColor, cornerRadius = UiDimens.Large)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
                .padding(horizontal = UiDimens.Large, vertical = UiDimens.Medium),
    ) {
        if (checked) {
            Symbol(
                symbol = MiuixIcons.Symbol.Ok,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = contentColor,
                modifier = Modifier.size(UiDimens.IconSmall),
            )
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            color = contentColor,
        )
    }
}
