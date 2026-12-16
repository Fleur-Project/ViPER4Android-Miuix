package com.llsl.viper4android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangle
import com.llsl.viper4android.ui.components.liquid.LiquidAmbientBackground
import com.llsl.viper4android.ui.components.liquid.LiquidOverlayHostBox
import com.llsl.viper4android.ui.components.liquid.LiquidOverlayHostState
import com.llsl.viper4android.ui.components.liquid.LocalLiquidBackdrop
import com.llsl.viper4android.ui.components.liquid.LocalLiquidBackgroundBackdrop
import com.llsl.viper4android.ui.components.liquid.LocalLiquidContentBackdrop
import com.llsl.viper4android.ui.components.liquid.LocalLiquidOverlayHost
import com.llsl.viper4android.ui.components.liquid.ViperLiquidBottomBar
import com.llsl.viper4android.ui.components.liquid.ViperLiquidBottomSheet
import com.llsl.viper4android.ui.components.liquid.ViperLiquidButton
import com.llsl.viper4android.ui.components.liquid.ViperLiquidDialog
import com.llsl.viper4android.ui.components.liquid.ViperLiquidDropdownPreference
import com.llsl.viper4android.ui.components.liquid.ViperLiquidIconButton
import com.llsl.viper4android.ui.components.liquid.ViperLiquidIconDropdownMenu
import com.llsl.viper4android.ui.components.liquid.ViperLiquidSearchOverlay
import com.llsl.viper4android.ui.components.liquid.ViperLiquidTextField
import com.llsl.viper4android.ui.components.liquid.ViperLiquidTopAppBar
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import com.llsl.viper4android.ui.components.liquid.rememberLiquidLayerBackdrop
import com.llsl.viper4android.ui.components.liquid.viperLiquidSurface
import com.llsl.viper4android.ui.theme.LocalViperLiquidPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.FabPosition
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** Full page + chrome backdrop sampled by dialogs, sheets, and dropdown popups. */
val LocalViperBackdrop = compositionLocalOf<Backdrop?> { null }

/** Scrollable body-only backdrop sampled by top/bottom glass chrome without self-sampling. */
val LocalViperContentBackdrop = compositionLocalOf<Backdrop?> { null }

/** Scaffold-hosted snackbar state for transient in-page operation feedback. */
val LocalViperSnackbarHostState = compositionLocalOf<SnackbarHostState?> { null }

/** User preference controlling runtime backdrop blur and animated shader effects. */
val LocalViperBlurEnabled = staticCompositionLocalOf { true }

/** Dismisses any visible snackbar before displaying [message] so rapid triggers never queue duplicates. */
fun CoroutineScope.showViperSnackbar(
    hostState: SnackbarHostState?,
    message: String,
    duration: SnackbarDuration = SnackbarDuration.Short,
) {
    if (hostState == null) return
    launch {
        hostState.newestSnackbarData()?.dismiss()
        hostState.showSnackbar(message = message, duration = duration)
    }
}

/** Creates an API 33+ [LayerBackdrop] pre-filled with the theme canvas, or null when blur is disabled/unsupported. */
@Composable
fun rememberViperBackdrop(blurEnabled: Boolean = LocalViperBlurEnabled.current): LayerBackdrop? =
    if (!isLiquidGlassSelected() && blurEnabled && isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    } else {
        null
    }

/** Shared vertical haptic + overscroll + app-bar nested scroll modifier matching Miuix ordering. */
@Composable
fun Modifier.viperPageScroll(scrollBehavior: ScrollBehavior?): Modifier {
    val state = scrollBehavior?.state
    val onOffsetChanged: ((Float) -> Unit)? =
        remember(state) {
            if (state != null) {
                { offset -> state.overscrollOffset = offset }
            } else {
                null
            }
        }
    return this
        .fillMaxSize()
        .scrollEndHaptic()
        .overScrollVertical(onOffsetChanged = onOffsetChanged)
        .then(
            if (scrollBehavior != null) {
                Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
            } else {
                Modifier
            },
        )
}

/**
 * Two-level scaffold keeping root [top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost]
 * outside the page+chrome backdrop so overlays blur bars and body content cleanly.
 * When Liquid Glass is selected, manages a 3-layer [com.kyant.backdrop.backdrops.LayerBackdrop]
 * hierarchy (ambient background -> scrollable content -> chrome+page overlay) and portal host.
 */
@Composable
fun ViperLayeredScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable (contentBackdrop: Backdrop?) -> Unit = {},
    bottomBar: @Composable (contentBackdrop: Backdrop?) -> Unit = {},
    floatingActionButton: @Composable (contentBackdrop: Backdrop?) -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    overlay: @Composable BoxScope.(overlayBackdrop: Backdrop?) -> Unit = {},
    content: @Composable (paddingValues: PaddingValues) -> Unit,
) {
    val liquidGlass = isLiquidGlassSelected()
    val contentBackdrop = rememberViperBackdrop()
    val overlayBackdrop = rememberViperBackdrop()
    val liquidBackgroundBackdrop = rememberLiquidLayerBackdrop()
    val liquidContentBackdrop = rememberLiquidLayerBackdrop()
    val liquidOverlayBackdrop = rememberLiquidLayerBackdrop()
    val liquidOverlayHost = remember { LiquidOverlayHostState() }
    val snackbarHostState = remember { SnackbarHostState() }

    CompositionLocalProvider(
        LocalViperBackdrop provides overlayBackdrop,
        LocalViperContentBackdrop provides contentBackdrop,
        LocalLiquidBackgroundBackdrop provides liquidBackgroundBackdrop,
        LocalLiquidContentBackdrop provides liquidContentBackdrop,
        LocalLiquidBackdrop provides liquidOverlayBackdrop,
        LocalLiquidOverlayHost provides if (liquidGlass) liquidOverlayHost else null,
        LocalViperSnackbarHostState provides snackbarHostState,
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(
                                when {
                                    liquidGlass && liquidOverlayBackdrop != null -> {
                                        Modifier.layerBackdrop(liquidOverlayBackdrop)
                                    }

                                    !liquidGlass && overlayBackdrop != null -> {
                                        Modifier.layerBackdrop(overlayBackdrop)
                                    }

                                    else -> {
                                        Modifier
                                    }
                                },
                            ),
                    containerColor = if (liquidGlass) Color.Transparent else MiuixTheme.colorScheme.surface,
                    topBar = { topBar(contentBackdrop) },
                    bottomBar = { bottomBar(contentBackdrop) },
                    floatingActionButton = { floatingActionButton(contentBackdrop) },
                    floatingActionButtonPosition = floatingActionButtonPosition,
                    snackbarHost = { SnackbarHost(state = snackbarHostState) },
                    popupHost = {},
                ) { paddingValues ->
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .then(
                                    when {
                                        liquidGlass && liquidContentBackdrop != null -> {
                                            Modifier.layerBackdrop(liquidContentBackdrop)
                                        }

                                        !liquidGlass && contentBackdrop != null -> {
                                            Modifier.layerBackdrop(contentBackdrop)
                                        }

                                        else -> {
                                            Modifier
                                        }
                                    },
                                ),
                    ) {
                        if (liquidGlass) {
                            LiquidAmbientBackground(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (liquidBackgroundBackdrop != null) {
                                                Modifier.layerBackdrop(liquidBackgroundBackdrop)
                                            } else {
                                                Modifier
                                            },
                                        ),
                            )
                        }
                        content(paddingValues)
                    }
                }
                overlay(overlayBackdrop)
                if (liquidGlass) {
                    LiquidOverlayHostBox(hostState = liquidOverlayHost)
                }
            }
        }
    }
}

/** Shared screen scaffold recording chrome and body layers separately for overlays and bars. */
@Composable
fun ViperGlassScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    expandable: Boolean = false,
    isContentScrolled: Boolean? = null,
    topBarContentModifier: Modifier = Modifier,
    topBarBackgroundAlpha: () -> Float = { 1f },
    scrollBehavior: ScrollBehavior? = MiuixScrollBehavior(rememberTopAppBarState()),
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    topBarBottomContent: @Composable (Backdrop?) -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    dialogs: @Composable () -> Unit = {},
    overlay: @Composable BoxScope.(Backdrop?) -> Unit = {},
    content: @Composable (paddingValues: PaddingValues, scrollModifier: Modifier) -> Unit,
) {
    val liquidGlass = isLiquidGlassSelected()
    val blurEnabled = LocalViperBlurEnabled.current
    val scrollModifier = Modifier.viperPageScroll(scrollBehavior)
    val contentScrolled by remember(scrollBehavior, isContentScrolled) {
        derivedStateOf {
            isContentScrolled ?: (scrollBehavior?.state?.let { it.contentOffset < -1f || it.overscrollOffset < -1f } ?: true)
        }
    }

    ViperLayeredScaffold(
        modifier = modifier,
        topBar = { contentBackdrop ->
            if (liquidGlass) {
                ViperLiquidTopAppBar(
                    title = title,
                    isContentScrolled = contentScrolled,
                    backdrop = LocalLiquidContentBackdrop.current,
                    contentModifier = topBarContentModifier,
                    subtitle = subtitle,
                    expandable = expandable,
                    scrollBehavior = scrollBehavior,
                    backgroundAlpha = topBarBackgroundAlpha,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    bottomContent = { topBarBottomContent(contentBackdrop) },
                )
            } else {
                GlassTopAppBar(
                    title = title,
                    isContentScrolled = contentScrolled,
                    contentModifier = topBarContentModifier,
                    backgroundAlpha = topBarBackgroundAlpha,
                    subtitle = subtitle,
                    expandable = expandable,
                    progressiveBlur = contentBackdrop != null,
                    backdrop = contentBackdrop,
                    titleBlurRadius = if (blurEnabled) GlassTopAppBarDefaults.TitleBlurRadius else UiDimens.None,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    bottomContent = { topBarBottomContent(contentBackdrop) },
                )
            }
        },
        bottomBar = { bottomBar() },
        floatingActionButton = { floatingActionButton() },
        floatingActionButtonPosition = floatingActionButtonPosition,
        overlay = { overlayBackdrop ->
            dialogs()
            overlay(overlayBackdrop)
        },
    ) { paddingValues ->
        content(paddingValues, scrollModifier)
    }
}

/** Flat blurred action bar container with opaque surface fallback below API 33. */
@Composable
fun ViperGlassBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (isLiquidGlassSelected()) {
        ViperLiquidBottomBar(modifier = modifier, content = content)
        return
    }
    val backdrop = LocalViperContentBackdrop.current
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .glassPanel(
                    backdrop = backdrop,
                    shape = GlassShape(UiDimens.None),
                    material = GlassMaterials.actionBarMask(isDark),
                    stroke = null,
                    shadow = null,
                    shading = false,
                    fallback = Modifier.background(MiuixTheme.colorScheme.surface),
                ).pointerInput(Unit) {
                    // Swallow taps in gutters so items scrolled beneath the bar cannot receive clicks.
                    detectTapGestures {}
                }.windowInsetsPadding(
                    WindowInsets.navigationBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ),
    ) {
        content()
    }
}

/** Top-bar action button inheriting the enclosing [GlassTopAppBar] material or Liquid Glass style. */
@Composable
fun ViperTopBarIconButton(
    symbol: VariableSymbol,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    semanticRole: Role = Role.Button,
) {
    val activeTint = tint ?: MiuixTheme.colorScheme.onSurface
    val iconContent: @Composable () -> Unit = {
        Icon(
            painter = rememberSymbolPainter(symbol = symbol, weight = SymbolWeights.Medium),
            contentDescription = contentDescription,
            tint =
                if (enabled) {
                    activeTint
                } else {
                    MiuixTheme.colorScheme.disabledOnSurface
                },
            modifier = iconModifier.size(UiDimens.GlassTopBarIcon),
        )
    }
    if (isLiquidGlassSelected()) {
        ViperLiquidIconButton(
            onClick = onClick,
            backdrop = LocalLiquidContentBackdrop.current,
            enabled = enabled,
            modifier =
                modifier.semantics {
                    role = semanticRole
                    if (!enabled) disabled()
                },
            content = iconContent,
        )
        return
    }
    if (enabled) {
        GlassIconButton(
            onClick = onClick,
            inheritTopBarMaterial = true,
            modifier = modifier.semantics { role = semanticRole },
            content = iconContent,
        )
    } else {
        IconButton(
            onClick = {},
            enabled = false,
            minWidth = GlassTopAppBarDefaults.ButtonSize,
            minHeight = GlassTopAppBarDefaults.ButtonSize,
            cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
            modifier =
                modifier.semantics {
                    role = semanticRole
                    disabled()
                },
            content = iconContent,
        )
    }
}

/** Shared glass search overlay managing safe insets, scroll fade threshold, and over-scroll modifier. */
@Composable
fun ViperSearchOverlay(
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
    if (isLiquidGlassSelected()) {
        ViperLiquidSearchOverlay(
            expanded = expanded,
            label = label,
            onDismissRequest = onDismissRequest,
            content = content,
        )
        return
    }
    val searchListState = rememberLazyListState()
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
    val searchIcon = remember { MiuixIcons.Symbol.Search.toImageVector(weight = SymbolWeights.Medium) }
    val closeIcon = remember { MiuixIcons.Symbol.Close1.toImageVector(weight = SymbolWeights.Medium) }

    GlassSearchOverlay(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        scrollMaterialThreshold = GlassSearchOverlayDefaults.VerticalPadding + UiDimens.Medium,
        label = label,
        scrollOffset = {
            when {
                searchListState.layoutInfo.totalItemsCount == 0 -> 0f
                searchListState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                else -> searchListState.firstVisibleItemScrollOffset.toFloat()
            }
        },
        topInsets = topBarInsets,
        horizontalInsetsModifier = Modifier.windowInsetsPadding(horizontalInsets),
        searchIcon = searchIcon,
        closeIcon = closeIcon,
    ) { query ->
        val trimmedQuery = query.trim()
        LaunchedEffect(trimmedQuery) {
            if (searchListState.firstVisibleItemIndex != 0 || searchListState.firstVisibleItemScrollOffset != 0) {
                searchListState.scrollToItem(0)
            }
        }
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
    }
}

/**
 * Resolves [CardColors] for a [top.yukonga.miuix.kmp.glass.GlassCard] inside a
 * [top.yukonga.miuix.kmp.glass.GlassDialog], falling back to `surfaceContainerHigh` when the
 * dialog renders an opaque background without backdrop blur.
 */
@Composable
fun viperGlassDialogCardColors(backdrop: Backdrop? = LocalViperBackdrop.current): CardColors =
    if (backdrop == null || !isRuntimeShaderSupported()) {
        GlassCardDefaults.colors(color = MiuixTheme.colorScheme.surfaceContainerHigh)
    } else {
        GlassCardDefaults.colors()
    }

/** Returns true when the window fits a side-rail / non-collapsing compact-header wide layout. */
internal fun isWideScreenWindow(
    width: Dp,
    height: Dp,
): Boolean = width > 0.dp && height > 0.dp && (width >= 840.dp || (width >= 600.dp && height / width < 1.2f))

/** Pill dialog action button matching [GlassDialog] or Liquid Glass styling. */
@Composable
fun ViperGlassDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
) {
    if (isLiquidGlassSelected()) {
        val palette = LocalViperLiquidPalette.current
        val tint =
            when (role) {
                GlassDialogButtonRole.Primary -> palette.accent
                GlassDialogButtonRole.Destructive -> MiuixTheme.colorScheme.error
                else -> Color.Unspecified
            }
        val textColor =
            when {
                !enabled -> MiuixTheme.colorScheme.disabledOnSurface
                role == GlassDialogButtonRole.Primary -> palette.onAccent
                role == GlassDialogButtonRole.Destructive -> MiuixTheme.colorScheme.onError
                else -> MiuixTheme.colorScheme.onSurface
            }
        ViperLiquidButton(
            onClick = onClick,
            backdrop = LocalLiquidBackdrop.current,
            enabled = enabled,
            tint = tint,
            modifier = modifier,
        ) {
            Text(
                text = text,
                color = textColor,
                style = MiuixTheme.textStyles.button,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    GlassDialogButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        role = role,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.button,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Shared dialog host dispatching between Miuix [GlassDialog] and [ViperLiquidDialog]. */
@Composable
fun ViperDialog(
    onDismissRequest: () -> Unit,
    show: Boolean,
    title: String? = null,
    summary: String? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (isLiquidGlassSelected()) {
        ViperLiquidDialog(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = LocalLiquidBackdrop.current,
            title = title,
            summary = summary,
            onDismissFinished = onDismissFinished,
            content = content,
        )
    } else {
        GlassDialog(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = LocalViperBackdrop.current,
            title = title,
            summary = summary,
            onDismissFinished = onDismissFinished,
            content = content,
        )
    }
}

/** Shared bottom sheet host dispatching between Miuix [GlassBottomSheet] and [ViperLiquidBottomSheet]. */
@Composable
fun ViperBottomSheet(
    onDismissRequest: () -> Unit,
    show: Boolean,
    title: String? = null,
    progressiveBlur: Boolean = false,
    enableNestedScroll: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    headerBottomContent: (@Composable () -> Unit)? = null,
    scrollOffset: (() -> Float)? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    if (isLiquidGlassSelected()) {
        ViperLiquidBottomSheet(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = LocalLiquidBackdrop.current,
            title = title,
            startAction = startAction,
            endAction = endAction,
            headerBottomContent = headerBottomContent,
            onDismissFinished = onDismissFinished,
            content = content,
        )
    } else if (startAction == null && endAction == null && headerBottomContent == null && scrollOffset == null) {
        GlassBottomSheet(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = LocalViperBackdrop.current,
            progressiveBlur = progressiveBlur,
            enableNestedScroll = enableNestedScroll,
            title = title,
            onDismissFinished = onDismissFinished,
            content = content,
        )
    } else {
        GlassBottomSheet(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = LocalViperBackdrop.current,
            progressiveBlur = progressiveBlur,
            enableNestedScroll = enableNestedScroll,
            title = title,
            startAction = startAction ?: {},
            endAction = endAction ?: {},
            headerBottomContent = headerBottomContent ?: {},
            scrollOffset = scrollOffset ?: { 0f },
            onDismissFinished = onDismissFinished,
            content = content,
        )
    }
}

/** Shared card inside dialogs/sheets switching cleanly between Miuix [GlassCard] and Liquid Glass. */
@Composable
fun ViperGlassCard(
    modifier: Modifier = Modifier,
    colors: CardColors = viperGlassDialogCardColors(),
    insideMargin: PaddingValues = PaddingValues(UiDimens.None),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (isLiquidGlassSelected()) {
        val palette = LocalViperLiquidPalette.current
        Column(
            modifier =
                modifier
                    .viperLiquidSurface(
                        backdrop = null,
                        shape = RoundedRectangle(UiDimens.Standard),
                        surfaceColor = palette.cardSurface,
                        fallbackColor = palette.cardSurface,
                        highlight = { Highlight.Ambient.copy(alpha = 0.4f) },
                        shadow = { null },
                    ).padding(insideMargin),
            content = content,
        )
    } else {
        GlassCard(
            colors = colors,
            insideMargin = insideMargin,
            modifier = modifier,
            content = content,
        )
    }
}

/** Shared text field switching between [GlassTextField] and [ViperLiquidTextField]. */
@Composable
fun ViperTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    if (isLiquidGlassSelected()) {
        ViperLiquidTextField(
            state = state,
            modifier = modifier,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            lineLimits = lineLimits,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
        )
    } else {
        GlassTextField(
            state = state,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            lineLimits = lineLimits,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            modifier = modifier,
        )
    }
}

/** Shared dropdown preference row switching between [GlassDropdownPreference] and [ViperLiquidDropdownPreference]. */
@Composable
fun ViperDropdownPreference(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    showValue: Boolean = true,
    enabled: Boolean = true,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
) {
    if (isLiquidGlassSelected()) {
        ViperLiquidDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            backdrop = LocalLiquidBackdrop.current,
            onSelectedIndexChange = onSelectedIndexChange,
            modifier = modifier,
            summary = summary,
            showValue = showValue,
            enabled = enabled,
            insideMargin = insideMargin,
        )
    } else {
        GlassDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            backdrop = LocalViperBackdrop.current,
            summary = summary,
            showValue = showValue,
            enabled = enabled,
            insideMargin = insideMargin,
            onSelectedIndexChange = onSelectedIndexChange,
            modifier = modifier,
        )
    }
}

/** Shared dropdown menu switching between [GlassIconDropdownMenu] and [ViperLiquidIconDropdownMenu]. */
@Composable
fun ViperIconDropdownMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    entries: List<DropdownEntry>,
    collapseOnSelection: Boolean = true,
) {
    if (isLiquidGlassSelected()) {
        ViperLiquidIconDropdownMenu(
            show = show,
            onDismissRequest = onDismissRequest,
            entries = entries,
            backdrop = LocalLiquidBackdrop.current,
            collapseOnSelection = collapseOnSelection,
        )
    } else {
        GlassIconDropdownMenu(
            show = show,
            onDismissRequest = onDismissRequest,
            anchor = anchor,
            anchorContent = anchorContent,
            entries = entries,
            backdrop = LocalViperBackdrop.current,
            collapseOnSelection = collapseOnSelection,
        )
    }
}
