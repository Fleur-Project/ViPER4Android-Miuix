package com.llsl.viper4android.ui.screens.about

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperBlurEnabled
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
import com.llsl.viper4android.ui.screens.setup.DriverDownloadDialogHost
import com.llsl.viper4android.ui.screens.setup.DriverDownloadState
import com.llsl.viper4android.ui.screens.status.DiagnosticInput
import com.llsl.viper4android.ui.screens.status.DriverStatusDialog
import com.llsl.viper4android.ui.screens.status.ProcessingDiagnosis
import com.llsl.viper4android.utils.ReleaseInfo
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Duration.Companion.milliseconds

private const val GITHUB_SOURCE_URL = "https://github.com/Fleur-Project/ViPER4Android-Miuix"
private const val GITHUB_RELEASES_URL = "$GITHUB_SOURCE_URL/releases"
private const val GITHUB_REPO_DISPLAY = "Fleur-Project/ViPER4Android-Miuix"
private const val TELEGRAM_CHANNEL_URL = "https://t.me/v4amiuix"
private const val TELEGRAM_CHANNEL_DISPLAY = "t.me/v4amiuix"

private val UPSTREAM_CREDITS =
    listOf(
        CreditLink(
            title = "ViPER4Android",
            subtitleRes = R.string.about_credit_viper4android_desc,
            url = "https://github.com/likelikeslike/ViPER4Android",
        ),
        CreditLink(
            title = "ViPERFX_RE",
            subtitleRes = R.string.about_credit_viperfx_re_desc,
            url = "https://github.com/likelikeslike/ViPERFX_RE",
        ),
        CreditLink(
            title = "Miuix",
            subtitleRes = R.string.about_credit_miuix_desc,
            url = "https://github.com/compose-miuix-ui/miuix",
        ),
        CreditLink(
            title = "AndroidLiquidGlass",
            subtitleRes = R.string.about_credit_liquid_glass_desc,
            url = "https://github.com/Kyant0/AndroidLiquidGlass",
        ),
        CreditLink(
            title = "Zhuhang & ViPER520",
            subtitleRes = R.string.about_credit_original_desc,
        ),
        CreditLink(
            title = "Martmists, Iscle & llsl",
            subtitleRes = R.string.about_credit_dsp_re_desc,
        ),
    )

private val TRANSLATOR_CREDITS =
    listOf(
        CreditLink(
            title = "@maurerdv",
            subtitleRes = R.string.about_translator_ru,
            url = "https://github.com/maurerdv",
        ),
        CreditLink(
            title = "@Arissekai",
            subtitleRes = R.string.about_translator_zh_cn,
            url = "https://github.com/Arissekai",
        ),
    )

private val CompactHeroHeightThreshold = 480.dp
private val AboutMaxContentWidth = 600.dp
private val HeroSpacerExtraHeight = 126.dp

private fun computeHeroScrollProgress(listState: LazyListState): Float =
    when {
        listState.firstVisibleItemIndex > 0 -> {
            1f
        }

        else -> {
            val spacer = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "hero_spacer" }
            if (spacer != null && spacer.size > 0) {
                (listState.firstVisibleItemScrollOffset.toFloat() / spacer.size).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
    }

@Composable
fun AboutScreen(
    driverStatus: DriverStatus,
    aidlModeActive: Boolean,
    debugModeEnabled: Boolean,
    autoCheckUpdates: Boolean,
    includeRcUpdates: Boolean,
    updateState: UpdateState,
    driverDownloadState: DriverDownloadState = DriverDownloadState(),
    diagnosis: ProcessingDiagnosis? = null,
    diagnosticInput: DiagnosticInput? = null,
    isTopRoute: Boolean = true,
    onRefreshDriverStatus: () -> Unit,
    onDebugUnlocked: () -> Unit,
    onAutoCheckUpdatesChanged: (Boolean) -> Unit,
    onIncludeRcUpdatesChanged: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadInstallUpdate: (ReleaseInfo, () -> Unit) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissUpdate: () -> Unit,
    onOpenDriverDownload: () -> Unit = {},
    onSelectDriverAsset: (String) -> Unit = {},
    onStartDriverDownload: () -> Unit = {},
    onSaveDownloadedDriver: (String, Uri, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onOpenDownloadedDriver: (String, String) -> Boolean = { _, _ -> false },
    onRetryDriverDownload: () -> Unit = {},
    onCancelDriverDownload: () -> Unit = {},
    onDismissDriverDownload: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val versionInfo = remember(context) { readAppVersionInfo(context) }

    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    val showTopBarTitle by remember { derivedStateOf { computeHeroScrollProgress(listState) >= 0.55f } }
    val topBarTitleAlpha by animateFloatAsState(
        targetValue = if (showTopBarTitle) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "aboutTopBarTitleAlpha",
    )
    val isContentScrolled by remember(scrollBehavior) {
        derivedStateOf {
            computeHeroScrollProgress(listState) >= 0.35f || scrollBehavior.state.overscrollOffset < -1f
        }
    }
    val hideHeroSemantics by remember {
        derivedStateOf { computeHeroScrollProgress(listState) >= 0.55f }
    }

    var showDriverStatusDialog by remember { mutableStateOf(false) }
    var mountDriverStatusDialog by remember { mutableStateOf(false) }
    var debugTapCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onRefreshDriverStatus()
    }

    if (showDriverStatusDialog) {
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    onRefreshDriverStatus()
                    delay(500.milliseconds)
                }
            }
        }
    }

    ViperLayeredScaffold(
        topBar = { contentBackdrop ->
            val blurEnabled = LocalViperBlurEnabled.current
            GlassTopAppBar(
                title = stringResource(R.string.settings_about_section),
                isContentScrolled = isContentScrolled,
                expandable = false,
                progressiveBlur = contentBackdrop != null,
                backdrop = contentBackdrop,
                titleBlurRadius = if (blurEnabled) GlassTopAppBarDefaults.TitleBlurRadius else UiDimens.None,
                scrollBehavior = scrollBehavior,
                titleAlpha = { topBarTitleAlpha },
                backgroundAlpha = { ((computeHeroScrollProgress(listState) - 0.35f) / 0.25f).coerceIn(0f, 1f) },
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
                active = isTopRoute && !showDriverStatusDialog && !driverDownloadState.dialogOpen,
            )

            val driverUpdateTag =
                driverDownloadState.release?.tagName?.takeIf {
                    driverDownloadState.isUpdateFor(driverStatus.installed, driverStatus.versionName)
                }

            DriverDownloadDialogHost(
                state = driverDownloadState,
                driverStatus = driverStatus,
                currentAppVersion = versionInfo.versionName,
                active =
                    isTopRoute &&
                        !showDriverStatusDialog &&
                        (driverDownloadState.dialogOpen || updateState.release == null),
                onSelectAsset = onSelectDriverAsset,
                onStartDownload = onStartDriverDownload,
                onSaveToUri = onSaveDownloadedDriver,
                onOpenWithManager = onOpenDownloadedDriver,
                onRetry = onRetryDriverDownload,
                onCancelDownload = onCancelDriverDownload,
                onDismiss = onDismissDriverDownload,
            )

            if (mountDriverStatusDialog) {
                DriverStatusDialog(
                    driverStatus = driverStatus,
                    show = showDriverStatusDialog,
                    driverUpdateTag = driverUpdateTag,
                    onDownloadDriver = onOpenDriverDownload,
                    diagnosis = diagnosis,
                    diagnosticInput = diagnosticInput,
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
        val spacerExtraPx = with(density) { HeroSpacerExtraHeight.roundToPx() }

        val debugEnabledStr = stringResource(R.string.debug_mode_enabled)
        val debugAlreadyEnabledStr = stringResource(R.string.debug_already_enabled)
        val openLinkFailedStr = stringResource(R.string.update_open_link_failed)
        val sourceLabel = stringResource(R.string.about_source_code)
        val releasesLabel = stringResource(R.string.about_releases)
        val telegramChannelLabel = stringResource(R.string.about_telegram_channel)

        AboutHeroBackdrop(
            scrollProgress = { computeHeroScrollProgress(listState) },
            isActive = isTopRoute,
            modifier = Modifier.fillMaxSize(),
        ) { heroBackdrop ->
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompactHeight = maxHeight < CompactHeroHeightThreshold
                val constrainedCardModifier = Modifier.widthIn(max = AboutMaxContentWidth)

                SubcomposeLayout(modifier = Modifier.fillMaxSize()) { constraints ->
                    val relaxed = constraints.copy(minWidth = 0, minHeight = 0)
                    val heroPlaceables =
                        subcompose("hero") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                AboutHeroHeader(
                                    versionName = versionInfo.versionName,
                                    versionCode = versionInfo.versionCode,
                                    isCompactHeight = isCompactHeight,
                                    scrollProgress = { computeHeroScrollProgress(listState) },
                                    heroBackdrop = heroBackdrop,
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
                        }.map { it.measure(relaxed) }

                    val heroHeightPx = heroPlaceables.maxOfOrNull { it.height } ?: 0
                    val heroWidthPx = heroPlaceables.maxOfOrNull { it.width } ?: 0
                    val spacerHeightDp = with(density) { (heroHeightPx - topPaddingPx + spacerExtraPx).coerceAtLeast(0).toDp() }

                    val listPlaceables =
                        subcompose("list") {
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
                                                .height(spacerHeightDp),
                                    )
                                }

                                item(key = "about_body", contentType = "body") {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Spacer(modifier = Modifier.fillParentMaxHeight())
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            AboutVersionBannerCard(
                                                onClick = onCheckUpdate,
                                                heroBackdrop = heroBackdrop,
                                                modifier = constrainedCardModifier.padding(bottom = UiDimens.Large),
                                            )

                                            AudioSpecGrid(
                                                driverStatus = driverStatus,
                                                aidlModeActive = aidlModeActive,
                                                heroBackdrop = heroBackdrop,
                                                onDriverVersionClick = {
                                                    if (debugModeEnabled) {
                                                        coroutineScope.showViperSnackbar(
                                                            snackbarHostState,
                                                            debugAlreadyEnabledStr,
                                                        )
                                                    } else {
                                                        debugTapCount++
                                                        if (debugTapCount >= 7) {
                                                            debugTapCount = 0
                                                            onDebugUnlocked()
                                                            coroutineScope.showViperSnackbar(
                                                                snackbarHostState,
                                                                debugEnabledStr,
                                                            )
                                                        }
                                                    }
                                                },
                                                onDriverStatusClick = {
                                                    mountDriverStatusDialog = true
                                                    showDriverStatusDialog = true
                                                },
                                                modifier = constrainedCardModifier.padding(bottom = UiDimens.Large),
                                            )

                                            DialogSectionLabel(
                                                label = stringResource(R.string.about_updates_section),
                                                modifier = constrainedCardModifier.fillMaxWidth(),
                                            )

                                            val driverUpdateTag =
                                                driverDownloadState.release?.tagName?.takeIf {
                                                    driverDownloadState.isUpdateFor(
                                                        driverStatus.installed,
                                                        driverStatus.versionName,
                                                    )
                                                }
                                            val driverRowSubtitle =
                                                when {
                                                    driverStatus.probed && !driverStatus.installed -> {
                                                        stringResource(R.string.about_driver_module_missing)
                                                    }

                                                    driverUpdateTag != null -> {
                                                        stringResource(R.string.about_driver_module_update, driverUpdateTag)
                                                    }

                                                    driverDownloadState.release != null -> {
                                                        stringResource(
                                                            R.string.about_driver_module_latest,
                                                            driverDownloadState.release.tagName,
                                                        )
                                                    }

                                                    else -> {
                                                        stringResource(R.string.about_driver_module_check)
                                                    }
                                                }
                                            GlassCard(
                                                colors = aboutCardColors(heroBackdrop),
                                                insideMargin = PaddingValues(UiDimens.None),
                                                modifier =
                                                    constrainedCardModifier
                                                        .fillMaxWidth()
                                                        .padding(bottom = UiDimens.Large),
                                            ) {
                                                Column {
                                                    NavRow(
                                                        label = stringResource(R.string.about_driver_module),
                                                        subtitle = driverRowSubtitle,
                                                        statusColor =
                                                            when {
                                                                driverStatus.probed && !driverStatus.installed -> {
                                                                    MiuixTheme.colorScheme.error
                                                                }

                                                                driverUpdateTag != null -> {
                                                                    MiuixTheme.colorScheme.primary
                                                                }

                                                                else -> {
                                                                    null
                                                                }
                                                            },
                                                        onClick = onOpenDriverDownload,
                                                    )
                                                    RowDivider()
                                                    ToggleRow(
                                                        label = stringResource(R.string.settings_auto_check_updates),
                                                        subtitle = stringResource(R.string.settings_auto_check_updates_desc),
                                                        checked = autoCheckUpdates,
                                                        onCheckedChange = onAutoCheckUpdatesChanged,
                                                    )
                                                    RowDivider()
                                                    ToggleRow(
                                                        label = stringResource(R.string.settings_include_rc_updates),
                                                        subtitle = stringResource(R.string.settings_include_rc_updates_desc),
                                                        checked = includeRcUpdates,
                                                        onCheckedChange = onIncludeRcUpdatesChanged,
                                                    )
                                                }
                                            }

                                            val openExternalLink: (String, String) -> Unit = { url, label ->
                                                openUrlOrCopy(context, url, label) {
                                                    coroutineScope.showViperSnackbar(
                                                        snackbarHostState,
                                                        openLinkFailedStr,
                                                    )
                                                }
                                            }

                                            DialogSectionLabel(
                                                label = stringResource(R.string.about_project_section),
                                                modifier = constrainedCardModifier.fillMaxWidth(),
                                            )

                                            GlassCard(
                                                colors = aboutCardColors(heroBackdrop),
                                                insideMargin = PaddingValues(UiDimens.None),
                                                modifier =
                                                    constrainedCardModifier
                                                        .fillMaxWidth()
                                                        .padding(bottom = UiDimens.Large),
                                            ) {
                                                Column {
                                                    NavRow(
                                                        label = sourceLabel,
                                                        subtitle = GITHUB_REPO_DISPLAY,
                                                        onClick = { openExternalLink(GITHUB_SOURCE_URL, sourceLabel) },
                                                    )
                                                    RowDivider()
                                                    NavRow(
                                                        label = releasesLabel,
                                                        subtitle = stringResource(R.string.update_view_on_github),
                                                        onClick = { openExternalLink(GITHUB_RELEASES_URL, releasesLabel) },
                                                    )
                                                    RowDivider()
                                                    NavRow(
                                                        label = telegramChannelLabel,
                                                        subtitle =
                                                            stringResource(
                                                                R.string.about_telegram_channel_desc,
                                                                TELEGRAM_CHANNEL_DISPLAY,
                                                            ),
                                                        onClick = {
                                                            openExternalLink(TELEGRAM_CHANNEL_URL, telegramChannelLabel)
                                                        },
                                                    )
                                                    RowDivider()
                                                    InfoRow(
                                                        label = stringResource(R.string.about_license),
                                                        value = stringResource(R.string.about_license_value),
                                                    )
                                                }
                                            }

                                            DialogSectionLabel(
                                                label = stringResource(R.string.about_credits_section),
                                                modifier = constrainedCardModifier.fillMaxWidth(),
                                            )

                                            CreditsSectionCard(
                                                links = UPSTREAM_CREDITS,
                                                heroBackdrop = heroBackdrop,
                                                onOpenLink = openExternalLink,
                                                modifier = constrainedCardModifier.padding(bottom = UiDimens.Large),
                                            )

                                            DialogSectionLabel(
                                                label = stringResource(R.string.about_translators_section),
                                                modifier = constrainedCardModifier.fillMaxWidth(),
                                            )

                                            CreditsSectionCard(
                                                links = TRANSLATOR_CREDITS,
                                                heroBackdrop = heroBackdrop,
                                                onOpenLink = openExternalLink,
                                                modifier = constrainedCardModifier,
                                            )
                                        }
                                    }
                                }
                            }
                        }.map { it.measure(relaxed) }

                    val listWidthPx = listPlaceables.maxOfOrNull { it.width } ?: 0
                    val listHeightPx = listPlaceables.maxOfOrNull { it.height } ?: 0
                    val width = constraints.constrainWidth(maxOf(heroWidthPx, listWidthPx))
                    val height = constraints.constrainHeight(maxOf(heroHeightPx, listHeightPx))
                    layout(width, height) {
                        heroPlaceables.forEach { it.placeRelative(0, 0) }
                        listPlaceables.forEach { it.placeRelative(0, 0) }
                    }
                }
            }
        }
    }
}
