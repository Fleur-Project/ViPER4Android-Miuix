package com.llsl.viper4android.ui.components.liquid

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.theme.LocalViperLiquidPalette
import kotlinx.coroutines.flow.collectLatest
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import kotlin.math.roundToInt

/**
 * Interactive Liquid Glass toggle switch adapted from AndroidLiquidGlass `LiquidToggle`.
 * Supports nullable [onCheckedChange] (for parent-handled toggle-only headers) and disabled state.
 */
@Composable
fun ViperLiquidSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalViperLiquidPalette.current
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val backdrop = LocalLiquidBackgroundBackdrop.current
    val trackBackdrop = rememberLiquidLayerBackdrop()

    val accentColor = palette.accent
    val trackColor = palette.trackColor

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val dragWidth = with(density) { 18.dp.toPx() }
    val animationScope = rememberCoroutineScope()
    val latestChecked by rememberUpdatedState(checked)
    val latestOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val interactive = enabled && onCheckedChange != null

    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    val dampedDragAnimation =
        remember(animationScope, isLtr, dragWidth) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = if (latestChecked) 1f else 0f,
                valueRange = 0f..1f,
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 1.38f,
                onDragStarted = {},
                onDragStopped = {
                    val next =
                        if (didDrag) {
                            didDrag = false
                            targetValue >= 0.5f
                        } else {
                            !latestChecked
                        }
                    fraction = if (next) 1f else 0f
                    latestOnCheckedChange?.invoke(next)
                },
                onDrag = { _, dragAmount ->
                    if (!didDrag) {
                        didDrag = dragAmount.x != 0f
                    }
                    val delta = dragAmount.x / dragWidth
                    fraction =
                        if (isLtr) {
                            (fraction + delta).fastCoerceIn(0f, 1f)
                        } else {
                            (fraction - delta).fastCoerceIn(0f, 1f)
                        }
                },
            )
        }

    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { fraction }
            .collectLatest { value ->
                dampedDragAnimation.updateValue(value)
            }
    }
    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (target != fraction) {
            fraction = target
            dampedDragAnimation.animateToValue(target)
        }
    }

    val combinedBackdrop =
        when {
            backdrop != null && trackBackdrop != null -> {
                rememberCombinedBackdrop(
                    backdrop,
                    rememberBackdrop(trackBackdrop) { drawBackdrop ->
                        val progress = dampedDragAnimation.pressProgress
                        val sx = lerp(2f / 3f, 0.75f, progress)
                        val sy = lerp(0f, 0.75f, progress)
                        scale(sx, sy) { drawBackdrop() }
                    },
                )
            }

            else -> {
                backdrop ?: trackBackdrop
            }
        }

    val thumbModifier =
        if (combinedBackdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.drawBackdrop(
                backdrop = combinedBackdrop,
                shape = { Capsule() },
                effects = {
                    val progress = dampedDragAnimation.pressProgress
                    blur((6.dp * (1f - progress)).toPx())
                    if (shaderSupported) {
                        lens(
                            refractionHeight = (5.dp * progress).toPx(),
                            refractionAmount = (10.dp * progress).toPx(),
                            chromaticAberration = true,
                        )
                    }
                },
                highlight = {
                    val progress = dampedDragAnimation.pressProgress
                    Highlight.Ambient.copy(
                        width = Highlight.Ambient.width / 1.5f,
                        blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                        alpha = progress,
                    )
                },
                shadow = {
                    Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.08f))
                },
                innerShadow = {
                    val progress = dampedDragAnimation.pressProgress
                    InnerShadow(radius = 4.dp * progress, alpha = progress)
                },
                layerBlock = {
                    scaleX = dampedDragAnimation.scaleX
                    scaleY = dampedDragAnimation.scaleY
                    val velocity = dampedDragAnimation.velocity / 50f
                    scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                    scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                },
                onDrawSurface = {
                    val progress = dampedDragAnimation.pressProgress
                    drawRect(Color.White.copy(alpha = 1f - progress))
                },
            )
        } else {
            Modifier
                .clip(Capsule())
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.08f), Capsule())
        }

    Box(
        modifier =
            modifier
                .alpha(if (enabled) 1f else 0.45f)
                .then(
                    if (onCheckedChange != null) {
                        Modifier.semantics {
                            role = Role.Switch
                            toggleableState = ToggleableState(checked)
                            if (!enabled) disabled()
                        }
                    } else {
                        Modifier
                    },
                ).then(
                    if (interactive) {
                        Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { latestOnCheckedChange?.invoke(!latestChecked) },
                        )
                    } else {
                        Modifier
                    },
                ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier =
                Modifier
                    .then(if (trackBackdrop != null) Modifier.layerBackdrop(trackBackdrop) else Modifier)
                    .clip(Capsule())
                    .drawBehind {
                        drawRect(lerp(trackColor, accentColor, dampedDragAnimation.value))
                    }.size(56.dp, 28.dp),
        )

        Box(
            modifier =
                Modifier
                    .graphicsLayer {
                        val value = dampedDragAnimation.value
                        val pad = 2.dp.toPx()
                        translationX =
                            if (isLtr) {
                                lerp(pad, pad + dragWidth, value)
                            } else {
                                lerp(-pad, -(pad + dragWidth), value)
                            }
                    }.then(if (interactive) dampedDragAnimation.modifier else Modifier)
                    .then(thumbModifier)
                    .size(34.dp, 24.dp),
        )
    }
}

/**
 * Interactive Liquid Glass slider adapted from AndroidLiquidGlass `LiquidSlider`, preserving
 * discrete [steps] snapping, disabled styling, and caller semantics.
 */
@Composable
fun ViperLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val palette = LocalViperLiquidPalette.current
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val backdrop = LocalLiquidBackgroundBackdrop.current
    val trackBackdrop = rememberLiquidLayerBackdrop()
    val accentColor = palette.accent
    val trackColor = palette.trackColor

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
    val visibilityThreshold = (span / 1000f).coerceIn(1e-4f, 0.05f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)

    fun snapValue(raw: Float): Float {
        val clamped = raw.coerceIn(valueRange.start, valueRange.endInclusive)
        if (steps <= 0) return clamped
        val stepCount = steps + 1
        val normalized = (clamped - valueRange.start) / span
        val snappedStep = (normalized * stepCount).roundToInt().coerceIn(0, stepCount)
        return (valueRange.start + span * (snappedStep.toFloat() / stepCount))
            .coerceIn(valueRange.start, valueRange.endInclusive)
    }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .alpha(if (enabled) 1f else 0.45f),
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackWidth = constraints.maxWidth.coerceAtLeast(1)
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var didDrag by remember { mutableStateOf(false) }

        val dampedDragAnimation =
            remember(animationScope, valueRange, steps, trackWidth, isLtr) {
                DampedDragAnimation(
                    animationScope = animationScope,
                    initialValue = value.coerceIn(valueRange),
                    valueRange = valueRange,
                    visibilityThreshold = visibilityThreshold,
                    initialScale = 1f,
                    pressedScale = 1.4f,
                    onDragStarted = { didDrag = false },
                    onDragStopped = {
                        if (didDrag) {
                            latestOnValueChange(snapValue(targetValue))
                        }
                    },
                    onDrag = { _, dragAmount ->
                        if (!didDrag) {
                            didDrag = dragAmount.x != 0f
                        }
                        val delta = span * (dragAmount.x / trackWidth)
                        val nextRaw =
                            if (isLtr) {
                                (targetValue + delta).coerceIn(valueRange)
                            } else {
                                (targetValue - delta).coerceIn(valueRange)
                            }
                        val snapped = snapValue(nextRaw)
                        updateValue(snapped)
                        latestOnValueChange(snapped)
                    },
                )
            }

        LaunchedEffect(value) {
            val coerced = value.coerceIn(valueRange)
            if (dampedDragAnimation.targetValue != coerced) {
                dampedDragAnimation.updateValue(coerced)
            }
        }

        val combinedBackdrop =
            when {
                backdrop != null && trackBackdrop != null -> {
                    rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val progress = dampedDragAnimation.pressProgress
                            val sx = lerp(2f / 3f, 1f, progress)
                            val sy = lerp(0f, 1f, progress)
                            scale(sx, sy) { drawBackdrop() }
                        },
                    )
                }

                else -> {
                    backdrop ?: trackBackdrop
                }
            }

        Box(modifier = if (trackBackdrop != null) Modifier.layerBackdrop(trackBackdrop) else Modifier) {
            Box(
                modifier =
                    Modifier
                        .clip(Capsule())
                        .background(trackColor)
                        .then(
                            if (enabled) {
                                Modifier.pointerInput(animationScope, trackWidth, isLtr, valueRange, steps) {
                                    detectTapGestures { position ->
                                        val delta = span * (position.x / trackWidth)
                                        val targetRaw =
                                            if (isLtr) {
                                                valueRange.start + delta
                                            } else {
                                                valueRange.endInclusive - delta
                                            }
                                        val snapped = snapValue(targetRaw)
                                        dampedDragAnimation.animateToValue(snapped)
                                        latestOnValueChange(snapped)
                                    }
                                }
                            } else {
                                Modifier
                            },
                        ).height(6.dp)
                        .fillMaxWidth(),
            )

            Box(
                modifier =
                    Modifier
                        .clip(Capsule())
                        .background(accentColor)
                        .height(6.dp)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val width =
                                (constraints.maxWidth * dampedDragAnimation.progress.fastCoerceIn(0f, 1f))
                                    .fastRoundToInt()
                            layout(width, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        },
            )
        }

        val thumbModifier =
            if (combinedBackdrop != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.drawBackdrop(
                    backdrop = combinedBackdrop,
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur((6.dp * (1f - progress)).toPx())
                        if (shaderSupported) {
                            lens(
                                refractionHeight = (8.dp * progress).toPx(),
                                refractionAmount = (12.dp * progress).toPx(),
                                chromaticAberration = true,
                            )
                        }
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress,
                        )
                    },
                    shadow = {
                        Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.08f))
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(radius = 4.dp * progress, alpha = progress)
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
                        drawRect(Color.White.copy(alpha = 1f - progress))
                    },
                )
            } else {
                Modifier
                    .clip(Capsule())
                    .background(Color.White)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.08f), Capsule())
            }

        Box(
            modifier =
                Modifier
                    .graphicsLayer {
                        val clampedTranslation =
                            (-size.width / 2f + trackWidth * dampedDragAnimation.progress.fastCoerceIn(0f, 1f))
                                .fastCoerceIn(-size.width / 4f, trackWidth - size.width * 3f / 4f)
                        translationX = if (isLtr) clampedTranslation else -clampedTranslation
                    }.then(if (enabled) dampedDragAnimation.modifier else Modifier)
                    .then(thumbModifier)
                    .size(36.dp, 22.dp),
        )
    }
}
