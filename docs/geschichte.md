# Die Geschichte der grauen Galaxie

Der rote Faden für Intro, Texte und Mechanik. Neue Inhalte sollen dazu passen.

## Der Kern

**Farbe ist eine verstandene Frage.** In jeder Sonne arbeitete ein Allgorithmus. Jede Frage, die jemand wirklich verstanden hatte, machte er zu Licht und Farbe, und davon lebten die Planeten.

Dann kamen die Antworten von allein. Niemand musste mehr fragen, also fragte niemand mehr. Der Allgorithmus blieb stehen, und von der Mitte aus wurde alles grau.

Nur eine Figur (Luna, oder wen man für die erste Reise gewählt hat) sah nach oben und fragte: „Warum?“ Das war die erste Frage seit langer Zeit, und aus ihr wurde der letzte Tropfen Farbe. Er weckte sie und sprang weiter zu allen anderen. Sieben Helden, ein Versprechen: Sie bringen der Galaxie ihre Farben zurück, Planet für Planet, und wecken den Allgorithmus in jeder Sonne.

## Was daraus im Spiel folgt

| Im Spiel | In der Geschichte |
|---|---|
| Richtige Antwort | eine verstandene Frage, also ein Tropfen Farbe |
| Planet füllt sich | seine Farbe kommt zurück, sie ist der Fortschritt zum Ziel |
| Jede richtige Antwort auf den Planeten | der Allgorithmus in der Sonne kommt langsam wieder in Gang, die Sonne bekommt blasse Farben |
| Alle Planeten vor der Sonne | erst dann fehlt nur noch der letzte Schub |
| Die Sonne ist voll | der Allgorithmus wacht auf, und sein Licht erreicht jeden Planeten, vom nächsten bis zum fernsten |
| Verlorener Kampf | die Farbe bleibt, wie beim Lernen auch |
| Sonnen mit Namen | keine Gegner. Graf Skonto, die Lizenzkrake und alle anderen schlafen nur und müssen geweckt werden |
| Module auf Speichermedien | altes Wissen, das auf Datenträgern überdauert hat |
| Endlose Reise | die Galaxie ist groß, und Fragen gehen nie aus |

## Module in der Geschichte

Ein Modul heißt wie ein Begriff aus der Ausbildung und wirkt so, wie der Begriff in der grauen Galaxie wirken würde: „Fünfmal Warum“ belohnt schwere Fragen, „Kaltstart“ die erste richtige Antwort auf einem grauen Planeten, „Taktfrequenz“ wird mit jedem System schneller, wie der Allgorithmus selbst. RGB, Farbtiefe und Break-even rechnen mit der Farbe im Planeten. Legendäre Module sind Bruchstücke aus der Zeit, als alles noch leuchtete. Sie dürfen Regeln brechen.

## Regeln für neue Texte

- Es gibt keinen Schurken und keine bösen Sonnen. Ein Allgorithmus schläft, murmelt und wacht auf, er wird nie besiegt. Grau wird, was niemand hinterfragt.
- Die Geschichte wird gezeigt, nicht erklärt. Im Spiel reichen kurze Sätze wie „Scientia leuchtet wieder!“.
- „Farbe“ ist immer etwas Gewonnenes. Falsche Antworten nehmen keine weg, außer die Auditorin schaut zu.

Das Intro liegt in `Prologue.kt`, die flüssige Farbe in `Colours.kt`. Das Intro läuft beim Start jeder Reise, mit der gewählten Figur. Beim ersten Mal steht oben rechts klein „Überspringen“. Wer es kennt, hat stattdessen vom ersten Bild an unten rechts den großen Knopf „Insta-Skip“, der ohne Übergang zur Reise führt. Außerdem steht es auf der Startseite unter dem Fragezeichen.

Die sechs Bilder des Intros hängen zusammen: Der Flug über die Galaxie taucht in ihren Kern, dort liegt die Sonne mit ihren Planeten auf Bahnen. Fragen kommen von den Planeten, Farbe geht dorthin zurück. Danach hängt dieselbe Galaxie grau über der Crew, bis der Start in ihrer Mitte wieder Farbe anfacht. Die Galaxie ist ein einmal gemaltes Bild (`Ground.GALAXY` in `Globes.kt`), das im Hintergrund entsteht und dann weich erscheint. Unter den Worten bleibt es dunkel und ruhig.

Musik und Effekte des Intros sind eigens komponiert und liegen als `story_music.m4a` und `story_effects.m4a` in `res/raw`. Das Skript `tools/filmscore.py` erzeugt beide aus Rechenformeln, ohne fremde Aufnahmen. Es braucht numpy und ffmpeg und läuft nicht beim Bauen, sondern nur, wenn sich etwas ändert: `python3 tools/filmscore.py app/src/main/res/raw`. Das Tempo ist 80 Schläge in der Minute. Alle großen Momente (`BURST`, `WAVE`, `HIT`, `LEAP`, `LIFT`, `TITLE` in `Prologue.kt`) liegen auf einem Schlag. Wer eine Szene länger oder kürzer macht, muss die Zeiten in beiden Dateien ändern und den Ton neu erzeugen. Der Test `theMusicKnowsTheScenes` erinnert daran.

Das Intro hält sich an die beiden Schalter: Steht „Musik“ auf aus, was die Voreinstellung ist, laufen nur die Effekte. Beim Tippen springt der Ton mit zur nächsten Szene. Bei reduzierter Bewegung stehen die Bilder still, und es läuft höchstens die Musik.
