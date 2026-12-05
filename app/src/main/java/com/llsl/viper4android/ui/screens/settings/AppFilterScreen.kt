package com.llsl.viper4android.ui.screens.settings

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.drawable.toBitmap
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_EXCLUDE
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_INCLUDE
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogEmptyState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ToggleRow
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.screens.main.InstalledAppInfo
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SearchBoxClear
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun AppFilterScreen(
    filterMode: String,
    onFilterModeChange: (String) -> Unit,
    excludedApps: Set<String>,
    includedApps: Set<String>,
    onToggleExcluded: (String, Boolean) -> Unit,
    onToggleIncluded: (String, Boolean) -> Unit,
    loadInstalledApps: ((List<InstalledAppInfo>) -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>?>(null) }
    val queryState = rememberTextFieldState()
    val query = queryState.text.toString()
    var showSystemApps by remember { mutableStateOf(false) }

    val isIncludeMode = filterMode == FILTER_MODE_INCLUDE
    val activeSet = if (isIncludeMode) includedApps else excludedApps
    val onToggle = if (isIncludeMode) onToggleIncluded else onToggleExcluded
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    LaunchedEffect(Unit) {
        loadInstalledApps { installedApps = it }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.per_app_filter_title),
                navigationIcon = { MiuixBackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        val contentPadding =
            PaddingValues(
                start = UiDimens.Standard,
                end = UiDimens.Standard,
                top = paddingValues.calculateTopPadding() + UiDimens.Large,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        val excludeLabel = stringResource(R.string.filter_mode_exclude)
        val includeLabel = stringResource(R.string.filter_mode_include)
        val modeOptions = listOf(excludeLabel, includeLabel)

        LazyColumn(
            contentPadding = contentPadding,
            modifier =
                Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .scrollEndHaptic(),
        ) {
            item {
                DialogCard {
                    OverlayDropdownPreference(
                        items = modeOptions,
                        selectedIndex = if (isIncludeMode) 1 else 0,
                        title = stringResource(R.string.label_mode),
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
                    label = stringResource(R.string.excluded_apps_search),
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

            val apps = installedApps
            if (apps == null) {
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
                            text = stringResource(R.string.excluded_apps_loading),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            } else {
                val missing =
                    activeSet
                        .filter { pkg -> apps.none { it.packageName == pkg } }
                        .map { InstalledAppInfo(packageName = it, label = it, isSystemApp = false) }
                val all = (apps + missing).sortedBy { it.label.lowercase() }
                val filtered =
                    all.filter { app ->
                        (showSystemApps || !app.isSystemApp) &&
                            (
                                query.isBlank() ||
                                    app.label.contains(query, ignoreCase = true) ||
                                    app.packageName.contains(query, ignoreCase = true)
                            )
                    }

                item {
                    DialogCard {
                        ToggleRow(
                            label = stringResource(R.string.excluded_apps_show_system),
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
                    itemsIndexed(filtered, key = { _, app -> app.packageName }) { _, app ->
                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = UiDimens.Medium),
                        ) {
                            AppRow(
                                app = app,
                                checked = app.packageName in activeSet,
                                onToggle = { checked -> onToggle(app.packageName, checked) },
                            )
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
    val icon: Drawable? =
        remember(app.packageName) {
            try {
                context.packageManager.getApplicationIcon(app.packageName)
            } catch (_: Exception) {
                null
            }
        }

    CheckboxPreference(
        title = app.label,
        summary = app.packageName,
        checked = checked,
        onCheckedChange = onToggle,
        startAction =
            if (icon != null) {
                {
                    Image(
                        bitmap = icon.toBitmap().asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(UiDimens.AppIcon),
                    )
                }
            } else {
                null
            },
    )
}
