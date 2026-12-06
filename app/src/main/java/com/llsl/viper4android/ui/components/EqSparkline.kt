package com.llsl.viper4android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
    Canvas(modifier = modifier) {
        if (bands.size < 2) return@Canvas
        val midY = size.height / 2f
        drawLine(
            color = baselineColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
        )
        val stepX = size.width / (bands.size - 1)
        val path = Path()
        bands.forEachIndexed { index, db ->
            val fraction =
                (
                    (db.coerceIn(SPARKLINE_MIN_DB, SPARKLINE_MAX_DB) - SPARKLINE_MIN_DB) /
                        (SPARKLINE_MAX_DB - SPARKLINE_MIN_DB)
                )
            val y = size.height - fraction * size.height
            if (index == 0) path.moveTo(0f, y) else path.lineTo(index * stepX, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style =
                Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
        )
    }
}
