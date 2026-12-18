package de.ambivalenton.allgorithmus

import kotlin.random.Random

/**
 * Every system of a flight speaks one tongue: its planets carry names from the same language, written in the
 * same lettering. Real languages keep real words with their meaning, the catalogue teaches abbreviations of the
 * course, puns hide a term of the course, and two tongues are invented: a fantasy language and an alien script
 * that is drawn glyph by glyph.
 */
enum class Tongue(val title:String) {
    CATALOG("Sternkatalog"), PUN("Wortspiel"), EMOJI("Emoji"), LATIN("Latein"), GREEK("Altgriechisch"),
    NORSE("Altnordisch"), FINNISH("Finnisch"), JAPANESE("Japanisch"), HAWAIIAN("Hawaiisch"), SANSKRIT("Sanskrit"),
    SWAHILI("Swahili"), QUECHUA("Quechua"), ESPERANTO("Esperanto"), FANTASY("Fantasiesprache"), ALIEN("Alienschrift");
    /** The tongue draws its own glyphs instead of letters. */
    val drawn get()=this==ALIEN
}

/** A name as written, and what it means or where it comes from. */
data class Name(val text:String,val gloss:String="")

private fun words(s:String)=s.trim().split(";").map { it.trim() }.filter { it.isNotEmpty() }.map {
    val parts=it.split("|")
    Name(parts[0].trim(),parts.getOrElse(1){ "" }.trim())
}

/** Abbreviations of the course with their meaning, for catalogue designations such as "DSGVO-25 b". */
private val catalogue=words("""
    KDM|Kaufleute für Digitalisierungsmanagement; ERP|Enterprise Resource Planning; CRM|Customer-Relationship-Management;
    SQL|Structured Query Language; WLAN|Wireless Local Area Network; VPN|Virtual Private Network;
    RAID|Redundant Array of Independent Disks; DSGVO|Datenschutz-Grundverordnung; HGB|Handelsgesetzbuch;
    BGB|Bürgerliches Gesetzbuch; SLA|Service Level Agreement; KPI|Key Performance Indicator; ROI|Return on Investment;
    API|Application Programming Interface; UML|Unified Modeling Language; BPMN|Business Process Model and Notation;
    EPK|Ereignisgesteuerte Prozesskette; ITIL|IT Infrastructure Library; USV|unterbrechungsfreie Stromversorgung;
    DNS|Domain Name System; DHCP|Dynamic Host Configuration Protocol; JSON|JavaScript Object Notation;
    SaaS|Software as a Service; IaaS|Infrastructure as a Service; PDCA|Plan, Do, Check, Act; SWOT|Stärken, Schwächen, Chancen, Risiken;
    BYOD|Bring Your Own Device; NAS|Network Attached Storage; OKR|Objectives and Key Results; MVP|Minimum Viable Product;
    TCO|Total Cost of Ownership; EDI|Electronic Data Interchange; BSI|Bundesamt für Sicherheit in der Informationstechnik;
    ISMS|Informationssicherheits-Managementsystem; ETL|Extract, Transform, Load; KVP|kontinuierlicher Verbesserungsprozess
""")
/** Numbers with a story (ports, standards, years) and a few plain ones. */
private val catalogueNumbers=listOf(1,7,12,25,42,53,80,99,127,256,404,443,512,808,1024,2020,3306,8080,9001,27001)

/** German puns, each hiding a term of the course. */
private val puns=words("""
    Skontinent|Skonto; Zinseszinsel|Zinseszins; Firewallhalla|Firewall; Phishingen|Phishing; Rabattlantis|Rabatt;
    Incoterra|Incoterms; Routerra|Router; Pivotia|Pivot-Tabelle; Kanbanien|Kanban; Sprintopia|Sprint;
    Inventurion|Inventur; Patchwerk|Patch; Debuggia|Debugging; Lizenzia|Lizenz; Captchaon|CAPTCHA;
    Megabyteberg|Megabyte; Gutschriftien|Gutschrift; Tabellion|Tabelle; Ticketonien|Ticketsystem; Updatum|Update;
    Mahnstein|Mahnung; Agilantis|agiles Arbeiten; Skontopia|Skonto; Byteburg|Byte; WLANtis|WLAN; Bilanzo|Bilanz;
    Kassenova|Kassenbuch; Buchhalley|Buchhaltung; Sollara|Soll; Habenius|Haben; Cashiopeia|Cashflow;
    LANdung|LAN; Kostmos|Kosten; Excelion|Tabellenkalkulation; RAMbula|RAM; Cloudorado|Cloud;
    Backuparadies|Backup; Meilensteinia|Meilenstein; Kalkulon|Kalkulation; Bruttopia|Brutto; Nettuna|Netto;
    Prokurion|Prokura; Serverin|Server; Arbeitsspeicherland|Arbeitsspeicher; Pingonia|Ping; Subnetzia|Subnetz;
    Normalformia|Normalform; Joinopolis|JOIN; Kündigungsschutzia|Kündigungsschutz; Azubia|Ausbildung
""")

/** The emoji tongue: a symbol of the subject and a pun of its field. */
private val emoji:Map<Subject,Pair<String,List<Name>>> = mapOf(
    Subject.SICHERHEIT to ("🔒" to words("Passwortia|Passwort; Schlossberg|Zugriffsschutz; Captchaon|CAPTCHA; Firewallhalla|Firewall")),
    Subject.BWL to ("📈" to words("Renditia|Rendite; Bilanzo|Bilanz; Break-Even-Berg|Break-even-Point; Skontinent|Skonto")),
    Subject.BESCHAFFUNG to ("📦" to words("Lieferanta|Lieferant; Incoterra|Incoterms; Bestellheim|Bestellung; Rabattlantis|Rabatt")),
    Subject.PROZESSE to ("⚙\uFE0F" to words("Kaizenia|Kaizen; Ablaufingen|Ablauforganisation; Schnittstella|Schnittstelle; Workflowia|Workflow")),
    Subject.DIGITALISIERUNG to ("🚀" to words("Cloudorado|Cloud; Digitopia|Digitalisierung; Plattformia|Plattform; Streamingen|Streaming")),
    Subject.DATENANALYSE to ("📊" to words("Pivotia|Pivot-Tabelle; Median-Mond|Median; Diagrammatika|Diagramm; Ausreißerin|Ausreißer")),
    Subject.PROJEKTE to ("🗂\uFE0F" to words("Meilensteinia|Meilenstein; Sprintopia|Sprint; Kanbanien|Kanban; Gantt-Garten|Gantt-Diagramm")),
    Subject.ARBEITSPLATZ to ("☕" to words("Kaffeeküste|Pausenregel; Ergonomia|Ergonomie; Druckerstau|Drucker; Homeoffice Minor|Homeoffice")),
    Subject.NETZWERKE to ("📡" to words("Routerra|Router; Pingonia|Ping; WLANtis|WLAN; Subnetzia|Subnetz")),
    Subject.SOFTWARE to ("💾" to words("Debuggia|Debugging; Patchwerk|Patch; Compilon|Compiler; Lizenzia|Lizenz")),
    Subject.DATENBANKEN to ("🗄\uFE0F" to words("Tabellion|Tabelle; Joinopolis|JOIN; Normalformia|Normalform; Abfragon|Abfrage")),
    Subject.MARKETING to ("📣" to words("Reichweitia|Reichweite; Zielgruppia|Zielgruppe; Kampagnia|Kampagne; Markenstern|Marke")),
    Subject.WISO to ("⚖\uFE0F" to words("Tarifinsel|Tarifvertrag; Azubia|Ausbildung; Mitbestimmia|Mitbestimmung; Probezeit Prime|Probezeit"))
)

private val latin=words("""
    Lux Aeterna|ewiges Licht; Terra Nova|neues Land; Ignis|Feuer; Nox|Nacht; Vesper|Abendstern; Stella Maris|Meeresstern;
    Caelum|Himmel; Glacies|Eis; Ventus|Wind; Aurum|Gold; Umbra|Schatten; Lumen|Licht; Fortuna|Glück;
    Ultima Thule|der fernste Ort; Memoria|Gedächtnis; Repetitio|Wiederholung, die Mutter des Lernens; Scientia|Wissen;
    Per Aspera|durch das Raue zu den Sternen; Ad Astra|zu den Sternen; Nebula|Nebel; Aqua Vitae|Lebenswasser; Ferrum|Eisen
""")
private val greek=words("""
    Kairos|καιρός · der rechte Augenblick; Thalassa|θάλασσα · Meer; Eunoia|εύνοια · Wohlwollen; Ataraxia|αταραξία · Seelenruhe;
    Kosmos|κόσμος · Ordnung; Aither|αιθήρ · Himmelsluft; Mneme|μνήμη · Gedächtnis; Sophia|σοφία · Weisheit;
    Mathesis|μάθησις · das Lernen; Episteme|επιστήμη · Wissen; Paideia|παιδεία · Bildung; Heureka|εύρηκα · ich hab’s gefunden;
    Astron|άστρον · Stern; Selene|σελήνη · Mond; Pyr|πυρ · Feuer; Krystallos|κρύσταλλος · Eis; Nephele|νεφέλη · Wolke;
    Chronos|χρόνος · Zeit
""")
private val norse=words("""
    Breiðablik|weiter Glanz; Himinbjörg|Himmelsburg; Glaðsheimr|Heim der Freude; Ýdalir|Eibentäler; Niflheimr|Nebelwelt;
    Bifröst|schwankende Himmelsstraße; Gimlé|vor Feuer geschützt; Máni|Mond; Norðrljós|Nordlicht; Stjarna|Stern;
    Vetr|Winter; Snær|Schnee; Ský|Wolke; Eldr|Feuer; Íss|Eis; Fróðleikr|Wissen; Mímisbrunnr|Quelle der Weisheit
""")
private val finnish=words("""
    Revontuli|Nordlicht, wörtlich Fuchsfeuer; Kuutamo|Mondschein; Tähtitaivas|Sternenhimmel; Pakkanen|Frost; Hämärä|Dämmerung;
    Sisu|Beharrlichkeit; Lumi|Schnee; Ukkonen|Gewitter; Usva|Nebel; Kaamos|Polarnacht; Myrsky|Sturm; Aamurusko|Morgenröte;
    Sateenkaari|Regenbogen; Tunturi|Fjell; Jää|Eis; Tuli|Feuer; Kipinä|Funke; Taival|Wegstrecke; Oppi|Lehre
""")
private val japanese=words("""
    Hoshizora|星空 · Sternenhimmel; Tsukikage|月影 · Mondlicht; Komorebi|木漏れ日 · Sonnenlicht durch Blätter; Hanabi|花火 · Feuerwerk;
    Kaminari|雷 · Donner; Shizuku|雫 · Tropfen; Akatsuki|暁 · Morgendämmerung; Ginga|銀河 · Galaxie; Yūgure|夕暮れ · Abenddämmerung;
    Kumo|雲 · Wolke; Yuki|雪 · Schnee; Kōri|氷 · Eis; Hikari|光 · Licht; Nagareboshi|流れ星 · Sternschnuppe;
    Kaizen|改善 · stetige Verbesserung; Kanban|看板 · Signalkarte; Muda|無駄 · Verschwendung; Gemba|現場 · Ort des Geschehens;
    Poka-Yoke|ポカヨケ · Fehlervermeidung
""")
private val hawaiian=words("""
    Hōkū|Stern; Mahina|Mond; Ānuenue|Regenbogen; Makani|Wind; Nalu|Welle; Pāhoehoe|glatte Fladenlava; ʻAʻā|raue Brockenlava;
    Lani|Himmel; Ao|Tageslicht; Pō|Nacht; Ua|Regen; Kai|Meer; Hau|Eis und Schnee; Ahi|Feuer; Hōkūleʻa|Stern der Freude;
    Mauna|Berg; ʻImiloa|die weite Suche nach Wissen; ʻIke|Wissen; Moku|Insel
""")
private val sanskrit=words("""
    Ākāśa|Äther; Jyoti|Licht; Dhruva|Polarstern; Megha|Wolke; Hima|Schnee; Ananta|unendlich; Tārā|Stern; Prakāśa|Glanz;
    Ambara|Himmel; Vidyā|Wissen; Smṛti|Erinnerung; Abhyāsa|Übung; Nakṣatra|Gestirn; Candra|Mond; Pṛthivī|Erde;
    Vāyu|Wind; Ratna|Juwel; Agni|Feuer
""")
private val swahili=words("""
    Nyota|Stern; Mwezi|Mond; Upepo|Wind; Bahari|Meer; Mvua|Regen; Safari|Reise; Tumaini|Hoffnung; Radi|Donner;
    Theluji|Schnee; Dhahabu|Gold; Anga|Himmel; Kimbunga|Wirbelsturm; Elimu|Bildung; Akili|Verstand; Hekima|Weisheit;
    Juhudi|Fleiß; Moto|Feuer; Barafu|Eis; Kesho|morgen
""")
private val quechua=words("""
    Killa|Mond; Quyllur|Stern; Mayu|Fluss, auch die Milchstraße; Wayra|Wind; Para|Regen; Rit'i|Schnee; Sumaq|schön;
    Ch'aska|Morgenstern; Pacha|Welt und Zeit; Kuntur|Kondor; Yachay|Wissen, Lernen; Rumi|Stein; Nina|Feuer; Unu|Wasser;
    Urpi|Taube; Illari|Morgenglanz
""")
private val esperanto=words("""
    Stelaro|Sternbild; Lumturo|Leuchtturm; Ĉielarko|Regenbogen; Steleto|Sternchen; Brilo|Glanz; Neĝero|Schneeflocke;
    Fajrero|Funke; Ĝojo|Freude; Vojaĝo|Reise; Senfino|Unendlichkeit; Scio|Wissen; Memoro|Gedächtnis; Kometo|Komet;
    Nebulozo|Nebelfleck; Lernemo|Lernlust; Glacio|Eis; Fulmo|Blitz
""")

/** Titles of emoji systems. */
private val emojiTitles=words("✨ Emojiversum|Emoji · ein System voller Symbole; 🌈 Kunterbunt-Nebel|Emoji · ein System voller Symbole; 🎉 Partikelparty|Emoji · ein System voller Symbole")

/** Names of the galaxy in the tongue of the system, for its title. */
private val galaxies=mapOf(
    Tongue.LATIN to Name("Via Lactea","Milchstraße"), Tongue.GREEK to Name("Galaxias Kyklos","γαλαξίας κύκλος · Milchstraßenkreis"),
    Tongue.NORSE to Name("Vetrarbraut","Milchstraße, wörtlich Winterstraße"), Tongue.FINNISH to Name("Linnunrata","Milchstraße, wörtlich Vogelweg"),
    Tongue.JAPANESE to Name("Amanogawa","天の川 · Milchstraße, wörtlich Himmelsfluss"), Tongue.HAWAIIAN to Name("Hōkūpaʻa","Polarstern, der feste Stern"),
    Tongue.SANSKRIT to Name("Ākāśagaṅgā","Milchstraße, wörtlich Himmelsganges"), Tongue.SWAHILI to Name("Safari ya Nyota","Sternenreise"),
    Tongue.QUECHUA to Name("Hatun Mayu","großer Fluss, die Milchstraße"), Tongue.ESPERANTO to Name("Lakta Vojo","Milchstraße")
)

private val realWords=mapOf(Tongue.LATIN to latin,Tongue.GREEK to greek,Tongue.NORSE to norse,Tongue.FINNISH to finnish,
    Tongue.JAPANESE to japanese,Tongue.HAWAIIAN to hawaiian,Tongue.SANSKRIT to sanskrit,Tongue.SWAHILI to swahili,
    Tongue.QUECHUA to quechua,Tongue.ESPERANTO to esperanto)

/** Soft invented syllables with diacritics for the fantasy tongue. */
private val softOnset=listOf("","","v","th","l","s","n","r","m","y","qu","el","ae","is","or","z")
// No macrons: the flowing script face only carries the accents of Western European languages.
private val softVowel=listOf("a","e","i","o","a","e","ae","ia","ëa","ui","y","ea","ië","ó")
private val softCoda=listOf("","","","n","l","r","th","s","ss","nd","ra","lë")
/** Harsh invented syllables for the alien tongue: clusters, glottal stops, long vowels. */
private val hardOnset=listOf("zh","x","q","kr","tl","vr","k","g","zz","t","qh","dr","y","sk","h")
private val hardVowel=listOf("a","o","u","y","aa","uu","ö","i","oo","ä")
private val hardCoda=listOf("","","k","x","q","rr","t","sh","zz","n","m","kt")

private fun cap(s:String)=s.replaceFirstChar { it.titlecase() }

private fun soft(r:Random):String {
    val syllables=listOf(1,2,2,3,3,4)[r.nextInt(6)]
    val b=StringBuilder()
    for(i in 0 until syllables) {
        if(i>0 && r.nextInt(7)==0)b.append(if(r.nextBoolean())"'" else "-")
        b.append(softOnset[r.nextInt(softOnset.size)]).append(softVowel[r.nextInt(softVowel.size)])
        if(i==syllables-1 || r.nextInt(3)==0)b.append(softCoda[r.nextInt(softCoda.size)])
    }
    var made=b.toString().trim('\'','-')
    // Very short words read like typos: they get an ending.
    if(made.length<3)made+=softCoda[3+r.nextInt(softCoda.size-3)]
    return made.split("-").joinToString("-") { cap(it) }
}

/** Invented words must never spell something hurtful by accident. */
private val blocked=listOf("nazi","hitler","heil","sieg","adolf","kkk","ss-","isis","fick","fuck","shit","kack","arsch","piss",
    "nigg","neger","hure","fotz","titt","penis","anal","porn","rape","sex","cum","jud","kz")
private fun clean(s:String)=s.lowercase().let { w->blocked.none { it in w } }

private fun hard(r:Random):String {
    // Short words: the glyphs need room to be seen.
    val parts=listOf(1,1,2,2)[r.nextInt(4)]
    return (0 until parts).joinToString(if(r.nextBoolean())"'" else "-") {
        val b=StringBuilder(hardOnset[r.nextInt(hardOnset.size)]).append(hardVowel[r.nextInt(hardVowel.size)])
        if(r.nextInt(3)>0)b.append(hardCoda[r.nextInt(hardCoda.size)])
        if(r.nextInt(4)==0)b.append(hardVowel[r.nextInt(hardVowel.size)])
        b.toString()
    }.let(::cap)
}

/** Planet letters in order of the orbits, as in real catalogues: b is the innermost planet. */
private fun letter(k:Int)=('b'+k).toString()

/**
 * The tongue of [system] in the flight with [seed]. The first system always reads plainly; after that the
 * tongues follow a shuffled order, so no tongue returns before all others have been heard.
 */
fun tongueOf(seed:Int,system:Int):Tongue {
    val round=(system-1).coerceAtLeast(0)/Tongue.entries.size
    val r=Random(seed*48_271L+round*977L+3)
    val plain=listOf(Tongue.PUN,Tongue.CATALOG,Tongue.LATIN)
    val order=if(round==0) {
        val first=plain[r.nextInt(plain.size)]
        val rest=(Tongue.entries-first).shuffled(r).toMutableList()
        // The alien script needs a little warm-up: never in the second system.
        if(rest[0]==Tongue.ALIEN)rest[0]=rest[1].also { rest[1]=Tongue.ALIEN }
        listOf(first)+rest
    } else Tongue.entries.shuffled(r)
    return order[(system-1).coerceAtLeast(0)%Tongue.entries.size]
}

/** Names of one system: its title and one name per body, all different, all in the tongue of the system. */
class Naming(val tongue:Tongue,val title:Name,val bodies:List<Name>,val script:Int)

fun nameSystem(seed:Int,system:Int,subjects:List<Subject>):Naming {
    val tongue=tongueOf(seed,system)
    val r=Random(seed*92_821L+system*613L+7)
    val count=subjects.size
    val script=r.nextInt(1 shl 20)
    fun unique(make:()->Name):List<Name> {
        val seen=hashSetOf<String>()
        val out=ArrayList<Name>()
        var guard=0
        while(out.size<count+1 && guard++<200) { val n=make(); if(clean(n.text) && seen.add(n.text))out+=n }
        while(out.size<count+1)out+=Name(out.first().text+" "+"IVX"[out.size%3])
        return out
    }
    return when(tongue) {
        Tongue.CATALOG->{
            val a=catalogue[r.nextInt(catalogue.size)]
            val number=if(r.nextBoolean())catalogueNumbers[r.nextInt(catalogueNumbers.size)] else 1+r.nextInt(999)
            val star="${a.text}-$number"
            val gloss="Sternkatalog · ${a.text}: ${a.gloss}"
            Naming(tongue,Name(star,gloss),List(count) { k->Name("$star ${letter(k)}",gloss) },script)
        }
        Tongue.PUN->{
            val pool=puns.shuffled(r)
            Naming(tongue,Name(pool[count].text,"Wortspiel mit „${pool[count].gloss}“"),
                List(count) { k->Name(pool[k].text,"Wortspiel mit „${pool[k].gloss}“") },script)
        }
        Tongue.EMOJI->{
            val used=hashSetOf<String>()
            val names=subjects.map { s->
                val (symbol,list)=emoji.getValue(s)
                val pick=list.shuffled(r).firstOrNull { it.text !in used } ?: list.first()
                used+=pick.text
                Name("$symbol ${pick.text}","Emoji · Wortspiel mit „${pick.gloss}“")
            }
            Naming(tongue,emojiTitles[r.nextInt(emojiTitles.size)],names,script)
        }
        Tongue.FANTASY->{
            val all=unique { Name(soft(r),"Fantasiesprache · Bedeutung unbekannt") }
            Naming(tongue,all.last(),all.dropLast(1),script)
        }
        Tongue.ALIEN->{
            val all=unique { hard(r).let { Name(it,"„$it“ · Alienschrift") } }
            Naming(tongue,all.last(),all.dropLast(1),script)
        }
        else->{
            val pool=realWords.getValue(tongue).shuffled(r)
            val galaxy=galaxies[tongue] ?: pool[count]
            fun told(n:Name)=Name(n.text,tongue.title+" · "+n.gloss)
            Naming(tongue,told(galaxy),List(count) { k->told(pool[k]) },script)
        }
    }
}
