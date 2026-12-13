package com.llsl.viper4android.ui.screens.preset.components

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassBottomBar
import com.llsl.viper4android.ui.screens.preset.CloudBatchProgress
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CloudSelectionBottomBar(
    selectedCount: Int,
    selectedBytes: Long,
    selectedHasPresets: Boolean,
    categoryBreakdown: String?,
    batchProgress: CloudBatchProgress?,
    onClearSelection: () -> Unit,
    onCancelBatch: () -> Unit,
    onDownloadBatch: () -> Unit,
) {
    val context = LocalContext.current
    ViperGlassBottomBar {
        if (batchProgress != null) {
            val activeStep = (batchProgress.completed + 1).coerceAtMost(batchProgress.total.coerceAtLeast(1))
            val progressDetail =
                when {
                    batchProgress.estimatedTotalBytes > 0L -> {
                        val doneBytesLabel = Formatter.formatShortFileSize(context, batchProgress.downloadedBytes)
                        val totalBytesLabel = Formatter.formatShortFileSize(context, batchProgress.estimatedTotalBytes)
                        "$doneBytesLabel / $totalBytesLabel"
                    }

                    batchProgress.downloadedBytes > 0L -> {
                        Formatter.formatShortFileSize(context, batchProgress.downloadedBytes)
                    }

                    else -> {
                        batchProgress.currentName
                    }
                }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text =
                            stringResource(
                                R.string.cloud_downloading_progress,
                                activeStep,
                                batchProgress.total,
                                progressDetail,
                            ),
                        style = MiuixTheme.textStyles.footnote1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(UiDimens.Small))
                    LinearProgressIndicator(
                        progress = {
                            if (batchProgress.total <= 0) 0f else batchProgress.completed.toFloat() / batchProgress.total
                        },
                    )
                }
                Spacer(modifier = Modifier.width(UiDimens.Large))
                TextButton(
                    text =
                        stringResource(
                            if (batchProgress.isCancelling) {
                                R.string.cloud_cancelling
                            } else {
                                android.R.string.cancel
                            },
                        ),
                    onClick = onCancelBatch,
                    enabled = !batchProgress.isCancelling,
                )
            }
        } else {
            val formattedTotal =
                remember(selectedBytes, context) {
                    Formatter.formatShortFileSize(context, selectedBytes)
                }
            val sizeSummary =
                if (selectedHasPresets) {
                    stringResource(R.string.cloud_selected_size_plus_assets, formattedTotal)
                } else {
                    formattedTotal
                }
            val detailSummary =
                if (categoryBreakdown != null) {
                    "$categoryBreakdown · $sizeSummary"
                } else {
                    sizeSummary
                }
            val primaryColors = ButtonDefaults.buttonColorsPrimary()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = UiDimens.Standard, vertical = UiDimens.Medium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cloud_selected_count, selectedCount),
                        style = MiuixTheme.textStyles.headline2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (selectedCount > 0) {
                        Text(
                            text = detailSummary,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                TextButton(
                    text = stringResource(R.string.action_clear),
                    onClick = onClearSelection,
                    enabled = selectedCount > 0,
                )
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                Button(
                    onClick = onDownloadBatch,
                    enabled = selectedCount > 0,
                    colors = primaryColors,
                ) {
                    Text(
                        text = stringResource(R.string.cloud_action_download),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}
