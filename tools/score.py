"""Lunas siebter Himmel. All times in this file are measured in eighths, including delay taps."""
import re
from math import sin, tau

from encounters import Chart

# A little question and its descending answer. The first phrase of the commission answers in D minor.
# Four eight-bar sections: theme, floating bridge, half-time breakdown, decorated return.
ORBIT = Chart('Orbit', 'Lunas siebter Himmel', 96,
    'K..r..S.k.K.R. K..k..S..rK.S. K..rS..kK..S.r K.k.S..rK.kS.. '
    'K.....R.K...r. K...r...S..k.. K..r..S.k.K.R. K..k..S..rK.S.',
    'tine whistle harp',
    'Dmaj9 F#m7 Gmaj9 A13 Bm9 Em9 G6 Asus '
    'Em9 A13 Dmaj9 B7 Em9 F#m7 Gmaj9 A9 '
    'Bm9 Gmaj9 D6 F#m7 Em9 G6 Gm9 Asus '
    'Dmaj9 A6 Gmaj9 F#7 Bm9 Em9 Gmaj9 A13',
    '. A4 D5 F#5 - - E5 - . A4 C#5 D5 - | A4 - . F#4 A4 - C#5 - - B4 A4 - |'
    'B4 - D5 A5 - - G5 F#5 D5 - - . B4 | A4 - E4 - . G4 B4 - C#5 - - |'
    '. F#4 A4 D5 - - C#5 - . A4 B4 F#4 - | G4 - B4 D5 - F#5 E5 - - . B4 G4 |'
    'D5 - - B4 A4 G4 E4 - - . G4 B4 - | A4 - - . E5 - D5 B4 - . A4 |'
    'G4 B4 - F#5 E5 - - . B4 - G4 E4 | C#5 - B4 A4 G4 - . E4 G4 B4 - - |'
    'F#4 - A4 E5 D5 - - . C#5 D5 F#5 - | D#5 - - F#5 B4 - A4 - - F#4 |'
    'E4 G4 B4 D5 F#5 - E5 - - . G5 F#5 | E5 - C#5 A4 . F#4 A4 B4 C#5 - - |'
    'B4 - D5 G5 - - . F#5 E5 D5 B4 - A4 | B4 C#5 - E5 . A4 - - . E4 |'
    'D5 - - - . . F#4 - . A4 B4 - | . . B4 D5 A4 - - - . G4 |'
    'F#4 A4 B4 D5 - - E5 - . D5 | C#5 - - - . . A4 - . E4 |'
    '. G4 B4 E5 - - D5 - - . B4 | . G4 B4 E5 - - D5 - . G5 F#5 |'
    '. G4 Bb4 F5 - - D5 - - C5 Bb4 G4 | A4 - - . E4 - - A4 - B4 D5 E5 - |'
    'F#5 - . A4 D5 E5 F#5 - E5 - C#5 D5 - | B4 - A4 F#4 E4 - . C#5 - B4 A4 - |'
    'B4 D5 - F#5 A5 - G5 F#5 D5 - - . G4 | A#4 - C#5 - . E5 F#5 - E5 C#5 - |'
    'B4 F#4 A4 D5 - - C#5 - A4 B4 F#4 - | G4 B4 D5 F#5 - - E5 - B4 G4 E4 - |'
    'D5 - . B4 A4 G4 B4 - D5 - . F#5 E5 | E5 - - C#5 . B4 A4 - . G4 E4',
    'home', .081)

INTERVALS = {
    'maj9': (4, 7, 11, 14), 'maj7': (4, 7, 11, 12), '6': (4, 7, 9, 14),
    'm9': (3, 7, 10, 14), 'm7': (3, 7, 10, 12), '7': (4, 7, 10, 12),
    '13': (4, 10, 14, 21), '9': (4, 7, 10, 14), 'sus': (5, 7, 10, 14),
    'ø': (3, 6, 10, 12), 'm7b5': (3, 6, 10, 12),
}


def split(label):
    letter, accidental, suffix = re.fullmatch(r'([A-G])([b#]?)(.*)', label).groups()
    key = 'C D EF G A B'.index(letter) + {'b': -1, '#': 1, '': 0}[accidental]
    return key, suffix


def pitch(name):
    key, octave = split(name)
    return (int(octave) + 1) * 12 + key


def chord(label):
    key, quality = split(label)
    # Keep roots on phone speakers and inversions close to middle C.
    root = 34 + (key - 34) % 12
    keys = sorted(52 + (key + interval - 52) % 12 for interval in INTERVALS[quality])
    if keys[1] - keys[0] < 3:
        keys.append(keys.pop(0) + 12)
    return root, keys


def melody(line, size):
    cells = line.split()
    assert len(cells) <= size, line
    i = 0
    while i < len(cells):
        label = cells[i]
        end = i + 1
        while end < len(cells) and cells[end] == '-':
            end += 1
        if label != '.':
            yield i, pitch(label), end - i
        i = end


def arrange(chart):
    size = 2 * chart.meter
    lines, changes, patterns = chart.melody.split('|'), chart.chords.split(), chart.groove.split()
    assert len(lines) == len(changes) == (32 if chart is ORBIT else 8)
    assert all(len(p) == size and set(p) <= set('.KrkRST') for p in patterns)
    lead, partner, keys = chart.voices.split()
    style = chart.gesture
    beat = 30 / chart.bpm
    events = []
    orchestral = style in ('exam', 'three', 'restore', 'voyage', 'seal')
    distant = style in ('horizon', 'ghost', 'null', 'tide')
    bouncing = style in ('coins', 'queue', 'balance', 'magic', 'debate', 'sample', 'bear')

    for bar in range(chart.bars):
        page, measure = divmod(bar, 8)
        end = bar == chart.bars - 1
        intro = bar < 2
        # The middle eight takes the solo away from the lead before the two meet again.
        middle = page == 1 and chart.bars >= 24
        peak = bar >= chart.bars - 8 and not end
        air = (chart is ORBIT and page == 2) or (measure in (4, 5) and middle)
        line = list(melody(lines[bar % len(lines)], size))
        bass, notes = chord(changes[bar % len(changes)])
        groove = patterns[page * 2 + bar % 2 if chart is ORBIT else (bar + int(middle)) % 2]
        accents = [i for i, drum in enumerate(groove) if drum in 'KST']
        weight = .74 if air else .79 if end else .93 if intro else 1.05 if peak else 1.

        def play(i, instrument, key, length, gain, pan=0, wet=.24, late=0):
            when = (bar * size + i + (chart.swing if i % 2 == 1 else 0)) * beat + late
            events.append((instrument, when, key, length * beat, gain * weight, pan, wet))

        # Syncopated kit. Leave room at the turnaround, even in the heaviest pieces.
        for i, hit in enumerate(groove):
            if (air and i % 3) or (end and i >= size - 4) or (intro and i > size / 2 and bar == 0):
                continue
            if hit in 'Kk':
                play(i, 'kick', 32, 1.25, (.47 if hit == 'K' else .26) * (.72 if distant else 1), wet=.012)
            elif hit == 'S':
                play(i, 'snare', 52, .94, .13 if orchestral else .103, .06, .24, .012)
                if peak:
                    play(i, 'brush', 70, .83, .088, -.3, .19, .026)
            elif hit in 'Rr':
                play(i, 'rim', 70 if hit == 'R' else 73, .49, .116 if hit == 'R' else .066, -.24, .21, .009)
            elif hit == 'T':
                play(i, 'tom', bass + 7, 1.65, .34 if orchestral else .214, .18, .38)
            if not (intro or air or distant) and (i % 2 or (not middle and not bouncing)):
                open_hat = i == size - 1 and bar % 2
                play(i, 'brush' if bouncing or open_hat else 'hat', 75, .88 if open_hat else .31,
                     (.093 if i % 2 else .046) * (1 + .13 * sin(i * 5 + bar)), .29, .14, .005)
        if measure in (3, 7) and not end:
            play(size - 3, 'swell', bass + 24, 3.25, .079 if orchestral else .044, -.2, .42)
            if not (air or distant):
                for i in range(2 if peak or orchestral else 1):
                    play(size - 1 + .48 * i, 'tom' if orchestral else 'rim', (48 if orchestral else 68) - 3*i,
                         .82 if orchestral else .37, .16 if orchestral else .098, .35 - i * .65)

        # Bass answers the kick. Passing notes lead into the actual next chord, including at the seam.
        low = 'sub' if distant or orchestral or air else 'bass'
        attacks = [0] if air or end else sorted({0, *(i for i in accents if i > 1 and i < size - 1)})
        for j, i in enumerate(attacks):
            gap = (attacks[j + 1] if j + 1 < len(attacks) else size) - i
            note = bass + (0 if not j else 12 if (j + bar) % 3 == 0 else 7 if bouncing else 0)
            play(i, low, note, gap * (.71 if bouncing else .92), .29 if not j else .213, wet=.032, late=.008)
        if chart is ORBIT and not (air or end):
            # The bass anticipates the third accent, and lands on the seventh on the way home.
            for off, jump in (((4.5, 7), (9, 12)) if page != 1 else ((3, 12), (6.5, 7))):
                play(off, 'bass', bass + jump, .95, .155, wet=.05)
            if bar % 4 == 2:
                play(12.5, 'guitar', notes[-1], 1.6, .077, -.36, .51)
        if not (end or air or distant) and bar % 2 and size - attacks[-1] > 1:
            upcoming = chord(changes[(bar + 1) % len(changes)])[0]
            play(size - 1, 'bass', upcoming - 1, .84, .147, wet=.024)

        # A soft stereo bed, a short syncopated chord and answers from a moving third voice.
        for i, key in enumerate(notes):
            pan = (-.70, .36, -.34, .71)[i]
            if not bouncing or i % 2 == 0 or middle:
                play(-.65 + .06 * i, 'strings' if orchestral else 'pad', key, size + 2.45,
                     .099 if air or orchestral else .073, pan, .46)
            if not air and not (style == 'null' and i < 2):
                at = 1 if bouncing or style == 'null' else 0
                play(at, keys, key, min(4.4, size * .5), .082 if i else .093, pan, .23, .017 * i)
                if not intro and not end and i != 0:
                    play(size - 3 if style != 'home' else (7 if page == 1 else 9),
                         keys, key, 2.36, .053, -pan, .22, .011 * i)
        if not (end or intro) and (peak or middle or style in ('ring', 'tentacles', 'packets', 'handoff')):
            for i in range(1, size, 1 if style in ('tentacles', 'packets') else 2):
                degree = (0, 2, 1, 3, 2, 0, 3, 1)[(i // 2 + bar) % 8]
                play(i, 'harp' if keys == 'strings' else keys, notes[degree] + (12 if i % 3 else 0),
                     2.5, .044 if air else .062, .51 * sin(i + bar), .32)

        # Individual calls, rests, delays and counterpoint are part of the score, not random variations.
        for j, (i, key, length) in enumerate(line):
            voice = partner if middle or (style == 'debate' and bar % 2) else lead
            if style == 'home':
                voice = ('tine', 'whistle', 'bell', 'tine')[page]
            if style == 'handoff':
                voice = (lead, partner, keys)[(j + bar) % 3]
            if style == 'change' and measure >= 5:
                voice = partner
            if style == 'three' and j >= 3:
                voice = 'brass'
            if style == 'contact' and j % 3 == 1:
                length = .37
            if style == 'bear' or (middle and style in ('restore', 'horizon', 'voyage')):
                key -= 12
            if style == 'home' and page == 2:
                voice = 'velvet' if measure < 4 else 'guitar'
            # Make space for a breakdown in the middle eight.
            if middle and chart is not ORBIT and j % 3 == 1 and length == 1:
                continue
            held = voice in ('whistle', 'vox', 'strings', 'brass', 'reed', 'velvet')
            duration = length + (.29 if held else 1.36)
            gain = (.188 if held else .257) * (1 if not j or length > 1 else .82)
            if key >= 78:
                gain *= .81
            pan = (-.28 if j % 2 else .28) if style in ('balance', 'join', 'packets') else -.09
            play(i, voice, key, duration, gain, pan, .52 if distant else .35, .009)
            if chart is ORBIT and not air:
                play(i + 1.5, 'velvet', key, duration + .27, gain * .24, .69, .6)
                play(i + 3, 'tine', key, duration, gain * .10, -.72, .46)
                if length > 1:
                    play(i + .04, 'vox', key - 12, length + .65, .075, -.26, .49)
            if peak and (length > 1 or j == 0):
                play(i, partner if style != 'home' else 'celesta', key - 12 if key > 64 else key,
                     duration + .41, .105, .21, .41, .027)
            if style in ('twins', 'latency', 'restore', 'horizon', 'join', 'tide', 'ghost'):
                delay = {'twins': 4, 'latency': 2.75, 'restore': 2, 'horizon': 3.5,
                         'join': 1.5, 'tide': 3, 'ghost': 2.5}[style]
                if style in ('twins', 'latency', 'ghost') or j % 2 == 0:
                    play(i + delay, partner, key - (12 if style in ('join', 'restore', 'horizon') else 0),
                         duration, .136 if style == 'twins' else .072, .52, .53)
            elif style in ('wish', 'glints', 'coins', 'magic', 'home', 'exam') and (length >= 2 or j == 0):
                play(i + .16, 'celesta', key + (12 if key < 74 else 0), 3.2, .049, .39, .44)
                play(i + 1.5, 'harp', key, 2.7, .049, -.48, .46)
            elif style in ('contact', 'fax', 'comma', 'sample') and j % 3 == 0:
                play(i + .37, 'pop', key, .43, .082, .32, .09)
            elif style in ('rise', 'threshold', 'seal', 'voyage') and measure >= 4 and j % 2 == 0:
                play(i, 'strings', key - 12, length + 1.52, .12, -.37, .38)
            elif style == 'bottle' and measure < 6 and j == 0:
                play(i + .15, 'pop', key + 12, .81, .096, -.32)
        if style in ('tentacles', 'magic', 'wish') and measure % 2:
            for n, key in enumerate(notes):
                play(size - 2 + .38 * n, 'bell', key + 12, 2.4, .061, n * .26 - .4, .53)
        if style == 'horizon':
            play(0, 'swell', bass, size, .064, .33 * sin(measure * tau / 8), .74)
    return events
