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
    onSelectDevice: (String) -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.device_dialog_title),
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

        if (devices.isEmpty()) {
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
                                onClick = { onSelectDevice(device.deviceId) },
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
    }
}

@Composable
fun DeviceDetailScreen(
    device: DeviceSettings?,
    activeDeviceId: String,
    onRename: (String, String) -> Unit,
    onLoad: (String) -> Unit,
    onUpdate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var showLoadConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = device?.deviceName ?: stringResource(R.string.device_dialog_title),
                navigationIcon = { MiuixBackButton(onClick = onBack) },
                actions = {
                    if (device != null) {
                        IconButton(onClick = { showRenameDialog = true }) {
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

        if (device == null) {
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
                        device = device,
                        isActive = device.deviceId == activeDeviceId,
                        onLoad = { showLoadConfirm = true },
                        onUpdate = { showUpdateConfirm = true },
                        onDelete = { showDeleteConfirm = true },
                    )
                }
            }

            InputDialog(
                title = stringResource(R.string.device_rename_title),
                initialValue = device.deviceName,
                confirmLabel = stringResource(R.string.action_rename),
                onConfirm = { name ->
                    onRename(device.deviceId, name)
                    showRenameDialog = false
                },
                onDismiss = { showRenameDialog = false },
                show = showRenameDialog,
            )

            ConfirmDialog(
                title = stringResource(R.string.device_update_title),
                body = stringResource(R.string.device_update_confirm, device.deviceName),
                confirmLabel = stringResource(R.string.action_update),
                onConfirm = {
                    onUpdate(device.deviceId)
                    showUpdateConfirm = false
                },
                onDismiss = { showUpdateConfirm = false },
                show = showUpdateConfirm,
            )

            ConfirmDialog(
                title = stringResource(R.string.device_load_title),
                body = stringResource(R.string.device_load_confirm, device.deviceName),
                confirmLabel = stringResource(R.string.action_load),
                onConfirm = {
                    showLoadConfirm = false
                    onLoad(device.deviceId)
                },
                onDismiss = { showLoadConfirm = false },
                show = showLoadConfirm,
            )

            ConfirmDialog(
                title = stringResource(R.string.device_delete_title),
                body = stringResource(R.string.device_delete_confirm, device.deviceName),
                confirmLabel = stringResource(R.string.action_delete),
                destructive = true,
                onConfirm = {
                    showDeleteConfirm = false
                    onDelete(device.deviceId)
                },
                onDismiss = { showDeleteConfirm = false },
                show = showDeleteConfirm,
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
