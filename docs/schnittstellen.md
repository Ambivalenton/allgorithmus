# Lernwelle und das Homelab

## Datenfluss

Der zentrale Lernbestand bleibt führend. Das Portal oder Gateway liefert eine freigegebene Projektion. Die App verbindet sich über HTTPS mit dem Tailscale-Host und speichert eine lokale, versionierte SQLite-Kopie. Ein direkter Datenbankport auf dem Telefon ist unnötig. Die App akzeptiert einen Host unter `.ts.net` mit optionalem Port, ohne Benutzerinfo, Unterpfad, Query oder Fragment. Weiterleitungen sind gesperrt. Alle Routen liegen unter `/api/v1` und erwarten den Gateway-Schlüssel als Bearer-Token.

| Aufruf | Bedeutung |
| --- | --- |
| `GET /study/pack` | Freigegebene Fragen lesen, Integrität prüfen und lokalen Katalog ersetzen |
| `POST /study/progress` | Ausstehende Ereignisse desselben Servers in Gruppen bis 100 übertragen |
| `POST /actions/plan` | Quizbot-Vorschau mit Aktion `QUIZ`, Thema und 1 bis 30 Fragen |
| `POST /actions/apply` | Nach ausdrücklicher Bestätigung die Plan-ID und `confirm=true` schicken |

Der Quizbot wählt seine Inhalte serverseitig. Die App zeigt nur die vom Gateway gemeldeten Kanäle an. Bei unklarer Rückmeldung erfolgt kein automatischer zweiter Versand. Für das echte Gateway möglichst einen eigenen Benutzer oder einen auf diese Funktionen begrenzten Zugang vorsehen. Der bestehende Gateway-Schlüssel kann weitergehende Administrationsrechte haben.

## Gemeinsames Datenmodell

Die Tabelle `lessons` hält Lernauftrag, Dokument, Fach und Thema. `cards.job` referenziert den Auftrag. Die Basisspalten und die beiden Arten `term` und `quiz` entsprechen dem vorhandenen Staging-Schema in homelab-admin. Die Erweiterung `assessment` verbindet die Karte mit Format, Schwierigkeit, Erklärung, Einheit und absoluter Toleranz. `choices` hält Optionen und ihre Richtigkeit. `accepted_answers` enthält alternative Schreibweisen. `key_points` und `point_terms` bilden Bewertungskriterien und deren Synonyme ab.

Die SQLite-Datei ist ein lokales Lesemodell. Sie bildet die Schnittstelle des Gateways samt Erweiterung ab. Das interne PostgreSQL-Schema muss der App dafür nicht zugänglich sein. Die Testdatei wird ohne Netzwerk geöffnet. Pro HTTPS-Ursprung existiert eine eigene Datei für Katalog und Fortschritt. Der Testfortschritt besitzt einen separaten Namensraum und ist vom Versand ausgeschlossen.

## Paketformat

Der äußere JSON-Umschlag enthält `sha256` als hexadezimalen SHA-256 der unveränderten Nutzdaten und `data` als Base64 dieser UTF-8-Bytes. Der Hash schützt vor Übertragungsfehlern. Die Identität der Gegenstelle wird über HTTPS geprüft. Schema 1 enthält eine bis 3.000 freigegebene Karten bei höchstens 6 MiB für den gesamten Umschlag. Die folgende Karte zeigt die Erweiterung für Mehrfachauswahl.

```json
{
  "schema": 1,
  "cards": [{
    "id": "0c35568a-545c-4c00-9a05-1553f12c61cc",
    "job": "dd78a727-c522-42c5-b802-6df41ef6cc0b",
    "document": "42",
    "subject": "Datenbanken",
    "topic": "SQL",
    "state": "approved",
    "kind": "quiz",
    "version": 1,
    "question": "Wie heißen die beiden SQL-Anweisungen zum Einfügen und Ändern von Datensätzen?",
    "answer": "INSERT und UPDATE",
    "source": "Übungsdokument 42",
    "format": "multi",
    "difficulty": 2,
    "options": ["INSERT", "CREATE TABLE", "UPDATE"],
    "correct": [0, 2],
    "key_points": [
      {"label":"INSERT","terms":["INSERT","INSERT INTO"]},
      {"label":"UPDATE","terms":["UPDATE"]}
    ],
    "explanation": "Beide Anweisungen ändern Daten."
  }]
}
```

| Format | Felder und Verhalten |
| --- | --- |
| `term` | `kind=term` enthält den Begriff in `question`, seine Definition oder Umschreibung in `answer`. Die App fragt in Gegenrichtung. `accepted_answers` ist eine optionale Liste weiterer Begriffe. |
| `single`, `multi` | `options` enthält zwei bis zwölf unterschiedliche Texte. `correct` listet nullbasierte Indizes. Bei Mehrfachauswahl sind mindestens zwei richtige und eine falsche Option nötig. |
| `text` | `answer` enthält die Musterlösung. `key_points` enthält ein bis 30 Objekte der Form `{"label":"Namensauflösung","terms":["DNS","Namensauflösung"]}`. Ein Treffer je Punkt genügt. |
| `number` | `answer` enthält die reine Dezimalzahl als Zeichenkette mit Punkt, `unit` die optionale Einheit und `tolerance` eine nichtnegative absolute Abweichung. |
| `review` | Eine einfache `quiz`-Karte ohne Bewertungsfelder wird zum Selbstvergleich angezeigt und bei Prüfungen ausgelassen. |

Für Freitext in Auswahlfragen muss der Aufgabentext ohne Optionen lösbar sein. Für jede richtige Antwort kann eine eigene Gruppe in `key_points` stehen. `label` enthält die kanonische Lösung, `terms` akzeptierte Varianten. Ohne Gruppen dienen die richtigen Optionsbeschriftungen als Vergleich. Der exakte Vergleich berücksichtigt Reihenfolge der Gruppen nicht, gefordert ist jede Gruppe genau einmal. Satzzeichen mit fachlicher Bedeutung wie die Operatoren in einer SQL-Bedingung bleiben erhalten.

Das momentane Gateway liefert regulär die Basisfelder. Für einen erweiterten Export liest [gateway_catalog.py](../tools/gateway_catalog.py) die SQLite-Projektion und erzeugt denselben Umschlag. Der Export unterstützt auch die Basistabellen ohne Erweiterung. Die Beispieldaten gehören ausschließlich in eine Testumgebung.

```bash
# Erstellt eine lokale Paketdatei zum Vergleich, ohne etwas zu übertragen
python3 tools/gateway_catalog.py app/build/generated/catalog/sample.db > /tmp/lernfragen.json
```

Im echten Lernworkflow die zusätzlichen Felder bereits bei der Generierung und Freigabe aufbewahren. Beim Export aus PostgreSQL dieselben Feldnamen ausgeben. Für den bestehenden SQLite-Zwischenspeicher kann der Dienst die Funktion `pack(db)` mit einer eigenen lesenden Verbindung aufrufen, sobald die Zusatztabellen befüllt sind. Vor einer produktiven Schemamigration eine Datenbanksicherung erstellen und die Rücksicherung auf einer Kopie testen. Das mitgelieferte Schema ist für einen neuen lokalen Katalog gedacht.

## Ereignisse und Auswertung

Ein Fortschrittspaket hat die Form `{"events":[...]}`. Jedes Ereignis enthält die unveränderlichen UUIDs `event`, `device` und `card`, die positive Kartenversion `version`, einen booleschen Wert `correct` und die Epochzeit `at` in Millisekunden. Das Gateway kennt gegenwärtig nur vollständig richtige Antworten als Treffer. Teilpunkte, Selbsteinschätzung und Freitext verbleiben im lokalen Verlauf. Erst nach gültiger Serverantwort mit `total` und `correct` markiert die App ein Paket als übertragen. Ein erneuter Versuch verwendet dieselben IDs.

Die Tests erzeugen ein Paket direkt aus der SQLite-Datei, lesen es mit der Android-Implementierung wieder ein und vergleichen alle Karten einschließlich Bewertungskriterien. Tests mit ungültigen Paketen prüfen den Erhalt des vorherigen Stands. Die Tests rufen keine privaten Server oder Nachrichtenkanäle auf.
