/*
 * Adapted from AndroidLiquidGlass (https://github.com/Kyant0/AndroidLiquidGlass)
 * Licensed under the Apache License, Version 2.0.
 */
package com.llsl.viper4android.ui.components.liquid

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

internal class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    var valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float,
    private val initialScale: Float,
    private val pressedScale: Float,
    var animateEffects: Boolean = true,
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)

    private val valueAnimation = Animatable(initialValue.coerceInSafe(valueRange), visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    fun press() {
        velocityTracker.resetTracking()
        if (!animateEffects) {
            animationScope.launch {
                pressProgressAnimation.snapTo(1f)
                scaleXAnimation.snapTo(initialScale)
                scaleYAnimation.snapTo(initialScale)
            }
            return
        }
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        if (!animateEffects) {
            animationScope.launch {
                pressProgressAnimation.snapTo(0f)
                scaleXAnimation.snapTo(initialScale)
                scaleYAnimation.snapTo(initialScale)
                velocityAnimation.snapTo(0f)
            }
            return
        }
        animationScope.launch {
            awaitFrame()
            val span = valueRange.endInclusive - valueRange.start
            if (span > 0f && value != targetValue) {
                val threshold = span * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun snapToValue(newValue: Float) {
        val target = newValue.coerceInSafe(valueRange)
        val span = valueRange.endInclusive - valueRange.start
        if (animateEffects && span > 0f) {
            velocityTracker.addPosition(SystemClock.uptimeMillis(), Offset(target, 0f))
            val targetVelocity = velocityTracker.calculateVelocity().x / span
            animationScope.launch {
                launch { valueAnimation.snapTo(target) }
                launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
            }
        } else {
            animationScope.launch {
                valueAnimation.snapTo(target)
                velocityAnimation.snapTo(0f)
            }
        }
    }

    fun animateToValue(newValue: Float) {
        val target = newValue.coerceInSafe(valueRange)
        animationScope.launch {
            mutatorMutex.mutate {
                if (!animateEffects) {
                    valueAnimation.snapTo(target)
                    velocityAnimation.snapTo(0f)
                    pressProgressAnimation.snapTo(0f)
                    scaleXAnimation.snapTo(initialScale)
                    scaleYAnimation.snapTo(initialScale)
                    return@mutate
                }
                press()
                launch { valueAnimation.animateTo(target, valueAnimationSpec) }
                if (velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }
}

private fun Float.coerceInSafe(range: ClosedFloatingPointRange<Float>): Float =
    if (range.endInclusive <= range.start) {
        range.start
    } else {
        coerceIn(range.start, range.endInclusive)
    }
