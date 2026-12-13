package com.llsl.viper4android.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val SPARKLINE_MIN_DB = -12f
private const val SPARKLINE_MAX_DB = 12f

@Composable
fun EqSparkline(
    bands: List<Float>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MiuixTheme.colorScheme.primary
    val baselineColor = MiuixTheme.colorScheme.dividerLine
    Spacer(
        modifier =
            modifier
                .clearAndSetSemantics {}
                .drawWithCache {
                    val baselineStrokePx = 1.dp.toPx()
                    val lineStroke =
                        Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        )
                    val path = Path()
                    onDrawBehind {
                        if (bands.size < 2) return@onDrawBehind
                        val midY = size.height / 2f
                        drawLine(
                            color = baselineColor,
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = baselineStrokePx,
                        )
                        val stepX = size.width / (bands.size - 1)
                        path.reset()
                        for (index in bands.indices) {
                            val db = bands[index]
                            val fraction =
                                (db.coerceIn(SPARKLINE_MIN_DB, SPARKLINE_MAX_DB) - SPARKLINE_MIN_DB) /
                                    (SPARKLINE_MAX_DB - SPARKLINE_MIN_DB)
                            val y = size.height - fraction * size.height
                            if (index == 0) path.moveTo(0f, y) else path.lineTo(index * stepX, y)
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = lineStroke,
                        )
                    }
                },
    )
}
