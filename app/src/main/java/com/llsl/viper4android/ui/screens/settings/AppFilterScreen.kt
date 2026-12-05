package com.llsl.viper4android.ui.screens.settings

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.drawable.toBitmap
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_EXCLUDE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_INCLUDE
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogEmptyState
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.screens.main.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SearchBoxClear
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme

private object AppIconCache {
    private val entries = LruCache<String, ImageBitmap>(96)

    suspend fun load(
        context: Context,
        packageName: String,
    ): ImageBitmap? {
        entries.get(packageName)?.let { return it }
        val icon =
            withContext(Dispatchers.IO) {
                runCatching {
                    context.packageManager
                        .getApplicationIcon(packageName)
                        .toBitmap()
                        .asImageBitmap()
                }.getOrNull()
            }
        if (icon != null) entries.put(packageName, icon)
        return icon
    }
}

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
) {
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var loadAttempt by remember { mutableIntStateOf(0) }
    val queryState = rememberTextFieldState()
    val query = queryState.text.toString()
    var showSystemApps by remember { mutableStateOf(false) }

    val isIncludeMode = filterMode == FILTER_MODE_INCLUDE
    val activeSet = if (isIncludeMode) includedApps else excludedApps
    val onToggle = if (isIncludeMode) onToggleIncluded else onToggleExcluded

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

    val listState = rememberLazyListState()

    ViperGlassScaffold(
        title = stringResource(R.string.per_app_filter_title),
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
    ) { paddingValues, scrollModifier ->
        val backdrop = LocalViperBackdrop.current
        val cardColor = CardDefaults.defaultColors().color
        val contentPadding =
            PaddingValues(
                start = UiDimens.Standard,
                end = UiDimens.Standard,
                top = paddingValues.calculateTopPadding() + UiDimens.Large,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        val excludeLabel = stringResource(R.string.filter_mode_exclude)
        val includeLabel = stringResource(R.string.filter_mode_include)
        val modeOptions = remember(excludeLabel, includeLabel) { listOf(excludeLabel, includeLabel) }

        val filtered =
            remember(installedApps, activeSet, showSystemApps, query) {
                val apps = installedApps ?: return@remember null
                val missing =
                    activeSet
                        .filter { pkg -> apps.none { it.packageName == pkg } }
                        .map { InstalledAppInfo(packageName = it, label = it, isSystemApp = false) }
                (apps + missing)
                    .filter { app ->
                        (showSystemApps || !app.isSystemApp) &&
                            (
                                query.isBlank() ||
                                    app.label.contains(query, ignoreCase = true) ||
                                    app.packageName.contains(query, ignoreCase = true)
                            )
                    }.sortedBy { it.label.lowercase() }
            }

        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            overscrollEffect = null,
            modifier = scrollModifier,
        ) {
            item {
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
                            horizontal = UiDimens.XSmall,
                            vertical = UiDimens.Medium,
                        ),
                )
            }

            item {
                TextField(
                    state = queryState,
                    label = stringResource(R.string.per_app_filter_search),
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    leadingIcon = {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Search,
                            contentDescription = null,
                            weight = SymbolWeights.Regular,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier =
                                Modifier
                                    .padding(start = UiDimens.Large)
                                    .size(UiDimens.IconMedium),
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { queryState.clearText() }) {
                                Symbol(
                                    symbol = MiuixIcons.Symbol.SearchBoxClear,
                                    contentDescription = stringResource(R.string.action_clear),
                                    weight = SymbolWeights.Regular,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(UiDimens.IconMedium),
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(UiDimens.Large))
            }

            if (loadFailed) {
                item {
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
            } else if (filtered == null) {
                item {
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
                item {
                    DialogCard {
                        ToggleRow(
                            label = stringResource(R.string.per_app_filter_show_system),
                            checked = showSystemApps,
                            onCheckedChange = { showSystemApps = it },
                        )
                    }
                    Spacer(modifier = Modifier.height(UiDimens.Large))
                }

                if (filtered.isEmpty()) {
                    item {
                        DialogEmptyState(text = stringResource(R.string.excluded_apps_empty))
                    }
                } else {
                    itemsIndexed(filtered, key = { _, app -> app.packageName }) { index, app ->
                        val isFirst = index == 0
                        val isLast = index == filtered.lastIndex
                        val shape =
                            RoundedCornerShape(
                                topStart = if (isFirst) UiDimens.Standard else UiDimens.None,
                                topEnd = if (isFirst) UiDimens.Standard else UiDimens.None,
                                bottomStart = if (isLast) UiDimens.Standard else UiDimens.None,
                                bottomEnd = if (isLast) UiDimens.Standard else UiDimens.None,
                            )
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(cardColor, shape),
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
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = AppIconCache.load(context, app.packageName)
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
                            color = MiuixTheme.colorScheme.surfaceVariant,
                            cornerRadius = UiDimens.Small,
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
