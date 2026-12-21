package com.llsl.viper4android.ui.screens.about

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.components.rememberViperBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.floor

private const val HERO_VISIBLE_ALPHA_THRESHOLD = 0.005f
private const val OS3_FRAME_INTERVAL_NANOS = 1_000_000_000L / 60L
private const val OS3_HEIGHT_FRACTION = 0.8f

/**
 * Full-screen HyperOS 3 OS3 hero backdrop rendered behind the About page header,
 * captured into an isolated [Backdrop] for Logo Blend foreground blur on the hero title.
 */
@Composable
fun AboutHeroBackdrop(
    scrollProgress: () -> Float,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    content: @Composable BoxScope.(heroBackdrop: Backdrop?) -> Unit,
) {
    val context = LocalContext.current
    val blurEnabled = LocalViperBlurEnabled.current
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val isPowerSaveMode = rememberPowerSaveMode(context)
    val animatorEnabled = rememberAnimatorEnabled(context)
    val surfaceColor = MiuixTheme.colorScheme.surface
    val isDark = surfaceColor.luminance() < 0.5f
    val primaryColor = MiuixTheme.colorScheme.primary
    val accentColor = MiuixTheme.colorScheme.tertiaryContainer
    val useOs3Effect = blurEnabled && shaderSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val animateShader = useOs3Effect && !isPowerSaveMode && animatorEnabled
    val heroBackdrop = if (useOs3Effect) rememberViperBackdrop(blurEnabled = true) else null

    BoxWithConstraints(modifier = modifier) {
        val isWide = isWideScreenWindow(maxWidth, maxHeight)
        Box(modifier = Modifier.fillMaxSize()) {
            if (useOs3Effect) {
                Os3ShaderLayer(
                    surfaceColor = surfaceColor,
                    isWide = isWide,
                    isDark = isDark,
                    isRouteActive = isActive,
                    playing = animateShader,
                    alphaProvider = { (1f - scrollProgress()).coerceIn(0f, 1f) },
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(if (heroBackdrop != null) Modifier.layerBackdrop(heroBackdrop) else Modifier),
                )
            } else {
                FallbackGradientLayer(
                    baseColor = surfaceColor,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    alphaProvider = { (1f - scrollProgress()).coerceIn(0f, 1f) },
                )
            }
            content(heroBackdrop)
        }
    }
}

private fun readAnimatorEnabled(context: Context): Boolean =
    runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }.getOrDefault(true)

@Composable
private fun rememberAnimatorEnabled(context: Context): Boolean {
    var enabled by remember(context) { mutableStateOf(readAnimatorEnabled(context)) }
    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    enabled = readAnimatorEnabled(context)
                }
            }
        try {
            resolver.registerContentObserver(uri, false, observer)
        } catch (_: SecurityException) {
        }
        enabled = readAnimatorEnabled(context)
        onDispose {
            try {
                resolver.unregisterContentObserver(observer)
            } catch (_: IllegalArgumentException) {
            }
        }
    }
    return enabled
}

@Composable
private fun rememberPowerSaveMode(context: Context): Boolean {
    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var powerSave by remember(powerManager) { mutableStateOf(powerManager?.isPowerSaveMode == true) }
    DisposableEffect(context, powerManager) {
        if (powerManager == null) return@DisposableEffect onDispose {}
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    ctx: Context?,
                    intent: Intent?,
                ) {
                    powerSave = powerManager.isPowerSaveMode
                }
            }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        powerSave = powerManager.isPowerSaveMode
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }
    return powerSave
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Os3ShaderLayer(
    surfaceColor: Color,
    isWide: Boolean,
    isDark: Boolean,
    isRouteActive: Boolean,
    playing: Boolean,
    alphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val painter = remember { Os3HeroPainter() }
    val preset = remember(isWide, isDark) { Os3HeroPresets.get(isWide = isWide, isDark = isDark) }
    val colorStage = remember { Animatable(0f) }
    val animTime = remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val shouldAnimate by remember(playing, isRouteActive, alphaProvider) {
        derivedStateOf { playing && isRouteActive && alphaProvider() > HERO_VISIBLE_ALPHA_THRESHOLD }
    }

    LaunchedEffect(lifecycleOwner, shouldAnimate, preset) {
        if (!shouldAnimate) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var targetStage = floor(colorStage.value) + 1f
            while (isActive) {
                delay((preset.colorInterpPeriod * 500f).toLong())
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        }
    }

    LaunchedEffect(lifecycleOwner, shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val startOffset = animTime.floatValue
            val origin = withFrameNanos { it }
            var lastEmit = origin
            while (isActive) {
                val now = withFrameNanos { it }
                if (now - lastEmit < OS3_FRAME_INTERVAL_NANOS) continue
                lastEmit = now
                animTime.floatValue = startOffset + (now - origin) / 1_000_000_000f
            }
        }
    }

    Spacer(
        modifier =
            modifier.drawBehind {
                drawRect(surfaceColor)
                val currentAlpha = alphaProvider()
                if (currentAlpha <= HERO_VISIBLE_ALPHA_THRESHOLD) return@drawBehind
                val drawHeight = size.height * OS3_HEIGHT_FRACTION
                painter.updateResolution(size.width, size.height)
                painter.updateBoundIfNeeded(drawHeight, size.height, size.width)
                painter.updatePresetIfNeeded(isWide = isWide, isDark = isDark, preset = preset)
                painter.updateColors(preset, colorStage.value)
                painter.updateAnimTime(animTime.floatValue)
                painter.updatePointsAnim(animTime.floatValue, preset)
                drawRect(brush = painter.brush, alpha = currentAlpha)
            },
    )
}

@Composable
private fun FallbackGradientLayer(
    baseColor: Color,
    primaryColor: Color,
    accentColor: Color,
    alphaProvider: () -> Float,
) {
    Spacer(
        modifier =
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val primaryWash =
                        Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.24f), baseColor.copy(alpha = 0f)),
                            center = Offset(size.width * 0.28f, size.height * 0.18f),
                            radius = size.maxDimension * 0.55f,
                        )
                    val accentWash =
                        Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.22f), baseColor.copy(alpha = 0f)),
                            center = Offset(size.width * 0.74f, size.height * 0.24f),
                            radius = size.maxDimension * 0.50f,
                        )
                    onDrawBehind {
                        val currentAlpha = alphaProvider()
                        if (currentAlpha <= HERO_VISIBLE_ALPHA_THRESHOLD) return@onDrawBehind
                        drawRect(brush = primaryWash, alpha = currentAlpha)
                        drawRect(brush = accentWash, alpha = currentAlpha)
                    }
                },
    )
}
