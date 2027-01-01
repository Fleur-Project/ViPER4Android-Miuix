package com.llsl.viper4android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.theme.DEFAULT_DENSITY_SCALE
import com.llsl.viper4android.ui.theme.DENSITY_SCALE_KEY_POINTS
import com.llsl.viper4android.ui.theme.MAX_DENSITY_SCALE
import com.llsl.viper4android.ui.theme.MIN_DENSITY_SCALE
import com.llsl.viper4android.ui.theme.ViperKeyColors
import com.llsl.viper4android.ui.theme.ViperThemeMode
import com.llsl.viper4android.ui.theme.isColorSpec2025Supported
import com.llsl.viper4android.ui.theme.isDynamicColorSupported
import com.llsl.viper4android.ui.theme.normalizeDensityScale
import com.llsl.viper4android.ui.theme.resolveEffectiveColorSpecLabel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import kotlin.math.roundToInt

private val PreviewGradientColors = listOf(Color(0xFF406EFF), Color(0xFF55B9FA))
private val PreviewRowTops = floatArrayOf(148f, 356f)
private val PreviewLineOffsets = floatArrayOf(52f, 100f)
private val PreviewLineWidths = floatArrayOf(460f, 312f)
private val PreviewBorderWidth = 3.dp
private val PreviewOuterRadius = 26.dp
private val PreviewInnerRadius = 20.dp

@Composable
fun AppearanceScreen(
    themeMode: ViperThemeMode,
    dynamicColorEnabled: Boolean,
    pitchBlackEnabled: Boolean,
    keyColorKey: String,
    paletteStyle: ThemePaletteStyle,
    colorSpec: ThemeColorSpec,
    squircleEnabled: Boolean,
    blurEnabled: Boolean,
    liquidBottomBarEnabled: Boolean,
    densityScale: Float,
    onThemeModeChanged: (ViperThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onPitchBlackEnabledChanged: (Boolean) -> Unit,
    onKeyColorChanged: (String) -> Unit,
    onPaletteStyleChanged: (ThemePaletteStyle) -> Unit,
    onColorSpecChanged: (ThemeColorSpec) -> Unit,
    onSquircleEnabledChanged: (Boolean) -> Unit,
    onBlurEnabledChanged: (Boolean) -> Unit,
    onLiquidBottomBarChanged: (Boolean) -> Unit,
    onDensityScaleChanged: (Float) -> Unit,
    onBack: () -> Unit,
) {
    val dynamicColorSupported = remember { isDynamicColorSupported() }
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val isDarkSurface = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val isFollowSystem = themeMode == ViperThemeMode.System
    val keyColorEntries = ViperKeyColors.entries
    val keyColorLabels = keyColorEntries.map { stringResource(it.labelRes) }
    val hasCustomKeyColor = keyColorKey != ViperKeyColors.KEY_DEFAULT
    val paletteStyles = ThemePaletteStyle.entries
    val paletteStyleLabels = remember { paletteStyles.map { it.name } }
    val colorSpecs = ThemeColorSpec.entries
    val colorSpecLabels = remember { colorSpecs.map { it.name } }
    val canUseDynamicColor = dynamicColorSupported || hasCustomKeyColor
    val effectiveDynamicColor = dynamicColorEnabled && canUseDynamicColor
    val layoutDirection = LocalLayoutDirection.current

    ViperGlassScaffold(
        title = stringResource(R.string.settings_appearance_section),
        expandable = true,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
    ) { paddingValues, scrollModifier ->
        val backdrop = LocalViperBackdrop.current
        BoxWithConstraints {
            val isWide = isWideScreenWindow(maxWidth, maxHeight)
            val contentPadding =
                PaddingValues(
                    start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                    end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                    top = paddingValues.calculateTopPadding() + UiDimens.Large,
                    bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
                )
            LazyColumn(
                contentPadding = contentPadding,
                overscrollEffect = null,
                modifier = scrollModifier,
            ) {
                item(key = "theme_previews", contentType = "theme_previews") {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = UiDimens.Large)
                                .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(UiDimens.XSmall),
                    ) {
                        ThemeModePreviewCard(
                            title = stringResource(R.string.theme_mode_light),
                            dark = false,
                            pitchBlack = false,
                            wide = isWide,
                            isSelected = !isDarkSurface,
                            onClick = { onThemeModeChanged(ViperThemeMode.Light) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeModePreviewCard(
                            title = stringResource(R.string.theme_mode_dark),
                            dark = true,
                            pitchBlack = pitchBlackEnabled,
                            wide = isWide,
                            isSelected = isDarkSurface,
                            onClick = { onThemeModeChanged(ViperThemeMode.Dark) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item(key = "follow_system", contentType = "section_card") {
                    DialogCard(modifier = Modifier.padding(bottom = UiDimens.Large)) {
                        ToggleRow(
                            label = stringResource(R.string.appearance_follow_system),
                            checked = isFollowSystem,
                            onCheckedChange = { follow ->
                                onThemeModeChanged(
                                    when {
                                        follow -> ViperThemeMode.System
                                        isDarkSurface -> ViperThemeMode.Dark
                                        else -> ViperThemeMode.Light
                                    },
                                )
                            },
                        )
                        RowDivider()
                        ToggleRow(
                            label = stringResource(R.string.appearance_pitch_black),
                            subtitle = stringResource(R.string.appearance_pitch_black_desc),
                            checked = pitchBlackEnabled,
                            onCheckedChange = onPitchBlackEnabledChanged,
                        )
                    }
                }

                item(key = "dynamic_color", contentType = "section_card") {
                    DialogSectionLabel(label = stringResource(R.string.appearance_dynamic_color_section))
                    DialogCard(modifier = Modifier.padding(bottom = UiDimens.Large)) {
                        ToggleRow(
                            label = stringResource(R.string.settings_dynamic_color),
                            subtitle =
                                stringResource(
                                    if (canUseDynamicColor) {
                                        R.string.settings_dynamic_color_desc
                                    } else {
                                        R.string.settings_dynamic_color_unsupported
                                    },
                                ),
                            checked = effectiveDynamicColor,
                            enabled = canUseDynamicColor,
                            onCheckedChange = onDynamicColorChanged,
                        )
                        RowDivider()
                        GlassDropdownPreference(
                            items = keyColorLabels,
                            selectedIndex =
                                keyColorEntries
                                    .indexOfFirst { it.key == keyColorKey }
                                    .coerceAtLeast(0),
                            title = stringResource(R.string.appearance_key_color),
                            backdrop = backdrop,
                            onSelectedIndexChange = { index ->
                                val selectedKey = keyColorEntries.getOrNull(index)?.key ?: return@GlassDropdownPreference
                                onKeyColorChanged(selectedKey)
                                if (selectedKey != ViperKeyColors.KEY_DEFAULT && !dynamicColorEnabled) {
                                    onDynamicColorChanged(true)
                                }
                            },
                        )
                        if (effectiveDynamicColor && hasCustomKeyColor) {
                            RowDivider()
                            GlassDropdownPreference(
                                items = paletteStyleLabels,
                                selectedIndex = paletteStyles.indexOf(paletteStyle).coerceAtLeast(0),
                                title = stringResource(R.string.appearance_palette_style),
                                backdrop = backdrop,
                                onSelectedIndexChange = { index ->
                                    paletteStyles.getOrNull(index)?.let(onPaletteStyleChanged)
                                },
                            )
                            val spec2025Supported = isColorSpec2025Supported(paletteStyle)
                            val effectiveSpecItems =
                                if (spec2025Supported) {
                                    colorSpecLabels
                                } else {
                                    listOf(resolveEffectiveColorSpecLabel(paletteStyle, colorSpec))
                                }
                            val effectiveSpecIndex =
                                if (spec2025Supported) {
                                    colorSpecs.indexOf(colorSpec).coerceAtLeast(0)
                                } else {
                                    0
                                }
                            RowDivider()
                            GlassDropdownPreference(
                                items = effectiveSpecItems,
                                selectedIndex = effectiveSpecIndex,
                                title = stringResource(R.string.appearance_color_spec),
                                enabled = spec2025Supported,
                                backdrop = backdrop,
                                onSelectedIndexChange = { index ->
                                    colorSpecs.getOrNull(index)?.let(onColorSpecChanged)
                                },
                            )
                        }
                    }
                }

                item(key = "shapes_effects", contentType = "section_card") {
                    DialogSectionLabel(label = stringResource(R.string.appearance_shapes_effects_section))
                    DialogCard(modifier = Modifier.padding(bottom = UiDimens.Large)) {
                        ToggleRow(
                            label = stringResource(R.string.appearance_squircle_shapes),
                            subtitle =
                                stringResource(
                                    if (shaderSupported) {
                                        R.string.appearance_squircle_shapes_desc
                                    } else {
                                        R.string.settings_blur_unsupported
                                    },
                                ),
                            checked = squircleEnabled && shaderSupported,
                            enabled = shaderSupported,
                            onCheckedChange = onSquircleEnabledChanged,
                        )
                        RowDivider()
                        ToggleRow(
                            label = stringResource(R.string.settings_blur_enabled),
                            subtitle =
                                stringResource(
                                    if (shaderSupported) {
                                        R.string.settings_blur_enabled_desc
                                    } else {
                                        R.string.settings_blur_unsupported
                                    },
                                ),
                            checked = blurEnabled && shaderSupported,
                            enabled = shaderSupported,
                            onCheckedChange = onBlurEnabledChanged,
                        )
                    }
                }

                item(key = "navigation_bar", contentType = "section_card") {
                    val canUseLiquidBar = shaderSupported && blurEnabled
                    DialogSectionLabel(label = stringResource(R.string.appearance_bar_section))
                    DialogCard(modifier = Modifier.padding(bottom = UiDimens.Large)) {
                        ToggleRow(
                            label = stringResource(R.string.appearance_liquid_bottom_bar),
                            subtitle =
                                stringResource(
                                    when {
                                        !shaderSupported -> R.string.settings_blur_unsupported
                                        !blurEnabled -> R.string.appearance_liquid_bottom_bar_requires_blur
                                        else -> R.string.appearance_liquid_bottom_bar_desc
                                    },
                                ),
                            checked = liquidBottomBarEnabled && canUseLiquidBar,
                            enabled = canUseLiquidBar,
                            onCheckedChange = onLiquidBottomBarChanged,
                        )
                    }
                }

                item(key = "display_scale", contentType = "section_card") {
                    DialogSectionLabel(label = stringResource(R.string.appearance_display_section))
                    DialogCard {
                        GlobalScaleControl(
                            densityScale = densityScale,
                            onDensityScaleChanged = onDensityScaleChanged,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeModePreviewCard(
    title: String,
    dark: Boolean,
    pitchBlack: Boolean,
    wide: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier =
            modifier.semantics(mergeDescendants = true) {
                role = Role.RadioButton
                selected = isSelected
            },
        cornerRadius = PreviewOuterRadius,
        insideMargin = PaddingValues(vertical = UiDimens.Compact),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        onClick = onClick,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .squircleBorder(
                        width = PreviewBorderWidth,
                        color = if (isSelected) MiuixTheme.colorScheme.primary else Color.Transparent,
                        cornerRadius = PreviewOuterRadius,
                    ).padding(UiDimens.Compact),
        ) {
            Spacer(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (wide) 2f else 1f)
                        .squircleClip(PreviewInnerRadius)
                        .drawWithCache {
                            val bgBrush =
                                if (dark && pitchBlack) {
                                    Brush.verticalGradient(listOf(Color.Black, Color(0xFF0A0A0A)))
                                } else {
                                    Brush.verticalGradient(PreviewGradientColors)
                                }
                            val panelColor =
                                when {
                                    dark && pitchBlack -> Color(0xFF141414)
                                    dark -> Color.Black.copy(alpha = 0.2f)
                                    else -> Color.White.copy(alpha = 0.2f)
                                }
                            val lineColor = if (dark) Color.White.copy(alpha = 0.35f) else Color(0xFF285ABC).copy(alpha = 0.6f)
                            onDrawBehind {
                                drawRect(brush = bgBrush)
                                val illustrationWidth = size.width * if (wide) 0.7f else 1f
                                val start = (size.width - illustrationWidth) / 2f
                                val unitX = illustrationWidth / 680f
                                val unitY = size.height / 680f
                                val cornerUnit = minOf(unitX, unitY)
                                val panelSize = Size(584f * unitX, 176f * unitY)
                                val panelCorner = CornerRadius(44f * cornerUnit)
                                val lineCorner = CornerRadius(12f * cornerUnit)
                                val lineX = start + 112f * unitX
                                val lineH = 24f * unitY
                                for (i in PreviewRowTops.indices) {
                                    val top = PreviewRowTops[i]
                                    drawRoundRect(
                                        color = panelColor,
                                        topLeft = Offset(start + 48f * unitX, top * unitY),
                                        size = panelSize,
                                        cornerRadius = panelCorner,
                                    )
                                    for (j in PreviewLineOffsets.indices) {
                                        drawRoundRect(
                                            color = lineColor,
                                            topLeft = Offset(lineX, (top + PreviewLineOffsets[j]) * unitY),
                                            size = Size(PreviewLineWidths[j] * unitX, lineH),
                                            cornerRadius = lineCorner,
                                        )
                                    }
                                }
                            }
                        },
            )
        }
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(top = UiDimens.Medium),
            color = if (isSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceSecondary,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GlobalScaleControl(
    densityScale: Float,
    onDensityScaleChanged: (Float) -> Unit,
) {
    val minPercent = MIN_DENSITY_SCALE * 100f
    val maxPercent = MAX_DENSITY_SCALE * 100f
    var draftPercent by remember { mutableFloatStateOf((normalizeDensityScale(densityScale) * 100f).roundToInt().toFloat()) }

    LaunchedEffect(densityScale) {
        draftPercent = (normalizeDensityScale(densityScale) * 100f).roundToInt().toFloat()
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(UiDimens.Standard),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.appearance_global_scale),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.appearance_global_scale_percent, draftPercent.roundToInt()),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        }
        Spacer(modifier = Modifier.height(UiDimens.Medium))
        Slider(
            value = draftPercent.coerceIn(minPercent, maxPercent),
            onValueChange = { draftPercent = it },
            valueRange = minPercent..maxPercent,
            onValueChangeFinished = {
                val snapped = normalizeDensityScale(draftPercent.roundToInt() / 100f)
                draftPercent = snapped * 100f
                onDensityScaleChanged(snapped)
            },
            showKeyPoints = true,
            keyPoints = DENSITY_SCALE_KEY_POINTS,
            magnetThreshold = 0.01f,
            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
            modifier = Modifier.fillMaxWidth(),
        )
        if (normalizeDensityScale(densityScale) != DEFAULT_DENSITY_SCALE) {
            Spacer(modifier = Modifier.height(UiDimens.XSmall))
            TextButton(
                text = stringResource(R.string.appearance_global_scale_reset),
                onClick = { onDensityScaleChanged(DEFAULT_DENSITY_SCALE) },
                colors =
                    ButtonDefaults.textButtonColors(
                        color = Color.Transparent,
                        textColor = MiuixTheme.colorScheme.primary,
                    ),
                minWidth = UiDimens.None,
                insideMargin = PaddingValues(horizontal = UiDimens.None, vertical = UiDimens.XSmall),
                textStyle = MiuixTheme.textStyles.footnote1,
            )
        }
    }
}
