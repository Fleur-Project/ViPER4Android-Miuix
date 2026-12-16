package com.llsl.viper4android.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.llsl.viper4android.ui.components.liquid.ViperLiquidSwitch
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    if (isLiquidGlassSelected()) {
        BasicComponent(
            title = label,
            summary = subtitle,
            enabled = enabled,
            insideMargin = PaddingValues(horizontal = UiDimens.None, vertical = UiDimens.Large),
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
            modifier = modifier,
        )
    } else {
        SwitchPreference(
            title = label,
            summary = subtitle,
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            insideMargin = PaddingValues(horizontal = UiDimens.None, vertical = UiDimens.Large),
            modifier = modifier,
        )
    }
}
