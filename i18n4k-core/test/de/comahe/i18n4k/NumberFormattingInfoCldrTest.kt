package de.comahe.i18n4k

import de.comahe.i18n4k.config.I18n4kConfigDefault
import de.comahe.i18n4k.strings.LocalizedStringNumber
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedArea
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedLength
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedTimeSpan
import de.comahe.i18n4k.strings.LocalizedStringNumber.Companion.getFormattedWeight
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NumberFormattingInfoCldrTest {

    private var i18n4kConfig = I18n4kConfigDefault()

    @BeforeTest
    fun init() {
        i18n4k = i18n4kConfig
        i18n4kConfig.restoreDefaultSettings()
        i18n4kConfig.locale = createLocale("en")
    }

    private fun info(locale: Locale) =
        LocalizedStringNumber.getNumberFormattingInfo(locale)

    private fun formatInt(value: Long, locale: Locale): String =
        LocalizedStringNumber(value, 0).toString(locale)

    private fun formatDouble(value: Double, precision: Int, locale: Locale): String =
        LocalizedStringNumber(value, precision, true).toString(locale)

    @Test
    fun lookupExactAndFallbackTest() {
        val de = info(createLocale("de"))
        assertEquals(",", de.fractionSign)
        assertEquals(".", de.groupingSign)
        assertEquals(listOf(3), de.groupIntegerSizes)

        val deCh = info(createLocale("de", null, "CH"))
        assertEquals(".", deCh.fractionSign)
        assertEquals("'", deCh.groupingSign)

        // de-DE is not a CLDR numbers directory, it falls back to de.
        assertSame(de, info(createLocale("de", null, "DE")))

        val en = info(createLocale("en"))
        // en-US is not a CLDR numbers directory, it falls back to en.
        assertSame(en, info(createLocale("en", null, "US")))
    }

    @Test
    fun lookupScriptAndAliasTest() {
        val zh = info(createLocale("zh"))
        val zhHant = info(createLocale("zh", "Hant"))
        assertNotSame(zh, zhHant)

        // zh-Hant-TW is not a CLDR numbers directory, it falls back to zh-Hant.
        assertSame(zhHant, info(createLocale("zh", "Hant", "TW")))
        // zh-TW is generated as a likely-subtag alias for zh-Hant.
        assertSame(zhHant, info(createLocale("zh", null, "TW")))

        // sr-Latn-RS falls back to sr-Latn.
        val srLatn = info(createLocale("sr", "Latn"))
        assertSame(srLatn, info(createLocale("sr", "Latn", "RS")))

        // Legacy language codes resolve to their modern CLDR locale.
        assertSame(info(createLocale("he")), info(createLocale("iw")))
        assertSame(info(createLocale("id")), info(createLocale("in")))
        assertSame(info(createLocale("yi")), info(createLocale("ji")))
    }

    @Test
    fun deduplicationTest() {
        val map = LocalizedStringNumber.numberFormattingInfoPerLocaleId
        assertTrue(map.size >= 650)
        assertTrue(map.values.toSet().size < map.size)

        // This CLDR release gives de, nl and sr-Latn the same formatting data.
        assertSame(map.getValue("de"), map.getValue("nl"))
        assertSame(map.getValue("de"), map.getValue("sr-Latn"))
        // es uses minimumGroupingDigits = 2 and must therefore be distinct.
        assertNotSame(map.getValue("de"), map.getValue("es"))
    }

    @Test
    fun indianGroupingTest() {
        val hi = createLocale("hi")
        assertEquals("12,34,567", formatInt(1_234_567, hi))
        assertEquals("1,23,45,67,890", formatInt(1_234_567_890, hi))

        // bn uses the same Indian grouping but Bengali digits.
        val bn = createLocale("bn")
        assertEquals(
            "\u09e7\u09e8,\u09e9\u09ea,\u09eb\u09ec\u09ed",
            formatInt(1_234_567, bn)
        )

        // tok uses groups of two digits and a space as grouping sign.
        val tok = createLocale("tok")
        val tokGroup = info(tok).groupingSign
        assertEquals("1${tokGroup}23${tokGroup}45", formatInt(12_345, tok))

        // es requires at least two digits in the leading group.
        val es = createLocale("es")
        assertEquals("1234", formatInt(1_234, es))
        assertEquals("12.345", formatInt(12_345, es))

        val en = createLocale("en")
        assertEquals("1,234,567", formatInt(1_234_567, en))
    }

    @Test
    fun nonLatinDigitsTest() {
        // ar-EG defaults to the arab numbering system.
        val arEg = createLocale("ar", null, "EG")
        assertEquals(
            "\u0661\u066c\u0662\u0663\u0664\u066b\u0665",
            formatDouble(1234.5, 1, arEg)
        )

        // ar itself defaults to the latn numbering system in CLDR 49.
        val ar = createLocale("ar")
        assertEquals("1,234.5", formatDouble(1234.5, 1, ar))

        // fa defaults to the arabext numbering system.
        val fa = createLocale("fa")
        assertEquals(
            "\u06f1\u066c\u06f2\u06f3\u06f4\u066b\u06f5",
            formatDouble(1234.5, 1, fa)
        )

        // ccp uses Chakma digits, which are represented as surrogate pairs.
        val ccpResult = formatDouble(1234.5, 1, createLocale("ccp"))
        assertFalse(ccpResult.any { it in '0'..'9' })
        assertTrue(ccpResult.contains("\uD804\uDD37")) // Chakma one

        // ff-Adlm uses Adlam digits, also represented as surrogate pairs.
        val adlamResult = formatDouble(1234.5, 1, createLocale("ff", "Adlm"))
        assertFalse(adlamResult.any { it in '0'..'9' })
        assertTrue(adlamResult.contains("\uD83A\uDD51")) // Adlam one
    }

    @Test
    fun formattedHelpersSpecialValuesTest() {
        val de = createLocale("de")
        assertEquals("NaN", getFormattedLength(Double.NaN).toString(de))
        assertEquals("\u221e", getFormattedLength(Double.POSITIVE_INFINITY).toString(de))
        assertEquals("-\u221e", getFormattedLength(Double.NEGATIVE_INFINITY).toString(de))
        assertEquals("NaN", getFormattedArea(Double.NaN).toString(de))
        assertEquals("NaN", getFormattedWeight(Double.NaN).toString(de))
        assertEquals("NaN", getFormattedTimeSpan(Double.NaN).toString(de))
        assertEquals("\u221e", getFormattedTimeSpan(Double.POSITIVE_INFINITY).toString(de))

        val arEg = createLocale("ar", null, "EG")
        val arEgInfo = info(arEg)
        assertEquals(arEgInfo.nan, getFormattedLength(Double.NaN).toString(arEg))
        assertEquals(
            arEgInfo.minusSign + arEgInfo.infinity,
            getFormattedWeight(Double.NEGATIVE_INFINITY).toString(arEg)
        )
    }
}
