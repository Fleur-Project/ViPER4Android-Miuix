package com.llsl.viper4android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Top-bar-scoped Liquid Glass backdrop provided by [LiquidGlassTopAppBar] for circular icon pills. */
val LocalViperTopBarLiquidBackdrop = compositionLocalOf<LayerBackdrop?> { null }

private val LiquidTopBarExpandedTitleHeight = 52.dp
private val LiquidTopBarBlurRadius = 10.dp
private val LiquidTopBarLensSize = 12.dp
private val LiquidTopBarButtonBlurRadius = 8.dp
private val LiquidTopBarButtonLensSize = 12.dp
private val LiquidTextFieldCornerRadius = 14.dp
private val LiquidTextFieldHorizontalPadding = 14.dp
private val LiquidTextFieldVerticalPadding = 10.dp

/**
 * Collapsing top app bar rendered with Kyant's Liquid Glass refraction pipeline.
 * Uses crisp alpha/translation title collapse without AGSL title-text blur.
 */
@Composable
fun LiquidGlassTopAppBar(
    title: String,
    liquidBackdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    expandable: Boolean = false,
    isContentScrolled: Boolean = false,
    contentModifier: Modifier = Modifier,
    backgroundAlpha: () -> Float = { 1f },
    titleAlpha: (() -> Float)? = null,
    scrollBehavior: ScrollBehavior? = null,
    centerObstructionStart: Dp = Dp.Unspecified,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.48f else 0.6f)
    val density = LocalDensity.current
    val expandedHeightPx = with(density) { LiquidTopBarExpandedTitleHeight.toPx() }
    val scrollState = scrollBehavior?.state

    SideEffect {
        if (scrollState != null) {
            val targetLimit = if (expandable) -expandedHeightPx else 0f
            if (scrollState.heightOffsetLimit != targetLimit) {
                scrollState.heightOffsetLimit = targetLimit
                if (!expandable) scrollState.heightOffset = 0f
            }
        }
    }

    val scrollBackdropAlpha by animateFloatAsState(
        targetValue = if (isContentScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "liquid_top_bar_alpha",
    )

    val collapseFraction = if (expandable) (scrollState?.collapsedFraction ?: 0f).coerceIn(0f, 1f) else 1f
    val collapsedTitleAlpha =
        if (expandable) {
            ((collapseFraction - 0.55f) / 0.35f).coerceIn(0f, 1f)
        } else {
            1f
        }
    val largeTitleAlpha = (1f - collapseFraction / 0.65f).coerceIn(0f, 1f)
    val obstructionPadding =
        if (centerObstructionStart.isSpecified && centerObstructionStart > 0.dp) {
            centerObstructionStart
        } else {
            0.dp
        }

    CompositionLocalProvider(LocalViperTopBarLiquidBackdrop provides liquidBackdrop) {
        Box(modifier = modifier.fillMaxWidth()) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = (scrollBackdropAlpha * backgroundAlpha()).coerceIn(0f, 1f) }
                        .drawBackdrop(
                            backdrop = liquidBackdrop,
                            shape = { RoundedCornerShape(0.dp) },
                            effects = {
                                vibrancy()
                                blur(LiquidTopBarBlurRadius.toPx())
                                lens(LiquidTopBarLensSize.toPx(), LiquidTopBarLensSize.toPx())
                            },
                            highlight = { Highlight.Default.copy(alpha = if (isDark) 0.35f else 0.55f) },
                            shadow = null,
                            onDrawSurface = { drawRect(containerColor) },
                        ),
            )

            Column(
                modifier =
                    contentModifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                        ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(TopAppBarDefaults.CollapsedHeight)
                            .padding(horizontal = GlassTopAppBarDefaults.HorizontalPadding),
                ) {
                    Box(contentAlignment = Alignment.CenterStart) {
                        navigationIcon()
                    }
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(
                                    start = maxOf(UiDimens.Medium, obstructionPadding),
                                    end = UiDimens.Medium,
                                ).graphicsLayer {
                                    alpha = (collapsedTitleAlpha * (titleAlpha?.invoke() ?: 1f)).coerceIn(0f, 1f)
                                },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(UiDimens.Compact),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }

                if (expandable) {
                    Column(
                        verticalArrangement = Arrangement.Bottom,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clipToBounds()
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    val targetHeight = (placeable.height * (1f - collapseFraction)).toInt().coerceAtLeast(0)
                                    layout(placeable.width, targetHeight) {
                                        placeable.placeRelative(0, targetHeight - placeable.height)
                                    }
                                }.graphicsLayer {
                                    alpha = (largeTitleAlpha * (titleAlpha?.invoke() ?: 1f)).coerceIn(0f, 1f)
                                }.padding(
                                    start = UiDimens.Standard + obstructionPadding,
                                    end = UiDimens.Standard,
                                    bottom = UiDimens.Compact,
                                ),
                    ) {
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.title1,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                bottomContent()
            }
        }
    }
}

/** Circular liquid glass button used by top-bar navigation and action icons. */
@Composable
fun LiquidGlassTopBarButton(
    onClick: () -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    semanticRole: Role = Role.Button,
    content: @Composable () -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.45f else 0.58f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.1f)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(GlassTopAppBarDefaults.ButtonSize)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(LiquidTopBarButtonBlurRadius.toPx())
                        lens(LiquidTopBarButtonLensSize.toPx(), LiquidTopBarButtonLensSize.toPx())
                    },
                    highlight = { Highlight.Default.copy(alpha = if (isDark) 0.45f else 0.72f) },
                    shadow = { Shadow(radius = 8.dp, color = shadowColor) },
                    onDrawSurface = { drawRect(containerColor) },
                ).clickable(role = semanticRole, onClick = onClick),
    ) {
        content()
    }
}

/**
 * Text field wrapper using a tonal liquid-matched surface with animated focus rim in Liquid mode,
 * otherwise delegating directly to Miuix [GlassTextField].
 */
@Composable
fun ViperGlassTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val isLiquid = LocalViperGlassStyle.current == ViperGlassStyle.Liquid && isRuntimeShaderSupported()
    if (!isLiquid) {
        GlassTextField(
            state = state,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            lineLimits = lineLimits,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            modifier = modifier,
        )
        return
    }

    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue =
            if (isFocused) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.outline.copy(alpha = if (isDark) 0.45f else 0.6f)
            },
        label = "liquid_textfield_border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 1.5.dp else 0.75.dp,
        label = "liquid_textfield_border_width",
    )
    val shape = RoundedCornerShape(LiquidTextFieldCornerRadius)
    val backgroundColor =
        MiuixTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.55f else 0.72f)
    val textStyle =
        MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface)

    BasicTextField(
        state = state,
        interactionSource = interactionSource,
        textStyle = textStyle,
        lineLimits = lineLimits,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
        modifier = modifier,
        decorator = { innerTextField ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = UiDimens.MinTouchTarget)
                        .background(backgroundColor, shape)
                        .border(borderWidth, borderColor, shape)
                        .padding(
                            horizontal = LiquidTextFieldHorizontalPadding,
                            vertical = LiquidTextFieldVerticalPadding,
                        ),
            ) {
                if (state.text.isEmpty() && useLabelAsPlaceholder && label.isNotEmpty()) {
                    Text(
                        text = label,
                        style = textStyle,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                innerTextField()
            }
        },
    )
}
