package com.llsl.viper4android.ui.screens.home

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.DrawerListHandle
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val MaxReorderViewportHeight = 420.dp
private val MinReorderViewportHeight = 200.dp
private val DragAutoScrollEdgeThreshold = 56.dp
private val DragAutoScrollStep = 12.dp

@Composable
fun QuickControlsCustomizeSheet(
    show: Boolean,
    initialSelectedKeys: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val backdrop = LocalViperBackdrop.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var draftSelectedKeys by remember {
        mutableStateOf(QuickControlsCatalog.sanitizeKeys(initialSelectedKeys))
    }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val currentDraftKeys by rememberUpdatedState(draftSelectedKeys)

    LaunchedEffect(show) {
        if (show) {
            draftSelectedKeys = QuickControlsCatalog.sanitizeKeys(initialSelectedKeys)
            draggingKey = null
            dragOffsetY = 0f
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(draggingKey, density) {
        val activeKey = draggingKey ?: return@LaunchedEffect
        val edgeThresholdPx = with(density) { DragAutoScrollEdgeThreshold.toPx() }
        val maxScrollStepPx = with(density) { DragAutoScrollStep.toPx() }
        while (isActive && draggingKey == activeKey) {
            val info = listState.layoutInfo
            val currentInfo = info.visibleItemsInfo.firstOrNull { it.key == "selected:$activeKey" }
            if (currentInfo != null) {
                val itemTop = currentInfo.offset + dragOffsetY
                val itemBottom = itemTop + currentInfo.size
                val viewportStart = info.viewportStartOffset.toFloat()
                val viewportEnd = info.viewportEndOffset.toFloat()
                val delta =
                    when {
                        itemTop < viewportStart + edgeThresholdPx && listState.canScrollBackward -> -maxScrollStepPx
                        itemBottom > viewportEnd - edgeThresholdPx && listState.canScrollForward -> maxScrollStepPx
                        else -> 0f
                    }
                if (delta != 0f) {
                    val consumed = listState.scrollBy(delta)
                    if (consumed != 0f) {
                        dragOffsetY += consumed
                        handleQuickControlDragSwap(
                            listState = listState,
                            activeKey = activeKey,
                            currentKeys = currentDraftKeys,
                            dragOffsetY = dragOffsetY,
                            onSwap = { nextKeys, adjustedOffsetY ->
                                draftSelectedKeys = nextKeys
                                dragOffsetY = adjustedOffsetY
                            },
                        )
                    }
                }
            }
            delay(16L)
        }
    }

    val isDefault = draftSelectedKeys == QuickControlsCatalog.DEFAULT_KEYS
    val selectedItems =
        remember(draftSelectedKeys) {
            QuickControlsCatalog.resolveItems(draftSelectedKeys)
        }
    val availableItems =
        remember(draftSelectedKeys) {
            val selectedSet = draftSelectedKeys.toSet()
            QuickControlsCatalog.all.filter { it.key !in selectedSet }
        }

    fun swapItems(
        fromIndex: Int,
        toIndex: Int,
    ) {
        if (fromIndex == toIndex) return
        if (fromIndex !in draftSelectedKeys.indices || toIndex !in draftSelectedKeys.indices) return
        draftSelectedKeys =
            draftSelectedKeys.toMutableList().apply {
                add(toIndex, removeAt(fromIndex))
            }
    }

    GlassBottomSheet(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = backdrop,
        progressiveBlur = true,
        enableNestedScroll = draggingKey == null,
        title = stringResource(R.string.home_quick_controls_customize_title),
        startAction = {
            GlassIconButton(onClick = onDismissRequest) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription = stringResource(R.string.action_close),
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                )
            }
        },
        endAction = {
            GlassIconButton(
                onClick = {
                    onConfirm(draftSelectedKeys)
                    onDismissRequest()
                },
            ) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Ok,
                    contentDescription = stringResource(R.string.action_save),
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                )
            }
        },
        headerBottomContent = {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiDimens.Standard),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        if (draftSelectedKeys.size == 1) {
                            stringResource(R.string.home_quick_controls_min_hint)
                        } else {
                            stringResource(R.string.home_quick_controls_count, draftSelectedKeys.size)
                        },
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(R.string.action_reset),
                    onClick = {
                        draggingKey = null
                        dragOffsetY = 0f
                        draftSelectedKeys = QuickControlsCatalog.DEFAULT_KEYS
                    },
                    enabled = !isDefault,
                    colors =
                        ButtonDefaults.textButtonColors(
                            color = Color.Transparent,
                            disabledColor = Color.Transparent,
                            textColor = MiuixTheme.colorScheme.primary,
                            disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                        ),
                    minWidth = UiDimens.None,
                    minHeight = UiDimens.MinTouchTarget,
                    insideMargin = PaddingValues(horizontal = UiDimens.Medium, vertical = UiDimens.Small),
                    textStyle = MiuixTheme.textStyles.footnote1,
                )
            }
        },
        scrollOffset = {
            when {
                listState.layoutInfo.totalItemsCount == 0 -> 0f
                listState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                else -> listState.firstVisibleItemScrollOffset.toFloat()
            }
        },
        onDismissFinished = onDismissFinished,
    ) { sheetPadding ->
        val containerHeightPx = LocalWindowInfo.current.containerSize.height
        val windowHeightDp = with(LocalDensity.current) { containerHeightPx.toDp() }
        val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val topPadding = sheetPadding.calculateTopPadding()
        val maxListHeight =
            (
                (windowHeightDp * 0.65f)
                    .coerceIn(MinReorderViewportHeight, MaxReorderViewportHeight) + topPadding
            ).coerceAtMost(windowHeightDp * 0.85f)
        val bottomPadding = maxOf(sheetPadding.calculateBottomPadding(), navBottomInset) + UiDimens.Standard
        val canUncheck = draftSelectedKeys.size > 1

        CompositionLocalProvider(LocalOverscrollFactory provides null) {
            LazyColumn(
                state = listState,
                overscrollEffect = null,
                contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight)
                        .scrollEndHaptic()
                        .overScrollVertical(),
            ) {
                item(key = "selected_header", contentType = "section_header") {
                    DialogSectionLabel(label = stringResource(R.string.home_quick_controls_selected))
                }

                itemsIndexed(
                    items = selectedItems,
                    key = { _, item -> "selected:${item.key}" },
                    contentType = { _, _ -> "selected_control" },
                ) { index, item ->
                    val isDragged = draggingKey == item.key
                    SelectedQuickControlRow(
                        item = item,
                        canUncheck = canUncheck,
                        canMoveUp = index > 0,
                        canMoveDown = index < selectedItems.lastIndex,
                        isDragged = isDragged,
                        dragOffsetY = if (isDragged) dragOffsetY else 0f,
                        onToggle = {
                            if (canUncheck) {
                                draftSelectedKeys = draftSelectedKeys.filterNot { it == item.key }
                            }
                        },
                        onMoveUp = { swapItems(index, index - 1) },
                        onMoveDown = { swapItems(index, index + 1) },
                        onDragStart = {
                            draggingKey = item.key
                            dragOffsetY = 0f
                        },
                        onDragDelta = { deltaY, triggerSwapHaptic ->
                            dragOffsetY += deltaY
                            handleQuickControlDragSwap(
                                listState = listState,
                                activeKey = item.key,
                                currentKeys = draftSelectedKeys,
                                dragOffsetY = dragOffsetY,
                                onSwap = { nextKeys, adjustedOffsetY ->
                                    draftSelectedKeys = nextKeys
                                    dragOffsetY = adjustedOffsetY
                                    triggerSwapHaptic()
                                },
                            )
                        },
                        onDragEnd = {
                            draggingKey = null
                            dragOffsetY = 0f
                        },
                        modifier =
                            if (isDragged) {
                                Modifier.padding(bottom = UiDimens.Medium)
                            } else {
                                Modifier
                                    .animateItem()
                                    .padding(bottom = UiDimens.Medium)
                            },
                    )
                }

                if (availableItems.isNotEmpty()) {
                    item(key = "available_header", contentType = "section_header") {
                        DialogSectionLabel(label = stringResource(R.string.home_quick_controls_available))
                    }
                    item(key = "available_card", contentType = "available_card") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column {
                                availableItems.forEachIndexed { idx, item ->
                                    AvailableQuickControlRow(
                                        item = item,
                                        onAdd = {
                                            if (item.key !in draftSelectedKeys) {
                                                draftSelectedKeys = draftSelectedKeys + item.key
                                            }
                                        },
                                    )
                                    if (idx != availableItems.lastIndex) {
                                        RowDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private inline fun handleQuickControlDragSwap(
    listState: LazyListState,
    activeKey: String,
    currentKeys: List<String>,
    dragOffsetY: Float,
    onSwap: (nextKeys: List<String>, adjustedOffsetY: Float) -> Unit,
) {
    val visibleItems = listState.layoutInfo.visibleItemsInfo
    val currentInfo = visibleItems.firstOrNull { it.key == "selected:$activeKey" } ?: return
    val currentIndex = currentKeys.indexOf(activeKey)
    if (currentIndex < 0) return

    val currentCenter = currentInfo.offset + dragOffsetY + currentInfo.size / 2f
    if (currentIndex > 0) {
        val prevInfo = visibleItems.firstOrNull { it.key == "selected:${currentKeys[currentIndex - 1]}" }
        if (prevInfo != null && currentCenter < prevInfo.offset + prevInfo.size / 2f) {
            val nextKeys =
                currentKeys.toMutableList().apply {
                    add(currentIndex - 1, removeAt(currentIndex))
                }
            onSwap(nextKeys, dragOffsetY + (currentInfo.offset - prevInfo.offset))
            return
        }
    }
    if (currentIndex < currentKeys.lastIndex) {
        val nextInfo = visibleItems.firstOrNull { it.key == "selected:${currentKeys[currentIndex + 1]}" }
        if (nextInfo != null && currentCenter > nextInfo.offset + nextInfo.size / 2f) {
            val nextKeys =
                currentKeys.toMutableList().apply {
                    add(currentIndex + 1, removeAt(currentIndex))
                }
            onSwap(nextKeys, dragOffsetY - (nextInfo.offset - currentInfo.offset))
        }
    }
}

@Composable
private fun SelectedQuickControlRow(
    item: QuickControlItem,
    canUncheck: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isDragged: Boolean,
    dragOffsetY: Float,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (deltaY: Float, triggerSwapHaptic: () -> Unit) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val label = stringResource(item.labelRes)
    val categoryLabel = stringResource(item.category.labelRes)
    val moveUpLabel = stringResource(R.string.action_move_up)
    val moveDownLabel = stringResource(R.string.action_move_down)
    val dragHandleDesc = stringResource(R.string.home_quick_controls_drag_handle, label)

    GlassCard(
        holdDownState = isDragged,
        modifier =
            modifier
                .fillMaxWidth()
                .zIndex(if (isDragged) 1f else 0f)
                .graphicsLayer {
                    translationY = dragOffsetY
                    if (isDragged) {
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                }.semantics {
                    val actions = mutableListOf<CustomAccessibilityAction>()
                    if (canMoveUp) {
                        actions +=
                            CustomAccessibilityAction(moveUpLabel) {
                                onMoveUp()
                                true
                            }
                    }
                    if (canMoveDown) {
                        actions +=
                            CustomAccessibilityAction(moveDownLabel) {
                                onMoveDown()
                                true
                            }
                    }
                    customActions = actions
                },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = true,
                        enabled = canUncheck,
                        role = Role.Checkbox,
                        onValueChange = { onToggle() },
                    ).padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                state = ToggleableState.On,
                onClick = null,
                enabled = canUncheck,
            )
            Spacer(modifier = Modifier.width(UiDimens.Large))
            Symbol(
                symbol = item.symbol,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiDimens.IconMedium),
            )
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = categoryLabel,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(UiDimens.MinTouchTarget)
                        .semantics {
                            contentDescription = dragHandleDesc
                            role = Role.Button
                        }.pointerInput(item.key) {
                            detectDragGestures(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDragStart()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount.y) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = onDragEnd,
                                onDragCancel = onDragEnd,
                            )
                        },
            ) {
                Symbol(
                    symbol = MiuixIcons.Symbol.DrawerListHandle,
                    contentDescription = null,
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(UiDimens.IconMedium),
                )
            }
        }
    }
}

@Composable
private fun AvailableQuickControlRow(
    item: QuickControlItem,
    onAdd: () -> Unit,
) {
    val label = stringResource(item.labelRes)
    val categoryLabel = stringResource(item.category.labelRes)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = false,
                    role = Role.Checkbox,
                    onValueChange = { onAdd() },
                ).padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            state = ToggleableState.Off,
            onClick = null,
        )
        Spacer(modifier = Modifier.width(UiDimens.Large))
        Symbol(
            symbol = item.symbol,
            contentDescription = null,
            weight = SymbolWeights.Medium,
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            modifier = Modifier.size(UiDimens.IconMedium),
        )
        Spacer(modifier = Modifier.width(UiDimens.Medium))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = categoryLabel,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
