package com.llsl.viper4android.ui.screens.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassCard
import com.llsl.viper4android.ui.components.ViperGlassDialog
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.viperGlassDialogCardColors
import com.llsl.viper4android.ui.screens.main.DriverStatus
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DriverStatusDialog(
    driverStatus: DriverStatus,
    onDismiss: () -> Unit,
    show: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    driverUpdateTag: String? = null,
    onDownloadDriver: (() -> Unit)? = null,
) {
    val backdrop = LocalViperBackdrop.current
    val showDownloadButton = onDownloadDriver != null && ((driverStatus.probed && !driverStatus.installed) || driverUpdateTag != null)

    ViperGlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.menu_driver_status),
        onDismissFinished = onDismissFinished,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            when {
                !driverStatus.probed -> {
                    Text(
                        text = stringResource(R.string.setup_checking_driver),
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                !driverStatus.installed -> {
                    Text(
                        text = stringResource(R.string.driver_not_found),
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.error,
                    )
                }

                else -> {
                    if (driverUpdateTag != null) {
                        Text(
                            text = stringResource(R.string.about_driver_module_update, driverUpdateTag),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = UiDimens.Medium),
                        )
                    }
                    ViperGlassCard(
                        colors = viperGlassDialogCardColors(backdrop),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        InfoRow(
                            label = stringResource(R.string.driver_version_code),
                            value = driverStatus.versionCode.toString(),
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_version_name),
                            value = driverStatus.versionName,
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_architecture),
                            value = driverStatus.architecture,
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_streaming),
                            value =
                                if (driverStatus.streaming) {
                                    stringResource(R.string.status_active)
                                } else {
                                    stringResource(R.string.status_inactive)
                                },
                        )
                        RowDivider()
                        InfoRow(
                            label = stringResource(R.string.driver_sampling_rate),
                            value =
                                if (driverStatus.samplingRate > 0) {
                                    "${driverStatus.samplingRate} Hz"
                                } else {
                                    stringResource(R.string.status_unknown)
                                },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(UiDimens.Standard))
            if (showDownloadButton) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                ) {
                    ViperGlassDialogButton(
                        text = stringResource(android.R.string.ok),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    ViperGlassDialogButton(
                        text =
                            stringResource(
                                if (!driverStatus.installed) R.string.driver_download_action else R.string.action_update,
                            ),
                        onClick = {
                            onDismiss()
                            onDownloadDriver.invoke()
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            } else {
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.ok),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }
}
