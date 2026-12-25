package de.comahe.i18n4k

import de.comahe.i18n4k.config.I18n4kConfigDefault
import de.comahe.i18n4k.strings.LocalizedStringNumber
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedArea
import de.comahe.i18n4k.strings.LocalizedStringNumber.NumberFormattingInfo
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedLength
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedTimeSpan
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedWeight
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalizedStringNumberTest {

    private var i18n4kConfig = I18n4kConfigDefault()

    @BeforeTest
    fun init() {
        i18n4k = i18n4kConfig
        i18n4kConfig.restoreDefaultSettings()
        i18n4kConfig.locale = createLocale("en")
    }

    /** Runs [block] with a custom [NumberFormattingInfo] registered for [localeId]. */
    private fun withNumberFormattingInfo(
        localeId: String,
        formattingInfo: NumberFormattingInfo,
        block: () -> Unit
    ) {
        LocalizedStringNumber.numberFormattingInfoPerLocaleId[localeId] = formattingInfo
        try {
            i18n4kConfig.locale = createLocale(localeId)
            block()
        } finally {
            LocalizedStringNumber.numberFormattingInfoPerLocaleId.remove(localeId)
        }
    }


    @Test
    fun formatEnglishFullTest() {

        assertEquals("1", LocalizedStringNumber(1).toString())
        assertEquals("1", LocalizedStringNumber(1, 2).toString())
        assertEquals("1.00", LocalizedStringNumber(1, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(1, -2).toString())
        assertEquals("1", LocalizedStringNumber(1, 0).toString())

        assertEquals("-1", LocalizedStringNumber(-1).toString())
        assertEquals("-1", LocalizedStringNumber(-1, 2).toString())
        assertEquals("-1.00", LocalizedStringNumber(-1, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(-1, -2).toString())
        assertEquals("-1", LocalizedStringNumber(-1, 0).toString())

        assertEquals("0.1", LocalizedStringNumber(0.1).toString())
        assertEquals("0.1", LocalizedStringNumber(0.1, 2).toString())
        assertEquals("0.10", LocalizedStringNumber(0.1, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(0.1, -2).toString())
        assertEquals("0", LocalizedStringNumber(0.1, 0).toString())

        assertEquals("-0.1", LocalizedStringNumber(-0.1).toString())
        assertEquals("-0.1", LocalizedStringNumber(-0.1, 2).toString())
        assertEquals("-0.10", LocalizedStringNumber(-0.1, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(-0.1, -2).toString())
        assertEquals("0", LocalizedStringNumber(-0.1, 0).toString())


        assertEquals("123", LocalizedStringNumber(123).toString())
        assertEquals("123", LocalizedStringNumber(123, 2).toString())
        assertEquals("123.00", LocalizedStringNumber(123, 2, true).toString())
        assertEquals("100", LocalizedStringNumber(123, -2).toString())
        assertEquals("123", LocalizedStringNumber(123, 0).toString())

        assertEquals("-123", LocalizedStringNumber(-123).toString())
        assertEquals("-123", LocalizedStringNumber(-123, 2).toString())
        assertEquals("-123.00", LocalizedStringNumber(-123, 2, true).toString())
        assertEquals("-100", LocalizedStringNumber(-123, -2).toString())
        assertEquals("-123", LocalizedStringNumber(-123, 0).toString())

        assertEquals("0.123", LocalizedStringNumber(0.123).toString())
        assertEquals("0.12", LocalizedStringNumber(0.123, 2).toString())
        assertEquals("0.12", LocalizedStringNumber(0.123, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(0.123, -2).toString())
        assertEquals("0", LocalizedStringNumber(0.123, 0).toString())

        assertEquals("-0.123", LocalizedStringNumber(-0.123).toString())
        assertEquals("-0.12", LocalizedStringNumber(-0.123, 2).toString())
        assertEquals("-0.12", LocalizedStringNumber(-0.123, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(-0.123, -2).toString())
        assertEquals("0", LocalizedStringNumber(-0.123, 0).toString())

        assertEquals("0.0123", LocalizedStringNumber(0.0123).toString())
        assertEquals("0.01", LocalizedStringNumber(0.0123, 2).toString())
        assertEquals("0.01", LocalizedStringNumber(0.0123, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(0.0123, -2).toString())
        assertEquals("0", LocalizedStringNumber(0.0123, 0).toString())

        assertEquals("-0.0123", LocalizedStringNumber(-0.0123).toString())
        assertEquals("-0.01", LocalizedStringNumber(-0.0123, 2).toString())
        assertEquals("-0.01", LocalizedStringNumber(-0.0123, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(-0.0123, -2).toString())
        assertEquals("0", LocalizedStringNumber(-0.0123, 0).toString())

        assertEquals("0.10203", LocalizedStringNumber(0.10203).toString())
        assertEquals("0.1", LocalizedStringNumber(0.10203, 2).toString())
        assertEquals("0.10", LocalizedStringNumber(0.10203, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(0.10203, -2).toString())
        assertEquals("0", LocalizedStringNumber(0.10203, 0).toString())

        assertEquals("-0.10203", LocalizedStringNumber(-0.10203).toString())
        assertEquals("-0.1", LocalizedStringNumber(-0.10203, 2).toString())
        assertEquals("-0.10", LocalizedStringNumber(-0.10203, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(-0.10203, -2).toString())
        assertEquals("0", LocalizedStringNumber(-0.10203, 0).toString())

        assertEquals("0.000123", LocalizedStringNumber(0.000123).toString())
        assertEquals("0", LocalizedStringNumber(0.000123, 2).toString())
        assertEquals("0.00", LocalizedStringNumber(0.000123, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(0.000123, -2).toString())
        assertEquals("0", LocalizedStringNumber(0.000123, 0).toString())


        assertEquals("-0.000123", LocalizedStringNumber(-0.000123).toString())
        assertEquals("0", LocalizedStringNumber(-0.000123, 2).toString())
        assertEquals("0.00", LocalizedStringNumber(-0.000123, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(-0.000123, -2).toString())
        assertEquals("0", LocalizedStringNumber(-0.000123, 0).toString())

        assertEquals("123.456", LocalizedStringNumber(123.456).toString())
        assertEquals("123.46", LocalizedStringNumber(123.456, 2).toString())
        assertEquals("123.46", LocalizedStringNumber(123.456, 2, true).toString())
        assertEquals("100", LocalizedStringNumber(123.456, -2).toString())
        assertEquals("123", LocalizedStringNumber(123.456, 0).toString())

        assertEquals("-123.456", LocalizedStringNumber(-123.456).toString())
        assertEquals("-123.46", LocalizedStringNumber(-123.456, 2).toString())
        assertEquals("-123.46", LocalizedStringNumber(-123.456, 2, true).toString())
        assertEquals("-100", LocalizedStringNumber(-123.456, -2).toString())
        assertEquals("-123", LocalizedStringNumber(-123.456, 0).toString())

        assertEquals("123,456.789", LocalizedStringNumber(123_456.789).toString())
        assertEquals("123,456.79", LocalizedStringNumber(123_456.789, 2).toString())
        assertEquals("123,456.79", LocalizedStringNumber(123_456.789, 2, true).toString())
        assertEquals("123,500", LocalizedStringNumber(123_456.789, -2).toString())
        assertEquals("123,457", LocalizedStringNumber(123_456.789, 0).toString())

        assertEquals("-123,456.789", LocalizedStringNumber(-123_456.789).toString())
        assertEquals("-123,456.79", LocalizedStringNumber(-123_456.789, 2).toString())
        assertEquals("-123,456.79", LocalizedStringNumber(-123_456.789, 2, true).toString())
        assertEquals("-123,500", LocalizedStringNumber(-123_456.789, -2).toString())
        assertEquals("-123,457", LocalizedStringNumber(-123_456.789, 0).toString())

        assertEquals("9,123,456.789", LocalizedStringNumber(9_123_456.789).toString())
        assertEquals("9,123,456.79", LocalizedStringNumber(9_123_456.789, 2).toString())
        assertEquals("9,123,456.79", LocalizedStringNumber(9_123_456.789, 2, true).toString())
        assertEquals("9,123,500", LocalizedStringNumber(9_123_456.789, -2).toString())
        assertEquals("9,123,457", LocalizedStringNumber(9_123_456.789, 0).toString())

        assertEquals("-9,123,456.789", LocalizedStringNumber(-9_123_456.789).toString())
        assertEquals("-9,123,456.79", LocalizedStringNumber(-9_123_456.789, 2).toString())
        assertEquals("-9,123,456.79", LocalizedStringNumber(-9_123_456.789, 2, true).toString())
        assertEquals("-9,123,500", LocalizedStringNumber(-9_123_456.789, -2).toString())
        assertEquals("-9,123,457", LocalizedStringNumber(-9_123_456.789, 0).toString())

        // max precision = 16
        assertEquals("123,456,789,123.456", LocalizedStringNumber(123_456_789_123.456).toString())
        assertEquals("123,456,789,123,456", LocalizedStringNumber(123_456_789_123_456).toString())
        assertEquals("123.456789123456", LocalizedStringNumber(123.456_789_123_456).toString())
        assertEquals("0.123456789123456", LocalizedStringNumber(0.123_456_789_123_456).toString())

        assertEquals("-123,456,789,123.456", LocalizedStringNumber(-123_456_789_123.456).toString())
        assertEquals("-123,456,789,123,456", LocalizedStringNumber(-123_456_789_123_456).toString())
        assertEquals("-123.456789123456", LocalizedStringNumber(-123.456_789_123_456).toString())
        assertEquals("-0.123456789123456", LocalizedStringNumber(-0.123_456_789_123_456).toString())

        // Exponent notation (1.2e15)
        assertEquals("1.23456789E23", LocalizedStringNumber(1234.56789e20).toString())
        assertEquals("1.23456789E23", LocalizedStringNumber(1234.56789e20, 2).toString())
        assertEquals("1.23456789E23", LocalizedStringNumber(1234.56789e20, -2).toString())
        assertEquals("1.23456789E23", LocalizedStringNumber(1234.56789e20, 0).toString())
    }

    @Test
    fun formatGermanTest() {
        i18n4kConfig.locale = createLocale("de")

        assertEquals("123.456,789", LocalizedStringNumber(123_456.789).toString())
    }

    @Test
    fun formatSpecialValuesTest() {
        assertEquals("NaN", LocalizedStringNumber(Double.NaN).toString())
        assertEquals("NaN", LocalizedStringNumber(Double.NaN, 2, true).toString())
        assertEquals("NaN", LocalizedStringNumber(Float.NaN).toString())
        assertEquals("NaN", LocalizedStringNumber(Float.NaN, 2, true).toString())

        assertEquals("∞", LocalizedStringNumber(Double.POSITIVE_INFINITY).toString())
        assertEquals("∞", LocalizedStringNumber(Double.POSITIVE_INFINITY, 2, true).toString())
        assertEquals("∞", LocalizedStringNumber(Float.POSITIVE_INFINITY).toString())
        assertEquals("∞", LocalizedStringNumber(Float.POSITIVE_INFINITY, 2, true).toString())

        assertEquals("-∞", LocalizedStringNumber(Double.NEGATIVE_INFINITY).toString())
        assertEquals("-∞", LocalizedStringNumber(Double.NEGATIVE_INFINITY, 2, true).toString())
        assertEquals("-∞", LocalizedStringNumber(Float.NEGATIVE_INFINITY).toString())
        assertEquals("-∞", LocalizedStringNumber(Float.NEGATIVE_INFINITY, 2, true).toString())

        // special values are not localized by the "de" locale
        i18n4kConfig.locale = createLocale("de")
        assertEquals("NaN", LocalizedStringNumber(Double.NaN).toString())
        assertEquals("∞", LocalizedStringNumber(Double.POSITIVE_INFINITY).toString())
        assertEquals("-∞", LocalizedStringNumber(Double.NEGATIVE_INFINITY).toString())
    }

    @Test
    fun formatSpecialValuesCustomTest() {
        withNumberFormattingInfo(
            "xx",
            NumberFormattingInfo(
                fractionSign = ",",
                groupingSign = ".",
                groupIntegerSizes = listOf(3),
                plusSign = "+",
                minusSign = "−",
                exponential = "×10^",
                infinity = "unendlich",
                nan = "keine Zahl",
            )
        ) {
            assertEquals("keine Zahl", LocalizedStringNumber(Double.NaN).toString())
            assertEquals("keine Zahl", LocalizedStringNumber(Float.NaN).toString())
            assertEquals("unendlich", LocalizedStringNumber(Double.POSITIVE_INFINITY).toString())
            assertEquals("unendlich", LocalizedStringNumber(Float.POSITIVE_INFINITY).toString())
            assertEquals("−unendlich", LocalizedStringNumber(Double.NEGATIVE_INFINITY).toString())
            assertEquals("−unendlich", LocalizedStringNumber(Float.NEGATIVE_INFINITY).toString())
        }
    }

    @Test
    fun formatExponentTest() {
        assertEquals("1E20", LocalizedStringNumber(1e20).toString())
        assertEquals("1E20", LocalizedStringNumber(1e20, 2).toString())
        assertEquals("1E20", LocalizedStringNumber(1e20, -2).toString())
        assertEquals("1E20", LocalizedStringNumber(1e20, 0).toString())
        assertEquals("1.5E20", LocalizedStringNumber(1.5e20).toString())

        assertEquals("-1E20", LocalizedStringNumber(-1e20).toString())
        assertEquals("1E-20", LocalizedStringNumber(1e-20).toString())
        assertEquals("-1E-20", LocalizedStringNumber(-1e-20).toString())
        assertEquals("1.5E-20", LocalizedStringNumber(1.5e-20).toString())

        i18n4kConfig.locale = createLocale("de")
        assertEquals("1,23456789E23", LocalizedStringNumber(1234.56789e20).toString())
        assertEquals("1E20", LocalizedStringNumber(1e20).toString())
        assertEquals("-1E-20", LocalizedStringNumber(-1e-20).toString())
    }

    @Test
    fun formatExponentCustomSignsTest() {
        withNumberFormattingInfo(
            "xx",
            NumberFormattingInfo(
                fractionSign = ",",
                groupingSign = ".",
                groupIntegerSizes = listOf(3),
                plusSign = "+",
                minusSign = "−",
                exponential = "×10^",
                infinity = "∞",
                nan = "NaN",
            )
        ) {
            assertEquals("1,5", LocalizedStringNumber(1.5).toString())
            assertEquals("−1,5", LocalizedStringNumber(-1.5).toString())
            assertEquals("1,5×10^20", LocalizedStringNumber(1.5e20).toString())
            assertEquals("−1,5×10^−20", LocalizedStringNumber(-1.5e-20).toString())
        }
    }

    @Test
    fun formatMinusSignIsIndependentOfPlusSignTest() {
        withNumberFormattingInfo(
            "xx",
            NumberFormattingInfo(
                fractionSign = ".",
                groupingSign = ",",
                groupIntegerSizes = listOf(3),
                plusSign = "-",
                minusSign = "−",
                exponential = "E",
                infinity = "∞",
                nan = "NaN",
            )
        ) {
            assertEquals("−1,234.5", LocalizedStringNumber(-1234.5).toString())
            assertEquals("−1.5E−20", LocalizedStringNumber(-1.5e-20).toString())
        }
    }

    @Test
    fun formatCustomGroupingTest() {
        withNumberFormattingInfo(
            "xx",
            NumberFormattingInfo(
                fractionSign = ",",
                groupingSign = "'",
                groupIntegerSizes = listOf(3),
                plusSign = "+",
                minusSign = "−",
                exponential = "E",
                infinity = "∞",
                nan = "NaN",
            )
        ) {
            assertEquals("1'234'567,89", LocalizedStringNumber(1_234_567.89, 2).toString())
            assertEquals("−1'234'567,89", LocalizedStringNumber(-1_234_567.89, 2).toString())
        }
    }

    @Test
    fun formatCustomFractionGroupingTest() {
        withNumberFormattingInfo(
            "xx",
            NumberFormattingInfo(
                fractionSign = ".",
                groupingSign = "'",
                groupIntegerSizes = emptyList(),
                groupFractionSizes = listOf(3),
                plusSign = "+",
                minusSign = "-",
                exponential = "E",
                infinity = "∞",
                nan = "NaN",
            )
        ) {
            assertEquals("1.234'567'89", LocalizedStringNumber(1.23456789, 8, true).toString())
            assertEquals("1234.567'8", LocalizedStringNumber(1234.5678, 4, true).toString())
        }
    }

    @Test
    fun formatCustomVariableFractionGroupingTest() {
        withNumberFormattingInfo(
            "xx",
            NumberFormattingInfo(
                fractionSign = ".",
                groupingSign = "'",
                groupIntegerSizes = emptyList(),
                plusSign = "+",
                minusSign = "-",
                exponential = "E",
                infinity = "∞",
                nan = "NaN",
                groupFractionSizes = listOf(3, 2),
            )
        ) {
            assertEquals("1.234'56'78'9", LocalizedStringNumber(1.23456789, 8, true).toString())
        }
    }

    @Test
    fun formatCustomMultiCharacterSignsTest() {
        withNumberFormattingInfo(
            "xx",
            NumberFormattingInfo(
                fractionSign = "::",
                groupingSign = "__",
                groupIntegerSizes = listOf(3),
                groupFractionSizes = listOf(3),
                plusSign = "**",
                minusSign = "−−",
                exponential = "×10^",
                infinity = "∞",
                nan = "NaN",
            )
        ) {
            // fraction and integer grouping, multi-character fraction sign
            assertEquals(
                "1__234__567::123__456__789",
                LocalizedStringNumber(1_234_567.123456789, 9, true).toString()
            )
            assertEquals(
                "1::234__567__89",
                LocalizedStringNumber(1.23456789, 8, true).toString()
            )
            assertEquals(
                "1__234::567__8",
                LocalizedStringNumber(1234.5678, 4, true).toString()
            )
            assertEquals("1__234::5", LocalizedStringNumber(1234.5).toString())
            assertEquals("−−1__234::5", LocalizedStringNumber(-1234.5).toString())
            assertEquals("1__000__000", LocalizedStringNumber(1_000_000.0, 0).toString())
            assertEquals("−−1__000__000", LocalizedStringNumber(-1_000_000.0, 0).toString())

            // multi-character exponential and minus sign
            assertEquals(
                "1::234__567×10^20",
                LocalizedStringNumber(1.234567e20, 6, true).toString()
            )
            assertEquals("1×10^20", LocalizedStringNumber(1e20).toString())
            assertEquals("−−1::5×10^−−20", LocalizedStringNumber(-1.5e-20).toString())

            // special values
            assertEquals("∞", LocalizedStringNumber(Double.POSITIVE_INFINITY).toString())
            assertEquals("−−∞", LocalizedStringNumber(Double.NEGATIVE_INFINITY).toString())
            assertEquals("NaN", LocalizedStringNumber(Double.NaN).toString())
        }
    }

    @Test
    fun roundToZeroAndPrecisionZeroTest() {
        // Rounded zero must not keep the sign of the input
        assertEquals("0", LocalizedStringNumber(-0.4, 0).toString())
        assertEquals("0.00", LocalizedStringNumber(-0.0004, 2, true).toString())
        assertEquals("0", LocalizedStringNumber(-0.4, -2).toString())

        assertEquals("-100", LocalizedStringNumber(-100.0, 0).toString())
        assertEquals("9,999,999", LocalizedStringNumber(9_999_999.0, 0).toString())
        assertEquals("-9,999,999", LocalizedStringNumber(-9_999_999.0, 0).toString())

        // Still fits into a Long, so precision 0 formats the full integer
        assertEquals(
            "9,007,199,254,740,992",
            LocalizedStringNumber(9_007_199_254_740_992.0, 0).toString()
        )
    }

    @Test
    fun roundFixedPointEdgeCasesTest() {
        assertEquals("12.00", LocalizedStringNumber(12.0, 2, true).toString())
        assertEquals("0.0120", LocalizedStringNumber(0.012, 4, true).toString())
        assertEquals("0.000123", LocalizedStringNumber(0.000123, 6, true).toString())
        assertEquals("1,234.50", LocalizedStringNumber(1234.5, 2, true).toString())
        assertEquals("-123.46", LocalizedStringNumber(-123.456, 2, true).toString())

        // Precision outside the precomputed power table, but still within Long precision
        assertEquals(
            "0.1000000000000000000",
            LocalizedStringNumber(0.1, 19, true).toString()
        )

        // Overflow fallback: precision is not applied, the value is formatted as-is
        assertEquals("0.1", LocalizedStringNumber(0.1, 20, true).toString())
        assertEquals("1E20", LocalizedStringNumber(1e20, 2).toString())
        assertEquals("-1E20", LocalizedStringNumber(-1e20, 2).toString())
    }

    @Test
    fun roundNegativePrecisionEdgeCasesTest() {
        assertEquals("9,999,990", LocalizedStringNumber(9_999_994.0, -1).toString())
        assertEquals("-9,999,990", LocalizedStringNumber(-9_999_994.0, -1).toString())

        // Up to 1e16 rounded integers use decimal notation
        assertEquals("10,000,000", LocalizedStringNumber(10_000_000.0, -1).toString())
        assertEquals("12,000,000", LocalizedStringNumber(12_000_000.0, -1).toString())
        assertEquals("12,345,680", LocalizedStringNumber(12_345_680.0, -1).toString())
        assertEquals("-12,345,680", LocalizedStringNumber(-12_345_680.0, -1).toString())
        assertEquals("10,000,000,000", LocalizedStringNumber(1e10, -1).toString())
        assertEquals("100,000,000,000", LocalizedStringNumber(1e11, -1).toString())
        assertEquals("-100,000,000,000", LocalizedStringNumber(-1e11, -1).toString())
        assertEquals("1,000,000,000,000,000", LocalizedStringNumber(1e15, -1).toString())
        assertEquals(
            "9,007,199,254,740,990",
            LocalizedStringNumber(9_007_199_254_740_992.0, -1).toString()
        )
        assertEquals("10,000,000,000,000,000", LocalizedStringNumber(1e16, -1).toString())
        assertEquals("-10,000,000,000,000,000", LocalizedStringNumber(-1e16, -1).toString())

        // Above 1e16 the rounded integer uses exponent notation
        assertEquals("1E17", LocalizedStringNumber(1e17, -1).toString())

        // Powers of ten outside the precomputed table
        assertEquals("0", LocalizedStringNumber(1.0, -19).toString())
        assertEquals("1E19", LocalizedStringNumber(1e19, -19).toString())
    }

    @Test
    fun roundLongOverflowAndLongBoundariesTest() {
        assertEquals("1E20", LocalizedStringNumber(1e20, 0).toString())
        assertEquals("-1E20", LocalizedStringNumber(-1e20, 0).toString())

        assertEquals(
            "9,200,000,000,000,000,000",
            LocalizedStringNumber(9.2e18, 0).toString()
        )
        assertEquals("9.3E18", LocalizedStringNumber(9.3e18, 0).toString())
        assertEquals("1E19", LocalizedStringNumber(1e19, 1).toString())
    }

    @Test
    fun adaptivePrecisionRangeBoundariesTest() {
        // Inside [1e-6, 1e16]: always decimal notation
        assertEquals("0.000001", LocalizedStringNumber(0.000001).toString())
        assertEquals("-0.000001", LocalizedStringNumber(-0.000001).toString())
        assertEquals("0.0000012345", LocalizedStringNumber(0.0000012345).toString())
        assertEquals("0.001", LocalizedStringNumber(0.001).toString())
        assertEquals("-0.001", LocalizedStringNumber(-0.001).toString())
        assertEquals("0.0012345", LocalizedStringNumber(0.0012345).toString())
        assertEquals("0.000999999", LocalizedStringNumber(0.000999999).toString())
        assertEquals("999,999.999", LocalizedStringNumber(999_999.999).toString())
        assertEquals("9,999,999", LocalizedStringNumber(9_999_999.0).toString())
        assertEquals("-9,999,999", LocalizedStringNumber(-9_999_999.0).toString())
        assertEquals("9,999,999,999", LocalizedStringNumber(9_999_999_999.0).toString())
        assertEquals("10,000,000", LocalizedStringNumber(10_000_000.0).toString())
        assertEquals("10,000,000.25", LocalizedStringNumber(10_000_000.25).toString())
        assertEquals("-10,000,000", LocalizedStringNumber(-10_000_000.0).toString())
        assertEquals("10,000,000,000", LocalizedStringNumber(1e10).toString())
        assertEquals("10,000,000,001", LocalizedStringNumber(10_000_000_001.0).toString())
        assertEquals("100,000,000,000", LocalizedStringNumber(1e11).toString())
        assertEquals("-100,000,000,000", LocalizedStringNumber(-1e11).toString())
        assertEquals("1,000,000,000,000,000", LocalizedStringNumber(1e15).toString())
        assertEquals("10,000,000,000,000,000", LocalizedStringNumber(1e16).toString())

        // Outside the decimal range: exponent notation
        assertEquals("9E-7", LocalizedStringNumber(0.0000009).toString())
        assertEquals("1E-7", LocalizedStringNumber(1e-7).toString())
        assertEquals("-9E-7", LocalizedStringNumber(-0.0000009).toString())
        assertEquals("1.0000000000000002E16", LocalizedStringNumber(10_000_000_000_000_002.0).toString())
        assertEquals("1E17", LocalizedStringNumber(1e17).toString())
    }

    @Test
    fun getFormattedLengthTest() {
        assertEquals("100 mm", getFormattedLength(0.1).toString())
        assertEquals("1 mm", getFormattedLength(0.001).toString())
        assertEquals("0.1 mm", getFormattedLength(0.0001).toString())

        assertEquals("-100 mm", getFormattedLength(-0.1).toString())
        assertEquals("-1 mm", getFormattedLength(-0.001).toString())
        assertEquals("-0.1 mm", getFormattedLength(-0.0001).toString())

        assertEquals("1 m", getFormattedLength(1.0).toString())
        assertEquals("100 m", getFormattedLength(100.0).toString())
        assertEquals("10.1 m", getFormattedLength(10.1).toString())

        assertEquals("-1 m", getFormattedLength(-1.0).toString())
        assertEquals("-100 m", getFormattedLength(-100.0).toString())
        assertEquals("-10.1 m", getFormattedLength(-10.1).toString())

        assertEquals("1 km", getFormattedLength(1_000.0).toString())
        assertEquals("1.1 km", getFormattedLength(1_100.0).toString())
        assertEquals("101.01 km", getFormattedLength(101_010.0).toString())

        assertEquals("-1 km", getFormattedLength(-1_000.0).toString())
        assertEquals("-1.1 km", getFormattedLength(-1_100.0).toString())
        assertEquals("-101.01 km", getFormattedLength(-101_010.0).toString())

    }

    @Test
    fun getFormattedAreaTest() {
        assertEquals("1 mm²", getFormattedArea(0.001 * 0.001).toString())
        assertEquals("10.1 mm²", getFormattedArea(0.010_1 * 0.001).toString())
        assertEquals("0.1 mm²", getFormattedArea(0.000_1 * 0.001).toString())

        assertEquals("-1 mm²", getFormattedArea(-0.001 * 0.001).toString())
        assertEquals("-10.1 mm²", getFormattedArea(-0.010_1 * 0.001).toString())
        assertEquals("-0.1 mm²", getFormattedArea(-0.000_1 * 0.001).toString())

        assertEquals("1 m²", getFormattedArea(1.0 * 1.0).toString())
        assertEquals("10.1 m²", getFormattedArea(10.1 * 1.0).toString())
        assertEquals("0.1 m²", getFormattedArea(0.1 * 1.0).toString())

        assertEquals("-1 m²", getFormattedArea(-1.0 * 1.0).toString())
        assertEquals("-10.1 m²", getFormattedArea(-10.1 * 1.0).toString())
        assertEquals("-0.1 m²", getFormattedArea(-0.1 * 1.0).toString())

        assertEquals("1 km²", getFormattedArea(1000.0 * 1000.0).toString())
        assertEquals("10.1 km²", getFormattedArea(10_100.0 * 1000.0).toString())
        assertEquals("0.1 km²", getFormattedArea(100.0 * 1000.0).toString())

        assertEquals("-1 km²", getFormattedArea(-1000.0 * 1000.0).toString())
        assertEquals("-10.1 km²", getFormattedArea(-10_100.0 * 1000.0).toString())
        assertEquals("-0.1 km²", getFormattedArea(-100.0 * 1000.0).toString())
    }

    @Test
    fun getFormattedWeightTest() {
        assertEquals("0.1 mg", getFormattedWeight(0.0001).toString())
        assertEquals("100 mg", getFormattedWeight(0.1).toString())
        assertEquals("1.1 mg", getFormattedWeight(0.0011).toString())

        assertEquals("-0.1 mg", getFormattedWeight(-0.0001).toString())
        assertEquals("-100 mg", getFormattedWeight(-0.1).toString())
        assertEquals("-1.1 mg", getFormattedWeight(-0.0011).toString())

        assertEquals("100 g", getFormattedWeight(100.0).toString())
        assertEquals("1.1 g", getFormattedWeight(1.1).toString())

        assertEquals("-100 g", getFormattedWeight(-100.0).toString())
        assertEquals("-1.1 g", getFormattedWeight(-1.1).toString())

        assertEquals("100 kg", getFormattedWeight(100_000.0).toString())
        assertEquals("1.1 kg", getFormattedWeight(1_100.0).toString())

        assertEquals("-100 kg", getFormattedWeight(-100_000.0).toString())
        assertEquals("-1.1 kg", getFormattedWeight(-1_100.0).toString())

        assertEquals("100 t", getFormattedWeight(100_000_000.0).toString())
        assertEquals("1.1 t", getFormattedWeight(1_100_000.0).toString())

        assertEquals("-100 t", getFormattedWeight(-100_000_000.0).toString())
        assertEquals("-1.1 t", getFormattedWeight(-1_100_000.0).toString())
    }


    @Test
    fun getFormattedTimeSpanTest() {
        assertEquals("0.1 s", getFormattedTimeSpan(0.1).toString())
        assertEquals("1.1 s", getFormattedTimeSpan(1.1).toString())

        assertEquals("1 min", getFormattedTimeSpan(60.0).toString())
        assertEquals("1:01 min", getFormattedTimeSpan(61.1).toString())
        assertEquals("1:59 min", getFormattedTimeSpan(60.0 + 59.0).toString())

        assertEquals("1 h", getFormattedTimeSpan(60.0 * 60.0).toString())
        assertEquals("1:01 h", getFormattedTimeSpan(60.0 * 60.0 + 60.0).toString())
        assertEquals("1:01:01 h", getFormattedTimeSpan(60.0 * 60.0 + 61.1).toString())
        assertEquals("1:01:59 h", getFormattedTimeSpan(60.0 * 60.0 + 60.0 + 59.0).toString())
        assertEquals("1:59 h", getFormattedTimeSpan(60.0 * 60.0 + 59.0 * 60.0).toString())
        assertEquals("1:59:01 h", getFormattedTimeSpan(60.0 * 60.0 + 59.0 * 60.0 + 1.0).toString())
        assertEquals("1:59:59 h", getFormattedTimeSpan(60.0 * 60.0 + 59.0 * 60.0 + 59.0).toString())
    }
}