package de.ambivalenton.allgorithmus

import kotlin.random.Random

/*
 * What the crew says on a planet. Every line is short, one or two sentences, and fits the story of the grey galaxy:
 * colour is a question somebody understood, nobody is a villain, and the Allgorithmus in the middle of each system has
 * fallen silent. *Stars* mark the words that matter, such as the tries that are left.
 *
 * {n} tries left, {p} points to the goal, {ort} the name of the place, {serie} right answers in a row, {plus} points of
 * the last answer, {tausch} swaps left.
 */

/** Why something is said. Reactions and the count of tries always come before small talk. */
enum class Say { HELLO, RULE, GUIDE, COUNT, RIGHT, WRONG, TIP, JOKE, POKE, END }

/** A finished line: [text] still carries the stars of the emphasised words. */
data class Line(val say:Say,val text:String) {
    val plain get()=text.replace("*","")
}

private fun lines(s:String)=s.trimIndent().lines().map { it.trim() }.filter { it.isNotEmpty() }

/** All texts, grouped by occasion. */
internal object Script {
    // ---- Arriving ---------------------------------------------------------------------------

    val landed=lines("""
        Gelandet! Ganz schön grau hier.
        {ort} also. Da fehlt eindeutig Farbe.
        Boden unter den Füßen. Und kein bisschen Bunt.
        Hallo, {ort}! Wir haben Farbe dabei.
        Hier hat wohl lange niemand mehr gefragt.
        Schau dir das an: alles grau. Noch.
        Rakete geparkt, Fragen ausgepackt. Los geht's!
        Kein Empfangskomitee? Dann fangen wir einfach an.
        {ort} sieht aus wie ein Montagmorgen.
        Schöner Planet. Mit Farbe wäre er schöner.
        Ich hör was … nein, doch nicht. Total still hier.
        Weich gelandet! Fast, jedenfalls.
        Wer hat denn hier das Licht ausgemacht?
        Stell dir das hier mal in Bunt vor!
        Grau in Grau. Das ändern wir jetzt.
        Neuer Planet, neue Fragen. Mein Lieblingsteil!
        Ich trag die Farbe, du kennst die Antworten. Deal?
        {ort} hat auf uns gewartet. Ich spür das.
    """)
    val hovering=lines("""
        Landen? Auf Gas? Ich bleib lieber am Kabel.
        Riesig! Da passt ganz schön viel Farbe rein.
        Kein Boden weit und breit. Halt mich gut fest!
        So ein Gasriese schluckt Farbe wie nichts.
        Ich schweb hier nur so rum. Fang ruhig an!
        Nicht nach unten schauen. Nicht nach unten schauen.
        Großer Planet, knifflige Fragen. Genau unser Ding.
        {ort} besteht nur aus Wolken. Grauen Wolken.
    """)
    val frozen=lines("""
        Brr! Ein bisschen warme Farbe würde helfen.
        Eis, so weit das Visier reicht. Also los!
        Kalt hier! Rechnen soll ja warm machen.
        {ort} ist eingefroren. Wie mein erster PC.
        Pass auf, es ist glatt. Die Fragen auch.
    """)
    val tiny=lines("""
        Klein, aber mein. Also, gleich unser.
        Den haben wir schnell bunt, oder?
        Winzig! Zwei Schritte und ich bin einmal rum.
        Kleiner Planet, großes Paket. Lohnt sich!
        {ort} ist so klein, der passt fast ins Handgepäck.
    """)
    /** Back on a place that has kept some of its colour. */
    val again=lines("""
        Da sind wir wieder! Die Farbe ist noch da.
        Zweiter Anlauf. Diesmal kennen wir den Weg.
        Siehst du? Was du verstanden hast, bleibt.
        {ort}, wir waren noch nicht fertig!
        Halb bunt ist schon mal nicht mehr grau.
        Wiederholen ist kein Rückschritt. Es wirkt!
        Neue Runde, gleiche Farbe. Jetzt den Rest!
    """)
    /** Before the sun in the middle of a system, where the silent Allgorithmus sits. */
    val star=lines("""
        Da drin sitzt der Allgorithmus. Ganz still.
        Alle Planeten leuchten. Jetzt braucht er den letzten Schub!
        Hörst du das? Er summt schon ein kleines bisschen.
        So nah war ich ihm noch nie. Weck ihn auf!
        Er wartet nur noch auf ein paar gute Antworten.
        Die Mitte des Systems. Hier fing alles an.
        Der Allgorithmus schläft. Fragen sind sein Wecker.
        Psst … gleich wacht er auf. Aber bitte mit Farbe!
        Ein letzter Schub, dann wird hier alles hell.
        Er hat nicht aufgegeben. Er wurde nur nicht gefragt.
    """)
    val hole=lines("""
        Ein Schwarzes Loch! Ich halt mich am Kabel fest.
        Hier kommt kein Licht raus. Außer deins.
        Das zieht ganz schön … Bleib bei mir, ja?
    """)
    val rules=mapOf(
        Rule.AUDIT to lines("""
            Vorsicht: Jeder Fehler kostet hier *ein Viertel* deiner Punkte.
            Lieber zweimal lesen! Ein Fehler kostet *ein Viertel* der Punkte.
        """),
        Rule.CONTROLLER to lines("""
            Hier wird *nur gerechnet*. Stift und Papier raus!
            Zahlen, Zahlen, Zahlen. Und das Ziel liegt *höher als sonst*.
        """),
        Rule.PROJECT to lines("""
            Du spielst immer *die linke Karte*. Getauscht wird nicht.
            Plan ist Plan: *immer die linke Karte*, kein Tausch.
        """),
        Rule.FIREWALL to lines("""
            Die Antworten kommen *drei Sekunden später*. Denk schon mal vor!
            Erst grübeln, dann sehen: Antworten kommen *nach drei Sekunden*.
        """),
        Rule.PRIVACY to lines("""
            Deine *Funken-Module* machen hier Pause.
            Datenschutz geht vor: *Funken-Module* sind hier aus.
        """),
        Rule.LEGACY to lines("""
            Alte Technik! Mehr als *vier Karten* schafft sie nicht.
            Nur *vier Handkarten*. Der Speicher ist von früher.
        """),
        Rule.CLIENT to lines("""
            Keine Auswahl diesmal. Hier zählen *deine eigenen Worte*.
            Erklär es *mit eigenen Worten*. So, dass ich es auch verstehe.
        """),
        Rule.COMMISSION to lines("""
            *Drei Fragen, ein Fall*, kein Tausch. Atme einmal durch.
            Die Generalprobe! *Drei Fragen* zu einem Fall. Begründe gut.
        """),
        Rule.SINGULARITY to lines("""
            Hier *tippst du alles selbst*. Vertrau deinem Kopf!
            Keine Vorgaben mehr. *Du tippst*, ich feuere dich an.
        """),
        Rule.NOVA to lines("""
            Supernova! *Doppelter Multiplikator*, aber nur halb so viel Zeit.
        """))
    /** The one thing to know on the very first planets. */
    val guide=lines("""
        Jede richtige Antwort bringt *Farbe*. Füll den Planeten bis zum Ziel!
        Tipp auf eine Karte und spiel sie. Richtig heißt: *mehr Farbe*!
    """)

    // ---- Tries left -------------------------------------------------------------------------

    val fresh=lines("""
        Wir haben *{n} Versuche*. Und jede Menge Zeit.
        *{n} Versuche* für {p} Punkte. Das klappt!
        Der Plan: *{n} Versuche*, {p} Punkte, ganz viel Farbe.
        *{n} Versuche* hast du hier. Welche Karte zuerst?
        Ich hab nachgezählt: *{n} Versuche*. Zweimal nachgezählt.
        Für {p} Punkte bleiben uns *{n} Versuche*.
        Unser Budget: *{n} Versuche*. Gut einteilen!
    """)
    val many=lines("""
        Noch *{n} Versuche*. Alles entspannt.
        *{n} Versuche* haben wir noch. Kein Stress.
        Da geht noch was: *{n} Versuche* sind übrig.
        Ich zähle noch *{n} Versuche*. Du auch?
        *Noch {n} Versuche* und {p} Punkte bis zum Ziel.
        Zwischenstand: *{n} Versuche*, {p} Punkte fehlen.
        Uns bleiben *{n} Versuche*. Such dir was Schönes aus!
        *{n} Versuche* im Tank. Reicht locker.
        Du kannst noch *{n}-mal* antworten.
        Noch *{n} Karten* darfst du hier spielen.
        {p} Punkte fehlen. Mit *{n} Versuchen* machbar!
        Keine Eile, du hast noch *{n} Versuche*.
        Auf meinem Zettel steht: *noch {n} Versuche*.
        Bordcomputer sagt: *{n} Versuche übrig*. Ich sag: easy.
        *{n} Versuche* noch. Ich hol schon mal den Pinsel.
        Noch *{n} Chancen* auf Farbe. Greif zu!
    """)
    val two=lines("""
        Noch *zwei Versuche*. Wähl mit Bedacht!
        *Zwei Versuche* übrig. Einer für dich, einer für mich.
        Jetzt sind es noch *2 Versuche* und {p} Punkte.
        *Zwei Karten* noch, dann ist hier Schluss.
        Aller guten Dinge sind … *zwei*. Mehr Versuche gibt es nicht.
        Noch *2 Versuche*. Welche Karte bringt am meisten?
        {p} Punkte fehlen, *zwei Versuche* bleiben.
        *Zweimal* darfst du noch. Ich glaub an dich!
        Noch *zwei Versuche*. Ich halte kurz die Luft an.
        Halbzeit war gestern: *noch 2 Versuche*!
        *Zwei Versuche* noch. Ich bin gar nicht nervös. Gar nicht.
        Es bleiben *zwei Versuche*. Lies in Ruhe, dann los.
        Einer, zwei. Fertig gezählt: *2 Versuche*.
        Noch *2 Versuche* im Rucksack. Nimm eine starke Karte!
    """)
    val one=lines("""
        *Letzter Versuch!* Jetzt gilt's.
        Nur noch *ein Versuch*. Nimm deine beste Karte!
        *Ein Versuch* noch, {p} Punkte. Was für ein Finale!
        Das ist die *letzte Karte* hier. Mach sie bunt!
        *Alles oder nichts*: Einer geht noch.
        Tief durchatmen. *Ein Versuch* ist noch da.
        *Der letzte Versuch*. Ich kann kaum hinsehen!
        {p} Punkte mit *einem Versuch*. Du schaffst das!
        *Einmal noch!* Und lies die Frage zweimal.
        Mein Countdown steht auf *eins*.
        *Ein einziger Versuch*. Ich drück dir alles, was ich hab.
        Jetzt zählt's: *letzte Chance* hier.
        *Noch einer*. Danach packen wir so oder so zusammen.
        Showdown! *Ein Versuch*, eine Frage, ganz viel Farbe.
    """)

    // ---- After an answer --------------------------------------------------------------------

    val right=lines("""
        Richtig! Hast du das Leuchten gesehen?
        Ja! Genau so.
        Und wieder leuchtet es ein Stück mehr!
        Stimmt! Der Planet wird schon munter.
        Platsch! Wieder ein Tropfen drin.
        Du hast das wirklich drauf.
        Richtig! Ich hab's auch gewusst. Fast.
        Das saß. Weiter so!
        Bunt steht ihm, findest du nicht?
        Sauber! {plus} Punkte auf einen Schlag.
        Verstanden ist verstanden. Das bleibt.
        Zack, Farbe! So einfach sieht das bei dir aus.
        Genau das hätte ich auch gesagt. Ehrlich!
        Sehr gut! Der Boden kribbelt schon.
        Richtig! Eine graue Ecke weniger.
        Ha! Damit hat das Grau nicht gerechnet.
        Notier ich mir: Du bist richtig gut.
        {plus} Punkte! Ich hab extra mitgezählt.
        Schön! Die Farbe schwappt mir um die Füße.
        Das merk dir. Das kommt in der Prüfung gern dran.
        Klasse! So wird aus Grau ein Zuhause.
        Richtige Antwort, richtiger Moment.
        Hihi, das kitzelt! Mehr davon!
        Wer fragt, der findet. Und du findest!
        Perfekt. Kannst du das auch jemandem erklären?
    """)
    val rightStreak=lines("""
        *{serie} in Folge!* Ich krieg gleich Gänsehaut.
        Serie {serie}! Du bist nicht zu bremsen.
        {serie}-mal richtig hintereinander. Respekt!
        Läuft bei dir: *{serie} richtige* am Stück.
        Noch eine? {serie} hast du schon in Folge!
        Serie {serie}. Pssst, bloß nicht aufwecken!
        {serie} am Stück! Ich tanz schon mal vor.
        Bei {serie} richtigen in Folge klatscht sogar die Rakete.
    """)
    val rightBig=lines("""
        *{plus} Punkte!* Das war ja eine Farbbombe!
        Wow, {plus} auf einmal! Ich bin klatschnass.
        So viel Farbe! Ich brauch eine Sonnenbrille.
        {plus} Punkte mit einer Karte? Zeig mir das noch mal!
        Das war keine Pfütze, das war eine Welle!
        Hui! Der halbe Planet ist umgefärbt.
    """)
    val rightClose=lines("""
        Fast voll! Nur noch *{p} Punkte*.
        Riechst du das? So riecht fast fertig. *{p} Punkte* noch!
        Ein Tröpfchen fehlt noch. *{p} Punkte*!
        Gleich ist es so weit! Noch *{p} Punkte*.
        Der Pegel steht mir bis zum Kinn. *{p} Punkte* noch!
        Oben ist noch ein grauer Fleck. *{p} Punkte* groß.
    """)
    val rightHard=lines("""
        Selbst getippt und richtig? Stark!
        Ohne Auswahl gewusst! Das ist die Königsklasse.
        Frei aus dem Kopf. So sitzt es in der Prüfung.
        Kein Raten, nur Wissen. Ich verneige mich.
    """)
    val rightCalc=lines("""
        Richtig gerechnet! Und das ohne Drama.
        Die Zahlen gehorchen dir. Unheimlich!
        Sauber gerechnet. Kommaprofi!
        Rechenweg gefunden, Farbe gefunden.
    """)
    val rightRematch=lines("""
        Revanche geglückt! Die Frage ärgert dich nie wieder.
        Beim letzten Mal falsch, heute richtig. Das ist Lernen!
        Zweites Treffen, klarer Sieg für dich!
    """)
    val rightNew=lines("""
        Zum ersten Mal gesehen und gleich richtig!
        Neue Frage, richtige Antwort. Einfach so?
    """)
    val rushed=lines("""
        Puh, was für ein Hagel! Ich hab noch Fragen im Helm.
        Fragenhagel überstanden! Und bunt ist es auch.
        So schnell kann ich gar nicht zuhören!
    """)
    val wrong=lines("""
        Knapp daneben. Jetzt weißt du es!
        Macht nichts. Die Farbe hier bleibt.
        Hm, das war's nicht. Schau kurz auf die Lösung.
        Falsch abgebogen. Passiert den besten Raketen.
        Fehler sind auch nur Fragen mit Umweg.
        Schade! Aber genau so bleibt es hängen.
        Ach, die Frage war aber auch gemein.
        Kopf hoch! Die treffen wir bestimmt noch mal.
        Nicht ganz. Woran lag's: gelesen oder gewusst?
        Lieber hier falsch als in der Prüfung.
        Autsch. Einmal schütteln, weiter geht's.
        Das üben wir. Die Frage kommt wieder.
        Kein Tropfen diesmal. Der nächste wird größer!
        Der Planet hat nichts gemerkt. Ich sag auch nichts.
        Ups! Aus Fehlern wird später auch Farbe.
        Hätte ich auch genommen. Psst!
        Grau bleibt grau, aber nur kurz.
        Eine falsche Antwort macht noch keinen grauen Planeten.
        Merk dir die Erklärung, nicht den Ärger.
        Weiter! Nach unten schauen hilft nur beim Landen.
    """)
    val wrongAgain=lines("""
        Kurz durchatmen. Lies die nächste Frage ganz langsam.
        Zwei daneben. Nimm jetzt eine Karte, die du magst.
        Gerade ist der Wurm drin. Den werfen wir raus!
        Schwere Ecke hier. Eine leichte Karte hilft beim Reinkommen.
        Hey, kein Stress. Farbe geht hier nicht verloren.
    """)
    val wrongAudit=lines("""
        Autsch, das hat Punkte gekostet. Jetzt ganz genau lesen!
        Ein Viertel weg. Das holen wir uns zurück!
    """)
    val wrongStreak=lines("""
        Schade um die Serie! Die nächste fängt genau jetzt an.
        Serie gerissen. War trotzdem eine schöne!
        Neue Serie, neues Glück. Eine richtige, und sie läuft.
    """)
    /** A shield or a new card kept the series. */
    val saved=lines("""
        Puh, abgefangen! Deine Serie lebt.
        Daneben, aber die Serie bleibt. Glück gehabt!
        Nichts passiert! Die Serie läuft einfach weiter.
        Schutz an, Fehler weg. Weiter im Text!
    """)
    val skipped=lines("""
        Die heben wir uns für später auf.
        Ehrlich gesagt nicht gewusst? Find ich gut.
        Nächste Frage, nächstes Glück!
    """)

    // ---- Tips -------------------------------------------------------------------------------

    val study=lines("""
        Lies zuerst die Frage, dann die Antworten. Klingt banal, hilft!
        „Nicht“ und „kein“ übersieht man gern. Schau genau hin!
        Überleg dir die Antwort, bevor du die Auswahl liest.
        Zwei Antworten klingen gleich? Such den einen Unterschied.
        Beim Rechnen: Erst schätzen, dann tippen.
        Schau auf die Einheit! Stück, Prozent, Euro oder Byte?
        Erklär es mir laut. Wer es erklären kann, hat es verstanden.
        Kurze Pausen helfen dem Gedächtnis. Meinem auch.
        Lieber jeden Tag ein Planet als sonntags die Galaxie.
        Falsche Antworten kommen wieder. Das ist Absicht!
        Müde? Dann schlaf drüber. Dabei sortiert dein Kopf.
        Bau dir Eselsbrücken. Je alberner, desto besser.
        Markier im Kopf, was gegeben und was gesucht ist.
        Frag dich immer: Warum sind die anderen falsch?
        Fachwörter wirken in der Prüfung. Benutz sie ruhig!
        Handy weg beim Lernen! Äh … außer für mich.
        Wer oft wiederholt, vergisst später.
        Bei Mehrfachwahl: Prüf jede Aussage einzeln.
    """)
    val game=lines("""
        Schwere Karten bringen mehr Farbe.
        Je mehr du selbst tippst, desto mehr Punkte gibt es.
        Drei Fächer hintereinander richtig: *Multiplikator +3*.
        Ab der dritten richtigen Antwort in Folge zählt alles doppelt.
        Übrige Versuche geben am Ende Funken. Schnell sein lohnt sich!
        Fünf gesparte Funken bringen nach dem Sieg einen dazu.
        Die Zahl unten auf der Karte sind ihre Punkte.
        Tipp mich ruhig an. Ich freu mich!
        Auf den Monden warten Spiele. Und Funken!
    """)
    val nearGoal=lines("""
        Nur noch *{p} Punkte*! Schau, welche Karte reicht.
        *{p} Punkte* bis Bunt. Vielleicht reicht schon eine Karte.
        Siehst du den Rand oben? Da fehlen noch *{p} Punkte*.
    """)
    val halfway=lines("""
        Halb grau, halb bunt. Halbzeit!
        Die Hälfte ist geschafft. Die schönere kommt noch.
        Bergfest! Ab jetzt schwappt es abwärts. Äh, aufwärts.
    """)
    val swap=lines("""
        Keine Karte passt? *{tausch}* Tausch hast du noch.
        Du kannst Karten tauschen. Kostet keinen Versuch!
        Tausch ruhig, wenn dir keine Karte gefällt.
    """)
    val chainOne=lines("""
        Eine richtige hast du. Die nächste zählt *×1,5*!
        Noch eine richtige und deine Serie startet.
    """)
    val chainTwo=lines("""
        Die nächste richtige zählt *doppelt*. Nimm eine große Karte!
        Zwei in Folge! Mit der dritten zählt alles *×2*.
    """)
    val chainMore=lines("""
        Deine Serie läuft: Alles zählt *doppelt*.
        *×2* auf alles! Jetzt die dicken Karten.
    """)
    val sealRematch=lines("""
        Da liegt eine Revanche! Richtig zählt sie *dreifach*.
        Die Revanche-Karte lohnt sich: *×3*, wenn du sie jetzt weißt.
    """)
    val sealFocus=lines("""
        Trau dich an den Schwachpunkt! Er zählt *doppelt*.
        Schwachpunkt auf der Hand? Genau da wächst du. *×2*!
    """)
    val sealDue=lines("""
        Die fällige Karte bringt *2 Funken* extra.
        Fällig heißt: kurz vorm Vergessen. Schnell auffrischen!
    """)
    val sealNew=lines("""
        Neue Karten sind sicher: Ein Fehler beendet deine Serie nicht.
        Probier die neue Karte. Deiner Serie passiert nichts.
    """)
    val toolbox=lines("""
        Im Gepäck liegt ein Werkzeug. Wäre jetzt ein guter Moment?
        Werkzeug nicht vergessen! Es rostet sonst noch.
    """)
    val order=lines("""
        Module wirken von links nach rechts. Reihenfolge lohnt sich!
        Halt ein Modul gedrückt und zieh es. Neue Reihenfolge, neue Punkte!
    """)
    val fragile=lines("""
        Nur noch ein Leben … Wir spielen heute auf Sicherheit.
        Ein Leben noch. Ich schnall mich mal an.
    """)

    // ---- Small talk -------------------------------------------------------------------------

    val jokes=lines("""
        Hast du es schon mit Aus- und Einschalten versucht?
        Ich hab nichts verstellt. Das war schon so.
        Im Weltraum hört dich niemand drucken.
        Meine Cloud ist heute wirklich eine Wolke.
        Es gibt 10 Arten von Leuten. Du kennst den Rest.
        Mein Passwort? Zwölf Sterne. Sieht man doch.
        Das Meeting hätte ein Funkspruch sein können.
        404: Witz nicht gefunden.
        Ich brauch Urlaub. Irgendwas mit Atmosphäre.
        Sind wir schon da? Ach ja. Wir sind da.
        Schwerkraft ist auch nur eine Empfehlung.
        Die Rakete hat Update-Fragen. Ich klick auf Später.
        WLAN gibt es hier nicht. Nur Wellen.
        Ich hab einen Stern bestellt. Lieferzeit: 50 Millionen Jahre.
        Kaffee schwebt hier oben. Ich hab's getestet.
        Wer zuletzt speichert, speichert am besten.
        Der Drucker auf der Rakete ist der wahre Endgegner.
        Bitte nicht füttern. Außer mit richtigen Antworten.
        Ich steh hier nicht rum. Ich bin die Projektleitung.
        Sag mal, sitzt mein Helm gerade?
        Von hier oben sieht jede Tabelle klein aus.
        Mein Lieblingsplanet? Immer der, der gerade leuchtet.
        Falls jemand fragt: Das ist eine Dienstreise.
        Ich hab Kieselsteine gezählt. Es sind viele.
        Laut Kalender ist jetzt Farbzeit.
        Kurze Frage: Wo ist hier oben eigentlich oben?
        Hier gibt's keinen Feierabend. Die Sonne geht ja nie unter.
        Ich wollte Sternenstaub wischen. Zwecklos.
        Reisekosten? Trag ich unter Sonstiges ein.
        Pssst. Der Kiesel da drüben hat sich bewegt.
    """)
    val story=lines("""
        Früher war hier alles bunt. Weil alle gefragt haben.
        Eine gute Frage wiegt mehr als tausend fertige Antworten.
        Grau wird nur, was niemand mehr wissen will.
        Glaubst du, der Allgorithmus träumt von uns?
        Mit jeder Antwort dreht sich der Allgorithmus ein bisschen.
        Schau mal zur Mitte! Da flackert schon was.
        Der Allgorithmus ist nicht kaputt. Er ist nur einsam.
        Frag ruhig „Warum?“. Damit hat alles wieder angefangen.
        Jede verstandene Frage ist ein Tropfen Farbe.
        Wenn alle Planeten leuchten, wecken wir die Mitte.
    """)

    // ---- Facts from space -------------------------------------------------------------------

    /*
     * Every fact is true for the real universe; only the names belong to this one, close enough to be recognised:
     * Merker = Merkur, Venux = Venus, Terabyta = Erde, Marge = Mars, Jupyter, Daturn = Saturn, Uranet, Netztun,
     * Plutoner = Pluto, Datenstraße = Milchstraße. The full list with sources is in docs/weltraumfakten.md.
     */

    /** True anywhere. */
    val space=lines("""
        Ein Zuckerwürfel Neutronenstern wiegt eine Milliarde Tonnen.
        Der schnellste Pulsar dreht sich 716-mal pro Sekunde. Mir ist schlecht.
        Kometenschweife zeigen immer von der Sonne weg.
        Kometen sind schmutzige Schneebälle. Bitte nicht werfen!
        Auf der Raumstation geht die Sonne 16-mal am Tag auf. Armer Wecker!
        Im All wird man ein paar Zentimeter größer. Sieht man schon was?
        Im All gibt es keinen Schall. Zum Glück haben wir Funk!
        Viele Sternschnuppen sind nur so groß wie ein Sandkorn.
        Das Eisen in deinem Blut stammt aus Sternen. Edles Recycling!
        Wer Sterne anschaut, schaut in die Vergangenheit.
        Zum Nachbarstern Proxyma braucht Licht über vier Jahre. Mieser Ping!
        Ein Funkspruch zur Sonde Voyagerin braucht einen ganzen Tag.
        Die Datenstraße hat über 100 Milliarden Sterne. Sortiert hat sie keiner.
        Androidmeda kommt auf die Datenstraße zu. Dauert aber noch Milliarden Jahre.
        Fußspuren auf Terabytas Mond halten Millionen Jahre. Kein Wind da!
        Terabytas Mond rückt jedes Jahr knapp vier Zentimeter weg.
        Auf Terabytas Mond wiegst du nur ein Sechstel. Beste Diät!
        Auf einem fernen Planeten regnet es wohl Glas. Und zwar seitwärts!
        Der Komet Hallo kommt etwa alle 76 Jahre vorbei. Hallo!
    """)
    /** True and fitting for the kind of place the pilot is at. */
    val rocky=lines("""
        Auf der Venux dauert ein Tag länger als ein Jahr.
        Die Venux ist heißer als Merker. Die dicke Luft ist schuld!
        Auf der Venux geht die Sonne im Westen auf. Falsch verkabelt?
        Merker: tags 430 Grad, nachts minus 180. Was zieht man da an?
        Ein Jahr auf Merker hat 88 Tage. Ständig Jahresabschluss!
        Planet Marge ist rot, weil er rostet. Ehrlich!
        Auf Marge ist der Sonnenuntergang blau. Da will ich mal hin!
        Ein Tag auf Marge dauert 40 Minuten länger. Zeit für Mails!
        Der Olympus Login auf Marge: über doppelt so hoch wie der Everest.
        Auf Marge verhüllt ein Staubsturm manchmal den ganzen Planeten.
        Mond Phobit sinkt auf Marge zu. In 50 Millionen Jahren wird es eng.
    """)
    val gassy=lines("""
        Jupyter wiegt mehr als doppelt so viel wie alle anderen Planeten.
        Auf Jupyter ist der Tag nach zehn Stunden um. Kurze Schicht!
        Auf Jupyter tobt ein Sturm, der größer ist als ganz Terabyta.
        Daturn ist leichter als Wasser. Er würde glatt schwimmen!
        Daturns Ringe sind riesig, aber meist nur zehn Meter dick.
        Am Nordpol von Daturn weht ein Sturm mit sechs Ecken.
        Daturn hat über 270 Monde. Wer merkt sich die Namen?
        Gasriesen haben keinen festen Boden. Daher mein Kabel!
        Mond I/O hat Hunderte Vulkane. Ständig Ausgabe!
        Gigamed ist der größte aller Monde. Größer als Planet Merker!
    """)
    val icy=lines("""
        Uranet rollt auf der Seite um die Sonne. Umgekippt, läuft trotzdem!
        Auf Netztun weht der Wind mit 2.000 Sachen. Helm festhalten!
        Ein Jahr auf Netztun dauert 165 Jahre. Urlaub bitte früh planen!
        Netztun wurde erst berechnet, dann entdeckt. Mathe lohnt sich!
        In Eisriesen regnet es vermutlich Diamanten. Schirm oder Eimer?
        Bis Netztun braucht das Sonnenlicht vier Stunden. Hoher Ping!
        Mond Exceladus sprüht Wasser ins All. Zelle für Zelle.
        Unter dem Eis von Exceladus liegt ein ganzer Ozean.
    """)
    val dwarf=lines("""
        Plutoner trägt ein Herz aus gefrorenem Stickstoff. Echt wahr!
        Plutoner ist kleiner als der Mond von Terabyta.
        Plutoner braucht 248 Jahre für eine Runde. Keine Hektik!
        Auf Plutoner dauert ein Tag fast eine Woche. Nur Montag!
        Plutoner war mal ein Planet. Jetzt ist er Zwerg. Er trägt es mit Herz.
        Plutoner und sein Mond zeigen sich immer dieselbe Seite.
    """)
    val sunny=lines("""
        In der Sonne stecken 99,8 Prozent der Masse ihres Systems.
        Sonnenlicht ist acht Minuten alt, wenn es Terabyta erreicht.
        Im Kern so einer Sonne sind es 15 Millionen Grad. Ich bleib außen!
        In so eine Sonne passt Terabyta über eine Million Mal.
        Sonnenflecken sind auch heiß. Sie wirken nur neben dem Rest dunkel.
        Blaue Sterne sind heißer als rote. Der Wasserhahn lügt!
        Die Korona ist viel heißer als die Oberfläche der Sonne. Verrückt!
        So eine Sonne brennt noch fünf Milliarden Jahre. Lass dir Zeit!
    """)
    val pulling=lines("""
        Schwarze Löcher sind keine Staubsauger. Von Weitem ziehen sie ganz normal.
        Von außen gesehen läuft am Schwarzen Loch die Zeit langsamer.
        Zu nah dran wird man lang wie eine Nudel. Bitte Abstand halten!
        In der Mitte der Datenstraße sitzt ein riesiges Schwarzes Loch.
    """)
    val poked=lines("""
        Hey, das kitzelt!
        Ja? Ich hab gerade nachgedacht. Ganz bestimmt.
        Huch! Hast du mich erschreckt.
        Noch mal! Noch mal!
        Bin wach! Bin wach!
        Vorsicht, frisch geputzter Helm!
        Du drückst Knöpfe? Ich bin gar keiner!
        Anwesend!
        Gibt's Snacks?
        Finger weg von der Bordtechnik! Ach so, das bin ich.
        Hallo auch! Schön, dass du da bist.
        Wenn du noch mal tippst, tanze ich.
        Support-Hotline, was kann ich für dich tun?
        High five! Also, von meiner Seite.
    """)

    val bySubject=mapOf(
        Subject.SICHERHEIT to lines("""
            Ein Passwort auf einem Zettel ist kein Backup.
            Zwei Faktoren sind besser als einer. Wie bei Socken.
            3-2-1: drei Kopien, zwei Medien, eine außer Haus.
            Vertraulich, integer, verfügbar. Das Trio musst du kennen.
            Klick nie auf Links von Unbekannten. Auch nicht im All.
            Die Mail von Prinz Plutoner? Eindeutig Phishing.
        """),
        Subject.BWL to lines("""
            Umsatz ist nicht Gewinn. Das hat schon viele überrascht.
            Fixe Kosten bleiben. Wie Kaugummi am Stiefel.
            Deckungsbeitrag: Preis minus variable Kosten. Fertig!
            Aktiva: Wofür? Passiva: Woher? So merk ich es mir.
            Abschreibung heißt nicht, dass wir die Rakete aufgeben.
            Liquide ist, wer zahlen kann. Nicht, wer flüssig ist.
        """),
        Subject.BESCHAFFUNG to lines("""
            Das billigste Angebot ist nicht immer das günstigste.
            Skonto ziehen lohnt sich fast immer. Rechne es nach!
            Erst Rabatt, dann Skonto. In der Reihenfolge!
            Lieferzeit bis hierher: sehr, sehr lange.
            Kisten beim Eingang prüfen! Auch Raketenteile.
        """),
        Subject.PROZESSE to lines("""
            Vom Ist zum Soll. Hier ist das Ist: grau.
            Der langsamste Schritt bestimmt das Tempo. Ich war's nicht!
            Ausdrucken, einscannen, faxen: ein Prozess zum Weinen.
            Erst aufräumen, dann automatisieren. Sonst wird Chaos schneller.
            Wer macht was, wann und womit? Schon hast du einen Prozess.
        """),
        Subject.DIGITALISIERUNG to lines("""
            Ein PDF vom Formular ist noch keine Digitalisierung.
            Ein schlechter Prozess wird digital nur schneller schlecht.
            Neue Technik klappt nur, wenn die Leute mitkommen.
            Digital heißt nicht grau. Das beweisen wir gerade!
            Frag immer zuerst: Welches Problem lösen wir eigentlich?
        """),
        Subject.DATENANALYSE to lines("""
            Zwei Kurven steigen zusammen? Das ist noch keine Ursache.
            Der Median lässt sich von Ausreißern nicht ärgern.
            Schlechte Daten rein, schlechte Antworten raus.
            Achte bei Diagrammen darauf, wo die Achse beginnt!
            Prozent oder Prozentpunkte? Kleiner Unterschied, große Wirkung.
        """),
        Subject.PROJEKTE to lines("""
            Kritischer Pfad heißt: kein Puffer. Also zack, zack!
            Ein Meilenstein hat keine Dauer. Mein Mittagsschlaf schon.
            Spezifisch, messbar, … den Rest von SMART weißt du!
            Lastenheft: was der Kunde will. Pflichtenheft: wie wir es tun.
            Ohne Ziel ist jeder Weg ein Umweg. Unser Ziel ist bunt.
            Zeit, Kosten, Umfang: Ziehst du an einem, wackeln alle.
        """),
        Subject.ARBEITSPLATZ to lines("""
            RAM vergisst beim Ausschalten. Ich beim Einschlafen.
            Bildschirm auf Armlänge, Rücken gerade. Ja, du!
            SSD: keine beweglichen Teile. Mein Vorbild am Sonntag.
            Hat jemand das Kabel geprüft? Immer erst das Kabel!
            Ergonomie heißt: Der Stuhl passt sich dir an.
        """),
        Subject.NETZWERKE to lines("""
            Ich kenn einen Witz über UDP. Kam er an?
            TCP fragt nach, ob alles ankam. Sehr höflich!
            DNS ist das Telefonbuch. Nur ohne Eselsohren.
            Am Ende ist es doch wieder DNS.
            Ein Switch kennt MAC-Adressen, ein Router kennt Wege.
            Sieben Schichten hat OSI. Fast wie eine Lasagne.
        """),
        Subject.SOFTWARE to lines("""
            Es ist kein Fehler, es ist ein Feature. Glaub mir.
            Auf meinem Planeten läuft es!
            Eine Schleife ohne Ende ist eine Schleife ohne Ende ist …
            Erst testen, dann ausliefern. Nicht andersrum!
            Kommentare im Code sind Briefe an dein müdes Ich.
        """),
        Subject.DATENBANKEN to lines("""
            Ein Primärschlüssel ist einmalig. So wie du.
            NULL ist nicht null. NULL ist: keine Ahnung.
            DELETE ohne WHERE? Dann wird es hier wieder grau.
            Alles doppelt speichern? Die Normalform weint.
            Ein Fremdschlüssel zeigt, wo du zu Hause bist.
        """),
        Subject.MARKETING to lines("""
            Produkt, Preis, Platz, Promotion. Vier P, ein Plan.
            Alle ist keine Zielgruppe.
            Planet zu verkaufen! Frisch gestrichen, ruhige Lage.
            Erst zuhören, dann werben. Klappt auch bei Freunden.
            AIDA: Aufmerksamkeit, Interesse, Wunsch, Handlung.
        """),
        Subject.WISO to lines("""
            Tarifvertrag: Gewerkschaft trifft Arbeitgeberseite.
            Pausen stehen im Gesetz. Sag das mal meiner Rakete!
            Mehr als sechs Stunden Arbeit? Dann 30 Minuten Pause. Mindestens!
            Ab fünf Leuten darf ein Betriebsrat her. Wir sind sieben!
            Brutto klingt gut. Netto kommt an.
            Fünf Zweige hat die Sozialversicherung. Kein einziger Ast bricht.
        """))

    // ---- The voices of the crew -------------------------------------------------------------

    val byPilot=mapOf(
        Pilot.LUNA to lines("""
            Miau! Äh, ich meine: Fokus!
            Ich lande immer auf den Pfoten. Meistens.
            Hast du den Lichtpunkt gesehen? Ich krieg ihn noch!
            Neun Leben hab ich. Eins pro System, bitte nicht drängeln!
            Kartons sind auch nur Raketen ohne Antrieb.
            Ich schnurre nicht. Das ist das Triebwerk.
            Neugier hat noch keiner Katze geschadet. Nur dem Grau.
        """),
        Pilot.BIT to lines("""
            Piep. Das war ein Kompliment.
            Humor-Modul geladen. Zu 87 Prozent.
            Ich hab im Kopf Musik. Wortwörtlich.
            Eins, null, eins, null. Mein Lieblingslied!
            Ich bin nicht müde. Ich lade nur.
            Gefühle erkannt: Freude. Quelle: du.
            Meine Schaltkreise tanzen schon.
        """),
        Pilot.VEGA to lines("""
            Gleiten ist wie Laufen, nur ohne das Laufen.
            Im Meer war es auch schön. Aber nicht so weit!
            Lass dich treiben. Aber lies die Frage.
            Sternenwind unter den Flossen. Herrlich.
            Ruhig bleiben, weit schauen. So flieg ich.
            Jede Strömung bringt etwas Neues mit.
            Von oben sieht jedes Problem kleiner aus.
        """),
        Pilot.NOVA to lines("""
            Darüber hab ich mal ein Buch gelesen. Oder zwölf.
            Schuhu! Das heißt: Interessante Frage.
            Meine Brille beschlägt vor lauter Wissen.
            Nachts lernt es sich am besten. Sagen Eulen.
            Wer schreibt, der bleibt. Tipp es ruhig selbst!
            Fußnote: Du machst das ausgezeichnet.
            Ich kann den Kopf fast ganz drehen. Praktisch beim Abgucken!
        """),
        Pilot.KERNEL to lines("""
            Vakuum? Eiskälte? Für Bärtierchen ist das Wellness.
            Ich hab acht Beine und keinen einzigen linken Schuh.
            Klein bin ich. Aber unverwüstlich!
            Im Notfall roll ich mich ein. Bewährte Strategie.
            Ich finde immer irgendwo einen Schraubenschlüssel.
            Langsam ist auch ein Tempo.
            Mich haut nichts um. Außer Montage.
            Bärtierchen waren schon ohne Anzug im All. Und kamen wieder!
        """),
        Pilot.PIXEL to lines("""
            Such mich! Ach so, ich steh ja im Rampenlicht.
            Grau kann ich auch. Will ich aber nicht!
            Ein Auge auf die Karten, eins auf dich.
            Heute trag ich Bunt. Morgen auch.
            Jetzt siehst du es, jetzt nicht mehr. Mein bester Trick!
            Ich bin nicht verschwunden. Ich bin dekorativ.
            Zunge raus, Farbe rein!
        """),
        Pilot.OTTA to lines("""
            Kopf oder Zahl? Ich nehm beides.
            Ein Funken gespart ist ein Funken mit Zinsen.
            Otter halten beim Schlafen Händchen. Nur so als Info.
            Mein Lieblingsstein? Geheim. Er ist in der Tasche.
            Gute Antworten sind die beste Geldanlage.
            Ich schwimm gleich eine Runde in der Farbe!
            Wer die Münze wirft, muss sie auch fangen.
        """))
    val powers=mapOf(
        Pilot.BIT to lines("""
            Jede zweite richtige Antwort zählt bei mir *doppelt*.
            Steht hier *×2*? Dann spiel jetzt deine beste Karte!
        """),
        Pilot.VEGA to lines("""
            Die Frage gefällt dir nicht? *Tausch sie*, so oft du willst!
            Lass treiben, was nicht passt. Tauschen kostet *nichts*.
        """),
        Pilot.NOVA to lines("""
            Tipp die Antwort selbst: Dann zählt sie *doppelt*.
            Auch bei Auswahl kannst du *selbst schreiben*. Lohnt sich!
        """),
        Pilot.KERNEL to lines("""
            Richtig geantwortet? Dann bekommst du ein *Werkzeug*.
            Werkzeug ist zum *Benutzen* da. Ich find schon neues!
        """),
        Pilot.PIXEL to lines("""
            Bei jeder Auswahl lass ich *zwei falsche* Antworten verschwinden.
            Zwei falsche weg, *fifty-fifty*. Den Rest schaffst du!
        """),
        Pilot.OTTA to lines("""
            Weißt du es sicher? Dann *wette* darauf!
            Unsicher? Dann wette lieber *nicht*.
        """))
    val shielded=lines("""
        Trau dich! *Ein Fehler* in diesem System ist egal.
        Katzen landen auf den Pfoten. Den *nächsten Fehler* fang ich ab.
    """)
    val pilotRight=mapOf(
        Pilot.LUNA to lines("Schnurrr! Richtig!\nGefangen! Die Antwort gehört uns.\nMiau heißt übrigens: Bravo!"),
        Pilot.BIT to lines("Berechnung bestätigt: richtig!\nPiep piep hurra!\nErgebnis: wahr. Stimmung: großartig."),
        Pilot.VEGA to lines("Wie auf einer Welle. Richtig!\nElegant gelöst. Ich zieh eine Schleife.\nSo leicht fühlt sich Wissen an."),
        Pilot.NOVA to lines("Korrekt! Das zitiere ich.\nSchuhu! Eins mit Sternchen.\nSteht genauso in meinem Buch."),
        Pilot.KERNEL to lines("Stabil! Richtig stabil.\nDas hält. Wie ich.\nRichtig! Darauf eine Rolle."),
        Pilot.PIXEL to lines("Ha! Da werd ich vor Freude bunt.\nRichtig! Neue Farbe, neues Glück.\nDas passt farblich perfekt."),
        Pilot.OTTA to lines("Richtig! Darauf werf ich eine Münze.\nDas zahlt sich aus!\nPlatsch! Reinste Freude."))
    val pilotWrong=mapOf(
        Pilot.LUNA to lines("Daneben gesprungen. Kenn ich.\nPfote drauf: Die nächste sitzt."),
        Pilot.BIT to lines("Fehler gefunden. Lernen gestartet.\nPiep. Bitte noch einmal versuchen."),
        Pilot.VEGA to lines("Gegenwind. Wir drehen eine Schleife.\nAuch eine Flaute geht vorbei."),
        Pilot.NOVA to lines("Interessanter Irrtum! Den merk ich mir.\nEin Kapitel zurück, dann weiter."),
        Pilot.KERNEL to lines("Einrollen, abwarten, weitermachen.\nHalb so wild. Ich hab Schlimmeres überlebt."),
        Pilot.PIXEL to lines("Da bin ich kurz blass geworden.\nFalsche Farbe, nächster Versuch!"),
        Pilot.OTTA to lines("Falsche Seite der Münze. Noch mal!\nVerlust verbucht, Wissen gewonnen."))

    // ---- The end of a landing ---------------------------------------------------------------

    val won=lines("""
        Schau dir das an! Alles deins.
        Bunt! Bunt! Bunt! Ich fass es nicht.
        So hab ich ihn mir vorgestellt.
        Und das alles mit Fragen. Verrückt, oder?
        Hier könnte ich bleiben. Aber es gibt noch mehr Grau!
        Mission erfüllt. Foto fürs Album, bitte!
        In der Mitte hat gerade etwas geblinkt!
        Der Allgorithmus dreht sich schon ein bisschen schneller.
        Du hast ihm seine Farben zurückgegeben.
        Davon erzähl ich noch auf dem nächsten Planeten.
        Ich glaub, der Planet hat gerade Danke gesagt.
        Geschafft! Wer räumt jetzt die Pinsel weg?
        Wieder ein Licht mehr am Himmel.
        Feierabend auf {ort}! Weiter zum nächsten.
    """)
    val wonEarly=lines("""
        Und noch *{n} Versuche* übrig! Die geben extra Funken.
        So schnell? Wir hatten noch *{n} Versuche*!
        *{n} Versuche* gespart. Das sind extra Funken!
    """)
    val wonJust=lines("""
        Und sogar noch *einen Versuch* übrig! Gibt extra Funken.
        *Ein Versuch* bleibt übrig. Den tauschen wir in Funken!
    """)
    val lost=lines("""
        Fast! Die Farbe bleibt, wir kommen wieder.
        Er ist nicht mehr grau. Das zählt!
        Morgen ist auch noch ein Weltraumtag.
        Beim nächsten Mal fangen wir weiter oben an.
        Nicht traurig sein. Schau, wie viel schon leuchtet!
        Was du heute verstanden hast, nimmt dir keiner.
        Kurze Pause, dann noch mal. Ich warte hier.
    """)

    /** For the days of a holiday only. */
    val byFeast=mapOf(
        Feast.CHRISTMAS to lines("""
            Schau, ein Tannenbaum! Wer hat den denn hierhergeflogen?
            Schnee im All. Frag nicht, wie. Genieß es einfach.
            Die Kugeln am Fenster hab ich selbst aufgehängt. Fast alle.
            Eine Frage noch, dann gibt's Plätzchen. Na gut, zwei.
            Im Päckchen da drüben? Bestimmt Farbe.
            Oh du bunte! So geht das Lied doch, oder?
        """),
        Feast.SILVESTER to lines("""
            Die Rakete in der Flasche ist kleiner als unsere. Zum Glück.
            Guter Vorsatz: mehr fragen. Fangen wir gleich an!
            Drei, zwei, eins … ach, erst die Antwort!
            Ein bisschen Farbe noch, bevor das Jahr um ist.
            So viel Feuerwerk! Und trotzdem ist es ganz leise im All.
        """),
        Feast.NEWYEAR to lines("""
            Frohes neues Jahr! Das Schwein hier bringt uns Glück.
            Neues Jahr, neue Fragen. Ich freu mich drauf!
            Das Hufeisen hängt richtig herum. Ich hab nachgesehen.
            Erster Vorsatz: diesen Ort bunt machen. Zweiter: den nächsten.
            Ein Jahr ist eine Runde um die Sonne. Auf zur nächsten!
        """),
        Feast.CARNIVAL to lines("""
            Alaaf! Helau! Such dir eins aus, ich mach mit.
            Endlich wird mal *Konfetti* geworfen statt nur Farbe!
            Ich geh dieses Jahr als ich. Steht mir am besten.
            Grau ist kein Kostüm. Also her mit der Farbe!
        """),
        Feast.EASTER to lines("""
            Da liegen Eier! Ob hier ein Weltraumhase wohnt?
            Bunte Eier haben sie schon. Fehlt nur der Planet.
            Suchen kann ich gut. Finden musst du.
            Ein Nest auf {ort}? Das war ich nicht. Ehrlich!
        """),
        Feast.MAYDAY to lines("""
            Ein Maibaum im All! Der wächst hier ganz ohne Regen.
            Heute ist Tag der Arbeit. Schön, dass du trotzdem da bist!
            Bänder, Blüten, bunte Farben. So mag ich den Mai.
        """),
        Feast.ASCENSION to lines("""
            Ein Ballon! Damit bräuchten wir hierher etwas länger.
            Heute geht's hoch hinaus. Na ja, wie immer bei uns.
            Feiertag! Wir machen einen Ausflug und du kennst den Weg.
        """),
        Feast.PENTECOST to lines("""
            Riechst du das? Pfingstrosen! Durch den Helm leider nicht.
            Hier blüht schon was. Den Rest malen wir dazu.
            Lange Wochenenden sind gut für lange Gedanken.
        """),
        Feast.UNITY to lines("""
            Zwei Hälften, ein Ganzes. Das gilt für Planeten auch.
            Heute wird gefeiert, dass zusammen mehr geht als allein.
            Du und ich, wir sind auch ein ganz gutes Team.
        """),
        Feast.HALLOWEEN to lines("""
            Süßes oder Saures? Ich nehme eine richtige Antwort.
            Hab keine Angst, der Kürbis schaut nur so.
            Buh! … Hat nicht geklappt, oder?
            Grau und still hier. Gruselig genug für heute.
        """),
        Feast.MARTIN to lines("""
            Ich geh mit meiner Laterne, und die Sterne gehen mit.
            Licht teilen macht es nicht dunkler. Wissen auch nicht.
            Die Laterne passt auf uns auf. Und auf die Farbe.
        """))

    /** Everything that can be said, for the checks. */
    val all get()=listOf(landed,hovering,frozen,tiny,again,star,hole,guide,fresh,many,two,one,right,rightStreak,rightBig,rightClose,
        rightHard,rightCalc,rightRematch,rightNew,rushed,wrong,wrongAgain,wrongAudit,wrongStreak,saved,skipped,study,game,nearGoal,halfway,
        swap,chainOne,chainTwo,chainMore,sealRematch,sealFocus,sealDue,sealNew,toolbox,order,fragile,jokes,story,space,rocky,gassy,icy,dwarf,sunny,pulling,poked,shielded,won,wonEarly,wonJust,lost)
        .flatten()+listOf(rules,bySubject,byPilot,powers,pilotRight,pilotWrong,byFeast).flatMap { it.values.flatten() }
}

/**
 * Picks what the pilot says next. It remembers the last lines across landings, so nothing comes back soon, and mixes
 * tips that fit the table right now with small talk. Reads the game, never changes it.
 */
class Chatter(private val rnd:Random=Random.Default,private val feast:()->Feast?={ null }) {
    private val recent=ArrayDeque<String>()
    /** What the small talk was about last, so tips and jokes take turns. */
    private var tips=false

    private fun pick(pool:List<String>):String {
        val open=pool.filter { it !in recent }
        // All heard lately: the one that was said longest ago.
        val line=if(open.isNotEmpty())open.random(rnd) else pool.minBy { recent.lastIndexOf(it) }
        recent.remove(line)
        recent.addLast(line)
        while(recent.size>MEMORY)recent.removeFirst()
        return line
    }
    private fun say(say:Say,pool:List<String>,v:Voyage,f:Fight):Line {
        val missing=short(kotlin.math.ceil((f.target-f.score).coerceAtLeast(0.0)))
        val name=v.arena?.name ?: "Die Sonne"
        // In the middle of a system nobody stands on a planet.
        val fits=if(v.arena==null)pool.filter { "Planet" !in it }.ifEmpty { pool } else pool
        return Line(say,pick(fits).replace("{n}","${f.turns}").replace("{p}",missing).replace("{ort}",name)
            .replace("{serie}","${v.streak}").replace("{plus}",short(f.last?.gain ?: 0.0)).replace("{tausch}","${f.swaps}"))
    }

    /** Something about the holiday, as long as it is news. */
    private fun festive()=feast()?.let { Script.byFeast.getValue(it) }?.takeIf { all->all.any { it !in recent } }

    /** The first words after touchdown, or before a sun. */
    fun hello(v:Voyage,f:Fight):Line {
        if(f.kept<=0 && rnd.nextInt(3)==0)festive()?.let { return say(Say.HELLO,it,v,f) }
        val kind=v.arena?.kind ?: f.stop
        return say(Say.HELLO,when {
            f.rival==SINGULARITY_ID->Script.hole
            f.kept>0->Script.again
            f.rival>=0 || kind==Stop.SUN->Script.star
            // Half the time something that belongs to this kind of planet only.
            kind==Stop.BIG->Script.hovering
            kind==Stop.ICE && rnd.nextBoolean()->Script.frozen
            kind==Stop.DWARF && rnd.nextBoolean()->Script.tiny
            else->Script.landed
        },v,f)
    }
    /** What is different at this star. */
    fun rules(v:Voyage,f:Fight)=f.rules.mapNotNull { Script.rules[it] }.map { say(Say.RULE,it,v,f) }
    fun guide(v:Voyage,f:Fight)=say(Say.GUIDE,Script.guide,v,f)

    /** How many tries are left, never twice in the same words. */
    fun count(v:Voyage,f:Fight)=say(Say.COUNT,when {
        f.turns<=1->Script.one
        f.turns==2->Script.two
        f.played.isEmpty()->Script.fresh+Script.many
        else->Script.many
    },v,f)

    /** The answer to the last answer. */
    fun reaction(v:Voyage,f:Fight):Line? {
        val last=f.last ?: return null
        val left=(f.target-f.score)/f.target.coerceAtLeast(1.0)
        if(last.skipped)return say(Say.WRONG,Script.skipped,v,f)
        if(!last.correct) {
            val before=f.played.getOrNull(f.played.size-2)
            return say(Say.WRONG,when {
                last.shield || last.card.seal==Seal.NEW && v.streak>0->Script.saved
                last.penalty>0->Script.wrongAudit
                before!=null && !before.correct && !before.skipped->Script.wrongAgain
                f.played.size>2 && f.played.dropLast(1).takeLast(2).all { it.correct } && rnd.nextBoolean()->Script.wrongStreak
                rnd.nextInt(4)==0->Script.pilotWrong.getValue(v.pilot)
                else->Script.wrong
            },v,f)
        }
        // Everything that fits this answer gets a chance; the plain cheer stays the most common.
        val fits=buildList {
            add(Script.right);add(Script.right);add(Script.pilotRight.getValue(v.pilot))
            if(v.streak>=3) { add(Script.rightStreak);add(Script.rightStreak) }
            if(last.gain>=f.target*.4) { add(Script.rightBig);add(Script.rightBig) }
            if(left<.2) { add(Script.rightClose);add(Script.rightClose) }
            if(last.card.seal==Seal.REMATCH) { add(Script.rightRematch);add(Script.rightRematch) }
            if(last.card.seal==Seal.NEW)add(Script.rightNew)
            when(last.card.format) {
                Format.NUMBER->add(Script.rightCalc)
                Format.TYPED,Format.FREE,Format.GAP->add(Script.rightHard)
                Format.RUSH->{ add(Script.rushed);add(Script.rushed) }
                else->Unit
            }
        }
        return say(Say.RIGHT,fits.random(rnd),v,f)
    }

    /** Hints that are true for the table as it is now. */
    private fun useful(v:Voyage,f:Fight):List<List<String>> = buildList {
        val seals=f.hand.map { it.seal }
        val share=f.score/f.target.coerceAtLeast(1.0)
        if(share>=.75)add(Script.nearGoal) else if(share in 0.45..0.6)add(Script.halfway)
        if(f.swaps>0 && v.pilot!=Pilot.VEGA)add(Script.swap)
        when { v.streak==1->add(Script.chainOne);v.streak==2->add(Script.chainTwo);v.streak>2->add(Script.chainMore) }
        if(Seal.REMATCH in seals)add(Script.sealRematch)
        if(Seal.FOCUS in seals)add(Script.sealFocus)
        if(Seal.DUE in seals)add(Script.sealDue)
        if(Seal.NEW in seals && v.streak>0)add(Script.sealNew)
        if(v.tools.isNotEmpty())add(Script.toolbox)
        if(v.modules.size>1)add(Script.order)
        if(v.hulls==1)add(Script.fragile)
        if(v.pilot==Pilot.LUNA) { if(v.forgives)add(Script.shielded) }
        else if(when(v.pilot) {
                Pilot.OTTA->v.funds>0
                Pilot.PIXEL->f.hand.any { it.format==Format.CHOICE }
                Pilot.VEGA->f.swaps>0
                else->true
            })add(Script.powers.getValue(v.pilot))
    }
    /** True things about space: half the time about places like this one, as long as there is news. */
    private fun facts(v:Voyage,f:Fight):List<String> {
        val here=when {
            f.rival==SINGULARITY_ID->Script.pulling
            v.arena==null || f.rival>=0->Script.sunny
            else->when(v.arena?.kind ?: f.stop) {
                Stop.BIG->Script.gassy
                Stop.ICE->Script.icy
                Stop.DWARF->Script.dwarf
                else->Script.rocky
            }
        }
        return if(rnd.nextBoolean() && here.any { it !in recent })here else Script.space
    }
    /** Something to fill the silence: a tip and a bit of fun take turns. */
    fun aside(v:Voyage,f:Fight):Line {
        tips=!tips
        val subject=v.arena?.subject ?: Subject.of(f.subject)
        if(tips) {
            // A hint that was given a moment ago waits until it is news again.
            val now=useful(v,f).filter { group->group.any { it !in recent } }
            return say(Say.TIP,if(now.isNotEmpty() && rnd.nextInt(3)>0)now.random(rnd) else if(rnd.nextInt(3)==0)Script.game else Script.study,v,f)
        }
        if(rnd.nextInt(4)==0)festive()?.let { return say(Say.JOKE,it,v,f) }
        return say(Say.JOKE,when(rnd.nextInt(10)) {
            0,1->subject?.let { Script.bySubject[it] } ?: Script.jokes
            2,3->Script.byPilot.getValue(v.pilot)
            4->Script.story
            5,6,7->facts(v,f)
            else->Script.jokes
        },v,f)
    }
    /** Tapped: now and then a joke, otherwise the tries again. */
    fun poke(v:Voyage,f:Fight,taps:Int)=if(taps%2==0)say(Say.POKE,Script.poked,v,f) else count(v,f)

    fun end(v:Voyage,f:Fight)=say(Say.END,when {
        !f.won->Script.lost
        f.turns>0 && rnd.nextInt(3)==0->if(f.turns==1)Script.wonJust else Script.wonEarly
        else->Script.won
    },v,f)

    private companion object { const val MEMORY=140 }
}
