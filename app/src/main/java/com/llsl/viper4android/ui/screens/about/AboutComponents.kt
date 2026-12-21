package com.llsl.viper4android.ui.screens.about

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

private val HeroIconSize = 88.dp
private val HeroIconCompactSize = 64.dp
private val HeroIconCorner = 24.dp
private val HeroIconCompactCorner = 16.dp
private val HeroTitleFontSize = 35.sp
private val SpecGridThreshold = 320.dp
private val StatusDotSize = 8.dp
private const val HERO_FOREGROUND_SCALE = 1.35f

@Composable
internal fun aboutCardColors(heroBackdrop: Backdrop?): CardColors =
    if (heroBackdrop != null) {
        GlassCardDefaults.colors()
    } else {
        CardDefaults.defaultColors()
    }

@Composable
internal fun AboutHeroHeader(
    versionName: String,
    versionCode: Long,
    isCompactHeight: Boolean,
    scrollProgress: () -> Float,
    modifier: Modifier = Modifier,
    heroBackdrop: Backdrop? = null,
) {
    val iconSize = if (isCompactHeight) HeroIconCompactSize else HeroIconSize
    val iconCorner = if (isCompactHeight) HeroIconCompactCorner else HeroIconCorner
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val logoBlendEntries =
        remember(isDark) {
            if (isDark) Os3HeroPresets.logoBlendDark else Os3HeroPresets.logoBlendLight
        }
    val foregroundBlurColors = BlurDefaults.blurColors(blendColors = logoBlendEntries)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val iconFade = ((scrollProgress() - 0.30f) / 0.18f).coerceIn(0f, 1f)
                        alpha = 1f - iconFade
                        val scale = 1f - (iconFade * 0.06f)
                        scaleX = scale
                        scaleY = scale
                    }.squircleSurface(color = Color.White, cornerRadius = iconCorner),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(colorResource(R.color.about_hero_icon_foreground)),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = HERO_FOREGROUND_SCALE
                            scaleY = HERO_FOREGROUND_SCALE
                        },
            )
        }

        Text(
            text = stringResource(R.string.app_name),
            fontSize = HeroTitleFontSize,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .padding(
                        top = if (isCompactHeight) UiDimens.Medium else UiDimens.Large,
                        bottom = UiDimens.Small,
                    ).graphicsLayer {
                        val titleFade = ((scrollProgress() - 0.15f) / 0.20f).coerceIn(0f, 1f)
                        alpha = 1f - titleFade
                        val scale = 1f - (titleFade * 0.04f)
                        scaleX = scale
                        scaleY = scale
                    }.then(
                        if (heroBackdrop != null) {
                            Modifier.textureBlur(
                                backdrop = heroBackdrop,
                                shape = RoundedCornerShape(UiDimens.Standard),
                                blurRadius = BlurDefaults.MaxBlurRadius,
                                noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                colors = foregroundBlurColors,
                                contentBlendMode = BlendMode.DstIn,
                                enabled = true,
                            )
                        } else {
                            Modifier
                        },
                    ),
        )

        if (versionName.isNotEmpty()) {
            val versionTagText =
                if (versionCode > 0L) {
                    stringResource(R.string.about_version_tag_code, versionName, versionCode)
                } else {
                    stringResource(R.string.about_version_tag, versionName)
                }
            ViperCompactTag(
                text = versionTagText,
                containerColor = MiuixTheme.colorScheme.secondaryVariant,
                contentColor = MiuixTheme.colorScheme.onSecondaryVariant,
                modifier =
                    Modifier.graphicsLayer {
                        val badgeFade = ((scrollProgress() - 0.02f) / 0.18f).coerceIn(0f, 1f)
                        alpha = 1f - badgeFade
                        val scale = 1f - (badgeFade * 0.04f)
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

@Composable
internal fun AboutVersionBannerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heroBackdrop: Backdrop? = null,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    GlassCard(
        onClick = onClick,
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        insideMargin = PaddingValues(UiDimens.Standard),
        colors = aboutCardColors(heroBackdrop),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.about_updates_section),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(modifier = Modifier.height(UiDimens.Tiny))
                Text(
                    text = stringResource(R.string.about_check_updates),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(UiDimens.Tiny))
                Text(
                    text = stringResource(R.string.about_version_check_subtitle),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Symbol(
                symbol = MiuixIcons.Symbol.Next,
                contentDescription = null,
                weight = SymbolWeights.Light,
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                modifier =
                    Modifier
                        .size(UiDimens.IconSmall)
                        .graphicsLayer {
                            if (isRtl) scaleX = -1f
                        },
            )
        }
    }
}

@Composable
internal fun AudioSpecGrid(
    driverStatus: DriverStatus,
    aidlModeActive: Boolean,
    onDriverVersionClick: () -> Unit,
    onDriverStatusClick: () -> Unit,
    modifier: Modifier = Modifier,
    heroBackdrop: Backdrop? = null,
) {
    val fontScale = LocalDensity.current.fontScale
    val semanticColors = ViperThemeTokens.semanticColors

    val driverVersionValue = if (driverStatus.installed) driverStatus.versionName else "-"
    val driverArchValue = if (driverStatus.installed) driverStatus.architecture else "-"
    val backendValue =
        stringResource(
            if (aidlModeActive) R.string.about_backend_aidl else R.string.about_backend_legacy,
        )
    val backendIndicator =
        if (aidlModeActive) {
            semanticColors.statusActiveGreen
        } else {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        }

    val statusValue =
        when {
            !driverStatus.installed -> stringResource(R.string.driver_not_found)
            driverStatus.streaming -> stringResource(R.string.driver_streaming)
            else -> stringResource(R.string.home_driver_idle)
        }
    val statusDetail =
        if (driverStatus.installed && driverStatus.samplingRate > 0) {
            stringResource(R.string.home_sampling_rate, driverStatus.samplingRate)
        } else {
            null
        }
    val statusIndicator =
        when {
            !driverStatus.installed -> MiuixTheme.colorScheme.error
            driverStatus.streaming -> semanticColors.statusActiveGreen
            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val stackVertically = maxWidth < SpecGridThreshold || fontScale >= 1.5f
        if (stackVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Large)) {
                SpecTile(
                    label = stringResource(R.string.settings_driver_version),
                    value = driverVersionValue,
                    heroBackdrop = heroBackdrop,
                    onQuietTap = onDriverVersionClick,
                    modifier = Modifier.fillMaxWidth(),
                )
                SpecTile(
                    label = stringResource(R.string.settings_driver_arch),
                    value = driverArchValue,
                    heroBackdrop = heroBackdrop,
                    modifier = Modifier.fillMaxWidth(),
                )
                SpecTile(
                    label = stringResource(R.string.about_spec_backend),
                    value = backendValue,
                    heroBackdrop = heroBackdrop,
                    indicatorColor = backendIndicator,
                    modifier = Modifier.fillMaxWidth(),
                )
                SpecTile(
                    label = stringResource(R.string.menu_driver_status),
                    value = statusValue,
                    heroBackdrop = heroBackdrop,
                    secondary = statusDetail,
                    indicatorColor = statusIndicator,
                    onClick = onDriverStatusClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(UiDimens.Large)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                ) {
                    SpecTile(
                        label = stringResource(R.string.settings_driver_version),
                        value = driverVersionValue,
                        heroBackdrop = heroBackdrop,
                        onQuietTap = onDriverVersionClick,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SpecTile(
                        label = stringResource(R.string.settings_driver_arch),
                        value = driverArchValue,
                        heroBackdrop = heroBackdrop,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                ) {
                    SpecTile(
                        label = stringResource(R.string.about_spec_backend),
                        value = backendValue,
                        heroBackdrop = heroBackdrop,
                        indicatorColor = backendIndicator,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SpecTile(
                        label = stringResource(R.string.menu_driver_status),
                        value = statusValue,
                        heroBackdrop = heroBackdrop,
                        secondary = statusDetail,
                        indicatorColor = statusIndicator,
                        onClick = onDriverStatusClick,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    heroBackdrop: Backdrop? = null,
    secondary: String? = null,
    indicatorColor: Color? = null,
    onClick: (() -> Unit)? = null,
    onQuietTap: (() -> Unit)? = null,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val content: @Composable () -> Unit = {
        val bodyModifier =
            if (onQuietTap != null) {
                val interactionSource = remember { MutableInteractionSource() }
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onQuietTap,
                    )
            } else {
                Modifier.fillMaxWidth()
            }
        Row(
            modifier = bodyModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(UiDimens.Small))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (indicatorColor != null) {
                        Canvas(modifier = Modifier.size(StatusDotSize)) {
                            drawCircle(indicatorColor)
                        }
                        Spacer(modifier = Modifier.width(UiDimens.Compact))
                    }
                    Text(
                        text = value,
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (secondary != null) {
                    Spacer(modifier = Modifier.height(UiDimens.Tiny))
                    Text(
                        text = secondary,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onClick != null) {
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                Symbol(
                    symbol = MiuixIcons.Symbol.Next,
                    contentDescription = null,
                    weight = SymbolWeights.Light,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier =
                        Modifier
                            .size(UiDimens.IconSmall)
                            .graphicsLayer {
                                if (isRtl) scaleX = -1f
                            },
                )
            }
        }
    }

    if (onClick != null) {
        GlassCard(
            onClick = onClick,
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            insideMargin = PaddingValues(UiDimens.Standard),
            colors = aboutCardColors(heroBackdrop),
            modifier = modifier,
        ) {
            content()
        }
    } else {
        GlassCard(
            insideMargin = PaddingValues(UiDimens.Standard),
            colors = aboutCardColors(heroBackdrop),
            modifier = modifier,
        ) {
            content()
        }
    }
}

@Immutable
internal data class CreditLink(
    val title: String,
    @param:StringRes val subtitleRes: Int,
    val url: String? = null,
)

@Composable
internal fun CreditsSectionCard(
    links: List<CreditLink>,
    onOpenLink: (url: String, label: String) -> Unit,
    modifier: Modifier = Modifier,
    heroBackdrop: Backdrop? = null,
) {
    GlassCard(
        colors = aboutCardColors(heroBackdrop),
        insideMargin = PaddingValues(UiDimens.None),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            links.forEachIndexed { index, entry ->
                if (index > 0) {
                    RowDivider()
                }
                val url = entry.url
                if (url != null) {
                    NavRow(
                        label = entry.title,
                        subtitle = stringResource(entry.subtitleRes),
                        onClick = { onOpenLink(url, entry.title) },
                    )
                } else {
                    BasicComponent(
                        title = entry.title,
                        summary = stringResource(entry.subtitleRes),
                    )
                }
            }
        }
    }
}
