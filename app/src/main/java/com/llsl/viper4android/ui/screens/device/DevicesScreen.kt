package com.llsl.viper4android.ui.screens.device

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.audio.AudioDevice
import com.llsl.viper4android.data.model.DeviceSettings
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.DialogCard
import com.llsl.viper4android.ui.components.DialogIconActionRow
import com.llsl.viper4android.ui.components.GroupedCardRow
import com.llsl.viper4android.ui.components.IconActionItem
import com.llsl.viper4android.ui.components.InfoRow
import com.llsl.viper4android.ui.components.InputDialog
import com.llsl.viper4android.ui.components.LocalViperSnackbarHostState
import com.llsl.viper4android.ui.components.MiuixBackButton
import com.llsl.viper4android.ui.components.NavRow
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassScaffold
import com.llsl.viper4android.ui.components.ViperTopBarIconButton
import com.llsl.viper4android.ui.components.centeredEmptyItem
import com.llsl.viper4android.ui.components.centeredLoadingItem
import com.llsl.viper4android.ui.components.showViperSnackbar
import com.llsl.viper4android.ui.navigation.ViperRoute
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Bluetooth
import top.yukonga.miuix.kmp.icon.symbol.Car
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Earphones
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.icon.symbol.Speaker
import top.yukonga.miuix.kmp.icon.symbol.Usb
import top.yukonga.miuix.kmp.nav.transition.NavTransitionCorners
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date

private val BUILTIN_DEVICE_IDS =
    setOf(AudioDevice.ID_SPEAKER, AudioDevice.ID_WIRED, AudioDevice.ID_ANDROID_AUTO)

@Composable
fun DevicesTabContent(
    devices: List<DeviceSettings>?,
    activeDeviceId: String,
    contentPadding: PaddingValues,
    onSelectDevice: (String) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val locale = LocalLocale.current.platformLocale
    val nowMillis = remember(devices) { System.currentTimeMillis() }
    val sorted =
        remember(devices, activeDeviceId) {
            devices?.sortedWith(
                compareByDescending<DeviceSettings> { it.deviceId == activeDeviceId }
                    .thenByDescending { it.lastConnected },
            )
        }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        overscrollEffect = null,
        modifier = modifier,
    ) {
        when {
            sorted == null -> {
                centeredLoadingItem(R.string.device_loading)
            }

            sorted.isEmpty() -> {
                centeredEmptyItem(R.string.device_no_devices)
            }

            else -> {
                itemsIndexed(
                    sorted,
                    key = { _, device -> device.deviceId },
                    contentType = { _, _ -> "device_row" },
                ) { index, device ->
                    val isFirst = index == 0
                    val isLast = index == sorted.lastIndex
                    val isActive = device.deviceId == activeDeviceId
                    val cornerRadius = UiDimens.Standard
                    val sourceCorners =
                        NavTransitionCorners(
                            topLeft = if (isFirst) cornerRadius else UiDimens.None,
                            topRight = if (isFirst) cornerRadius else UiDimens.None,
                            bottomRight = if (isLast) cornerRadius else UiDimens.None,
                            bottomLeft = if (isLast) cornerRadius else UiDimens.None,
                        )
                    GroupedCardRow(
                        isFirst = isFirst,
                        isLast = isLast,
                        modifier =
                            Modifier.navTransitionSource(
                                route = ViperRoute.DeviceDetail(device.deviceId),
                                cornerRadius = cornerRadius,
                                containerColor = CardDefaults.defaultColors().color,
                                corners = sourceCorners,
                                sourceKey = device.deviceId,
                            ),
                    ) {
                        val subtitle =
                            if (isActive) {
                                stringResource(R.string.status_active)
                            } else {
                                remember(device.lastConnected, nowMillis, locale) {
                                    DateUtils
                                        .getRelativeTimeSpanString(
                                            device.lastConnected,
                                            nowMillis,
                                            DateUtils.MINUTE_IN_MILLIS,
                                        ).toString()
                                }
                            }
                        NavRow(
                            label = device.deviceName,
                            subtitle = subtitle,
                            onClick = { onSelectDevice(device.deviceId) },
                            leadingSymbol = deviceSymbol(device),
                            statusColor = if (isActive) ViperThemeTokens.semanticColors.statusActiveGreen else null,
                        )
                        if (!isLast) {
                            RowDivider()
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
    var cachedDevice by remember { mutableStateOf(device) }
    LaunchedEffect(device) {
        if (device != null) cachedDevice = device
    }
    val displayDevice = device ?: cachedDevice

    var showRenameDialog by remember { mutableStateOf(false) }
    var mountRenameDialog by remember { mutableStateOf(false) }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var mountUpdateConfirm by remember { mutableStateOf(false) }
    var showLoadConfirm by remember { mutableStateOf(false) }
    var mountLoadConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var mountDeleteConfirm by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val updatedStr = stringResource(R.string.action_updated)

    ViperGlassScaffold(
        title = displayDevice?.deviceName ?: stringResource(R.string.device_dialog_title),
        isContentScrolled = listState.canScrollBackward,
        navigationIcon = { MiuixBackButton(onClick = onBack) },
        actions = {
            if (displayDevice != null) {
                ViperTopBarIconButton(
                    symbol = MiuixIcons.Symbol.Edit,
                    contentDescription = stringResource(R.string.action_rename),
                    onClick = {
                        mountRenameDialog = true
                        showRenameDialog = true
                    },
                )
            }
        },
        dialogs = {
            val snackbarHostState = LocalViperSnackbarHostState.current
            val dialogDevice = displayDevice
            if (dialogDevice != null) {
                if (mountRenameDialog) {
                    InputDialog(
                        title = stringResource(R.string.device_rename_title),
                        initialValue = dialogDevice.deviceName,
                        confirmLabel = stringResource(R.string.action_rename),
                        onConfirm = { name ->
                            onRename(dialogDevice.deviceId, name)
                            showRenameDialog = false
                        },
                        onDismiss = { showRenameDialog = false },
                        placeholder = stringResource(R.string.device_name_hint),
                        show = showRenameDialog,
                        onDismissFinished = {
                            if (!showRenameDialog) mountRenameDialog = false
                        },
                    )
                }

                if (mountUpdateConfirm) {
                    ConfirmDialog(
                        title = stringResource(R.string.device_update_title),
                        body = stringResource(R.string.device_update_confirm, dialogDevice.deviceName),
                        confirmLabel = stringResource(R.string.action_update),
                        onConfirm = {
                            onUpdate(dialogDevice.deviceId)
                            showUpdateConfirm = false
                            scope.showViperSnackbar(snackbarHostState, updatedStr)
                        },
                        onDismiss = { showUpdateConfirm = false },
                        show = showUpdateConfirm,
                        onDismissFinished = {
                            if (!showUpdateConfirm) mountUpdateConfirm = false
                        },
                    )
                }

                if (mountLoadConfirm) {
                    ConfirmDialog(
                        title = stringResource(R.string.device_load_title),
                        body = stringResource(R.string.device_load_confirm, dialogDevice.deviceName),
                        confirmLabel = stringResource(R.string.action_load),
                        onConfirm = {
                            showLoadConfirm = false
                            onLoad(dialogDevice.deviceId)
                        },
                        onDismiss = { showLoadConfirm = false },
                        show = showLoadConfirm,
                        onDismissFinished = {
                            if (!showLoadConfirm) mountLoadConfirm = false
                        },
                    )
                }

                if (mountDeleteConfirm) {
                    ConfirmDialog(
                        title = stringResource(R.string.device_delete_title),
                        body = stringResource(R.string.device_delete_confirm, dialogDevice.deviceName),
                        confirmLabel = stringResource(R.string.action_delete),
                        destructive = true,
                        onConfirm = {
                            showDeleteConfirm = false
                            onDelete(dialogDevice.deviceId)
                        },
                        onDismiss = { showDeleteConfirm = false },
                        show = showDeleteConfirm,
                        onDismissFinished = {
                            if (!showDeleteConfirm) mountDeleteConfirm = false
                        },
                    )
                }
            }
        },
    ) { paddingValues, scrollModifier ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding =
            PaddingValues(
                start = paddingValues.calculateStartPadding(layoutDirection) + UiDimens.Standard,
                end = paddingValues.calculateEndPadding(layoutDirection) + UiDimens.Standard,
                top = paddingValues.calculateTopPadding() + UiDimens.Large,
                bottom = paddingValues.calculateBottomPadding() + UiDimens.Standard,
            )

        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            overscrollEffect = null,
            modifier = scrollModifier,
        ) {
            if (displayDevice == null) {
                centeredEmptyItem(R.string.device_no_devices)
            } else {
                item(key = "device_detail_card", contentType = "device_detail_card") {
                    DeviceDetailCard(
                        device = displayDevice,
                        isActive = displayDevice.deviceId == activeDeviceId,
                        onLoad = {
                            mountLoadConfirm = true
                            showLoadConfirm = true
                        },
                        onUpdate = {
                            mountUpdateConfirm = true
                            showUpdateConfirm = true
                        },
                        onDelete = {
                            mountDeleteConfirm = true
                            showDeleteConfirm = true
                        },
                    )
                }
            }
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
    val locale = LocalLocale.current.platformLocale
    val dateFormatter = remember(locale) { SimpleDateFormat("yyyy-MM-dd HH:mm", locale) }
    Column {
        DialogCard {
            InfoRow(
                label = stringResource(R.string.device_label_type),
                value = deviceTypeName(device),
            )
            RowDivider()
            InfoRow(
                label = stringResource(R.string.device_label_address),
                value = if (isBuiltIn) "-" else device.deviceId,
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
                        dateFormatter.format(Date(device.lastConnected))
                    },
            )
            RowDivider()
            DialogIconActionRow {
                IconActionItem(
                    symbol = MiuixIcons.Symbol.PhoneBackupRestore,
                    label = stringResource(R.string.action_load),
                    onClick = onLoad,
                    modifier = Modifier.weight(1f),
                )
                IconActionItem(
                    symbol = MiuixIcons.Symbol.Save,
                    label = stringResource(R.string.action_update),
                    onClick = onUpdate,
                    modifier = Modifier.weight(1f),
                )
                IconActionItem(
                    symbol = MiuixIcons.Symbol.Delete,
                    label = stringResource(R.string.action_delete),
                    onClick = onDelete,
                    enabled = canDelete,
                    tint = MiuixTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (!canDelete) {
            Spacer(modifier = Modifier.height(UiDimens.Medium))
            Text(
                text = stringResource(R.string.device_delete_builtin_note),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = UiDimens.Standard),
            )
        }
    }
}

private fun deviceSymbol(device: DeviceSettings): VariableSymbol =
    when {
        device.deviceId == AudioDevice.ID_SPEAKER -> MiuixIcons.Symbol.Speaker
        device.deviceId == AudioDevice.ID_ANDROID_AUTO -> MiuixIcons.Symbol.Car
        device.deviceId == AudioDevice.ID_WIRED -> MiuixIcons.Symbol.Earphones
        device.deviceId.startsWith("usb:") || device.deviceId.startsWith("usb_") -> MiuixIcons.Symbol.Usb
        device.isHeadphone -> MiuixIcons.Symbol.Bluetooth
        else -> MiuixIcons.Symbol.Speaker
    }

@Composable
private fun deviceTypeName(device: DeviceSettings): String =
    when {
        device.deviceId == AudioDevice.ID_SPEAKER -> stringResource(R.string.device_type_speaker)
        device.deviceId == AudioDevice.ID_ANDROID_AUTO -> stringResource(R.string.device_type_android_auto)
        device.deviceId == AudioDevice.ID_WIRED -> stringResource(R.string.device_type_wired)
        device.deviceId.startsWith("usb_") -> stringResource(R.string.device_type_usb)
        device.isHeadphone -> stringResource(R.string.device_type_bluetooth)
        else -> stringResource(R.string.device_type_speaker)
    }
