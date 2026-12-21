package com.llsl.viper4android.ui.screens.preset

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.DialogSectionLabel
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PresetBatchImportSheet(
    show: Boolean,
    summary: PresetBatchImportSummary,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val backdrop = LocalViperBackdrop.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassBottomSheet(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.preset_import_batch_title),
        onDismissFinished = onDismissFinished,
    ) { sheetPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        top = sheetPadding.calculateTopPadding(),
                        bottom = maxOf(sheetPadding.calculateBottomPadding(), navBottomInset) + UiDimens.Standard,
                    ),
        ) {
            Text(
                text =
                    stringResource(
                        R.string.preset_import_batch_saved,
                        summary.savedCount,
                        summary.totalCount,
                    ),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )

            if (summary.failures.isNotEmpty()) {
                DialogSectionLabel(label = stringResource(R.string.preset_import_batch_failed_section))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    ScrollableDialogBody(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = UiDimens.DialogListMaxHeight),
                    ) {
                        summary.failures.forEachIndexed { index, failure ->
                            BasicComponent(
                                title = failure.fileName,
                                summary = formatImportFailureMessage(failure),
                            )
                            if (index != summary.failures.lastIndex) {
                                RowDivider()
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(UiDimens.Standard))
            ViperGlassDialogButton(
                text = stringResource(R.string.setup_done),
                role = GlassDialogButtonRole.Primary,
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
