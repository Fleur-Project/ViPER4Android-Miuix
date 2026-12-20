package com.llsl.viper4android.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.ViperGlassBottomSheet
import com.llsl.viper4android.ui.components.ViperGlassCard
import com.llsl.viper4android.ui.components.ViperGlassDropdownPreference
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LabeledDropdown(
    label: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDeleteOption: ((Int, String) -> Unit)? = null,
    isOptionDeletable: (Int, String) -> Boolean = { _, _ -> onDeleteOption != null },
) {
    var showSheet by remember { mutableStateOf(false) }
    var sheetMounted by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Pair<Int, String>?>(null) }
    val selectedIndex = options.indexOf(selectedValue)

    val backdrop = LocalViperBackdrop.current

    if (onDeleteOption == null && options.isNotEmpty()) {
        ViperGlassDropdownPreference(
            items = options,
            selectedIndex = selectedIndex,
            title = label,
            backdrop = backdrop,
            summary = if (selectedIndex < 0 && selectedValue.isNotEmpty()) selectedValue else null,
            showValue = selectedIndex >= 0,
            enabled = enabled,
            insideMargin = PaddingValues(horizontal = UiDimens.None, vertical = UiDimens.Large),
            onSelectedIndexChange = { index ->
                if (index in options.indices) {
                    onOptionSelected(index, options[index])
                }
            },
            modifier = modifier,
        )
    } else {
        BasicComponent(
            title = label,
            endActions = {
                if (selectedValue.isNotEmpty()) {
                    Text(
                        text = selectedValue,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = UiDimens.ValueColumnWidth * 2),
                    )
                    Spacer(modifier = Modifier.width(UiDimens.Compact))
                }
                DropdownArrowEndAction(actionColor = MiuixTheme.colorScheme.onSurfaceVariantActions)
            },
            insideMargin = PaddingValues(horizontal = UiDimens.None, vertical = UiDimens.Large),
            onClick = {
                if (enabled) {
                    sheetMounted = true
                    showSheet = true
                }
            },
            enabled = enabled,
            modifier = modifier,
        )

        if (sheetMounted) {
            ViperGlassBottomSheet(
                onDismissRequest = { showSheet = false },
                show = showSheet,
                backdrop = backdrop,
                title = label,
                onDismissFinished = {
                    if (!showSheet) sheetMounted = false
                },
            ) { sheetPadding ->
                if (options.isEmpty()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = sheetPadding.calculateBottomPadding() + UiDimens.Standard),
                    ) {
                        DialogEmptyState(text = selectedValue.ifEmpty { stringResource(R.string.status_unknown) })
                    }
                } else {
                    ViperGlassCard(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = sheetPadding.calculateBottomPadding() + UiDimens.Standard),
                    ) {
                        val optionKeys =
                            remember(options) {
                                val counts = HashMap<String, Int>(options.size)
                                options.map { option ->
                                    val count = counts.getOrDefault(option, 0)
                                    counts[option] = count + 1
                                    if (count == 0) option else "$option#$count"
                                }
                            }
                        val maxSheetListHeight =
                            with(LocalDensity.current) {
                                (
                                    LocalWindowInfo.current.containerSize.height
                                        .toDp() * 0.55f
                                ).coerceIn(160.dp, 420.dp)
                            }
                        LazyColumn(
                            overscrollEffect = null,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = maxSheetListHeight)
                                    .overScrollVertical(),
                        ) {
                            itemsIndexed(
                                items = options,
                                key = { index, _ -> optionKeys[index] },
                                contentType = { _, _ -> "dropdown_option" },
                            ) { index, option ->
                                val canDelete = onDeleteOption != null && isOptionDeletable(index, option)
                                val isSelected = index == selectedIndex || option == selectedValue
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                role = Role.RadioButton,
                                                onClick = {
                                                    onOptionSelected(index, option)
                                                    showSheet = false
                                                },
                                                onLongClick =
                                                    if (canDelete) {
                                                        {
                                                            deleteTarget = index to option
                                                            showSheet = false
                                                        }
                                                    } else {
                                                        null
                                                    },
                                            ).semantics { selected = isSelected },
                                ) {
                                    BasicComponent(
                                        title = option,
                                        titleColor =
                                            BasicComponentDefaults.titleColor(
                                                color =
                                                    if (isSelected) {
                                                        MiuixTheme.colorScheme.primary
                                                    } else {
                                                        MiuixTheme.colorScheme.onSurface
                                                    },
                                            ),
                                        endActions = {
                                            if (isSelected) {
                                                RadioButton(
                                                    selected = true,
                                                    onClick = null,
                                                )
                                            }
                                            if (canDelete) {
                                                Spacer(modifier = Modifier.width(UiDimens.Medium))
                                                IconButton(
                                                    onClick = {
                                                        deleteTarget = index to option
                                                        showSheet = false
                                                    },
                                                ) {
                                                    Symbol(
                                                        symbol = MiuixIcons.Symbol.Delete,
                                                        contentDescription = stringResource(R.string.action_delete),
                                                        tint = MiuixTheme.colorScheme.error,
                                                        modifier = Modifier.size(UiDimens.IconMedium),
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                                if (index < options.lastIndex) {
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

    var lastDeleteTarget by remember { mutableStateOf<Pair<Int, String>?>(null) }
    LaunchedEffect(deleteTarget) {
        if (deleteTarget != null) lastDeleteTarget = deleteTarget
    }

    lastDeleteTarget?.let { (index, name) ->
        ConfirmDialog(
            title = stringResource(R.string.delete_file_title),
            body = stringResource(R.string.delete_file_message, name),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                onDeleteOption?.invoke(index, name)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
            show = deleteTarget != null,
            onDismissFinished = {
                if (deleteTarget == null) lastDeleteTarget = null
            },
        )
    }
}
