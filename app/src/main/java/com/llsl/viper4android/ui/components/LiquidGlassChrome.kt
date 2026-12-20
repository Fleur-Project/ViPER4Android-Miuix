package com.llsl.viper4android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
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
