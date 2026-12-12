package de.tomczyk.quiz

// One snapshot per hit. Time, joker points and self-assessments never affect the answer.
class Beat(val cards: List<Card>, val i: Int, val bits: Int, val s: Int, val rescue: Boolean,
           val bonusA: Int = 0, val bonusB: Int = 0, val slain: Boolean = false, val pickedAt: Int = 3,
           voyageWave:Int=0, voyageBoss:Boolean=false, written:Boolean=false) {
    val wave = i / 3 + 1
    val pos = i % 3 + 1
    val slot = i + 1 + (voyageWave-1).coerceAtLeast(0)*3
    val n = bits.countOneBits()
    val w = (bits ushr (i/3*3)).countOneBits()
    val card = cards[i]
    val prev = cards.getOrNull(i-1)
    val kind = card.format
    val term = kind == Format.TERM
    val number = kind == Format.NUMBER
    val single = kind == Format.SINGLE
    val multi = kind == Format.MULTI
    val typed = term || number || written
    val level = card.difficulty
    val switched = prev != null && kind != prev.format
    val change = prev != null && card.subject != prev.subject
    val finale = i >= 9 || voyageBoss
    val block get() = n - w
    fun hitAgo(diff: Int) = i>=diff && bits and (1 shl (i-diff)) != 0
    fun count(start: Int, end: Int) = ((bits ushr start) and ((1 shl (end-start))-1)).countOneBits()
    inline fun matching(test: (Card) -> Boolean): Int {
        var count=0
        for(j in 0..i) if(bits and (1 shl j)!=0 && test(cards[j])) count++
        return count
    }
    val distinctSubjects get() = (0..i).filter { hitAgo(i-it) }.map { cards[it].subject }.distinct().size
    val distinctTypes get() = (0..i).filter { hitAgo(i-it) }.map { cards[it].format }.distinct().size
    val perfect get() = pos==3 && w==3
    val repeatType get() = matching { it.format == kind }
    val repeatSubject get() = matching { it.subject == card.subject }
    val perfectBefore get() = (0 until wave-1).count { count(it*3,it*3+3)==3 }
}
enum class Family(val title: String) {
    FLOW("Serien"), MARK("Takt"), STUDY("Wissen"), DIVE("Tiefe"), MAP("Kurs"),
    TEAM("Verbindungen"), VAULT("Vorrat"), MAGIC("Wunder"), CROWN("Finale")
}
enum class Power(val title: String, val rule: String, val symbol: String, val grant: Beat.() -> Int) {
    // Serien
    CREST("Wellenkamm","+50 ab dem zweiten Treffer in Serie.","M2 14Q8 2 14 12T22 10M5 19q5-6 10-1",{if(s>=2)50 else 0}),
    RIP("Sog","+65 ab dem vierten Treffer in Serie.","M22 10Q18 0 8 4T4 19Q18 26 19 14Q19 7 11 8T12 15",{if(s>=4)65 else 0}),
    BUOY("Rettungsring","Deine Serie übersteht den ersten Fehler je Welle. +15 pro Treffer, nach Rettung +35.","M12 2a10 10 0 1 1 0 20 10 10 0 1 1 0-20M12 8a4 4 0 1 1 0 8 4 4 0 1 1 0-8M5 5l4 4m6 6 4 4M5 19l4-4m6-6 4-4",{if(rescue)35 else 15}),
    KITE("Lenkdrache","+15 pro aktuellem Serientreffer, bis +75.","M12 2 21 9 12 18 3 9ZM12 2v16q-5 5-9 2M4 9h16",{15*minOf(s,5)}),
    TURBO("Impuls","+90 ab sechs Treffern in Serie.","M4 4l8 8-8 8m9-16 8 8-8 8",{if(s>=6)90 else 0}),
    STAIRS("Treppe","+20 pro vollem Trefferpaar in Serie, bis +80.","M2 20h20V4h-7v6H9v5H2Z",{minOf(4,s/2)*20}),
    TWIN("Zwillinge","+65 für eine laufende Serie ab zwei Treffern bei gerader Fragennummer.","M9 4a8 8 0 1 0 0 16M15 4a8 8 0 1 1 0 16M9 4q12 8 0 16M15 4Q3 12 15 20",{if(s>=2 && slot%2==0)65 else 0}),
    OCTAVE("Oktave","+35 pro Treffer, ab acht in Serie +65.","M6 17V6L19 3v11M6 17a3 3 0 1 1-3-3h3M19 14a3 3 0 1 1-3-3h3",{if(s>=8)65 else 35}),
    RELAY("Staffel","+90 auf den Wellenstart, wenn deine Serie läuft.","M2 18l7-7 4 4 8-9M14 6h7v7",{if(pos==1 && s>=2)90 else 0}),
    FLAME("Leuchtfeuer","+50 in Serie und weitere 20 bei einem Fachwechsel.","M12 2Q14 8 6 12Q2 21 12 22Q23 21 19 10L15 13Q18 6 12 2Z",{if(s>=2)50+if(change)20 else 0 else 0}),
    SLING("Katapult","+105 bei einer Serie ab drei zum Wellenende.","M4 3l8 11 8-11M12 14v8M4 4q8 9 16 0M12 2v2",{if(pos==3 && s>=3)105 else 0}),
    TRIAD("Dreiklang","+65 für eine Serie ab drei Treffern bei einem Typwechsel.","M12 3 3 20h18ZM12 10l-3 6h6Z",{if(s>=3 && switched)65 else 0}),

    // Takt
    FOAM("Gischt","+40 zum Start. Je +40 für weitere Treffer, wenn die erste Frage der Welle saß.","M2 16q4-6 10 0t10 0M7 3a3 3 0 1 0 0 6 3 3 0 1 0 0-6M17 7v3m-1-2h3",{if(hitAgo(pos-1))40 else 0}),
    SURGE("Springflut","+150 für eine fehlerfreie Welle.","M2 19Q8 0 21 7Q11 10 20 19Q16 22 12 19T2 19Z",{if(perfect)150 else 0}),
    START("Startflagge","+105 für die erste Frage einer Welle.","M5 22V3l15 4-15 5",{if(pos==1)105 else 0}),
    CORE("Kern","+115 für die mittlere Frage.","M3 5h18M3 19h18M4 12h16M9 9l-3 3 3 3m6-6 3 3-3 3",{if(pos==2)115 else 0}),
    ANCHOR("Anker","+110 für die letzte Frage einer Welle.","M12 3a3 3 0 1 0 0 6 3 3 0 1 0 0-6M12 9v12M3 14q9 14 18 0M3 18v-4h4m10 0h4v4",{if(pos==3)110 else 0}),
    CAT("Katamaran","+50 für die erste und dritte Frage.","M2 16h20l-4 5H6ZM11 4v9H4ZM14 6v7h6Z",{if(pos!=2)50 else 0}),
    TICK("Metronom","+65 für Fragen mit gerader Nummer im Lauf.","M9 3h6l6 18H3ZM12 17l-7-10M9 13l-2 2",{if(slot%2==0)65 else 0}),
    TOCK("Pendel","+75 für Fragen mit ungerader Nummer im Lauf.","M4 3h16M12 3l6 12M18 15a3 3 0 1 1-3 3M5 10q-3 5 1 9",{if(slot%2==1)75 else 0}),
    DUET("Duett","+65 ab dem zweiten Treffer einer Welle.","M3 7h18M3 17h18M7 4v6m10 4v6",{if(w>=2)65 else 0}),
    RHYTHM("Rhythmus","+20, +40 oder +60 je nach Position in der Welle.","M2 12h4l3-9 5 18 3-9h5",{pos*20}),
    FADE("Rücklauf","+65, +35 oder +15 je nach Position in der Welle.","M5 4v16M20 5 9 12l11 7Z",{when(pos){1->65;2->35;else->15}}),
    GAP("Brückenbogen","+150, wenn die erste und dritte Frage einer Welle sitzen.","M2 17Q12-5 22 17M3 17h18M6 12v5m12-5v5M12 7v10",{if(pos==3 && hitAgo(2))150 else 0}),

    // Wissen
    DIVE("Tiefgang","+45 für eingegebene Begriffe und Rechnungen.","M3 5h18M12 8v13m-7-7 7 7 7-7",{if(typed)45 else 0}),
    LEX("Lexikon","+65 für Fachbegriffe.","M3 5q6-2 9 2 3-4 9-2v14q-5-2-9 2-4-4-9-2ZM12 7v14M6 9h2m8 0h2",{if(term)65 else 0}),
    ABACUS("Rechenschieber","+185 für eine richtige Rechnung.","M3 4v16M21 4v16M3 8h18M3 16h18M7 6v4m4-4v4m6 4v4",{if(number)185 else 0}),
    TALLY("Stimmzettel","+60 für Auswahlfragen.","M4 4h16v16H4ZM8 12l3 3 6-7",{if(!typed)60 else 0}),
    FLOCK("Schwarm","+120 für Mehrfachauswahl.","M2 8q5-6 10 0-5 6-10 0ZM12 15q5-6 10 0-5 6-10 0ZM14 6l4-3m-8 15-4 3",{if(multi)120 else 0}),
    PIN("Stecknadel","+105 für Einfachauswahl.","M9 3h6v6l4 5H5l4-5ZM12 14v8",{if(single)105 else 0}),
    TIDE("Gezeiten","+45 bei einem Wechsel des Fragetyps.","M2 8h19l-5-5M22 16H3l5 5",{if(switched)45 else 0}),
    MIRROR("Spiegel","+100 für den gleichen Fragetyp wie zuvor.","M10 4 2 12l8 8ZM14 4l8 8-8 8Z",{if(!switched)100 else 0}),
    KEY("Tastenkappe","+70, wenn du nach einer Auswahlfrage etwas eingibst.","M2 5h20v14H2ZM6 10h1m4 0h1m4 0h1M7 15h10",{if(typed && prev?.options?.isNotEmpty()==true)70 else 0}),
    LADDER("Leiter","+70, wenn die Schwierigkeit steigt.","M6 2v20M18 2v20M6 6h12M6 12h12M6 18h12",{if(level>(prev?.difficulty?:5))70 else 0}),
    FEATHER("Feder","+65 für Aufgaben der Stufen 1 und 2.","M3 21 17 7M7 17Q2 4 18 3Q23 16 7 17Z",{if(level<=2)65 else 0}),
    PEAK("Gipfel","+50 ab Schwierigkeitsstufe 3.","M2 20 12 3l10 17ZM7 12l4 2 3-3 4 2",{if(level>=3)50 else 0}),
// Tiefe
    CURRENT("Rückenwind","+35 für jeden Treffer.","M2 8h12q4-6-2-5M4 12h15q5-1 1-5M3 16h10q5 5-2 5",{35}),
    SHELL("Muschel","+25 für einen Treffer und +15 pro Schwierigkeitsstufe über 1.","M10 21Q-5 9 9 4Q20 0 22 12L14 21ZM6 9l5 8M12 5v12M18 9l-5 8",{10+15*level}),
    TORCH("Tauchlampe","+80 für eine Eingabe ab Stufe 3.","M3 8h9l5-4v16l-5-4H3ZM20 7l2-2m-2 7h2m-2 5 2 2",{if(typed && level>=3)80 else 0}),
    ORCA("Orca","+95 für eine Auswahl ab Stufe 3.","M2 14q3-7 11-7l-2-4q6 0 7 6l4 4Q16 23 2 14ZM7 12h1m5 3 4-2",{if(!typed && level>=3)95 else 0}),
    LENS("Lupe","+110 für Zahlen oder ab Stufe 3.","M10 3a7 7 0 1 1 0 14 7 7 0 1 1 0-14M15 15l6 6M7 10q0-3 3-3",{if(number || level>=3)110 else 0}),
    SLOPE("Gleitflug","+95, wenn die Schwierigkeit sinkt.","M2 5l20 7-20 7 5-7ZM7 12h14",{if(level<(prev?.difficulty?:0))95 else 0}),
    REEF("Riff","+75 für zwei gleich schwere Fragen hintereinander. Beide müssen sitzen.","M12 21V4M3 8v4q0 4 9 4m9-10v4q0 3-9 3M7 3v6q0 2 5 2",{if(hitAgo(1)&&level==prev?.difficulty)75 else 0}),
    EEL("Zitteraal","+65 für lange Fragen ab 70 Zeichen.","M2 16q0-6 7-4t7-4q0-6 6-4M7 21l4-5 4 3 6-6",{if(card.prompt.length>=70)65 else 0}),
    PEARL("Perle","+55 für kurze Fragen unter 70 Zeichen.","M12 4a8 8 0 1 1 0 16 8 8 0 1 1 0-16M7 11q1-4 5-4M18 17l3 3",{if(card.prompt.length<70)55 else 0}),
    SAND("Sanduhr","+25 pro richtiger Antwortoption bei Mehrfachauswahl, sonst +20.","M5 3h14M5 21h14M7 3q0 7 5 9-5 2-5 9m10 0q0-7-5-9 5-2 5-9M9 17h6",{if(multi)25*card.options.count { it.correct } else 20}),
    QUILL("Tintenfisch","+95 für Begriffe mit mindestens acht Zeichen.","M7 14Q1 3 12 3t5 11Q12 11 7 14ZM7 14q0 5-4 6m14-6q0 5 4 6m-9-7v9",{if(term && card.solution.length>=8)95 else 0}),
    MINI("Kiesel","+75 für Begriffe mit höchstens sieben Zeichen.","M4 9q6-10 14-4t1 14Q0 24 4 9ZM9 11l3-3",{if(term && card.solution.length<8)75 else 0}),

    // Kurs
    ATLAS("Seekarte","+40 bei einem Fachwechsel.","M3 5l6-2 6 3 6-2v15l-6 2-6-3-6 2ZM9 3v15m6-12v15",{if(change)40 else 0}),
    HARBOR("Heimathafen","+105 beim gleichen Fach wie zuvor.","M3 10l9-7 9 7M5 9v8m14-8v8M9 17v-6h6v6M2 20q4-3 10 0t10 0",{if(!change)105 else 0}),
    PATH("Pfadfinder","+55, wenn Fach und Fragetyp zugleich wechseln.","M2 20l5-5 4 1 7-9M14 4h7v7M4 4l4 4m-4 0 4-4",{if(change&&switched)55 else 0}),
    ISLAND("Neuland","+110 für die erste Frage jedes Fachs im Lauf.","M2 20q10-8 20 0M11 16l2-10M5 8q5-6 8-2 6-4 8 4M13 6l5 6",{if((0 until i).none{cards[it].subject==card.subject})110 else 0}),
    LOG("Logbuch","+55, wenn du in diesem Fach schon einen Treffer hattest.","M5 3h15v18H5ZM3 8h4m-4 8h4M10 9h6m-6 5h4",{if(repeatSubject>=2)55 else 0}),
    CAMPUS("Campus","+15 pro gelöstem Fach, bis +60 je Treffer.","M2 9l10-6 10 6ZM5 12v6m7-6v6m7-6v6M2 21h20",{15*minOf(4,distinctSubjects)}),
    TICKET("Fahrkarte","+60, wenn zwei verschiedene Fächer in Folge sitzen.","M3 5h18v5q-5 2 0 4v5H3v-5q5-2 0-4ZM13 6v3m0 4v4",{if(hitAgo(1)&&change)60 else 0}),
    COMPASS("Kompass","+125, wenn das erste Fach wiederkommt oder die Frage eine Lücke hat.","M12 2a10 10 0 1 1 0 20 10 10 0 1 1 0-20M16 7l-2 7-6 3 2-7Z",{if(term || card.subject==cards.first().subject)125 else 0}),
    ORBIT("Umlaufbahn","+120, wenn Fach oder Fragetyp von vor zwei Fragen wiederkommt.","M18 12a6 6 0 1 1-12 0 6 6 0 1 1 12 0M6 10Q-6 26 15 15T18 8",{if(i>=2 && (card.subject==cards[i-2].subject || kind==cards[i-2].format))120 else 0}),
    GLOBE("Globus","+55 ab vier gelösten Fächern.","M2 12h20M12 2a10 10 0 1 1 0 20 10 10 0 1 1 0-20M12 2q-10 10 0 20 10-10 0-20",{if(distinctSubjects>=4)55 else 0}),
    WANDER("Wanderbuch","+90 für die erste Frage jedes Typs im Lauf.","M3 5l6-2h10v15H9l-6 3ZM9 3v15M12 11l2 2 3-5",{if((0 until i).none{cards[it].format==kind})90 else 0}),
    STAR("Sternkarte","+130 am Ende einer Welle mit drei verschiedenen Fächern.","M12 2l2 7 8 1-6 5 2 7-6-4-6 4 2-7-6-5 8-1Z",{if(pos==3 && (i-2..i).map{cards[it].subject}.distinct().size==3)130 else 0}),

    // Verbindungen
    LINK("Kettenglied","+60 für zwei verschiedene Fragetypen in Folge, beide richtig.","M9 6C3 0-2 10 7 15l5-5m3 8c6 6 11-4 2-9l-5 5M8 16l8-8",{if(hitAgo(1)&&switched)60 else 0}),
    FLIP("Umschalter","+70 beim Wechsel zwischen Tippen und Auswählen.","M7 6h10a6 6 0 1 1 0 12H7A6 6 0 1 1 7 6ZM9 9a3 3 0 1 1 0 6 3 3 0 1 1 0-6",{if((prev?.options?.isEmpty()==true)!=typed)70 else 0}),
    PRISM("Prisma","+55, sobald du drei Fragetypen gelöst hast.","M2 18 12 3l10 15ZM2 9l12 5 8-6m-8 6 8-2",{if(distinctTypes>=3)55 else 0}),
    MENTOR("Mentor","+60 ab deinem dritten Treffer pro Fragetyp.","M2 8l10-5 10 5-10 5ZM6 11v6q6 6 12 0v-6m4-3v8",{if(repeatType>=3)60 else 0}),
    TRIO("Dreimast","+130 beim dritten Treffer, falls die Fragetypen der Welle alle verschieden sind.","M2 18h20l-3 3H5ZM6 15V6m6 9V2m6 13V6",{if(perfect && (i-2..i).map{cards[it].format}.distinct().size==3)130 else 0}),
    CABLE("Datenkabel","+65, wenn auch die Frage davor und die davor richtig waren.","M8 3v5m8-5v5M5 8h14v4a7 7 0 0 1-14 0ZM12 19v3",{if(hitAgo(1)&&hitAgo(2))65 else 0}),
    WINDOW("Fenster","+50 ab zwei Treffern unter den letzten drei Fragen.","M3 3h18v18H3ZM3 12h18M12 3v18",{if(hitAgo(1)||hitAgo(2))50 else 0}),
    RING("Jahresring","+55, wenn dieselbe Position in der vorigen Welle saß.","M12 2q10 1 10 10T12 22 2 12 12 2M12 7a5 5 0 1 0 0 10 5 5 0 1 0 0-10M12 12l8-8",{if(hitAgo(3))55 else 0}),
    THREAD("Faden","+80 für die gleiche Position wie in der ersten Welle, wenn beide sitzen.","M5 2l14 20M6 5q-5 7 5 9t7-9Q13 1 4 17",{if(bits and (1 shl(pos-1))!=0)80 else 0}),
    SHUTTLE("Webschiffchen","+65, wenn auch die Frage vor zwei Positionen richtig war.","M2 12Q12-3 22 12 12 27 2 12ZM9 12h6",{if(hitAgo(2))65 else 0}),
    CHORD("Akkord","+70 pro Treffer nach einer perfekten Welle.","M5 5v12m7-14v14m7-12v12M2 17h6m1 3h6m1-3h6",{if(i>=3 && count(i-pos-2,i-pos+1)==3)70 else 0}),
    MESH("Netz","+90, wenn dieselbe Position in beiden vorigen Wellen saß.","M3 3h18v18H3ZM3 9h18M3 15h18M9 3v18M15 3v18",{if(hitAgo(3)&&hitAgo(6))90 else 0}),
// Vorrat
    BANK("Sparglas","+5 pro Treffer im bisherigen Lauf, auch für den aktuellen.","M5 4h14M7 4v4q-5 5-2 12h14q3-7-2-12V4M9 14h6m-3-3v6",{5*n}),
    DIAL("Zählwerk","+65 ab dem sechsten Treffer.","M2 14a10 10 0 0 1 20 0M5 18h14M12 14l5-6M6 9l2 2",{if(n>=6)65 else 0}),
    NINE("Neunter Planet","+105 ab neun richtigen Antworten.","M16 10a6 6 0 1 1-12 0 6 6 0 1 1 12 0M16 9q0 12-10 12m14-18v4m-2-2h4",{if(n>=9)105 else 0}),
    BARREL("Fass","+10 je Treffer aus früheren Wellen.","M6 3h12q4 9 0 18H6Q2 12 6 3ZM4 8h16M4 16h16M12 4v16",{10*block}),
    LOOT("Schatztruhe","+45 je früherer perfekter Welle pro Treffer.","M3 9q0-5 5-5h8q5 0 5 5v11H3ZM3 10h18M10 10v5h4v-5",{45*perfectBefore}),
    CROWN("Diadem","+100 pro Treffer im Finale, wenn du zuvor mindestens sechs Treffer hattest.","M3 6l5 5 4-8 4 8 5-5-2 12H5ZM6 21h12",{if(finale && block>=6)100 else 0}),
    NET("Kescher","+40 für die zweite und +90 für die dritte richtige Antwort der Welle.","M8 16q-10-10 3-13Q25 2 20 14q-4 8-12 2Zm1 0-6 6M8 8l8 6M9 14l6-7",{when(w){2->40;3->90;else->0}}),
    BATTERY("Akku","+20 pro Treffer in der aktuellen Welle.","M2 6h17v12H2ZM22 10v4M6 10v4m4-4v4m4-4v4",{20*w}),
    BOOK("Sammelband","+10 je bisher gelöstem Begriff, bis +60 pro Treffer.","M4 4h4v16H4Zm7 0v16m3-15 4-1 4 15-4 1Z",{10*minOf(6,matching{it.format==Format.TERM})}),
    CHALK("Kreide","+15 je gelöstem Fragetyp pro Treffer.","M3 16 15 4l5 5L8 21H3ZM12 7l5 5M13 21h9",{15*distinctTypes}),
    SCALE("Waage","+60 ab je zwei Treffern mit Eingabe und mit Auswahl.","M12 3v18M4 6h16M5 6l-3 9h6ZM19 6l-3 9h6ZM8 21h8",{if(matching{it.options.isEmpty()}>=2 && matching{it.options.isNotEmpty()}>=2)60 else 0}),
    INK("Tintenfass","+20 pro gelöster schwerer Frage ab Stufe 3, maximal +80 je Treffer.","M7 5h10M9 5v4l-5 5v6h16v-6l-5-5V5M5 14h14",{20*minOf(4,matching{it.difficulty>=3})}),

    // Wunder
    GLOW("Glühwürmchen","+90 für die ersten zwei Fragen nach der Wahl, danach +25.","M9 8q-8-4-6 5l6 2m6-7q8-4 6 5l-6 2M9 12q3-12 6 0v5q-3 6-6 0ZM9 15h6",{if(i-pickedAt<2)90 else 25}),
    TRAIN("Nachtzug","+15 zunächst. Nach der nächsten Welle +60 pro Treffer.","M5 17V5q7-4 14 0v12ZM6 10h12M7 14h1m8 0h1M8 17l-3 4m11-4 3 4",{if(i-pickedAt>=3)60 else 15}),
    LUCK("Kleeblatt","+135 für Frage 4, 8 und 12.","M12 12Q-2 14 5 5 13-1 12 12 11-2 19 5 26 14 12 12 25 12 19 19 11 26 12 12 12 24 5 19-2 11 12 12",{if(slot%4==0)135 else 0}),
    PRIME("Primzahl","+80 für die Fragen 5, 7 und 11.","M4 3h16L9 21M8 12h10",{if(slot==5||slot==7||slot==11)80 else 0}),
    SUNRISE("Sonnenaufgang","+55 für Welle zwei und drei, +15 im Finale.","M2 16h20M6 16a6 6 0 0 1 12 0M12 2v4M3 6l3 3m15-3-3 3M5 20h14",{if(finale)15 else 55}),
    MOON("Mondsichel","+20 vor dem Finale, +70 im Finale.","M19 18Q5 21 9 3Q-3 9 6 19 13 25 19 18ZM17 4v7m-3-4h6",{if(finale)70 else 20}),
    PIPE("Periskop","+75 für die letzten vier Fragen.","M7 21V8q0-5 5-5h8v6h-6v12ZM4 15h13",{if(slot>=9)75 else 0}),
    SAIL("Segel","+25, mit einer Serie aus drei Treffern +50, ab sechs +75.","M12 3V16H3ZM15 8v8h6ZM3 19q5 3 18 0",{when{ s>=6->75;s>=3->50;else->25 }}),
    WHEEL("Steuerrad","+55 beim Start und in der Mitte jeder Welle.","M5 12a7 7 0 1 0 14 0 7 7 0 1 0-14 0M12 2v20M2 12h20M5 5l14 14m0-14L5 19",{if(pos<=2)55 else 0}),
    DRUM("Trommel","+60 in der Mitte und am Ende einer Welle.","M3 9h18v10H3ZM3 9l4 10 5-10 5 10 4-10M4 2l6 4m10-4-6 4",{if(pos>=2)60 else 0}),
    KNOT("Seemannsknoten","+70 für einen Treffer direkt nach einem Treffer im selben Fach oder Typ.","M3 5q8-5 13 8t5 6M3 19q8 5 13-8t5-6M6 6l11 12M6 18 17 6",{if(hitAgo(1)&&(!change||!switched))70 else 0}),
    ORIGAMI("Papierboot","+120 zum Start nach Treffern am Anfang und Ende der vorigen Welle.","M2 12h20l-5 8H7ZM6 12l6-9 6 9M12 3v9",{if(pos==1 && hitAgo(1) && hitAgo(3))120 else 0}),

    // Finale
    ECHO("Echo","Verdoppelt die Boni deiner beiden anderen Joker im Finale.","M4 4q16 8 0 16M11 4q16 8 0 16M18 5q8 7 0 14",{bonusA+bonusB}),
    CORAL("Koralle","+70 je Treffer im Finale.","M12 22V2M4 5v6q0 3 8 3m8-7v8q0 3-8 3M8 4v4q0 2 4 2m4-7v7q0 3-4 3",{70}),
    NOVA("Supernova","+360 für drei richtige Antworten im Finale.","M12 2q2 9 10 10-9 1-10 10Q11 13 2 12 11 11 12 2ZM4 4l2 2m12 12 2 2",{if(perfect)360 else 0}),
    LASER("Leuchtspur","+120 pro Treffer, wenn beide anderen Joker gleichzeitig auslösen.","M2 18 22 6M4 6l5 3m6 6 5 3M12 2v4m0 12v4",{if(bonusA>0&&bonusB>0)120 else 0}),
    PALETTE("Farbtopf","+55 je anderem Joker, der bei diesem Treffer auslöst.","M3 9h15v6q0 6-6 6H9q-6 0-6-6ZM8 9l9-7 3 3-5 4M3 13q5 6 9 0t6 0",{(if(bonusA>0)55 else 0)+(if(bonusB>0)55 else 0)}),
    VICTOR("Siegel","+255 beim entscheidenden Treffer gegen den Boss.","M5 10a7 7 0 1 1 14 0 7 7 0 1 1-14 0M7 16l-1 6 6-3 6 3-1-6M9 10l2 2 4-4",{if(slain)255 else 0}),
    COMET("Komet","+180 für den letzten Treffer auf Frage 12.","M3 12l9-9M4 19 19 4M13 21l8-8M12 12q9-4 7 5-6 6-9 0Z",{if(pos==3)180 else 0}),
    PORTAL("Portal","+160 für die erste Bossfrage, danach +20 je Treffer.","M4 21V10a8 8 0 1 1 16 0v11M8 21V10a4 4 0 1 1 8 0v11",{if(pos==1)160 else 20}),
    HEART("Herzstück","+90 pro Treffer ab dem zweiten richtigen im Finale.","M12 21 4 13Q-2 3 7 3q3 0 5 4 2-4 5-4 9 0 3 10Z",{if(w>=2)90 else 0}),
    LIGHTNING("Doppelblitz","+100 auf zwei direkt aufeinanderfolgende Treffer im Finale. Zählt ab dem zweiten.","M10 2 3 13h6l-1 9 7-13h-5ZM19 4l-2 7h4l-6 10",{if(pos>=2&&hitAgo(1))100 else 0}),
    VAULT("Tresor","+110 ab zehn richtigen Antworten im gesamten Lauf.","M3 3h18v18H3ZM7 12a5 5 0 1 0 10 0 5 5 0 1 0-10 0M9 9l6 6m-6 0 6-6",{if(n>=10)110 else 0}),
    SUPERNODE("Verstärker","Verdreifacht im Finale den kleineren der beiden anderen Jokerboni.","M3 10h4v4H3ZM10 6h4v12h-4ZM17 2h4v20h-4Z",{minOf(bonusA,bonusB)*2});

    val family get() = Family.entries[ordinal/12]
}
