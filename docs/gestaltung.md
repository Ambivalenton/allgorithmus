# Gestaltung

Allgorithmus soll sich wie ein Spiel anfühlen und trotzdem in jeder Lage lesbar bleiben. Diese Seite hält fest, nach welchen Regeln die Oberfläche gebaut ist, damit neue Bildschirme dazu passen.

## Schrift

| Rolle | Schrift | Einsatz |
|---|---|---|
| Text und Titel | Atkinson Hyperlegible Next | Fragen, Antworten, Erklärungen, Knöpfe, Überschriften, Etiketten |
| Zahlen | Martian Mono (Breite 87,5) | Punkte, Zähler, Uhren |

Etiketten über Abschnitten stehen in normaler Schreibweise und halbfetter Textschrift, nie in Großbuchstaben oder Monospace. Eine verspielte Serifenschrift für Titel wurde bewusst entfernt, weil sie als typisches Merkmal generierter Oberflächen gilt.

Beide stehen unter der SIL Open Font License 1.1 und liegen als lateinische Teilmengen in `app/src/main/res/font/`. Die Lizenztexte stehen in `docs/lizenzen/` und in der App unter `assets/schrift-lizenz.txt`.

Deutsche Komposita werden nie mitten im Wort abgeschnitten. Alle Textstile trennen mit der deutschen Silbentrennung des Systems. Wo der Platz sehr knapp ist (Handkarten, Module), schrumpft `FitWords` die Schrift, bis das längste Wort in eine Zeile passt. Reicht das nicht, setzt eine einfache Silbenregel weiche Trennstriche: Ta-schen-rech-ner, Ar-beits-platz, Ver-ord-nung.

Beschriftungen in einer Reihe haben alle dieselbe Größe (`evenSize`): die größte, bei der auch die längste passt. Zusammengesetzte Wörter trennen zuerst an ihrer Naht (`seam`, neue Endungen in `compoundTails`). Aufzählungen mit Punkt zeigen nur ganze Teile (`WholeParts`). Wo Inhalt weiterläuft, blendet der Rand weich aus (`softScroll` statt `verticalScroll`). Eine Zeile, deren Platz vom Nachbarn abhängt, nutzt `OneLine`: Sie wird kleiner, bevor ein Buchstabe fehlt. `FlowTest` prüft das bei jedem Bild.

## Farbe

Der Rahmen bleibt neutral: Tinte und Mondlicht. Farbe trägt immer eine Bedeutung:
- das Fach (app-weit gleich, von den Planeten bis zu den Karten und Galaxien),
- Farbe als Punktewert (blau) und Multiplikator (rot),
- Gewinn (Honig),
- richtig oder falsch.

Die Lichtstimmung des Hintergrunds folgt dem Sternsystem: ruhig, rot pulsierend bei einer Supernova, violett gedämpft beim Schwarzen Loch.

## Knöpfe sind Nebel

Jeder Knopf ist ein kleines Fenster ins All (`Nebula.kt`):
- **Rand:** bewegt sich in drei überlagerten, ungleichmäßigen Wellen wie die Haut eines Tropfens.
- **Inneres:** vier Gaswolken ziehen auf Lissajous-Bahnen hindurch. Ihre Farben sind von der Knopffarbe abgeleitet und um den Farbkreis gedreht. Dazu kommen ein dunkles Staubband, funkelnde Sterne und ein leuchtender Rand.
- **Druck:** gibt nach, und nach dem Loslassen schwappt die Flüssigkeit zurück. Die Wellen schwingen ein paar Mal über die Ruhelage hinaus.

| Element | Nebel |
|---|---|
| Hauptknopf (`Action`) | voll leuchtend, mit Schein |
| Zünden | Feuer aus Amber, Orange, Koralle und Violett, mit Flamme unter dem Knopf, Rückstoß und Farbwelle zum Zielbalken |
| Weiß ich nicht (nur im Quiz), Ghost | leiser Nebel ohne Schein |
| Antworten | ruhiger Nebel in der Buchstabenfarbe; gewählt, richtig oder falsch wird er dichter |
| Auswahl (Flugmodus, Reiter, Fächer, Spielarten, Segmente, Navigation) | gewählt leuchtet der Nebel, sonst ruht er als stiller Rauch |
| Regler | gefüllte Spur aus Nebel, Kugel als Griff, Funkenschweif beim Ziehen |

Alle Nebel laufen an einer gemeinsamen Uhr. Druck und Schwappen verändern nur die Form, nie die Zeit der Wolken: sonst springen sie beim Tippen hin und her und die Farben wechseln. Ist ein Knopf kurz beschäftigt, blendet er seine Farben in einer halben Sekunde ab, statt umzuspringen. Beim Antippen läuft ein kleiner Lichtring (Ripple) vom Finger nach außen. Sonst leuchtet nichts auf, und keine Feder schwingt über ihre Ruhelage: Eine Berührung ohne Klick darf die Farben nicht an- und ausgehen lassen (`LiquidTest.abortedTouchDoesNotPulse`). Mit **Bewegung reduzieren** steht sie still, Wellen und Schwappen entfallen.

### Berührung

Knöpfe, Antworten und Auswahlflächen spüren den Finger. Setzt er auf, wölbt sich die Haut an der nächsten Stelle leicht zu ihm hin, und ein kleiner Lichtring läuft von dort nach außen. Die Gaswolken bleiben auf ihrer Bahn. Beim Loslassen legt sich die Haut ohne Nachschwingen zurück.

Ein ganzer Tipp lässt den Tropfen nachschwingen wie Wackelpudding: erst breiter und flacher, dann schmaler und höher, ein paar Mal, schnell ausklingend, mit dem Drehpunkt dort, wo der Finger lag. Wellen laufen dabei um den Rand. Ein Knopf, der gerade nicht bereit ist, fühlt sich unter dem Finger flüssig an, schwingt aber nicht nach.

**Gleiten (`Flow.kt`):** Was hin und her gleitet (Navigation, Segmente, Schalter, Regler, die zwei Knöpfe im Lexikon), ist ein einziger simulierter Körper. Er zieht sich unterwegs lang und wird flacher, staucht sich beim Bremsen und wird höher, schwingt etwas über und zurück, und die Leiste wölbt sich um ihn. Neue gleitende Elemente nehmen `rememberFlow` und `flow`, keine eigene Feder.

**Knopf wird Seite (`Tide.kt`):** Der Knopf schwillt über den Bildschirm, dahinter wechselt der Ort, dann klart die Flüssigkeit auf. Zurück läuft sie in den Knopf.

**Zeichen in Kopfzeilen (`livingSign`):** bewegen sich immer, aber so langsam, dass es erst beim Hinsehen auffällt. Bei reduzierter Bewegung ruhen sie.

Die Berührung wird nur gelesen, nicht verbraucht. Klicks, Schalter und Scrollen funktionieren unverändert, und wer zum Scrollen über einen Knopf wischt, löst kein Nachschwingen aus. Licht und Welle liegen unter dem dunklen Lesekern, die Beschriftung bleibt lesbar. Mit **Bewegung reduzieren** bleibt die Oberfläche still. Die Haptik kommt weiter vom Klick selbst, damit ein Wisch über die Liste nicht bei jedem Knopf vibriert.

### Lesbarkeit

Die Beschriftung steht immer hell mit weichem Schatten auf einem dunklen Lesekern in der Mitte des Knopfs. Die Farbe lebt an den Rändern. Der Untergrund jedes Nebels ist ein dunkles Blauschwarz, auch im hellen Design. So bleibt der Kontrast unabhängig davon, wohin die Wolken gerade ziehen.

Gemessen in den Bildschirmaufnahmen der Tests (WCAG-Kontrast; Hintergrund mindestens 3 px neben der Schrift, im Textbereich):

| Knopf | typisch | ungünstigste 10 % des Hintergrunds |
|---|---|---|
| Landen | 14,1 : 1 | 7,2 : 1 |
| Karte spielen | 15,5 : 1 | 6,2 : 1 |
| Zünden | 11,6 : 1 | 4,7 : 1 |
| Weiß ich nicht | 15,1 : 1 | 9,7 : 1 |
| Antwortkacheln | 11,9–14,8 : 1 | 6,3–14,0 : 1 |
| Quiz starten | 10,8 : 1 | 6,1 : 1 |
| Flugmodus | 11,0 : 1 | 7,8 : 1 |
| Fächer-Auswahl | 13,4 : 1 | 10,4 : 1 |

Damit erreicht jede gemessene Beschriftung auch an der ungünstigsten Stelle mindestens WCAG AA (4,5 : 1). Das Messskript liegt nicht im Repository. Es zählt helle, ungesättigte Pixel als Schrift und alles mindestens 3 px daneben als Hintergrund.

## Alles auf einen Blick

Kein Bildschirm soll scrollen müssen. Jede Ansicht ist für 390 × 844 dp gebaut und bleibt bis 320 × 640 dp vollständig:
- **Aufgabe:** Die Frage steht in einem Rahmen mit Fach, Niveau und Lernfeld. Nach dem Prüfen zeigt die untere Leiste Urteil, Erklärung und Weiter zusammen, die Antworten schrumpfen zu schmalen Zeilen.
- **Seltenes und Ausführliches** liegt in Blättern mit Reitern (Bordcomputer, Filter im Quiz, Lösung einer einzelnen Aufgabe in der Auswertung) statt in langen Listen.
- **Blätter rutschen nicht nach:** `SheetGuard` verbraucht den Rest eines Wischs am Listenende, damit das Blatt nicht eine halbe Sekunde später mitzieht.
- Nur wenn ein Inhalt wirklich nicht passt (sehr lange Fragen mit großer Grafik), scrollt der Mittelteil, nie Kopf und Knöpfe.

## Module sind Speichermedien

Jedes Modul sieht aus wie ein echtes Speichermedium (`Media.kt`). Die Form folgt dem, was das Modul bewirkt. Auf dem Etikett steht die genaue Zahl (`Readings.kt`): „+35“ mit Tropfen, „+4“ mit ×, „×2,5“, „+10/30“, wenn es auf die Karte ankommt. Zahl und Zeichen haben die Farbe des Moduls und sind in das vertiefte Etikett eingelassen: dunkle Kante oben, helle unten. Auf einem grauen Modul stehen sie also in Grau. Die Zahl folgt dem Spielstand, und beim Ändern schwillt sie kurz an. `VoyageTest.theNumbersOnAModuleAreTheOnesItScoresWith` vergleicht sie mit der Wertung. Das Zeichen der Modulart (`Emblem`) füllt sehr blass von oben rechts den größten Teil der Blase.

| Wirkung | Form | Zeichen |
|---|---|---|
| Farbe | Speicherkarte | Tropfen mit + |
| Multiplikator + | Micro-Speicherkarte | × mit + |
| Multiplikator × | Scheibe, Zahl in der Mitte | × mit × |
| Wirtschaft | Stick | Funken-Münze |
| Regelbrecher | Diskette | Schild |
| Wachstum | Festplatte | steigende Balken |

- **Farbe:** Sie zeigt nur die Seltenheit: Silber, Blau, Violett, Gold.
- **Besondere Ausführungen** haben je einen eigenen Schimmer in der Farbe der Seltenheit (`sheen`): Chrom spiegelt einen Horizont, Nebel zieht in Wolken mit Sternen, Polarlicht fällt in feinen Schleiern, Antimaterie ist schwarz mit Ringen, die nach innen laufen. Seltene, sehr seltene und legendäre Module haben auch ohne Ausführung ein eigenes Muster.
- **Aufwertung:** Um das Medium wächst ein Lichtring, je Stufe ein Bogen. Steigt ein Modul auf, leuchtet es und viele Pfeile steigen durch das Modul nach oben (`Buffs`, `BuffWatch`), im Shop und am Tisch, sobald keine Blase es mehr verdeckt. Ein Text dazu erscheint nicht. Mit **Bewegung reduzieren** blenden drei Pfeile nur ein und aus. Die Zahl auf dem Etikett enthält die Aufwertung schon, die Stufe steht in der Blase.
- **Name:** In Texten heißen Module „Taschenrechner-Modul“, „Kritischer-Pfad-Modul“. Die Form wird nie genannt.
- Alle Medien füllen dieselbe Kachel (62 × 84 dp). Die Haut ist nur sehr leicht flüssig: Der Rand atmet kaum, wölbt sich zum Finger, ein Tipp lässt das Medium kurz nachschwingen. Licht zieht langsam über die Oberfläche.
- Freie Plätze sind dezente, gestrichelte Kreise, die ebenso leicht atmen und dem Finger nachgeben.

## Aufgabentypen und Fächer

Die acht Fragenarten haben je eine klare, benennbare Farbe: Blau = Auswahl, Gelb = Lücke, Violett = Mehrfachwahl, Orange = Rechnen, Grün = Getippt, Rot = Freitext, Türkis = Wahr oder falsch, Pink = Fragenhagel.  Auf einer Karte trägt der Rahmen den Aufgabentyp und die Fläche das Fach. Die Sternkarten zeigen nur noch „Farbe = Aufgabentyp“, den Farbnamen in Farbe, den Typ neutral.

**Die 13 Fächer** haben je eine Farbe mit eigenem Namen (`Subjects.kt`): IT-Sicherheit Rot, BWL Orange, Beschaffung Gelb, Prozesse Limette, Digitalisierung Grün, Datenanalyse Türkis, Projekte Bronze, IT-Arbeitsplatz Himmelblau, Netzwerke Blau, Software Violett, Datenbanken Elfenbein, Marketing Pink, WiSo Purpur. Nur Elfenbein ist blass, alle anderen Farben sind kräftig: Zwei blasse Töne ließen sich in einer leuchtenden Galaxie nicht unterscheiden, und ein dunkler Ton sieht dort wie sein heller Nachbar aus. `GalaxyTest` misst den Abstand jedes Paars und den Kontrast.

## Anleitung

„So geht's“ (`Help.kt`, Szenen in `HelpScenes.kt`) steht hinter dem Fragezeichen der Startseite, im Bordcomputer und in den Einstellungen. Es gibt nur diese eine Hilfe. Sie liegt in einem eigenen Fenster über allem: Eine Frage oder ein Kampf wartet darunter unverändert.
- **Himmelskarte:** Elf Themen liegen an einem Weg aus Sternenstaub, alle auf einen Blick. Die Rakete wartet hinter dem Thema, das zuletzt offen war. Gelesene Themen tragen einen Haken und färben ihren Teil des Himmels (`Log`, bleibt auf dem Gerät). Sind alle gelesen, feiert Luna am Rand der Karte einmal.
- **Seite:** oben eine kleine Szene, darunter Titel, höchstens drei kurze Sätze und eine Merkformel. Wischen, Pfeile oder die Rakete im Kurs oben führen weiter. Jedes Thema hat sein eigenes Himmelslicht (`skyOf`), das beim Blättern überblendet.
- **Farbige Wörter** nur für das, was im Spiel dieselbe Farbe hat: Farbe blau, Multiplikator rot, Funken und Shop golden.
- **Szenen spielen jeden Satz der Seite vor**, mit den echten Welten, Figuren, Raketen und Modulen. Jede ist eine Schleife aus wenigen Schritten (`Topic.steps`) und wird nur aus Schritt, Fortschritt und Uhr gezeichnet (`Shot`). Die passende Marke der Merkformel leuchtet mit (`Topic.cues`). Ein Tipp spielt sofort den nächsten Schritt, und die Figur hüpft. Die Zahlen darin stimmen mit der Wertung überein.
- **Tiefe (`depth`):** Jede Ebene hat einen Abstand von −1 (fern) bis 1 (nah). Beim Wischen und Neigen bewegen sich nahe Ebenen weiter als ferne. Am Ende des Wischens sind alle Ebenen mit ihrer Seite verschwunden, sonst stünden ferne Planeten der Nachbarseite noch im Bild und verschwänden schlagartig (`HelpTest.nothingStaysBehindWhenAPageIsTurned`).
- Mit **Bewegung reduzieren** steht jede Szene bei ihrem aussagekräftigsten Schritt (`Topic.still`), ein Tipp blättert ohne Bewegung weiter.
- Eine neue Regel ersetzt eine alte oder gehört an die Stelle im Spiel, an der man sie braucht. `HelpTest` prüft, dass bei 320 × 640 dp und bei 130 % Schrift nichts scrollt.

## Shop

Der Shop passt ohne Scrollen auf einen Bildschirm. Module stehen als Zeilen untereinander: das Medium, Name, Wirkung und ein kleiner Kaufknopf. Pakete und Gutscheine teilen sich eine Reihe darunter. Auf kurzen Bildschirmen tritt Mira mit ihrem Spruch zurück, der Hinweis entfällt und die Beschreibungen der kleinen Angebote werden ausgeblendet. Weiterfliegen bleibt immer sichtbar.

## Kampfbühne

Oben am Kartentisch steht die Pilotin oder der Pilot auf dem Planeten, auf dem die Rakete gelandet ist (`Stage.kt`):
- **Fester Platz:** Planet, Figur und Zahlen hängen nur von der Bildschirmgröße ab (`StageFrame`), nie von der gewählten Karte. Die Beschreibung unter der Hand hat immer eine Zeile für das Thema und zwei für den Hinweis. Module und Werkzeuge sammeln sich am unteren Rand und dürfen nur den auslaufenden Planeten verdecken.
- **Die Mitte gehört dem Punktestand:** in der oberen Hälfte des Planeten groß die erreichten Punkte, in der unteren sehr fett das Ziel, dessen Ziffern selbst das schwarz-weiße Karo einer Ziellinie tragen (ohne Flaggenzeichen). Die Punkte zeigen mit ihrer Farbe die Nähe zum Ziel: Rot, Orange, Gold, Limette und erst ab dem Ziel Grün (`nearness`). Beides liegt gewölbt auf der Kugel und schwimmt langsam ein wenig mit, bei reduzierter Bewegung steht es still (`Curved.kt`). Ein weißer Rand in den Ziffern und offene Löcher halten das Karo lesbar. Wie viele Versuche übrig sind, sagt die Figur. Die Größe richtet sich nach der Kugel, damit bei großer Schrift nichts abgeschnitten wird. Die Zahl zählt hoch, während der Tropfen wächst. Figur und Rakete stehen kleiner rechts auf gleicher Höhe.
- **Das Ergebnis ist ein Fest (`Debrief`, `Triumph.kt`):** Die Welt nimmt allen Platz ein, den die Abrechnung übrig lässt. Punkte und Ziel stehen auf ihr wie während der Landung, die Punkte zählen noch einmal hoch. Erst wenn sie das Ziel erreichen, beginnt ein Feuerwerk aus flüssigem Licht in den Farben der Welt und Gold: fünf Schüsse mit einem großen am Ende, danach steigt immer wieder einer auf. Jeder öffnet sich als Kugel, Ring, Trauerweide oder Kugel in der Kugel, zieht Leuchtspuren und beleuchtet den Planeten von seiner Seite. Nach einer Niederlage bleibt es ruhig. „Weiter“ ist von Anfang an antippbar. Bei reduzierter Bewegung stehen nur die Strahlen still am Himmel.
- **Gelandet:** Die Figur läuft oben auf dem Planeten, ihre Rakete steht auf den Flossen daneben. Wo Farbe ist, hinterlässt sie bunte Spuren. Beim Laufen folgen die Schritte dem Weg, nicht der Uhr.
- **Gasriese und Sonne:** Es gibt nichts zum Stehen. Die Ansicht ist weiter herausgezoomt, die Rakete schwebt auf kleiner Flamme, die Figur treibt an einem Kabel außerhalb der Rakete.
- **Eigene Nummern (`Acts.kt`):** Luna jagt einen Lichtpunkt, Bit tanzt im Takt, Vega gleitet, Nova liest, Kernel rollt sich ein und kugelt los, Pixel tarnt sich, Otta wirft die Münze. Dazu kann jede Figur einen Regenbogen malen, mit Farbtropfen jonglieren, winken, tanzen, sich setzen, Kiesel kicken, einnicken, einer Sternschnuppe nachsehen, die Rakete tätscheln und mehr. Keine Nummer kommt zweimal kurz hintereinander.
- **Reaktionen:** Freude und Enttäuschung haben je mehrere Varianten, die sich abwechseln. Antippen bringt jedes Mal etwas anderes, beim vierten Mal die eigene Nummer. Wird eine andere Karte gewählt, schaut die Figur kurz zur Hand.
- **Jede Figur hat ihre eigene Spielregel** (`Crew.kt`). Sie passt in einen Satz, den jemand ohne Vorwissen sofort versteht, also ohne Farbe, Multiplikator oder Fragenart:
  - Luna: ein Fehler pro System ist egal, neun Mal auf der ganzen Reise. Solange einer frei ist, kreist eine Pfote um sie.
  - Bit: jede zweite richtige Antwort zählt doppelt. Ist sie dran, gehen Schallringe von Bit aus.
  - Vega: tauschen ohne Grenze. Getauschte Karten kommen unter den Stapel. Um sie fließt die Strömung.
  - Nova: selbst getippte Antworten zählen doppelt, auch bei Fragen mit Auswahl. Um sie kreisen beschriebene Seiten.
  - Kernel: ein Werkzeug für jede richtige Antwort, höchstens drei auf einmal. Sie kreisen um die Figur.
  - Pixel: bei jeder Auswahl verschwinden kurz nach dem Erscheinen zwei falsche Antworten, eine bleibt immer.
  - Otta: eine Wette von 3 Funken auf die nächste Antwort. Die Münzen schweben über dem Kopf, bis die Antwort da ist.
- **Der Planet ist die Anzeige:** Er hängt als ganze Kugel in der Mitte und ist am Anfang grau. Bei einer richtigen Antwort schickt die Figur einen Tropfen, der eintaucht, spritzt und den Pegel hebt (`Colours.kt`). Die Farbe ist zäh wie Öl: Beim Neigen läuft oben eine Welle, darunter bewegt sich fast nichts. Unter dem Pegel liegt die echte Oberfläche des Planeten in Farbe, darüber dieselbe in Grau.
- **Flüssiges Licht (`Molten.kt`):** Was aus der Farbe herausspritzt, sind nie einzelne Kugeln. Alle Tropfen bilden zusammen eine Haut, die anschwillt, Hälse zieht, reißt und wieder verschmilzt. Ist die Welt voll, schwillt ihre Haut an und wirft lange Zungen aus, die in Tropfen zerfallen, schweben und zurückfallen. Jeder Tropfen, der heimkommt, gibt Licht und einen leisen Tick. Ab Android 13 zeichnet das ein Shader, davor eine Ebene mit harter Alphakante in derselben Form. Leuchten heißt im dunklen Design addiertes Licht, im hellen dünn aufgetragene Farbe (`Molten.light`). `ColourTest.dropsMeltIntoEachOther` schreibt beide Fassungen als Bild.
- **Licht und Haptik beim Füllen:** Der Einschlag gibt einen Lichtblitz und Strahlen, der steigende Pegel immer kräftigere Ticks, das volle Rund eine weiche Lichtwelle und einen schweren Schlag. Das ist die eine Stelle, an der etwas leuchten darf. Mit **Bewegung reduzieren** springt der Pegel ohne Schwappen auf seinen Stand.
- **Große Zahlen:** bis 999.999 ausgeschrieben, dann Mio., Mrd., Bio., Brd., Trill., danach wissenschaftlich, etwa 3,4 × 10²¹ (`worldly`). Es wird immer abgerundet.
- Mit **Bewegung reduzieren** steht alles still: Figur in Ruhe, Tropfen sofort in seiner Größe.

## Sprechblasen

Auf jedem Planeten und vor jeder Sonne spricht die Figur (`Speech.kt`, Texte in `Lines.kt`):
- **Form:** derselbe flüssige Tropfen wie die Knöpfe, aber hell: Papierweiß mit pastelligen Wolken in den Farben von Figur und Fach, dunkle Schrift, weicher Schatten. Der Zipfel fließt aus der Haut, zeigt zum Kopf und folgt der Figur beim Laufen. Jeder neue Satz schickt eine Welle durch den Rand.
- **Platz:** links neben der Figur, unter dem Namen des Planeten (`StageFrame.speech`). Auf sehr kleinen Bildschirmen nimmt die Blase den Platz des Namens ein und geht zwischendurch wieder.
- **Ablauf:** Begrüßung oder Reaktion auf die Antwort, Besonderheit des Sterns, dann die übrigen Versuche. Danach wechseln sich Tipps und Sprüche ab, dazwischen kommen die Versuche in immer neuen Worten. Bleibt der Tisch liegen, ruht die Blase nach einer Weile bei den Versuchen.
- **Antippen** von Figur oder Blase bringt abwechselnd einen Spruch und die Versuche.
- **Tipps** stimmen immer für den Tisch, wie er gerade liegt: Serie, Siegel auf der Hand, Tausch, Werkzeuge, Fähigkeit der Figur.
- Mit **Bewegung reduzieren** steht die Blase still und bleibt nach Reaktion und Versuchen stehen.

**Neue Sätze** kommen in `Script`, höchstens 76 Zeichen, eine Zeile pro Satz. Was zählt, steht zwischen Sternchen und wird fett. `SpeechTest` prüft Länge, Wortschatz, Doppelte und ob jeder Satz in jede Blase passt.

**Keine Aussagen über die Ausbildung selbst** (Probezeit, Berufsschule, Azubis): Auch Umschüler und andere legen dieselbe Prüfung ab. Stattdessen erzählen die Figuren echte Weltraumfakten mit den Namen unseres Universums, passend zum Ort (`docs/weltraumfakten.md`).

## Planeten

Jeder Planet hat eine eigene, berechnete Oberfläche (`Globes.kt`). Aufgeklebte Kugeln, Kreise oder Glanzpunkte gibt es nicht.
- **Landschaft je Fach (`lands`):** Gesteinsplaneten zeigen, worum es geht, bleiben aber Geologie. Sicherheit: Panzerplatten, BWL: Dünen, Beschaffung: Terrassen, Prozesse: Flüsse, Digitalisierung: Wälder, Datenanalyse: Höhenlinien, Projekte: Atolle, Arbeitsplatz: Meere, Netzwerke: Schluchten, die sich an leuchtenden Knoten treffen, Software: Kristalle, Datenbanken: geschichtete Becken, Marketing: Marmor, WiSo: Felder.
- **Gasriesen:** verwirbelte Bänder mit großem Sturm. Zwei Bilder werden vom Wind (`wind`) auseinandergezogen und lösen sich weich ab, so strömen sie ohne Ende.
- **Eis und Zwerge:** lange Doppelgrate, treibende Schollen und Geysire; helle Ebenen. Ein großes Herz trägt ein Zwergplanet nur in dem Fach, das bisher am besten sitzt.
- **Leben kehrt zurück:** Wolken ziehen nur dort, wo schon Farbe ist. Ab einem guten Drittel gehen auf der Nachtseite Lichter an, fast volle Gasriesen und Eiswelten bekommen Polarlichter.
- **Ringe:** viele feine Spuren mit Lücken. Planet und Ringe werfen Schatten aufeinander.
- **Farben:** nur Verwandte der Fachfarbe (`family`), bei Rot etwa Rotorange und Weinrot. Sieben Töne, hell bis dunkel, damit die Struktur zu sehen ist. Der volle Regenbogen gehört allein den Sonnen (`spectrum`).
- **Leistung:** Jede Karte wird einmal im Hintergrund gemalt, erst grob, dann fein, und danach nur noch über die Kugel gezogen. Grau, blass und bunt sind eigene Karten.

## Feiertage

An Feiertagen verzieren sich Startseite, Sternenkarte und Landeplatz (`Feasts.kt`). Jedes Fest schmückt dieselben Stellen, klein und ruhig, und verdeckt nie Zahlen, Namen oder die Figur. Zeiträume und Motive stehen in [feiertage.md](feiertage.md).

## Easter Eggs

Kleine Überraschungen (`Eggs.kt`), die davon abhängen, wie jemand spielt. Alle Auslöser stehen in [ostereier.md](ostereier.md).
- **Klein und still:** Sie verdecken nichts, brauchen keinen Platz im Layout und unterbrechen nie. Die App erklärt sie nicht.
- **Kein Vorteil:** Sie ändern weder Farbe noch Funken noch Ziel.
- **Nie hämisch:** Auch nach Fehlern oder einer Pause sind sie freundlich.
- **Figuren bleiben, wie sie sind:** Requisiten schweben daneben, niemand bekommt etwas angezogen.

## Sonnen

In der Mitte jeder Sonne sitzt ihr Allgorithmus (`Suns.kt`): ein Zahnrad mit Visier in einem flüssigen Fenster ins All, gebaut wie die Knöpfe der App (`nebulaOf` aus der Farbe des Berufs). Am Rand läuft sein Programm aus Start, Schritt, Entscheidung und Eingabe, und der Schritt, der gerade ausgeführt wird, leuchtet auf. Licht kommt von links oben, auch auf Hut und Zahnkranz. Zahnkranz, Gesicht, Zeichen und ein Stück, das zum Namen passt (Zylinder und Monokel für Graf Skonto, Fangarme für die Lizenzkrake), unterscheiden die 31. Keine schaut böse.
- **Eigenes Wesen (`Trades.kt`):** Jeder hat eigene Augen und einen eigenen Mund (`natures`), dazu Gegenstände seines Berufs, die durchs Fenster ziehen (`thing`). Schlafend ruhen die Hände auf dem Bauch und kleine „z“ steigen auf. Wach schaut er sich um, blinzelt, winkt, jubelt oder wirft seinen Gegenstand von Hand zu Hand. Die Augen bleiben immer freundlich.
- **Eigene Glut:** Alle Farben brennen in jeder Sonne, die Farbe des Berufs am stärksten.
- **Platz für Zahlen:** Mit Punkten auf der Sonne ist das Werk höchstens .47 ihres Radius groß, sonst stößt es an Punkte und Ziel.
- **Schlafend:** grau, das Werk steht, die Augen sind zu. Unter der Asche glimmen blasse Adern (`Ground.EMBER`) und atmen mit.
- **Plasmabögen (`arches`):** steigen aus der wachenden Sonne auf und sinken zurück. Anzahl, Breite und Farben hängen von der Sonne ab. Das Bild dazu wird einmal gemalt (`Ground.ARCH`) und nur gefärbt, gedreht und gestreckt.
- **Unterwegs (`Voyage.wake`):** Mit jeder richtigen Antwort auf den Planeten läuft das Werk etwas schneller, und die Sonne bekommt vom ersten Planeten an blasse Pastellfarben. Auf dem Planeten ist sie klein in der Ferne zu sehen.
- **Der letzte Schub:** An der Sonne steigen kräftige Farben wie auf einem Planeten.
- **Das Finale (`Dawn.kt`):** Ist sie voll, fährt der Blick in einer einzigen Bewegung zurück, bis das ganze System zu sehen ist. Der Allgorithmus öffnet die Augen, die Sonne strahlt, und ihr Licht läuft als Ring nach außen. Jeder Planet leuchtet auf, wenn es ihn erreicht, mit einem spürbaren Tick. Ein Tipp überspringt, mit **Bewegung reduzieren** entfällt es.

## Crew und Raketen

Auf Anzug und Rumpf sitzt dasselbe Abzeichen. Luna trägt eine Pfote, Bit einen Takt aus drei Balken, Vega einen Stern, Nova eine Feder, Kernel eine Sechskantmutter, Pixel vier Quadrate und Otta eine Münze. Die Akzentfarbe der Figur verbindet die Auswahl, die Beschriftung im Hangar und den Steckbrief im Lexikon. Auf hellem Grund ist die Schrift dunkler.

Die Oberflächen von Helm, Anzug, Flossen und Festschmuck fangen Licht von links oben ein. In der kleinen Kartenansicht bleiben Silhouette, Farbbänder und Fenster erkennbar. Filigrane Muster und Abzeichen erscheinen in der Nahansicht.

Jede Figur hat ihre eigene Rakete (`Rockets.kt`), mit eigener Form, eigenen Flossen, eigenem Fensterrahmen und eigenen Zeichen, nicht nur eigener Farbe. Dieselbe Zeichnung dient klein im Spiel (Sternenkarte, Umlaufbahn, Mond, Kampfbühne) und groß auf der Startseite (`Porthole.kt`). Nur die Nahansicht zeigt Nähte mit Nieten, Kratzer, abgeplatzten Lack, Dellen und einen langsam wandernden Glanz. Licht kommt immer von links oben. Auf der Startseite ist nur ein Stück der Rakete zu sehen: Die Nase verjüngt sich oben, ohne dass die Spitze erscheint, unten blendet der Rumpf hinter der Beschreibung aus und ist bei den Figurenknöpfen verschwunden. Die Figuren im Fenster behalten ihr Aussehen; nur Haltung und Mimik wechseln. Auf die beschlagene Scheibe malen sie einen Smiley, nie einen Stern, sichtbar von Hand (wacklige Linie, Enden treffen sich nicht, jede Figur etwas anders), und rücken dafür zur Seite, damit nichts über ihrem Gesicht liegt.

**Lunas Gesicht (`Luna.kt`):** runde Pupillen, weiche Fellflecken, der Mund immer auf heller Schnauze. Geschlossene Augen sind Bögen: nach oben bei Freude, nach unten beim Blinzeln, Gähnen und Dösen. Ihre Augen nie flach zusammendrücken, sonst bleiben leuchtende Schlitze, die unheimlich wirken (`FaceTest`).

## Blasen

Details öffnen sich nicht als Blatt von unten, sondern als Blase, die aus dem angetippten Element wächst (`Fluid.kt`). Die Umrisslinie des Elements, etwa die SD-Karte eines Moduls oder ein runder Knopf, wird an gleich vielen Punkten abgetastet wie das Ziel, ein abgerundetes Fenster. Beim Öffnen gleiten die Punkte von der einen Form zur anderen, die Haut schlägt dabei große, langsame Wellen und das Element selbst blendet aus. Eine leicht unterdämpfte Feder lässt die Blase etwas über ihre Größe hinausschwingen. Text und Knöpfe erscheinen erst, wenn sie fast ausgewachsen ist. Ein Tipp daneben, das × oder die Zurück-Geste lassen sie zur Ausgangsform zurückschrumpfen, mit einem kleinen Nachfedern. Solange die Blase offen ist, ist das Element verborgen: Es sieht aus, als verwandle es sich selbst. Beim Schließen reitet eine Kopie des Elements (`ghost`) auf der schrumpfenden Blase mit und steht beim Aufsetzen genau an seinem Platz. Fehlt sie, blendet das Element selbst wieder ein. Es darf nie eine leere Blase stehen bleiben, die dann umspringt. Mit **Bewegung reduzieren** öffnet und schließt sie ohne Übergang.

Blasen gibt es für Module im Shop und an Bord, für die kleineren Waren im Shop, für Leben, Serie und Funken in der Kopfleiste, für „Reise aufgeben“ und für die Regeln eines Sterns. Im Bordcomputer, der selbst ein Blatt ist, bleibt das Detailblatt.

Pfeile zum Blättern sind selbst flüssig: ein dicker Pfeil aus Nebel ohne Kreis, mit atmender Kante, Fingerwölbung und Nachschwingen.

## Wassergläser

Punkte und Prozente stehen in runden Gläsern (`Tank.kt`): Auswertung, Prüfungsreife, Minispiele. Die Flüssigkeit steigt beim Erscheinen federnd auf ihren Stand, schwappt beim Antippen, und kleine Blasen steigen auf. Sie entstehen und vergehen mit der Größe null, damit nichts aufploppt. Im Ergebnis einer Prüfungsprobe markiert eine gestrichelte Linie die Bestehensgrenze. Bei der Prognose steht sie bewusst nicht: Die App soll nie den Eindruck erwecken, die Prüfung sei schon geschafft.

## Lexikon als Galaxien

Jedes Fach ist eine Galaxie (`Galaxies.kt`), jeder Begriff ein Stern darin. Ein Begriff, der sitzt, leuchtet als Stern, ein verblasster glimmt, ein neuer ist Staub in der Farbe der Galaxie. Antippen fliegt in die Galaxie hinein zu den Modulen, ein Begriff wächst zur Blase mit Bedeutung und Beispiel.

- **Weg:** Der Galaxien-Knopf (`GalaxyKnob`) steht auf Startseite, Quiz und Ergebnissen links neben dem Regler. Oben rechts im Lexikon steht dünn und grau, wie viele Begriffe sitzen, im Fach nur die des Fachs.
- **Dreizehn Arten (`Form` in `Islands.kt`):** Jedes Fach hat eine eigene Galaxienart nach echtem Vorbild. WiSo: vier Arme mit Balken wie unsere Milchstraße, BWL: zwei große Arme, Projekte: Feuerrad mit fünf Armen, IT-Arbeitsplatz: Ring über den Polen einer Linse, Beschaffung: Spirale mit Begleiterin, IT-Sicherheit: geschlossener Ring, Netzwerke: Wagenrad mit Nabe und Speichen, Prozesse: Balkenspirale, Digitalisierung: Wolke voller junger Sterne, Datenbanken: Scheibe in Schichten von der Seite, Software: zwei verschmelzende Galaxien, Marketing: Strahlen in beide Richtungen, Datenanalyse: viele kurze Armstücke.
- **Drehung (`Plane`):** Jede Galaxie dreht sich um ihre eigene Achse, kleine schneller als große. Jede Scheibe ist von oben gemalt und wird erst beim Zeichnen geneigt, also läuft jeder Stern auf seiner Ellipse. Spiralarme ziehen nach, wie in der Natur. Manche Galaxien haben mehrere Teile: Die Scheibe der Datenbanken läuft hinter und vor ihrem ruhenden Lichthof vorbei, beim IT-Arbeitsplatz drehen sich Linse und Ring um zwei verschiedene Achsen, die beiden Galaxien der Software umkreisen sich, und beim Marketing dreht sich die Scheibe, während Lichtknoten durch die Strahlen nach außen laufen. Neue Formen immer so aufbauen. `GalaxyTest.everyGalaxyTurns` prüft es.
- **Größe (`span`):** wächst mit der Zahl der Begriffe. WiSo mit 358 Begriffen ist gut doppelt so breit wie Software mit 92.
- **Farbe:** Die Fachfarbe ist die Hauptfarbe, die Struktur entsteht nur aus ihren Verwandten (`family`), von dunklen Schatten bis zu hellem, dichtem Gas.
- **Licht:** Jeder leuchtende Stern hat einen weichen Hof aus dünnen Lagen, einige große tragen Strahlen und funkeln. Eine Lichtwelle läuft langsam von der Mitte zum Rand. Je mehr sitzt, desto heller strahlt auch das Gas. Bei hunderten Sternen gibt jeder weniger Licht ab, damit die Galaxie ihre Farbe behält.
- **Aufleuchten (`Kindled`):** Was seit dem letzten Besuch dazugelernt wurde, zündet nacheinander vor den Augen, sobald die Galaxie im Bild ist: ein Blitz mit Strahlen, ein Lichtring, ein Tick in der Hand. Das Handy merkt sich, was schon geleuchtet hat. Ein verblasster Begriff darf später noch einmal zünden. Mit **Bewegung reduzieren** leuchten die Sterne sofort.
- **Karte (`moor`):** Die Galaxien liegen verstreut auf einem Himmel von mehreren Bildschirmhöhen, meist sind vier oder fünf zugleich zu sehen. Keine liegt auf dem Namen einer anderen. Zuerst kommt der größte Lernbedarf, Fächer ohne Antworten folgen alphabetisch.
- **Namen:** stehen vor der Abblendung der Karte, nicht darin. Ein Name ist entweder ganz klar oder weg, nie halb im Dunkeln.
- **Flug:** Was die Mitte erreicht, wird größer. Große Galaxien sind näher und überholen kleine. Oben und unten löst sich die Karte weich auf. Drei Lagen kleiner Sterne laufen langsamer mit und ziehen sich bei schnellem Wischen leicht in die Länge.
- **Helles Design:** Die Karte ist ein dunkles Fenster ins All, denn Galaxien leuchten nur vor Dunkelheit.
- **Leistung:** Das Gas ist ein im Hintergrund einmal gemaltes Bild, das nur gedreht wird. Alle Sterne einer Galaxie gehen in wenigen Stapeln an den Bildschirm, darum darf der Katalog wachsen. Galaxien außer Sicht zeichnen nichts. In langen Listen ruht die Nebeluhr, solange der Finger scrollt.

## Kartenstapel

Der Anki-Modus (`Anki.kt`) ist eine eigene Seite auf freiem Himmel. Mehr als der Stapel, drei Knöpfe und die Zahl der übrigen Karten steht dort nicht.

- **Stapel:** Jede Karte liegt etwas anders, nie zwei gleich. Zu sehen sind so viele Kanten, wie noch Karten da sind (höchstens 16). Nur die beiden oberen sind echte Karten, der Rest sind Kanten in einem Zug gezeichnet.
- **Karte:** dunkles Glas in der Fachfarbe, vorn der Begriff unter seiner Galaxie, hinten Bedeutung und Beispiel. Beim Drehen hebt sie sich, ein Lichtstreif läuft darüber und der Schatten wird schmal und weich. Der Schatten ist ein einmal berechnetes Bild in neun Teilen, keine gestapelten Umrisse.
- **Hand:** Die Karte folgt dem Finger und neigt sich danach, wo sie angefasst wurde. Ab einem Viertel ihrer Breite oder mit Schwung fliegt sie. Vorher zeigen Farbe und Zeichen, was gleich gilt. „Falsch“ schwingt nach links hinaus und schiebt sich unter den Stapel.
- **Knöpfe:** Falsch, Umdrehen, Richtig, in derselben Reihenfolge wie die Wischrichtungen. TalkBack bietet beide Urteile als Aktionen an.
- **Mit „Bewegung reduzieren“** liegen die Karten sofort da und wechseln ohne Flug.

## Drei Reiter

Reise, Quiz und Ergebnisse. Unter **Ergebnisse** (`Results.kt`) liegen Prüfung, Gedächtnis, Statistiken und Reisen. Der Bordcomputer enthält nur Einstellungen und Fragenpakete. Gezählt wird abseits des Hauptfadens (`Report`), damit das Wischen nie stockt.

## Diagramme

Unter „Statistiken“ darf man scrollen, das ist die Ausnahme von „Alles auf einen Blick“. Die Bausteine liegen in `Charts.kt`.

- **Einmal zeichnen:** Ein Block steigt auf, sobald seine Kante erscheint. Sein Diagramm zeichnet sich erst, wenn genug davon zu sehen ist, und nur einmal je Besuch. Mit „Bewegung reduzieren“ steht alles sofort.
- **Finger statt Zahlenwald:** Am Diagramm stehen nur wenige Achsenwerte. Antippen oder seitlich ziehen nennt den Wert oben rechts. Auf und ab scrollt weiter.
- **Farbe nach Bedeutung:** Grün sitzt, Blau ist richtig, Gelb kommt zurück. Reise, Quiz, Karten und Prüfungsprobe haben vier feste Farben (`Origin.tone`), die auch bei Farbfehlsichtigkeit unterscheidbar sind. Fächer behalten ihre Fachfarbe.
- **Eine Achse je Diagramm**, bei Anteilen immer von 0 bis 100 Prozent.
- **Nichts vortäuschen:** Ohne Daten fehlt der Block, statt leer dazustehen. Was geschätzt ist, heißt auch so.
- **Formeln** teilen sich eine Schriftgröße und werden eher kleiner, als dass sie umbrechen.

## Bewegung

- **Eine Handschrift (`Motion.kt`):** Reiter nebeneinander gleiten zur Seite (`sideways`), der Weg in eine Ebene kommt auf dich zu und zurück fällt er nach hinten (`inwards`), Blöcke einer Seite schwingen nacheinander ein (`rise`). Was ankommt, federt leicht nach. Was geht, weicht schnell und ohne Schwingen.
- **Navigationspille (`Dock.kt`):** Kapsel und Pille sind ein simulierter Körper nach dem Vorbild von Öpen-V. Tempo streckt die Kapsel, Bremsen staucht sie, die Pille wölbt sich einen Augenblick später mit. Ein neues Ziel darf den Körper nie anhalten, darum läuft er nicht über neu gestartete Federn. Nur das Zeichnen liest die Bewegung, nichts wird dabei neu gemessen.
- **Haptik:** ein feiner Tick, wenn eine Blase wieder aufsetzt, eine Galaxie die Mitte kreuzt oder beim Wischen die Seite wechselt.
- **Federn statt fester Kurven:** Antippen staucht ein Element leicht, dann federt es mit kleinem Überschwingen zurück (`springy`).
- **Übergänge:** Landen ist eine Kamerafahrt in den Planeten. Beute fliegt im Bogen zur Funkenanzeige.
- **Jubel im Quiz (`Cheers.kt`):** Nach einer richtigen Antwort platzen Sterne, steigen Blasen auf oder die Rakete dreht einen Looping, im Wechsel. Jede fünfte richtige Antwort in Folge bringt Sterne und Rakete zusammen. Alles spielt genau einmal, dauert höchstens 1,5 Sekunden und fängt keine Berührung ab.
- **Fortschrittswelle:** Eine Rakete der freigeschalteten Crew reitet vorn auf der Welle, hüpft bei richtigen Antworten und taucht bei Fehlern die Nase ein. In jeder Runde fliegt jemand anderes.
- **Abgabe einer Prüfungsprobe:** Eine Rakete startet über den ganzen Schirm, dahinter erscheint das Ergebnis.
- **Schalter:** ein Tropfen in einer Rinne, der sich beim Umlegen langzieht.
- **Laden:** Eine kleine Rakete umkreist ihren Planeten, vorn und hinten herum.
- **Zielbalken:** wackelt bei jedem Gewinn wie eingegossene Flüssigkeit.
- **Animiert werden nur Zeichnung und Lage:** Der Inhalt springt nicht und Texte überlagern sich nicht.
- **Grau und Farbe:** Auf der Sternenkarte ist alles grau, was noch nicht leuchtet. Teilweise gefüllte Welten zeigen ihren Pegel, die Bahn eines leuchtenden Planeten wird zum Regenbogen.
- **Sternkarte:** Die Pfeile gleiten zum nächsten Ziel: Fadenkreuz, Kurslinie und Umlaufbahn wandern weich mit, die Zielbeschreibung schiebt sich in Pfeilrichtung herein. Die Höhe der Systemansicht richtet sich nach dem freien Platz (`SkyColumn`). Landen bleibt ohne Scrollen sichtbar. Seitenpunkte unter den Pfeilen gibt es nicht. Die Fachbeschriftung des Ziels liegt über allen Himmelskörpern.

## Was bewusst fehlt

Die bunten Nebelknöpfe sind bewusst ein Markenzeichen der App und bleiben farbig. Außerhalb davon gelten diese Merkmale als typisch für generierte Oberflächen („AI Slop“) und kommen nicht vor: violett-pinke Verläufe als Flächenhintergrund, Etiketten in Großbuchstaben oder Monospace, Karten in Karten, Glas auf Glas, Karten mit farbigem Balken am Rand, pulsierende Statuspunkte, Verlaufstext, dekorative Lichtkreise und verspielte Serifentitel.

Der Hintergrundnebel ist ein einziges Bild über den ganzen Schirm. Er wird nie als verschobene Ebene gezeichnet, weil deren Kante sonst als harte Linie am Rand sichtbar wird.

## Wortschatz

Ein Ding hat überall denselben Namen. Neue Texte verwenden nur diese Wörter:

| Wort | Bedeutung |
|---|---|
| Farbe × Multiplikator = Punkte | die einzige Rechnung im Spiel |
| leuchtet, bunt | ein Planet oder Stern, der seine Farbe ganz oder zum Teil zurückhat |
| Sonne, Allgorithmus, wecken, wach | die Mitte eines Systems und wer darin sitzt. Nie „Rivale“, „Gegner“ oder „besiegt“ |
| richtige Antwort, Fehler | nie „Treffer“ |
| Fragenart, Schwierigkeit | Art und Stufe einer Aufgabe |
| Reise, Kampf, Versuch, Tausch | Ablauf vom Großen zum Kleinen („Versuch“, nicht „Zug“) |
| Serie | richtige Antworten in Folge. Zeichen: Häkchen in Nebelgrün (`G.SERIES`, Farbe `Chain`), nie der Stern der Funken |
| Ziel | nötige Punkte. Zeichen: karierte Zielflagge (`G.TARGET`), nur hierfür. Auf dem Planeten trägt die Zahl selbst das Karo |
| Neu, Fällig, Schwachpunkt, Revanche | Siegel auf einer Karte |
| Leben | nie „Hüllen“ |
| Aufwertung, Stufe | ein Modul verbessern |

Modultexte nennen zuerst die Bedingung, dann die Wirkung: „Ab Schwierigkeit 2: +40 Farbe“. Mehr Text gibt es nicht.
