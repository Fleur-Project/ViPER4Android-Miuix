package com.llsl.viper4android.ui.screens.status

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.components.viperGlassDialogCardColors
import com.llsl.viper4android.ui.screens.main.DriverStatus
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DriverStatusDialog(
    driverStatus: DriverStatus,
    onDismiss: () -> Unit,
    show: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
) {
    val backdrop = LocalViperBackdrop.current
    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = backdrop,
        title = stringResource(R.string.menu_driver_status),
        onDismissFinished = onDismissFinished,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!driverStatus.installed) {
                Text(
                    text = stringResource(R.string.driver_not_found),
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.error,
                )
            } else {
                GlassCard(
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
            Spacer(modifier = Modifier.height(UiDimens.Standard))
            ViperGlassDialogButton(
                text = stringResource(android.R.string.ok),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            )
        }
    }
}
