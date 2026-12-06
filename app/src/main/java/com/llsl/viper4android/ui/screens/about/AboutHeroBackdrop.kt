package com.llsl.viper4android.ui.screens.about

import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.PI

private const val HERO_MESH_SHADER = """
uniform float2 uResolution;
uniform float uTime;
uniform float4 uBaseColor;
uniform float4 uPrimaryColor;
uniform float4 uAccentColor;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uResolution, float2(1.0));
    float2 c1 = float2(0.28 + 0.10 * sin(uTime * 0.7), 0.20 + 0.07 * cos(uTime * 0.5));
    float2 c2 = float2(0.74 + 0.10 * cos(uTime * 0.6), 0.26 + 0.08 * sin(uTime * 0.8));
    float d1 = exp(-distance(uv, c1) * 3.1);
    float d2 = exp(-distance(uv, c2) * 2.9);
    float bottomFade = smoothstep(0.92, 0.18, uv.y);
    float3 col = uBaseColor.rgb;
    col = mix(col, uPrimaryColor.rgb, clamp(d1 * 0.36, 0.0, 0.50) * bottomFade);
    col = mix(col, uAccentColor.rgb, clamp(d2 * 0.28, 0.0, 0.44) * bottomFade);
    return half4(col, 1.0);
}
"""

/**
 * Full-screen ambient hero backdrop rendered behind the About page header,
 * fading cleanly into [MiuixTheme.colorScheme.surface] as the user scrolls.
 */
@Composable
fun AboutHeroBackdrop(
    scrollProgress: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val shaderSupported = remember { isRuntimeShaderSupported() }
    val surfaceColor = MiuixTheme.colorScheme.surface
    val primaryColor = MiuixTheme.colorScheme.primary
    val accentColor = MiuixTheme.colorScheme.tertiaryContainer

    Box(modifier = modifier) {
        if (shaderSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ShaderMeshLayer(
                baseColor = surfaceColor,
                primaryColor = primaryColor,
                accentColor = accentColor,
                alphaProvider = { (1f - scrollProgress()).coerceIn(0f, 1f) },
            )
        } else {
            FallbackGradientLayer(
                baseColor = surfaceColor,
                primaryColor = primaryColor,
                accentColor = accentColor,
                alphaProvider = { (1f - scrollProgress()).coerceIn(0f, 1f) },
            )
        }
        content()
    }
}

private const val MESH_CYCLE_SECONDS = 14f
private const val TWO_PI = (2.0 * PI).toFloat()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ShaderMeshLayer(
    baseColor: Color,
    primaryColor: Color,
    accentColor: Color,
    alphaProvider: () -> Float,
) {
    val shader = remember { RuntimeShader(HERO_MESH_SHADER) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val phaseState = remember { mutableFloatStateOf(0f) }
    val isVisible by remember(alphaProvider) {
        derivedStateOf { alphaProvider() > 0.005f }
    }

    LaunchedEffect(isVisible) {
        if (!isVisible) return@LaunchedEffect
        var lastFrameNs = withFrameNanos { it }
        val radPerSec = TWO_PI / MESH_CYCLE_SECONDS
        while (isActive) {
            withFrameNanos { frameNs ->
                val dtSec = ((frameNs - lastFrameNs).coerceIn(0L, 50_000_000L)) / 1_000_000_000f
                lastFrameNs = frameNs
                phaseState.floatValue = (phaseState.floatValue + dtSec * radPerSec) % TWO_PI
            }
        }
    }

    Spacer(
        modifier =
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val currentAlpha = alphaProvider()
                    if (currentAlpha <= 0.005f) return@drawBehind
                    shader.setFloatUniform("uResolution", size.width, size.height)
                    shader.setFloatUniform("uTime", phaseState.floatValue)
                    shader.setFloatUniform(
                        "uBaseColor",
                        baseColor.red,
                        baseColor.green,
                        baseColor.blue,
                        baseColor.alpha,
                    )
                    shader.setFloatUniform(
                        "uPrimaryColor",
                        primaryColor.red,
                        primaryColor.green,
                        primaryColor.blue,
                        primaryColor.alpha,
                    )
                    shader.setFloatUniform(
                        "uAccentColor",
                        accentColor.red,
                        accentColor.green,
                        accentColor.blue,
                        accentColor.alpha,
                    )
                    paint.shader = shader
                    paint.alpha = (currentAlpha * 255f).toInt()
                    drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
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
                .drawBehind {
                    val currentAlpha = alphaProvider()
                    if (currentAlpha <= 0.005f) return@drawBehind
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
                    drawRect(brush = primaryWash, alpha = currentAlpha)
                    drawRect(brush = accentWash, alpha = currentAlpha)
                },
    )
}
