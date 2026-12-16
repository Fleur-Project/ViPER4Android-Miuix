package com.llsl.viper4android.ui.components.liquid

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.theme.LocalViperLiquidPalette
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

/**
 * Window-level overlay portal host so Liquid Glass dialogs, bottom sheets, dropdown menus, and
 * search overlays invoked from inside scrolling cards render above [LocalLiquidBackdrop] unclipped.
 */
@Stable
class LiquidOverlayHostState {
    internal val entries = mutableStateMapOf<Any, @Composable () -> Unit>()

    fun put(
        key: Any,
        content: @Composable () -> Unit,
    ) {
        entries[key] = content
    }

    fun remove(key: Any) {
        entries.remove(key)
    }
}

val LocalLiquidOverlayHost = compositionLocalOf<LiquidOverlayHostState?> { null }

@Composable
fun LiquidOverlayHostBox(
    hostState: LiquidOverlayHostState,
    modifier: Modifier = Modifier,
) {
    if (hostState.entries.isEmpty()) return
    Box(modifier = modifier.fillMaxSize()) {
        hostState.entries.values.forEach { content ->
            content()
        }
    }
}

@Composable
fun LiquidOverlayPortal(
    active: Boolean,
    content: @Composable () -> Unit,
) {
    val host = LocalLiquidOverlayHost.current
    if (host == null) {
        if (active) {
            content()
        }
        return
    }
    val key = remember { Any() }
    if (active) {
        host.put(key, content)
    } else {
        host.remove(key)
    }
    DisposableEffect(host, key) {
        onDispose { host.remove(key) }
    }
}

/**
 * Centered Liquid Glass dialog adapted from AndroidLiquidGlass `DialogContent`, matching
 * Miuix `GlassDialog` lifecycle (`show` + `onDismissFinished`) and keyboard/back handling.
 */
@Composable
fun ViperLiquidDialog(
    onDismissRequest: () -> Unit,
    show: Boolean,
    backdrop: Backdrop?,
    title: String? = null,
    summary: String? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var everShown by remember { mutableStateOf(show) }
    var settledVisible by remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        if (show) {
            everShown = true
            settledVisible = true
        }
    }

    val visibleState = remember { androidx.compose.animation.core.MutableTransitionState(show) }
    visibleState.targetState = show
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState && everShown) {
            settledVisible = false
            onDismissFinished?.invoke()
        }
    }

    val keepMounted = show || settledVisible || !visibleState.isIdle
    LiquidOverlayPortal(active = keepMounted) {
        val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navBackState,
            isBackEnabled = show,
            onBackCompleted = onDismissRequest,
        )

        val palette = LocalViperLiquidPalette.current
        val resolvedBackdrop = backdrop ?: LocalLiquidBackdrop.current
        val safeInsets =
            WindowInsets.navigationBars
                .union(WindowInsets.ime)
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom + WindowInsetsSides.Top)

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(onDismissRequest) {
                        detectTapGestures { onDismissRequest() }
                    },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150)),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(palette.dimScrim),
                )
            }

            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.92f),
                exit = fadeOut(tween(150)) + scaleOut(tween(160), targetScale = 0.94f),
                modifier =
                    Modifier
                        .windowInsetsPadding(safeInsets)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .viperLiquidSurface(
                                backdrop = resolvedBackdrop,
                                shape = RoundedRectangle(32.dp),
                                surfaceColor = palette.elevatedSurface,
                                fallbackColor = palette.fallbackElevatedSurface,
                                blurRadius = 14.dp,
                                refractionHeight = 20.dp,
                                refractionAmount = 36.dp,
                                depthEffect = true,
                                highlight = { Highlight.Plain },
                                shadow = { Shadow(radius = 24.dp, color = Color.Black.copy(alpha = 0.22f)) },
                            ).pointerInput(Unit) {
                                detectTapGestures {}
                            }.padding(24.dp),
                ) {
                    if (!title.isNullOrEmpty()) {
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(if (summary != null) UiDimens.Medium else UiDimens.Standard))
                    }
                    if (!summary.isNullOrEmpty()) {
                        Text(
                            text = summary,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(modifier = Modifier.height(UiDimens.Standard))
                    }
                    content()
                }
            }
        }
    }
}

/**
 * Floating bottom-anchored Liquid Glass sheet matching Miuix `GlassBottomSheet` padding & lifecycle.
 */
@Composable
fun ViperLiquidBottomSheet(
    onDismissRequest: () -> Unit,
    show: Boolean,
    backdrop: Backdrop?,
    title: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    headerBottomContent: (@Composable () -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    var everShown by remember { mutableStateOf(show) }
    var settledVisible by remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        if (show) {
            everShown = true
            settledVisible = true
        }
    }

    val visibleState = remember { androidx.compose.animation.core.MutableTransitionState(show) }
    visibleState.targetState = show
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState && everShown) {
            settledVisible = false
            onDismissFinished?.invoke()
        }
    }

    val keepMounted = show || settledVisible || !visibleState.isIdle
    LiquidOverlayPortal(active = keepMounted) {
        val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navBackState,
            isBackEnabled = show,
            onBackCompleted = onDismissRequest,
        )

        val palette = LocalViperLiquidPalette.current
        val resolvedBackdrop = backdrop ?: LocalLiquidBackdrop.current
        val sheetPadding =
            WindowInsets.navigationBars
                .union(WindowInsets.ime)
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                .asPaddingValues()

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(onDismissRequest) {
                        detectTapGestures { onDismissRequest() }
                    },
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150)),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(palette.dimScrim),
                )
            }

            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .viperLiquidSurface(
                                backdrop = resolvedBackdrop,
                                shape = RoundedRectangle(28.dp),
                                surfaceColor = palette.elevatedSurface,
                                fallbackColor = palette.fallbackElevatedSurface,
                                blurRadius = 14.dp,
                                refractionHeight = 20.dp,
                                refractionAmount = 32.dp,
                                depthEffect = true,
                                highlight = { Highlight.Plain },
                                shadow = { Shadow(radius = 24.dp, color = Color.Black.copy(alpha = 0.22f)) },
                            ).pointerInput(Unit) {
                                detectTapGestures {}
                            }.padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
                ) {
                    if (startAction != null || !title.isNullOrEmpty() || endAction != null) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = UiDimens.Small, vertical = UiDimens.Compact),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            startAction?.invoke()
                            if (!title.isNullOrEmpty()) {
                                Text(
                                    text = title,
                                    style = MiuixTheme.textStyles.title3,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(horizontal = UiDimens.Small),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            endAction?.invoke()
                        }
                    }
                    headerBottomContent?.invoke()
                    Spacer(modifier = Modifier.height(UiDimens.Medium))
                    content(sheetPadding)
                }
            }
        }
    }
}

/**
 * Liquid Glass dropdown preference row opening a floating selection dialog.
 */
@Composable
fun ViperLiquidDropdownPreference(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    backdrop: Backdrop?,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    showValue: Boolean = true,
    enabled: Boolean = true,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
) {
    var showDialog by remember { mutableStateOf(false) }
    var mountDialog by remember { mutableStateOf(false) }
    val selectedText = items.getOrNull(selectedIndex).orEmpty()

    BasicComponent(
        title = title,
        summary = summary,
        endActions = {
            if (showValue && selectedText.isNotEmpty()) {
                Text(
                    text = selectedText,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = UiDimens.ValueColumnWidth * 2),
                )
                Spacer(modifier = Modifier.width(UiDimens.Compact))
            }
            DropdownArrowEndAction(actionColor = MiuixTheme.colorScheme.onSurfaceVariantActions)
        },
        insideMargin = insideMargin,
        enabled = enabled,
        onClick = {
            if (enabled && items.isNotEmpty()) {
                mountDialog = true
                showDialog = true
            }
        },
        modifier = modifier,
    )

    if (mountDialog) {
        ViperLiquidDialog(
            onDismissRequest = { showDialog = false },
            show = showDialog,
            backdrop = backdrop,
            title = title,
            onDismissFinished = {
                if (!showDialog) mountDialog = false
            },
        ) {
            val maxListHeight =
                with(LocalDensity.current) {
                    (
                        LocalWindowInfo.current.containerSize.height
                            .toDp() * 0.45f
                    ).coerceIn(140.dp, 360.dp)
                }
            LazyColumn(
                overscrollEffect = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight)
                        .overScrollVertical(),
            ) {
                itemsIndexed(items) { index, item ->
                    val isSelected = index == selectedIndex
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    onSelectedIndexChange(index)
                                    showDialog = false
                                }.semantics { selected = isSelected }
                                .padding(vertical = UiDimens.Medium, horizontal = UiDimens.Compact),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item,
                            style = MiuixTheme.textStyles.body1,
                            color = if (isSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                            RadioButton(selected = true, onClick = null)
                        }
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/**
 * Top-end anchored Liquid Glass popup menu replacing `GlassIconDropdownMenu`.
 */
@Composable
fun ViperLiquidIconDropdownMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<DropdownEntry>,
    backdrop: Backdrop?,
    collapseOnSelection: Boolean = true,
) {
    var everShown by remember { mutableStateOf(show) }
    var settledVisible by remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        if (show) {
            everShown = true
            settledVisible = true
        }
    }
    val visibleState = remember { androidx.compose.animation.core.MutableTransitionState(show) }
    visibleState.targetState = show
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState && everShown) {
            settledVisible = false
        }
    }

    val keepMounted = show || settledVisible || !visibleState.isIdle
    LiquidOverlayPortal(active = keepMounted) {
        val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navBackState,
            isBackEnabled = show,
            onBackCompleted = onDismissRequest,
        )

        val palette = LocalViperLiquidPalette.current
        val resolvedBackdrop = backdrop ?: LocalLiquidBackdrop.current
        val topEndInsets =
            WindowInsets.statusBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(onDismissRequest) {
                        detectTapGestures { onDismissRequest() }
                    },
            contentAlignment = Alignment.TopEnd,
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(160)) + scaleIn(tween(180), initialScale = 0.88f),
                exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.90f),
                modifier =
                    Modifier
                        .windowInsetsPadding(topEndInsets)
                        .padding(top = 56.dp, end = UiDimens.Standard),
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(min = 196.dp, max = 280.dp)
                            .viperLiquidSurface(
                                backdrop = resolvedBackdrop,
                                shape = RoundedRectangle(22.dp),
                                surfaceColor = palette.elevatedSurface,
                                fallbackColor = palette.fallbackElevatedSurface,
                                blurRadius = 14.dp,
                                refractionHeight = 14.dp,
                                refractionAmount = 24.dp,
                                depthEffect = true,
                                highlight = { Highlight.Plain },
                                shadow = { Shadow(radius = 20.dp, color = Color.Black.copy(alpha = 0.2f)) },
                            ).pointerInput(Unit) {
                                detectTapGestures {}
                            }.padding(vertical = UiDimens.Small),
                ) {
                    val flatItems = entries.flatMap { it.items }
                    flatItems.forEachIndexed { index, item ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = item.enabled) {
                                        item.onClick()
                                        if (collapseOnSelection) {
                                            onDismissRequest()
                                        }
                                    }.padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.text,
                                    style = MiuixTheme.textStyles.body1,
                                    color =
                                        when {
                                            !item.enabled -> MiuixTheme.colorScheme.disabledOnSurface
                                            item.selected -> palette.accent
                                            else -> MiuixTheme.colorScheme.onSurface
                                        },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val itemSummary = item.summary
                                if (!itemSummary.isNullOrEmpty()) {
                                    Text(
                                        text = itemSummary,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                            if (item.selected) {
                                Spacer(modifier = Modifier.width(UiDimens.Medium))
                                Symbol(
                                    symbol = MiuixIcons.Symbol.Ok,
                                    contentDescription = null,
                                    weight = SymbolWeights.Medium,
                                    tint = palette.accent,
                                    modifier = Modifier.size(UiDimens.IconSmall),
                                )
                            }
                        }
                        if (index < flatItems.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = UiDimens.Standard),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Translucent Liquid Glass text input matching `GlassTextField` APIs used by dialogs.
 */
@Composable
fun ViperLiquidTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val palette = LocalViperLiquidPalette.current
    Box(
        modifier =
            modifier
                .viperLiquidSurface(
                    backdrop = null,
                    shape = RoundedRectangle(14.dp),
                    surfaceColor = palette.trackColor,
                    fallbackColor = palette.trackColor,
                ).padding(horizontal = UiDimens.Standard, vertical = UiDimens.Large),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (useLabelAsPlaceholder && label.isNotEmpty() && state.text.isEmpty()) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            state = state,
            lineLimits = lineLimits,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            textStyle = MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Full-screen Liquid Glass search overlay matching [com.llsl.viper4android.ui.components.ViperSearchOverlay].
 */
@Composable
fun ViperLiquidSearchOverlay(
    expanded: Boolean,
    label: String,
    onDismissRequest: () -> Unit,
    content: @Composable (
        contentPadding: PaddingValues,
        listModifier: Modifier,
        listState: LazyListState,
        query: String,
    ) -> Unit,
) {
    var everShown by remember { mutableStateOf(expanded) }
    var settledVisible by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        if (expanded) {
            everShown = true
            settledVisible = true
        }
    }
    val visibleState = remember { androidx.compose.animation.core.MutableTransitionState(expanded) }
    visibleState.targetState = expanded
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState && everShown) {
            settledVisible = false
        }
    }

    val keepMounted = expanded || settledVisible || !visibleState.isIdle
    LiquidOverlayPortal(active = keepMounted) {
        val navBackState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navBackState,
            isBackEnabled = expanded,
            onBackCompleted = onDismissRequest,
        )

        val palette = LocalViperLiquidPalette.current
        val backdrop = LocalLiquidBackdrop.current
        val searchState = rememberTextFieldState()
        val searchListState = rememberLazyListState()
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current

        LaunchedEffect(expanded) {
            if (expanded) {
                try {
                    focusRequester.requestFocus()
                } catch (_: IllegalStateException) {
                }
                keyboard?.show()
            } else {
                searchState.clearText()
                keyboard?.hide()
            }
        }

        val horizontalInsets =
            WindowInsets.navigationBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal)
        val topBarInsets =
            WindowInsets.statusBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Top)
        val bottomClearanceInsets =
            WindowInsets.navigationBars
                .exclude(WindowInsets.ime)
                .only(WindowInsetsSides.Bottom)
        val searchBarSpace =
            GlassSearchOverlayDefaults.BarHeight + GlassSearchOverlayDefaults.VerticalPadding * 2
        val topClearance = topBarInsets.asPaddingValues().calculateTopPadding() + searchBarSpace + UiDimens.Medium
        val bottomClearance = bottomClearanceInsets.asPaddingValues().calculateBottomPadding() + UiDimens.Standard

        val trimmedQuery = searchState.text.toString().trim()
        LaunchedEffect(trimmedQuery) {
            if (searchListState.firstVisibleItemIndex != 0 || searchListState.firstVisibleItemScrollOffset != 0) {
                searchListState.scrollToItem(0)
            }
        }

        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.88f)),
            ) {
                val contentPadding =
                    PaddingValues(
                        start = UiDimens.Standard,
                        end = UiDimens.Standard,
                        top = topClearance,
                        bottom = bottomClearance,
                    )
                val listModifier =
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(horizontalInsets)
                        .overScrollVertical()
                content(contentPadding, listModifier, searchListState, trimmedQuery)

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(topBarInsets)
                            .windowInsetsPadding(horizontalInsets)
                            .padding(
                                horizontal = UiDimens.Standard,
                                vertical = GlassSearchOverlayDefaults.VerticalPadding,
                            ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(GlassSearchOverlayDefaults.BarHeight)
                                .viperLiquidSurface(
                                    backdrop = backdrop,
                                    shape = Capsule(),
                                    surfaceColor = palette.elevatedSurface,
                                    fallbackColor = palette.fallbackElevatedSurface,
                                    blurRadius = 12.dp,
                                    refractionHeight = 10.dp,
                                    refractionAmount = 18.dp,
                                ).padding(horizontal = UiDimens.Standard),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Search,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(UiDimens.IconSmall),
                        )
                        Spacer(modifier = Modifier.width(UiDimens.Medium))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchState.text.isEmpty()) {
                                Text(
                                    text = label,
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                state = searchState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                textStyle = MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                            )
                        }
                        if (searchState.text.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(UiDimens.Small))
                            Symbol(
                                symbol = MiuixIcons.Symbol.Close1,
                                contentDescription = null,
                                weight = SymbolWeights.Medium,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier =
                                    Modifier
                                        .size(UiDimens.IconSmall)
                                        .clickable(role = Role.Button) { searchState.clearText() },
                            )
                        }
                    }

                    ViperLiquidIconButton(
                        onClick = {
                            keyboard?.hide()
                            onDismissRequest()
                        },
                        backdrop = backdrop,
                        size = GlassSearchOverlayDefaults.BarHeight,
                    ) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Close1,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                        )
                    }
                }
            }
        }
    }
}
