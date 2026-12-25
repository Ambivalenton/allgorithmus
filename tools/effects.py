"""Little constellations. Pitch in MIDI, times in seconds. Android loads these short mono cues once."""

# Keep both answers legible at low volume. Wins rise through a bright open consonance.
# Misses fall twice, with a round, lower resonator and no alarm or bright final note.
WINS = (
    ('chime',   (62, 69, 74),     (0, .076, .162)),
    ('harp',    (64, 69, 76),     (0, .092, .175)),
    ('celesta', (62, 66, 69, 74), (0, .056, .127, .217)),
    ('mallet',  (66, 69, 73),     (0, .060, .158)),
    ('tine',    (59, 66, 71, 74), (0, .074, .139, .239)),
    ('pop',     (62, 66, 71),     (0, .086, .172)),
    ('chime',   (57, 64, 69, 73), (0, .063, .144, .212)),
    ('guitar',  (62, 69, 76),     (0, .101, .188)),
    ('mallet',  (59, 62, 66, 71), (0, .054, .112, .206)),
    ('harp',    (66, 71, 74),     (0, .073, .184)),
    ('tine',    (62, 66, 69),     (0, .080, .177)),
    ('celesta', (57, 64, 73, 76), (0, .068, .132, .235)),
    ('pop',     (64, 69, 73, 76), (0, .053, .121, .219)),
    ('chime',   (59, 66, 74),     (0, .103, .181)),
    ('guitar',  (57, 62, 69),     (0, .077, .176)),
    ('harp',    (62, 64, 69, 78), (0, .055, .133, .232)),
)
MISSES = (
    ('fall',   (61, 54),     (0, .133)),
    ('velvet', (60, 55, 50), (0, .097, .197)),
    ('tine',   (62, 57, 53), (0, .087, .188)),
    ('pizz',   (63, 56),     (0, .131)),
    ('mallet', (59, 56, 52), (0, .078, .184)),
    ('fall',   (62, 58, 55), (0, .087, .192)),
    ('velvet', (60, 53),     (0, .147)),
    ('tine',   (59, 52),     (0, .128)),
    ('fall',   (64, 59, 52), (0, .097, .193)),
    ('pizz',   (62, 55, 50), (0, .09, .178)),
    ('mallet', (63, 55),     (0, .123)),
    ('velvet', (62, 59, 54), (0, .081, .179)),
    ('fall',   (58, 51),     (0, .141)),
    ('tine',   (64, 57),     (0, .152)),
)


def tone(instrument, key, at, duration, gain=1., send=.14):
    return instrument, at, key, duration, gain, 0, send


def answer(correct, voice, notes, times):
    layers = []
    for index, (key, at) in enumerate(zip(notes, times, strict=True)):
        final = index == len(notes) - 1
        if correct:
            layers.append(tone(voice, key, at, .386 if final else .227, .91, .21))
            layers.append(tone('chime', key, at + .007, .42 if final else .24, .52, .26))
            if final:
                layers.append(tone('bell', key + 12, at + .023, .36, .141, .27))
                layers.append(tone('harp', key - 12, at, .32, .46))
        else:
            layers.append(tone(voice, key, at, .266 if final else .152, .72, .068))
            layers.append(tone('fall', key, at + .004, .31 if final else .16, .86, .061))
            layers.append(tone('thunk', key - 12, at, .147, .41, .02))
    return (.37 if correct else .31), layers


def cue(peak, voice, span, notes, *extras):
    layers = [tone(voice, key, at, span, 1 - .034 * i, .22) for i, (key, at) in enumerate(notes)]
    return peak, layers + list(extras)


CUES = {
    **{f'hit_{chr(97+i)}': answer(True, *a) for i, a in enumerate(WINS)},
    **{('again' if not i else f'again_{chr(97+i)}'): answer(False, *a) for i, a in enumerate(MISSES)},
    # Buttons, pages, choice, reading and clock.
    'touch': cue(.121, 'pop', .083, [(67, 0)], tone('thunk', 53, 0, .062, .52)),
    'unfold': cue(.165, 'mallet', .185, [(62, 0), (69, .063)], tone('air', 69, 0, .173, .49)),
    'fold': cue(.143, 'pop', .156, [(69, 0), (62, .054)], tone('brush', 64, 0, .176, .35)),
    'page_next': cue(.127, 'harp', .157, [(69, 0), (71, .041)], tone('brush', 50, 0, .116, .42)),
    'page_back': cue(.127, 'harp', .157, [(66, 0), (64, .041)], tone('brush', 50, .018, .116, .42)),
    'choose': cue(.167, 'pop', .132, [(71, 0)], tone('mallet', 59, 0, .114, .45)),
    'unchoose': cue(.152, 'pop', .107, [(64, 0)], tone('thunk', 52, .006, .085, .54)),
    'hint': cue(.207, 'bell', .352, [(64, 0), (71, .085)], tone('air', 81, .02, .25, .26)),
    'bookmark': cue(.176, 'pizz', .25, [(69, 0), (76, .066)], tone('rim', 73, .008, .065, .319)),
    'clock': cue(.109, 'mallet', .111, [(69, 0)], tone('rim', 76, 0, .064, .45)),
    'skip_card': cue(.155, 'brush', .192, [(64, 0)], tone('pizz', 62, .012, .134, .72)),
    'write_key': cue(.115, 'thunk', .065, [(69, 0)], tone('pop', 74, .005, .07, .37)),
    'erase_key': cue(.108, 'thunk', .084, [(62, 0)], tone('brush', 50, 0, .094, .42)),
    'binary': cue(.132, 'pulse', .093, [(72, 0)], tone('pop', 60, .017, .08, .42)),
    # Trading, grabbing and placing a module, picking up, playing and dealing cards.
    'purchase': cue(.252, 'celesta', .312, [(69, 0), (76, .057), (81, .124)], tone('thunk', 54, 0, .128, .41)),
    'sell': cue(.232, 'guitar', .242, [(74, 0), (69, .054), (71, .11)], tone('rim', 81, .127, .14, .35)),
    'loot': cue(.228, 'chime', .32, [(76, 0), (81, .063)], tone('bell', 88, .072, .35, .168)),
    'upgrade': cue(.31, 'tine', .496, [(57, 0), (64, .067), (71, .13), (74, .22)],
                   tone('swell', 69, 0, .22, .45), tone('chime', 81, .238, .489, .39)),
    'grab': cue(.141, 'thunk', .125, [(54, 0)], tone('pizz', 66, .006, .158, .53)),
    'install': cue(.199, 'thunk', .178, [(50, 0), (62, .061)], tone('chime', 74, .067, .198, .46)),
    'tool_use': cue(.198, 'mallet', .21, [(57, 0), (69, .072)], tone('rim', 86, .064, .127, .24)),
    'card_pick': cue(.156, 'brush', .163, [(60, 0)], tone('pizz', 69, .013, .122, .69)),
    'card_play': cue(.189, 'air', .198, [(60, 0)], tone('thunk', 56, .079, .166, .9)),
    'swap': cue(.185, 'brush', .18, [(54, 0), (62, .079)], tone('pop', 69, .105, .121, .58)),
    'reroll': cue(.184, 'rim', .107, [(59, 0), (65, .041), (62, .103), (68, .198)], tone('air', 56, 0, .24, .65)),
    'pack': cue(.26, 'pizz', .268, [(62, 0), (66, .083), (71, .146)], tone('swell', 62, 0, .17, .49)),
    # Flight and destinations.
    'launch': cue(.268, 'harp', .51, [(50, 0), (57, .091), (64, .151), (69, .254)],
                  tone('swell', 57, 0, .249, .61), tone('air', 64, .118, .563, .29)),
    'jump': cue(.271, 'velvet', .63, [(50, 0), (57, .075), (69, .275), (74, .424)],
                tone('swell', 50, 0, .367, .66), tone('kick', 35, .32, .48, .63), tone('air', 66, .341, .71, .34)),
    'planet': cue(.178, 'mallet', .256, [(62, 0), (66, .052)], tone('pop', 50, 0, .194, .46)),
    'moon': cue(.161, 'bell', .285, [(74, 0)], tone('pop', 71, .045, .141, .68)),
    'sun': cue(.198, 'tine', .35, [(57, 0), (64, .064)], tone('bell', 76, .093, .37, .31)),
    'shop': cue(.201, 'pizz', .241, [(59, 0), (66, .093), (64, .17)]),
    # Crew signatures for the porthole and the table.
    'luna': cue(.21, 'purr', .359, [(56, 0)], tone('whistle', 70, .056, .199, .29)),
    'bit': cue(.173, 'pulse', .125, [(69, 0), (81, .088)], tone('thunk', 53, 0, .16, .6)),
    'vega': cue(.194, 'velvet', .356, [(62, 0), (69, .076)], tone('air', 74, .036, .387, .45)),
    'nova': cue(.215, 'whistle', .204, [(64, 0), (62, .168)], tone('velvet', 52, 0, .196, .52)),
    'kernel': cue(.178, 'thunk', .122, [(59, 0), (62, .061), (59, .183)], tone('pop', 71, .176, .16, .51)),
    'pixel': cue(.176, 'pop', .145, [(74, 0), (69, .067), (76, .165)]),
    'otta': cue(.212, 'mallet', .213, [(64, 0), (64, .091)], tone('bell', 83, .097, .37, .4)),
    # Small steps and larger cadences share the rising shape of the D major theme.
    'ignite': cue(.164, 'thunk', .155, [(51, 0)], tone('air', 50, 0, .161, .71)),
    'count_up': cue(.117, 'mallet', .131, [(62, 0)], tone('pop', 50, 0, .125, .41)),
    'spark': cue(.151, 'chime', .171, [(69, 0), (76, .036)], tone('thunk', 57, 0, .138, .62)),
    'link': cue(.237, 'mallet', .248, [(66, 0), (74, .084)], tone('chime', 74, .083, .243, .53)),
    'target_hit': cue(.35, 'harp', .454, [(62, 0), (69, .069), (74, .138), (78, .222)],
                      tone('chime', 81, .235, .436, .44), tone('tine', 50, .11, .562, .67)),
    'star_day': cue(.31, 'celesta', .567, [(59, 0), (66, .09), (69, .17), (74, .32), (78, .434)],
                    tone('pad', 62, .058, .95, .53), tone('harp', 81, .426, .55, .4)),
    'solved': cue(.369, 'chime', .577, [(62, 0), (69, .085), (74, .16), (78, .245), (76, .415), (81, .53)],
                  tone('tine', 50, 0, .89, .78), tone('tine', 66, .53, .58, .62), tone('air', 74, .12, .53, .27)),
    'sunrise': cue(.338, 'harp', .811, [(50, 0), (57, .074), (66, .169), (69, .247), (74, .328), (78, .439)],
                   tone('strings', 62, 0, 1.37, .48), tone('pad', 69, 0, 1.27, .38), tone('bell', 81, .477, .91, .45)),
    'setback': cue(.266, 'velvet', .365, [(62, 0), (57, .145), (50, .361)],
                   tone('fall', 61, 0, .39, .69), tone('tine', 53, .344, .515, .3)),
}


def effects():
    for name, (level, events) in CUES.items():
        seconds = max(start + length for _, start, _, length, *_ in events) + .086
        yield name, seconds, False, level, events
