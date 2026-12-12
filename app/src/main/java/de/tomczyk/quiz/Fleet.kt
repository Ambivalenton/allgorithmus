package de.tomczyk.quiz

// Companion traits are small, predictable bonuses. All crew members are playable from day one.
enum class Pilot(val title: String, val role: String, val rule: String, val color: Long, val gain: Beat.()->Int) {
    FINN("Finn","Surfer","+10 pro Treffer",0xFFD8FF87,{10}),
    LUNA("Luna","Sternenkatze","+25 pro Fachbegriff",0xFFFFB8DB,{if(term)25 else 0}),
    BYTE("Byte","Schaltkreis","+25 pro Auswahlfrage",0xFF91F1F1,{if(!typed)25 else 0}),
    PIP("Pip","Pinguin","+35 zum Wellenstart",0xFFBBCCFF,{if(pos==1)35 else 0}),
    RUBY("Ruby","Riffkrabbe","+35 zum Wellenende",0xFFFF9885,{if(pos==3)35 else 0}),
    KAI("Kai","Funklotse","+15 beim Fachwechsel",0xFFFFDB77,{if(change)15 else 0}),
    MOCHI("Mochi","Wolkengeist","+15 ab zwei in Serie",0xFFFFD3BA,{if(s>=2)15 else 0}),
    SENA("Sena","Kuratorin","+20 für Eingaben",0xFFB3EDB4,{if(typed)20 else 0}),
    NEO("Neo","Tiefseetaucher","+40 je Bossfrage",0xFF90D9FF,{if(finale)40 else 0}),
    ZORA("Zora","Funkenfuchs","+20 ab Stufe 3",0xFFFFB569,{if(level>=3)20 else 0}),
    ORI("Ori","Sternwart","+30 je neu gelöstem Typ",0xFFCEBAFF,{if(repeatType==1)30 else 0}),
    MIKA("Mika","Kopfrechner","+65 je Rechnung, sonst +5",0xFF93EACF,{if(number)65 else 5}),
    TAO("Tao","Teemeister","+25 je neu gelöstem Fach",0xFFFFC5AC,{if(repeatSubject==1)25 else 0}),
    NYX("Nyx","Nachteule","+20 ab Frage sieben",0xFFC4AAFF,{if(slot>=7)20 else 0}),
    SOL("Sol","Sonnensegler","+20 bis Frage sechs",0xFFFFE586,{if(slot<=6)20 else 0}),
    IVY("Ivy","Keimling","+20 auf Stufe 1 und 2",0xFF9DEDA4,{if(level<=2)20 else 0}),
    JO("Jo","Kurier","+30 je Einfachauswahl",0xFFFFADCE,{if(single)30 else 0}),
    DOT("Dot","Signalqualle","+40 für Mehrfachwahl, sonst +5",0xFFABCAFF,{if(multi)40 else 5}),
    UMA("Uma","Taktgeberin","+35 in der Wellenmitte",0xFFFFC884,{if(pos==2)35 else 0}),
    BO("Bo","Bücherwal","+40 pro perfekter Welle",0xFF89E6E0,{if(perfect)40 else 0})
}

enum class Gate(val goal: String, val prize: Int) {
    TWO("Zwei Treffer",300), PAIR("Zwei Treffer in Folge",350),
    END("Letzte Frage und eine weitere",350), EDGES("Erste und letzte Frage",400),
    ALL("Alle drei Fragen",500);
    fun passed(mask: Int) = when(this) {
        TWO -> mask.countOneBits()>=2
        PAIR -> (mask and (mask shl 1))!=0
        END -> mask and 4!=0 && mask.countOneBits()>=2
        EDGES -> mask and 5==5
        ALL -> mask==7
    }
}
enum class Boss(val title: String, val gate: Gate, val pattern: String, val color: Long) {
    VORTEX("Strudel",Gate.TWO,"TMT",0xFFFFBAA3),
    SHELL("Panzerperle",Gate.PAIR,"STM",0xFFFFD7E9),
    RAY("Mantaris",Gate.END,"TST",0xFFA8EEFF),
    CORAL("Korallenkönig",Gate.EDGES,"MTS",0xFFFF8EAB),
    KRAKEN("Krakora",Gate.ALL,"STT",0xFFD3AAFF),
    CACHE("Puffergeist",Gate.TWO,"SMT",0xFF9FEBCE),
    PIXEL("Pixelfehler",Gate.PAIR,"MSM",0xFFFFDB65),
    ROOT("Rootbert",Gate.END,"MTT",0xFF89EE98),
    LOOP("Endlosschleife",Gate.EDGES,"TMS",0xFFA5D7FF),
    GLITCH("Glitch",Gate.ALL,"TMM",0xFFB9BBFF),
    ABACUS("Ziffernzahn",Gate.TWO,"SNT",0xFFFFD588),
    FRACTAL("Fraktalia",Gate.PAIR,"NTM",0xFFB6A1FF),
    PI("Pi-Rat",Gate.END,"STN",0xFFFFA580),
    DELTA("Delta",Gate.EDGES,"NTN",0xFF88E2DA),
    ZERO("Nullpunkt",Gate.ALL,"MNT",0xFFC5DBFF),
    INK("Tintenklecks",Gate.TWO,"TTM",0xFFCEA6FF),
    FOLD("Papierdrache",Gate.PAIR,"TTS",0xFFFFB49E),
    BOOK("Buchriese",Gate.END,"TTT",0xFFABDCFF),
    QUILL("Federkrone",Gate.EDGES,"MTM",0xFFFFD4E8),
    RUNE("Runenhüter",Gate.ALL,"TNT",0xFFBDEA84),
    COMET("Kometino",Gate.TWO,"MNS",0xFFFFB667),
    TWIN("Doppelstern",Gate.PAIR,"TNM",0xFF95EDE5),
    MOON("Mondsichel",Gate.END,"TSM",0xFFF9E0FF),
    SUN("Sonnensturm",Gate.EDGES,"MNM",0xFFFFDC63),
    VOID("Singularität",Gate.ALL,"NMT",0xFFC6AEFF);

    val mastery get() = Mastery.entries[ordinal]
    val zone get() = zones[ordinal/5]
    val finale = pattern.map {
        when (it) {
            'T' -> Format.TERM
            'S' -> Format.SINGLE
            'N' -> Format.NUMBER
            else -> Format.MULTI
        }
    }
    companion object { val zones=listOf("Korallenriff","Datenstrom","Zahlenmeer","Bibliothek","Sternensee") }
}
// Optional mastery goals reward recall across the entire ride. A star is purely cosmetic.
// Masks refer to correct answers (not shielded mistakes or points) and work on any catalog.
enum class Mastery(val goal: String, val meets: (Int) -> Boolean) {
    SURF("Drei Treffer im Fragenhagel",{ it and 0x038==0x038 }),
    PEARLS("Mindestens zwei Treffer in jeder Welle",{ mask -> (0..3).all { block(mask,it)>=2 } }),
    WINGS("Frage 1, 3, 10 und 12 lösen",{ it and 0xA05==0xA05 }),
    KING("Die letzte Frage jeder Welle lösen",{ it and 0x924==0x924 }),
    ARMS("Acht Fragen in Folge richtig",{ runOf(it,8) }),

    STORAGE("Vier Treffer unter den ersten fünf Fragen",{ (it and 31).countOneBits()>=4 }),
    PAIRS("In jeder Welle zwei Treffer in Folge",{ mask -> (0..3).all { Gate.PAIR.passed((mask ushr (it*3)) and 7) } }),
    ROOTS("Die erste Frage jeder Welle lösen",{ it and 0x249==0x249 }),
    LOOP("Die erste Frage und die letzten vier lösen",{ it and 0xF01==0xF01 }),
    BUG("Höchstens ein Fehler im Lauf",{ it.countOneBits()>=11 }),

    SUM("Neun Treffer im Lauf",{ it.countOneBits()>=9 }),
    FRACTAL("Zwei fehlerfreie Wellen hintereinander",{ mask -> (0..2).any { ((mask ushr (3*it)) and 63)==63 } }),
    CIRCLE("Die mittlere Frage jeder Welle lösen",{ it and 0x492==0x492 }),
    TRIANGLE("In den ersten drei Wellen je zwei Treffer oder mehr",{ mask -> (0..2).all {block(mask,it)>=2} }),
    ZERO("Alle zwölf Fragen lösen",{it==4095}),

    BLACK("Den Tauchgang fehlerfrei schaffen",{ block(it,2)==3 }),
    FOLD("Fünf der ersten sechs Fragen lösen",{ (it and 63).countOneBits()>=5 }),
    TOMES("Sieben Treffer vor dem Finale",{ (it and 511).countOneBits()>=7 }),
    WRITE("Alle ungeraden Fragen lösen",{ it and 0x555==0x555 }),
    CODE("Alle geraden Fragen lösen",{ it and 0xAAA==0xAAA }),

    TAIL("Die letzten fünf Fragen lösen",{ it and 0xF80==0xF80 }),
    TWIN("Zwei beliebige Wellen fehlerfrei schaffen",{ mask -> (0..3).count {block(mask,it)==3}>=2 }),
    NIGHT("Fünf der letzten sechs Fragen lösen",{ (it ushr 6).countOneBits()>=5 }),
    SUN("Erste und letzte Welle fehlerfrei schaffen",{ it and 0xE07==0xE07 }),
    GRAVITY("Drei fehlerfreie Wellen schaffen",{ mask -> (0..3).count {block(mask,it)==3}>=3 })
}

private fun block(bits:Int, wave:Int) = ((bits ushr (3*wave)) and 7).countOneBits()
private fun runOf(bits:Int,length:Int):Boolean {
    var consecutive=bits
    repeat(length-1) { consecutive=consecutive and (consecutive ushr 1) }
    return consecutive!=0
}
