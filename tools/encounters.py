"""Original battle suites for the thirty rivals, the commission and the singularity."""
from array import array
from functools import lru_cache
from math import sin, tau, exp, tanh
from random import Random

# Each suite has a progression, drum accents, a solo section and a tempo.
# Degrees are zero-based. Negative degrees put the bass below the tonic.
SUITES = (
    ((0, -2, -1, 0, -2, 2, -1, -3), (0, 1.5, 3), 'horn', 108),
    ((0, 3, -2, -1, 0, 2, 3, -3), (0, .75, 2.5), 'cello', 124),
    ((0, -2, 2, -1, 3, -2, -1, 0), (0, 2, 2.75, 3.5), 'choir', 102),
    ((0, -1, 3, -2, 0, 3, -1, -3), (0, 1.5, 2, 3.25), 'horn', 128),
    ((0, 2, -1, 3, -2, -1, 0, -3), (0, 1.5, 2.75, 3.5), 'cello', 116),
    ((0, 3, -2, -1, 2, 3, -2, -3), (0, 1, 2.5, 3.5), 'horn', 112),
    ((0, 1, 0, -2, 3, 1, 0, -3), (0, .5, 2.5), 'choir', 94),
)

# A two-bar call and response per rival within a suite. Long values leave air between the pulses.
CALLS = (
    ((0, 0, 1.5), (1.5, 4, .75), (2.5, 7, 2), (5, 6, 1), (6.25, 4, 1.4)),
    ((.5, 7, 1), (1.5, 6, .5), (2, 4, 1.6), (4, 2, 2.6), (7, 3, .7)),
    ((0, 0, 2.4), (2.5, 2, .5), (3, 4, 1.5), (5.5, 5, .8), (6.5, 4, 1.3)),
    ((0, 4, .8), (1, 4, .5), (1.5, 5, .9), (2.5, 7, 1.5), (4.5, 9, 2.5)),
    ((.5, 2, 1.25), (2, 0, 1), (3, 2, .75), (4, 4, 2.4), (6.5, 3, .9)),
    ((0, 7, 1.6), (2, 4, 1), (3.5, 0, 1.5), (5.5, 2, .7), (6.5, 4, 1.3)),
    ((0, 0, .7), (1, 4, .7), (2, 7, 1.8), (4, 9, 1.5), (5.5, 7, .8), (6.5, 6, 1.3)),
    ((0, 7, 2.8), (3, 8, .7), (4, 7, 1.2), (5.5, 4, .7), (6.5, 0, 1.5)),
)


@lru_cache(maxsize=384)
def section(key, length, instrument, rate):
    """Detuned desks, bowed attacks and a little breath, synthesized once per pitch and articulation."""
    rng = Random(71 + key)
    step = tau * 440 * 2**((key-69)/12) / rate
    out = array('f')
    noise = 0.
    for j in range(length):
        t = j / rate
        phase = j * step
        age = j / length
        remaining = (length-j-1) / rate
        if instrument == 'drum':
            # Falling skin tension, low shell resonance and a damped beater.
            noise = .68*noise + .32*rng.uniform(-1, 1)
            tone = sin(phase+15*(1-exp(-34*t))) + .42*sin(1.51*phase) + .21*sin(2.07*phase)
            tone += (.64*noise + .23*sin(4.3*phase))*exp(-34*t)
            env = min(1, t*220, remaining*20)*exp(-5.3*t)
        elif instrument == 'swell':
            noise = .90*noise + .10*rng.uniform(-1, 1)
            tone = 2.7*noise + .09*sin(phase)
            env = sin(tau*.5*age**3)**1.5
        elif instrument == 'bow':
            tone = .65*sin(phase) + .23*sin(2.006*phase) + .15*sin(3*phase) + .09*sin(4.99*phase)
            env = min(1, t*51, remaining*19)*exp(-2.2*age)
        elif instrument == 'bass':
            tone = .66*sin(phase) + .28*sin(2*phase) + .19*sin(3.003*phase)
            env = min(1, t*18, remaining*6)*exp(-1.55*age)
        else:
            vibrato = .095*sin(tau*4.8*t)*min(1, t*2)
            a = phase + vibrato
            body = .46*sin(a) + .27*sin(phase*.996) + .27*sin(phase*1.005)
            if instrument == 'horn':
                bloom = min(1, t*3.4)
                tone = body + bloom*(.46*sin(2*a) + .28*sin(3.001*a) + .12*sin(4*a) + .055*sin(5*a))
                env = min(1, t*8, remaining*5)*(.65 + .35*sin(tau*.5*age))
            elif instrument == 'choir':
                tone = .72*body + .19*sin(2.007*a) + .17*sin(2.996*a) + .06*sin(4.01*a)
                env = sin(tau*.5*age)**.85
            else:
                tone = body + .34*sin(2.01*a) + .22*sin(3*a) + .095*sin(4.994*a)
                env = min(1, t*10, remaining*4)*(.72 + .28*sin(tau*.5*age))
        out.append(tone*env)
    return out


def hall(samples, rate):
    """Early reflections and a diffuse tail, with circular delays so the loop joins cleanly."""
    for seconds, gain in ((.043, .22), (.081, .19), (.147, .16), (.263, .14), (.397, .09)):
        delay = round(seconds*rate)
        reflection = samples[-delay:] + samples[:-delay]
        for i, x in enumerate(reflection):
            samples[i] += x*gain
    for i, x in enumerate(samples):
        samples[i] = tanh(.93*x)


def battles(folder, mix, rate):
    for boss in range(32):
        suite, player = divmod(boss, 6)
        if boss == 31:
            suite = 6
        progression, accents, solo, bpm = SUITES[suite]
        call = CALLS[player if boss < 30 else boss-24]
        beat = 60 / bpm
        tonic = (38, 35, 40, 36, 41, 38)[player]
        intervals = (0, 1 if boss == 31 else 2, 3, 5, 7, 8, 10)
        track = mix(64*beat)
        samples = track.data

        def add(at, degree, beats, gain, instrument):
            key = tonic + 12*(degree//7) + intervals[degree%7]
            start = round(at*beat*rate) % len(samples)
            for x in section(key, round(beats*beat*rate), instrument, rate):
                samples[start] += x*gain
                start += 1
                if start == len(samples):
                    start = 0

        # Four phrases: low strings, the first answer, a full orchestral crest and a suspended return.
        for bar in range(16):
            chord = progression[bar % 8]
            pos = bar*4
            weight = (.66, .84, 1., .86)[bar//4]
            if bar == 15:
                weight = .53
            add(pos, chord, 4.2, .33*weight, 'bass')
            for i, degree in enumerate((0, 4, 9)):
                add(pos-.35+.055*i, chord+7+degree, 5, .133*weight, 'choir')
            for i, offset in enumerate(accents):
                if (bar < 2 and i > 0) or (bar == 15 and offset > 1):
                    continue
                add(pos+offset, -2 if i == 0 else 0, 1.8, (.68 if i == 0 else .39)*weight, 'drum')
                add(pos+offset, chord+7, .88, .18*weight, 'bass')
            if bar in (3, 7, 11):
                add(pos+.66, 14, 3.7, .155, 'swell')
                add(pos+3.68, 2, 1.8, .28, 'drum')
            pattern = (0, 4, 7, 4, 2, 4, 7, 9)
            for i in range(0, 8, 2 if bar in (0, 1, 14, 15) else 1):
                degree = pattern[(i+player) % 8]
                add(pos+i*.5, chord+7+degree, .55, (.17 if i%2 else .25)*weight, 'bow')
                if 8 <= bar < 12 and i%2 == 0:
                    add(pos+i*.5+.022, chord+14+degree, .55, .077, 'bow')
            if bar%2 == 0:
                for offset, degree, length in call:
                    # Follow the change at the midpoint. The last response clears space for the first downbeat.
                    if bar == 14 and offset >= 4:
                        break
                    root = progression[(bar+int(offset//4)) % 8]
                    pitch = root + 7 + degree
                    add(pos+offset, pitch, length+.22, .29*weight, solo)
                    if 4 <= bar < 14:
                        add(pos+offset+.038, pitch+7, length+.36, .135*weight, 'cello')
                    if 8 <= bar < 12:
                        add(pos+offset+.085, pitch+11, length+.38, .11, 'choir')
        hall(samples, rate)
        track.write(folder, f'rival_{boss:02}', .73, music=True)
