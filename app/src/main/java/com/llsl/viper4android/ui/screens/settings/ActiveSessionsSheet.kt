package com.llsl.viper4android.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.data.repository.ViperRepository.Companion.FILTER_MODE_INCLUDE
import com.llsl.viper4android.service.ActiveSessionInfo
import com.llsl.viper4android.service.ActiveSessionsSnapshot
import com.llsl.viper4android.service.SessionStatus
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperCompactTag
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Duration.Companion.seconds

private val SessionAppIconSize = 40.dp
private val SessionAppIconCorner = 8.dp

@Composable
internal fun ActiveSessionsSheet(
    show: Boolean,
    filterMode: String,
    activeSet: Set<String>,
    onLoadSnapshot: () -> ActiveSessionsSnapshot,
    onToggleRule: (String, Boolean) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    var refreshTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf(onLoadSnapshot()) }

    LaunchedEffect(show, refreshTick) {
        if (!show) return@LaunchedEffect
        snapshot = onLoadSnapshot()
        while (true) {
            delay(2.seconds)
            snapshot = onLoadSnapshot()
        }
    }

    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val windowHeightDp = with(LocalDensity.current) { containerHeightPx.toDp() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassBottomSheet(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = LocalViperBackdrop.current,
        progressiveBlur = true,
        title = stringResource(R.string.sessions_monitor_title),
        startAction = {
            GlassIconButton(onClick = onDismissRequest) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription = stringResource(R.string.action_close),
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                )
            }
        },
        endAction = {
            GlassIconButton(onClick = { refreshTick++ }) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Refresh,
                    contentDescription = stringResource(R.string.sessions_refresh),
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(UiDimens.GlassTopBarIcon),
                )
            }
        },
        onDismissFinished = onDismissFinished,
    ) { sheetPadding ->
        ScrollableDialogBody(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = windowHeightDp * 0.7f)
                    .padding(
                        top = sheetPadding.calculateTopPadding(),
                        bottom = maxOf(sheetPadding.calculateBottomPadding(), navBottomInset) + UiDimens.Standard,
                    ),
        ) {
            val statusMessage =
                when {
                    snapshot.globalMode -> stringResource(R.string.sessions_global_mode_hint)
                    !snapshot.masterEnabled -> stringResource(R.string.sessions_master_off_hint)
                    !snapshot.available -> stringResource(R.string.sessions_unavailable_hint)
                    snapshot.sessions.isEmpty() -> stringResource(R.string.sessions_empty)
                    else -> null
                }

            if (statusMessage != null) {
                GlassCard {
                    Text(
                        text = statusMessage,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(UiDimens.Standard),
                    )
                }
            } else {
                val isIncludeMode = filterMode == FILTER_MODE_INCLUDE
                GlassCard {
                    snapshot.sessions.forEachIndexed { index, session ->
                        SessionRow(
                            session = session,
                            isIncludeMode = isIncludeMode,
                            inRuleSet = session.packageName in activeSet,
                            onToggleRule = { next ->
                                onToggleRule(session.packageName, next)
                                refreshTick++
                            },
                        )
                        if (index != snapshot.sessions.lastIndex) {
                            RowDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(
    session: ActiveSessionInfo,
    isIncludeMode: Boolean,
    inRuleSet: Boolean,
    onToggleRule: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconPx = remember(density) { with(density) { SessionAppIconSize.roundToPx() } }
    val appIcon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, session.packageName, iconPx) {
        value = AppIconCache.load(context, session.packageName, iconPx)
    }
    val appLabel =
        remember(session.packageName, context) {
            runCatching {
                val info = context.packageManager.getApplicationInfo(session.packageName, 0)
                context.packageManager.getApplicationLabel(info).toString()
            }.getOrDefault(session.packageName)
        }
    val semanticColors = ViperThemeTokens.semanticColors
    val (statusText, statusBg, statusFg) =
        when (session.status) {
            SessionStatus.Processing -> {
                Triple(
                    stringResource(R.string.sessions_status_processing),
                    semanticColors.statusActiveGreen.copy(alpha = 0.14f),
                    semanticColors.statusActiveGreen,
                )
            }

            SessionStatus.FilteredOut -> {
                Triple(
                    stringResource(R.string.sessions_status_filtered),
                    MiuixTheme.colorScheme.surfaceContainerHighest,
                    MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            SessionStatus.Unmatched -> {
                Triple(
                    stringResource(R.string.sessions_status_unmatched),
                    MiuixTheme.colorScheme.error.copy(alpha = 0.14f),
                    MiuixTheme.colorScheme.error,
                )
            }
        }
    val actionLabel =
        stringResource(
            when {
                isIncludeMode && inRuleSet -> R.string.sessions_rule_remove
                isIncludeMode && !inRuleSet -> R.string.sessions_rule_include
                !isIncludeMode && inRuleSet -> R.string.sessions_rule_unexclude
                else -> R.string.sessions_rule_exclude
            },
        )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
    ) {
        Box(
            modifier =
                Modifier
                    .size(SessionAppIconSize)
                    .clip(RoundedCornerShape(SessionAppIconCorner))
                    .background(MiuixTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            appIcon?.let { bitmap ->
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier.size(SessionAppIconSize),
                )
            }
        }
        Spacer(modifier = Modifier.width(UiDimens.Medium))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appLabel,
                style = MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${session.packageName} · #${session.sessionId}",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(UiDimens.Tiny))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Medium),
            ) {
                ViperCompactTag(
                    text = statusText,
                    containerColor = statusBg,
                    contentColor = statusFg,
                )
                TextButton(
                    text = actionLabel,
                    onClick = { onToggleRule(!inRuleSet) },
                    minWidth = UiDimens.None,
                    minHeight = UiDimens.MinTouchTarget,
                    insideMargin = PaddingValues(horizontal = UiDimens.Small, vertical = UiDimens.Tiny),
                    textStyle = MiuixTheme.textStyles.footnote1,
                )
            }
        }
    }
}
