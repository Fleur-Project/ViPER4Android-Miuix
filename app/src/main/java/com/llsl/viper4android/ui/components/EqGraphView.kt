package com.llsl.viper4android.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.effect.BuiltinPresets
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private const val DB_MIN = -12f
private const val DB_MAX = 12f
private val DB_GRID_LINES = listOf(-12f, -6f, 0f, 6f, 12f)

@Composable
fun EqCurveGraph(
    bands: List<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bandCount: Int = 10,
    clickable: Boolean = true,
) {
    val freqLabels = BuiltinPresets.eqGraphLabelsForCount(bandCount)
    val primary = MiuixTheme.colorScheme.primary
    val surfaceDark = MiuixTheme.colorScheme.surfaceContainerHighest
    val onSurfaceVariant = MiuixTheme.colorScheme.onSurfaceVariantSummary
    val dividerColor = MiuixTheme.colorScheme.dividerLine
    val density = LocalDensity.current

    val gridPaint =
        remember(dividerColor) {
            Paint().apply {
                color = dividerColor.toArgb()
                strokeWidth = 1f
                style = Paint.Style.STROKE
            }
        }
    val freqTextPaint =
        remember(onSurfaceVariant, density, bandCount) {
            Paint().apply {
                color = onSurfaceVariant.toArgb()
                textSize =
                    with(density) {
                        (if (bandCount > 15) UiDimens.GraphLabelSmall else UiDimens.GraphLabel).toPx()
                    }
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
                typeface = Typeface.DEFAULT
            }
        }
    val dbLabelPaint =
        remember(onSurfaceVariant, density) {
            Paint().apply {
                color = onSurfaceVariant.toArgb()
                textSize = with(density) { UiDimens.GraphLabel.toPx() }
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
                typeface = Typeface.DEFAULT
            }
        }

    val editEqDesc = stringResource(R.string.section_equalizer)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = UiDimens.EqGraphHeight)
                .squircleSurface(
                    color = surfaceDark,
                    cornerRadius = UiDimens.Large,
                ).then(
                    if (clickable) {
                        Modifier.clickable(
                            role = Role.Button,
                            onClickLabel = editEqDesc,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val paddingLeft = UiDimens.ChipHeight.toPx()
            val paddingRight = UiDimens.Standard.toPx()
            val paddingTop = UiDimens.IconLarge.toPx()
            val paddingBottom = UiDimens.ChipHeight.toPx()

            val graphWidth = size.width - paddingLeft - paddingRight
            val graphHeight = size.height - paddingTop - paddingBottom

            DB_GRID_LINES.forEach { db ->
                val y = paddingTop + graphHeight * (1f - (db - DB_MIN) / (DB_MAX - DB_MIN))
                if (db == 0f) {
                    drawLine(
                        color = onSurfaceVariant.copy(alpha = 0.35f),
                        start = Offset(paddingLeft, y),
                        end = Offset(size.width - paddingRight, y),
                        strokeWidth = 1.5f,
                    )
                } else {
                    drawContext.canvas.nativeCanvas.drawLine(
                        paddingLeft,
                        y,
                        size.width - paddingRight,
                        y,
                        gridPaint,
                    )
                }
                val label =
                    when {
                        db > 0f -> "+${db.toInt()}"
                        db < 0f -> "${db.toInt()}"
                        else -> "0"
                    }
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    paddingLeft - UiDimens.XSmall.toPx(),
                    y + UiDimens.Mini.toPx(),
                    dbLabelPaint,
                )
            }

            if (bands.isEmpty()) return@Canvas

            val stepX = if (bandCount > 1) graphWidth / (bandCount - 1) else graphWidth

            val points =
                List(bandCount) { i ->
                    val x = paddingLeft + i * stepX
                    val db = bands.getOrElse(i) { 0f }.coerceIn(DB_MIN, DB_MAX)
                    val y = paddingTop + graphHeight * (1f - (db - DB_MIN) / (DB_MAX - DB_MIN))
                    Offset(x, y)
                }

            for (i in 0 until bandCount) {
                val x = paddingLeft + i * stepX
                drawContext.canvas.nativeCanvas.drawLine(
                    x,
                    paddingTop,
                    x,
                    paddingTop + graphHeight,
                    gridPaint,
                )
                val label = freqLabels.getOrElse(i) { "" }
                if (label.isNotEmpty()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        x,
                        size.height - UiDimens.Medium.toPx(),
                        freqTextPaint,
                    )
                }
            }

            val curvePath = buildSmoothCurvePath(points)

            val fillPath =
                Path().apply {
                    addPath(curvePath)
                    lineTo(points.last().x, paddingTop + graphHeight)
                    lineTo(points.first().x, paddingTop + graphHeight)
                    close()
                }
            drawPath(
                path = fillPath,
                brush =
                    Brush.verticalGradient(
                        colors = listOf(primary.copy(alpha = 0.25f), Color.Transparent),
                        startY = paddingTop,
                        endY = paddingTop + graphHeight,
                    ),
            )

            drawPath(
                path = curvePath,
                color = primary,
                style = Stroke(width = UiDimens.Tiny.toPx()),
            )

            val dotRadius = (if (bandCount > 15) UiDimens.Mini else UiDimens.XSmall).toPx()
            points.forEach { pt ->
                drawCircle(
                    color = primary,
                    radius = dotRadius,
                    center = pt,
                )
            }
        }
    }
}

private fun buildSmoothCurvePath(points: List<Offset>): Path {
    val path = Path()
    val n = points.size
    if (n == 0) return path
    path.moveTo(points[0].x, points[0].y)
    if (n == 1) return path
    if (n == 2) {
        path.lineTo(points[1].x, points[1].y)
        return path
    }

    val tension = 0.3f
    val damping = 0.15f

    for (i in 0 until n - 1) {
        val prev = points[max(0, i - 1)]
        val curr = points[i]
        val next = points[i + 1]
        val afterNext = points[min(n - 1, i + 2)]

        var t1 = tension
        val isLocalMax = curr.y <= prev.y && curr.y <= next.y
        val isLocalMin = curr.y >= prev.y && curr.y >= next.y
        if (isLocalMax || isLocalMin) t1 = damping

        var t2 = tension
        val isNextLocalMax = next.y <= curr.y && next.y <= afterNext.y
        val isNextLocalMin = next.y >= curr.y && next.y >= afterNext.y
        if (isNextLocalMax || isNextLocalMin) t2 = damping

        val cp1x = curr.x + (next.x - prev.x) * t1
        val cp1y = curr.y + (next.y - prev.y) * t1
        val cp2x = next.x - (afterNext.x - curr.x) * t2
        val cp2y = next.y - (afterNext.y - curr.y) * t2

        path.cubicTo(cp1x, cp1y, cp2x, cp2y, next.x, next.y)
    }
    return path
}

@Composable
fun EqEditorContent(
    bands: List<Float>,
    onBandsChange: (List<Double>) -> Unit,
    presetId: Long?,
    presets: List<EqPreset>,
    onPresetSelect: (Long) -> Unit,
    onPresetAdd: (String) -> Unit,
    onPresetDelete: (Long) -> Unit,
    onReset: () -> Unit,
    bandCount: Int = 10,
    scrollableBands: Boolean = false,
) {
    val localBands =
        remember(bandCount) {
            mutableStateListOf<Float>().apply { addAll(bands.take(bandCount)) }
        }

    LaunchedEffect(bands) {
        val incoming = bands.take(bandCount)
        if (incoming != localBands.toList()) {
            localBands.clear()
            localBands.addAll(incoming)
        }
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var mountSaveDialog by remember { mutableStateOf(false) }
    var deletePresetId by remember { mutableStateOf<Long?>(null) }
    var editingBandIndex by remember { mutableStateOf<Int?>(null) }
    var mountedBandIndex by remember { mutableStateOf<Int?>(null) }

    fun applyBandChange(
        index: Int,
        newVal: Float,
    ) {
        localBands[index] = newVal.coerceIn(DB_MIN, DB_MAX)
        val list = localBands.map { String.format(Locale.US, "%.1f", it).toDouble() }
        onBandsChange(list)
    }

    val bandLabels = BuiltinPresets.eqBandLabelsForCount(bandCount)

    Column(modifier = Modifier.fillMaxWidth()) {
        EqCurveGraph(
            bands = localBands.toList(),
            onClick = {},
            clickable = false,
            modifier = Modifier.height(UiDimens.EqEditGraphHeight),
            bandCount = bandCount,
        )

        Spacer(modifier = Modifier.height(UiDimens.Large))

        val presetNames = presets.map { resolvePresetName(it) }
        val selectedPresetName =
            presets.find { it.id == presetId }?.let { resolvePresetName(it) }
                ?: stringResource(R.string.label_custom)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = UiDimens.Standard, vertical = UiDimens.XSmall)) {
                LabeledDropdown(
                    label = stringResource(R.string.label_preset),
                    selectedValue = selectedPresetName,
                    options = presetNames,
                    onOptionSelected = { index, _ -> onPresetSelect(presets[index].id) },
                )
            }
        }

        Spacer(modifier = Modifier.height(UiDimens.Medium))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
        ) {
            TextButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    mountSaveDialog = true
                    showSaveDialog = true
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            TextButton(
                text = stringResource(R.string.action_delete),
                onClick = { deletePresetId = presetId },
                enabled = presetId != null,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = stringResource(R.string.action_reset),
                onClick = {
                    for (i in localBands.indices) {
                        localBands[i] = 0f
                    }
                    onReset()
                },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(UiDimens.Medium))

        val bandRowsContent: @Composable () -> Unit = {
            val bandContainerModifier =
                if (scrollableBands) {
                    Modifier
                        .heightIn(max = UiDimens.EqBandListMaxHeight)
                        .overScrollVertical()
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxWidth()
                }
            Column(
                modifier =
                    bandContainerModifier.padding(
                        horizontal = UiDimens.Standard,
                        vertical = UiDimens.Medium,
                    ),
            ) {
                bandLabels.forEachIndexed { index, label ->
                    if (index < localBands.size) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = UiDimens.ListRowHeight),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.width(UiDimens.EqBandLabelWidth),
                            )
                            Slider(
                                value = localBands[index],
                                onValueChange = { applyBandChange(index, it) },
                                valueRange = DB_MIN..DB_MAX,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                            Box(
                                modifier =
                                    Modifier
                                        .width(UiDimens.ValueColumnWidth)
                                        .defaultMinSize(minHeight = UiDimens.MinTouchTarget)
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = stringResource(R.string.action_edit_value, label),
                                        ) {
                                            mountedBandIndex = index
                                            editingBandIndex = index
                                        },
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1fdB", localBands[index]),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(),
        ) {
            if (scrollableBands) {
                CompositionLocalProvider(LocalOverscrollFactory provides null) {
                    bandRowsContent()
                }
            } else {
                bandRowsContent()
            }
        }
    }

    val activeEditBandIndex = editingBandIndex ?: mountedBandIndex
    if (activeEditBandIndex != null && activeEditBandIndex in bandLabels.indices && activeEditBandIndex < localBands.size) {
        NumberInputDialog(
            label = bandLabels[activeEditBandIndex],
            edit =
                SliderEdit(
                    displayValue = localBands[activeEditBandIndex].toDouble(),
                    displayRange = DB_MIN.toDouble()..DB_MAX.toDouble(),
                    decimals = 1,
                    unit = "dB",
                    onCommit = { applyBandChange(activeEditBandIndex, it.toFloat()) },
                ),
            show = editingBandIndex != null,
            onDismiss = { editingBandIndex = null },
            onDismissFinished = {
                if (editingBandIndex == null) mountedBandIndex = null
            },
        )
    }

    if (mountSaveDialog) {
        InputDialog(
            title = stringResource(R.string.preset_save_title),
            initialValue = "",
            confirmLabel = stringResource(android.R.string.ok),
            onConfirm = { name ->
                onPresetAdd(name)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false },
            placeholder = stringResource(R.string.preset_name_hint),
            show = showSaveDialog,
            onDismissFinished = {
                if (!showSaveDialog) mountSaveDialog = false
            },
        )
    }

    var lastDeletePresetId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(deletePresetId) {
        if (deletePresetId != null) lastDeletePresetId = deletePresetId
    }

    lastDeletePresetId?.let { targetId ->
        val targetName =
            presets.find { it.id == targetId }?.let { resolvePresetName(it) }
                ?: stringResource(R.string.label_custom)
        ConfirmDialog(
            title = stringResource(R.string.preset_delete_title),
            body = stringResource(R.string.preset_delete_confirm, targetName),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                onPresetDelete(targetId)
                deletePresetId = null
            },
            onDismiss = { deletePresetId = null },
            show = deletePresetId != null,
            onDismissFinished = {
                if (deletePresetId == null) lastDeletePresetId = null
            },
        )
    }
}
