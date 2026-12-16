package com.llsl.viper4android.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.liquid.LiquidAmbientBackground
import com.llsl.viper4android.ui.components.liquid.LocalLiquidBackgroundBackdrop
import com.llsl.viper4android.ui.components.liquid.ViperLiquidTopAppBar
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import com.llsl.viper4android.ui.components.liquid.rememberLiquidLayerBackdrop
import com.llsl.viper4android.ui.components.rememberViperBackdrop
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition

/** Per-tab scaffold owning an isolated [GlassTopAppBar] or [ViperLiquidTopAppBar] and body backdrop inside the pager. */
@Composable
internal fun HomeTabScaffold(
    title: String,
    scrollBehavior: ScrollBehavior,
    isContentScrolled: Boolean,
    expandable: Boolean,
    isWideWindow: Boolean,
    railState: GlassNavigationRailState,
    searchBarAlpha: () -> Float,
    presetSearchExpanded: Boolean,
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable (topBarBackdrop: Backdrop?, liquidBackdrop: com.kyant.backdrop.Backdrop?) -> Unit = { _, _ -> },
    content: @Composable (topContentPadding: Dp) -> Unit,
) {
    val liquidGlass = isLiquidGlassSelected()
    val blurEnabled = LocalViperBlurEnabled.current
    val pageBackdrop = rememberViperBackdrop()
    val liquidPageBackdrop = rememberLiquidLayerBackdrop()
    val liquidBackgroundBackdrop = rememberLiquidLayerBackdrop()

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        popupHost = {},
        snackbarHost = {},
        topBar = {
            val centerObstructionStart =
                if (isWideWindow && !railState.expanded && railState.collapsedWidth > 0.dp) {
                    val railClearance =
                        (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * railState.progress
                    (railState.collapsedStart - railClearance).coerceAtLeast(0.dp)
                } else {
                    Dp.Unspecified
                }
            if (liquidGlass) {
                ViperLiquidTopAppBar(
                    title = title,
                    isContentScrolled = isContentScrolled,
                    backdrop = liquidPageBackdrop,
                    contentModifier =
                        Modifier
                            .glassSearchBarTransition(presetSearchExpanded) { searchBarAlpha() }
                            .then(if (presetSearchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                    backgroundAlpha = searchBarAlpha,
                    expandable = expandable,
                    scrollBehavior = scrollBehavior,
                    centerObstructionStart = centerObstructionStart,
                    actions = actions,
                    bottomContent = { bottomContent(null, liquidPageBackdrop) },
                )
            } else {
                GlassTopAppBar(
                    title = title,
                    isContentScrolled = isContentScrolled,
                    contentModifier =
                        Modifier
                            .glassSearchBarTransition(presetSearchExpanded) { searchBarAlpha() }
                            .then(if (presetSearchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                    backgroundAlpha = searchBarAlpha,
                    expandable = expandable,
                    progressiveBlur = pageBackdrop != null,
                    backdrop = pageBackdrop,
                    titleBlurRadius = if (blurEnabled) GlassTopAppBarDefaults.TitleBlurRadius else UiDimens.None,
                    scrollBehavior = scrollBehavior,
                    centerObstructionStart = centerObstructionStart,
                    actions = actions,
                    bottomContent = { bottomContent(pageBackdrop, null) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .then(
                        when {
                            liquidGlass && liquidPageBackdrop != null -> Modifier.layerBackdrop(liquidPageBackdrop)
                            !liquidGlass && pageBackdrop != null -> Modifier.layerBackdrop(pageBackdrop)
                            else -> Modifier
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
                CompositionLocalProvider(LocalLiquidBackgroundBackdrop provides liquidBackgroundBackdrop) {
                    content(innerPadding.calculateTopPadding())
                }
            } else {
                content(innerPadding.calculateTopPadding())
            }
        }
    }
}

internal fun Modifier.railStartClearance(
    railState: GlassNavigationRailState,
    enabled: Boolean,
): Modifier {
    if (!enabled) return this
    return this.layout { measurable, constraints ->
        val startClearancePx =
            ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * railState.progress)
                .roundToPx()
                .coerceIn(0, constraints.maxWidth)
        val placeable =
            measurable.measure(
                constraints.copy(
                    minWidth = (constraints.minWidth - startClearancePx).coerceAtLeast(0),
                    maxWidth = (constraints.maxWidth - startClearancePx).coerceAtLeast(0),
                ),
            )
        layout(constraints.maxWidth, placeable.height) {
            placeable.placeRelative(startClearancePx, 0)
        }
    }
}
