# Rangliste vom Einzelgerät bis zum Online-Wettbewerb

## Aktueller Stand

Allgorithmus speichert die 30 besten Reisen auf dem Gerät. Eine Lauf-ID bleibt auch beim Wechsel ins Quiz erhalten. Der Eintrag verbessert sich bei höheren Punkten oder einem Systemwechsel. Die Sortierung nutzt den vollständigen ganzzahligen Punktestand, danach das erreichte System und dann den früheren Zeitpunkt. Bei älteren Spielständen gibt es höchstens den alten Rekord und die laufende Reise. Beendete Reisen ohne gespeicherte Einzelwerte lassen sich rückwirkend nicht rekonstruieren.

Die App hat keine Internetberechtigung. Es werden keine Konten angelegt und keine Daten gesendet. Die Datenbank ist von Android-Backups ausgenommen. Eine Deinstallation löscht auch das lokale Ranking.

## Vorschlag für die erste gemeinsame Saison

Ein kleiner öffentlich erreichbarer Dienst ist für Spieler außerhalb des privaten Tailscale-Netzes sinnvoll. Für den Einstieg eignen sich Supabase Auth, eine Edge Function und PostgreSQL. Damit dürfen der Dell-Server und die lokale Hausautomation weiterhin zeitweise aus sein. Für den späteren Eigenbetrieb kann dieselbe Schnittstelle vor eine selbst betriebene Datenbank gesetzt werden.

1. **Freiwilliger Beitritt** mit zufälligem Anzeigenamen. Die Anmeldung liefert eine stabile technische Spieler-ID. Vor einem Gerätewechsel die Anmeldung mit einem wiederherstellbaren Konto verknüpfen. Ein verlorener anonymer Zugang ist sonst nicht übertragbar.
2. **Lokale Warteschlange** in einer eigenen SQLite-Tabelle. Vor dem Abschneiden auf die Top 30 den abgeschlossenen, freigegebenen Lauf im selben Datenbankvorgang in die Warteschlange schreiben. Die lokale Leistung bleibt bei jeder Netzstörung sichtbar. Beim Start einer neuen Reise, beim Aufgeben oder beim Verlust des letzten Herzens wird der Lauf abgeschlossen.
3. **Automatischer Versand** mit einem eindeutigen WorkManager-Auftrag bei Netzverbindung. Sende die Lauf-ID, Saison, Regelversion, Spielmodus, Pilot, erreichtes System und die exakte Punktzahl als Dezimalzeichenfolge. Keine Frage-IDs, Freitexte, Lernschwächen oder Paketdaten. Bei Netzfehlern und Überlastung erhöhen sich die Abstände zwischen Versuchen. Dauerhafte Fehler werden separat angezeigt. Nach Erfolg den Eintrag lokal quittieren.
4. **Prüfung über die API**. Die Funktion ermittelt die Spieler-ID aus dem geprüften Anmeldetoken. Der Client bekommt keinen administrativen Datenbankschlüssel. Direkte Schreibzugriffe auf die Wertung bleiben gesperrt. Eindeutigkeit über Spieler-ID und Lauf-ID verhindert doppelte Einträge bei erneuter Zustellung. Ein erneuter Versuch mit abweichenden Werten wird zurückgewiesen. Eingabegrößen, Modus, Regelversion und Anfragerate begrenzen.
5. **Vergleich** über einen öffentlichen Leseendpunkt für die besten 100 und den eigenen Rang je Saison, Modus und Regelversion. Pro Spieler zählt der beste Lauf. Punkte als exakte Zahl oder nach Länge und Ziffernfolge sortieren. Gleitkommazahlen würden große Highscores verfälschen. Beim Öffnen der Rangliste aktualisieren und die letzte Ansicht offline zwischenspeichern.

## Fairness und Datenschutz

Eine vom Telefon gesendete Zahl beweist keinen regulären Lauf. In einer ersten Freundeswertung eingereichte Ergebnisse als ungeprüft kennzeichnen. Für verifizierte Saisons vergibt der Server Startwert und Einmaltoken und berechnet die Punkte anhand der erlaubten Ereignisse selbst. Ein eigener Tageskurs mit gleichem Aufgabenpool und gleichen Regeln ist fairer als ein direkter Vergleich individueller Lernpfade. Keine Übernahme unverifizierter Altstände in die verifizierte Saison. Für eine öffentliche Version Verarbeitungszweck, Speicherfrist, Widerruf, Kontolöschung und Moderation der Anzeigenamen vorab festlegen.

## Abnahmetests vor Aktivierung

- Dieselbe Reise wird zweimal gesendet. Der Server wertet sie einmal.
- Ein abgebrochener Upload überlebt einen Neustart. Nach Netzrückkehr erscheint der korrekte Rang.
- Ohne Freigabe und nach Widerruf laufen keine Uploads. Die lokale Reise bleibt spielbar.
- Ein anderer Spieler kann fremde Einträge weder ändern noch löschen. Der öffentliche Endpunkt liefert keine privaten Spieler-IDs.
- Zwei benachbarte Punktzahlen oberhalb des 64-Bit-Bereichs stehen in richtiger Reihenfolge.

[Android WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work) · [Anonyme Anmeldung](https://supabase.com/docs/guides/auth/auth-anonymous) · [Edge Functions](https://supabase.com/docs/guides/functions) · [Zugriffsregeln für PostgreSQL](https://supabase.com/docs/guides/database/postgres/row-level-security)
