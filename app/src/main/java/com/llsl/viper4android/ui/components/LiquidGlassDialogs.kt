package com.llsl.viper4android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

/** True when composed inside a Liquid Glass dialog or bottom sheet so nested cards avoid double refraction. */
val LocalInsideLiquidOverlay = staticCompositionLocalOf { false }

private val LiquidDialogCornerRadius = 28.dp
private val LiquidDialogMaxWidth = 420.dp
private val LiquidDialogOuterPadding = 24.dp
private val LiquidDialogInnerPadding = 24.dp
private val LiquidDialogBlurRadius = 12.dp
private val LiquidDialogLensSize = 20.dp
private val LiquidDialogShadowRadius = 28.dp
private val LiquidSheetCornerRadius = 28.dp
private val LiquidSheetHandleWidth = 36.dp
private val LiquidSheetHandleHeight = 4.dp
private val LiquidSheetDismissDragThreshold = 96.dp
private val LiquidSheetLensSize = 18.dp
private val LiquidSheetMaxWidth = 640.dp

/**
 * Dialog wrapper mounting inside Miuix's root popup host with Kyant's Liquid Glass refraction
 * when [LocalViperLiquidOverlayBackdrop] is active, otherwise delegating directly to Miuix [GlassDialog].
 */
@Composable
fun ViperGlassDialog(
    onDismissRequest: () -> Unit,
    show: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val liquidBackdrop = LocalViperLiquidOverlayBackdrop.current
    if (liquidBackdrop == null) {
        GlassDialog(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = backdrop,
            modifier = modifier,
            title = title,
            summary = summary,
            onDismissFinished = onDismissFinished,
            content = content,
        )
        return
    }

    val visibleState = remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        visibleState.value = show
    }
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val panelTint = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.56f else 0.78f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.18f)

    MiuixPopupUtils.DialogLayout(
        visible = visibleState,
        enterTransition = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.94f),
        exitTransition = fadeOut(tween(150)) + scaleOut(tween(160), targetScale = 0.94f),
        enableWindowDim = true,
        onDismissFinished = onDismissFinished,
        renderInRootScaffold = true,
    ) {
        val backState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = backState,
            isBackEnabled = show,
            onBackCompleted = onDismissRequest,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(onDismissRequest) {
                        detectTapGestures { onDismissRequest() }
                    }.statusBarsPadding()
                    .imePadding()
                    .padding(horizontal = LiquidDialogOuterPadding, vertical = LiquidDialogOuterPadding),
        ) {
            Column(
                modifier =
                    modifier
                        .fillMaxWidth()
                        .widthIn(max = LiquidDialogMaxWidth)
                        .drawBackdrop(
                            backdrop = liquidBackdrop,
                            shape = { RoundedCornerShape(LiquidDialogCornerRadius) },
                            effects = {
                                vibrancy()
                                blur(LiquidDialogBlurRadius.toPx())
                                lens(LiquidDialogLensSize.toPx(), LiquidDialogLensSize.toPx())
                            },
                            highlight = { Highlight.Default.copy(alpha = if (isDark) 0.5f else 0.8f) },
                            shadow = { Shadow(radius = LiquidDialogShadowRadius, color = shadowColor) },
                            onDrawSurface = { drawRect(panelTint) },
                        ).pointerInput(Unit) {
                            detectTapGestures {}
                        }.padding(LiquidDialogInnerPadding),
            ) {
                if (!title.isNullOrEmpty()) {
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .semantics { heading() },
                    )
                }
                if (!summary.isNullOrEmpty()) {
                    if (!title.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(UiDimens.Medium))
                    }
                    Text(
                        text = summary,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!title.isNullOrEmpty() || !summary.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(UiDimens.Standard))
                }
                CompositionLocalProvider(LocalInsideLiquidOverlay provides true) {
                    content()
                }
            }
        }
    }
}

/**
 * Bottom sheet wrapper mounting inside Miuix's root popup host with Kyant's Liquid Glass refraction
 * when [LocalViperLiquidOverlayBackdrop] is active, otherwise delegating directly to Miuix [GlassBottomSheet].
 */
@Composable
fun ViperGlassBottomSheet(
    onDismissRequest: () -> Unit,
    show: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    allowDismiss: Boolean = true,
    enableNestedScroll: Boolean = true,
    progressiveBlur: Boolean = false,
    title: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    headerBottomContent: @Composable () -> Unit = {},
    scrollOffset: (() -> Float)? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val liquidBackdrop = LocalViperLiquidOverlayBackdrop.current
    if (liquidBackdrop == null) {
        GlassBottomSheet(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = backdrop,
            modifier = modifier,
            allowDismiss = allowDismiss,
            enableNestedScroll = enableNestedScroll,
            progressiveBlur = progressiveBlur,
            title = title,
            startAction = startAction,
            endAction = endAction,
            headerBottomContent = headerBottomContent,
            scrollOffset = scrollOffset,
            onDismissFinished = onDismissFinished,
            content = content,
        )
        return
    }

    val visibleState = remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        visibleState.value = show
    }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(show) {
        if (show) dragOffsetPx = 0f
    }
    val animatedDragOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = tween(durationMillis = if (dragOffsetPx == 0f) 180 else 0),
        label = "liquid_sheet_drag",
    )
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val panelTint = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.58f else 0.82f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.18f)
    val handleColor = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.5f)
    val dismissThresholdPx = with(LocalDensity.current) { LiquidSheetDismissDragThreshold.toPx() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val sheetShape = RoundedCornerShape(topStart = LiquidSheetCornerRadius, topEnd = LiquidSheetCornerRadius)

    MiuixPopupUtils.DialogLayout(
        visible = visibleState,
        enterTransition = slideInVertically(tween(260)) { it } + fadeIn(tween(180)),
        exitTransition = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
        enableWindowDim = true,
        onDismissFinished = onDismissFinished,
        renderInRootScaffold = true,
    ) {
        val backState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = backState,
            isBackEnabled = show && allowDismiss,
            onBackCompleted = onDismissRequest,
        )
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(allowDismiss, onDismissRequest) {
                        if (allowDismiss) {
                            detectTapGestures { onDismissRequest() }
                        }
                    }.statusBarsPadding()
                    .imePadding(),
        ) {
            Column(
                modifier =
                    modifier
                        .fillMaxWidth()
                        .widthIn(max = LiquidSheetMaxWidth)
                        .graphicsLayer { translationY = animatedDragOffset.coerceAtLeast(0f) }
                        .drawBackdrop(
                            backdrop = liquidBackdrop,
                            shape = { sheetShape },
                            effects = {
                                vibrancy()
                                blur(LiquidDialogBlurRadius.toPx())
                                lens(LiquidSheetLensSize.toPx(), LiquidSheetLensSize.toPx())
                            },
                            highlight = { Highlight.Default.copy(alpha = if (isDark) 0.48f else 0.78f) },
                            shadow = { Shadow(radius = LiquidDialogShadowRadius, color = shadowColor) },
                            onDrawSurface = { drawRect(panelTint) },
                        ).pointerInput(Unit) {
                            detectTapGestures {}
                        },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(
                                if (allowDismiss) {
                                    Modifier.draggable(
                                        orientation = Orientation.Vertical,
                                        state =
                                            rememberDraggableState { delta ->
                                                dragOffsetPx = (dragOffsetPx + delta).coerceAtLeast(0f)
                                            },
                                        onDragStopped = {
                                            if (dragOffsetPx > dismissThresholdPx) {
                                                onDismissRequest()
                                            }
                                            dragOffsetPx = 0f
                                        },
                                    )
                                } else {
                                    Modifier
                                },
                            ).padding(top = UiDimens.Medium, bottom = UiDimens.Small),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(LiquidSheetHandleWidth)
                                .height(LiquidSheetHandleHeight)
                                .background(handleColor, Capsule()),
                    )
                    if (!title.isNullOrEmpty() || startAction != null || endAction != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = UiDimens.Large, vertical = UiDimens.Small),
                        ) {
                            Box(modifier = Modifier.widthIn(min = UiDimens.MinTouchTarget), contentAlignment = Alignment.CenterStart) {
                                startAction?.invoke()
                            }
                            if (!title.isNullOrEmpty()) {
                                Text(
                                    text = title,
                                    style = MiuixTheme.textStyles.title4,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .padding(horizontal = UiDimens.Medium)
                                            .semantics { heading() },
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            Box(modifier = Modifier.widthIn(min = UiDimens.MinTouchTarget), contentAlignment = Alignment.CenterEnd) {
                                endAction?.invoke()
                            }
                        }
                    }
                    headerBottomContent()
                }
                CompositionLocalProvider(LocalInsideLiquidOverlay provides true) {
                    Box(modifier = Modifier.padding(horizontal = UiDimens.Standard)) {
                        content(PaddingValues(bottom = navBottomInset))
                    }
                }
            }
        }
    }
}
