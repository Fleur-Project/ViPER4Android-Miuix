package com.llsl.viper4android.ui.screens.settings

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.graphics.drawable.toBitmap
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_EXCLUDE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_INCLUDE
import com.llsl.viper4android.service.ActiveSessionsSnapshot
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogEmptyState
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperSearchOverlay
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.screens.main.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object AppIconCache {
    private val entries = LruCache<String, ImageBitmap>(96)

    suspend fun load(
        context: Context,
        packageName: String,
        targetSizePx: Int,
    ): ImageBitmap? {
        val cacheKey = "$packageName@$targetSizePx"
        entries.get(cacheKey)?.let { return it }
        val icon =
            withContext(Dispatchers.IO) {
                runCatching {
                    val drawable = context.packageManager.getApplicationIcon(packageName)
                    val px = targetSizePx.coerceAtLeast(1)
                    drawable.toBitmap(width = px, height = px).asImageBitmap()
                }.getOrNull()
            }
        if (icon != null) entries.put(cacheKey, icon)
        return icon
    }
}

@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun AppFilterScreen(
    filterMode: String,
    onFilterModeChange: (String) -> Unit,
    excludedApps: Set<String>,
    includedApps: Set<String>,
    onToggleExcluded: (String, Boolean) -> Unit,
    onToggleIncluded: (String, Boolean) -> Unit,
    loadInstalledApps: ((List<InstalledAppInfo>) -> Unit, () -> Unit) -> Unit,
    onBack: () -> Unit,
    onGetActiveSessions: () -> ActiveSessionsSnapshot = { ActiveSessionsSnapshot() },
) {
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var loadAttempt by remember { mutableIntStateOf(0) }
    var showSystemApps by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var showSessionsSheet by remember { mutableStateOf(false) }
    var mountSessionsSheet by remember { mutableStateOf(false) }
    val searchBarAlpha = rememberGlassSearchBarAlpha(searchExpanded)

    val isIncludeMode = filterMode == FILTER_MODE_INCLUDE
    val activeSet = if (isIncludeMode) includedApps else excludedApps
    val onToggle = if (isIncludeMode) onToggleIncluded else onToggleExcluded

    LaunchedEffect(loadFailed, installedApps) {
        if (loadFailed || installedApps == null) {
            searchExpanded = false
        }
    }

    LaunchedEffect(loadAttempt) {
        loadFailed = false
        installedApps = null
        loadInstalledApps(
            { apps ->
                installedApps = apps
                loadFailed = false
            },
            {
                installedApps = null
                loadFailed = true
            },
        )
    }

    val installedPackages =
        remember(installedApps) {
            installedApps
                ?.let { apps ->
                    apps.mapTo(HashSet(apps.size)) { it.packageName }
                }.orEmpty()
        }
    val missingPackages =
        remember(activeSet, installedPackages) {
            if (installedApps == null) {
                emptyList()
            } else {
                activeSet.filter { it !in installedPackages }.sorted()
            }
        }
    val baseApps =
        remember(installedApps, missingPackages, showSystemApps) {
            val apps = installedApps ?: return@remember null
            val missing =
                missingPackages.map { InstalledAppInfo(packageName = it, label = it, isSystemApp = false) }
            (apps + missing).filter { app -> showSystemApps || !app.isSystemApp }
        }
    val pinnedPackages =
        remember(filterMode, installedApps != null) {
            if (installedApps == null) emptySet() else activeSet
        }
    val appPartition =
        remember(baseApps, pinnedPackages) {
            baseApps?.let { partitionAppFilterApps(it, pinnedPackages) }
        }
    val activePinnedCount =
        remember(appPartition, activeSet) {
            appPartition?.selected?.count { it.packageName in activeSet } ?: 0
        }

    val listState = rememberLazyListState()

    ViperGlassScaffold(
        title = stringResource(R.string.per_app_filter_title),
        isContentScrolled = listState.canScrollBackward,
        topBarContentModifier =
            Modifier
                .glassSearchBarTransition(searchExpanded) { searchBarAlpha.value }
                .then(if (searchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium)) {
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Info,
                    contentDescription = stringResource(R.string.sessions_monitor_title),
                    onClick = {
                        mountSessionsSheet = true
                        showSessionsSheet = true
                    },
                )
                if (!loadFailed && appPartition != null) {
                    ViperTopBarIconButton(
                        symbol = MiuixIcons.Symbol.Search,
                        contentDescription = stringResource(R.string.per_app_filter_search),
                        onClick = { searchExpanded = true },
                    )
                }
            }
        },
        dialogs = {
            if (mountSessionsSheet) {
                ActiveSessionsSheet(
                    show = showSessionsSheet,
                    filterMode = filterMode,
                    activeSet = activeSet,
                    onLoadSnapshot = onGetActiveSessions,
                    onToggleRule = onToggle,
                    onDismissRequest = { showSessionsSheet = false },
                    onDismissFinished = {
                        if (!showSessionsSheet) mountSessionsSheet = false
                    },
                )
            }
        },
        overlay = {
            ViperSearchOverlay(
                expanded = searchExpanded,
                label = stringResource(R.string.per_app_filter_search),
                onDismissRequest = { searchExpanded = false },
            ) { searchPadding, searchModifier, searchListState, query ->
                val searchFiltered =
                    remember(appPartition, query) {
                        val ordered =
                            appPartition
                                ?.let { it.selected + it.unselected }
                                .orEmpty()
                        if (query.isEmpty()) {
                            ordered
                        } else {
                            ordered.filter { app ->
                                app.label.contains(query, ignoreCase = true) ||
                                    app.packageName.contains(query, ignoreCase = true)
                            }
                        }
                    }
                LazyColumn(
                    state = searchListState,
                    contentPadding = searchPadding,
                    overscrollEffect = null,
                    modifier = searchModifier,
                ) {
                    if (searchFiltered.isEmpty()) {
                        centeredEmptyItem(R.string.excluded_apps_empty)
                    } else {
                        appFilterListItems(
                            apps = searchFiltered,
                            activeSet = activeSet,
                            onToggle = onToggle,
                        )
                    }
                }
            }
        },
    ) { paddingValues, scrollModifier ->
        val backdrop = LocalViperBackdrop.current
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding =
            PaddingValues(
                start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                top = paddingValues.calculateTopPadding() + UiDimens.Large,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        val excludeLabel = stringResource(R.string.filter_mode_exclude)
        val includeLabel = stringResource(R.string.filter_mode_include)
        val modeOptions = remember(excludeLabel, includeLabel) { listOf(excludeLabel, includeLabel) }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                overscrollEffect = null,
                modifier = scrollModifier.then(if (searchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
            ) {
                item(key = "mode_card", contentType = "mode_card") {
                    DialogCard {
                        GlassDropdownPreference(
                            items = modeOptions,
                            selectedIndex = if (isIncludeMode) 1 else 0,
                            title = stringResource(R.string.label_mode),
                            backdrop = backdrop,
                            onSelectedIndexChange = { index ->
                                val nextMode = if (index == 1) FILTER_MODE_INCLUDE else FILTER_MODE_EXCLUDE
                                if (nextMode != filterMode) {
                                    onFilterModeChange(nextMode)
                                }
                            },
                        )
                    }
                    Text(
                        text =
                            stringResource(
                                if (isIncludeMode) {
                                    R.string.filter_mode_include_desc
                                } else {
                                    R.string.filter_mode_exclude_desc
                                },
                            ),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier =
                            Modifier.padding(
                                horizontal = UiDimens.Standard,
                                vertical = UiDimens.Medium,
                            ),
                    )
                }

                if (loadFailed) {
                    item(key = "load_error", contentType = "error_state") {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = UiDimens.IconLarge * 2),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
                        ) {
                            Text(
                                text = stringResource(R.string.per_app_filter_error),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.error,
                            )
                            TextButton(
                                text = stringResource(R.string.action_retry),
                                onClick = { loadAttempt++ },
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    }
                } else if (appPartition == null) {
                    item(key = "loading", contentType = "loading_state") {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = UiDimens.IconLarge * 2),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(UiDimens.Large),
                        ) {
                            InfiniteProgressIndicator()
                            Text(
                                text = stringResource(R.string.per_app_filter_loading),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                } else {
                    val hasSelectedSection = appPartition.selected.isNotEmpty()
                    item(key = "show_system", contentType = "toggle_card") {
                        DialogCard {
                            ToggleRow(
                                label = stringResource(R.string.per_app_filter_show_system),
                                checked = showSystemApps,
                                onCheckedChange = { showSystemApps = it },
                            )
                        }
                        if (!hasSelectedSection) {
                            Spacer(modifier = Modifier.height(UiDimens.Large))
                        }
                    }

                    if (!hasSelectedSection && appPartition.unselected.isEmpty()) {
                        item(key = "empty", contentType = "empty_state") {
                            DialogEmptyState(text = stringResource(R.string.excluded_apps_empty))
                        }
                    } else {
                        if (hasSelectedSection) {
                            item(key = "section_selected", contentType = "section_header") {
                                DialogSectionLabel(
                                    label =
                                        stringResource(
                                            if (isIncludeMode) {
                                                R.string.per_app_filter_section_selected_include
                                            } else {
                                                R.string.per_app_filter_section_selected_exclude
                                            },
                                            activePinnedCount,
                                        ),
                                )
                            }
                            appFilterListItems(
                                apps = appPartition.selected,
                                activeSet = activeSet,
                                onToggle = onToggle,
                            )
                        }
                        if (appPartition.unselected.isNotEmpty()) {
                            if (hasSelectedSection) {
                                item(key = "section_unselected", contentType = "section_header") {
                                    DialogSectionLabel(
                                        label = stringResource(R.string.per_app_filter_section_other),
                                    )
                                }
                            }
                            appFilterListItems(
                                apps = appPartition.unselected,
                                activeSet = activeSet,
                                onToggle = onToggle,
                            )
                        }
                    }
                }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                trackPadding = contentPadding,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
            )
        }
    }
}

internal data class AppFilterPartition(
    val selected: List<InstalledAppInfo>,
    val unselected: List<InstalledAppInfo>,
)

private val AppFilterSortOrder =
    compareBy<InstalledAppInfo, String>(String.CASE_INSENSITIVE_ORDER) { it.label }
        .thenBy { it.packageName }

internal fun partitionAppFilterApps(
    apps: List<InstalledAppInfo>,
    pinnedPackages: Set<String>,
): AppFilterPartition {
    if (pinnedPackages.isEmpty()) {
        return AppFilterPartition(
            selected = emptyList(),
            unselected = apps.sortedWith(AppFilterSortOrder),
        )
    }
    val (selected, unselected) = apps.partition { it.packageName in pinnedPackages }
    return AppFilterPartition(
        selected = selected.sortedWith(AppFilterSortOrder),
        unselected = unselected.sortedWith(AppFilterSortOrder),
    )
}

private fun LazyListScope.appFilterListItems(
    apps: List<InstalledAppInfo>,
    activeSet: Set<String>,
    onToggle: (String, Boolean) -> Unit,
) {
    itemsIndexed(
        items = apps,
        key = { _, app -> app.packageName },
        contentType = { _, _ -> "app_row" },
    ) { index, app ->
        val isLast = index == apps.lastIndex
        GroupedCardRow(
            isFirst = index == 0,
            isLast = isLast,
        ) {
            AppRow(
                app = app,
                checked = app.packageName in activeSet,
                onToggle = { checked -> onToggle(app.packageName, checked) },
            )
            if (!isLast) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = UiDimens.Standard),
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    app: InstalledAppInfo,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val iconSizePx = with(LocalDensity.current) { UiDimens.AppIcon.roundToPx() }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, app.packageName, iconSizePx) {
        value = AppIconCache.load(context, app.packageName, iconSizePx)
    }

    CheckboxPreference(
        title = app.label,
        summary = app.packageName,
        checked = checked,
        onCheckedChange = onToggle,
        startAction = {
            Box(
                modifier =
                    Modifier
                        .size(UiDimens.AppIcon)
                        .squircleSurface(
                            color = MiuixTheme.colorScheme.surfaceContainerHighest,
                            cornerRadius = UiDimens.Medium,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                iconBitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        },
    )
}
