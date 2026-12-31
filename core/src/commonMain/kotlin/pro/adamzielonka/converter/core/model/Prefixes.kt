package pro.adamzielonka.converter.core.model

import pro.adamzielonka.converter.core.catalog.CatalogTranslations
import pro.adamzielonka.converter.core.math.Rational

/** A prefix that can be referenced in a converter file by its symbol alone. */
data class StandardPrefix(
    val symbol: String,
    val name: LocalizedText,
    val base: Int,
    val exponent: Int,
) {
    val factor: Rational get() = Rational.of(base.toLong()).pow(exponent)
    val isBinary: Boolean get() = base == 2
}

object Prefixes {
    const val MICRO = "µ"

    private fun si(symbol: String, en: String, pl: String, exponent: Int) =
        StandardPrefix(symbol, name(symbol, en, pl), 10, exponent)

    private fun binary(symbol: String, en: String, pl: String, exponent: Int) =
        StandardPrefix(symbol, name(symbol, en, pl), 2, exponent)

    /** English and Polish are written here; the other languages come from `converters/translations`. */
    private fun name(symbol: String, en: String, pl: String) =
        LocalizedText(linkedMapOf("en" to en, "pl" to pl) + CatalogTranslations.prefixNames(symbol))

    /** SI prefixes, largest first. */
    val SI: List<StandardPrefix> = listOf(
        si("Q", "quetta", "kwetta", 30),
        si("R", "ronna", "ronna", 27),
        si("Y", "yotta", "jotta", 24),
        si("Z", "zetta", "zetta", 21),
        si("E", "exa", "eksa", 18),
        si("P", "peta", "peta", 15),
        si("T", "tera", "tera", 12),
        si("G", "giga", "giga", 9),
        si("M", "mega", "mega", 6),
        si("k", "kilo", "kilo", 3),
        si("h", "hecto", "hekto", 2),
        si("da", "deca", "deka", 1),
        si("d", "deci", "decy", -1),
        si("c", "centi", "centy", -2),
        si("m", "milli", "mili", -3),
        si(MICRO, "micro", "mikro", -6),
        si("n", "nano", "nano", -9),
        si("p", "pico", "piko", -12),
        si("f", "femto", "femto", -15),
        si("a", "atto", "atto", -18),
        si("z", "zepto", "zepto", -21),
        si("y", "yocto", "jokto", -24),
        si("r", "ronto", "ronto", -27),
        si("q", "quecto", "kwekto", -30),
    )

    /** IEC binary prefixes, largest first. */
    val BINARY: List<StandardPrefix> = listOf(
        binary("Yi", "yobi", "jobi", 80),
        binary("Zi", "zebi", "zebi", 70),
        binary("Ei", "exbi", "eksbi", 60),
        binary("Pi", "pebi", "pebi", 50),
        binary("Ti", "tebi", "tebi", 40),
        binary("Gi", "gibi", "gibi", 30),
        binary("Mi", "mebi", "mebi", 20),
        binary("Ki", "kibi", "kibi", 10),
    )

    private val bySymbol = (SI + BINARY).associateBy { it.symbol }

    /** Looks a prefix up by symbol; `u` and the Greek letter `μ` are accepted for micro. */
    fun find(symbol: String): StandardPrefix? = bySymbol[normalize(symbol)]

    fun normalize(symbol: String): String = if (symbol == "u" || symbol == "\u03BC") MICRO else symbol
}
