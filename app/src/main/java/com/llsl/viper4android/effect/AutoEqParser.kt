package com.llsl.viper4android.effect

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val EQ_MIN_DB = -12.0
private const val EQ_MAX_DB = 12.0

data class GraphicEqPoint(
    val frequencyHz: Double,
    val gainDb: Double,
)

object AutoEqParser {
    fun centerFrequenciesForCount(bandCount: Int): List<Double> =
        BuiltinPresets.eqGraphLabelsForCount(bandCount).map { label ->
            val trimmed = label.trim().lowercase()
            if (trimmed.endsWith("k")) {
                trimmed.removeSuffix("k").toDouble() * 1000.0
            } else {
                trimmed.toDouble()
            }
        }

    /**
     * Parses AutoEq / Equalizer APO `GraphicEQ: freq gain; freq gain; ...` text and resamples it
     * onto the active [targetBandCount] (10, 15, 25, or 31) grid via log-frequency interpolation.
     */
    fun parseGraphicEq(
        rawText: String,
        targetBandCount: Int,
    ): Result<List<Double>> =
        runCatching {
            val points = parsePoints(rawText)
            require(points.isNotEmpty()) { "No valid GraphicEQ points found" }
            val targets = centerFrequenciesForCount(targetBandCount)
            targets.map { freq ->
                roundTenth(interpolateLogFrequency(points, freq).coerceIn(EQ_MIN_DB, EQ_MAX_DB))
            }
        }

    fun parsePoints(rawText: String): List<GraphicEqPoint> {
        val normalizedText = rawText.removePrefix("\uFEFF")
        val cleaned =
            normalizedText
                .lineSequence()
                .map { it.trim().removePrefix("\uFEFF") }
                .firstOrNull { it.startsWith("GraphicEQ:", ignoreCase = true) }
                ?.substringAfter(':')
                ?: normalizedText
        return cleaned
            .split(';')
            .mapNotNull { segment ->
                val tokens = segment.trim().split(Regex("\\s+"))
                if (tokens.size < 2) return@mapNotNull null
                val freq = tokens[0].toDoubleOrNull() ?: return@mapNotNull null
                val gain = tokens[1].toDoubleOrNull() ?: return@mapNotNull null
                if (!freq.isFinite() || freq <= 0.0 || !gain.isFinite()) return@mapNotNull null
                GraphicEqPoint(frequencyHz = freq, gainDb = gain)
            }.sortedBy { it.frequencyHz }
    }

    /**
     * Blends [current] with an already-resampled [imported] curve.
     * 0% leaves the current curve untouched; 100% returns [imported].
     */
    fun blendBands(
        current: List<Double>,
        imported: List<Double>,
        strengthPercent: Int,
    ): List<Double> {
        require(current.size == imported.size) { "Current and imported curves must have the same band count" }
        val percent = strengthPercent.coerceIn(0, 100)
        if (percent == 0) return current
        if (percent == 100) return imported
        val factor = percent / 100.0
        return current.mapIndexed { index, currentGain ->
            val importedGain = imported[index]
            roundTenth((currentGain + (importedGain - currentGain) * factor).coerceIn(EQ_MIN_DB, EQ_MAX_DB))
        }
    }

    /** Serializes the active EQ as a GraphicEQ line suitable for AutoEq text-file export. */
    fun formatGraphicEq(
        bands: List<Double>,
        bandCount: Int = bands.size,
    ): String {
        val frequencies = centerFrequenciesForCount(bandCount)
        val count = minOf(bandCount, bands.size, frequencies.size)
        return buildString {
            append("GraphicEQ:")
            for (index in 0 until count) {
                append(if (index == 0) ' ' else ';')
                if (index > 0) append(' ')
                val frequency = frequencies[index]
                if (frequency == frequency.roundToLong().toDouble()) {
                    append(frequency.roundToLong())
                } else {
                    append(String.format(Locale.US, "%.1f", frequency))
                }
                append(' ')
                append(String.format(Locale.US, "%.1f", roundTenth(bands[index].coerceIn(EQ_MIN_DB, EQ_MAX_DB))))
            }
            append('\n')
        }
    }

    /** Shifts all bands down so the peak sits at 0 dB (prevents digital clipping when boosting). */
    fun normalizeHeadroom(bands: List<Double>): List<Double> {
        val max = bands.maxOrNull() ?: return bands
        if (max <= 0.0) return bands
        return bands.map { roundTenth((it - max).coerceIn(EQ_MIN_DB, EQ_MAX_DB)) }
    }

    fun invertBands(bands: List<Double>): List<Double> = bands.map { roundTenth((-it).coerceIn(EQ_MIN_DB, EQ_MAX_DB)) }

    /** Applies a linear dB tilt from `-slopeDb` (lows) to `+slopeDb` (highs). */
    fun tiltBands(
        bands: List<Double>,
        slopeDb: Double,
    ): List<Double> {
        if (bands.size <= 1) return bands
        val last = (bands.size - 1).toDouble()
        return bands.mapIndexed { index, value ->
            val t = index / last * 2.0 - 1.0
            roundTenth((value + t * slopeDb).coerceIn(EQ_MIN_DB, EQ_MAX_DB))
        }
    }

    fun shiftBands(
        bands: List<Double>,
        deltaDb: Double,
    ): List<Double> = bands.map { roundTenth((it + deltaDb).coerceIn(EQ_MIN_DB, EQ_MAX_DB)) }

    /** 3-tap triangular smoothing `[0.25, 0.5, 0.25]` with preserved endpoints. */
    fun smoothBands(bands: List<Double>): List<Double> {
        if (bands.size < 3) return bands
        return bands.mapIndexed { index, value ->
            when (index) {
                0, bands.lastIndex -> {
                    roundTenth(value.coerceIn(EQ_MIN_DB, EQ_MAX_DB))
                }

                else -> {
                    val smoothed = bands[index - 1] * 0.25 + value * 0.5 + bands[index + 1] * 0.25
                    roundTenth(smoothed.coerceIn(EQ_MIN_DB, EQ_MAX_DB))
                }
            }
        }
    }

    private fun interpolateLogFrequency(
        points: List<GraphicEqPoint>,
        targetFreq: Double,
    ): Double {
        if (targetFreq <= points.first().frequencyHz) return points.first().gainDb
        if (targetFreq >= points.last().frequencyHz) return points.last().gainDb
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            if (targetFreq >= a.frequencyHz && targetFreq <= b.frequencyHz) {
                if (abs(b.frequencyHz - a.frequencyHz) < 1e-6) return a.gainDb
                val logA = ln(a.frequencyHz)
                val logB = ln(b.frequencyHz)
                val t = (ln(targetFreq) - logA) / (logB - logA)
                return a.gainDb + (b.gainDb - a.gainDb) * t
            }
        }
        return points.last().gainDb
    }

    private fun roundTenth(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
