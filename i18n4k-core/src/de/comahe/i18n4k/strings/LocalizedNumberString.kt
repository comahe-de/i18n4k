@file:Suppress("unused")

package de.comahe.i18n4k.strings

import de.comahe.i18n4k.Locale
import de.comahe.i18n4k.country
import de.comahe.i18n4k.i18n4k
import de.comahe.i18n4k.language
import de.comahe.i18n4k.script
import de.comahe.i18n4k.variant
import kotlin.jvm.JvmOverloads
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToLong

/** Provies locale specific formatting of numbers. e.g. "12.345,67" */
@Suppress("MemberVisibilityCanBePrivate")
data class LocalizedStringNumber @JvmOverloads constructor(
    /** the number to be formatted */
    var number: Number,
    /**
     * The position to which the rounding is to be made.
     *
     * Positive for after the decimal point, negative for before the decimal point, 0 for without decimal places.
     * [Int.MAX_VALUE] for adaptive precision (show all float digits that are not 0)
     */
    val precision: Int = Int.MAX_VALUE,

    /** Add zeros after the fraction sign until digits count of [precision] is reached.
     *  Only if [precision] is greater than 0 and not [Int.MAX_VALUE] */
    val tailingFractionZeros: Boolean = false

) : AbstractLocalizedString() {

    override fun toString() =
        toString(null)

    override fun toString(locale: Locale?) =
        formatNumber(number, precision, tailingFractionZeros, locale ?: i18n4k.locale).toString()


    companion object {

        /** Largest integer that can be represented exactly by a [Double] (2^53). */
        private const val MAX_EXACT_INTEGER = 9007199254740992.0

        /** Numbers in this range are formatted without exponent notation. */
        private const val MIN_DECIMAL_VALUE = 1e-6
        private const val MAX_DECIMAL_VALUE = 1e16
        private const val MIN_EXPONENT = -6
        private const val MAX_EXPONENT = 16
        private const val MAX_DECIMAL_INTEGER = 10_000_000_000_000_000L

        /** Frequently used powers of ten; larger exponents fall back to [kotlin.math.pow]. */
        private val POWERS_OF_TEN = DoubleArray(19) { 10.0.pow(it) }

        /** the default number formatting (English style) */
        private val defaultNumberFormattingInfo =
            NumberFormattingInfoData.perLocaleId.getValue("en")

        /** [NumberFormattingInfo] per locale ID */
        val numberFormattingInfoPerLocaleId =
            NumberFormattingInfoData.perLocaleId.toMutableMap()

        /**
         * Formats a number using the given parameters
         *
         * @param
         *      Number to be formatted
         * @param precision
         *      see [LocalizedStringNumber.precision]
         * @param tailingFractionZeros
         *      see [LocalizedStringNumber.tailingFractionZeros]
         * @param locale
         *      Locale to be used.
         */
        fun formatNumber(
            number: Number,
            precision: Int,
            tailingFractionZeros: Boolean,
            locale: Locale
        ): CharSequence {

            val f = getNumberFormattingInfo(locale)

            if (number is Double) {
                if (number.isNaN())
                    return f.nan
                if (number.isInfinite())
                    return if (number < 0) f.minusSign + f.infinity else f.infinity
            }
            if (number is Float) {
                if (number.isNaN())
                    return f.nan
                if (number.isInfinite())
                    return if (number < 0) f.minusSign + f.infinity else f.infinity
            }

            val b: StringBuilder = when (precision) {
                Int.MAX_VALUE -> doubleToString(number.toDouble())
                else -> roundToString(number.toDouble(), precision)
            }
            if (!tailingFractionZeros)
                removeTailingZeros(b)


            var fractionSignIndex = b.indexOf(".")
            var exponentialSignIndex = max(b.indexOf("e"), b.indexOf("E"))
            val startsWithPlusOrMinus = b[0] == '+' || b[0] == '-'

            if (!startsWithPlusOrMinus
                && exponentialSignIndex < 0
                && fractionSignIndex < 0
                && (f.groupIntegerSizes.isEmpty() || b.length <= f.groupIntegerSizes[0])
            )
                return localizeDigits(b, f)

            if (exponentialSignIndex >= 0) {
                b.setRange(exponentialSignIndex, exponentialSignIndex + 1, f.exponential)
                val exponentSignIndex = exponentialSignIndex + f.exponential.length
                if (exponentSignIndex < b.length) {
                    if (b[exponentSignIndex] == '+' && f.plusSign != "+")
                        b.setRange(exponentSignIndex, exponentSignIndex + 1, f.plusSign)
                    else if (b[exponentSignIndex] == '-' && f.minusSign != "-")
                        b.setRange(exponentSignIndex, exponentSignIndex + 1, f.minusSign)
                }
            }


            if (fractionSignIndex >= 0) {
                b.setRange(fractionSignIndex, fractionSignIndex + 1, f.fractionSign)
                if (exponentialSignIndex >= 0)
                    exponentialSignIndex += f.fractionSign.length - 1
                if (f.groupFractionSizes.isNotEmpty()) {
                    var fractionEnd = if (exponentialSignIndex >= 0) exponentialSignIndex else b.length
                    var left = fractionSignIndex + f.fractionSign.length
                    var groupIndex = 0
                    while (true) {
                        val size = f.groupFractionSizes[minOf(groupIndex, f.groupFractionSizes.lastIndex)]
                        val insertAt = left + size
                        if (insertAt >= fractionEnd)
                            break
                        b.insert(insertAt, f.groupingSign)
                        left = insertAt + f.groupingSign.length
                        fractionEnd += f.groupingSign.length
                        groupIndex++
                    }
                }
            } else
                fractionSignIndex = if (exponentialSignIndex >= 0) exponentialSignIndex else b.length

            if (f.groupIntegerSizes.isNotEmpty()) {
                val signPrefixLength = if (startsWithPlusOrMinus) 1 else 0
                var right = fractionSignIndex
                var groupIndex = 0
                while (true) {
                    val size = f.groupIntegerSizes[minOf(groupIndex, f.groupIntegerSizes.lastIndex)]
                    val insertAt = right - size
                    if (insertAt - signPrefixLength < f.minimumGroupingDigits)
                        break
                    b.insert(insertAt, f.groupingSign)
                    right = insertAt
                    groupIndex++
                }
            }
            if (startsWithPlusOrMinus) {
                if (b.startsWith("+") && f.plusSign != "+")
                    b.setRange(0, 1, f.plusSign)
                else if (b.startsWith("-") && f.minusSign != "-")
                    b.setRange(0, 1, f.minusSign)
            }
            return localizeDigits(b, f)

        }

        /** Look up the [NumberFormattingInfo] to be used for the given locale */
        fun getNumberFormattingInfo(locale: Locale?): NumberFormattingInfo {
            if (locale == null)
                return defaultNumberFormattingInfo
            for (key in numberFormattingInfoKeys(locale)) {
                val f = numberFormattingInfoPerLocaleId[key]
                if (f != null)
                    return f
            }
            return defaultNumberFormattingInfo
        }

        /** Candidate keys for [getNumberFormattingInfo], most specific first */
        private fun numberFormattingInfoKeys(locale: Locale): List<String> {
            val language = locale.language
            val script = locale.script
            val country = locale.country
            val variant = locale.variant
            val result = ArrayList<String>(8)
            if (script.isNotEmpty() && country.isNotEmpty() && variant.isNotEmpty())
                result.add("$language-$script-$country-$variant")
            if (script.isNotEmpty() && country.isNotEmpty())
                result.add("$language-$script-$country")
            if (script.isNotEmpty() && variant.isNotEmpty())
                result.add("$language-$script-$variant")
            if (script.isNotEmpty())
                result.add("$language-$script")
            if (country.isNotEmpty() && variant.isNotEmpty())
                result.add("$language-$country-$variant")
            if (country.isNotEmpty())
                result.add("$language-$country")
            if (variant.isNotEmpty())
                result.add("$language-$variant")
            result.add(language)
            return result
        }

        /** Replaces ASCII digits with the digits of the locale */
        private fun localizeDigits(text: StringBuilder, f: NumberFormattingInfo): String {
            if (f.digits == "0123456789")
                return text.toString()
            val digitStrings = f.digitStrings
            val result = StringBuilder(text.length)
            for (c in text) {
                if (c in '0'..'9')
                    result.append(digitStrings[c - '0'])
                else
                    result.append(c)
            }
            return result.toString()
        }

        /**
         * Rounds to the given precession
         *
         * @param number
         *      Number to be formatted
         * @param precision The position to which the rounding is to be made. Positive for after the decimal point,
         *        negative for before the decimal point, 0 for without decimal places .
         * @return the rounded number as string
         */
        private fun roundToString(number: Double, precision: Int): StringBuilder {

            val negativ = number < 0.0
            val absNumber = abs(number)

            if (precision == 0) {
                if (absNumber > Long.MAX_VALUE.toDouble())
                    return normalizedFallback(absNumber, negativ)
                return appendFixedPoint(absNumber.roundToLong(), 0, negativ)
            }

            if (precision > 0) {
                // Multiplying by a positive power of ten is more accurate than dividing by its
                // reciprocal (the latter is not exactly representable). Kotlin/Native otherwise
                // rounds e.g. 1_234_567.123456789 with precision 9 down to ...788 instead of ...789.
                val scale = powerOfTen(precision)
                val modifiedNumber = absNumber * scale
                if (modifiedNumber > Long.MAX_VALUE.toDouble())
                    return normalizedFallback(absNumber, negativ)
                return appendFixedPoint(modifiedNumber.roundToLong(), precision, negativ)
            }

            val scale = powerOfTen(-precision)
            val roundedValue = round(absNumber / scale) * scale
            if (roundedValue == 0.0)
                return StringBuilder("0")
            if (roundedValue <= MAX_EXACT_INTEGER)
                return appendCanonicalInteger(roundedValue.toLong(), negativ)
            return normalizedFallback(roundedValue, negativ)
        }

        /**
         * Appends a rounded, non-negative integer with [precision] decimal places.
         *
         * The common path avoids creating and then modifying intermediate strings.
         */
        private fun appendFixedPoint(
            value: Long,
            precision: Int,
            negative: Boolean
        ): StringBuilder {
            if (value == 0L) {
                val text = StringBuilder(1 + precision + if (precision > 0) 1 else 0)
                text.append('0')
                if (precision > 0) {
                    text.append('.')
                    repeat(precision) { text.append('0') }
                }
                return text
            }

            val digits = value.toString()
            val text = StringBuilder(digits.length + precision + 2)
            if (negative)
                text.append('-')
            when {
                precision == 0 -> text.append(digits)
                digits.length <= precision -> {
                    text.append("0.")
                    repeat(precision - digits.length) { text.append('0') }
                    text.append(digits)
                }

                else -> {
                    val splitIndex = digits.length - precision
                    text.append(digits, 0, splitIndex)
                    text.append('.')
                    text.append(digits, splitIndex, digits.length)
                }
            }
            return text
        }

        /**
         * Appends an exactly represented, non-negative integer in the JVM notation.
         *
         * Used for negative precisions, where the old implementation normalised
         * `Double.toString()`. Values up to 1e16 are decimal, larger values use exponent notation.
         */
        private fun appendCanonicalInteger(value: Long, negative: Boolean): StringBuilder {
            val digits = value.toString()
            if (value <= MAX_DECIMAL_INTEGER) {
                val text = StringBuilder(digits.length + 1)
                if (negative)
                    text.append('-')
                text.append(digits)
                return text
            }

            var significantEnd = digits.length
            while (significantEnd > 1 && digits[significantEnd - 1] == '0')
                significantEnd--

            val text = StringBuilder(significantEnd + 4)
            if (negative)
                text.append('-')
            text.append(digits[0])
            if (significantEnd > 1) {
                text.append('.')
                text.append(digits, 1, significantEnd)
            }
            text.append('e').append(digits.length - 1)
            return text
        }

        /** Rare fallback for values that cannot be represented as a rounded [Long]. */
        private fun normalizedFallback(value: Double, negative: Boolean): StringBuilder {
            val text = StringBuilder(
                normalizeDoubleString(
                    value.toString(),
                    forceExponent = value !in MIN_DECIMAL_VALUE..MAX_DECIMAL_VALUE
                )
            )
            if (negative)
                text.insert(0, '-')
            return text
        }

        private fun powerOfTen(exponent: Int): Double =
            if (exponent in POWERS_OF_TEN.indices)
                POWERS_OF_TEN[exponent]
            else
                10.0.pow(exponent.toDouble())

        /**
         * Transforms the platform specific [Double.toString] representation into a common notation.
         *
         * The platforms do not agree on when to use exponent notation: JavaScript uses decimal
         * notation for values from 1e-6 up to (but excluding) 1e21, while the JVM switches to
         * exponent notation below 1e-3 and from 1e7 on. The number formatting below relies on a
         * common notation, so normalize it first; otherwise the same value would be formatted
         * differently on the web targets.
         */
        private fun normalizeDoubleString(value: String, forceExponent: Boolean = false): String {
            val negative = value.startsWith("-")
            val unsigned = if (negative) value.substring(1) else value

            val exponentSignIndex = max(unsigned.indexOf('e'), unsigned.indexOf('E'))
            val mantissa =
                if (exponentSignIndex >= 0) unsigned.substring(0, exponentSignIndex) else unsigned
            val exponent =
                if (exponentSignIndex >= 0) unsigned.substring(exponentSignIndex + 1).toInt() else 0
            val fractionSignIndex = mantissa.indexOf('.')
            val decimalPoint =
                if (fractionSignIndex >= 0) fractionSignIndex else mantissa.length
            val digits = mantissa.replace(".", "")
            val firstNonZero = digits.indexOfFirst { it != '0' }
            val sign = if (negative) "-" else ""
            if (firstNonZero < 0)
                return sign + "0.0"

            var significantDigits = digits.substring(firstNonZero)
            val decimalExponent = decimalPoint + exponent - firstNonZero - 1
            val result = StringBuilder()
            result.append(sign)

            if (!forceExponent && decimalExponent in MIN_EXPONENT..MAX_EXPONENT) {
                if (decimalExponent >= 0) {
                    val integerDigits = decimalExponent + 1
                    if (significantDigits.length <= integerDigits) {
                        result.append(significantDigits)
                        repeat(integerDigits - significantDigits.length) { result.append('0') }
                        result.append(".0")
                    } else {
                        result.append(significantDigits.substring(0, integerDigits))
                        result.append('.')
                        result.append(significantDigits.substring(integerDigits))
                    }
                } else {
                    result.append("0.")
                    repeat(-decimalExponent - 1) { result.append('0') }
                    result.append(significantDigits)
                }
            } else {
                while (significantDigits.length > 1 && significantDigits.endsWith('0'))
                    significantDigits = significantDigits.substring(0, significantDigits.length - 1)
                result.append(significantDigits[0])
                result.append('.')
                if (significantDigits.length > 1)
                    result.append(significantDigits.substring(1))
                else
                    result.append('0')
                result.append('e').append(decimalExponent)
            }
            return result.toString()
        }

        /** Transforms double to string. Avoids e.g. 12.345678900000001 for 12.3456789 by rounding the last two digits */
        private fun doubleToString(number: Double): StringBuilder {
            val absNumber = abs(number)
            val inDecimalRange = absNumber in MIN_DECIMAL_VALUE..MAX_DECIMAL_VALUE

            // In the decimal range the JVM and the web targets use the same notation for
            // non-exponent strings. Everything else is normalised to get the same result on
            // every platform.
            var text = StringBuilder(number.toString())
            if (!inDecimalRange || text.indexOf('e') >= 0 || text.indexOf('E') >= 0)
                text = StringBuilder(
                    normalizeDoubleString(
                        text.toString(),
                        forceExponent = !inDecimalRange
                    )
                )

            normalizeNumber(text)
            val exponentSignIndex = max(text.indexOf("e"), text.indexOf("E"))
            if (!inDecimalRange && exponentSignIndex >= 0)
                return text

            val fractionSignIndex = text.indexOf(".")
            if (fractionSignIndex < 0)
                return text

            var numberLength = text.length
            if (number < 0)
                numberLength--
            if (absNumber < 1)
                numberLength--

            if (numberLength > 16)
                text = roundToString(number, max(0, text.length - fractionSignIndex - 3))
            removeTailingZeros(text)
            return text
        }

        /** removes the tailing zeros after the fraction sign. */
        private fun removeTailingZeros(text: StringBuilder) {
            val fractionSignIndex = text.indexOf(".")
            if (fractionSignIndex < 0)
                return

            // The fraction ends before the exponent, the exponent must be preserved
            val exponentialSignIndex = max(text.indexOf("e"), text.indexOf("E"))
            val fractionEnd = if (exponentialSignIndex >= 0) exponentialSignIndex else text.length
            if (fractionSignIndex >= fractionEnd)
                return

            var newFractionEnd = fractionEnd
            while (newFractionEnd > fractionSignIndex + 1 && text[newFractionEnd - 1] == '0')
                newFractionEnd--
            if (newFractionEnd == fractionSignIndex + 1)
                newFractionEnd = fractionSignIndex // remove the fraction sign as well
            if (newFractionEnd < fractionEnd)
                text.setRange(newFractionEnd, fractionEnd, "")
        }

        /** lower case and not "+"-signs */
        private fun normalizeNumber(text: StringBuilder) {
            for (i in text.indices) {
                if (!text[i].isDigit())
                    text[i] = text[i].lowercaseChar()
            }
            while (true) {
                val plusSign = text.indexOf("+")
                if (plusSign < 0)
                    break
                text.deleteAt(plusSign)
            }
        }

        /**
         * Creates a [LocalizedString] that contains a text with a length
         *
         * @param meters the length in m
         */
        fun getFormattedLength(meters: Double): LocalizedString {
            return getFormattedLength(meters, meters, Int.MAX_VALUE, true)
        }

        /**
         * Creates a [LocalizedString] that contains a text with a length
         *
         * @param meters
         *      the length in m
         * @param unitValue
         *      factor that determines the technical postfix (1=m, 1000=km, 0.001=mm, ...).
         *      For automatic selection, pass the same value as for `meters`.
         * @param precision
         *     see  [LocalizedStringNumber.precision]
         * @param tailingFractionZeros
         *     see [LocalizedStringNumber.tailingFractionZeros]
         */
        fun getFormattedLength(
            meters: Double, unitValue: Double,
            precision: Int,
            tailingFractionZeros: Boolean,
        ): LocalizedString {
            @Suppress("NAME_SHADOWING") var meters = meters
            @Suppress("NAME_SHADOWING") var unitValue = unitValue

            getSpecialDoubleValuesLocalizedString(meters)?.let { return it }

            unitValue = abs(unitValue)
            var unit = "m"
            if (unitValue < 1) {
                meters *= 1000.0
                unit = "mm"
            } else if (unitValue >= 1000) {
                meters *= 0.001
                unit = "km"
            }
            return ParameterisedLocalizedString(
                "{0} {1}",
                listOf(LocalizedStringNumber(meters, precision, tailingFractionZeros), unit)
            )
        }

        /**
         * Creates a [LocalizedString] that contains a text with a weight
         *
         * @param grams
         *      the weight in g
         */
        fun getFormattedWeight(grams: Double): LocalizedString {
            return getFormattedWeight(grams, grams, Int.MAX_VALUE, true)
        }

        /**
         * Creates a [LocalizedString] that contains a text with a weight
         *
         * @param grams
         *      the weight in g
         * @param unitValue
         *      factor that determines the technical postfix (1=g, 1000=kg, 0.001=mg, ...).
         *      For automatic selection, pass the same value as for `grams`.
         * @param precision
         *     see  [LocalizedStringNumber.precision]
         * @param tailingFractionZeros
         *     see [LocalizedStringNumber.tailingFractionZeros]
         */
        fun getFormattedWeight(
            grams: Double, unitValue: Double,
            precision: Int,
            tailingFractionZeros: Boolean,
        ): LocalizedString {
            @Suppress("NAME_SHADOWING") var grams = grams
            @Suppress("NAME_SHADOWING") var unitValue = unitValue

            getSpecialDoubleValuesLocalizedString(grams)?.let { return it }

            unitValue = abs(unitValue)
            var unit = "g"
            when {
                unitValue < 1 -> {
                    grams *= 1_000.0
                    unit = "mg"
                }
                unitValue >= 1000_000 -> {
                    grams *= 0.000_001
                    unit = "t"
                }
                unitValue >= 1000 -> {
                    grams *= 0.001
                    unit = "kg"
                }

            }
            return ParameterisedLocalizedString(
                "{0} {1}",
                listOf(LocalizedStringNumber(grams, precision, tailingFractionZeros), unit)
            )
        }

        /**
         * Creates a [LocalizedString] that contains a text with an area
         *
         * @param squareMeters
         *      the area in m²
         */
        fun getFormattedArea(squareMeters: Double): LocalizedString {
            return getFormattedArea(squareMeters, squareMeters, Int.MAX_VALUE, true)
        }

        /**
         *  Creates a [LocalizedString] that contains a text with an area
         *
         * @param squareMeters
         *      the area in m²
         * @param unitValue
         *      factor that determines the technical postfix (1=m², 1000000=km², 0.000001=mm², ...).
         *      For automatic selection, pass the same value as for `squareMeters`.
         * @param precision
         *     see  [LocalizedStringNumber.precision]
         * @param tailingFractionZeros
         *     see [LocalizedStringNumber.tailingFractionZeros]
         */
        fun getFormattedArea(
            squareMeters: Double, unitValue: Double,
            precision: Int,
            tailingFractionZeros: Boolean,
        ): LocalizedString {
            @Suppress("NAME_SHADOWING") var squareMeters = squareMeters
            @Suppress("NAME_SHADOWING") var unitValue = unitValue

            getSpecialDoubleValuesLocalizedString(squareMeters)?.let { return it }

            unitValue = abs(unitValue)
            var unit = "m²"
            if (unitValue < .001) {
                squareMeters *= 1000000.0
                unit = "mm²"
            }
            if (unitValue >= 100000) {
                squareMeters /= 1000000.0
                unit = "km²"
            }
            return ParameterisedLocalizedString(
                "{0} {1}",
                listOf(LocalizedStringNumber(squareMeters, precision, tailingFractionZeros), unit)
            )
        }


        /**
         * Creates a [LocalizedString] that contains a text with a time span
         *
         * @param durationInSeconds
         */
        fun getFormattedTimeSpan(durationInSeconds: Double): LocalizedString {
            @Suppress("NAME_SHADOWING") var durationInSeconds = durationInSeconds

            getSpecialDoubleValuesLocalizedString(durationInSeconds)?.let { return it }

            var sign = ""
            if (durationInSeconds < 0.0) {
                sign = "-"
                durationInSeconds = -durationInSeconds
            }
            if (durationInSeconds > Int.MAX_VALUE) return SimpleLocalizedString('!')
            if (durationInSeconds < 1.0) {
                return SimpleLocalizedString("$sign$durationInSeconds s")
            }
            if (durationInSeconds < 60.0) {
                val seconds = LocalizedStringNumber(durationInSeconds, 1)
                return ParameterisedLocalizedString("$sign{0} s", listOf(seconds))
            }
            val secondsTotal = round(durationInSeconds).toInt()
            val seconds = secondsTotal % 60
            val minutes = secondsTotal / 60 % 60
            val hours = secondsTotal / 60 / 60 % 24
            val days = secondsTotal / 60 / 60 / 24
            val sb = StringBuilder()
            sb.append(sign)
            if (days > 0) sb.append(days).append("d ")
            if (hours > 0) {
                sb.append(hours)
                if (minutes > 0 || seconds > 0) {
                    sb.append(":")
                    if (minutes < 10)
                        sb.append("0")
                    sb.append(minutes)
                }
                if (seconds > 0) {
                    sb.append(":")
                    if (seconds < 10)
                        sb.append("0")
                    sb.append(seconds)
                }
                sb.append(" h")
            } else if (minutes > 0) {
                sb.append(minutes)
                if (seconds > 0) {
                    sb.append(":")
                    if (seconds < 10)
                        sb.append("0")
                    sb.append(seconds)
                }
                sb.append(" min")
            } else if (seconds > 0) {
                sb.append(seconds).append(" s")
            }
            return SimpleLocalizedString(sb.toString())
        }

        private fun getSpecialDoubleValuesLocalizedString(v: Double): LocalizedString? {
            if (v.isNaN() || v.isInfinite())
                return LocalizedStringNumber(v)
            return null
        }
    }

    /** Hold information to format a number */
    class NumberFormattingInfo(
        /** Sign to separate integer part from the fraction part of the number */
        val fractionSign: String = ".",
        /** Sign to separate large sequences of digits, e.g 123.456.790,12 */
        val groupingSign: String = ",",
        /** Sign to indicate positive numbers  */
        val plusSign: String = "+",
        /** Sign to indicate negative numbers  */
        val minusSign: String = "-",
        /** Sign used to separate the power of 10 from the base  */
        val exponential: String = "E",
        /** Sign for infinity */
        val infinity: String = "\u221e",
        /** Sign for not-a-number */
        val nan: String = "NaN",
        /** Sizes of groups of the integer part, from right to left. Empty for no grouping */
        val groupIntegerSizes: List<Int> = listOf(3),
        /** Sizes of groups of the fraction part, from the fraction sign to the right. Empty for no grouping */
        val groupFractionSizes: List<Int> = emptyList(),
        /** Minimum number of digits in the leading integer group before a grouping sign is inserted */
        val minimumGroupingDigits: Int = 1,
        /** Digits for 0-9. Must contain exactly 10 Unicode code points */
        val digits: String = "0123456789",
    ) {
        /** The [digits] split into single code points */
        internal val digitStrings: List<String> = splitDigitStrings(digits)

        init {
            require(groupIntegerSizes.all { it > 0 }) {
                "groupIntegerSizes must only contain positive values: $groupIntegerSizes"
            }
            require(groupFractionSizes.all { it > 0 }) {
                "groupFractionSizes must only contain positive values: $groupFractionSizes"
            }
            require(minimumGroupingDigits >= 1) {
                "minimumGroupingDigits must be at least 1: $minimumGroupingDigits"
            }
            require(digitStrings.size == 10) {
                "digits must contain exactly 10 code points: $digits"
            }
        }
    }
}

private fun splitDigitStrings(digits: String): List<String> {
    val result = ArrayList<String>(10)
    var index = 0
    while (index < digits.length) {
        val char = digits[index]
        if (char.isHighSurrogate()
            && index + 1 < digits.length
            && digits[index + 1].isLowSurrogate()
        ) {
            result.add(digits.substring(index, index + 2))
            index += 2
        } else {
            result.add(char.toString())
            index++
        }
    }
    return result
}

/**
 * Replacement for Char.isDigit() (not available on all platforms)
 *
 * https://kotlinlang.org/api/latest/jvm/stdlib/kotlin.text/is-digit.html
 */
internal fun Char.isDigit(): Boolean {
    return when (this) {
        '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> true
        else -> false
    }
}