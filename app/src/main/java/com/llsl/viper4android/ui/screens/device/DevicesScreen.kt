package com.llsl.viper4android.ui.screens.device

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogEmptyState
import com.llsl.viper4android.ui.components.DialogIconActionRow
import com.llsl.viper4android.ui.components.IconActionItem
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.InputDialog
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AccountsSync
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.SimpleDateFormat
import java.util.Date

private val BUILTIN_DEVICE_IDS = setOf("speaker", "wired_headphone")

@Composable
fun DevicesScreen(
    devices: List<DeviceSettings>,
    activeDeviceId: String,
    onRename: (String, String) -> Unit,
    onLoad: (String) -> Unit,
    onUpdate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedDeviceId by remember { mutableStateOf<String?>(null) }
    var renamingDeviceId by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var updateTargetDevice by remember { mutableStateOf<DeviceSettings?>(null) }
    var loadTargetDevice by remember { mutableStateOf<DeviceSettings?>(null) }
    var deleteTargetDevice by remember { mutableStateOf<DeviceSettings?>(null) }

    val selectedDevice = selectedDeviceId?.let { id -> devices.find { it.deviceId == id } }
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = selectedDevice?.deviceName ?: stringResource(R.string.device_dialog_title),
                navigationIcon = {
                    MiuixBackButton(
                        onClick = {
                            if (selectedDevice != null) {
                                selectedDeviceId = null
                            } else {
                                onBack()
                            }
                        },
                    )
                },
                actions = {
                    if (selectedDevice != null) {
                        IconButton(
                            onClick = {
                                renameInput = selectedDevice.deviceName
                                renamingDeviceId = selectedDevice.deviceId
                            },
                        ) {
                            Symbol(
                                symbol = MiuixIcons.Symbol.Edit,
                                contentDescription = stringResource(R.string.action_rename),
                                weight = SymbolWeights.Medium,
                                tint = MiuixTheme.colorScheme.onBackground,
                                modifier = Modifier.size(UiDimens.IconLarge),
                            )
                        }
                    }
                },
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

        if (selectedDevice != null) {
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
                    DeviceDetailCard(
                        device = selectedDevice,
                        isActive = selectedDevice.deviceId == activeDeviceId,
                        onLoad = { loadTargetDevice = selectedDevice },
                        onUpdate = { updateTargetDevice = selectedDevice },
                        onDelete = { deleteTargetDevice = selectedDevice },
                    )
                }
            }
        } else if (devices.isEmpty()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                verticalArrangement = Arrangement.Center,
            ) {
                DialogEmptyState(text = stringResource(R.string.device_no_devices))
            }
        } else {
            val sorted =
                remember(devices, activeDeviceId) {
                    devices.sortedWith(
                        compareByDescending<DeviceSettings> { it.deviceId == activeDeviceId }
                            .thenByDescending { it.lastConnected },
                    )
                }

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
                    DialogCard(modifier = Modifier.fillMaxWidth()) {
                        sorted.forEachIndexed { index, device ->
                            val isActive = device.deviceId == activeDeviceId
                            NavRow(
                                label = device.deviceName,
                                subtitle =
                                    if (isActive) {
                                        stringResource(R.string.status_active)
                                    } else {
                                        DateUtils
                                            .getRelativeTimeSpanString(
                                                device.lastConnected,
                                                System.currentTimeMillis(),
                                                DateUtils.MINUTE_IN_MILLIS,
                                            ).toString()
                                    },
                                onClick = { selectedDeviceId = device.deviceId },
                                leadingSymbol = deviceSymbol(device),
                                statusColor = if (isActive) ViperThemeTokens.semanticColors.statusActiveGreen else null,
                            )
                            if (index != sorted.lastIndex) {
                                RowDivider()
                            }
                        }
                    }
                }
            }
        }

        if (renamingDeviceId != null) {
            InputDialog(
                title = stringResource(R.string.device_rename_title),
                initialValue = renameInput,
                confirmLabel = stringResource(R.string.action_rename),
                onConfirm = { name ->
                    onRename(renamingDeviceId!!, name)
                    renamingDeviceId = null
                },
                onDismiss = { renamingDeviceId = null },
            )
        }

        updateTargetDevice?.let { target ->
            ConfirmDialog(
                title = stringResource(R.string.device_update_title),
                body = stringResource(R.string.device_update_confirm, target.deviceName),
                confirmLabel = stringResource(R.string.action_update),
                onConfirm = {
                    onUpdate(target.deviceId)
                    updateTargetDevice = null
                },
                onDismiss = { updateTargetDevice = null },
            )
        }

        loadTargetDevice?.let { target ->
            ConfirmDialog(
                title = stringResource(R.string.device_load_title),
                body = stringResource(R.string.device_load_confirm, target.deviceName),
                confirmLabel = stringResource(R.string.action_load),
                onConfirm = {
                    onLoad(target.deviceId)
                    loadTargetDevice = null
                },
                onDismiss = { loadTargetDevice = null },
            )
        }

        deleteTargetDevice?.let { target ->
            ConfirmDialog(
                title = stringResource(R.string.device_delete_title),
                body = stringResource(R.string.device_delete_confirm, target.deviceName),
                confirmLabel = stringResource(R.string.action_delete),
                destructive = true,
                onConfirm = {
                    onDelete(target.deviceId)
                    selectedDeviceId = null
                    deleteTargetDevice = null
                },
                onDismiss = { deleteTargetDevice = null },
            )
        }
    }
}

@Composable
private fun DeviceDetailCard(
    device: DeviceSettings,
    isActive: Boolean,
    onLoad: () -> Unit,
    onUpdate: () -> Unit,
    onDelete: () -> Unit,
) {
    val isBuiltIn = device.deviceId in BUILTIN_DEVICE_IDS
    val canDelete = !isActive && !isBuiltIn
    DialogCard {
        InfoRow(
            label = stringResource(R.string.device_label_type),
            value = deviceTypeName(device),
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.device_label_address),
            value = if (device.deviceId in BUILTIN_DEVICE_IDS) "-" else device.deviceId,
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.label_mode),
            value =
                if (device.isHeadphone) {
                    stringResource(R.string.device_mode_headphone)
                } else {
                    stringResource(R.string.device_mode_speaker)
                },
        )
        RowDivider()
        InfoRow(
            label = stringResource(R.string.device_label_last_conn),
            value =
                if (isActive) {
                    "-"
                } else {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", LocalLocale.current.platformLocale)
                        .format(Date(device.lastConnected))
                },
        )
        RowDivider()
        DialogIconActionRow {
            IconActionItem(
                symbol = MiuixIcons.Symbol.PhoneBackupRestore,
                label = stringResource(R.string.action_load),
                onClick = onLoad,
            )
            IconActionItem(
                symbol = MiuixIcons.Symbol.AccountsSync,
                label = stringResource(R.string.action_update),
                onClick = onUpdate,
            )
            IconActionItem(
                symbol = MiuixIcons.Symbol.Delete,
                label = stringResource(R.string.action_delete),
                onClick = onDelete,
                enabled = canDelete,
                tint =
                    if (!canDelete) {
                        MiuixTheme.colorScheme.disabledOnSurface
                    } else {
                        MiuixTheme.colorScheme.error
                    },
            )
        }
    }
}

private fun deviceSymbol(device: DeviceSettings): VariableSymbol =
    if (device.isHeadphone) MiuixIcons.Symbol.Earphones else MiuixIcons.Symbol.Speaker

@Composable
private fun deviceTypeName(device: DeviceSettings): String =
    when {
        device.deviceId == "speaker" -> stringResource(R.string.device_type_speaker)
        device.deviceId == "wired_headphone" -> stringResource(R.string.device_type_wired)
        device.isHeadphone -> stringResource(R.string.device_type_bluetooth)
        else -> stringResource(R.string.device_type_speaker)
    }
