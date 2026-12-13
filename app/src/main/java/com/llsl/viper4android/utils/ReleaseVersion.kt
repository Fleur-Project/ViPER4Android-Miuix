package com.llsl.viper4android.utils

internal object ReleaseVersion {
    private val RC_PATTERN = Regex("(?i)rc[.\\-_]?(\\d+)")
    private val LEADING_VERSION_PATTERN = Regex("^[vV]?\\d+")

    data class ParsedVersion(
        val numbers: List<Int>,
        val rc: Int?,
    )

    fun isParseable(v: String): Boolean = LEADING_VERSION_PATTERN.containsMatchIn(v.trim())

    fun parse(v: String): ParsedVersion {
        val cleaned = v.trim().removePrefix("v").removePrefix("V")
        val numbers =
            cleaned
                .substringBefore('-')
                .split(".")
                .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val suffix = cleaned.substringAfter('-', missingDelimiterValue = "")
        val rc =
            if (suffix.isEmpty()) {
                null
            } else {
                RC_PATTERN
                    .find(suffix)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull()
                    ?: 0
            }
        return ParsedVersion(numbers, rc)
    }

    fun compare(
        a: String,
        b: String,
    ): Int = compareParsed(parse(a), parse(b))

    fun compareParsed(
        a: ParsedVersion,
        b: ParsedVersion,
    ): Int {
        val size = maxOf(a.numbers.size, b.numbers.size)
        for (i in 0 until size) {
            val diff = a.numbers.getOrElse(i) { 0 } - b.numbers.getOrElse(i) { 0 }
            if (diff != 0) return diff
        }
        // A stable release outranks RCs of the same version.
        return when {
            a.rc == null && b.rc == null -> 0
            a.rc == null -> 1
            b.rc == null -> -1
            else -> a.rc.compareTo(b.rc)
        }
    }

    fun isNewer(
        current: String,
        latest: String,
    ): Boolean {
        if (!isParseable(current) || !isParseable(latest)) return false
        return compare(current, latest) < 0
    }
}
