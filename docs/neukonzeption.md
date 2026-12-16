# Lernwelle 2.0 · Stand der Vorschau

## Die erste Strecke testen

1. Starte Wellenritt mit Luna. Folge den hellen Linien und besuche den Nachtmarkt. Eine aktive Reise kann jederzeit über den Zurück-Pfeil pausieren. Die App speichert die letzte Abgabe. Unbestätigte Entwürfe sind keine gespeicherten Antworten.
2. Nach sechs Abschnitten wartet Graf Skonto. Für einen direkten Test ohne Spielstand öffne **Quiz → Boss-Training → Graf Skonto → Fälle üben**.
3. Gib 5.409,60 ein. Der Bon fragt nach der Bezugsgröße. Bei 5.400 erkennt die App den Teilschritt. 5.400 − 108 + 120 = 5.412 €. Der erste Versuch bleibt falsch. Luna schützt im Spiel das Herz.
4. Eine neue Runde nach Lernbedarf am nächsten Tag bevorzugt den noch unbekannten Wartungsvertrag, sofern die Filter ihn zulassen. Über **Lernstand** lassen sich die letzten Versuche einsehen und einzelne Einschätzungen rückgängig machen.
5. Lade [beispiel.md](beispiel.md) herunter und öffne die Datei unter **Profil → Fragenpakete → Import**. Auf dem mitgelieferten Bestand sollten vier neue Aufgaben erscheinen. Erst nach Bestätigung sind sie unter **Eigene** zu sehen. Gib sie nach einem fachlichen Vergleich einzeln frei. Eine Korrektur erhält eine neue Version und muss erneut freigegeben werden.

## Daten und Modell

Das Fortschrittsformat 4 ergänzt die bestehenden Tabellen um lokale Beobachtungen und eigene Aufgaben je Datenquelle. Bestehende Spielstände ohne neue Kartendaten behalten die Regeln der Version 1.2. Katalog und Fortschritt bleiben getrennt. Beim endgültigen Abkoppeln des Testbestands gehen die eigenen Pakete dieser Quelle mit ihrem Lernverlauf verloren. Die importierten Dateien vorher aufbewahren.

Das Modell nutzt eine gewichtete Aufmerksamkeit über bis zu 64 vergangene Versuche und eine feste, deterministische Projektion mit acht tanh-Neuronen. Die persönliche logistische Ausgabeschicht lernt schrittweise mit begrenzten Gewichten und Wiederholung älterer Beispiele. Bis zu 256 Ereignisse werden zeitlich geordnet rekonstruiert. Ausgenommene Versuche und veraltete Aufgabenversionen fließen nicht in die Rekonstruktion ein. Zeitbudget und Evidenz beruhen auf vergleichbaren Beobachtungen. Die Prognose ist experimentell. Es gibt keine mit Lernerdaten trainierten Grundgewichte und keinen Wirksamkeitsnachweis. Ein Vergleich mit der Intervallmethode anhand zurückgehaltener Aufgabenfamilien und einer Nachprüfung nach einer Woche steht noch aus.

Die Themenzuordnung greift auf den lokalen Katalog zurück. Fehlende Lernfeld- und Prüfungsbezüge erscheinen als Ergänzung. Das System leitet aus den Quellenkürzeln und der Aufgabe die Tätigkeit und Merkmale ab. Bei den ersten Transferfällen werden zusätzlich zusammengehörige Fähigkeiten explizit verbunden. Diese erste Zuordnung bedarf weiterhin einer redaktionellen Prüfung.

Die App überträgt Modell, Prognosen, Texte, Selbsteinschätzungen und eigene Fragen nicht an das Homelab. Die bereits vorhandene manuelle Synchronisation für reguläre Gateway-Karten bleibt verfügbar. Eine gemeinsame Lernanalyse ist nicht aktiviert.

## Austauschformat

Eine UTF-8-Datei mit der Überschrift **# Lernwelle 1** enthält pro Aufgabe ein JSON-Objekt in einem eigenen json-Codeblock. Höchstens 512 KiB, 100 Aufgaben und 16.000 Zeichen pro Block. Alle Aufgaben verlangen eine im aktiven Katalog bekannte Kompetenz, eine Kennung, Niveau 1 bis 5, Frage und Erklärung. Der Prompt-Schreiber erzeugt passende Beispielobjekte. Bei einer Auswahlfrage braucht jede richtige Option zulässige Texte für die freie Eingabe. Bei der einfachen Rabattrechnung kann der Import anhand von Basis, Prozentsatz und Zusatzbetrag nachrechnen. Die Übereinstimmung mit dem Fließtext und andere Rechenmodelle müssen Menschen prüfen.

## Grenzen dieser Version

Die 30 Begegnungen nutzen jeweils eigene Aufgaben im gemeinsamen Phasenablauf. Graf Skonto hat den ersten speziellen Dialog und eine eigene animierte Kasse. Weitere Begegnungen nutzen bestehende Illustrationen. Individuelle interaktive Simulationen, kombinierte Bosskämpfe und Übertragungen von Werkstattverbesserungen sind noch nicht umgesetzt. Die Shopvorschau ist eine Beispielrechnung zum letzten Treffer unter den aktuellen Bedingungen. Es gibt 21 Reisejoker sowie Korrekturroller und Pausenbrot. Der klassische Atlas bleibt als Archiv verfügbar.

Der Katalog enthält [100 neue Pilotaufgaben](katalog.md). Die übrige Redaktion bis zu 5.400 unabhängigen, geprüften Aufgaben, Praxistests mit Auszubildenden und Messungen auf echten Geräten sind ausstehend.
