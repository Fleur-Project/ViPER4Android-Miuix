package com.llsl.viper4android.ui.screens.preset.components

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.llsl.viper4android.R
import com.llsl.viper4android.data.remote.CloudPresetDeviceFilter
import com.llsl.viper4android.data.remote.CloudPresetSyncStatus
import com.llsl.viper4android.data.remote.CloudRepoItem
import com.llsl.viper4android.data.remote.CloudResourceKind
import com.llsl.viper4android.ui.components.AlphabetFastScroller
import com.llsl.viper4android.ui.components.AlphabetIndexData
import com.llsl.viper4android.ui.components.AlphabetScrollerContentEndReserve
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.buildAlphabetIndex
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MIN_ITEMS_FOR_FAST_SCROLLER = 8

@Immutable
internal data class CloudSectionData(
    val savedItems: List<CloudRepoItem>,
    val availableIndexed: AlphabetIndexData<CloudRepoItem>,
) {
    val isEmpty: Boolean
        get() = savedItems.isEmpty() && availableIndexed.sortedItems.isEmpty()
}

internal fun partitionCloudItems(
    items: List<CloudRepoItem>,
    comparator: Comparator<CloudRepoItem>,
    isSaved: (CloudRepoItem) -> Boolean,
): List<CloudRepoItem> {
    val (saved, available) = items.partition(isSaved)
    return saved.sortedWith(comparator) + available.sortedWith(comparator)
}

internal fun buildCloudSectionData(
    items: List<CloudRepoItem>,
    comparator: Comparator<CloudRepoItem>,
    isSaved: (CloudRepoItem) -> Boolean,
): CloudSectionData {
    val (saved, available) = items.partition(isSaved)
    return CloudSectionData(
        savedItems = saved.sortedWith(comparator),
        availableIndexed =
            buildAlphabetIndex(
                items = available,
                comparator = comparator,
                nameSelector = { it.displayName },
            ),
    )
}

@Composable
internal fun CloudResourcePage(
    sections: CloudSectionData,
    staleError: String?,
    listState: LazyListState,
    contentPadding: PaddingValues,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    downloadingPaths: Set<String>,
    installedPresets: Set<String>,
    installedDdcs: Set<String>,
    installedKernels: Set<String>,
    onJumpScroll: (isAtTop: Boolean) -> Unit,
    onItemClick: (CloudRepoItem, Boolean) -> Unit,
    onItemLongClick: (CloudRepoItem) -> Unit,
    semanticErrorColor: Color,
    semanticSuccessColor: Color,
    modifier: Modifier = Modifier,
    syncStatuses: Map<String, CloudPresetSyncStatus> = emptyMap(),
    onResetFilter: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val savedItems = sections.savedItems
    val availableIndexed = sections.availableIndexed
    val availableItems = availableIndexed.sortedItems
    val hasSavedSection = savedItems.isNotEmpty()
    val hasAvailableSection = availableItems.isNotEmpty()
    val alphaHeaderCount =
        (if (staleError != null) 1 else 0) +
            if (hasSavedSection) {
                1 + savedItems.size + if (hasAvailableSection) 1 else 0
            } else {
                0
            }
    val showFastScroller by remember(availableItems, listState) {
        derivedStateOf {
            availableItems.size >= MIN_ITEMS_FOR_FAST_SCROLLER &&
                (listState.canScrollForward || listState.canScrollBackward)
        }
    }
    val effectivePadding =
        if (showFastScroller) {
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection) + AlphabetScrollerContentEndReserve,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            )
        } else {
            contentPadding
        }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = effectivePadding,
            overscrollEffect = null,
            modifier = modifier,
        ) {
            if (staleError != null) {
                item(key = "cloud_stale_warning", contentType = "cloud_stale_warning") {
                    Card(
                        insideMargin = PaddingValues(UiDimens.Large),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = UiDimens.Medium),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.Info,
                                contentDescription = null,
                                weight = SymbolWeights.Medium,
                                tint = semanticErrorColor,
                                modifier = Modifier.size(UiDimens.IconMedium),
                            )
                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                            Text(
                                text = stringResource(R.string.cloud_cached_warning, staleError),
                                style = MiuixTheme.textStyles.footnote1,
                                color = semanticErrorColor,
                            )
                        }
                    }
                }
            }

            if (sections.isEmpty) {
                if (onResetFilter != null) {
                    item(key = "cloud_filter_empty", contentType = "empty_filter") {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stringResource(R.string.cloud_filter_empty),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                Spacer(modifier = Modifier.height(UiDimens.Large))
                                val primaryColors = ButtonDefaults.buttonColorsPrimary()
                                Button(
                                    onClick = onResetFilter,
                                    colors = primaryColors,
                                ) {
                                    Text(
                                        text = stringResource(R.string.cloud_filter_reset),
                                        style = MiuixTheme.textStyles.button,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    centeredEmptyItem(R.string.cloud_empty)
                }
            } else {
                if (hasSavedSection) {
                    item(key = "cloud_section_saved", contentType = "section_header") {
                        DialogSectionLabel(
                            label = stringResource(R.string.cloud_section_saved, savedItems.size),
                        )
                    }
                    cloudRepoItems(
                        items = savedItems,
                        context = context,
                        isSelectionMode = isSelectionMode,
                        selectedPaths = selectedPaths,
                        downloadingPaths = downloadingPaths,
                        installedPresets = installedPresets,
                        installedDdcs = installedDdcs,
                        installedKernels = installedKernels,
                        syncStatuses = syncStatuses,
                        semanticSuccessColor = semanticSuccessColor,
                        onItemClick = onItemClick,
                        onItemLongClick = onItemLongClick,
                    )
                }
                if (hasAvailableSection) {
                    if (hasSavedSection) {
                        item(key = "cloud_section_available", contentType = "section_header") {
                            DialogSectionLabel(
                                label = stringResource(R.string.cloud_section_available),
                            )
                        }
                    }
                    cloudRepoItems(
                        items = availableItems,
                        context = context,
                        isSelectionMode = isSelectionMode,
                        selectedPaths = selectedPaths,
                        downloadingPaths = downloadingPaths,
                        installedPresets = installedPresets,
                        installedDdcs = installedDdcs,
                        installedKernels = installedKernels,
                        syncStatuses = syncStatuses,
                        semanticSuccessColor = semanticSuccessColor,
                        onItemClick = onItemClick,
                        onItemLongClick = onItemLongClick,
                    )
                }
            }
        }
        if (showFastScroller) {
            AlphabetFastScroller(
                listState = listState,
                sectionFirstIndex = availableIndexed.sectionFirstIndex,
                indexToSection = availableIndexed.indexToSection,
                contentPadding = contentPadding,
                headerCount = alphaHeaderCount,
                scrollFirstSectionToTop = !hasSavedSection,
                onJumpScroll = onJumpScroll,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

internal fun CloudPresetDeviceFilter.labelRes(): Int =
    when (this) {
        CloudPresetDeviceFilter.ALL -> R.string.cloud_filter_all
        CloudPresetDeviceFilter.SPEAKER -> R.string.device_type_speaker
        CloudPresetDeviceFilter.HEADSET -> R.string.cloud_filter_headset
        CloudPresetDeviceFilter.BLUETOOTH -> R.string.device_type_bluetooth
        CloudPresetDeviceFilter.USB -> R.string.device_type_usb
    }

internal fun LazyListScope.cloudRepoItems(
    items: List<CloudRepoItem>,
    context: Context,
    isSelectionMode: Boolean,
    selectedPaths: Set<String>,
    downloadingPaths: Set<String>,
    installedPresets: Set<String>,
    installedDdcs: Set<String>,
    installedKernels: Set<String>,
    semanticSuccessColor: Color,
    onItemClick: (CloudRepoItem, Boolean) -> Unit,
    onItemLongClick: (CloudRepoItem) -> Unit,
    syncStatuses: Map<String, CloudPresetSyncStatus> = emptyMap(),
) {
    itemsIndexed(
        items = items,
        key = { _, item -> item.path },
        contentType = { _, _ -> "cloud_repo_item" },
    ) { index, item ->
        val isLast = index == items.lastIndex
        val syncStatus = syncStatuses[item.path]
        val installed =
            isItemInstalled(item, installedPresets, installedDdcs, installedKernels) ||
                (syncStatus != null && syncStatus != CloudPresetSyncStatus.NotInstalled)
        val isSelected = item.path in selectedPaths
        val isDownloading = item.path in downloadingPaths
        val formattedSize =
            remember(item.sizeBytes, context) {
                Formatter.formatShortFileSize(context, item.sizeBytes)
            }

        GroupedCardRow(
            isFirst = index == 0,
            isLast = isLast,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = UiDimens.MinTouchTarget)
                        .combinedClickable(
                            role = if (isSelectionMode) Role.Checkbox else Role.Button,
                            onClick = { onItemClick(item, installed) },
                            onLongClick = { onItemLongClick(item) },
                        ).padding(
                            horizontal = UiDimens.Standard,
                            vertical = UiDimens.Large,
                        ),
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        state = ToggleableState(isSelected),
                        onClick = null,
                    )
                    Spacer(modifier = Modifier.width(UiDimens.Large))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MiuixTheme.textStyles.headline2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(UiDimens.Tiny))
                    if (installed) {
                        val (statusLabel, statusColor) =
                            when (syncStatus) {
                                CloudPresetSyncStatus.Conflict -> {
                                    stringResource(R.string.cloud_status_conflict) to ViperThemeTokens.semanticColors.mdAlertWarning
                                }

                                CloudPresetSyncStatus.UpdateAvailable -> {
                                    stringResource(R.string.cloud_status_update_available) to MiuixTheme.colorScheme.primary
                                }

                                else -> {
                                    stringResource(R.string.cloud_installed_label) to semanticSuccessColor
                                }
                            }
                        Text(
                            text = stringResource(R.string.cloud_item_installed_subtitle, formattedSize, statusLabel),
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Medium,
                            color = statusColor,
                        )
                    } else {
                        Text(
                            text = formattedSize,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                when {
                    isDownloading -> {
                        InfiniteProgressIndicator(
                            color = MiuixTheme.colorScheme.primary,
                            size = UiDimens.IconMedium,
                        )
                    }

                    installed -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.Ok,
                                contentDescription = null,
                                weight = SymbolWeights.Medium,
                                tint = semanticSuccessColor,
                                modifier = Modifier.size(UiDimens.IconSmall),
                            )
                            if (!isSelectionMode) {
                                Spacer(modifier = Modifier.width(UiDimens.Medium))
                                Symbol(
                                    symbol = MiuixIcons.Symbol.Download,
                                    contentDescription = null,
                                    weight = SymbolWeights.Regular,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(UiDimens.IconMedium),
                                )
                            }
                        }
                    }

                    !isSelectionMode -> {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Download,
                            contentDescription = null,
                            weight = SymbolWeights.Medium,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(UiDimens.IconMedium),
                        )
                    }
                }
            }
            if (!isLast) {
                RowDivider()
            }
        }
    }
}

internal fun isItemInstalled(
    item: CloudRepoItem,
    installedPresets: Set<String>,
    installedDdcs: Set<String>,
    installedKernels: Set<String>,
): Boolean =
    when (item.kind) {
        CloudResourceKind.PRESET -> item.displayName in installedPresets
        CloudResourceKind.DDC -> item.displayName in installedDdcs
        CloudResourceKind.KERNEL -> item.fileName in installedKernels
    }
