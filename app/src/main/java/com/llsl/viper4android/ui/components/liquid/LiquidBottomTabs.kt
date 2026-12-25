/*
 * Adapted from AndroidLiquidGlass (https://github.com/Kyant0/AndroidLiquidGlass)
 * and Miuix GlassNavigationBar pointer architecture.
 * Licensed under the Apache License, Version 2.0.
 */
package com.llsl.viper4android.ui.components.liquid

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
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
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.sign

private val TabsCapsule = RoundedCornerShape(percent = 50)
private val TabBarHeight = 64.dp
private val TabBarInnerPadding = 4.dp
private val TabPillHeight = 56.dp
private val TabIconSize = 22.dp

private val LocalLiquidBottomTabScale = staticCompositionLocalOf { { 1f } }

@Composable
fun LiquidBottomTabs(
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    if (items.isEmpty()) return
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier.padding(bottom = navBarBottomPadding + 8.dp),
    ) {
        LiquidBottomTabsInner(
            items = items,
            selectedIndex = selectedIndex.coerceIn(0, items.lastIndex),
            onSelect = onSelect,
            backdrop = backdrop,
        )
    }
}

@Composable
private fun LiquidBottomTabsInner(
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
) {
    val context = LocalContext.current
    val animateLiquid = remember(context) { shouldAnimateLiquidBar(context) }
    val tabsCount = items.size
    val scheme = MiuixTheme.colorScheme
    val isLight = scheme.surface.luminance() >= 0.5f
    val accent = scheme.primary
    val panelSurface = scheme.surfaceContainer.copy(alpha = 0.42f)
    val activePill = if (isLight) Color.Black.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.1f)
    val inactiveContent = scheme.onSurface.copy(alpha = 0.78f)
    val tabsBackdrop = rememberLayerBackdrop()

    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val innerPaddingPx = with(density) { TabBarInnerPadding.toPx() }
    val animationScope = rememberCoroutineScope()
    val onSelectState by rememberUpdatedState(onSelect)
    val selectedIndexState by rememberUpdatedState(selectedIndex)
    var dragging by remember { mutableStateOf(false) }
    var previewIndex by remember { mutableIntStateOf(selectedIndex) }
    val offsetAnimation = remember { Animatable(0f) }

    val dampedDragAnimation =
        remember(animationScope, tabsCount) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedIndex.toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                animateEffects = animateLiquid,
            )
        }
    dampedDragAnimation.animateEffects = animateLiquid
    dampedDragAnimation.valueRange = 0f..(tabsCount - 1).toFloat()

    val interactiveHighlight =
        remember(animationScope, tabsCount, isLtr) {
            InteractiveHighlight(
                animationScope = animationScope,
                animate = animateLiquid,
                position = { size, _ ->
                    val innerPx = innerPaddingPx
                    val tabW = ((size.width - innerPx * 2f) / tabsCount).coerceAtLeast(1f)
                    val x =
                        if (isLtr) {
                            (dampedDragAnimation.value + 0.5f) * tabW + innerPx
                        } else {
                            size.width - (dampedDragAnimation.value + 0.5f) * tabW - innerPx
                        }
                    Offset(x, size.height / 2f)
                },
            )
        }
    interactiveHighlight.animate = animateLiquid

    LaunchedEffect(selectedIndex, dragging) {
        if (!dragging) {
            previewIndex = selectedIndex
            dampedDragAnimation.animateToValue(selectedIndex.toFloat())
        }
    }

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxWidth()
                .pointerInput(tabsCount, layoutDirection, innerPaddingPx, animateLiquid) {
                    val lastIndex = tabsCount - 1
                    if (lastIndex < 0) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val barWidth = size.width.toFloat()
                        val slotWidth = ((barWidth - innerPaddingPx * 2f) / tabsCount).coerceAtLeast(1f)

                        fun logicalX(x: Float): Float = if (layoutDirection == LayoutDirection.Rtl) barWidth - x else x

                        fun indexAt(x: Float): Int = ((x - innerPaddingPx) / slotWidth).toInt().coerceIn(0, lastIndex)

                        fun floatIndexAt(x: Float): Float = ((x - innerPaddingPx) / slotWidth - 0.5f).coerceIn(0f, lastIndex.toFloat())

                        val downX = logicalX(down.position.x)
                        var selectionX = downX
                        var committed = false
                        var movedPastSlop = false
                        var targetIndex = indexAt(downX)

                        dragging = true
                        previewIndex = targetIndex
                        dampedDragAnimation.press()
                        interactiveHighlight.press(down.position)
                        if (targetIndex != selectedIndexState) {
                            dampedDragAnimation.snapToValue(targetIndex.toFloat())
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                if (!change.pressed) {
                                    if (change.changedToUp()) {
                                        val releaseDelta = change.position.x - change.previousPosition.x
                                        selectionX +=
                                            if (layoutDirection == LayoutDirection.Rtl) -releaseDelta else releaseDelta
                                        targetIndex = indexAt(selectionX)
                                        committed = true
                                        change.consume()
                                    }
                                    break
                                }
                                val pointerDelta = change.position.x - change.previousPosition.x
                                val logicalDelta =
                                    if (layoutDirection == LayoutDirection.Rtl) -pointerDelta else pointerDelta
                                selectionX += logicalDelta
                                if (!movedPastSlop) {
                                    if (abs(selectionX - downX) < viewConfiguration.touchSlop) {
                                        previewIndex = indexAt(selectionX)
                                        continue
                                    }
                                    movedPastSlop = true
                                }
                                val x = logicalX(change.position.x)
                                targetIndex = indexAt(selectionX)
                                previewIndex = targetIndex
                                dampedDragAnimation.snapToValue(floatIndexAt(x))
                                interactiveHighlight.moveTo(change.position)
                                animationScope.launch {
                                    offsetAnimation.snapTo(offsetAnimation.value + pointerDelta)
                                }
                                change.consume()
                            }
                        } finally {
                            dragging = false
                            val settleIndex = if (committed) targetIndex else selectedIndexState
                            previewIndex = settleIndex
                            interactiveHighlight.release()
                            dampedDragAnimation.animateToValue(settleIndex.toFloat())
                            animationScope.launch {
                                if (animateLiquid) {
                                    offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                                } else {
                                    offsetAnimation.snapTo(0f)
                                }
                            }
                            if (committed) {
                                onSelectState(settleIndex)
                            }
                        }
                    }
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val tabWidthPx = ((maxWidthPx - innerPaddingPx * 2f) / tabsCount).coerceAtLeast(1f)
        val panelOffset by remember(density, maxWidthPx) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / maxWidthPx).fastCoerceIn(-1f, 1f)
                with(density) {
                    4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val barSurfaceModifier =
            if (backdrop != null) {
                Modifier.drawBackdrop(
                    backdrop = backdrop,
                    shape = { TabsCapsule },
                    effects = {
                        vibrancy()
                        blur(8.dp.toPx())
                        lens(24.dp.toPx(), 24.dp.toPx())
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.7f) },
                    shadow = { Shadow(radius = 12.dp, color = Color.Black.copy(alpha = 0.14f)) },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 16.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(panelSurface) },
                )
            } else {
                Modifier
                    .clip(TabsCapsule)
                    .background(scheme.surfaceContainer)
            }

        // Tab items expose pure semantics + keyboard focus so the bar's single pointerInput owns tap and drag.
        Row(
            modifier =
                Modifier
                    .graphicsLayer { translationX = panelOffset }
                    .then(barSurfaceModifier)
                    .then(interactiveHighlight.modifier)
                    .selectableGroup()
                    .height(TabBarHeight)
                    .fillMaxWidth()
                    .padding(TabBarInnerPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == previewIndex
                val tint = if (isSelected) accent else inactiveContent
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(TabsCapsule)
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                selected = index == selectedIndex
                                (item.contentDescription ?: item.label)?.let {
                                    contentDescription = it
                                }
                                onClick {
                                    onSelectState(index)
                                    true
                                }
                            }.onKeyEvent { event ->
                                val activationKey =
                                    event.key == Key.Enter ||
                                        event.key == Key.NumPadEnter ||
                                        event.key == Key.Spacebar
                                if (activationKey) {
                                    if (event.type == KeyEventType.KeyUp) onSelectState(index)
                                    true
                                } else {
                                    false
                                }
                            }.focusable(),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(TabIconSize),
                    )
                    item.label?.let { label ->
                        Text(
                            text = label,
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (backdrop != null && animateLiquid) {
            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                },
            ) {
                Row(
                    modifier =
                        Modifier
                            .clearAndSetSemantics {}
                            .alpha(0f)
                            .layerBackdrop(tabsBackdrop)
                            .graphicsLayer { translationX = panelOffset }
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { TabsCapsule },
                                effects = {
                                    val progress = dampedDragAnimation.pressProgress
                                    vibrancy()
                                    blur(8.dp.toPx())
                                    lens(24.dp.toPx() * progress, 24.dp.toPx() * progress)
                                },
                                highlight = { Highlight.Default.copy(alpha = dampedDragAnimation.pressProgress) },
                                onDrawSurface = { drawRect(panelSurface) },
                            ).then(interactiveHighlight.modifier)
                            .height(TabPillHeight)
                            .fillMaxWidth()
                            .padding(horizontal = TabBarInnerPadding)
                            .graphicsLayer(colorFilter = ColorFilter.tint(accent)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEach { item ->
                        val scaleProvider = LocalLiquidBottomTabScale.current
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        val s = scaleProvider()
                                        scaleX = s
                                        scaleY = s
                                    },
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(TabIconSize),
                            )
                            item.label?.let { label ->
                                Text(
                                    text = label,
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        val pillBaseModifier =
            Modifier
                .padding(horizontal = TabBarInnerPadding)
                .graphicsLayer {
                    translationX =
                        if (isLtr) {
                            dampedDragAnimation.value * tabWidthPx + panelOffset
                        } else {
                            size.width - (dampedDragAnimation.value + 1f) * tabWidthPx + panelOffset
                        }
                }

        if (backdrop != null && animateLiquid) {
            Box(
                modifier =
                    pillBaseModifier
                        .drawBackdrop(
                            backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                            shape = { TabsCapsule },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                lens(
                                    10.dp.toPx() * progress,
                                    14.dp.toPx() * progress,
                                    chromaticAberration = true,
                                )
                            },
                            highlight = { Highlight.Default.copy(alpha = dampedDragAnimation.pressProgress) },
                            shadow = { Shadow(alpha = dampedDragAnimation.pressProgress) },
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
                                drawRect(activePill, alpha = 1f - progress)
                                drawRect(Color.Black.copy(alpha = 0.03f * progress))
                            },
                        ).height(TabPillHeight)
                        .fillMaxWidth(1f / tabsCount),
            )
        } else {
            Box(
                modifier =
                    pillBaseModifier
                        .clip(TabsCapsule)
                        .background(activePill)
                        .height(TabPillHeight)
                        .fillMaxWidth(1f / tabsCount),
            )
        }
    }
}

private fun shouldAnimateLiquidBar(context: Context): Boolean {
    val powerManager = context.getSystemService(PowerManager::class.java)
    if (powerManager?.isPowerSaveMode == true) return false
    val scale =
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (_: SecurityException) {
            1f
        }
    return scale != 0f
}
