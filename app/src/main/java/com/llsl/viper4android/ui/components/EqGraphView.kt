package com.llsl.viper4android.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.sp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.EqPreset
import com.llsl.viper4android.effect.BuiltinPresets
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val DB_MIN = -12f
private const val DB_MAX = 12f
private val DB_GRID_LINES = listOf(-12f, -6f, 0f, 6f, 12f)

internal data class EqPlotBounds(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val stepX: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
}

internal fun computeEqPlotBounds(
    totalWidth: Float,
    totalHeight: Float,
    paddingLeft: Float,
    paddingRight: Float,
    paddingTop: Float,
    paddingBottom: Float,
    bandCount: Int,
): EqPlotBounds {
    val right = (totalWidth - paddingRight).coerceAtLeast(paddingLeft + 1f)
    val bottom = (totalHeight - paddingBottom).coerceAtLeast(paddingTop + 1f)
    val graphWidth = (right - paddingLeft).coerceAtLeast(1f)
    val stepX = if (bandCount > 1) graphWidth / (bandCount - 1) else graphWidth
    return EqPlotBounds(
        left = paddingLeft,
        right = right,
        top = paddingTop,
        bottom = bottom,
        stepX = stepX,
    )
}

internal fun eqBandIndexAtX(
    x: Float,
    bounds: EqPlotBounds,
    bandCount: Int,
): Int {
    if (bandCount <= 1) return 0
    return ((x - bounds.left) / bounds.stepX).roundToInt().coerceIn(0, bandCount - 1)
}

internal fun eqDbAtY(
    y: Float,
    bounds: EqPlotBounds,
): Float {
    val fraction = ((y - bounds.top) / bounds.height).coerceIn(0f, 1f)
    val rawDb = DB_MAX - fraction * (DB_MAX - DB_MIN)
    return ((rawDb * 10f).roundToInt() / 10f).coerceIn(DB_MIN, DB_MAX)
}

@Composable
fun EqCurveGraph(
    bands: List<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bandCount: Int = 10,
    clickable: Boolean = true,
    onBandChange: ((Int, Float) -> Unit)? = null,
) {
    EqCurveGraph(
        bandsProvider = { bands },
        onClick = onClick,
        modifier = modifier,
        bandCount = bandCount,
        clickable = clickable,
        onBandChange = onBandChange,
    )
}

@Composable
fun EqCurveGraph(
    bandsProvider: () -> List<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bandCount: Int = 10,
    clickable: Boolean = true,
    onBandChange: ((Int, Float) -> Unit)? = null,
    secondaryBandsProvider: (() -> List<Float>)? = null,
) {
    val freqLabels = BuiltinPresets.eqGraphLabelsForCount(bandCount)
    val primary = MiuixTheme.colorScheme.primary
    val surfaceDark = MiuixTheme.colorScheme.surfaceContainerHighest
    val onSurfaceVariant = MiuixTheme.colorScheme.onSurfaceVariantSummary
    val dividerColor = MiuixTheme.colorScheme.dividerLine
    val outlineColor = MiuixTheme.colorScheme.outline
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var activeBandIndex by remember { mutableIntStateOf(-1) }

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
                        (if (bandCount > 15) UiDimens.GraphLabelSmall else UiDimens.GraphLabel).value.sp.toPx()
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
                textSize =
                    with(density) {
                        UiDimens.GraphLabel.value.sp
                            .toPx()
                    }
                textAlign = Paint.Align.RIGHT
                isAntiAlias = true
                typeface = Typeface.DEFAULT
            }
        }

    val editEqDesc = stringResource(R.string.section_equalizer)
    val interactiveHintDesc = stringResource(R.string.eq_graph_gesture_hint)
    val paddingLeftPx =
        remember(density, dbLabelPaint) {
            with(density) {
                max(UiDimens.ChipHeight.toPx(), dbLabelPaint.measureText("-12") + UiDimens.Large.toPx())
            }
        }
    val paddingRightPx = remember(density) { with(density) { UiDimens.Standard.toPx() } }
    val paddingTopPx = remember(density) { with(density) { UiDimens.IconLarge.toPx() } }
    val paddingBottomPx = remember(density) { with(density) { UiDimens.ChipHeight.toPx() } }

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
                        Modifier
                            .semantics(mergeDescendants = true) {
                                contentDescription = editEqDesc
                            }.clickable(
                                role = Role.Button,
                                onClickLabel = editEqDesc,
                                onClick = onClick,
                            )
                    } else if (onBandChange != null) {
                        Modifier
                            .semantics { contentDescription = interactiveHintDesc }
                            .pointerInput(bandCount, onBandChange, paddingLeftPx) {
                                val bounds =
                                    computeEqPlotBounds(
                                        totalWidth = size.width.toFloat(),
                                        totalHeight = size.height.toFloat(),
                                        paddingLeft = paddingLeftPx,
                                        paddingRight = paddingRightPx,
                                        paddingTop = paddingTopPx,
                                        paddingBottom = paddingBottomPx,
                                        bandCount = bandCount,
                                    )
                                detectTapGestures(
                                    onDoubleTap = { offset ->
                                        val idx = eqBandIndexAtX(offset.x, bounds, bandCount)
                                        onBandChange(idx, 0f)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                )
                            }.pointerInput(bandCount, onBandChange, paddingLeftPx) {
                                val bounds =
                                    computeEqPlotBounds(
                                        totalWidth = size.width.toFloat(),
                                        totalHeight = size.height.toFloat(),
                                        paddingLeft = paddingLeftPx,
                                        paddingRight = paddingRightPx,
                                        paddingTop = paddingTopPx,
                                        paddingBottom = paddingBottomPx,
                                        bandCount = bandCount,
                                    )

                                fun applyDragAt(offset: Offset) {
                                    val idx = eqBandIndexAtX(offset.x, bounds, bandCount)
                                    val db = eqDbAtY(offset.y, bounds)
                                    if (activeBandIndex != idx) {
                                        activeBandIndex = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onBandChange(idx, db)
                                }

                                detectDragGestures(
                                    onDragStart = { offset -> applyDragAt(offset) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        applyDragAt(change.position)
                                    },
                                    onDragEnd = { activeBandIndex = -1 },
                                    onDragCancel = { activeBandIndex = -1 },
                                )
                            }
                    } else {
                        Modifier
                    },
                ),
    ) {
        Spacer(
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val bounds =
                            computeEqPlotBounds(
                                totalWidth = size.width,
                                totalHeight = size.height,
                                paddingLeft = paddingLeftPx,
                                paddingRight = paddingRightPx,
                                paddingTop = paddingTopPx,
                                paddingBottom = paddingBottomPx,
                                bandCount = bandCount,
                            )
                        val paddingLeft = bounds.left
                        val paddingRight = size.width - bounds.right
                        val paddingTop = bounds.top
                        val graphHeight = bounds.height
                        val stepX = bounds.stepX
                        val dbLabelOffsetX = paddingLeft - UiDimens.XSmall.toPx()
                        val dbLabelOffsetY = UiDimens.Mini.toPx()
                        val freqLabelY = size.height - UiDimens.Medium.toPx()
                        val fillBrush =
                            Brush.verticalGradient(
                                colors = listOf(primary.copy(alpha = 0.25f), Color.Transparent),
                                startY = paddingTop,
                                endY = paddingTop + graphHeight,
                            )
                        val curveStroke = Stroke(width = UiDimens.Tiny.toPx())
                        val secondaryCurveStroke =
                            Stroke(
                                width = UiDimens.Tiny.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                            )
                        val secondaryCurveColor = onSurfaceVariant.copy(alpha = 0.7f)
                        val dotRadius = (if (bandCount > 15) UiDimens.Mini else UiDimens.XSmall).toPx()
                        val activeHaloRadius = dotRadius * 2.2f
                        val dbGridYs =
                            FloatArray(DB_GRID_LINES.size) { idx ->
                                val db = DB_GRID_LINES[idx]
                                paddingTop + graphHeight * (1f - (db - DB_MIN) / (DB_MAX - DB_MIN))
                            }
                        val dbGridLabels =
                            Array(DB_GRID_LINES.size) { idx ->
                                val db = DB_GRID_LINES[idx]
                                when {
                                    db > 0f -> "+${db.toInt()}"
                                    db < 0f -> "${db.toInt()}"
                                    else -> "0"
                                }
                            }
                        val points = ArrayList<Offset>(bandCount)
                        val curvePath = Path()
                        val fillPath = Path()
                        val secondaryPoints = ArrayList<Offset>(bandCount)
                        val secondaryCurvePath = Path()

                        onDrawBehind {
                            for (idx in DB_GRID_LINES.indices) {
                                val y = dbGridYs[idx]
                                if (DB_GRID_LINES[idx] == 0f) {
                                    drawLine(
                                        color = outlineColor,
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
                                drawContext.canvas.nativeCanvas.drawText(
                                    dbGridLabels[idx],
                                    dbLabelOffsetX,
                                    y + dbLabelOffsetY,
                                    dbLabelPaint,
                                )
                            }

                            val bands = bandsProvider()
                            val secondaryBands = secondaryBandsProvider?.invoke().orEmpty()
                            if (bands.isEmpty() && secondaryBands.isEmpty()) return@onDrawBehind

                            if (secondaryBands.isNotEmpty()) {
                                secondaryPoints.clear()
                                val secondaryStepX =
                                    if (secondaryBands.size > 1) {
                                        bounds.width / (secondaryBands.size - 1)
                                    } else {
                                        stepX
                                    }
                                for (i in secondaryBands.indices) {
                                    val x = paddingLeft + i * secondaryStepX
                                    val db = secondaryBands[i].coerceIn(DB_MIN, DB_MAX)
                                    val y = paddingTop + graphHeight * (1f - (db - DB_MIN) / (DB_MAX - DB_MIN))
                                    secondaryPoints.add(Offset(x, y))
                                }
                                buildSmoothCurvePath(secondaryPoints, secondaryCurvePath)
                                drawPath(
                                    path = secondaryCurvePath,
                                    color = secondaryCurveColor,
                                    style = secondaryCurveStroke,
                                )
                            }

                            if (bands.isEmpty()) return@onDrawBehind

                            points.clear()
                            for (i in 0 until bandCount) {
                                val x = paddingLeft + i * stepX
                                val db = bands.getOrElse(i) { 0f }.coerceIn(DB_MIN, DB_MAX)
                                val y = paddingTop + graphHeight * (1f - (db - DB_MIN) / (DB_MAX - DB_MIN))
                                points.add(Offset(x, y))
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
                                        freqLabelY,
                                        freqTextPaint,
                                    )
                                }
                            }

                            buildSmoothCurvePath(points, curvePath)
                            fillPath.reset()
                            fillPath.addPath(curvePath)
                            fillPath.lineTo(points.last().x, paddingTop + graphHeight)
                            fillPath.lineTo(points.first().x, paddingTop + graphHeight)
                            fillPath.close()

                            drawPath(path = fillPath, brush = fillBrush)
                            drawPath(path = curvePath, color = primary, style = curveStroke)

                            val highlightedBand = activeBandIndex
                            for (i in points.indices) {
                                val isHighlighted = i == highlightedBand
                                if (isHighlighted) {
                                    drawCircle(
                                        color = primary.copy(alpha = 0.24f),
                                        radius = activeHaloRadius,
                                        center = points[i],
                                    )
                                }
                                drawCircle(
                                    color = primary,
                                    radius = if (isHighlighted) dotRadius * 1.4f else dotRadius,
                                    center = points[i],
                                )
                            }
                        }
                    },
        )
    }
}

private fun buildSmoothCurvePath(
    points: List<Offset>,
    path: Path,
) {
    path.reset()
    val n = points.size
    if (n == 0) return
    path.moveTo(points[0].x, points[0].y)
    if (n == 1) return
    if (n == 2) {
        path.lineTo(points[1].x, points[1].y)
        return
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
    twoPane: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(UiDimens.None),
    scrollModifier: Modifier = Modifier,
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
    val presetNames = presets.map { resolvePresetName(it) }
    val selectedPresetName =
        presets.find { it.id == presetId }?.let { resolvePresetName(it) }
            ?: stringResource(R.string.label_custom)

    val controlsColumn: @Composable (Modifier) -> Unit = { colModifier ->
        Column(modifier = colModifier) {
            EqCurveGraph(
                bandsProvider = { localBands },
                onClick = {},
                clickable = false,
                onBandChange = ::applyBandChange,
                modifier = Modifier.height(UiDimens.EqEditGraphHeight),
                bandCount = bandCount,
            )

            Spacer(modifier = Modifier.height(UiDimens.XSmall))
            Text(
                text = stringResource(R.string.eq_graph_gesture_hint),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = UiDimens.XSmall),
            )
            Spacer(modifier = Modifier.height(UiDimens.Large))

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

            PresetActionButtonsRow(
                canDelete = presetId != null,
                onSave = {
                    mountSaveDialog = true
                    showSaveDialog = true
                },
                onDelete = { deletePresetId = presetId },
                onReset = {
                    for (i in localBands.indices) {
                        localBands[i] = 0f
                    }
                    onReset()
                },
            )
        }
    }

    val bandRowsContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Column(
            modifier =
                contentModifier.padding(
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
                        val bandDbText = String.format(Locale.US, "%.1fdB", localBands[index])
                        Slider(
                            value = localBands[index],
                            onValueChange = { applyBandChange(index, it) },
                            valueRange = DB_MIN..DB_MAX,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .semantics {
                                        contentDescription = label
                                        stateDescription = bandDbText
                                    },
                        )
                        Spacer(modifier = Modifier.width(UiDimens.Medium))
                        Box(
                            modifier =
                                Modifier
                                    .width(UiDimens.ValueColumnWidth)
                                    .defaultMinSize(minHeight = UiDimens.MinTouchTarget)
                                    .squircleClip(UiDimens.Medium)
                                    .semantics {
                                        contentDescription = "$label, $bandDbText"
                                    }.clickable(
                                        role = Role.Button,
                                        onClickLabel = stringResource(R.string.action_edit_value, label),
                                    ) {
                                        mountedBandIndex = index
                                        editingBandIndex = index
                                    },
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Text(
                                text = bandDbText,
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

    if (twoPane) {
        val layoutDirection = LocalLayoutDirection.current
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(UiDimens.Standard),
        ) {
            controlsColumn(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = contentPadding.calculateStartPadding(layoutDirection),
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
            )
            LazyColumn(
                state = listState,
                contentPadding =
                    PaddingValues(
                        end = contentPadding.calculateEndPadding(layoutDirection),
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
                overscrollEffect = null,
                modifier = scrollModifier.weight(1.15f),
            ) {
                item(key = "eq_band_card", contentType = "eq_band_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.defaultColors(),
                    ) {
                        bandRowsContent(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            controlsColumn(Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(UiDimens.Medium))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors(),
            ) {
                if (scrollableBands) {
                    ScrollableDialogBody(
                        modifier = Modifier.heightIn(max = UiDimens.EqBandListMaxHeight),
                    ) {
                        bandRowsContent(Modifier)
                    }
                } else {
                    bandRowsContent(Modifier.fillMaxWidth())
                }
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
