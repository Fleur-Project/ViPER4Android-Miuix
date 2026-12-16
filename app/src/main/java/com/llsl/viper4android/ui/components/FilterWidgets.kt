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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import com.llsl.viper4android.ui.components.liquid.LocalLiquidBackgroundBackdrop
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import com.llsl.viper4android.ui.components.liquid.viperLiquidSurface
import com.llsl.viper4android.ui.theme.LocalViperLiquidPalette
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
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

    val chipModifier =
        if (isLiquidGlassSelected()) {
            val palette = LocalViperLiquidPalette.current
            val chipSurface =
                when {
                    !isSelected -> palette.cardSurface
                    accentColor == Color.Unspecified -> palette.accent.copy(alpha = 0.20f)
                    else -> accentColor.copy(alpha = 0.22f)
                }
            modifier
                .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                .viperLiquidSurface(
                    backdrop = LocalLiquidBackgroundBackdrop.current,
                    shape = Capsule(),
                    surfaceColor = chipSurface,
                    fallbackColor = bgColor,
                    blurRadius = 6.dp,
                    refractionHeight = 6.dp,
                    refractionAmount = 10.dp,
                    highlight = {
                        if (isSelected) Highlight.Default.copy(alpha = 0.85f) else Highlight.Ambient.copy(alpha = 0.4f)
                    },
                    shadow = { null },
                )
        } else {
            modifier
                .defaultMinSize(minWidth = UiDimens.MinTouchTarget, minHeight = UiDimens.MinTouchTarget)
                .squircleSurface(color = bgColor, cornerRadius = UiDimens.Large)
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            chipModifier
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
