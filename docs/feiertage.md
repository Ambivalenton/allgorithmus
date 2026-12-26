# Feiertage

Zu Feiertagen verziert sich die App von selbst. Alles hängt am Kalender des Handys, braucht kein Netz und ändert keine Regeln. Code in `Feasts.kt`, Prüfung in `FeastTest`.

| Fest | Zeitraum | Raketenfenster | Himmel | Neben der Figur | App-Zeichen und Planeten |
|---|---|---|---|---|---|
| Weihnachten | 1. Advent bis 28. Dezember | Tannenkranz mit Kugeln und Schleife | Schnee | Tannenbaum mit Päckchen | Zipfelmütze, Schnee auf Planeten und Leiste |
| Silvester | 29. bis 31. Dezember | Sterne und Luftschlangen | Feuerwerk | Rakete in der Flasche | Partyhut |
| Neujahr | 1. bis 3. Januar | Sterne und Hufeisen | Feuerwerk | Glücksschwein | Zylinder |
| Karneval | Weiberfastnacht bis Faschingsdienstag | Luftschlangen | Konfetti | Konfettikanone | Partyhut |
| Ostern | Palmsonntag bis Ostermontag | Kranz mit Eiern | Blütenblätter | Osternest | Hasenohren, Wiese mit Eiern auf der Leiste |
| 1. Mai | 30. April und 1. Mai | Birkengrün mit Bändern | Blätter | Maibaum | Blumenkranz |
| Christi Himmelfahrt | der Tag selbst | Wimpel | Heißluftballons | Ballon | Strohhut |
| Pfingsten | Samstag bis Pfingstmontag | Kranz aus Pfingstrosen | Blütenblätter | Pfingstrosen | Blumenkranz |
| Tag der Deutschen Einheit | 3. Oktober | Wimpel in Schwarz, Rot, Gold | Feuerwerk | Fahne | Fähnchen |
| Halloween | 29. bis 31. Oktober | Ranke mit Kürbissen | Fledermäuse | Kürbis | Hexenhut |
| St. Martin | 10. und 11. November | Laternen | Laternen | Laterne am Stab | Laterne |

Ostern und der 1. Advent werden berechnet, alle beweglichen Feste folgen daraus.

- Auf der Startseite steht statt „Lern-App für KDM“ der Festgruß. Ist ein Prüfungstermin eingetragen, bleibt der Countdown.
- Die Figuren sagen ab und zu einen passenden Satz (`Script.byFeast`). Sie selbst bekommen nichts angezogen.
- Verzierungen verdecken weder Punkte noch Fensterglas. Auf Gasriesen und vor Sonnen steht die Verzierung auf einem kleinen Felsen.
- Easter Eggs bleiben sichtbar: Die Lichter der Lernserie sitzen an Feiertagen im Metallrand des Fensters, der Doktorhut geht vor dem Festhut, der Wimpel vor dem Hut eines Planeten.
- Mit **Bewegung reduzieren** steht alles still.
