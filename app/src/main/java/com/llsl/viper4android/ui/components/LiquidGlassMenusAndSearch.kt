package com.llsl.viper4android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.llsl.viper4android.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils
import kotlin.math.roundToInt

private val LiquidMenuCornerRadius = 18.dp
private val LiquidMenuMinWidth = 184.dp
private val LiquidMenuMaxWidth = 280.dp
private val LiquidMenuMaxHeight = 360.dp
private val LiquidMenuMargin = 12.dp
private val LiquidMenuBlurRadius = 10.dp
private val LiquidMenuLensSize = 14.dp
private val LiquidMenuShadowRadius = 20.dp
private val LiquidSearchBarBlurRadius = 10.dp
private val LiquidSearchBarLensSize = 16.dp

/**
 * Dropdown preference row opening a Liquid Glass menu inside [MiuixPopupUtils.PopupLayout] when
 * [LocalViperLiquidOverlayBackdrop] is active, otherwise delegating to Miuix [GlassDropdownPreference].
 */
@Composable
fun ViperGlassDropdownPreference(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    backdrop: Backdrop?,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showValue: Boolean = true,
    summary: String? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
) {
    val liquidBackdrop = LocalViperLiquidOverlayBackdrop.current
    if (liquidBackdrop == null) {
        GlassDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            backdrop = backdrop,
            modifier = modifier,
            enabled = enabled,
            showValue = showValue,
            summary = summary,
            insideMargin = insideMargin,
            onSelectedIndexChange = onSelectedIndexChange,
        )
        return
    }

    val visibleState = remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    val selectedLabel = if (showValue) items.getOrNull(selectedIndex) else null

    BasicComponent(
        title = title,
        summary = summary,
        enabled = enabled,
        insideMargin = insideMargin,
        endActions = {
            if (!selectedLabel.isNullOrEmpty()) {
                Text(
                    text = selectedLabel,
                    style = MiuixTheme.textStyles.body2,
                    color =
                        if (enabled) {
                            MiuixTheme.colorScheme.onSurfaceVariantActions
                        } else {
                            MiuixTheme.colorScheme.disabledOnSurface
                        },
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = UiDimens.ValueColumnWidth * 2),
                )
                Spacer(modifier = Modifier.width(UiDimens.Compact))
            }
            DropdownArrowEndAction(
                actionColor =
                    if (enabled) {
                        MiuixTheme.colorScheme.onSurfaceVariantActions
                    } else {
                        MiuixTheme.colorScheme.disabledOnSurface
                    },
            )
        },
        onClick = {
            if (enabled && items.isNotEmpty()) {
                visibleState.value = true
            }
        },
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInWindow() },
    )

    LiquidAnchoredMenuPopup(
        visibleState = visibleState,
        anchorBounds = anchorBounds,
        liquidBackdrop = liquidBackdrop,
        alignEnd = true,
        onDismiss = { visibleState.value = false },
    ) {
        items.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            LiquidMenuItemRow(
                text = label,
                summary = null,
                selected = isSelected,
                enabled = true,
                role = Role.RadioButton,
                icon = null,
                onClick = {
                    visibleState.value = false
                    onSelectedIndexChange(index)
                },
            )
            if (index != items.lastIndex) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = UiDimens.Large))
            }
        }
    }
}

/**
 * Icon-anchored dropdown menu rendered with Kyant's Liquid Glass refraction inside
 * [MiuixPopupUtils.PopupLayout] when [LocalViperLiquidOverlayBackdrop] is active, otherwise
 * delegating directly to Miuix [GlassIconDropdownMenu].
 */
@Composable
fun BoxScope.ViperGlassIconDropdownMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    anchorBounds: Rect,
    anchorContent: @Composable () -> Unit,
    entries: List<DropdownEntry>,
    backdrop: Backdrop?,
    collapseOnSelection: Boolean = true,
) {
    val liquidBackdrop = LocalViperLiquidOverlayBackdrop.current
    if (liquidBackdrop == null) {
        GlassIconDropdownMenu(
            show = show,
            onDismissRequest = onDismissRequest,
            anchor = anchor,
            anchorContent = anchorContent,
            entries = entries,
            backdrop = backdrop,
            collapseOnSelection = collapseOnSelection,
        )
        return
    }

    val visibleState = remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        visibleState.value = show
    }

    LiquidAnchoredMenuPopup(
        visibleState = visibleState,
        anchorBounds = anchorBounds,
        liquidBackdrop = liquidBackdrop,
        alignEnd = true,
        onDismiss = onDismissRequest,
    ) {
        entries.forEachIndexed { entryIndex, entry ->
            entry.items.forEachIndexed { itemIndex, item ->
                LiquidMenuItemRow(
                    text = item.text,
                    summary = item.summary,
                    selected = item.selected,
                    enabled = entry.enabled && item.enabled,
                    role = Role.Button,
                    icon = item.icon,
                    onClick = {
                        item.onClick?.invoke()
                        if (collapseOnSelection) {
                            onDismissRequest()
                        }
                    },
                )
                if (itemIndex != entry.items.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = UiDimens.Large))
                }
            }
            if (entryIndex != entries.lastIndex) {
                HorizontalDivider(modifier = Modifier.padding(vertical = UiDimens.XSmall))
            }
        }
    }
}

@Composable
private fun LiquidAnchoredMenuPopup(
    visibleState: androidx.compose.runtime.MutableState<Boolean>,
    anchorBounds: Rect,
    liquidBackdrop: LayerBackdrop,
    alignEnd: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val panelTint = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.62f else 0.84f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.4f else 0.16f)
    val density = LocalDensity.current

    MiuixPopupUtils.PopupLayout(
        visible = visibleState,
        enterTransition =
            fadeIn(tween(150)) +
                scaleIn(
                    animationSpec = tween(180),
                    initialScale = 0.9f,
                    transformOrigin = if (alignEnd) TransformOrigin(1f, 0f) else TransformOrigin(0f, 0f),
                ),
        exitTransition =
            fadeOut(tween(120)) +
                scaleOut(
                    animationSpec = tween(140),
                    targetScale = 0.92f,
                    transformOrigin = if (alignEnd) TransformOrigin(1f, 0f) else TransformOrigin(0f, 0f),
                ),
        enableWindowDim = false,
        enableBackHandler = true,
        renderInRootScaffold = true,
    ) {
        val backState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = backState,
            isBackEnabled = visibleState.value,
            onBackCompleted = onDismiss,
        )
        var popupOrigin by remember { mutableStateOf(Offset.Zero) }
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { popupOrigin = it.positionInWindow() }
                    .pointerInput(onDismiss) {
                        detectTapGestures { onDismiss() }
                    },
        ) {
            val localBounds =
                if (anchorBounds.width > 0f || anchorBounds.height > 0f) {
                    anchorBounds.translate(-popupOrigin)
                } else {
                    anchorBounds
                }
            val marginPx = with(density) { LiquidMenuMargin.roundToPx() }
            val maxMenuWidthPx = with(density) { LiquidMenuMaxWidth.roundToPx() }
            val containerWidthPx = with(density) { maxWidth.roundToPx() }
            val containerHeightPx = with(density) { maxHeight.roundToPx() }
            val targetX =
                if (localBounds.width > 0f) {
                    if (alignEnd) {
                        (localBounds.right.roundToInt() - maxMenuWidthPx)
                            .coerceIn(marginPx, (containerWidthPx - maxMenuWidthPx - marginPx).coerceAtLeast(marginPx))
                    } else {
                        localBounds.left
                            .roundToInt()
                            .coerceIn(marginPx, (containerWidthPx - maxMenuWidthPx - marginPx).coerceAtLeast(marginPx))
                    }
                } else {
                    (containerWidthPx - maxMenuWidthPx - marginPx).coerceAtLeast(marginPx)
                }
            val approxMaxHeightPx = with(density) { LiquidMenuMaxHeight.roundToPx() }
            val preferredY =
                if (localBounds.height > 0f) {
                    val below = localBounds.bottom.roundToInt() + with(density) { UiDimens.Small.roundToPx() }
                    if (below + approxMaxHeightPx > containerHeightPx - marginPx && localBounds.top > approxMaxHeightPx) {
                        (localBounds.top.roundToInt() - approxMaxHeightPx).coerceAtLeast(marginPx)
                    } else {
                        below.coerceIn(marginPx, (containerHeightPx - marginPx * 4).coerceAtLeast(marginPx))
                    }
                } else {
                    marginPx
                }

            Box(
                contentAlignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
                modifier =
                    Modifier
                        .offset { IntOffset(x = targetX, y = preferredY) }
                        .width(LiquidMenuMaxWidth),
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(min = LiquidMenuMinWidth, max = LiquidMenuMaxWidth)
                            .heightIn(max = LiquidMenuMaxHeight)
                            .drawBackdrop(
                                backdrop = liquidBackdrop,
                                shape = { RoundedCornerShape(LiquidMenuCornerRadius) },
                                effects = {
                                    vibrancy()
                                    blur(LiquidMenuBlurRadius.toPx())
                                    lens(LiquidMenuLensSize.toPx(), LiquidMenuLensSize.toPx())
                                },
                                highlight = { Highlight.Default.copy(alpha = if (isDark) 0.48f else 0.78f) },
                                shadow = { Shadow(radius = LiquidMenuShadowRadius, color = shadowColor) },
                                onDrawSurface = { drawRect(panelTint) },
                            ).pointerInput(Unit) {
                                detectTapGestures {}
                            }.verticalScroll(rememberScrollState()),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun LiquidMenuItemRow(
    text: String,
    summary: String?,
    selected: Boolean,
    enabled: Boolean,
    role: Role,
    icon: (@Composable (Modifier) -> Unit)?,
    onClick: () -> Unit,
) {
    val contentColor =
        when {
            !enabled -> MiuixTheme.colorScheme.disabledOnSurface
            selected -> MiuixTheme.colorScheme.primary
            else -> MiuixTheme.colorScheme.onSurface
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = UiDimens.MinTouchTarget)
                .clickable(enabled = enabled, role = role, onClick = onClick)
                .semantics { this.selected = selected }
                .padding(horizontal = UiDimens.Large, vertical = UiDimens.Medium),
    ) {
        if (icon != null) {
            icon(Modifier.size(UiDimens.IconMedium))
            Spacer(modifier = Modifier.width(UiDimens.Medium))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                style = MiuixTheme.textStyles.body2,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!summary.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(UiDimens.Tiny))
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Symbol(
                symbol = MiuixIcons.Symbol.Ok,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(UiDimens.IconSmall),
            )
        }
    }
}

/** Full-screen Liquid Glass search overlay matching [ViperSearchOverlay] insets and scroll behavior. */
@Composable
fun LiquidGlassSearchOverlay(
    expanded: Boolean,
    label: String,
    liquidBackdrop: LayerBackdrop,
    topInsets: WindowInsets,
    horizontalInsetsModifier: Modifier,
    searchIcon: ImageVector,
    closeIcon: ImageVector,
    onDismissRequest: () -> Unit,
    content: @Composable (query: String) -> Unit,
) {
    val state = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val scrimColor = MiuixTheme.colorScheme.surface.copy(alpha = if (isDark) 0.92f else 0.94f)
    val barTint = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.58f else 0.8f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.12f)
    val closeLabel = stringResource(R.string.action_close)

    LaunchedEffect(expanded) {
        if (expanded) {
            withFrameNanos { }
            try {
                focusRequester.requestFocus()
            } catch (_: IllegalStateException) {
            }
            keyboardController?.show()
        } else {
            keyboardController?.hide()
            state.clearText()
        }
    }

    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = expanded,
        onBackCompleted = onDismissRequest,
    )

    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(scrimColor)
                    .pointerInput(Unit) {
                        detectTapGestures {}
                    },
        ) {
            content(state.text.toString())

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(topInsets)
                        .then(horizontalInsetsModifier)
                        .padding(
                            horizontal = UiDimens.Standard,
                            vertical = GlassSearchOverlayDefaults.VerticalPadding,
                        ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(GlassSearchOverlayDefaults.BarHeight)
                            .drawBackdrop(
                                backdrop = liquidBackdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    blur(LiquidSearchBarBlurRadius.toPx())
                                    lens(LiquidSearchBarLensSize.toPx(), LiquidSearchBarLensSize.toPx())
                                },
                                highlight = { Highlight.Default.copy(alpha = if (isDark) 0.48f else 0.78f) },
                                shadow = { Shadow(radius = 12.dp, color = shadowColor) },
                                onDrawSurface = { drawRect(barTint) },
                            ).padding(horizontal = UiDimens.Large),
                ) {
                    Icon(
                        painter = rememberVectorPainter(searchIcon),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(UiDimens.IconMedium),
                    )
                    Spacer(modifier = Modifier.width(UiDimens.Medium))
                    val textStyle = MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface)
                    BasicTextField(
                        state = state,
                        textStyle = textStyle,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                        modifier =
                            Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                        decorator = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (state.text.isEmpty()) {
                                    Text(
                                        text = label,
                                        style = textStyle,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                    if (state.text.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(UiDimens.Small))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .size(UiDimens.IconLarge)
                                    .clip(Capsule())
                                    .clickable(role = Role.Button) { state.clearText() },
                        ) {
                            Icon(
                                painter = rememberVectorPainter(closeIcon),
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(UiDimens.IconSmall),
                            )
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(GlassSearchOverlayDefaults.BarHeight)
                            .drawBackdrop(
                                backdrop = liquidBackdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    blur(LiquidSearchBarBlurRadius.toPx())
                                    lens(LiquidSearchBarLensSize.toPx(), LiquidSearchBarLensSize.toPx())
                                },
                                highlight = { Highlight.Default.copy(alpha = if (isDark) 0.48f else 0.78f) },
                                shadow = { Shadow(radius = 12.dp, color = shadowColor) },
                                onDrawSurface = { drawRect(barTint) },
                            ).clickable(role = Role.Button, onClick = onDismissRequest)
                            .semantics { contentDescription = closeLabel },
                ) {
                    Icon(
                        painter = rememberVectorPainter(closeIcon),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                    )
                }
            }
        }
    }
}
