# Wie Lunaut die nächste Aufgabe auswählt

## Was gespeichert wird

Die separate Geräte-Datenbank enthält den Spielstand, die aktuelle Runde, Markierungen, importierte Pakete und das Versuchsprotokoll. Die aktive Antwort und die Punkte werden in einem gemeinsamen SQLite-Vorgang verbucht. Ein erneuter Start auf der Lösungsseite löst den Bonus kein zweites Mal aus. Nur die aktive Lösungsseite braucht den eingegebenen Text. Im langfristigen Protokoll landen Aufgaben-ID, Zeitpunkt, Dauer, Ergebnis, Eingabeart, Tipp, Modus, Wiederholungsstatus, Vorhersage und Fälligkeit.

## Wie aus den Versuchen ein Lernprofil entsteht

1. **Ähnlichkeit suchen.** [Mind](../app/src/main/java/de/tomczyk/lunaut/Learning.kt) betrachtet für eine Vorhersage maximal 96 vorausgegangene Beobachtungen. Gleiches Lernziel, Thema, Fach, Verfahren, Eingabeform und weitere Merkmale erhöhen das Gewicht. Mit zunehmendem Alter sinkt der Einfluss.
2. **Lösung einordnen.** Eine sichere freie Lösung hat mehr Gewicht als eine richtige Auswahl. Wer erst die Optionen liest und dann selbst schreibt, hat die Hinweise bereits erhalten. Die Eingabe wird geprüft und zählt als Wahlaufgabe. Hilfe reduziert den Wert für das Modell. Offene Aufgaben und Wiederholungen binnen zehn Minuten haben einen geringeren Einfluss.
3. **Wahrscheinlichkeit schätzen.** Ein neuronales Netz mit 19 Eingängen, zwölf verdeckten Neuronen und einem logistischen Ausgang lernt eine Korrektur zur anfänglichen Schätzung. Vor jedem Update wird die Einschätzung aus den bisherigen Daten berechnet. Der Lernschritt verwendet den tatsächlichen Ausgang erst danach. Einzelne frühere Beispiele werden erneut trainiert. Der begrenzte Rückblick auf 512 Versuche macht den Neuaufbau reproduzierbar. Die letzten 4.096 Versuche aktiver Quellen stehen für persönliche Auswertungen bereit.
4. **Übungsbedarf belegen.** Zwei unsichere Aufgaben aus unterschiedlichen Familien und ein Mindestfehleranteil sind nötig, bevor ein Gruppensignal erscheint. Ein Tempohinweis braucht drei sichere, wiederholt langsame Lösungen ohne Fehler in der betrachteten Gruppe. Die Richtzeit ist eine Heuristik. Für offene Antworten erscheint kein solcher Hinweis.
5. **Wiederholung planen.** Bei einem klaren Fehler wird die Aufgabe nach zehn Minuten fällig. Teilerfolge und Hilfen führen zu einer Stunde, ein unabhängiger Erfolg zunächst zu einem Tag. Weitere Treffer vergrößern das Intervall auf höchstens 60 Tage. Fälligkeit ist eine Priorität, keine Sperre.
6. **Runde zusammenstellen.** Zehn adaptive Plätze enthalten nach Möglichkeit eine Gegenprobe, drei fällige, zwei neue und vier nach Lernbedarf sortierte Aufgaben. Bei engen Filtern rücken verfügbare Fälle nach. Das Verfahren vermeidet innerhalb der Runde möglichst Aufgaben derselben Familie. Bossfälle begrenzen die Auswahl auf das jeweilige Modul, beginnend mit der eigenen Fallgeschichte. Punktestand und gekaufte Module erhöhen die Lernprognose nicht.

Das Modell ist für den lokalen Einzelbetrieb ausgelegt. Für einen Wirksamkeitsnachweis fehlen reale Verlaufsdaten. Eine sinnvolle nächste Auswertung vergleicht die Prognosefehler mit einer einfachen Wiederholungsregel jeweils vor der nächsten Abgabe. Varianten derselben Familie sollten in der Auswertung zusammenbleiben.

## Fragenpakete

1. Im Profil ein Thema wählen oder das vorgeschlagene Lernziel übernehmen. Der Prompt kombiniert den Fachkontext mit verdichteten Hinweisen und einer Formatvorgabe.
2. Den Text kopieren und in der gewählten KI verwenden. Der Nutzer entscheidet über die externe Weitergabe. Das Gerät lädt kein Sprachmodell und versendet keine Daten.
3. Die Antwort als UTF-8-Markdown öffnen oder als Text einfügen. [beispiel.md](beispiel.md) ist eine vollständige Testdatei.
4. Die App akzeptiert maximal 512 KiB und 100 Aufgaben pro Paket. Sie prüft Felder, Musterlösung, Optionsbezug und Dubletten. Bei Formatfehlern bleibt der Import gesperrt. Doppelte Aufgaben werden ausgefiltert. Das Dateiformat erlaubt keine Ausführung von Skripten.
5. Inhalt und Lösungsweg in der Vorschau prüfen. Eine technisch konsistente Musterlösung kann fachlich falsch sein. Erst nach Freigabe wird das Paket im Quiz aktiv. Abschalten entfernt seine Versuche aus dem aktiven Modell. Die Daten bleiben lokal für eine spätere Aktivierung erhalten.
