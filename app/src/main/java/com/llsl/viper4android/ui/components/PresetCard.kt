package com.llsl.viper4android.ui.components

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangle
import com.llsl.viper4android.R
import com.llsl.viper4android.data.model.Preset
import com.llsl.viper4android.ui.components.liquid.LocalLiquidBackgroundBackdrop
import com.llsl.viper4android.ui.components.liquid.isLiquidGlassSelected
import com.llsl.viper4android.ui.components.liquid.viperLiquidSurface
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun PresetCard(
    preset: Preset,
    lastLoaded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.Sink,
) {
    val bands = remember(preset.id, preset.updatedAt) { presetEqBands(preset) }
    val updated =
        remember(preset.updatedAt) {
            DateUtils
                .getRelativeTimeSpanString(
                    preset.updatedAt,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ).toString()
        }

    val cardContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(UiDimens.Standard)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MiuixTheme.textStyles.title3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(UiDimens.Tiny))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = updated,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        if (lastLoaded) {
                            Spacer(modifier = Modifier.width(UiDimens.Medium))
                            ViperCompactTag(text = stringResource(R.string.home_last_loaded))
                        }
                    }
                }
                Spacer(modifier = Modifier.width(UiDimens.Medium))
                Symbol(
                    symbol = MiuixIcons.Symbol.Playlist,
                    contentDescription = null,
                    weight = SymbolWeights.Medium,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(UiDimens.IconMedium),
                )
            }
            if (bands.size >= 2) {
                Spacer(modifier = Modifier.height(UiDimens.Large))
                EqSparkline(
                    bands = bands,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                )
            }
        }
    }

    if (isLiquidGlassSelected()) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .viperLiquidSurface(
                        backdrop = LocalLiquidBackgroundBackdrop.current,
                        shape = RoundedRectangle(UiDimens.Standard),
                        blurRadius = 10.dp,
                        refractionHeight = 8.dp,
                        refractionAmount = 14.dp,
                        highlight = { Highlight.Ambient.copy(alpha = 0.55f) },
                        shadow = { Shadow(radius = 10.dp, color = Color.Black.copy(alpha = 0.06f)) },
                    ).clickable(role = Role.Button, onClick = onClick)
                    .semantics(mergeDescendants = true) {},
        ) {
            cardContent()
        }
    } else {
        Card(
            onClick = onClick,
            pressFeedbackType = pressFeedbackType,
            showIndication = true,
            modifier =
                modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
        ) {
            cardContent()
        }
    }
}

private fun presetEqBands(preset: Preset): List<Float> =
    runCatching {
        val root = JSONObject(preset.settingsJson)
        val eq = root.optJSONObject("equalizer") ?: return emptyList()
        val bands = eq.optJSONArray("bands") ?: return emptyList()
        List(bands.length()) { index -> bands.optDouble(index, 0.0).toFloat() }
    }.getOrDefault(emptyList())
