package com.llsl.viper4android.ui.screens.main.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.llsl.viper4android.R
import com.llsl.viper4android.effect.EffectState
import com.llsl.viper4android.effect.Effects
import com.llsl.viper4android.ui.components.ConfirmDialog
import com.llsl.viper4android.ui.components.EqCurveGraph
import com.llsl.viper4android.ui.components.LabeledDropdown
import com.llsl.viper4android.ui.components.LabeledSlider
import com.llsl.viper4android.ui.components.SliderEdit
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.navigation.ViperRoute
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EqualizerSection(
    state: EffectState,
    actions: EffectActions,
    onOpenEqEditor: (Int) -> Unit = {},
) {
    val eqVals = state.eq
    val enabled = eqVals.enable
    val bandCount = eqVals.bandCount

    val bands: List<Float> =
        remember(eqVals.bands) {
            eqVals.bands.map { it.toFloat() }
        }

    EffectSection(
        title = stringResource(R.string.section_equalizer),
        enabled = enabled,
        onEnabledChange = actions::setEqEnabled,
        descriptionRes = R.string.effect_desc_equalizer,
        icon = MiuixIcons.Symbol.Tune,
        summary = stringResource(R.string.label_eq_n_bands, bandCount),
    ) {
        val bandCounts = listOf(10, 15, 25, 31)
        val bandCountOptions = bandCounts.map { stringResource(R.string.label_eq_n_bands, it) }
        val bandCountIndex =
            when (bandCount) {
                15 -> 1
                25 -> 2
                31 -> 3
                else -> 0
            }
        LabeledDropdown(
            label = stringResource(R.string.label_eq_bands),
            selectedValue = bandCountOptions[bandCountIndex],
            options = bandCountOptions,
            onOptionSelected = { index, _ -> actions.setEqBandCount(bandCounts[index]) },
        )

        if (bands.size >= bandCount) {
            EqCurveGraph(
                bands = bands,
                onClick = { onOpenEqEditor(bandCount) },
                modifier =
                    Modifier
                        .navTransitionSource(
                            route = ViperRoute.EqEditor(bandCount),
                            cornerRadius = UiDimens.Large,
                            containerColor = MiuixTheme.colorScheme.surfaceContainerHighest,
                            sourceKey = "eq_$bandCount",
                        ).height(UiDimens.EqGraphHeight),
                bandCount = bandCount,
            )
        }
    }
}

@Composable
fun DynamicEqSection(
    state: EffectState,
    actions: EffectActions,
) {
    val dynVals = state.dynamicEq
    val enabled = dynVals.enable
    val bandCount = dynVals.bandCount

    val freqs = dynVals.freqs.take(bandCount)
    val qs = dynVals.qs.take(bandCount)
    val gains = dynVals.gains.take(bandCount)
    val thresholds = dynVals.thresholds.take(bandCount)
    val attacks = dynVals.attacks.take(bandCount)
    val releases = dynVals.releases.take(bandCount)
    val filterTypes = dynVals.filterTypes.take(bandCount)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val safeTab = if (bandCount > 0) selectedTab.coerceIn(0, bandCount - 1) else 0
    var deleteBandIndex by remember { mutableIntStateOf(-1) }
    var lastDeleteBandIndex by remember { mutableIntStateOf(0) }
    var mountDeleteBandDialog by remember { mutableStateOf(false) }
    LaunchedEffect(deleteBandIndex) {
        if (deleteBandIndex >= 0) {
            lastDeleteBandIndex = deleteBandIndex
            mountDeleteBandDialog = true
        }
    }

    fun formatFreq(hz: Int): String =
        when {
            hz >= 1000 -> "${hz / 1000}kHz"
            else -> "${hz}Hz"
        }

    if (mountDeleteBandDialog) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_delete_band),
            body =
                stringResource(
                    R.string.dialog_delete_band_confirm,
                    formatFreq(freqs.getOrElse(lastDeleteBandIndex) { 1000 }),
                ),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = {
                val i = deleteBandIndex
                deleteBandIndex = -1
                if (i >= 0) {
                    actions.removeDynamicEqBand(i)
                    if (selectedTab >= bandCount - 1) selectedTab = maxOf(0, bandCount - 2)
                }
            },
            onDismiss = { deleteBandIndex = -1 },
            show = deleteBandIndex >= 0,
            onDismissFinished = {
                if (deleteBandIndex < 0) mountDeleteBandDialog = false
            },
        )
    }

    EffectSection(
        title = stringResource(R.string.section_dynamic_eq),
        enabled = enabled,
        onEnabledChange = actions::setDynamicEqEnabled,
        descriptionRes = R.string.effect_desc_dynamic_eq,
        icon = MiuixIcons.Symbol.SoundWave,
    ) {
        val bandTabLabels =
            remember(freqs, bandCount) {
                List(bandCount) { i -> formatFreq(freqs.getOrElse(i) { 1000 }) }
            }
        val lastFreq = if (bandCount > 0) freqs.getOrElse(bandCount - 1) { 0 } else 0

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = UiDimens.Medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiDimens.Compact),
        ) {
            if (bandTabLabels.isNotEmpty()) {
                TabRow(
                    tabs = bandTabLabels,
                    selectedTabIndex = safeTab,
                    onTabSelected = { selectedTab = it },
                    minWidth = 60.dp,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            if (bandCount < 10 && lastFreq < 20000) {
                IconButton(
                    onClick = {
                        actions.addDynamicEqBand()
                        selectedTab = bandCount
                    },
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Add,
                        contentDescription = stringResource(R.string.action_add_band),
                        weight = SymbolWeights.Medium,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(UiDimens.IconMedium),
                    )
                }
            }
            if (bandCount > 1) {
                IconButton(
                    onClick = { deleteBandIndex = safeTab },
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Delete,
                        contentDescription = stringResource(R.string.action_delete_band),
                        weight = SymbolWeights.Medium,
                        tint = MiuixTheme.colorScheme.error,
                        modifier = Modifier.size(UiDimens.IconMedium),
                    )
                }
            }
        }

        if (bandCount > 0) {
            val freq = freqs.getOrElse(safeTab) { 1000 }
            val q = qs.getOrElse(safeTab) { 1.5f }
            val gain = gains.getOrElse(safeTab) { 0.0f }
            val threshold = thresholds.getOrElse(safeTab) { -30.0f }
            val attack = attacks.getOrElse(safeTab) { 10.0f }
            val release = releases.getOrElse(safeTab) { 100.0f }
            val filterType = filterTypes.getOrElse(safeTab) { 0 }.coerceIn(0, 2)

            val minFreqInt =
                if (safeTab > 0) freqs.getOrElse(safeTab - 1) { 20 } + 5 else 20
            val maxFreqInt =
                if (safeTab < bandCount - 1) freqs.getOrElse(safeTab + 1) { 20000 } - 5 else 20000
            val minFreq = minFreqInt.toFloat()
            val maxFreq = maxFreqInt.toFloat()

            val onFreqChange: (Int) -> Unit = { actions.applyBandPref(Effects.dynamicEq.freqs, safeTab, it, bandCount) }
            val onQChange: (Float) -> Unit = { actions.applyBandPref(Effects.dynamicEq.qs, safeTab, it, bandCount) }
            val onGainChange: (Float) -> Unit = { actions.applyBandPref(Effects.dynamicEq.gains, safeTab, it, bandCount) }
            val onThresholdChange: (Float) -> Unit = {
                actions.applyBandPref(Effects.dynamicEq.thresholds, safeTab, it, bandCount)
            }
            val onAttackChange: (Float) -> Unit = {
                actions.applyBandPref(Effects.dynamicEq.attacks, safeTab, it, bandCount)
            }
            val onReleaseChange: (Float) -> Unit = {
                actions.applyBandPref(Effects.dynamicEq.releases, safeTab, it, bandCount)
            }
            val onFilterTypeChange: (Int) -> Unit = {
                actions.applyBandPref(Effects.dynamicEq.filterTypes, safeTab, it, bandCount)
            }

            LabeledSlider(
                label = stringResource(R.string.label_frequency),
                value = freq.toFloat(),
                onValueChange = { onFreqChange(snapStep5(it, minFreqInt, maxFreqInt)) },
                valueRange = minFreq..maxFreq,
                steps = 0,
                valueLabel = "$freq Hz",
                edit =
                    SliderEdit(
                        displayValue = freq.toDouble(),
                        displayRange = minFreq.toDouble()..maxFreq.toDouble(),
                        decimals = 0,
                        unit = "Hz",
                        onCommit = {
                            onFreqChange(it.roundToInt().coerceIn(minFreq.roundToInt(), maxFreq.roundToInt()))
                        },
                    ),
            )
            LabeledSlider(
                label = stringResource(R.string.label_dynamic_eq_q_factor),
                value = q,
                onValueChange = onQChange,
                valueRange = 0.5f..8.0f,
                valueLabel = String.format(Locale.US, "%.1f", q),
                edit =
                    SliderEdit(
                        displayValue = q.toDouble(),
                        displayRange = 0.5..8.0,
                        decimals = 1,
                        onCommit = { onQChange(it.toFloat().coerceIn(0.5f, 8.0f)) },
                    ),
            )
            LabeledSlider(
                label = stringResource(R.string.label_dynamic_eq_target_gain),
                value = gain,
                onValueChange = onGainChange,
                valueRange = -12f..12f,
                valueLabel = String.format(Locale.US, "%.1f dB", gain),
                edit =
                    SliderEdit(
                        displayValue = gain.toDouble(),
                        displayRange = -12.0..12.0,
                        decimals = 1,
                        unit = "dB",
                        onCommit = { onGainChange(it.toFloat().coerceIn(-12.0f, 12.0f)) },
                    ),
            )
            LabeledSlider(
                label = stringResource(R.string.label_threshold),
                value = threshold,
                onValueChange = onThresholdChange,
                valueRange = -80f..0f,
                valueLabel = String.format(Locale.US, "%.1f dB", threshold),
                edit =
                    SliderEdit(
                        displayValue = threshold.toDouble(),
                        displayRange = -80.0..0.0,
                        decimals = 1,
                        unit = "dB",
                        onCommit = { onThresholdChange(it.toFloat().coerceIn(-80.0f, 0.0f)) },
                    ),
            )
            LabeledSlider(
                label = stringResource(R.string.label_attack),
                value = attack,
                onValueChange = onAttackChange,
                valueRange = 1f..100f,
                valueLabel = "${attack.roundToInt()} ms",
                edit =
                    SliderEdit(
                        displayValue = attack.toDouble(),
                        displayRange = 1.0..100.0,
                        decimals = 0,
                        unit = "ms",
                        onCommit = { onAttackChange(it.toFloat().coerceIn(1.0f, 100.0f)) },
                    ),
            )
            LabeledSlider(
                label = stringResource(R.string.label_release),
                value = release,
                onValueChange = onReleaseChange,
                valueRange = 10f..500f,
                valueLabel = "${release.roundToInt()} ms",
                edit =
                    SliderEdit(
                        displayValue = release.toDouble(),
                        displayRange = 10.0..500.0,
                        decimals = 0,
                        unit = "ms",
                        onCommit = { onReleaseChange(it.toFloat().coerceIn(10.0f, 500.0f)) },
                    ),
            )
            val filterTypeNames =
                listOf(
                    stringResource(R.string.filter_peak),
                    stringResource(R.string.filter_low_shelf),
                    stringResource(R.string.filter_high_shelf),
                )
            LabeledDropdown(
                label = stringResource(R.string.label_dynamic_eq_filter_type),
                selectedValue = filterTypeNames[filterType],
                options = filterTypeNames,
                onOptionSelected = { index, _ -> onFilterTypeChange(index) },
            )
        }
    }
}
