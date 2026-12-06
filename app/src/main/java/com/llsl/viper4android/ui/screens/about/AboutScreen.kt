package com.llsl.viper4android.ui.screens.about

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperLayeredScaffold
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.components.viperPageScroll
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.main.UpdateState
import com.llsl.viper4android.ui.screens.settings.SettingsUpdateDialogs
import com.llsl.viper4android.ui.screens.settings.openUrlOrCopy
import com.llsl.viper4android.ui.screens.settings.readAppVersionInfo
import com.llsl.viper4android.ui.screens.status.DriverStatusDialog
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import com.llsl.viper4android.utils.ReleaseInfo
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.time.Duration.Companion.milliseconds

private const val GITHUB_SOURCE_URL = "https://github.com/Fleur-Project/ViPER4Android-Miuix"
private const val GITHUB_RELEASES_URL = "$GITHUB_SOURCE_URL/releases"
private const val GITHUB_REPO_DISPLAY = "Fleur-Project/ViPER4Android-Miuix"

private val HeroIconSize = 84.dp
private val HeroIconCompactSize = 64.dp
private val HeroIconCorner = 22.dp
private val SpecGridThreshold = 320.dp
private val CompactHeroHeightThreshold = 480.dp
private val AboutMaxContentWidth = 600.dp
private val StatusDotSize = 8.dp
private const val HERO_ICON_SCALE = 1.12f

@Composable
fun AboutScreen(
    driverStatus: DriverStatus,
    aidlModeActive: Boolean,
    debugModeEnabled: Boolean,
    includeRcUpdates: Boolean,
    updateState: UpdateState,
    onRefreshDriverStatus: () -> Unit,
    onDebugUnlocked: () -> Unit,
    onIncludeRcUpdatesChanged: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadInstallUpdate: (ReleaseInfo, () -> Unit) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val versionInfo = remember(context) { readAppVersionInfo(context) }

    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    val scrollProgress by remember {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> {
                    val spacer = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "hero_spacer" }
                    if (spacer != null && spacer.size > 0) {
                        (listState.firstVisibleItemScrollOffset.toFloat() / spacer.size).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                }
            }
        }
    }

    val showTopBarTitle by remember { derivedStateOf { scrollProgress >= 0.55f } }
    val topBarTitleAlpha by animateFloatAsState(
        targetValue = if (showTopBarTitle) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "aboutTopBarTitleAlpha",
    )
    val isContentScrolled by remember {
        derivedStateOf { scrollProgress >= 0.35f }
    }
    val hideHeroSemantics by remember {
        derivedStateOf { scrollProgress >= 0.55f }
    }

    var showDriverStatusDialog by remember { mutableStateOf(false) }
    var mountDriverStatusDialog by remember { mutableStateOf(false) }
    var debugTapCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onRefreshDriverStatus()
    }

    if (showDriverStatusDialog) {
        LaunchedEffect(Unit) {
            while (true) {
                onRefreshDriverStatus()
                delay(500.milliseconds)
            }
        }
    }

    ViperLayeredScaffold(
        topBar = { contentBackdrop ->
            GlassTopAppBar(
                title = stringResource(R.string.settings_about_section),
                isContentScrolled = isContentScrolled,
                expandable = false,
                progressiveBlur = contentBackdrop != null,
                backdrop = contentBackdrop,
                scrollBehavior = scrollBehavior,
                titleAlpha = { topBarTitleAlpha },
                backgroundAlpha = { ((scrollProgress - 0.25f) / 0.30f).coerceIn(0f, 1f) },
                navigationIcon = { MiuixBackButton(onClick = onBack) },
            )
        },
        overlay = {
            SettingsUpdateDialogs(
                appVersionName = versionInfo.versionName,
                updateState = updateState,
                onDownloadInstallUpdate = onDownloadInstallUpdate,
                onCancelDownload = onCancelDownload,
                onDismissUpdate = onDismissUpdate,
            )

            if (mountDriverStatusDialog) {
                DriverStatusDialog(
                    driverStatus = driverStatus,
                    show = showDriverStatusDialog,
                    onDismiss = { showDriverStatusDialog = false },
                    onDismissFinished = {
                        if (!showDriverStatusDialog) mountDriverStatusDialog = false
                    },
                )
            }
        },
    ) { paddingValues ->
        val snackbarHostState = LocalViperSnackbarHostState.current
        val layoutDirection = LocalLayoutDirection.current
        val density = LocalDensity.current
        val topPadding = paddingValues.calculateTopPadding()
        val topPaddingPx = with(density) { topPadding.roundToPx() }
        val bottomPadding = paddingValues.calculateBottomPadding() + UiDimens.Standard
        val horizontalStart = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard
        val horizontalEnd = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard
        val spacerExtraPx = with(density) { UiDimens.Large.roundToPx() }

        val debugEnabledStr = stringResource(R.string.debug_mode_enabled)
        val debugAlreadyEnabledStr = stringResource(R.string.debug_already_enabled)
        val openLinkFailedStr = stringResource(R.string.update_open_link_failed)
        val sourceLabel = stringResource(R.string.about_source_code)
        val releasesLabel = stringResource(R.string.about_releases)

        val heroHeightPx = remember { mutableIntStateOf(0) }

        AboutHeroBackdrop(
            scrollProgress = { scrollProgress },
            modifier = Modifier.fillMaxSize(),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompactHeight = maxHeight < CompactHeroHeightThreshold
                val constrainedCardModifier = Modifier.widthIn(max = AboutMaxContentWidth)

                Layout(
                    modifier = Modifier.fillMaxSize(),
                    content = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            AboutHeroHeader(
                                versionName = versionInfo.versionName,
                                versionCode = versionInfo.versionCode,
                                isCompactHeight = isCompactHeight,
                                scrollProgress = { scrollProgress },
                                modifier =
                                    constrainedCardModifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = horizontalStart,
                                            end = horizontalEnd,
                                            top = topPadding + if (isCompactHeight) UiDimens.Large else UiDimens.IconLarge,
                                            bottom = if (isCompactHeight) UiDimens.Medium else UiDimens.Large,
                                        ).then(if (hideHeroSemantics) Modifier.clearAndSetSemantics { } else Modifier),
                            )
                        }

                        LazyColumn(
                            state = listState,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            contentPadding =
                                PaddingValues(
                                    start = horizontalStart,
                                    end = horizontalEnd,
                                    top = topPadding,
                                    bottom = bottomPadding,
                                ),
                            overscrollEffect = null,
                            modifier = Modifier.viperPageScroll(scrollBehavior),
                        ) {
                            item(key = "hero_spacer", contentType = "spacer") {
                                Spacer(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .layout { measurable, constraints ->
                                                val totalHeight = (heroHeightPx.intValue - topPaddingPx + spacerExtraPx).coerceAtLeast(0)
                                                val placeable =
                                                    measurable.measure(
                                                        constraints.copy(minHeight = totalHeight, maxHeight = totalHeight),
                                                    )
                                                layout(placeable.width, placeable.height) {
                                                    placeable.place(0, 0)
                                                }
                                            },
                                )
                            }

                            item(key = "version_banner", contentType = "version_card") {
                                AboutVersionBannerCard(
                                    versionName = versionInfo.versionName,
                                    versionCode = versionInfo.versionCode,
                                    onClick = onCheckUpdate,
                                    modifier = constrainedCardModifier.padding(bottom = UiDimens.Large),
                                )
                            }

                            item(key = "spec_grid", contentType = "spec_grid") {
                                AudioSpecGrid(
                                    driverStatus = driverStatus,
                                    aidlModeActive = aidlModeActive,
                                    onDriverVersionClick = {
                                        if (debugModeEnabled) {
                                            coroutineScope.showViperSnackbar(snackbarHostState, debugAlreadyEnabledStr)
                                        } else {
                                            debugTapCount++
                                            if (debugTapCount >= 7) {
                                                debugTapCount = 0
                                                onDebugUnlocked()
                                                coroutineScope.showViperSnackbar(snackbarHostState, debugEnabledStr)
                                            }
                                        }
                                    },
                                    onDriverStatusClick = {
                                        mountDriverStatusDialog = true
                                        showDriverStatusDialog = true
                                    },
                                    modifier = constrainedCardModifier.padding(bottom = UiDimens.Large),
                                )
                            }

                            item(key = "updates_title", contentType = "section_title") {
                                DialogSectionLabel(
                                    label = stringResource(R.string.about_updates_section),
                                    modifier = constrainedCardModifier.fillMaxWidth(),
                                )
                            }
                            item(key = "updates_card", contentType = "section_card") {
                                DialogCard(modifier = constrainedCardModifier.padding(bottom = UiDimens.Large)) {
                                    ToggleRow(
                                        label = stringResource(R.string.settings_include_rc_updates),
                                        subtitle = stringResource(R.string.settings_include_rc_updates_desc),
                                        checked = includeRcUpdates,
                                        onCheckedChange = onIncludeRcUpdatesChanged,
                                    )
                                }
                            }

                            item(key = "project_title", contentType = "section_title") {
                                DialogSectionLabel(
                                    label = stringResource(R.string.about_project_section),
                                    modifier = constrainedCardModifier.fillMaxWidth(),
                                )
                            }
                            item(key = "project_card", contentType = "section_card") {
                                DialogCard(modifier = constrainedCardModifier) {
                                    NavRow(
                                        label = sourceLabel,
                                        subtitle = GITHUB_REPO_DISPLAY,
                                        onClick = {
                                            openUrlOrCopy(context, GITHUB_SOURCE_URL, sourceLabel) {
                                                coroutineScope.showViperSnackbar(snackbarHostState, openLinkFailedStr)
                                            }
                                        },
                                    )
                                    RowDivider()
                                    NavRow(
                                        label = releasesLabel,
                                        subtitle = stringResource(R.string.update_view_on_github),
                                        onClick = {
                                            openUrlOrCopy(context, GITHUB_RELEASES_URL, releasesLabel) {
                                                coroutineScope.showViperSnackbar(snackbarHostState, openLinkFailedStr)
                                            }
                                        },
                                    )
                                    RowDivider()
                                    InfoRow(
                                        label = stringResource(R.string.about_license),
                                        value = stringResource(R.string.about_license_value),
                                    )
                                }
                            }
                        }
                    },
                ) { measurables, constraints ->
                    val relaxed = constraints.copy(minWidth = 0, minHeight = 0)
                    val heroPlaceable = measurables[0].measure(relaxed)
                    if (heroHeightPx.intValue != heroPlaceable.height) {
                        heroHeightPx.intValue = heroPlaceable.height
                    }
                    val listPlaceable = measurables[1].measure(relaxed)
                    val width = constraints.constrainWidth(maxOf(heroPlaceable.width, listPlaceable.width))
                    val height = constraints.constrainHeight(maxOf(heroPlaceable.height, listPlaceable.height))
                    layout(width, height) {
                        heroPlaceable.placeRelative(0, 0)
                        listPlaceable.placeRelative(0, 0)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutHeroHeader(
    versionName: String,
    versionCode: Long,
    isCompactHeight: Boolean,
    scrollProgress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconSize = if (isCompactHeight) HeroIconCompactSize else HeroIconSize
    val iconPx = with(density) { iconSize.roundToPx() }.coerceAtLeast(1)
    val launcherBitmap =
        remember(context, iconPx) {
            runCatching {
                ContextCompat.getDrawable(context, R.mipmap.ic_launcher)?.toBitmap(iconPx, iconPx)?.asImageBitmap()
            }.getOrNull()
        }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val iconFade = ((scrollProgress() - 0.30f) / 0.25f).coerceIn(0f, 1f)
                        alpha = 1f - iconFade
                        val scale = 1f - (iconFade * 0.06f)
                        scaleX = scale
                        scaleY = scale
                    }.squircleClip(HeroIconCorner),
            contentAlignment = Alignment.Center,
        ) {
            if (launcherBitmap != null) {
                Image(
                    bitmap = launcherBitmap,
                    contentDescription = null,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = HERO_ICON_SCALE
                                scaleY = HERO_ICON_SCALE
                            },
                )
            } else {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .squircleSurface(
                                color = MiuixTheme.colorScheme.primaryContainer,
                                cornerRadius = HeroIconCorner,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Tune,
                        contentDescription = null,
                        weight = SymbolWeights.Medium,
                        tint = MiuixTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(UiDimens.HeroPowerIconSize),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactHeight) UiDimens.Medium else UiDimens.Standard))

        Text(
            text = stringResource(R.string.app_name),
            style = MiuixTheme.textStyles.title1,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier =
                Modifier.graphicsLayer {
                    val titleFade = ((scrollProgress() - 0.15f) / 0.25f).coerceIn(0f, 1f)
                    alpha = 1f - titleFade
                    val scale = 1f - (titleFade * 0.04f)
                    scaleX = scale
                    scaleY = scale
                },
        )

        if (versionName.isNotEmpty()) {
            Spacer(modifier = Modifier.height(UiDimens.Compact))
            Box(
                modifier =
                    Modifier
                        .graphicsLayer {
                            val badgeFade = ((scrollProgress() - 0.02f) / 0.20f).coerceIn(0f, 1f)
                            alpha = 1f - badgeFade
                            val scale = 1f - (badgeFade * 0.04f)
                            scaleX = scale
                            scaleY = scale
                        }.squircleSurface(
                            color = MiuixTheme.colorScheme.secondaryContainer,
                            cornerRadius = UiDimens.Large,
                        ).padding(horizontal = UiDimens.Large, vertical = UiDimens.XSmall),
            ) {
                Text(
                    text = if (versionCode > 0L) "v$versionName ($versionCode)" else "v$versionName",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AboutVersionBannerCard(
    versionName: String,
    versionCode: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Card(
        onClick = onClick,
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        insideMargin = PaddingValues(UiDimens.Standard),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_app_version),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(modifier = Modifier.height(UiDimens.Tiny))
                Text(
                    text =
                        when {
                            versionName.isEmpty() -> "-"
                            versionCode > 0L -> "$versionName ($versionCode)"
                            else -> versionName
                        },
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
private fun AudioSpecGrid(
    driverStatus: DriverStatus,
    aidlModeActive: Boolean,
    onDriverVersionClick: () -> Unit,
    onDriverStatusClick: () -> Unit,
    modifier: Modifier = Modifier,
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
                    onClick = onDriverVersionClick,
                    modifier = Modifier.fillMaxWidth(),
                )
                SpecTile(
                    label = stringResource(R.string.settings_driver_arch),
                    value = driverArchValue,
                    modifier = Modifier.fillMaxWidth(),
                )
                SpecTile(
                    label = stringResource(R.string.about_spec_backend),
                    value = backendValue,
                    indicatorColor = backendIndicator,
                    modifier = Modifier.fillMaxWidth(),
                )
                SpecTile(
                    label = stringResource(R.string.menu_driver_status),
                    value = statusValue,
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
                        onClick = onDriverVersionClick,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SpecTile(
                        label = stringResource(R.string.settings_driver_arch),
                        value = driverArchValue,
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
                        indicatorColor = backendIndicator,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SpecTile(
                        label = stringResource(R.string.menu_driver_status),
                        value = statusValue,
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
    secondary: String? = null,
    indicatorColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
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
    }

    if (onClick != null) {
        Card(
            onClick = onClick,
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            insideMargin = PaddingValues(UiDimens.Standard),
            modifier = modifier,
        ) {
            content()
        }
    } else {
        Card(
            insideMargin = PaddingValues(UiDimens.Standard),
            modifier = modifier,
        ) {
            content()
        }
    }
}
