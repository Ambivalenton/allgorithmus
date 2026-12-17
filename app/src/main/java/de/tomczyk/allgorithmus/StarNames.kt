package de.tomczyk.allgorithmus

import kotlin.random.Random

enum class NameStyle(val symbols: List<String> = emptyList()) {
    LATIN,
    WORDPLAY,
    NUMBER("0123456789".map(Char::toString)),
    CALL_SIGN,
    HELLENIC("ΑΔΘΛΞΠΣΦΨΩ".map(Char::toString)),
    CYRILLIC("БГДЖЗЛПФЦЧШЩЮЯ".map(Char::toString)),
    RUNIC("ᚠᚢᚦᚨᚱᚲᚷᚹᛃᛉᛏᛒᛖᛗᛟᛞ".map(Char::toString)),
    EMOJI(listOf("🪐","🌙","💾","🌌","🐱","🚀","🦊","🐙","✨","🍕","☄️","🧊","🧲","🛸","💫","💻")),
    ASCII;
}

private val nameWeights = listOf(
    NameStyle.LATIN, NameStyle.LATIN, NameStyle.LATIN, NameStyle.LATIN, NameStyle.LATIN,
    NameStyle.WORDPLAY, NameStyle.WORDPLAY, NameStyle.NUMBER, NameStyle.CALL_SIGN, NameStyle.CALL_SIGN,
    NameStyle.HELLENIC, NameStyle.CYRILLIC, NameStyle.RUNIC, NameStyle.EMOJI, NameStyle.ASCII
)
private val beginnings = "Alo Cer Il Ul Ven Nox Tyr Ki Xy Ely Sol Iri Or Phae Ze Mi Sa Va O Ny Ae Bela Trel Ca Ly".split(" ")
private val middles = "la ru ti vi ce xe lo ma en ao ra".split(" ")
private val endings = "ra n tis on us ix ea ia a um os is ae un er onia ara io yl".split(" ")
private val wordplay = ("Skontopia Byteburg WLANtis Bilanzo Umlaut PinguinIP Kassenova Buchhalley Sollara Habenius " +
    "Pingpong Nullheim Cashiopeia LANdung Cachemir Kostmos Excelion RAMbula Bitissimo EBITer MwSturm " +
    "Abschreibärchen Portuna Cloudorado").split(" ")

internal fun nameBodies(seed: Int, sector: Int, map: SystemMap, legacy: Boolean): SystemMap {
    val random = Random(seed.toLong() * 97537 + sector * 113L)
    val style = if (legacy) NameStyle.LATIN else nameWeights.random(random)
    val used = if (legacy) (map.worlds.map { it.name } + map.name).toHashSet() else hashSetOf()
    fun token(symbols: List<String>, count: Int) = List(count) { symbols.random(random) }.joinToString("")
    fun latin() = beginnings.random(random) +
        (if (random.nextBoolean()) middles.random(random) else "") + endings.random(random)
    fun candidate(): String = when (style) {
        NameStyle.LATIN -> latin()
        NameStyle.WORDPLAY -> if (random.nextBoolean()) wordplay.random(random) else latin()
        NameStyle.CALL_SIGN -> "ABCDEFGHIJKLMNOPQRSTUVWXYZ".let { alphabet ->
            "${alphabet.random(random)}${alphabet.random(random)}-${random.nextInt(10, 1000)}"
        }
        NameStyle.NUMBER -> token(style.symbols, 6)
        NameStyle.EMOJI -> token(style.symbols, 3)
        NameStyle.ASCII -> "(${"o^>T*x=-".random(random)}${"_~.=v".random(random)}${"o^<T*x=-".random(random)})"
        else -> token(style.symbols, random.nextInt(3, 6))
    }
    fun unique() = generateSequence(::candidate).first(used::add)
    return map.copy(
        name = if (legacy) map.name else unique(),
        worlds = map.worlds.map { world ->
            world.copy(
                name = if (legacy) world.name else unique(),
                moonNames = List(world.moons.size) { unique() }
            )
        },
        sunNames = map.suns.associateWith { unique() },
        nameStyle = style
    )
}
