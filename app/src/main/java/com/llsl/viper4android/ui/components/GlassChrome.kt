package com.llsl.viper4android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import top.yukonga.miuix.kmp.basic.FabPosition
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** Current screen backdrop for glass chrome and overlays; null falls back to opaque surfaces. */
val LocalViperBackdrop = compositionLocalOf<Backdrop?> { null }

/** Creates an API 33+ [LayerBackdrop] pre-filled with the theme canvas, or null below API 33. */
@Composable
fun rememberViperBackdrop(): LayerBackdrop? =
    if (isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    } else {
        null
    }

/** Shared vertical overscroll + app-bar nested scroll modifier ordering. */
fun Modifier.viperPageScroll(scrollBehavior: ScrollBehavior?): Modifier =
    fillMaxSize()
        .overScrollVertical(
            onOffsetChanged = { offset ->
                scrollBehavior?.state?.overscrollOffset = offset
            },
        ).let { base ->
            if (scrollBehavior != null) {
                base.nestedScroll(scrollBehavior.nestedScrollConnection)
            } else {
                base
            }
        }.scrollEndHaptic()

/** Shared screen scaffold recording body content into [LocalViperBackdrop] outside chrome and overlays. */
@Composable
fun ViperGlassScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    expandable: Boolean = false,
    scrollBehavior: ScrollBehavior? = MiuixScrollBehavior(rememberTopAppBarState()),
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    dialogs: @Composable () -> Unit = {},
    overlay: @Composable BoxScope.(Backdrop?) -> Unit = {},
    content: @Composable (paddingValues: PaddingValues, scrollModifier: Modifier) -> Unit,
) {
    val backdrop = rememberViperBackdrop()
    val scrollModifier = Modifier.viperPageScroll(scrollBehavior)

    CompositionLocalProvider(LocalViperBackdrop provides backdrop) {
        Box(modifier = modifier.fillMaxSize()) {
            Scaffold(
                topBar = {
                    GlassTopAppBar(
                        title = title,
                        subtitle = subtitle,
                        expandable = expandable,
                        progressiveBlur = backdrop != null,
                        backdrop = backdrop,
                        scrollBehavior = scrollBehavior,
                        navigationIcon = navigationIcon,
                        actions = actions,
                    )
                },
                bottomBar = bottomBar,
                floatingActionButton = floatingActionButton,
                floatingActionButtonPosition = floatingActionButtonPosition,
            ) { paddingValues ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                ) {
                    content(paddingValues, scrollModifier)
                }
                dialogs()
            }
            overlay(backdrop)
        }
    }
}

/** Flat blurred action bar container with opaque surface fallback below API 33. */
@Composable
fun ViperGlassBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalViperBackdrop.current
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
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
                ),
    ) {
        content()
    }
}

/** Top-bar action button inheriting the enclosing [GlassTopAppBar] material. */
@Composable
fun ViperTopBarIconButton(
    symbol: VariableSymbol,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    GlassIconButton(
        onClick = onClick,
        inheritTopBarMaterial = true,
        modifier = modifier,
    ) {
        Symbol(
            symbol = symbol,
            contentDescription = contentDescription,
            weight = SymbolWeights.Medium,
            tint = MiuixTheme.colorScheme.onSurface,
            modifier = iconModifier.size(UiDimens.IconLarge),
        )
    }
}

/** Pill dialog action button matching [top.yukonga.miuix.kmp.glass.GlassDialog] styling. */
@Composable
fun ViperGlassDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
) {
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
