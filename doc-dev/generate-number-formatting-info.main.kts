@file:Repository("https://repo1.maven.org/maven2")
@file:DependsOn("com.google.code.gson:gson:2.11.0")

/**
 * Generate i18n4k's CLDR based NumberFormattingInfo table.
 *
 * The script reads the CLDR JSON release and writes the Kotlin file
 * `i18n4k-core/src/de/comahe/i18n4k/strings/NumberFormattingInfoData.kt`.
 *
 * Examples:
 *
 *   kotlinc -script doc-dev/generate-number-formatting-info.main.kts
 *   kotlinc -script doc-dev/generate-number-formatting-info.main.kts -- --cldr-dir /path/to/cldr-json
 *   kotlinc -script doc-dev/generate-number-formatting-info.main.kts -- --check
 *
 * With the classic Kotlin runner (`kotlin` from the Kotlin compiler distribution,
 * not the Kotlin Toolchain wrapper):
 *
 *   kotlin doc-dev/generate-number-formatting-info.main.kts -- --check
 */

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.system.exitProcess

val CLDR_VERSION = "49.0.0"
val CLDR_REPO = "unicode-org/cldr-json"

val DEFAULT_FRACTION_SIGN = "."
val DEFAULT_GROUPING_SIGN = ","
val DEFAULT_PLUS_SIGN = "+"
val DEFAULT_MINUS_SIGN = "-"
val DEFAULT_EXPONENTIAL = "E"
val DEFAULT_INFINITY = "\u221e"
val DEFAULT_NAN = "NaN"
val DEFAULT_GROUP_INTEGER_SIZES = listOf(3)
val DEFAULT_DIGITS = "0123456789"

val LEGACY_ALIAS_KEYS = listOf("iw", "in", "ji", "mo", "tl", "sh", "cnr", "jw", "bh")

data class FormattingInfo(
    val fractionSign: String,
    val groupingSign: String,
    val plusSign: String,
    val minusSign: String,
    val exponential: String,
    val infinity: String,
    val nan: String,
    val groupIntegerSizes: List<Int>,
    val groupFractionSizes: List<Int>,
    val minimumGroupingDigits: Int,
    val digits: String,
) {
    fun sortKey(): String = listOf(
        fractionSign,
        groupingSign,
        plusSign,
        minusSign,
        exponential,
        infinity,
        nan,
        groupIntegerSizes.joinToString(","),
        groupFractionSizes.joinToString(","),
        minimumGroupingDigits.toString(),
        digits,
    ).joinToString("\u0000")
}

data class Options(
    val cldrVersion: String,
    val cldrDir: Path?,
    val out: Path,
    val check: Boolean,
)

fun usage(): String = """
    Usage: generate-number-formatting-info.main.kts [options]

    Options:
      --cldr-version VERSION   CLDR release to read (default: $CLDR_VERSION)
      --cldr-dir PATH          Local cldr-json checkout instead of GitHub
      --out PATH               Output file
      --check                  Only verify that the output file is up to date
      -h, --help               Show this help
""".trimIndent()

fun findRepoRoot(): Path {
    var dir: Path? = Paths.get("").toAbsolutePath()
    while (dir != null) {
        if (Files.isDirectory(dir.resolve("i18n4k-core")) && Files.isDirectory(dir.resolve("doc-dev"))) {
            return dir
        }
        dir = dir.parent
    }
    return Paths.get("").toAbsolutePath()
}

fun defaultOutput(): Path =
    findRepoRoot().resolve("i18n4k-core/src/de/comahe/i18n4k/strings/NumberFormattingInfoData.kt")

fun parseArgs(args: Array<String>): Options {
    var cldrVersion = CLDR_VERSION
    var cldrDir: Path? = null
    var out = defaultOutput()
    var check = false
    var index = 0

    while (index < args.size) {
        val argument = args[index]
        val name: String
        val inlineValue: String?
        if (argument.startsWith("--") && argument.contains('=')) {
            name = argument.substringBefore('=')
            inlineValue = argument.substringAfter('=')
        } else {
            name = argument
            inlineValue = null
        }

        fun value(): String {
            if (inlineValue != null) {
                return inlineValue
            }
            index++
            if (index >= args.size) {
                error("Missing value for $name")
            }
            return args[index]
        }

        when (name) {
            "--cldr-version" -> cldrVersion = value()
            "--cldr-dir" -> cldrDir = Paths.get(value())
            "--out" -> out = Paths.get(value())
            "--check" -> {
                if (inlineValue != null) {
                    error("--check does not take a value")
                }
                check = true
            }
            "-h", "--help" -> {
                println(usage())
                exitProcess(0)
            }
            else -> {
                System.err.println(usage())
                error("Unknown argument: $argument")
            }
        }
        index++
    }

    return Options(cldrVersion, cldrDir, out, check)
}

fun readText(path: Path): String =
    String(Files.readAllBytes(path), StandardCharsets.UTF_8)

fun readJson(path: Path): JsonElement =
    JsonParser.parseString(readText(path))

fun fetchJson(url: String): JsonElement {
    val connection = URL(url).openConnection()
    connection.setRequestProperty("User-Agent", "i18n4k-generator")
    connection.setRequestProperty("Accept", "application/vnd.github+json")
    connection.connectTimeout = 120_000
    connection.readTimeout = 120_000

    if (connection is HttpURLConnection && connection.responseCode >= 400) {
        val body = connection.errorStream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() } ?: ""
        error("HTTP ${connection.responseCode} for $url: $body")
    }

    return connection.getInputStream().bufferedReader(StandardCharsets.UTF_8).use { reader ->
        JsonParser.parseString(reader.readText())
    }
}

fun JsonObject.optionalObject(name: String): JsonObject? =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject

fun JsonObject.requireObject(name: String): JsonObject =
    optionalObject(name) ?: error("Missing JSON object '$name'")

fun JsonObject.string(name: String, default: String): String =
    get(name)?.takeIf { it.isJsonPrimitive }?.asString ?: default

fun listRemoteLocales(version: String): List<String> {
    val url = "https://api.github.com/repos/$CLDR_REPO/contents/cldr-json/cldr-numbers-full/main?ref=$version"
    return fetchJson(url).asJsonArray
        .filter { it.asJsonObject.get("type").asString == "dir" }
        .map { it.asJsonObject.get("name").asString }
        .sorted()
}

fun resolveLocalCldrDir(cldrDir: Path): Path {
    val resolved = cldrDir.toAbsolutePath()
    if (Files.isDirectory(resolved.resolve("cldr-numbers-full"))) {
        return resolved
    }
    val nested = resolved.resolve("cldr-json")
    if (Files.isDirectory(nested.resolve("cldr-numbers-full"))) {
        return nested
    }
    error("$resolved does not contain cldr-numbers-full (expected the cldr-json directory)")
}

fun listLocalLocales(cldrDir: Path): List<String> {
    val numbersDir = cldrDir.resolve("cldr-numbers-full/main")
    return Files.newDirectoryStream(numbersDir).use { stream ->
        stream.filter { Files.isDirectory(it) }
            .map { it.fileName.toString() }
            .sorted()
    }
}

fun codePointCount(value: String): Int {
    var count = 0
    var index = 0
    while (index < value.length) {
        val char = value[index]
        if (char.isHighSurrogate() && index + 1 < value.length && value[index + 1].isLowSurrogate()) {
            index += 2
        } else {
            index++
        }
        count++
    }
    return count
}

fun countDigitPlaceholders(segment: String): Int =
    segment.count { it == '0' || it == '#' }

fun parseGroupSizes(pattern: String): Pair<List<Int>, List<Int>> {
    val positive = pattern.substringBefore(';').replace(Regex("'[^']*'"), "")
    val integerPart = positive.substringBefore('.', positive)
    val fractionPart = if ('.' in positive) positive.substringAfter('.') else ""

    val integerSegments = integerPart.split(',')
    val integerSizes = if (integerSegments.size > 1) {
        integerSegments.drop(1).map { countDigitPlaceholders(it) }.reversed()
    } else {
        emptyList()
    }

    val fractionSegments = fractionPart.split(',')
    val fractionSizes = if (fractionSegments.size > 1) {
        fractionSegments.map { countDigitPlaceholders(it) }
    } else {
        emptyList()
    }

    return integerSizes.filter { it > 0 } to fractionSizes.filter { it > 0 }
}

fun getNumberSystem(numbers: JsonObject, key: String): JsonObject {
    val numberingSystem = numbers.string("defaultNumberingSystem", "latn")
    numbers.optionalObject("$key-numberSystem-$numberingSystem")?.let { return it }
    numbers.optionalObject("$key-numberSystem-latn")?.let { return it }

    val prefix = "$key-numberSystem-"
    return numbers.entrySet()
        .firstOrNull { it.key.startsWith(prefix) }
        ?.value
        ?.asJsonObject
        ?: error("Missing $key data")
}

fun makeInfo(numbers: JsonObject, numberingSystems: JsonObject): FormattingInfo {
    val symbols = getNumberSystem(numbers, "symbols")
    val decimalFormats = getNumberSystem(numbers, "decimalFormats")
    val (integerSizes, fractionSizes) = parseGroupSizes(decimalFormats.string("standard", "#,##0.###"))

    val numberingSystem = numbers.string("defaultNumberingSystem", "latn")
    val digits = numberingSystems.optionalObject(numberingSystem)
        ?.string("_digits", DEFAULT_DIGITS)
        ?.takeIf { codePointCount(it) == 10 }
        ?: DEFAULT_DIGITS

    return FormattingInfo(
        fractionSign = symbols.string("decimal", DEFAULT_FRACTION_SIGN),
        groupingSign = symbols.string("group", DEFAULT_GROUPING_SIGN),
        plusSign = symbols.string("plusSign", DEFAULT_PLUS_SIGN),
        minusSign = symbols.string("minusSign", DEFAULT_MINUS_SIGN),
        exponential = symbols.string("exponential", DEFAULT_EXPONENTIAL),
        infinity = symbols.string("infinity", DEFAULT_INFINITY),
        nan = symbols.string("nan", DEFAULT_NAN),
        groupIntegerSizes = integerSizes,
        groupFractionSizes = fractionSizes,
        minimumGroupingDigits = numbers.string("minimumGroupingDigits", "1").toIntOrNull() ?: 1,
        digits = digits,
    )
}

fun loadAll(locales: List<String>, loader: (String) -> JsonObject): Map<String, JsonObject> {
    val executor = Executors.newFixedThreadPool(16)
    try {
        val futures = locales.map { locale ->
            executor.submit(Callable { locale to loader(locale) })
        }
        return futures.associate { future ->
            val (locale, data) = future.get()
            locale to data
        }
    } finally {
        executor.shutdownNow()
    }
}

fun splitTag(tag: String): Triple<String, String?, String?> {
    val parts = tag.split('-')
    val language = parts[0]
    val script = parts.getOrNull(1)?.takeIf { it.length == 4 }
    val region = when {
        parts.size >= 3 -> parts[2]
        parts.size > 1 && script == null -> parts[1]
        else -> null
    }
    return Triple(language, script, region)
}

fun addLanguageRootAliases(localeToInfo: MutableMap<String, Int>) {
    val pureLanguages = localeToInfo.keys.filter { '-' !in it }.toSet()
    val aliases = sortedMapOf<String, String>()
    for (key in localeToInfo.keys.sorted()) {
        if ('-' !in key) {
            continue
        }
        val language = key.substringBefore('-')
        if (language !in pureLanguages && language !in aliases) {
            aliases[language] = key
        }
    }
    for ((alias, target) in aliases) {
        if (alias !in localeToInfo) {
            localeToInfo[alias] = localeToInfo.getValue(target)
        }
    }
}

fun addScriptAliases(localeToInfo: MutableMap<String, Int>, likelySubtags: Map<String, String>) {
    val languageScripts = mutableMapOf<String, String?>()
    for ((key, resolved) in likelySubtags) {
        if ('-' !in key) {
            languageScripts[key] = splitTag(resolved).second
        }
    }

    val baseKeys = localeToInfo.keys.toSet()
    val aliases = sortedMapOf<String, String>()
    for ((key, resolved) in likelySubtags) {
        val (language, script, region) = splitTag(key)
        if (script != null || region == null || key.count { it == '-' } != 1) {
            continue
        }
        if (key in baseKeys) {
            continue
        }

        val rootScript = languageScripts[language]
        val resolvedScript = splitTag(resolved).second
        if (rootScript == null || resolvedScript == null || resolvedScript == rootScript) {
            continue
        }

        val candidates = listOf("$language-$resolvedScript-$region", "$language-$resolvedScript")
        val target = candidates.firstOrNull { it in baseKeys }
        if (target != null) {
            aliases[key] = target
        }
    }

    for ((alias, target) in aliases) {
        if (alias !in localeToInfo) {
            localeToInfo[alias] = localeToInfo.getValue(target)
        }
    }
}

fun addLegacyAliases(localeToInfo: MutableMap<String, Int>, languageAlias: JsonObject) {
    for (alias in LEGACY_ALIAS_KEYS) {
        val target = languageAlias.optionalObject(alias)
            ?.string("_replacement", "")
            ?.takeIf { it.isNotEmpty() }
            ?: continue
        if (alias !in localeToInfo && target in localeToInfo) {
            localeToInfo[alias] = localeToInfo.getValue(target)
        }
    }
}

fun kotlinString(value: String): String {
    val result = StringBuilder("\"")
    var index = 0
    while (index < value.length) {
        val char = value[index]
        when {
            char == '"' -> result.append("\\\"")
            char == '\\' -> result.append("\\\\")
            char == '$' -> result.append('\\').append('$')
            char == '\n' -> result.append("\\n")
            char == '\r' -> result.append("\\r")
            char == '\t' -> result.append("\\t")
            char.code in 0x20..0x7E -> result.append(char)
            char.isHighSurrogate() && index + 1 < value.length && value[index + 1].isLowSurrogate() -> {
                result.append("\\u").append(char.code.toString(16).padStart(4, '0'))
                result.append("\\u").append(value[index + 1].code.toString(16).padStart(4, '0'))
                index++
            }
            else -> result.append("\\u").append(char.code.toString(16).padStart(4, '0'))
        }
        index++
    }
    result.append('"')
    return result.toString()
}

fun listValue(values: List<Int>): String =
    if (values.isEmpty()) "emptyList()" else "listOf(${values.joinToString(", ")})"

fun emitInstance(index: Int, info: FormattingInfo): String {
    val fields = buildList {
        if (info.fractionSign != DEFAULT_FRACTION_SIGN)
            add("fractionSign = ${kotlinString(info.fractionSign)}")
        if (info.groupingSign != DEFAULT_GROUPING_SIGN)
            add("groupingSign = ${kotlinString(info.groupingSign)}")
        if (info.plusSign != DEFAULT_PLUS_SIGN)
            add("plusSign = ${kotlinString(info.plusSign)}")
        if (info.minusSign != DEFAULT_MINUS_SIGN)
            add("minusSign = ${kotlinString(info.minusSign)}")
        if (info.exponential != DEFAULT_EXPONENTIAL)
            add("exponential = ${kotlinString(info.exponential)}")
        if (info.infinity != DEFAULT_INFINITY)
            add("infinity = ${kotlinString(info.infinity)}")
        if (info.nan != DEFAULT_NAN)
            add("nan = ${kotlinString(info.nan)}")
        if (info.groupIntegerSizes != DEFAULT_GROUP_INTEGER_SIZES)
            add("groupIntegerSizes = ${listValue(info.groupIntegerSizes)}")
        if (info.groupFractionSizes.isNotEmpty())
            add("groupFractionSizes = ${listValue(info.groupFractionSizes)}")
        if (info.minimumGroupingDigits != 1)
            add("minimumGroupingDigits = ${info.minimumGroupingDigits}")
        if (info.digits != DEFAULT_DIGITS)
            add("digits = ${kotlinString(info.digits)}")
    }

    if (fields.isEmpty())
        return "    private val _NFI_$index = NumberFormattingInfo()"

    return buildString {
        appendLine("    private val _NFI_$index = NumberFormattingInfo(")
        for (field in fields)
            appendLine("        $field,")
        append("    )")
    }
}

fun generateSource(
    version: String,
    localeToInfo: Map<String, Int>,
    infoList: List<FormattingInfo>,
): String = buildString {
    appendLine("@file:Suppress(\"unused\")")
    appendLine()
    appendLine("package de.comahe.i18n4k.strings")
    appendLine()
    appendLine("import de.comahe.i18n4k.strings.LocalizedStringNumber.NumberFormattingInfo")
    appendLine()
    appendLine("/**")
    appendLine(" * CLDR based number formatting information per locale ID.")
    appendLine(" *")
    appendLine(" * This is an automatically generated file, do not edit.")
    appendLine(" * Source: https://github.com/unicode-org/cldr-json/tree/$version/cldr-json/cldr-numbers-full/main")
    appendLine(" */")
    appendLine("internal object NumberFormattingInfoData {")
    appendLine("    const val CLDR_VERSION = \"$version\"")
    appendLine()

    for ((index, info) in infoList.withIndex()) {
        appendLine(emitInstance(index, info))
        appendLine()
    }

    appendLine("    val perLocaleId: Map<String, NumberFormattingInfo> = mapOf(")
    for (locale in localeToInfo.keys.sorted()) {
        appendLine("        ${kotlinString(locale)} to _NFI_${localeToInfo.getValue(locale)},")
    }
    appendLine("    )")
    appendLine("}")
}

fun generate(args: Array<String>) {
    val options = parseArgs(args)

    val locales: List<String>
    val numberingSystems: JsonObject
    val likelySubtags: Map<String, String>
    val languageAlias: JsonObject
    val loadNumbers: (String) -> JsonObject

    if (options.cldrDir != null) {
        val cldrDir = resolveLocalCldrDir(options.cldrDir)
        locales = listLocalLocales(cldrDir)
        val supplementalDir = cldrDir.resolve("cldr-core/supplemental")
        numberingSystems = readJson(supplementalDir.resolve("numberingSystems.json"))
            .asJsonObject.requireObject("supplemental").requireObject("numberingSystems")
        likelySubtags = readJson(supplementalDir.resolve("likelySubtags.json"))
            .asJsonObject.requireObject("supplemental").requireObject("likelySubtags")
            .entrySet().associate { it.key to it.value.asString }
        languageAlias = readJson(supplementalDir.resolve("aliases.json"))
            .asJsonObject.requireObject("supplemental").requireObject("metadata")
            .requireObject("alias").requireObject("languageAlias")
        loadNumbers = { locale ->
            readJson(cldrDir.resolve("cldr-numbers-full/main/$locale/numbers.json")).asJsonObject
        }
    } else {
        locales = listRemoteLocales(options.cldrVersion)
        val baseUrl = "https://raw.githubusercontent.com/$CLDR_REPO/${options.cldrVersion}/cldr-json"
        numberingSystems = fetchJson("$baseUrl/cldr-core/supplemental/numberingSystems.json")
            .asJsonObject.requireObject("supplemental").requireObject("numberingSystems")
        likelySubtags = fetchJson("$baseUrl/cldr-core/supplemental/likelySubtags.json")
            .asJsonObject.requireObject("supplemental").requireObject("likelySubtags")
            .entrySet().associate { it.key to it.value.asString }
        languageAlias = fetchJson("$baseUrl/cldr-core/supplemental/aliases.json")
            .asJsonObject.requireObject("supplemental").requireObject("metadata")
            .requireObject("alias").requireObject("languageAlias")
        loadNumbers = { locale ->
            fetchJson("$baseUrl/cldr-numbers-full/main/$locale/numbers.json").asJsonObject
        }
    }

    val numbersByLocale = loadAll(locales, loadNumbers)

    val infoByKey = mutableMapOf<FormattingInfo, Int>()
    val infoList = mutableListOf<FormattingInfo>()
    val localeToInfo = mutableMapOf<String, Int>()

    for (locale in locales) {
        val numbers = numbersByLocale.getValue(locale)
            .requireObject("main").requireObject(locale).requireObject("numbers")
        val info = makeInfo(numbers, numberingSystems)
        var index = infoByKey[info]
        if (index == null) {
            index = infoList.size
            infoByKey[info] = index
            infoList.add(info)
        }
        localeToInfo[locale] = index
    }

    // Make instance numbering independent of file system / network ordering.
    val sortedInfos = infoList.sortedBy { it.sortKey() }
    val newIndexByInfo = sortedInfos.withIndex().associate { (index, info) -> info to index }
    val oldToNew = infoList.withIndex().associate { (oldIndex, info) -> oldIndex to newIndexByInfo.getValue(info) }
    for ((locale, oldIndex) in localeToInfo.entries.toList()) {
        localeToInfo[locale] = oldToNew.getValue(oldIndex)
    }

    addLanguageRootAliases(localeToInfo)
    addScriptAliases(localeToInfo, likelySubtags)
    addLegacyAliases(localeToInfo, languageAlias)

    val source = generateSource(options.cldrVersion, localeToInfo, sortedInfos)

    if (options.check) {
        if (!Files.exists(options.out)) {
            System.err.println("${options.out} does not exist")
            exitProcess(1)
        }
        val current = readText(options.out).replace("\r\n", "\n")
        if (current != source) {
            System.err.println("${options.out} is out of date")
            exitProcess(1)
        }
        println("${options.out} is up to date")
        return
    }

    options.out.parent?.let { Files.createDirectories(it) }
    Files.write(options.out, source.toByteArray(StandardCharsets.UTF_8))
    println(
        "Wrote ${options.out}: ${localeToInfo.size} locale keys, " +
            "${sortedInfos.size} distinct NumberFormattingInfo instances"
    )
}

generate(args)
