package com.llsl.viper4android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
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
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import com.llsl.viper4android.ui.theme.ViperGlassStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CardColors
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
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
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
import com.kyant.backdrop.backdrops.LayerBackdrop as LiquidLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as liquidLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberLiquidLayerBackdrop

/** Full page + chrome backdrop sampled by dialogs, sheets, and dropdown popups. */
val LocalViperBackdrop = compositionLocalOf<Backdrop?> { null }

/** Scrollable body-only backdrop sampled by top/bottom glass chrome without self-sampling. */
val LocalViperContentBackdrop = compositionLocalOf<Backdrop?> { null }

/** Scrollable body-only liquid glass backdrop, non-null only when Liquid Glass is active on API 33+. */
val LocalViperLiquidBackdrop = compositionLocalOf<LiquidLayerBackdrop?> { null }

/** Full page + chrome liquid glass backdrop sampled by cards inside dialogs and sheets. */
val LocalViperLiquidOverlayBackdrop = compositionLocalOf<LiquidLayerBackdrop?> { null }

/** Scaffold-hosted snackbar state for transient in-page operation feedback. */
val LocalViperSnackbarHostState = compositionLocalOf<SnackbarHostState?> { null }

/** User preference controlling runtime backdrop blur and animated shader effects. */
val LocalViperBlurEnabled = staticCompositionLocalOf { true }

/** User preference selecting Off, Standard Miuix glass, or Liquid Glass chrome. */
val LocalViperGlassStyle = staticCompositionLocalOf { ViperGlassStyle.Standard }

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

/**
 * Creates an API 33+ [LayerBackdrop] pre-filled with the theme canvas, or null when blur is
 * disabled, unsupported, or superseded by active Liquid Glass on API 33+.
 */
@Composable
fun rememberViperBackdrop(
    blurEnabled: Boolean = LocalViperBlurEnabled.current,
    glassStyle: ViperGlassStyle = LocalViperGlassStyle.current,
): LayerBackdrop? =
    if (blurEnabled && glassStyle != ViperGlassStyle.Liquid && isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    } else {
        null
    }

/** Creates an API 33+ Kyant [LiquidLayerBackdrop] pre-filled with the theme canvas when Liquid Glass is active. */
@Composable
fun rememberViperLiquidBackdrop(glassStyle: ViperGlassStyle = LocalViperGlassStyle.current): LiquidLayerBackdrop? {
    if (glassStyle != ViperGlassStyle.Liquid || !isRuntimeShaderSupported()) return null
    val surfaceColor = MiuixTheme.colorScheme.surface
    val onDraw =
        remember(surfaceColor) {
            val draw: ContentDrawScope.() -> Unit = {
                drawRect(surfaceColor)
                drawContent()
            }
            draw
        }
    return rememberLiquidLayerBackdrop(onDraw = onDraw)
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
    val contentBackdrop = rememberViperBackdrop()
    val overlayBackdrop = rememberViperBackdrop()
    val liquidContentBackdrop = rememberViperLiquidBackdrop()
    val liquidOverlayBackdrop = rememberViperLiquidBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }

    CompositionLocalProvider(
        LocalViperBackdrop provides overlayBackdrop,
        LocalViperContentBackdrop provides contentBackdrop,
        LocalViperLiquidBackdrop provides liquidContentBackdrop,
        LocalViperLiquidOverlayBackdrop provides liquidOverlayBackdrop,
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
                            .then(if (overlayBackdrop != null) Modifier.layerBackdrop(overlayBackdrop) else Modifier)
                            .then(
                                if (liquidOverlayBackdrop != null) {
                                    Modifier.liquidLayerBackdrop(liquidOverlayBackdrop)
                                } else {
                                    Modifier
                                },
                            ),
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
                                .then(if (contentBackdrop != null) Modifier.layerBackdrop(contentBackdrop) else Modifier)
                                .then(
                                    if (liquidContentBackdrop != null) {
                                        Modifier.liquidLayerBackdrop(liquidContentBackdrop)
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        content(paddingValues)
                    }
                }
                overlay(overlayBackdrop)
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
            val liquidBackdrop = LocalViperLiquidBackdrop.current
            if (liquidBackdrop != null) {
                LiquidGlassTopAppBar(
                    title = title,
                    liquidBackdrop = liquidBackdrop,
                    isContentScrolled = contentScrolled,
                    contentModifier = topBarContentModifier,
                    backgroundAlpha = topBarBackgroundAlpha,
                    subtitle = subtitle,
                    expandable = expandable,
                    scrollBehavior = scrollBehavior,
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
    val backdrop = LocalViperContentBackdrop.current
    val liquidBackdrop = LocalViperLiquidBackdrop.current
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val surfaceModifier =
        if (liquidBackdrop != null) {
            val tint = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.45f else 0.56f)
            Modifier.drawBackdrop(
                backdrop = liquidBackdrop,
                shape = { RoundedCornerShape(0.dp) },
                effects = {
                    vibrancy()
                    blur(12.dp.toPx())
                    lens(16.dp.toPx(), 16.dp.toPx())
                },
                highlight = { Highlight.Default.copy(alpha = if (isDark) 0.45f else 0.7f) },
                shadow = null,
                onDrawSurface = { drawRect(tint) },
            )
        } else {
            Modifier.glassPanel(
                backdrop = backdrop,
                shape = GlassShape(UiDimens.None),
                material = GlassMaterials.actionBarMask(isDark),
                stroke = null,
                shadow = null,
                shading = false,
                fallback = Modifier.background(MiuixTheme.colorScheme.surface),
            )
        }
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .then(surfaceModifier)
                .pointerInput(Unit) {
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

/** Top-bar action button inheriting the enclosing [GlassTopAppBar] material when enabled. */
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
    if (enabled) {
        val liquidTopBarBackdrop = LocalViperTopBarLiquidBackdrop.current
        if (liquidTopBarBackdrop != null) {
            LiquidGlassTopBarButton(
                onClick = onClick,
                backdrop = liquidTopBarBackdrop,
                modifier = modifier,
                semanticRole = semanticRole,
                content = iconContent,
            )
        } else {
            GlassIconButton(
                onClick = onClick,
                inheritTopBarMaterial = true,
                modifier = modifier.semantics { role = semanticRole },
                content = iconContent,
            )
        }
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

    val bodyContent: @Composable (String) -> Unit = { query ->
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
    val liquidBackdrop = LocalViperLiquidOverlayBackdrop.current
    if (liquidBackdrop != null) {
        LiquidGlassSearchOverlay(
            expanded = expanded,
            label = label,
            liquidBackdrop = liquidBackdrop,
            topInsets = topBarInsets,
            horizontalInsetsModifier = Modifier.windowInsetsPadding(horizontalInsets),
            searchIcon = searchIcon,
            closeIcon = closeIcon,
            onDismissRequest = onDismissRequest,
            content = bodyContent,
        )
    } else {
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
            content = { query -> bodyContent(query) },
        )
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

/** Pill dialog action button matching [top.yukonga.miuix.kmp.glass.GlassDialog] styling. */
@Composable
fun ViperGlassDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
) {
    if (LocalInsideLiquidOverlay.current) {
        val colorScheme = MiuixTheme.colorScheme
        val containerColor =
            when {
                !enabled -> colorScheme.disabledSecondaryVariant
                role == GlassDialogButtonRole.Primary -> colorScheme.primary
                role == GlassDialogButtonRole.Destructive -> colorScheme.error
                else -> colorScheme.secondaryVariant
            }
        val contentColor =
            when {
                !enabled -> colorScheme.disabledOnSecondaryVariant
                role == GlassDialogButtonRole.Primary -> colorScheme.onPrimary
                role == GlassDialogButtonRole.Destructive -> colorScheme.onError
                else -> colorScheme.onSecondaryVariant
            }
        val shape = Capsule()
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                modifier
                    .heightIn(min = UiDimens.MinTouchTarget)
                    .clip(shape)
                    .background(containerColor, shape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                    .padding(horizontal = UiDimens.Large, vertical = UiDimens.Medium),
        ) {
            Text(
                text = text,
                style = MiuixTheme.textStyles.button,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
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
}
