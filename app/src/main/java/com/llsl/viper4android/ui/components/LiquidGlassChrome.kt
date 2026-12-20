package com.llsl.viper4android.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.SidebarExpand
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val LiquidNavBarHeight = 60.dp
private val LiquidNavBarInnerPadding = 4.dp
private val LiquidNavBarIndicatorHeight = LiquidNavBarHeight - LiquidNavBarInnerPadding * 2
private val LiquidNavBarBottomMargin = 8.dp
private val LiquidNavBarShadowRadius = 20.dp
private val LiquidNavBarLensSize = 20.dp
private val LiquidNavBarBlurRadius = 8.dp
private val LiquidIndicatorLensHeight = 10.dp
private val LiquidIndicatorLensAmount = 12.dp
private val LiquidNavBarIconSize = 23.dp
private val LiquidNavBarLabelSize = 11.sp
private val LiquidTabRowInnerPadding = 3.dp
private val LiquidTabRowIndicatorHeight = GlassTabRowDefaults.Height - LiquidTabRowInnerPadding * 2
private val LiquidTabRowLensSize = 16.dp
private val LiquidTabIndicatorLensHeight = 8.dp
private val LiquidTabIndicatorLensAmount = 10.dp
private val LiquidFabLensSize = 12.dp
private val LiquidFabShadowRadius = 16.dp
private val LiquidRailCornerRadius = 24.dp
private val LiquidRailBlurRadius = 10.dp
private val LiquidRailItemCornerRadius = 16.dp

/**
 * Floating capsule navigation bar rendered with Kyant's Liquid Glass refraction pipeline,
 * themed from [MiuixTheme.colorScheme] for Light, Dark, and Dynamic color palettes.
 */
@Composable
fun LiquidGlassNavigationBar(
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    if (items.isEmpty()) return
    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val containerColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.45f else 0.56f)
    val activePillColor = MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.14f)

    val animatedIndex by animateFloatAsState(
        targetValue = safeSelectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "liquid_nav_indicator",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier =
            modifier.windowInsetsPadding(
                WindowInsets.navigationBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ),
    ) {
        BoxWithConstraints(
            modifier =
                Modifier
                    .padding(bottom = LiquidNavBarBottomMargin)
                    .fillMaxWidth()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(LiquidNavBarBlurRadius.toPx())
                            lens(LiquidNavBarLensSize.toPx(), LiquidNavBarLensSize.toPx())
                        },
                        highlight = { Highlight.Default.copy(alpha = if (isDark) 0.55f else 0.85f) },
                        shadow = { Shadow(radius = LiquidNavBarShadowRadius, color = shadowColor) },
                        onDrawSurface = { drawRect(containerColor) },
                    ).pointerInput(Unit) {
                        detectTapGestures {}
                    }.heightIn(min = LiquidNavBarHeight)
                    .padding(LiquidNavBarInnerPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            val density = LocalDensity.current
            val slotWidth = maxWidth / items.size
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val containerWidthPx = with(density) { maxWidth.toPx() }

            Box(
                modifier =
                    Modifier
                        .graphicsLayer {
                            translationX =
                                if (isLtr) {
                                    animatedIndex * slotWidthPx
                                } else {
                                    containerWidthPx - (animatedIndex + 1f) * slotWidthPx
                                }
                        }.width(slotWidth)
                        .height(LiquidNavBarIndicatorHeight)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                lens(
                                    LiquidIndicatorLensHeight.toPx(),
                                    LiquidIndicatorLensAmount.toPx(),
                                    chromaticAberration = true,
                                )
                            },
                            highlight = { Highlight.Default.copy(alpha = if (isDark) 0.45f else 0.7f) },
                            shadow = null,
                            onDrawSurface = { drawRect(activePillColor) },
                        ),
            )

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == safeSelectedIndex
                    val tint by animateColorAsState(
                        targetValue =
                            if (isSelected) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                        label = "liquid_nav_tint",
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = LiquidNavBarIndicatorHeight)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelect(index) },
                                ).semantics {
                                    selected = isSelected
                                    item.contentDescription?.let { contentDescription = it }
                                }.padding(vertical = GlassNavigationBarDefaults.ContentPaddingVertical),
                    ) {
                        val iconContent: @Composable () -> Unit = {
                            Icon(
                                painter = rememberVectorPainter(item.icon),
                                contentDescription = if (item.label == null) item.contentDescription else null,
                                tint = tint,
                                modifier = Modifier.size(LiquidNavBarIconSize),
                            )
                        }
                        if (item.badge != null) {
                            BadgedBox(badge = { item.badge?.invoke() }) {
                                iconContent()
                            }
                        } else {
                            iconContent()
                        }
                        if (item.label != null) {
                            Spacer(modifier = Modifier.height(UiDimens.Tiny))
                            Text(
                                text = item.label.orEmpty(),
                                color = tint,
                                fontSize = LiquidNavBarLabelSize,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Circular floating action button rendered with Kyant's Liquid Glass refraction pipeline. */
@Composable
fun LiquidGlassFloatingActionButton(
    onClick: () -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val tint = MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.78f else 0.85f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(GlassFloatingActionButtonDefaults.Size)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(LiquidNavBarBlurRadius.toPx())
                        lens(LiquidFabLensSize.toPx(), LiquidFabLensSize.toPx(), chromaticAberration = true)
                    },
                    highlight = { Highlight.Default.copy(alpha = if (isDark) 0.5f else 0.8f) },
                    shadow = { Shadow(radius = LiquidFabShadowRadius, color = shadowColor) },
                    onDrawSurface = { drawRect(tint) },
                ).clickable(role = Role.Button, onClick = onClick),
    ) {
        content()
    }
}

/** Segmented capsule tab row rendered with Kyant's Liquid Glass refraction pipeline. */
@Composable
fun LiquidGlassTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val safeSelectedIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val containerColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.45f else 0.56f)
    val activePillColor = MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.1f)
    val animatedIndex by animateFloatAsState(
        targetValue = safeSelectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "liquid_tab_indicator",
    )

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(LiquidNavBarBlurRadius.toPx())
                        lens(LiquidTabRowLensSize.toPx(), LiquidTabRowLensSize.toPx())
                    },
                    highlight = { Highlight.Default.copy(alpha = if (isDark) 0.45f else 0.75f) },
                    shadow = { Shadow(radius = 12.dp, color = shadowColor) },
                    onDrawSurface = { drawRect(containerColor) },
                ).pointerInput(Unit) {
                    detectTapGestures {}
                }.height(GlassTabRowDefaults.Height)
                .padding(LiquidTabRowInnerPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val slotWidth = maxWidth / tabs.size
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val containerWidthPx = with(density) { maxWidth.toPx() }

        Box(
            modifier =
                Modifier
                    .graphicsLayer {
                        translationX =
                            if (isLtr) {
                                animatedIndex * slotWidthPx
                            } else {
                                containerWidthPx - (animatedIndex + 1f) * slotWidthPx
                            }
                    }.width(slotWidth)
                    .height(LiquidTabRowIndicatorHeight)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            lens(
                                LiquidTabIndicatorLensHeight.toPx(),
                                LiquidTabIndicatorLensAmount.toPx(),
                                chromaticAberration = true,
                            )
                        },
                        highlight = { Highlight.Default.copy(alpha = if (isDark) 0.4f else 0.65f) },
                        shadow = null,
                        onDrawSurface = { drawRect(activePillColor) },
                    ),
        )

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, label ->
                val isSelected = index == safeSelectedIndex
                val textColor by animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MiuixTheme.colorScheme.primary
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                    label = "liquid_tab_tint",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(LiquidTabRowIndicatorHeight)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            ).semantics { selected = isSelected }
                            .padding(horizontal = UiDimens.Medium),
                ) {
                    Text(
                        text = label,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Wide-window floating navigation rail rendered with Kyant's Liquid Glass refraction pipeline,
 * aligned to [GlassNavigationRailDefaults] so page clearance stays synchronized with Miuix's rail.
 */
@Composable
fun LiquidGlassNavigationRail(
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: LayerBackdrop,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    expandContentDescription: String,
    collapseContentDescription: String,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val containerColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.45f else 0.56f)
    val activePillColor = MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.2f else 0.12f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.14f)

    Box(
        modifier =
            modifier.windowInsetsPadding(
                WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
            ),
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "liquid_nav_rail_state",
        ) { isExpanded ->
            if (isExpanded) {
                Column(
                    modifier =
                        Modifier
                            .padding(GlassNavigationRailDefaults.Margin)
                            .width(GlassNavigationRailDefaults.ExpandedWidth)
                            .fillMaxHeight()
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { RoundedCornerShape(LiquidRailCornerRadius) },
                                effects = {
                                    vibrancy()
                                    blur(LiquidRailBlurRadius.toPx())
                                    lens(LiquidNavBarLensSize.toPx(), LiquidNavBarLensSize.toPx())
                                },
                                highlight = { Highlight.Default.copy(alpha = if (isDark) 0.5f else 0.8f) },
                                shadow = { Shadow(radius = LiquidNavBarShadowRadius, color = shadowColor) },
                                onDrawSurface = { drawRect(containerColor) },
                            ).pointerInput(Unit) {
                                detectTapGestures {}
                            }.padding(UiDimens.Medium),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .size(UiDimens.MinTouchTarget)
                                    .clip(RoundedCornerShape(LiquidRailItemCornerRadius))
                                    .clickable(role = Role.Button, onClick = onToggleExpanded),
                        ) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.SidebarExpand,
                                contentDescription = collapseContentDescription,
                                weight = SymbolWeights.Medium,
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier =
                                    Modifier
                                        .size(UiDimens.GlassTopBarIcon)
                                        .graphicsLayer { scaleX = if (isRtl) 1f else -1f },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(UiDimens.Small),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .selectableGroup(),
                    ) {
                        items.forEachIndexed { index, item ->
                            val isSelected = index == safeSelectedIndex
                            val tint by animateColorAsState(
                                targetValue =
                                    if (isSelected) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                label = "liquid_rail_tint",
                            )
                            val itemShape = RoundedCornerShape(LiquidRailItemCornerRadius)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = UiDimens.MinTouchTarget)
                                        .clip(itemShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier.background(activePillColor, itemShape)
                                            } else {
                                                Modifier
                                            },
                                        ).clickable(role = Role.Tab, onClick = { onSelect(index) })
                                        .semantics {
                                            selected = isSelected
                                            item.contentDescription?.let { contentDescription = it }
                                        }.padding(horizontal = UiDimens.Large, vertical = UiDimens.Medium),
                            ) {
                                val iconContent: @Composable () -> Unit = {
                                    Icon(
                                        painter = rememberVectorPainter(item.icon),
                                        contentDescription = if (item.label == null) item.contentDescription else null,
                                        tint = tint,
                                        modifier = Modifier.size(LiquidNavBarIconSize),
                                    )
                                }
                                if (item.badge != null) {
                                    BadgedBox(badge = { item.badge?.invoke() }) {
                                        iconContent()
                                    }
                                } else {
                                    iconContent()
                                }
                                if (item.label != null) {
                                    Spacer(modifier = Modifier.width(UiDimens.Large))
                                    Text(
                                        text = item.label.orEmpty(),
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = tint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .padding(
                                start = GlassNavigationRailDefaults.Margin,
                                top = GlassNavigationRailDefaults.CollapsedTop,
                            ).size(GlassNavigationRailDefaults.CollapsedHeight)
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    blur(LiquidNavBarBlurRadius.toPx())
                                    lens(LiquidNavBarLensSize.toPx(), LiquidNavBarLensSize.toPx())
                                },
                                highlight = { Highlight.Default.copy(alpha = if (isDark) 0.5f else 0.8f) },
                                shadow = { Shadow(radius = LiquidFabShadowRadius, color = shadowColor) },
                                onDrawSurface = { drawRect(containerColor) },
                            ).clickable(role = Role.Button, onClick = onToggleExpanded),
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.SidebarExpand,
                        contentDescription = expandContentDescription,
                        weight = SymbolWeights.Medium,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier =
                            Modifier
                                .size(UiDimens.GlassTopBarIcon)
                                .graphicsLayer { if (isRtl) scaleX = -1f },
                    )
                }
            }
        }
    }
}

/** Horizontally scrollable capsule tab row rendered with Kyant's Liquid Glass refraction pipeline. */
@Composable
fun LiquidGlassScrollableTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = UiDimens.Standard),
) {
    if (tabs.isEmpty()) return
    val safeSelectedIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.45f else 0.56f)
    val activePillColor = MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.16f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.26f else 0.08f)

    Row(
        horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(contentPadding)
                .selectableGroup(),
    ) {
        tabs.forEachIndexed { index, label ->
            val isSelected = index == safeSelectedIndex
            val textColor by animateColorAsState(
                targetValue =
                    if (isSelected) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                label = "liquid_scrollable_tab_tint",
            )
            val tint = if (isSelected) activePillColor else containerColor
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .height(GlassTabRowDefaults.Height)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                vibrancy()
                                blur(LiquidNavBarBlurRadius.toPx())
                                lens(
                                    LiquidTabIndicatorLensHeight.toPx(),
                                    LiquidTabIndicatorLensAmount.toPx(),
                                    chromaticAberration = isSelected,
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(
                                    alpha =
                                        if (isSelected) {
                                            0.75f
                                        } else if (isDark) {
                                            0.35f
                                        } else {
                                            0.6f
                                        },
                                )
                            },
                            shadow = { Shadow(radius = 8.dp, color = shadowColor) },
                            onDrawSurface = { drawRect(tint) },
                        ).clickable(role = Role.Tab, onClick = { onSelect(index) })
                        .semantics { selected = isSelected }
                        .padding(horizontal = GlassTabRowDefaults.TabPaddingHorizontal),
            ) {
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Dialog/sheet card switching to Kyant's Liquid Glass refraction when [LocalViperLiquidOverlayBackdrop]
 * is active, otherwise delegating directly to Miuix [GlassCard].
 */
@Composable
fun ViperGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = GlassCardDefaults.CornerRadius,
    insideMargin: PaddingValues = GlassCardDefaults.InsideMargin,
    colors: CardColors = GlassCardDefaults.colors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val liquidBackdrop = LocalViperLiquidOverlayBackdrop.current
    val insideLiquidOverlay = LocalInsideLiquidOverlay.current
    if (insideLiquidOverlay) {
        val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
        val tint = MiuixTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.55f else 0.72f)
        CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
            Column(
                modifier =
                    modifier
                        .background(tint, RoundedCornerShape(cornerRadius))
                        .padding(insideMargin),
                content = content,
            )
        }
    } else if (liquidBackdrop != null) {
        val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
        val tint = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.54f else 0.74f)
        val shadowColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.1f)
        CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
            Column(
                modifier =
                    modifier
                        .drawBackdrop(
                            backdrop = liquidBackdrop,
                            shape = { RoundedCornerShape(cornerRadius) },
                            effects = {
                                vibrancy()
                                blur(LiquidNavBarBlurRadius.toPx())
                                lens(LiquidFabLensSize.toPx(), LiquidFabLensSize.toPx())
                            },
                            highlight = { Highlight.Default.copy(alpha = if (isDark) 0.4f else 0.68f) },
                            shadow = { Shadow(radius = 12.dp, color = shadowColor) },
                            onDrawSurface = { drawRect(tint) },
                        ).padding(insideMargin),
                content = content,
            )
        }
    } else {
        GlassCard(
            modifier = modifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            colors = colors,
            content = content,
        )
    }
}
