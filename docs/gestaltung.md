# Gestaltung

Allgorithmus soll sich wie ein Spiel anfühlen und trotzdem in jeder Lage lesbar bleiben. Diese Seite hält fest, nach welchen Regeln die Oberfläche gebaut ist, damit neue Bildschirme dazu passen.

## Schrift

| Rolle | Schrift | Einsatz |
|---|---|---|
| Text | Atkinson Hyperlegible Next | Fragen, Antworten, Erklärungen, Knöpfe |
| Titel | Fraunces (SOFT 100, WONK 1, opsz 60) | Überschriften, Namen, große Momente |
| Zahlen und Kennungen | Martian Mono (Breite 87,5) | Punkte, Zähler, kleine Etiketten |

Alle drei stehen unter der SIL Open Font License 1.1 und liegen als lateinische Teilmengen in `app/src/main/res/font/`. Die Lizenztexte stehen in `docs/lizenzen/` und in der App unter `assets/schrift-lizenz.txt`.

Deutsche Komposita werden nie mitten im Wort abgeschnitten. Alle Textstile trennen mit der deutschen Silbentrennung des Systems. Wo der Platz sehr knapp ist (Handkarten, Module), schrumpft `FitWords` die Schrift, bis das längste Wort in eine Zeile passt. Reicht das nicht, setzt eine einfache Silbenregel weiche Trennstriche: Ta-schen-rech-ner, Ar-beits-platz, Ver-ord-nung.

## Farbe

Der Rahmen bleibt neutral: Tinte und Mondlicht. Farbe trägt immer eine Bedeutung:
- das Fach (app-weit gleich, von den Planeten bis zu den Karten),
- Energie (blau) und Fokus (rot),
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
| Zünden | Feuer aus Amber, Orange, Koralle und Violett, mit Flamme unter dem Knopf, Rückstoß und Energiewelle zum Zielbalken |
| Weiß ich nicht, Ghost, Vorbeifliegen | leiser Nebel ohne Schein |
| Antworten | ruhiger Nebel in der Buchstabenfarbe; gewählt, richtig oder falsch wird er dichter |
| Auswahl (Flugmodus, Reiter, Fächer, Spielarten, Segmente, Navigation) | gewählt leuchtet der Nebel, sonst ruht er als stiller Rauch |
| Regler | gefüllte Spur aus Nebel, Kugel als Griff, Funkenschweif beim Ziehen |

Alle Nebel laufen an einer gemeinsamen Uhr. Mit **Bewegung reduzieren** steht sie still, Wellen und Schwappen entfallen.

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

## Bewegung

- **Federn statt fester Kurven:** Antippen staucht ein Element leicht, dann federt es mit kleinem Überschwingen zurück (`springy`).
- **Übergänge:** Landen ist eine Kamerafahrt in den Planeten. Beute fliegt im Bogen zur Funkenanzeige.
- **Zielbalken:** wackelt bei jedem Gewinn wie eingegossene Flüssigkeit.
- **Animiert werden nur Zeichnung und Lage:** Der Inhalt springt nicht und Texte überlagern sich nicht.
- **Sternkarte:** Die Höhe der Systemansicht richtet sich nach dem freien Platz (`SkyColumn`). Landen und Vorbeifliegen bleiben ohne Scrollen sichtbar. Die Fachbeschriftung des Ziels liegt über allen Himmelskörpern.

## Was bewusst fehlt

Kein Violett-Indigo-Verlauf mit Funkeln, kein Glas auf Glas, keine Karten mit farbigem Rand links, keine nummerierten Abschnittsetiketten, keine Großbuchstaben in Fließtext.
