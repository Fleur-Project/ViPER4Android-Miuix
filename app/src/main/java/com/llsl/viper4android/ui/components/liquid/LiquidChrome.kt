package com.llsl.viper4android.ui.components.liquid

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.theme.LocalViperGlassStyle
import com.llsl.viper4android.ui.theme.LocalViperLiquidPalette
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ArrowLeft
import top.yukonga.miuix.kmp.icon.symbol.ArrowRight
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tanh

/** Page + chrome backdrop sampled by Liquid Glass dialogs, sheets, and dropdown menus. */
val LocalLiquidBackdrop = compositionLocalOf<Backdrop?> { null }

/** Scrollable body-only backdrop sampled by Liquid Glass top/bottom bars, tabs, and FABs. */
val LocalLiquidContentBackdrop = compositionLocalOf<Backdrop?> { null }

/** Static ambient background backdrop sampled by in-page cards, switches, and sliders without self-sampling. */
val LocalLiquidBackgroundBackdrop = compositionLocalOf<Backdrop?> { null }

private val LocalLiquidTabScale = staticCompositionLocalOf { { 1f } }

@Composable
@ReadOnlyComposable
fun isLiquidGlassSelected(): Boolean = LocalViperGlassStyle.current == ViperGlassStyle.LiquidGlass

@Composable
fun rememberLiquidLayerBackdrop(
    enabled: Boolean = isLiquidGlassSelected() && LocalViperBlurEnabled.current,
): LayerBackdrop? =
    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rememberLayerBackdrop()
    } else {
        null
    }

/**
 * Low-contrast static theme-derived radial wash behind scaffolds in Liquid Glass mode so lens
 * refraction stays visible across sparse screens without per-frame shader overhead.
 */
@Composable
fun LiquidAmbientBackground(modifier: Modifier = Modifier) {
    val surface = MiuixTheme.colorScheme.surface
    val primary = MiuixTheme.colorScheme.primary
    val accent = MiuixTheme.colorScheme.tertiaryContainer
    val isDark = LocalViperLiquidPalette.current.isDark
    val primaryAlpha = if (isDark) 0.14f else 0.12f
    val accentAlpha = if (isDark) 0.12f else 0.10f

    Box(
        modifier =
            modifier
                .background(surface)
                .drawWithCache {
                    val primaryWash =
                        Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = primaryAlpha), Color.Transparent),
                            center = Offset(size.width * 0.20f, size.height * 0.16f),
                            radius = size.maxDimension * 0.65f,
                        )
                    val accentWash =
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = accentAlpha), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.72f),
                            radius = size.maxDimension * 0.62f,
                        )
                    onDrawBehind {
                        drawRect(brush = primaryWash)
                        drawRect(brush = accentWash)
                    }
                },
    )
}

/**
 * Applies Kyant0 Liquid Glass backdrop refraction/blur/highlight when [backdrop] and runtime
 * blur are available, degrading gracefully to a tinted frosted border below API 33/31.
 */
@Composable
fun Modifier.viperLiquidSurface(
    backdrop: Backdrop?,
    shape: Shape = RoundedRectangle(UiDimens.Standard),
    surfaceColor: Color = LocalViperLiquidPalette.current.cardSurface,
    fallbackColor: Color = LocalViperLiquidPalette.current.fallbackCardSurface,
    blurRadius: Dp = 10.dp,
    refractionHeight: Dp = 12.dp,
    refractionAmount: Dp = 20.dp,
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false,
    highlight: (() -> Highlight?)? = { Highlight.Default },
    shadow: (() -> Shadow?)? = { Shadow(radius = 12.dp, color = Color.Black.copy(alpha = 0.08f)) },
    innerShadow: (() -> InnerShadow?)? = null,
    useVibrancy: Boolean = true,
): Modifier {
    val blurEnabled = LocalViperBlurEnabled.current
    val palette = LocalViperLiquidPalette.current
    val shaderSupported = remember { isRuntimeShaderSupported() }

    if (backdrop == null || !blurEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return this
            .clip(shape)
            .background(fallbackColor)
            .border(0.75.dp, palette.borderStroke, shape)
    }

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (useVibrancy) {
                vibrancy()
            }
            if (blurRadius > 0.dp) {
                blur(blurRadius.toPx())
            }
            if (shaderSupported && refractionHeight > 0.dp && refractionAmount > 0.dp) {
                lens(
                    refractionHeight = refractionHeight.toPx(),
                    refractionAmount = refractionAmount.toPx(),
                    depthEffect = depthEffect,
                    chromaticAberration = chromaticAberration,
                )
            }
        },
        highlight = highlight,
        shadow = shadow,
        innerShadow = innerShadow,
        onDrawSurface = {
            if (surfaceColor.alpha > 0f) {
                drawRect(surfaceColor)
            }
        },
    )
}

/**
 * Floating/docked Liquid Glass top app bar mirroring ViPER's scroll-reactive layout metrics.
 */
@Composable
fun ViperLiquidTopAppBar(
    title: String,
    isContentScrolled: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    subtitle: String = "",
    expandable: Boolean = false,
    scrollBehavior: ScrollBehavior? = null,
    backgroundAlpha: () -> Float = { 1f },
    titleAlpha: () -> Float = { 1f },
    centerObstructionStart: Dp = Dp.Unspecified,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    val palette = LocalViperLiquidPalette.current
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val glassAlpha by animateFloatAsState(
        targetValue = if (isContentScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "liquidTopBarGlassAlpha",
    )
    val collapsedTitle = !expandable || isContentScrolled
    val titleScale by animateFloatAsState(
        targetValue = if (collapsedTitle) 1f else 1.15f,
        animationSpec = tween(durationMillis = 200),
        label = "liquidTopBarTitleScale",
    )

    val statusInsets =
        WindowInsets.statusBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    val effectiveAlpha = (glassAlpha * backgroundAlpha()).coerceIn(0f, 1f)
    val barModifier =
        if (backdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effectiveAlpha > 0.01f) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { RoundedRectangle(0.dp) },
                effects = {
                    vibrancy()
                    blur((12.dp * effectiveAlpha).toPx())
                    if (shaderSupported && effectiveAlpha > 0.25f) {
                        lens(
                            refractionHeight = (8.dp * effectiveAlpha).toPx(),
                            refractionAmount = (14.dp * effectiveAlpha).toPx(),
                        )
                    }
                },
                highlight = {
                    if (effectiveAlpha > 0.05f) {
                        Highlight.Ambient.copy(alpha = 0.45f * effectiveAlpha)
                    } else {
                        null
                    }
                },
                shadow = {
                    if (effectiveAlpha > 0.05f) {
                        Shadow(
                            radius = 12.dp,
                            color = Color.Black.copy(alpha = 0.08f * effectiveAlpha),
                        )
                    } else {
                        null
                    }
                },
                onDrawSurface = {
                    drawRect(palette.barSurface.copy(alpha = palette.barSurface.alpha * effectiveAlpha))
                },
            )
        } else {
            Modifier.drawBehind {
                if (effectiveAlpha > 0.01f) {
                    drawRect(MiuixTheme.colorScheme.surface.copy(alpha = 0.94f * effectiveAlpha))
                    drawLine(
                        color = palette.borderStroke.copy(alpha = palette.borderStroke.alpha * effectiveAlpha),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(barModifier)
                .then(contentModifier)
                .windowInsetsPadding(statusInsets),
    ) {
        val rowEndPadding =
            if (centerObstructionStart != Dp.Unspecified) {
                UiDimens.Standard
            } else {
                GlassTopAppBarDefaults.HorizontalPadding
            }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .padding(
                        start = GlassTopAppBarDefaults.HorizontalPadding,
                        end = rowEndPadding,
                        top = UiDimens.Compact,
                        bottom = UiDimens.Compact,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon()
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = UiDimens.Medium)
                        .graphicsLayer {
                            alpha = titleAlpha()
                            scaleX = titleScale
                            scaleY = titleScale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        },
            ) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        bottomContent()
    }
}

/**
 * Interactive Liquid Glass icon button with lens refraction and finger-tracking specular highlight.
 */
@Composable
fun ViperLiquidIconButton(
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = GlassTopAppBarDefaults.ButtonSize,
    content: @Composable () -> Unit,
) {
    val palette = LocalViperLiquidPalette.current
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) { InteractiveHighlight(animationScope) }

    val glassModifier =
        if (backdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(4.dp.toPx())
                    if (shaderSupported) {
                        lens(8.dp.toPx(), 16.dp.toPx())
                    }
                },
                highlight = { Highlight.Default.copy(alpha = if (enabled) 0.85f else 0.3f) },
                shadow = { Shadow(radius = 8.dp, color = Color.Black.copy(alpha = 0.08f)) },
                layerBlock =
                    if (enabled) {
                        {
                            val progress = interactiveHighlight.pressProgress
                            val scale = lerp(1f, 1.08f, progress)
                            val offset = interactiveHighlight.offset
                            val maxOffset = this.size.minDimension
                            translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                            translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
                            val angle = atan2(offset.y, offset.x)
                            scaleX = scale + 0.04f * abs(cos(angle) * offset.x / this.size.maxDimension)
                            scaleY = scale + 0.04f * abs(sin(angle) * offset.y / this.size.maxDimension)
                        }
                    } else {
                        null
                    },
                onDrawSurface = { drawRect(palette.cardSurface) },
            )
        } else {
            Modifier
                .clip(CircleShape)
                .background(palette.fallbackCardSurface)
                .border(0.75.dp, palette.borderStroke, CircleShape)
        }

    Box(
        modifier =
            modifier
                .size(size)
                .then(glassModifier)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).then(
                    if (enabled) {
                        Modifier
                            .then(interactiveHighlight.modifier)
                            .then(interactiveHighlight.gestureModifier)
                    } else {
                        Modifier
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Interactive capsule Liquid Glass button adapted from AndroidLiquidGlass `LiquidButton`.
 */
@Composable
fun ViperLiquidButton(
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    minHeight: Dp = 46.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = LocalViperLiquidPalette.current
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) { InteractiveHighlight(animationScope) }
    val resolvedSurface =
        when {
            surfaceColor != Color.Unspecified -> surfaceColor
            tint != Color.Unspecified -> Color.Transparent
            else -> palette.cardSurface
        }
    val resolvedFallback =
        when {
            tint != Color.Unspecified -> if (enabled) tint else tint.copy(alpha = 0.45f)
            surfaceColor != Color.Unspecified -> surfaceColor
            else -> palette.fallbackCardSurface
        }

    val glassModifier =
        if (backdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(4.dp.toPx())
                    if (shaderSupported) {
                        lens(10.dp.toPx(), 20.dp.toPx())
                    }
                },
                highlight = { Highlight.Default.copy(alpha = if (enabled) 0.9f else 0.35f) },
                shadow = { Shadow(radius = 10.dp, color = Color.Black.copy(alpha = 0.08f)) },
                layerBlock =
                    if (enabled) {
                        {
                            val progress = interactiveHighlight.pressProgress
                            val scale = lerp(1f, 1f + 4.dp.toPx() / size.height, progress)
                            val maxOffset = size.minDimension
                            val offset = interactiveHighlight.offset
                            translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                            translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
                            val maxDragScale = 4.dp.toPx() / size.height
                            val offsetAngle = atan2(offset.y, offset.x)
                            scaleX =
                                scale +
                                    maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
                                    (size.width / size.height).coerceAtMost(1f)
                            scaleY =
                                scale +
                                    maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
                                    (size.height / size.width).coerceAtMost(1f)
                        }
                    } else {
                        null
                    },
                onDrawSurface = {
                    if (tint != Color.Unspecified) {
                        val alphaScale = if (enabled) 1f else 0.4f
                        drawRect(tint.copy(alpha = tint.alpha * alphaScale), blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = 0.72f * alphaScale))
                    }
                    if (resolvedSurface.alpha > 0f) {
                        drawRect(resolvedSurface.copy(alpha = resolvedSurface.alpha * if (enabled) 1f else 0.5f))
                    }
                },
            )
        } else {
            Modifier
                .clip(Capsule())
                .background(resolvedFallback)
                .border(0.75.dp, palette.borderStroke, Capsule())
        }

    Row(
        modifier =
            modifier
                .then(glassModifier)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).then(
                    if (enabled) {
                        Modifier
                            .then(interactiveHighlight.modifier)
                            .then(interactiveHighlight.gestureModifier)
                    } else {
                        Modifier
                    },
                ).defaultMinSize(minHeight = minHeight)
                .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Floating Liquid Glass bottom navigation pill bar with draggable lens indicator,
 * adapted from AndroidLiquidGlass `LiquidBottomTabs`.
 */
@Composable
fun ViperLiquidBottomTabs(
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val palette = LocalViperLiquidPalette.current
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val tabsCount = items.size

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
        modifier =
            modifier.windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal),
            ),
    ) {
        val navInsets =
            WindowInsets.navigationBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                .asPaddingValues()

        Box(
            modifier =
                Modifier
                    .padding(
                        start = UiDimens.NavBarHorizontalPadding,
                        end = UiDimens.NavBarHorizontalPadding,
                        bottom = navInsets.calculateBottomPadding() + UiDimens.Medium,
                    ).widthIn(max = UiDimens.NavBarMaxContentWidth),
        ) {
            val density = LocalDensity.current
            val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
            val animationScope = rememberCoroutineScope()
            val tabsBackdrop = rememberLiquidLayerBackdrop()
            var containerWidthPx by remember { mutableIntStateOf(0) }
            val tabWidthPx =
                with(density) {
                    ((containerWidthPx - 8.dp.toPx()) / tabsCount).coerceAtLeast(1f)
                }

            val offsetAnimation = remember { Animatable(0f) }
            val panelOffset by remember(density, containerWidthPx) {
                derivedStateOf {
                    if (containerWidthPx <= 0) {
                        0f
                    } else {
                        val fraction = (offsetAnimation.value / containerWidthPx).fastCoerceIn(-1f, 1f)
                        with(density) { 4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
                    }
                }
            }

            var currentIndex by remember(tabsCount) {
                mutableIntStateOf(selectedIndex.coerceIn(0, tabsCount - 1))
            }
            val dampedDragAnimation =
                remember(animationScope, tabsCount, tabWidthPx) {
                    DampedDragAnimation(
                        animationScope = animationScope,
                        initialValue = selectedIndex.coerceIn(0, tabsCount - 1).toFloat(),
                        valueRange = 0f..(tabsCount - 1).toFloat(),
                        visibilityThreshold = 0.001f,
                        initialScale = 1f,
                        pressedScale = 1.28f,
                        onDragStarted = {},
                        onDragStopped = {
                            val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                            currentIndex = targetIndex
                            animateToValue(targetIndex.toFloat())
                            onSelect(targetIndex)
                            animationScope.launch {
                                offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                            }
                        },
                        onDrag = { _, dragAmount ->
                            updateValue(
                                (targetValue + dragAmount.x / tabWidthPx * if (isLtr) 1f else -1f)
                                    .fastCoerceIn(0f, (tabsCount - 1).toFloat()),
                            )
                            animationScope.launch {
                                offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                            }
                        },
                    )
                }

            LaunchedEffect(selectedIndex) {
                val clamped = selectedIndex.coerceIn(0, tabsCount - 1)
                if (currentIndex != clamped) {
                    currentIndex = clamped
                }
            }
            LaunchedEffect(dampedDragAnimation) {
                snapshotFlow { currentIndex }
                    .drop(1)
                    .collectLatest { index ->
                        dampedDragAnimation.animateToValue(index.toFloat())
                    }
            }

            val interactiveHighlight =
                remember(animationScope, tabWidthPx, isLtr) {
                    InteractiveHighlight(
                        animationScope = animationScope,
                        position = { size, _ ->
                            Offset(
                                if (isLtr) {
                                    (dampedDragAnimation.value + 0.5f) * tabWidthPx + panelOffset
                                } else {
                                    size.width - (dampedDragAnimation.value + 0.5f) * tabWidthPx + panelOffset
                                },
                                size.height / 2f,
                            )
                        },
                    )
                }

            val barGlassModifier =
                if (backdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(10.dp.toPx())
                            if (shaderSupported) {
                                lens(20.dp.toPx(), 24.dp.toPx())
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = 0.85f) },
                        shadow = { Shadow(radius = 16.dp, color = Color.Black.copy(alpha = 0.14f)) },
                        layerBlock = {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = lerp(1f, 1f + 12.dp.toPx() / size.width, progress)
                            scaleX = scale
                            scaleY = scale
                        },
                        onDrawSurface = { drawRect(palette.barSurface) },
                    )
                } else {
                    Modifier
                        .clip(Capsule())
                        .background(palette.fallbackElevatedSurface)
                        .border(0.75.dp, palette.borderStroke, Capsule())
                }

            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onSizeChanged { containerWidthPx = it.width },
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier =
                        Modifier
                            .graphicsLayer { translationX = panelOffset }
                            .then(barGlassModifier)
                            .then(interactiveHighlight.modifier)
                            .height(64.dp)
                            .fillMaxWidth()
                            .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == currentIndex
                        LiquidTabSlot(
                            icon = item.icon,
                            label = item.label,
                            selected = isSelected,
                            tint = if (isSelected) palette.accent else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            onClick = {
                                currentIndex = index
                                onSelect(index)
                            },
                        )
                    }
                }

                if (tabsBackdrop != null && backdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    CompositionLocalProvider(
                        LocalLiquidTabScale provides { lerp(1f, 1.15f, dampedDragAnimation.pressProgress) },
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .clearAndSetSemantics {}
                                    .alpha(0f)
                                    .layerBackdrop(tabsBackdrop)
                                    .height(56.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .graphicsLayer(colorFilter = ColorFilter.tint(palette.accent)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items.forEachIndexed { index, item ->
                                LiquidTabSlot(
                                    icon = item.icon,
                                    label = item.label,
                                    selected = index == currentIndex,
                                    tint = palette.accent,
                                    onClick = {},
                                )
                            }
                        }
                    }
                }

                val thumbBackdrop =
                    if (tabsBackdrop != null && backdrop != null) {
                        rememberCombinedBackdrop(backdrop, tabsBackdrop)
                    } else {
                        backdrop
                    }
                val thumbGlassModifier =
                    if (thumbBackdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.drawBackdrop(
                            backdrop = thumbBackdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                if (shaderSupported) {
                                    lens(
                                        refractionHeight = 10.dp.toPx() * progress,
                                        refractionAmount = 14.dp.toPx() * progress,
                                        chromaticAberration = true,
                                    )
                                }
                            },
                            highlight = {
                                val progress = dampedDragAnimation.pressProgress
                                Highlight.Default.copy(alpha = 0.45f + 0.55f * progress)
                            },
                            shadow = {
                                val progress = dampedDragAnimation.pressProgress
                                Shadow(alpha = progress)
                            },
                            innerShadow = {
                                val progress = dampedDragAnimation.pressProgress
                                InnerShadow(radius = 8.dp * progress, alpha = progress)
                            },
                            layerBlock = {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                                val velocity = dampedDragAnimation.velocity / 10f
                                scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                                scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                            },
                            onDrawSurface = {
                                val progress = dampedDragAnimation.pressProgress
                                drawRect(palette.pillSelectionTint, alpha = 1f - progress)
                                drawRect(Color.Black.copy(alpha = 0.03f * progress))
                            },
                        )
                    } else {
                        Modifier
                            .clip(Capsule())
                            .background(palette.pillSelectionTint)
                    }

                Box(
                    modifier =
                        Modifier
                            .padding(horizontal = 4.dp)
                            .graphicsLayer {
                                translationX =
                                    if (isLtr) {
                                        dampedDragAnimation.value * tabWidthPx + panelOffset
                                    } else {
                                        size.width - (dampedDragAnimation.value + 1f) * tabWidthPx + panelOffset
                                    }
                            }.then(interactiveHighlight.gestureModifier)
                            .then(dampedDragAnimation.modifier)
                            .then(thumbGlassModifier)
                            .height(56.dp)
                            .fillMaxWidth(1f / tabsCount),
                )
            }
        }
    }
}

@Composable
private fun RowScope.LiquidTabSlot(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    tint: Color,
    onClick: () -> Unit,
) {
    val scale = LocalLiquidTabScale.current
    Column(
        modifier =
            Modifier
                .clip(Capsule())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ).semantics { this.selected = selected }
                .fillMaxHeight()
                .weight(1f)
                .graphicsLayer {
                    val s = scale()
                    scaleX = s
                    scaleY = s
                },
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Floating Liquid Glass navigation rail for wide screens (tablets/landscape).
 */
@Composable
fun ViperLiquidNavigationRail(
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    state: GlassNavigationRailState,
    expandContentDescription: String,
    collapseContentDescription: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalViperLiquidPalette.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val targetWidth =
        if (state.expanded) {
            GlassNavigationRailDefaults.ExpandedWidth
        } else {
            GlassNavigationRailDefaults.CollapsedWidth
        }
    val railWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
        label = "liquidRailWidth",
    )
    val insets =
        WindowInsets.statusBars
            .union(WindowInsets.navigationBars)
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Start)

    Column(
        modifier =
            modifier
                .windowInsetsPadding(insets)
                .padding(start = GlassNavigationRailDefaults.Margin, top = UiDimens.Large, bottom = UiDimens.Large)
                .width(railWidth)
                .viperLiquidSurface(
                    backdrop = backdrop,
                    shape = RoundedRectangle(28.dp),
                    surfaceColor = palette.barSurface,
                    fallbackColor = palette.fallbackElevatedSurface,
                    blurRadius = 12.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = 22.dp,
                ).padding(UiDimens.Small),
        verticalArrangement = Arrangement.spacedBy(UiDimens.Compact),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ViperLiquidIconButton(
            onClick = { state.expanded = !state.expanded },
            backdrop = backdrop,
            size = 40.dp,
        ) {
            val toggleSymbol =
                when {
                    state.expanded && !isRtl -> MiuixIcons.Symbol.ArrowLeft
                    state.expanded && isRtl -> MiuixIcons.Symbol.ArrowRight
                    !state.expanded && !isRtl -> MiuixIcons.Symbol.ArrowRight
                    else -> MiuixIcons.Symbol.ArrowLeft
                }
            Symbol(
                symbol = toggleSymbol,
                contentDescription = if (state.expanded) collapseContentDescription else expandContentDescription,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(UiDimens.Compact))
        items.forEachIndexed { index, item ->
            val isSelected = index == selectedIndex
            val itemTint = if (isSelected) palette.accent else MiuixTheme.colorScheme.onSurfaceVariantSummary
            val bgColor = if (isSelected) palette.pillSelectionTint else Color.Transparent
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(Capsule())
                        .background(bgColor)
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .semantics { selected = isSelected }
                        .padding(horizontal = UiDimens.Medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement =
                    if (state.expanded) Arrangement.Start else Arrangement.Center,
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = if (state.expanded) null else item.label,
                    tint = itemTint,
                    modifier = Modifier.size(22.dp),
                )
                if (state.expanded) {
                    Spacer(modifier = Modifier.width(UiDimens.Medium))
                    Text(
                        text = item.label,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = itemTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Liquid Glass pill tab row (scrollable or fixed-equal-width) for Tune categories and Cloud tabs.
 */
@Composable
fun ViperLiquidTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    scrollable: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = GlassTopAppBarDefaults.HorizontalPadding),
) {
    val palette = LocalViperLiquidPalette.current
    val rowModifier =
        if (scrollable) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(contentPadding)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        }

    Row(
        modifier = modifier.then(rowModifier),
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val pillSurface =
                if (isSelected) {
                    palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.18f)
                } else {
                    palette.cardSurface
                }
            val pillFallback =
                if (isSelected) {
                    palette.accent.copy(alpha = 0.18f)
                } else {
                    palette.fallbackCardSurface
                }
            val itemModifier =
                if (scrollable) {
                    Modifier
                } else {
                    Modifier.weight(1f)
                }
            Box(
                modifier =
                    itemModifier
                        .height(36.dp)
                        .viperLiquidSurface(
                            backdrop = backdrop,
                            shape = Capsule(),
                            surfaceColor = pillSurface,
                            fallbackColor = pillFallback,
                            blurRadius = 6.dp,
                            refractionHeight = 8.dp,
                            refractionAmount = 12.dp,
                            highlight = {
                                if (isSelected) {
                                    Highlight.Default.copy(alpha = 0.9f)
                                } else {
                                    Highlight.Ambient.copy(alpha = 0.45f)
                                }
                            },
                            shadow = { null },
                        ).clickable(role = Role.Tab) { onSelect(index) }
                        .semantics { selected = isSelected }
                        .padding(horizontal = UiDimens.Standard),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) palette.accent else MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Liquid Glass bottom action bar container replacing [com.llsl.viper4android.ui.components.ViperGlassBottomBar].
 */
@Composable
fun ViperLiquidBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalLiquidContentBackdrop.current
    val palette = LocalViperLiquidPalette.current
    val navInsets =
        WindowInsets.navigationBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .viperLiquidSurface(
                    backdrop = backdrop,
                    shape = RoundedRectangle(0.dp),
                    surfaceColor = palette.barSurface,
                    fallbackColor = palette.fallbackElevatedSurface,
                    blurRadius = 12.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 16.dp,
                    highlight = { Highlight.Ambient.copy(alpha = 0.45f) },
                    shadow = { Shadow(radius = 12.dp, color = Color.Black.copy(alpha = 0.1f)) },
                ).pointerInput(Unit) {
                    detectTapGestures {}
                }.windowInsetsPadding(navInsets),
    ) {
        content()
    }
}

/**
 * Liquid Glass Floating Action Button for jumping to latest debug log entries.
 */
@Composable
fun ViperLiquidFloatingActionButton(
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = LocalViperLiquidPalette.current
    ViperLiquidButton(
        onClick = onClick,
        backdrop = backdrop,
        tint = palette.accent,
        minHeight = 56.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.size(56.dp),
    ) {
        content()
    }
}
