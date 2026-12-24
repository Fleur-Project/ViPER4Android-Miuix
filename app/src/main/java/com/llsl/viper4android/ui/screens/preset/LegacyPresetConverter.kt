package com.llsl.viper4android.ui.screens.preset

import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.ln
import kotlin.math.pow

private val LEGACY_SLOT_TO_KEY: Map<Pair<String, String>, String> =
    LEGACY_PREFS.entries.associate { (key, info) -> (info.group to info.field) to key }

private val LEGACY_V1_METADATA_KEYS = setOf("schemaVersion", "name", "createdAt")

private val LEGACY_V1_SHARED_KEYS: Set<String> =
    LEGACY_PREFS.entries
        .filter { (key, info) -> key == info.spkKey }
        .mapTo(HashSet()) { it.key }

private val LEGACY_V1_HEADPHONE_KEYS: Set<String> =
    LEGACY_PREFS.keys.filterTo(HashSet()) { it !in LEGACY_V1_SHARED_KEYS } + "masterEnabled"

private val LEGACY_V1_SPEAKER_KEYS: Set<String> =
    LEGACY_PREFS.values
        .map { it.spkKey }
        .filter { it.startsWith("spk") }
        .toSet() + "spkMasterEnabled"

private val LEGACY_V1_PREF_KEYS: Set<String> =
    LEGACY_PREFS.keys + LEGACY_PREFS.values.map { it.spkKey }

private val LEGACY_V1_RECOGNIZABLE_KEYS: Set<String> =
    LEGACY_V1_PREF_KEYS + "masterEnabled" + "spkMasterEnabled"

private val LEGACY_V1_SUPPORTED_TOP_KEYS: Set<String> =
    LEGACY_V1_METADATA_KEYS + LEGACY_V1_PREF_KEYS

private val LEGACY_XML_LEGACY_ADOPTED_IDS: Set<String> =
    (0..16).map { (65627 + it).toString() }.toSet() +
        setOf(
            "65595",
            "65596",
            "65589",
            "65591;65592;65593",
            "65594",
            "65597",
            "65600",
            "65601",
            "65602",
            "65598",
            "65599",
        )

private val LEGACY_XML_SPECIAL_IDS: Set<String> =
    setOf(
        "65577",
        "65580",
        "65549;65550",
        "65570;65571;65572",
    )

private val LEGACY_XML_SUPPORTED_IDS: Set<String> =
    LEGACY_XML_BOOL_IDS.keys +
        LEGACY_XML_INT_IDS.keys +
        LEGACY_XML_STRING_IDS.keys +
        LEGACY_XML_MODE_IDS.keys +
        LEGACY_XML_LEGACY_ADOPTED_IDS +
        LEGACY_XML_SPECIAL_IDS

private val LEGACY_BARE_AMP = Regex("""&(?!(?:amp|lt|gt|quot|apos|#\d+|#x[0-9a-fA-F]+);)""")

private typealias LegacyDoubleTransform = (Double) -> Double
private typealias LegacyIntTransform = (Int) -> Int

private val LEGACY_LOG_GAIN_PER_DB = ln(10.0) / 20.0

private fun dbToRaw(db: Double): Double = db * LEGACY_LOG_GAIN_PER_DB

private fun msToSeconds(ms: Double): Double = ms / 1000.0

private fun adaptToSeconds(amount: Double): Double = 4.0.pow(amount)

private val LEGACY_FLOAT_SCALAR_CONV: Map<Pair<String, String>, LegacyDoubleTransform> =
    mapOf(
        ("masterLimiter" to "outputVolume") to { v -> v / 100.0 },
        ("masterLimiter" to "channelPan") to { v -> v / 100.0 },
        ("masterLimiter" to "threshold") to { v -> v / 100.0 },
        ("playbackGainControl" to "strength") to { v -> v / 100.0 },
        ("playbackGainControl" to "maxGain") to { v -> v / 100.0 },
        ("playbackGainControl" to "outputThreshold") to { v -> v / 100.0 },
        ("lufs" to "target") to { v -> v / -10.0 },
        ("lufs" to "maxGain") to { v -> v / 10.0 },
        ("convolver" to "crossChannel") to { v -> v / 100.0 },
        ("diffSurround" to "wetDryMix") to { v -> v / 100.0 },
        ("stereoImager" to "lowWidth") to { v -> v / 100.0 },
        ("stereoImager" to "midWidth") to { v -> v / 100.0 },
        ("stereoImager" to "highWidth") to { v -> v / 100.0 },
        ("reverb" to "wet") to { v -> v / 100.0 },
        ("reverb" to "dry") to { v -> v / 100.0 },
        ("dynamicSystem" to "sideGainLow") to { v -> v / 100.0 },
        ("dynamicSystem" to "sideGainHigh") to { v -> v / 100.0 },
        ("dynamicSystem" to "strength") to { v -> v / 100.0 },
        ("psychoacousticBass" to "intensity") to { v -> v / 100.0 },
        ("psychoacousticBass" to "originalLevel") to { v -> v / 100.0 },
        ("bass" to "gain") to { v -> v / 100.0 },
        ("bassMono" to "gain") to { v -> v / 100.0 },
        ("clarity" to "gain") to { v -> v / 100.0 },
        ("spectrumExtension" to "exciter") to { v -> v / 100.0 * 5.6 },
        ("fieldSurround" to "midImage") to { v -> v / 10.0 + 1.0 },
        ("reverb" to "roomSize") to { v -> v / 10.0 },
        ("reverb" to "width") to { v -> v / 10.0 },
        ("reverb" to "damp") to { v -> v / 10.0 },
        ("fetCompressor" to "threshold") to { v -> dbToRaw(v) },
        ("fetCompressor" to "ratio") to { v -> -(v / 100.0) },
        ("fetCompressor" to "knee") to { v -> dbToRaw(v) },
        ("fetCompressor" to "kneeMulti") to { v -> v / 25.0 },
        ("fetCompressor" to "gain") to { v -> dbToRaw(v) },
        ("fetCompressor" to "attack") to { v -> msToSeconds(v) },
        ("fetCompressor" to "maxAttack") to { v -> msToSeconds(v) },
        ("fetCompressor" to "release") to { v -> msToSeconds(v) },
        ("fetCompressor" to "maxRelease") to { v -> msToSeconds(v) },
        ("fetCompressor" to "crest") to { v -> msToSeconds(v) },
        ("fetCompressor" to "adapt") to { v -> adaptToSeconds(v / 100.0) },
    )

private val LEGACY_INT_SCALAR_CONV: Map<Pair<String, String>, LegacyIntTransform> =
    mapOf(
        ("bass" to "frequency") to { v -> v + 15 },
        ("bassMono" to "frequency") to { v -> v + 15 },
        ("fieldSurround" to "depth") to { v -> v * 75 + 200 },
    )

private val LEGACY_FLOAT_ARRAY_CONV: Map<Pair<String, String>, LegacyDoubleTransform> =
    mapOf(
        ("multibandCompressor" to "thresholds") to { v -> dbToRaw(v) },
        ("multibandCompressor" to "ratios") to { v -> -(v / 100.0) },
        ("multibandCompressor" to "gains") to { v -> dbToRaw(v) },
        ("multibandCompressor" to "knees") to { v -> dbToRaw(v) },
        ("multibandCompressor" to "kneeMultis") to { v -> v / 25.0 },
        ("multibandCompressor" to "attacks") to { v -> msToSeconds(v) },
        ("multibandCompressor" to "maxAttacks") to { v -> msToSeconds(v) },
        ("multibandCompressor" to "releases") to { v -> msToSeconds(v) },
        ("multibandCompressor" to "maxReleases") to { v -> msToSeconds(v) },
        ("multibandCompressor" to "crests") to { v -> msToSeconds(v) },
        ("multibandCompressor" to "adapts") to { v -> adaptToSeconds(v / 100.0) },
        ("dynamicEq" to "qs") to { v -> v / 100.0 },
        ("dynamicEq" to "gains") to { v -> v / 10.0 },
        ("dynamicEq" to "thresholds") to { v -> v / 10.0 },
    )

internal fun legacySchemaVersion(obj: JSONObject): Double {
    if (!obj.has("schemaVersion")) return 1.0
    return when (val raw = obj.opt("schemaVersion")) {
        is Boolean -> 1.0
        is Number -> raw.toDouble()
        is String -> raw.trim().toDoubleOrNull() ?: 1.0
        else -> 1.0
    }
}

internal fun legacyV1HasHeadphoneKeys(obj: JSONObject): Boolean = obj.keys().asSequence().any { it in LEGACY_V1_HEADPHONE_KEYS }

internal fun legacyV1HasSpeakerKeys(obj: JSONObject): Boolean = obj.keys().asSequence().any { it in LEGACY_V1_SPEAKER_KEYS }

internal fun legacyV1HasRecognizableKeys(obj: JSONObject): Boolean = obj.keys().asSequence().any { it in LEGACY_V1_RECOGNIZABLE_KEYS }

internal fun unsupportedV1Fields(obj: JSONObject): List<String> =
    obj
        .keys()
        .asSequence()
        .filter { it !in LEGACY_V1_SUPPORTED_TOP_KEYS }
        .distinct()
        .sorted()
        .toList()

internal fun isViperLegacyXml(content: String): Boolean = content.contains("name=\"36868\"")

internal data class LegacyXmlConversion(
    val json: JSONObject,
    val unsupportedFields: List<String>,
)

private fun collectUnsupportedXmlFields(ids: Collection<String>): List<String> =
    ids
        .filter { it == "36868" || it !in LEGACY_XML_SUPPORTED_IDS }
        .map { if (it == "36868") "masterEnabled" else it }
        .distinct()
        .sorted()

internal fun convertV1JsonTo21(
    root: JSONObject,
    namespace: PresetImportNamespace,
): JSONObject {
    val v1 = root.toFlatValueMap()
    val isSpk = namespace == PresetImportNamespace.Speaker
    return v2To21(v1ToV2(v1, isSpk))
}

internal fun convertLegacyXmlTo21(content: String): LegacyXmlConversion {
    val params = parseLegacyXmlParams(content)
    val unsupported = collectUnsupportedXmlFields(params.keys)
    return LegacyXmlConversion(
        json = v2To21(v1ToV2(xmlToV1(params), isSpk = false)),
        unsupportedFields = unsupported,
    )
}

private fun JSONObject.toFlatValueMap(): Map<String, Any?> {
    val result = LinkedHashMap<String, Any?>()
    val iterator = keys()
    while (iterator.hasNext()) {
        val key = iterator.next()
        val value = opt(key)
        result[key] = if (value === JSONObject.NULL) null else value
    }
    return result
}

private fun parseLegacyXmlParams(content: String): Map<String, String> {
    val repaired =
        content
            .replace("></string>amp;", "&amp;</string>")
            .replace(LEGACY_BARE_AMP, "&amp;")
    val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
    val document = builder.parse(InputSource(StringReader(repaired)))
    val result = LinkedHashMap<String, String>()
    val elements = document.getElementsByTagName("*")
    for (i in 0 until elements.length) {
        val element = elements.item(i) as? Element ?: continue
        if (!element.hasAttribute("name")) continue
        val name = element.getAttribute("name")
        when (element.tagName) {
            "int", "boolean" -> {
                result[name] = if (element.hasAttribute("value")) element.getAttribute("value") else ""
            }

            "string" -> {
                result[name] = element.textContent ?: ""
            }
        }
    }
    return result
}

private fun normalizeXmlParams(xv: MutableMap<String, String>) {
    fun adopt(
        old: String,
        new: String,
    ) {
        if (old in xv && new !in xv) {
            xv[new] = xv.getValue(old)
        }
    }

    fun adoptRoom(
        old: String,
        new: String,
    ) {
        val raw = xv[new] ?: xv[old] ?: return
        val n = toInt(raw) ?: return
        xv[new] = (if (n > 10) Math.floorDiv(n, 10) else n).toString()
    }

    for (j in 0..16) {
        adopt((65627 + j).toString(), (65610 + j).toString())
    }
    adopt("65595", "65551")
    adopt("65596", "65552")
    adopt("65589", "65538")
    adopt("65591;65592;65593", "65540;65541;65542")
    adopt("65594", "65543")
    adopt("65597", "65559")
    adopt("65600", "65562")
    adopt("65601", "65563")
    adopt("65602", "65564")
    adoptRoom("65598", "65560")
    adoptRoom("65599", "65561")

    fun rescale(
        key: String,
        cap: Int,
        transform: (Int) -> Int,
    ) {
        val n = toInt(xv[key]) ?: return
        if (n > cap) {
            xv[key] = transform(n).toString()
        }
    }

    rescale("65554;65556", 8) { Math.floorDiv(it - 120, 10) }
    rescale("65555", 10) { Math.floorDiv(it - 120, 10) }
    rescale("65558", 19) { Math.floorDiv(it, 100) - 1 }
    rescale("65573", 100) { Math.floorDiv(it - 100, 20) }
    rescale("65576", 135) { it - 15 }
    rescale("65577", 11) { Math.floorDiv(it - 50, 50) }
    rescale("65580", 9) { Math.floorDiv(it, 50) }
}

private fun xmlToV1(rawParams: Map<String, String>): Map<String, Any?> {
    val xv = rawParams.toMutableMap()
    normalizeXmlParams(xv)
    val v1 = LinkedHashMap<String, Any?>()

    fun setKey(
        jsonKey: String,
        value: Any?,
    ) {
        if (jsonKey in LEGACY_PREFS) {
            v1[jsonKey] = value
        }
    }

    for ((xid, key) in LEGACY_XML_BOOL_IDS) {
        if (xid in xv) {
            setKey(key, xv.getValue(xid).pythonStrip() == "true")
        }
    }
    for ((xid, key) in LEGACY_XML_INT_IDS) {
        val n = toInt(xv[xid])
        if (n != null) {
            setKey(key, n)
        }
    }
    for ((xid, key) in LEGACY_XML_STRING_IDS) {
        if (xid in xv) {
            setKey(key, xv.getValue(xid))
        }
    }
    for ((xid, key) in LEGACY_XML_MODE_IDS) {
        val n = toInt(xv[xid])
        if (n != null) {
            setKey(key, n)
        }
    }

    toInt(xv["65577"])?.let { n ->
        setKey("bassGain", (n * 50 + 50).coerceIn(50, 1000))
    }
    toInt(xv["65580"])?.let { n ->
        setKey("clarityGain", (n * 50).coerceIn(0, 450))
    }
    toInt(xv["65549;65550"])?.let { n ->
        setKey("vseStrength", (2200 + n * 600).coerceIn(2200, 8200))
    }

    val ds = xv["65570;65571;65572"].orEmpty()
    if (ds.isNotEmpty()) {
        val parts = ds.split(";")
        if (parts.size >= 6) {
            val keys =
                listOf(
                    "dsXLow",
                    "dsXHigh",
                    "dsYLow",
                    "dsYHigh",
                    "dsSideGainLow",
                    "dsSideGainHigh",
                )
            for (idx in keys.indices) {
                val pv = toInt(parts[idx])
                if (pv != null) {
                    setKey(keys[idx], pv)
                }
            }
            setKey("dynamicSystemDevice", 0)
        }
    }

    setKey("eqBandCount", 10)
    return v1
}

private fun String.pythonStrip(): String = trim { it.isWhitespace() }

private fun toInt(raw: String?): Int? {
    if (raw == null) return null
    val trimmed = raw.pythonStrip()
    trimmed.toIntOrNull()?.let { return it }
    val double = trimmed.toDoubleOrNull() ?: return null
    if (!double.isFinite()) return null
    return double.toInt()
}

private fun toInt(value: Any?): Int? {
    if (value == null || value is Boolean) return null
    return toInt(pythonString(value))
}

private fun pythonString(value: Any?): String =
    when (value) {
        null -> "None"
        is Boolean -> if (value) "True" else "False"
        is String -> value
        else -> value.toString()
    }

private fun pythonTruthy(value: Any?): Boolean =
    when (value) {
        null -> false
        is Boolean -> value
        is String -> value.isNotEmpty()
        is Number -> value.toDouble() != 0.0
        is JSONArray -> value.length() > 0
        is JSONObject -> value.length() > 0
        else -> true
    }

private fun coerceScalar(
    type: LegacyPrefType,
    raw: Any?,
    default: Any?,
    min: Number?,
    max: Number?,
): Any? =
    when (type) {
        LegacyPrefType.Bool -> {
            when (raw) {
                is Boolean -> raw
                is String -> raw.pythonStrip().lowercase() == "true"
                else -> pythonTruthy(raw)
            }
        }

        LegacyPrefType.Int -> {
            val n = toInt(raw)
            val value = n ?: (default as Int)
            if (min != null && max != null) {
                value.coerceIn(min.toDouble().toInt(), max.toDouble().toInt())
            } else {
                value
            }
        }

        LegacyPrefType.String -> {
            if (raw is String) raw else pythonString(raw)
        }

        LegacyPrefType.NullableLong -> {
            val n = toInt(raw)
            if (n != null && n >= 0) n.toLong() else null
        }
    }

private fun parseV1Array(
    raw: String,
    kind: LegacyArrayKind,
    min: Number?,
    max: Number?,
): JSONArray {
    val out = JSONArray()
    if (raw.isEmpty()) return out
    for (token in raw.split(";")) {
        if (token.isEmpty()) continue
        when (kind) {
            LegacyArrayKind.Int -> {
                var value = toInt(token) ?: 0
                if (min != null && max != null) {
                    value = value.coerceIn(min.toDouble().toInt(), max.toDouble().toInt())
                }
                out.put(value)
            }

            LegacyArrayKind.Bool01 -> {
                out.put(token == "1" || token == "true")
            }

            LegacyArrayKind.Double -> {
                var value = token.pythonStrip().toDoubleOrNull() ?: 0.0
                if (min != null && max != null) {
                    value = value.coerceIn(min.toDouble(), max.toDouble())
                }
                out.put(value)
            }
        }
    }
    return out
}

private fun JSONObject.putJson(
    key: String,
    value: Any?,
) {
    put(key, value ?: JSONObject.NULL)
}

private fun v1ToV2(
    v1: Map<String, Any?>,
    isSpk: Boolean,
): JSONObject {
    val out = JSONObject()
    out.put("schemaVersion", 2)
    for ((groupName, fields) in LEGACY_GROUP_ORDER) {
        val groupObj = JSONObject()
        for (field in fields) {
            val v1Key = LEGACY_SLOT_TO_KEY[groupName to field] ?: continue
            val info = LEGACY_PREFS.getValue(v1Key)
            val srcKey = if (isSpk) info.spkKey else v1Key
            val raw = if (v1.containsKey(srcKey)) v1[srcKey] else info.default
            if (info.arrayKind != null) {
                val rawString = raw as? String ?: info.default as? String ?: ""
                groupObj.putJson(field, parseV1Array(rawString, info.arrayKind, info.min, info.max))
            } else {
                groupObj.putJson(
                    field,
                    coerceScalar(info.type, raw, info.default, info.min, info.max),
                )
            }
        }
        if (groupObj.length() > 0) {
            out.put(groupName, groupObj)
        }
    }
    return out
}

private fun v2To21(v2: JSONObject): JSONObject {
    val result = JSONObject()
    result.put("schemaVersion", 2.1)
    if (v2.has("name")) {
        result.putJson("name", v2.opt("name"))
    }
    val keys = v2.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (key == "schemaVersion" || key == "name") continue
        val value = v2.opt(key)
        if (value !is JSONObject) {
            result.putJson(key, value)
            continue
        }
        val groupObj = JSONObject()
        val fields = value.keys()
        while (fields.hasNext()) {
            val field = fields.next()
            val fieldValue = value.opt(field)
            val slot = key to field
            val floatConv = LEGACY_FLOAT_SCALAR_CONV[slot]
            val intConv = LEGACY_INT_SCALAR_CONV[slot]
            val arrayConv = LEGACY_FLOAT_ARRAY_CONV[slot]
            when {
                floatConv != null && fieldValue is Number -> {
                    groupObj.put(field, floatConv(fieldValue.toDouble()))
                }

                intConv != null && fieldValue is Number && fieldValue !is Double && fieldValue !is Float -> {
                    groupObj.put(field, intConv(fieldValue.toInt()))
                }

                arrayConv != null && fieldValue is JSONArray -> {
                    val converted = JSONArray()
                    for (i in 0 until fieldValue.length()) {
                        val element = fieldValue.opt(i)
                        if (element is Number) {
                            converted.put(arrayConv(element.toDouble()))
                        } else {
                            converted.putJsonValue(element)
                        }
                    }
                    groupObj.put(field, converted)
                }

                else -> {
                    groupObj.putJson(field, fieldValue)
                }
            }
        }
        result.put(key, groupObj)
    }
    return result
}

private fun JSONArray.putJsonValue(value: Any?) {
    put(if (value === JSONObject.NULL) JSONObject.NULL else value)
}
