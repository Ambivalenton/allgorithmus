# Lernwelle 1

```json
{
  "id": "q01",
  "typ": "zahl",
  "kompetenz": "bwl.bezugskalkulation.basis",
  "niveau": 2,
  "frage": "Der Service kostet netto 800 €. Dafür gilt ein Rabatt von 5 %. Die einmalige Anfahrt von 90 € bleibt ausgenommen. Wie hoch ist der gesamte Nettopreis?",
  "wert": 850,
  "einheit": "EUR",
  "toleranz": 0.005,
  "rabatt": {"basis": 800, "prozent": 5, "extra": 90},
  "erklaerung": "Vom Service werden 40 € abgezogen. Mit der Anfahrt ergibt das 760 € + 90 € = 850 €."
}
```

```json
{
  "id": "q02",
  "typ": "auswahl",
  "kompetenz": "bwl.bezugskalkulation.basis",
  "niveau": 2,
  "frage": "Im Angebot steht „3 % Nachlass ausschließlich auf Material“. Auf welche Position wendest du ihn bei einer Rechnung über Kabel, Montage und Anfahrt an?",
  "optionen": [
    {"id": "a", "text": "Montage"},
    {"id": "b", "text": "Kabel", "loesungen": ["Kabel", "Kabelkosten", "Materialkosten"]},
    {"id": "c", "text": "Anfahrt"}
  ],
  "richtig": ["b"],
  "freitext": "Kabel, Montage und Anfahrt stehen getrennt auf der Rechnung. Nenne die Position, auf die ein reiner Materialrabatt anwendbar ist.",
  "erklaerung": "Nur das Kabel ist Material. Montage und Anfahrt sind Leistungen."
}
```

```json
{
  "id": "q03",
  "typ": "luecke",
  "kompetenz": "bwl.bezugskalkulation.basis",
  "niveau": 1,
  "frage": "Bei einem Rabatt nur auf den Warenwert bleibt der getrennt ausgewiesene Betrag für die Lieferung, die ___, unberücksichtigt.",
  "loesungen": ["Fracht", "Frachtkosten", "Lieferkosten", "Versandkosten"],
  "erklaerung": "Für die Bezugsgröße zählt in diesem Angebot ausschließlich der Warenwert."
}
```

```json
{
  "id": "q04",
  "typ": "offen",
  "kompetenz": "bwl.bezugskalkulation.basis",
  "niveau": 3,
  "frage": "Ein Angebot nennt 10 % Projektrabatt, unterscheidet aber nicht zwischen Lizenzen und Schulung. Formuliere eine kurze Rückfrage, bevor du den Endpreis vergleichst.",
  "musterantwort": "Gilt der Nachlass für die Lizenzgebühren und die Schulung oder nur für eine dieser Positionen? Bitte nennen Sie die rabattfähige Nettosumme.",
  "kriterien": ["Beide Positionen konkret benannt", "Um eindeutige Abgrenzung der Bezugsgröße gebeten"],
  "erklaerung": "Ohne klare Basis kann der Vergleich den Nachlass überschätzen. Auch die Bitte um getrennte Endpreise ist sinnvoll."
}
```
