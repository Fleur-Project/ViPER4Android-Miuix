package com.llsl.viper4android.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.FavoriteRotation
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.isWideScreenWindow
import com.llsl.viper4android.ui.screens.main.DriverStatus
import com.llsl.viper4android.ui.screens.main.TuneCategory
import com.llsl.viper4android.ui.screens.main.activeCount
import com.llsl.viper4android.ui.screens.main.signalStages
import com.llsl.viper4android.ui.screens.main.totalCount
import com.llsl.viper4android.ui.screens.status.ProcessingDiagnosis
import com.llsl.viper4android.ui.screens.status.ProcessingDiagnosisCode
import com.llsl.viper4android.ui.screens.status.diagnosisAccentColor
import com.llsl.viper4android.ui.screens.status.diagnosisTitleRes
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Compress
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import top.yukonga.miuix.kmp.icon.symbol.Surround
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

private const val MAX_HOME_FAVORITES = 4
private val HomeWideMaxContentWidth = 840.dp

@Composable
fun HomePage(
    state: EffectState,
    driverStatus: DriverStatus,
    activeDeviceName: String,
    lastLoaded: String?,
    quickControlKeys: List<String>,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onToggleMaster: (Boolean) -> Unit,
    onToggleQuickControl: (String, Boolean) -> Unit,
    onCustomizeQuickControls: () -> Unit,
    onOpenTuneCategory: (TuneCategory) -> Unit,
    onSaveCurrent: () -> Unit,
    onOpenPresets: () -> Unit,
    modifier: Modifier = Modifier,
    bypassed: Boolean = false,
    onToggleBypass: (Boolean) -> Unit = {},
    diagnosis: ProcessingDiagnosis? = null,
    lastLoadedPresetId: Long? = null,
    setupBannerRes: Int? = null,
    onOpenSetup: () -> Unit = {},
    onOpenDriverStatus: () -> Unit = {},
    favoritePresets: List<Preset> = emptyList(),
    onLoadPreset: (Long) -> Unit = {},
    onOrderFavorites: () -> Unit = {},
) {
    val quickControlItems =
        remember(quickControlKeys) {
            QuickControlsCatalog.resolveItems(QuickControlsCatalog.sanitizeKeys(quickControlKeys))
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWindow = isWideScreenWindow(maxWidth, maxHeight)
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            overscrollEffect = null,
            horizontalAlignment = if (isWideWindow) Alignment.CenterHorizontally else Alignment.Start,
            modifier = modifier,
        ) {
            if (isWideWindow) {
                item(key = "home_wide_hero", contentType = "wide_hero") {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = HomeWideMaxContentWidth),
                    ) {
                        if (setupBannerRes != null) {
                            SetupAttentionBanner(
                                message = stringResource(setupBannerRes),
                                onClick = onOpenSetup,
                                modifier = Modifier.padding(bottom = UiDimens.Large),
                            )
                        }
                        MasterHero(
                            masterOn = state.masterEnable,
                            bypassed = bypassed,
                            driverStatus = driverStatus,
                            diagnosis = diagnosis,
                            deviceName = activeDeviceName,
                            onToggle = { onToggleMaster(!state.masterEnable) },
                            onToggleBypass = onToggleBypass,
                            onOpenDriverStatus = onOpenDriverStatus,
                            modifier = Modifier.padding(bottom = UiDimens.Large),
                        )
                    }
                }
                item(key = "home_wide_columns", contentType = "wide_columns") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                        verticalAlignment = Alignment.Top,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .widthIn(max = HomeWideMaxContentWidth),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            HomeSectionHeader(label = stringResource(R.string.home_signal_path))
                            SignalPathCard(
                                state = state,
                                onOpenTuneCategory = onOpenTuneCategory,
                                modifier = Modifier.padding(bottom = UiDimens.Large),
                            )
                            HomeSectionHeader(
                                label = stringResource(R.string.menu_presets),
                                actionLabel = stringResource(R.string.home_favorites_order_action),
                                actionEnabled = favoritePresets.size >= 2,
                                onAction = onOrderFavorites,
                            )
                            PresetsCard(
                                lastLoaded = lastLoaded,
                                lastLoadedPresetId = lastLoadedPresetId,
                                favoritePresets = favoritePresets,
                                onLoadPreset = onLoadPreset,
                                onSaveCurrent = onSaveCurrent,
                                onOpenPresets = onOpenPresets,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            HomeSectionHeader(
                                label = stringResource(R.string.home_quick_controls),
                                actionLabel = stringResource(R.string.action_customize),
                                onAction = onCustomizeQuickControls,
                            )
                            if (!state.masterEnable) {
                                QuickControlsPrerequisiteHint()
                            }
                            DialogCard {
                                quickControlItems.forEachIndexed { index, item ->
                                    ToggleRow(
                                        label = stringResource(item.labelRes),
                                        checked = item.isEnabled(state),
                                        enabled = state.masterEnable,
                                        onCheckedChange = { enabled -> onToggleQuickControl(item.key, enabled) },
                                    )
                                    if (index != quickControlItems.lastIndex) {
                                        RowDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (setupBannerRes != null) {
                    item(key = "setup_attention_banner", contentType = "setup_banner") {
                        SetupAttentionBanner(
                            message = stringResource(setupBannerRes),
                            onClick = onOpenSetup,
                            modifier = Modifier.padding(bottom = UiDimens.Large),
                        )
                    }
                }
                item(key = "master_hero", contentType = "hero") {
                    MasterHero(
                        masterOn = state.masterEnable,
                        bypassed = bypassed,
                        driverStatus = driverStatus,
                        diagnosis = diagnosis,
                        deviceName = activeDeviceName,
                        onToggle = { onToggleMaster(!state.masterEnable) },
                        onToggleBypass = onToggleBypass,
                        onOpenDriverStatus = onOpenDriverStatus,
                        modifier = Modifier.padding(bottom = UiDimens.Large),
                    )
                }

                item(key = "signal_path_title", contentType = "section_title") {
                    HomeSectionHeader(label = stringResource(R.string.home_signal_path))
                }
                item(key = "signal_path", contentType = "section_card") {
                    SignalPathCard(
                        state = state,
                        onOpenTuneCategory = onOpenTuneCategory,
                        modifier = Modifier.padding(bottom = UiDimens.Large),
                    )
                }

                item(key = "presets_title", contentType = "section_title") {
                    HomeSectionHeader(
                        label = stringResource(R.string.menu_presets),
                        actionLabel = stringResource(R.string.home_favorites_order_action),
                        actionEnabled = favoritePresets.size >= 2,
                        onAction = onOrderFavorites,
                    )
                }
                item(key = "presets", contentType = "section_card") {
                    PresetsCard(
                        lastLoaded = lastLoaded,
                        lastLoadedPresetId = lastLoadedPresetId,
                        favoritePresets = favoritePresets,
                        onLoadPreset = onLoadPreset,
                        onSaveCurrent = onSaveCurrent,
                        onOpenPresets = onOpenPresets,
                        modifier = Modifier.padding(bottom = UiDimens.Large),
                    )
                }

                item(key = "quick_controls_title", contentType = "section_title") {
                    HomeSectionHeader(
                        label = stringResource(R.string.home_quick_controls),
                        actionLabel = stringResource(R.string.action_customize),
                        onAction = onCustomizeQuickControls,
                    )
                }
                if (!state.masterEnable) {
                    item(key = "quick_controls_hint", contentType = "section_hint") {
                        QuickControlsPrerequisiteHint()
                    }
                }
                itemsIndexed(
                    items = quickControlItems,
                    key = { _, item -> "qc:${item.key}" },
                    contentType = { _, _ -> "quick_control" },
                ) { index, item ->
                    GroupedCardRow(
                        isFirst = index == 0,
                        isLast = index == quickControlItems.lastIndex,
                    ) {
                        Column {
                            ToggleRow(
                                label = stringResource(item.labelRes),
                                checked = item.isEnabled(state),
                                enabled = state.masterEnable,
                                onCheckedChange = { enabled -> onToggleQuickControl(item.key, enabled) },
                            )
                            if (index != quickControlItems.lastIndex) {
                                RowDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalPathCard(
    state: EffectState,
    onOpenTuneCategory: (TuneCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogCard(modifier = modifier) {
        signalStages.forEachIndexed { index, stage ->
            val activeStageCount = stage.activeCount(state)
            NavRow(
                label = stringResource(stage.labelRes),
                subtitle =
                    stringResource(
                        R.string.home_stage_count,
                        activeStageCount,
                        stage.totalCount(),
                    ),
                leadingSymbol = stage.symbol(),
                statusColor =
                    if (activeStageCount > 0) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        null
                    },
                onClick = { onOpenTuneCategory(stage) },
            )
            if (index != signalStages.lastIndex) {
                RowDivider()
            }
        }
    }
}

@Composable
private fun PresetsCard(
    lastLoaded: String?,
    lastLoadedPresetId: Long?,
    favoritePresets: List<Preset>,
    onLoadPreset: (Long) -> Unit,
    onSaveCurrent: () -> Unit,
    onOpenPresets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleFavorites = remember(favoritePresets) { favoritePresets.take(MAX_HOME_FAVORITES) }
    val hiddenFavoritesCount = (favoritePresets.size - visibleFavorites.size).coerceAtLeast(0)
    val nextFavorite =
        remember(favoritePresets, lastLoadedPresetId) {
            if (favoritePresets.size >= 2) {
                FavoriteRotation.nextPreset(favoritePresets, lastLoadedPresetId)
            } else {
                null
            }
        }
    val nextIsHidden = nextFavorite != null && visibleFavorites.none { it.id == nextFavorite.id }
    val activeLabel = stringResource(R.string.status_active)
    val nextLabel = stringResource(R.string.home_favorite_next)

    DialogCard(modifier = modifier) {
        InfoRow(
            label = stringResource(R.string.home_last_loaded),
            value = lastLoaded ?: stringResource(R.string.home_none_loaded),
        )
        if (nextIsHidden) {
            RowDivider()
            InfoRow(
                label = nextLabel,
                value = nextFavorite.name,
                onClick = { onLoadPreset(nextFavorite.id) },
            )
        }
        visibleFavorites.forEach { favorite ->
            val isActive = lastLoadedPresetId != null && favorite.id == lastLoadedPresetId
            val isNext = nextFavorite != null && favorite.id == nextFavorite.id
            val rowSubtitle =
                when {
                    isActive -> activeLabel
                    isNext -> nextLabel
                    else -> null
                }
            RowDivider()
            HomeActionRow(
                label = favorite.name,
                subtitle = rowSubtitle,
                leadingSymbol = MiuixIcons.Symbol.FavoritesFill,
                iconTint =
                    if (isActive) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                stateDesc = rowSubtitle,
                onClick = { onLoadPreset(favorite.id) },
            )
        }
        RowDivider()
        HomeActionRow(
            label = stringResource(R.string.home_save_current),
            subtitle = stringResource(R.string.home_save_current_desc),
            leadingSymbol = MiuixIcons.Symbol.Add,
            iconTint = MiuixTheme.colorScheme.primary,
            onClick = onSaveCurrent,
        )
        RowDivider()
        NavRow(
            label = stringResource(R.string.home_open_presets),
            subtitle =
                if (hiddenFavoritesCount > 0) {
                    stringResource(R.string.home_open_presets_more_favorites, hiddenFavoritesCount)
                } else {
                    stringResource(R.string.home_open_presets_desc)
                },
            leadingSymbol = MiuixIcons.Symbol.Playlist,
            onClick = onOpenPresets,
        )
    }
}

@Composable
private fun HomeActionRow(
    label: String,
    leadingSymbol: VariableSymbol,
    iconTint: Color,
    onClick: () -> Unit,
    subtitle: String? = null,
    stateDesc: String? = null,
) {
    BasicComponent(
        title = label,
        summary = subtitle,
        startAction = {
            Symbol(
                symbol = leadingSymbol,
                contentDescription = null,
                weight = SymbolWeights.Regular,
                tint = iconTint,
                modifier = Modifier.size(UiDimens.IconLarge),
            )
        },
        onClick = onClick,
        modifier =
            if (stateDesc != null) {
                Modifier.semantics { stateDescription = stateDesc }
            } else {
                Modifier
            },
    )
}

@Composable
private fun HomeSectionHeader(
    label: String,
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = UiDimens.MinTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallTitle(
            text = label,
            insideMargin = PaddingValues(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                text = actionLabel,
                onClick = onAction,
                enabled = actionEnabled,
                colors =
                    ButtonDefaults.textButtonColors(
                        color = Color.Transparent,
                        disabledColor = Color.Transparent,
                        textColor = MiuixTheme.colorScheme.primary,
                        disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                    ),
                minWidth = UiDimens.None,
                minHeight = UiDimens.MinTouchTarget,
                insideMargin = PaddingValues(horizontal = UiDimens.Standard, vertical = UiDimens.Small),
                textStyle = MiuixTheme.textStyles.footnote1,
            )
        }
    }
}

@Composable
private fun QuickControlsPrerequisiteHint() {
    Text(
        text = stringResource(R.string.home_quick_controls_requires_master),
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = UiDimens.Standard)
                .padding(bottom = UiDimens.Medium),
    )
}

@Composable
private fun MasterHero(
    masterOn: Boolean,
    bypassed: Boolean,
    driverStatus: DriverStatus,
    diagnosis: ProcessingDiagnosis?,
    deviceName: String,
    onToggle: () -> Unit,
    onToggleBypass: (Boolean) -> Unit,
    onOpenDriverStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val canToggleMaster = !driverStatus.probed || driverStatus.installed || masterOn
    val resolvedCode =
        diagnosis?.code
            ?: when {
                !driverStatus.probed -> ProcessingDiagnosisCode.CheckingDriver
                !driverStatus.installed -> ProcessingDiagnosisCode.DriverMissing
                !masterOn -> ProcessingDiagnosisCode.MasterOff
                bypassed -> ProcessingDiagnosisCode.Bypassed
                driverStatus.streaming -> ProcessingDiagnosisCode.Processing
                else -> ProcessingDiagnosisCode.WaitingForPlayback
            }
    val stateDesc =
        stringResource(
            when {
                !masterOn -> R.string.status_inactive
                bypassed -> R.string.qs_tile_bypass_on
                else -> R.string.status_active
            },
        )
    val stateColor by
        animateColorAsState(
            targetValue =
                when {
                    !canToggleMaster -> MiuixTheme.colorScheme.disabledOnSurface
                    masterOn -> MiuixTheme.colorScheme.onSurface
                    else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
            label = "masterStateColor",
        )
    val powerContainerColor by
        animateColorAsState(
            targetValue =
                if (masterOn) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.surfaceContainerHighest
                },
            label = "masterPowerContainer",
        )
    val powerContentColor by
        animateColorAsState(
            targetValue =
                when {
                    !canToggleMaster -> MiuixTheme.colorScheme.disabledOnSurface
                    masterOn -> MiuixTheme.colorScheme.onPrimary
                    else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
            label = "masterPowerContent",
        )
    val driverStatusColor = diagnosisAccentColor(resolvedCode)
    val toggleInteractionSource = remember { MutableInteractionSource() }
    Card(
        insideMargin = PaddingValues(UiDimens.None),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = canToggleMaster,
                        interactionSource = toggleInteractionSource,
                        indication = LocalIndication.current,
                        role = Role.Switch,
                        onClick = {
                            haptic.performHapticFeedback(
                                if (masterOn) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                            )
                            onToggle()
                        },
                    ).semantics(mergeDescendants = true) {
                        toggleableState = ToggleableState(masterOn)
                        stateDescription = stateDesc
                    }.padding(UiDimens.Standard),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.master_enable),
                    style = MiuixTheme.textStyles.title3,
                    color =
                        if (canToggleMaster) {
                            MiuixTheme.colorScheme.onSurface
                        } else {
                            MiuixTheme.colorScheme.disabledOnSurface
                        },
                )
                Spacer(modifier = Modifier.height(UiDimens.XSmall))
                Text(
                    text = stateDesc,
                    style = MiuixTheme.textStyles.body2,
                    color = stateColor,
                )
                if (deviceName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(UiDimens.Tiny))
                    Text(
                        text = deviceName,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(UiDimens.Standard))
            Box(
                modifier =
                    Modifier
                        .size(UiDimens.HeroPowerButtonSize)
                        .clip(CircleShape)
                        .background(powerContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Power,
                    contentDescription = null,
                    weight = SymbolWeights.Medium,
                    tint = powerContentColor,
                    modifier = Modifier.size(UiDimens.HeroPowerIconSize),
                )
            }
        }
        if (masterOn && bypassed) {
            RowDivider()
            ToggleRow(
                label = stringResource(R.string.home_bypass),
                checked = true,
                enabled = true,
                onCheckedChange = onToggleBypass,
            )
        }
        RowDivider()
        NavRow(
            label = diagnosisSummaryText(resolvedCode, driverStatus),
            statusColor = driverStatusColor,
            onClick = onOpenDriverStatus,
        )
    }
}

@Composable
private fun diagnosisSummaryText(
    code: ProcessingDiagnosisCode,
    driverStatus: DriverStatus,
): String {
    val title = stringResource(diagnosisTitleRes(code))
    val showRate =
        (code == ProcessingDiagnosisCode.Processing || code == ProcessingDiagnosisCode.WaitingForPlayback) &&
            driverStatus.samplingRate > 0
    return if (showRate) {
        stringResource(
            R.string.home_status_with_rate,
            title,
            stringResource(R.string.home_sampling_rate, driverStatus.samplingRate),
        )
    } else {
        title
    }
}

private fun TuneCategory.symbol(): VariableSymbol =
    when (this) {
        TuneCategory.Dynamics -> MiuixIcons.Symbol.Compress
        TuneCategory.Tone -> MiuixIcons.Symbol.Tune
        TuneCategory.Space -> MiuixIcons.Symbol.Surround
        TuneCategory.Output -> MiuixIcons.Symbol.Speaker
        TuneCategory.All -> MiuixIcons.Symbol.Tune
    }

@Composable
private fun SetupAttentionBanner(
    message: String,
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
            Symbol(
                symbol = MiuixIcons.Symbol.Info,
                contentDescription = null,
                weight = SymbolWeights.Medium,
                tint = MiuixTheme.colorScheme.error,
                modifier = Modifier.size(UiDimens.IconMedium),
            )
            Spacer(modifier = Modifier.width(UiDimens.Medium))
            Text(
                text = message,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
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
