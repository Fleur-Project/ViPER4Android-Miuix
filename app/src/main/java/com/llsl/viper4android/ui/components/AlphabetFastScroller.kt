package com.llsl.viper4android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.llsl.viper4android.R
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.roundToInt

val AlphabetIndexSections: List<Char> = listOf('#') + ('A'..'Z')

internal val AlphabetScrollerRailWidth = 24.dp
internal val AlphabetScrollerContentEndReserve = 20.dp
private val AlphabetScrollerMinSlotHeight = 13.dp
private val AlphabetScrollerBubbleSize = 56.dp

@Immutable
data class AlphabetIndexData<T>(
    val sortedItems: List<T>,
    val sectionFirstIndex: Map<Char, Int>,
    val indexToSection: List<Char>,
)

fun sectionBucketForName(name: String): Char {
    val firstChar = name.trimStart().firstOrNull() ?: return '#'
    val normalized = Normalizer.normalize(firstChar.toString(), Normalizer.Form.NFD)
    for (ch in normalized) {
        if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
        val upper = ch.uppercaseChar()
        return if (upper in 'A'..'Z') upper else '#'
    }
    return '#'
}

fun resolveNearestSection(
    target: Char,
    populatedSections: Set<Char>,
    sections: List<Char> = AlphabetIndexSections,
): Char? {
    if (populatedSections.isEmpty()) return null
    if (target in populatedSections) return target
    val targetIdx = sections.indexOf(target)
    if (targetIdx < 0) return populatedSections.firstOrNull()
    return populatedSections.minByOrNull { section ->
        val idx = sections.indexOf(section)
        if (idx < 0) Int.MAX_VALUE else abs(idx - targetIdx)
    }
}

fun <T> buildAlphabetIndex(
    items: List<T>,
    comparator: Comparator<T>,
    nameSelector: (T) -> String,
): AlphabetIndexData<T> {
    if (items.isEmpty()) {
        return AlphabetIndexData(
            sortedItems = emptyList(),
            sectionFirstIndex = emptyMap(),
            indexToSection = emptyList(),
        )
    }
    val sorted = items.sortedWith(comparator)
    val sectionFirstIndex = LinkedHashMap<Char, Int>()
    val indexToSection = ArrayList<Char>(sorted.size)
    sorted.forEachIndexed { index, item ->
        val bucket = sectionBucketForName(nameSelector(item))
        sectionFirstIndex.putIfAbsent(bucket, index)
        indexToSection.add(bucket)
    }
    return AlphabetIndexData(
        sortedItems = sorted,
        sectionFirstIndex = sectionFirstIndex,
        indexToSection = indexToSection,
    )
}

/**
 * Vertical A–Z / `#` fast-scroll index rail with a Miuix squircle preview bubble.
 * Consumes pointer gestures locally so drags do not trigger parent pager swipes.
 */
@Composable
fun AlphabetFastScroller(
    listState: LazyListState,
    sectionFirstIndex: Map<Char, Int>,
    indexToSection: List<Char>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    sections: List<Char> = AlphabetIndexSections,
    headerCount: Int = 0,
    scrollFirstSectionToTop: Boolean = true,
    onJumpScroll: ((isAtTop: Boolean) -> Unit)? = null,
) {
    if (sectionFirstIndex.isEmpty() || sections.isEmpty()) return

    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val topInset = contentPadding.calculateTopPadding() + UiDimens.Medium
    val bottomInset = contentPadding.calculateBottomPadding() + UiDimens.Medium
    val railEndPadding = (contentPadding.calculateEndPadding(layoutDirection) - UiDimens.Large).coerceAtLeast(UiDimens.XSmall)

    var isDragging by remember { mutableStateOf(false) }
    var dragSection by remember { mutableStateOf<Char?>(null) }
    var dragYOffsetPx by remember { mutableFloatStateOf(0f) }
    var railHeightPx by remember { mutableIntStateOf(0) }

    val scrollSection by remember(indexToSection, listState, headerCount) {
        derivedStateOf {
            val itemIndex = (listState.firstVisibleItemIndex - headerCount).coerceAtLeast(0)
            indexToSection.getOrNull(itemIndex)
        }
    }
    val activeSection = if (isDragging) dragSection ?: scrollSection else scrollSection
    val a11yDescription = stringResource(R.string.preset_fast_scroller_desc)

    val latestSectionFirstIndex by rememberUpdatedState(sectionFirstIndex)
    val latestHeaderCount by rememberUpdatedState(headerCount)
    val latestScrollFirstSectionToTop by rememberUpdatedState(scrollFirstSectionToTop)
    val latestOnJumpScroll by rememberUpdatedState(onJumpScroll)

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxHeight()
                .padding(top = topInset, bottom = bottomInset, end = railEndPadding),
    ) {
        if (maxHeight < UiDimens.MinTouchTarget) return@BoxWithConstraints

        val maxDisplayLabels = (maxHeight / AlphabetScrollerMinSlotHeight).toInt().coerceAtLeast(3)
        val displayIndices =
            remember(sections, maxDisplayLabels) {
                sampleDisplayIndices(sections.size, maxDisplayLabels)
            }
        val bubbleSizePx = with(density) { AlphabetScrollerBubbleSize.roundToPx() }
        val railLabelStyle =
            MiuixTheme.textStyles.footnote2.let { base ->
                remember(base) {
                    base.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

        AnimatedVisibility(
            visible = isDragging && dragSection != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = AlphabetScrollerRailWidth + UiDimens.Large)
                    .offset {
                        val maxY = (railHeightPx - bubbleSizePx).coerceAtLeast(0)
                        val targetY = (dragYOffsetPx - bubbleSizePx / 2f).roundToInt().coerceIn(0, maxY)
                        IntOffset(x = 0, y = targetY)
                    },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(AlphabetScrollerBubbleSize)
                        .shadow(UiDimens.Medium, RoundedCornerShape(UiDimens.Standard))
                        .squircleSurface(
                            color = MiuixTheme.colorScheme.surfaceContainerHigh,
                            cornerRadius = UiDimens.Standard,
                        ),
            ) {
                Text(
                    text = (dragSection ?: ' ').toString(),
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier =
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(AlphabetScrollerRailWidth)
                    .onSizeChanged { railHeightPx = it.height }
                    .semantics {
                        contentDescription = a11yDescription
                        activeSection?.let { stateDescription = it.toString() }
                    }.pointerInput(sections, railHeightPx) {
                        var lastDispatchedSection: Char? = null

                        fun dispatchAt(
                            rawY: Float,
                            triggerHaptic: Boolean,
                        ) {
                            val height = railHeightPx.toFloat().coerceAtLeast(1f)
                            val clampedY = rawY.coerceIn(0f, height)
                            dragYOffsetPx = clampedY
                            val slot = ((clampedY / height) * sections.size).toInt().coerceIn(0, sections.lastIndex)
                            val currentSections = latestSectionFirstIndex
                            val resolved = resolveNearestSection(sections[slot], currentSections.keys, sections) ?: return
                            if (resolved != lastDispatchedSection) {
                                lastDispatchedSection = resolved
                                dragSection = resolved
                                if (triggerHaptic) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                val targetIndex = currentSections[resolved] ?: return
                                val jumpToTop = targetIndex == 0 && latestScrollFirstSectionToTop
                                val scrollTarget = if (jumpToTop) 0 else targetIndex + latestHeaderCount
                                latestOnJumpScroll?.invoke(jumpToTop)
                                scope.launch {
                                    listState.scrollToItem(scrollTarget)
                                }
                            }
                        }

                        fun resetDragState() {
                            isDragging = false
                            dragSection = null
                            lastDispatchedSection = null
                        }

                        detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                                isDragging = true
                                lastDispatchedSection = null
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                dispatchAt(startOffset.y, triggerHaptic = false)
                            },
                            onDragEnd = ::resetDragState,
                            onDragCancel = ::resetDragState,
                            onDrag = { change, _ ->
                                change.consume()
                                dispatchAt(change.position.y, triggerHaptic = true)
                            },
                        )
                    },
        ) {
            displayIndices.forEach { sectionIdx ->
                val sectionChar = sections[sectionIdx]
                val isPopulated = sectionChar in sectionFirstIndex
                val isActive = sectionChar == activeSection
                val textColor =
                    when {
                        isActive -> MiuixTheme.colorScheme.primary
                        isPopulated -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                        else -> MiuixTheme.colorScheme.disabledOnSurface
                    }
                Text(
                    text = sectionChar.toString(),
                    style = railLabelStyle,
                    color = textColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun sampleDisplayIndices(
    total: Int,
    maxCount: Int,
): List<Int> {
    if (total <= maxCount) return (0 until total).toList()
    if (maxCount <= 1) return listOf(0)
    val last = total - 1
    return List(maxCount) { step ->
        ((step.toFloat() / (maxCount - 1)) * last).roundToInt()
    }.distinct()
}
