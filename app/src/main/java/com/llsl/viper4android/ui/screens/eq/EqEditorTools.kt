package com.llsl.viper4android.ui.screens.eq

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.AutoEqParser
import com.llsl.viper4android.ui.components.ActionRow
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.RowDivider
import com.llsl.viper4android.ui.components.ScrollableDialogBody
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

private const val MAX_GRAPHIC_EQ_FILE_BYTES = 512 * 1024

@Composable
internal fun EqToolsSheet(
    show: Boolean,
    onNormalize: () -> Unit,
    onInvert: () -> Unit,
    onSmooth: () -> Unit,
    onTilt: (Double) -> Unit,
    onShift: (Double) -> Unit,
    onExportGraphicEq: () -> Unit,
    onReset: () -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val windowHeightDp = with(LocalDensity.current) { containerHeightPx.toDp() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassBottomSheet(
        onDismissRequest = onDismissRequest,
        show = show,
        backdrop = LocalViperBackdrop.current,
        progressiveBlur = true,
        title = stringResource(R.string.eq_tools_title),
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
            GlassCard {
                ActionRow(
                    label = stringResource(R.string.eq_tool_normalize),
                    subtitle = stringResource(R.string.eq_tool_normalize_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onNormalize()
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_invert),
                    subtitle = stringResource(R.string.eq_tool_invert_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onInvert()
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_smooth),
                    subtitle = stringResource(R.string.eq_tool_smooth_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onSmooth()
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_tilt_warm),
                    subtitle = stringResource(R.string.eq_tool_tilt_warm_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onTilt(-2.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_tilt_bright),
                    subtitle = stringResource(R.string.eq_tool_tilt_bright_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onTilt(2.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_shift_down),
                    subtitle = stringResource(R.string.eq_tool_shift_down_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onShift(-1.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_shift_up),
                    subtitle = stringResource(R.string.eq_tool_shift_up_desc),
                    symbol = MiuixIcons.Symbol.Tune,
                    onClick = {
                        onShift(1.0)
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.eq_tool_export_autoeq),
                    subtitle = stringResource(R.string.eq_tool_export_autoeq_desc),
                    symbol = MiuixIcons.Symbol.File,
                    onClick = {
                        onExportGraphicEq()
                        onDismissRequest()
                    },
                )
                RowDivider()
                ActionRow(
                    label = stringResource(R.string.action_reset),
                    subtitle = stringResource(R.string.eq_tool_reset_desc),
                    symbol = MiuixIcons.Symbol.Reset,
                    onClick = {
                        onReset()
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

@Composable
internal fun AutoEqImportDialog(
    show: Boolean,
    bandCount: Int,
    currentBands: List<Double>,
    onPreview: (List<Double>) -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    val textState = remember { TextFieldState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showError by remember { mutableStateOf(false) }
    var showFileReadError by remember { mutableStateOf(false) }
    var strengthPercent by remember { mutableIntStateOf(100) }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                readGraphicEqFile(context, uri)
                    .onSuccess { text ->
                        textState.setTextAndPlaceCursorAtEnd(text)
                        showError = false
                        showFileReadError = false
                    }.onFailure {
                        showFileReadError = true
                    }
            }
        }

    LaunchedEffect(show) {
        if (show) {
            textState.clearText()
            showError = false
            showFileReadError = false
            strengthPercent = 100
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = stringResource(R.string.eq_autoeq_title),
        summary = stringResource(R.string.eq_autoeq_hint, bandCount),
        onDismissFinished = onDismissFinished,
    ) {
        ScrollableDialogBody(modifier = Modifier.fillMaxWidth()) {
            GlassTextField(
                state = textState,
                label = stringResource(R.string.eq_autoeq_field_label),
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 6),
                modifier = Modifier.fillMaxWidth(),
            )
            if (showError || showFileReadError) {
                Spacer(modifier = Modifier.height(UiDimens.Small))
                Text(
                    text =
                        stringResource(
                            if (showFileReadError) {
                                R.string.eq_autoeq_file_read_failed
                            } else {
                                R.string.eq_autoeq_invalid
                            },
                        ),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                )
            }
            Spacer(modifier = Modifier.height(UiDimens.Medium))
            Button(
                onClick = {
                    importLauncher.launch(arrayOf("text/plain", "text/*"))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.eq_autoeq_load_file),
                    style = MiuixTheme.textStyles.button,
                )
            }
            Spacer(modifier = Modifier.height(UiDimens.Medium))
            LabeledSlider(
                label = stringResource(R.string.eq_autoeq_strength),
                value = strengthPercent.toFloat(),
                onValueChange = { strengthPercent = it.roundToInt().coerceIn(0, 100) },
                valueRange = 0f..100f,
                valueLabel = "$strengthPercent%",
            )
            Spacer(modifier = Modifier.height(UiDimens.Large))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                ViperGlassDialogButton(
                    text = stringResource(R.string.eq_autoeq_preview),
                    onClick = {
                        val parsed = AutoEqParser.parseGraphicEq(textState.text.toString(), bandCount).getOrNull()
                        if (parsed == null) {
                            showError = true
                            showFileReadError = false
                        } else {
                            showError = false
                            onPreview(AutoEqParser.blendBands(currentBands, parsed, strengthPercent))
                            onDismiss()
                        }
                    },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private suspend fun readGraphicEqFile(
    context: Context,
    uri: Uri,
): Result<String> =
    withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri) ?: error("Unable to open text file")
            val bytes =
                stream.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_GRAPHIC_EQ_FILE_BYTES) error("GraphicEQ file is too large")
                        output.write(buffer, 0, read)
                    }
                    output.toByteArray()
                }
            bytes.toString(Charsets.UTF_8)
        }
    }
