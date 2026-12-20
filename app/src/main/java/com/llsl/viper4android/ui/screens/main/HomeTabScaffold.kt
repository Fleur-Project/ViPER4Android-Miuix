package com.llsl.viper4android.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.ui.components.LiquidGlassTopAppBar
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.rememberViperBackdrop
import com.llsl.viper4android.ui.components.rememberViperLiquidBackdrop
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import com.kyant.backdrop.backdrops.LayerBackdrop as LiquidLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as liquidLayerBackdrop

/** Per-tab scaffold owning an isolated [GlassTopAppBar] and body backdrop inside the pager. */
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
    bottomContent: @Composable (topBarBackdrop: Backdrop?, liquidBackdrop: LiquidLayerBackdrop?) -> Unit = { _, _ -> },
    railProgressOverride: (() -> Float)? = null,
    collapsedObstructionStartOverride: Dp? = null,
    content: @Composable (topContentPadding: Dp) -> Unit,
) {
    val blurEnabled = LocalViperBlurEnabled.current
    val pageBackdrop = rememberViperBackdrop()
    val liquidPageBackdrop = rememberViperLiquidBackdrop()
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        popupHost = {},
        snackbarHost = {},
        topBar = {
            val centerObstructionStart =
                when {
                    !isWideWindow || railState.expanded -> {
                        Dp.Unspecified
                    }

                    collapsedObstructionStartOverride != null -> {
                        collapsedObstructionStartOverride
                    }

                    railState.collapsedWidth > 0.dp -> {
                        val progress = railProgressOverride?.invoke() ?: railState.progress
                        val railClearance =
                            (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * progress
                        (railState.collapsedStart - railClearance).coerceAtLeast(0.dp)
                    }

                    else -> {
                        Dp.Unspecified
                    }
                }
            if (liquidPageBackdrop != null) {
                LiquidGlassTopAppBar(
                    title = title,
                    liquidBackdrop = liquidPageBackdrop,
                    isContentScrolled = isContentScrolled,
                    contentModifier =
                        Modifier
                            .glassSearchBarTransition(presetSearchExpanded) { searchBarAlpha() }
                            .then(if (presetSearchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                    backgroundAlpha = searchBarAlpha,
                    expandable = expandable,
                    scrollBehavior = scrollBehavior,
                    centerObstructionStart = centerObstructionStart,
                    actions = actions,
                    bottomContent = { bottomContent(pageBackdrop, liquidPageBackdrop) },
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
                    bottomContent = { bottomContent(pageBackdrop, liquidPageBackdrop) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .then(if (pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                    .then(
                        if (liquidPageBackdrop != null) {
                            Modifier.liquidLayerBackdrop(liquidPageBackdrop)
                        } else {
                            Modifier
                        },
                    ),
        ) {
            content(innerPadding.calculateTopPadding())
        }
    }
}

internal fun Modifier.railStartClearance(
    railState: GlassNavigationRailState,
    enabled: Boolean,
    railProgressOverride: (() -> Float)? = null,
): Modifier {
    if (!enabled) return this
    return this.layout { measurable, constraints ->
        val progress = railProgressOverride?.invoke() ?: railState.progress
        val startClearancePx =
            ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * progress)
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
