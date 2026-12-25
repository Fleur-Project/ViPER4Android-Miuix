package com.llsl.viper4android.ui.screens.home

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.llsl.viper4android.R
import com.llsl.viper4android.audio.AudioDevice
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.UiDimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.DrawerListHandle
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val MaxFavoriteViewportHeight = 420.dp
private val MinFavoriteViewportHeight = 200.dp
private val FavoriteAutoScrollEdgeThreshold = 56.dp
private val FavoriteAutoScrollStep = 12.dp

@Immutable
private data class FavoriteOutputOption(
    val deviceId: String,
    val label: String,
)

@Composable
fun FavoriteOrderSheet(
    show: Boolean,
    activeDeviceId: String,
    activeDeviceName: String,
    devices: List<DeviceSettings>,
    favorites: List<Preset>,
    initialOrders: Map<String, List<Long>>,
    onConfirm: (Map<String, List<Long>>) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val backdrop = LocalViperBackdrop.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val speakerLabel = AudioDevice.DEFAULT_SPEAKER.name

    val outputs =
        remember(activeDeviceId, activeDeviceName, devices, speakerLabel) {
            val resolvedActiveId = activeDeviceId.ifBlank { AudioDevice.ID_SPEAKER }
            val activeFromDb = devices.firstOrNull { it.deviceId == resolvedActiveId }
            val activeLabel = activeFromDb?.deviceName ?: activeDeviceName.ifBlank { speakerLabel }
            buildList {
                add(FavoriteOutputOption(deviceId = resolvedActiveId, label = activeLabel))
                devices
                    .asSequence()
                    .filter { it.deviceId != resolvedActiveId }
                    .sortedByDescending { it.lastConnected }
                    .forEach { device ->
                        add(FavoriteOutputOption(deviceId = device.deviceId, label = device.deviceName))
                    }
            }
        }

    var selectedDeviceId by remember {
        mutableStateOf(outputs.first().deviceId)
    }
    var draftOrders by remember { mutableStateOf<Map<String, List<Long>>>(emptyMap()) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(show) {
        if (show) {
            selectedDeviceId = outputs.first().deviceId
            draftOrders = emptyMap()
            draggingId = null
            dragOffsetY = 0f
            listState.scrollToItem(0)
        }
    }

    val activeOutputIndex =
        outputs.indexOfFirst { it.deviceId == selectedDeviceId }.coerceAtLeast(0)
    val effectiveDeviceId = outputs[activeOutputIndex].deviceId
    val effectiveOrderIds =
        draftOrders[effectiveDeviceId] ?: initialOrders[effectiveDeviceId].orEmpty()
    val orderedFavorites =
        remember(favorites, effectiveOrderIds) {
            FavoriteRotation.resolve(favorites, effectiveOrderIds)
        }
    val hasCustomOrder = effectiveOrderIds.isNotEmpty()
    val currentOrderedIds by rememberUpdatedState(orderedFavorites.map { it.id })

    fun updateCurrentOrder(nextIds: List<Long>) {
        draftOrders = draftOrders + (effectiveDeviceId to nextIds)
    }

    fun swapItems(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val ids = orderedFavorites.map { it.id }
        if (fromIndex == toIndex) return
        if (fromIndex !in ids.indices || toIndex !in ids.indices) return
        val nextIds =
            ids.toMutableList().apply {
                add(toIndex, removeAt(fromIndex))
            }
        updateCurrentOrder(nextIds)
    }

    LaunchedEffect(draggingId, density) {
        val activeId = draggingId ?: return@LaunchedEffect
        val edgeThresholdPx = with(density) { FavoriteAutoScrollEdgeThreshold.toPx() }
        val maxScrollStepPx = with(density) { FavoriteAutoScrollStep.toPx() }
        while (isActive && draggingId == activeId) {
            val info = listState.layoutInfo
            val currentInfo = info.visibleItemsInfo.firstOrNull { it.key == "fav:$activeId" }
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
                        handleFavoriteDragSwap(
                            listState = listState,
                            activeId = activeId,
                            currentIds = currentOrderedIds,
                            dragOffsetY = dragOffsetY,
                            onSwap = { nextIds, adjustedOffsetY ->
                                updateCurrentOrder(nextIds)
                                dragOffsetY = adjustedOffsetY
                            },
                        )
                    }
                }
            }
            delay(16L)
        }
    }

    GlassBottomSheet(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = backdrop,
        progressiveBlur = true,
        enableNestedScroll = draggingId == null,
        title = stringResource(R.string.home_favorites_order_title),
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
                    if (draftOrders.isNotEmpty()) {
                        onConfirm(draftOrders)
                    }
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
            Column(modifier = Modifier.fillMaxWidth()) {
                if (outputs.size > 1) {
                    GlassScrollableTabRow(
                        tabs = remember(outputs) { outputs.map { it.label } },
                        selectedIndex = activeOutputIndex,
                        onSelect = { index ->
                            draggingId = null
                            dragOffsetY = 0f
                            selectedDeviceId = outputs[index].deviceId
                        },
                        backdrop = null,
                        surfaceAlpha = 0f,
                        contentPadding = PaddingValues(horizontal = UiDimens.Standard),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(UiDimens.XSmall))
                } else {
                    Text(
                        text = outputs.first().label,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = UiDimens.Standard),
                    )
                }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = UiDimens.Standard),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text =
                            stringResource(
                                if (hasCustomOrder) {
                                    R.string.home_favorites_order_custom
                                } else {
                                    R.string.home_favorites_order_default
                                },
                            ),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = stringResource(R.string.action_reset),
                        onClick = {
                            draggingId = null
                            dragOffsetY = 0f
                            draftOrders = draftOrders + (effectiveDeviceId to emptyList())
                        },
                        enabled = hasCustomOrder,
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
                    .coerceIn(MinFavoriteViewportHeight, MaxFavoriteViewportHeight) + topPadding
            ).coerceAtMost(windowHeightDp * 0.85f)
        val bottomPadding = maxOf(sheetPadding.calculateBottomPadding(), navBottomInset) + UiDimens.Standard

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
                item(key = "order_hint", contentType = "order_hint") {
                    Text(
                        text =
                            stringResource(
                                if (orderedFavorites.size < 2) {
                                    R.string.home_favorites_order_min_hint
                                } else {
                                    R.string.home_favorites_order_hint
                                },
                            ),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = UiDimens.Standard)
                                .padding(bottom = UiDimens.Medium),
                    )
                }

                itemsIndexed(
                    items = orderedFavorites,
                    key = { _, preset -> "fav:${preset.id}" },
                    contentType = { _, _ -> "favorite_order_row" },
                ) { index, preset ->
                    val isDragged = draggingId == preset.id
                    FavoriteOrderRow(
                        preset = preset,
                        position = index + 1,
                        canReorder = orderedFavorites.size >= 2,
                        canMoveUp = index > 0,
                        canMoveDown = index < orderedFavorites.lastIndex,
                        isDragged = isDragged,
                        dragOffsetY = if (isDragged) dragOffsetY else 0f,
                        onMoveUp = { swapItems(index, index - 1) },
                        onMoveDown = { swapItems(index, index + 1) },
                        onDragStart = {
                            draggingId = preset.id
                            dragOffsetY = 0f
                        },
                        onDragDelta = { deltaY, triggerSwapHaptic ->
                            dragOffsetY += deltaY
                            handleFavoriteDragSwap(
                                listState = listState,
                                activeId = preset.id,
                                currentIds = currentOrderedIds,
                                dragOffsetY = dragOffsetY,
                                onSwap = { nextIds, adjustedOffsetY ->
                                    updateCurrentOrder(nextIds)
                                    dragOffsetY = adjustedOffsetY
                                    triggerSwapHaptic()
                                },
                            )
                        },
                        onDragEnd = {
                            draggingId = null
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
            }
        }
    }
}

private inline fun handleFavoriteDragSwap(
    listState: LazyListState,
    activeId: Long,
    currentIds: List<Long>,
    dragOffsetY: Float,
    onSwap: (nextIds: List<Long>, adjustedOffsetY: Float) -> Unit,
) {
    val visibleItems = listState.layoutInfo.visibleItemsInfo
    val currentInfo = visibleItems.firstOrNull { it.key == "fav:$activeId" } ?: return
    val currentIndex = currentIds.indexOf(activeId)
    if (currentIndex < 0) return

    val currentCenter = currentInfo.offset + dragOffsetY + currentInfo.size / 2f
    if (currentIndex > 0) {
        val prevInfo = visibleItems.firstOrNull { it.key == "fav:${currentIds[currentIndex - 1]}" }
        if (prevInfo != null && currentCenter < prevInfo.offset + prevInfo.size / 2f) {
            val nextIds =
                currentIds.toMutableList().apply {
                    add(currentIndex - 1, removeAt(currentIndex))
                }
            onSwap(nextIds, dragOffsetY + (currentInfo.offset - prevInfo.offset))
            return
        }
    }
    if (currentIndex < currentIds.lastIndex) {
        val nextInfo = visibleItems.firstOrNull { it.key == "fav:${currentIds[currentIndex + 1]}" }
        if (nextInfo != null && currentCenter > nextInfo.offset + nextInfo.size / 2f) {
            val nextIds =
                currentIds.toMutableList().apply {
                    add(currentIndex + 1, removeAt(currentIndex))
                }
            onSwap(nextIds, dragOffsetY - (nextInfo.offset - currentInfo.offset))
        }
    }
}

@Composable
private fun FavoriteOrderRow(
    preset: Preset,
    position: Int,
    canReorder: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isDragged: Boolean,
    dragOffsetY: Float,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (deltaY: Float, triggerSwapHaptic: () -> Unit) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val moveUpLabel = stringResource(R.string.action_move_up)
    val moveDownLabel = stringResource(R.string.action_move_down)
    val dragHandleDesc = stringResource(R.string.home_quick_controls_drag_handle, preset.name)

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
                    .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = position.toString(),
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.width(UiDimens.IconLarge),
            )
            Symbol(
                symbol = MiuixIcons.Symbol.FavoritesFill,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiDimens.IconMedium),
            )
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Text(
                text = preset.name,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (canReorder) {
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(UiDimens.MinTouchTarget)
                            .semantics {
                                contentDescription = dragHandleDesc
                                role = Role.Button
                            }.pointerInput(preset.id) {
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
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(UiDimens.IconLarge),
                    )
                }
            }
        }
    }
}
