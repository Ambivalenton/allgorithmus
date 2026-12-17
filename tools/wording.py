"""Different ways of asking for the same skill, with the factual examples kept in kdm.txt."""

PROMPTS = {
    'definition': (
        '„{a}“ – nach welchem Fachbegriff suchst du?',
        '„{a}“ ist die Umschreibung. Welcher Fachausdruck passt dazu?',
        'Wähle die Bezeichnung für „{a}“.',
        'Welche Beschriftung beschreibt genau diese Funktion? „{a}“',
        'Eine Lernkarte erklärt „{a}“. Was gehört als Stichwort auf die Vorderseite?',
        'Was ist unter „{a}“ im Fach zu verstehen?',
        'Erkennst du den Begriff an diesem Merkmal? „{a}“',
        'Dein Gegenüber umschreibt einen Begriff als „{a}“. Welchen meint es?',
        'Du suchst im Register unter „{a}“. Welches Stichwort führt zum passenden Eintrag?',
        'Welche Option lässt sich durch „{a}“ definieren?',
        'Gesucht ist eine Bezeichnung aus dem Fachgebiet. Der Hinweis lautet „{a}“.',
        'Welche der Bezeichnungen deckt sich mit dieser Definition? „{a}“',
    ),
    'example': (
        '{a}\nWie würdest du den beschriebenen Sachverhalt fachlich benennen?',
        'Was veranschaulicht dieses Beispiel? {a}',
        '{a}\nWähle die Bezeichnung, die zur Situation passt.',
        'Welches Konzept erkennst du hier? {a}',
        '{a}\nAuf welchen Fachbegriff kommt es dabei an?',
        'Ordne der folgenden Situation den passenden Begriff zu. {a}',
        '{a}\nWelche der Optionen bezeichnet den beschriebenen Fall?',
        'Lies den Praxisfall. {a}\nWelche Bezeichnung passt?',
        '{a}\nUnter welchem Begriff lässt sich der Fall einordnen?',
        'Wie heißt das in der Fachsprache? {a}',
        '{a}\nWelcher Begriff erklärt den entscheidenden Punkt?',
        'Welches Stichwort würdest du bei diesem Beispiel notieren? {a}',
    ),
    'pair-definition': (
        'Zwei Definitionen, zwei Begriffe. Welche passen?\n1. {a}\n2. {b}',
        'Wähle je eine Bezeichnung zu A und B.\nA · {a}\nB · {b}',
        'Welche beiden Begriffe grenzen diese Beschreibungen voneinander ab?\n1. {a}\n2. {b}',
        'Unter welchen Stichwörtern schlägst du diese beiden Definitionen nach?\n1. {a}\n2. {b}',
        'Für zwei Lernkarten fehlen die Überschriften.\nA · {a}\nB · {b}\nWas gehört auf die Karten?',
        'Entscheide, welche zwei Fachausdrücke die Stichpunkte bezeichnen.\n1. {a}\n2. {b}',
        'Die Schulungsfolie enthält zwei Definitionen. Ergänze die zugehörigen Begriffe.\n1. {a}\n2. {b}',
        'Welche Optionen decken zusammen beide Beschreibungen ab?\nA · {a}\nB · {b}',
    ),
    'pair-example': (
        '{a}\n{b}\nWelche zwei Begriffe passen zu den Beispielen?',
        'Zwei Situationen zur Einordnung.\nA · {a}\nB · {b}\nWähle für jede einen Fachbegriff.',
        'Was zeigen diese beiden Fälle fachlich?\nFall 1 · {a}\nFall 2 · {b}',
        'Ein Team sammelt Beispiele für seine Einweisung.\nA · {a}\nB · {b}\nWelche Überschriften passen?',
        'Benenne beide beschriebenen Sachverhalte.\n1. {a}\n2. {b}',
        'Im Gespräch geht es um zwei verschiedene Dinge.\nA · {a}\nB · {b}\nWie heißen sie?',
        'Stelle je eine Verbindung zwischen Beispiel und Begriff her.\n1. {a}\n2. {b}',
        'Welche beiden Optionen passen zu diesen Beispielen aus der Praxis?\nA · {a}\nB · {b}',
        'Finde für beide Fälle den konkreten Fachausdruck.\n1. {a}\n2. {b}',
        'Für das Protokoll brauchst du zwei Fachausdrücke.\nA · {a}\nB · {b}\nWelche trägst du ein?',
        'Welche zwei Bezeichnungen würdest du für diese Beispiele verwenden?\n1. {a}\n2. {b}',
        'Erkenne die Begriffe an ihrem Einsatz.\nFall A · {a}\nFall B · {b}',
    ),
    'gap': (
        '„{a}“ beschreibt den Fachbegriff ___.',
        'Zur Beschreibung „{a}“ passt der Begriff ___.',
        'Die passende Bezeichnung lautet ___. Umschrieben ist damit „{a}“.',
        'In der Übersicht fehlt das Stichwort. „{a}“ steht dort bei ___.',
        '___ ist die gesuchte Bezeichnung für „{a}“.',
        'Beim Nachschlagen führt „{a}“ zum Eintrag ___.',
        '„{a}“ lässt sich im Protokoll mit dem Fachwort ___ benennen.',
        'Ergänze die Bezeichnung in dieser Lernnotiz. „{a}“ gehört zu ___.',
        'Unter ___ findest du diese Definition. „{a}“',
        'Die Kurzbeschreibung „{a}“ soll einen Titel bekommen. Er lautet ___.',
        'Ziel ist die genaue Bezeichnung. Für „{a}“ lautet sie ___.',
        'Wie formulierst du das fachlich knapp? „{a}“ steht für ___.',
    ),
    'gap-case': (
        '{b}\nIn diesem Beispiel ist ___ der Begriff für „{a}“.',
        '{b}\nAuf der Lernkarte gehört dieses Beispiel zum Begriff ___. Gemeint ist „{a}“.',
        'Am Beispiel wird deutlich, was mit „{a}“ gemeint ist. {b}\nDer Fachbegriff lautet ___.',
        'Für den Praxisfall fehlt die Bezeichnung. {b}\n„{a}“ heißt hier ___.',
        '{b}\nPassend zu diesem Fall wird „{a}“ als ___ bezeichnet.',
        'Die Situation zeigt „{a}“. {b}\nDer zugehörige Fachausdruck ist ___.',
        '{b}\nJetzt geht es um die genaue Bezeichnung. „{a}“ steht für ___.',
        '„{a}“ ist die Kurzbeschreibung. {b}\nAls Begriff passt ___.',
    ),
    'teach': (
        'Erkläre einer neuen Kollegin den Unterschied zwischen „{a}“ und „{b}“. Gib je ein Beispiel.',
        'Im Team fallen die Begriffe „{a}“ und „{b}“. Was bedeuten sie? Zeige es an zwei Beispielen.',
        'Schreibe eine kurze Einführung zu „{a}“ und „{b}“. Mache beide Begriffe an je einem Beispiel klar.',
        'In welchen Situationen sprichst du von „{a}“ und von „{b}“? Erkläre beide Begriffe anhand eigener Beispiele.',
        'Wie würdest du „{a}“ und „{b}“ jemandem aus einer anderen Abteilung erklären? Nenne je ein konkretes Beispiel.',
        'Für die Einweisung brauchst du zwei kurze Definitionen. Formuliere sie für „{a}“ und „{b}“ und ergänze je ein Beispiel.',
    ),
}


def concept_prompt(form, module, index, a, b=''):
    choices = PROMPTS[form]
    offset = int(module[1:]) * 5 + ord(module[0]) * 3 + index
    if form == 'example' and a.endswith('?'):
        return a
    return choices[offset % len(choices)].format(a=a, b=b)


def term_feedback(concept, example=True):
    aliases, meaning, situation = concept
    explanation = f'{aliases[0]} – {meaning.rstrip(".")}.'
    # Some authored examples are questions. Their scenario remains readable without the question.
    if example:
        if situation.endswith('?'):
            sentences = situation.split('. ')
            situation = '. '.join(sentences[:-1]).rstrip('.') + '.' if len(sentences) > 1 else ''
        if situation:
            explanation += f'\nBeispiel: {situation}'
    return explanation
