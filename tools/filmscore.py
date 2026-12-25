"""Allgorithmus · score and sound effects of the story before the first flight.

Everything is computed here: no samples, soundfonts or outside material. Two stereo files share one clock with the
pictures in Prologue.kt, so the music and the effects can be switched separately. Unlike soundtrack.py this needs numpy
and ffmpeg and does not run in the build. After a change to the timing of the story run

    python3 tools/filmscore.py app/src/main/res/raw

and commit both files. 80 beats a minute, one beat is .75 s, one bar 3 s.
"""
import subprocess
import sys
from pathlib import Path

import numpy as np

SR = 44100
TAU = 2 * np.pi
# Start of each picture, the same as the sums of Scene.seconds in Prologue.kt.
GALAXY, HEART, GREY, ASK, CREW, LAUNCH, END = 0, 9, 18, 28.5, 39, 48, 78
BURST, WAVE, HIT, LIFT, TITLE = 1.5, GREY + 4, ASK + 6, LAUNCH + 1.5, LAUNCH + 6
rng = np.random.default_rng(2027)


def hz(key):
    return 440 * 2 ** ((key - 69) / 12)


def ramp(n, *points):
    """An envelope through (share of the length, value), eased."""
    x, y = zip(*points)
    return np.interp(np.linspace(0, 1, n), x, y)


def band(noise, low, high):
    """Noise between two frequencies with soft edges."""
    spec = np.fft.rfft(noise)
    f = np.fft.rfftfreq(len(noise), 1 / SR)
    spec *= 1 / (1 + (np.maximum(low, 1) / np.maximum(f, .1)) ** 4) / (1 + (f / high) ** 4)
    out = np.fft.irfft(spec, len(noise))
    return out / (np.abs(out).max() + 1e-9)


def sweep(n, points, width=1.2, seed=0):
    """Noise whose pitch follows (share, hertz): wind, whooshes and engines. Works in short overlapping windows."""
    r = np.random.default_rng(seed)
    size, hop = 2048, 512
    out = np.zeros(n + size)
    window = np.hanning(size)
    f = np.fft.rfftfreq(size, 1 / SR)
    x, y = zip(*points)
    for at in range(0, n, hop):
        centre = np.exp(np.interp(at / n, x, np.log(y)))
        shape = np.exp(-(np.log2(np.maximum(f, 1) / centre) / width) ** 2)
        phase = np.exp(1j * r.uniform(0, TAU, len(f)))
        out[at:at + size] += np.fft.irfft(shape * phase / np.sqrt((shape ** 2).sum() + 1e-9), size) * window
    out = out[:n]
    return out / (np.abs(out).max() + 1e-9)


class Stage:
    """A stereo track with a dry and a wet bus. The hall is added once at the end."""

    def __init__(self):
        n = int((END + 6) * SR)
        self.dry = np.zeros((2, n))
        self.wet = np.zeros((2, n))

    def put(self, at, sound, gain=1., pan=0., hall=.35):
        """[pan] from -1 left to 1 right, a number or one value per sample."""
        i = int(round(at * SR))
        if i < 0:
            sound, i = sound[..., -i:], 0
        n = min(sound.shape[-1], self.dry.shape[1] - i)
        sound = sound[..., :n]
        if sound.ndim == 1:
            p = (np.asarray(pan)[:n] if np.ndim(pan) else pan)
            angle = (np.clip(p, -1, 1) + 1) * np.pi / 4
            sound = np.stack([sound * np.cos(angle), sound * np.sin(angle)])
        self.dry[:, i:i + n] += gain * (1 - .5 * hall) * sound
        self.wet[:, i:i + n] += gain * hall * sound

    def master(self, seconds=3.4, size=1.):
        n = int(seconds * SR)
        t = np.arange(n) / SR
        out = self.dry.copy()
        total = out.shape[1] + n
        for c in range(2):
            # A hall: silence, a few walls, then a dense tail in which the treble dies first.
            r = np.random.default_rng(40 + c)
            low = band(r.standard_normal(n), 220, 1800) * np.exp(-t * 2.0)
            high = band(r.standard_normal(n), 1800, 7500) * np.exp(-t * 4.2)
            tail = (low + .55 * high) * np.clip((t - .018) / .05, 0, 1)
            for k, wall in enumerate((.023, .037, .051, .073)):
                tail[int((wall + .004 * c) * SR)] += .8 - .15 * k
            tail /= np.sqrt((tail ** 2).sum())
            wet = np.fft.irfft(np.fft.rfft(self.wet[c], total) * np.fft.rfft(tail, total), total)
            out[c] += size * wet[:out.shape[1]]
        return out


# ---- instruments ----
def ensemble(key, seconds, attack=.5, release=.7, bright=.5, players=5, seed=0, swell=None, tremolo=0.):
    """Bowed strings: several players, each a little off, in stereo. [bright] opens the upper partials."""
    n = int((seconds + release) * SR)
    t = np.arange(n) / SR
    r = np.random.default_rng(int(key * 100 + seed))
    env = np.clip(t / attack, 0, 1) ** 1.4 * np.clip((seconds + release - t) / release, 0, 1) ** 1.5
    if swell:
        env *= ramp(n, *swell)
    if tremolo:
        env *= .55 + .45 * np.abs(np.sin(np.pi * tremolo * t + .3 * np.sin(5 * t)))
    f = hz(key)
    out = np.zeros((2, n))
    for p in range(players):
        vib = .0032 * np.sin(TAU * (5.1 + .5 * r.random()) * t + r.uniform(0, TAU)) * np.clip((t - .25) / .6, 0, 1)
        drift = r.normal(0, .0022) + .0006 * np.sin(TAU * r.uniform(.2, .5) * t)
        phase = TAU * np.cumsum(f * (1 + vib + drift)) / SR + r.uniform(0, TAU)
        s = np.zeros(n)
        for h in range(1, 15):
            if f * h > 11000:
                break
            # Louder means brighter, as on the string itself.
            level = h ** -1.05 * np.exp(-f * h / (900 + 5200 * bright)) * (.4 + .6 * env ** (.25 * (h - 1) ** .7))
            s += level * np.sin(h * phase + h * h * .37 * p)
        angle = (p / max(1, players - 1)) * np.pi / 2 * .8 + .1 * np.pi / 2
        out += np.stack([s * np.cos(angle), s * np.sin(angle)])
    return out * env / players


def choir(key, seconds, attack=.6, release=1., seed=0, swell=None):
    """Voices on an open "ah": the partials that lie near its formants stand out."""
    n = int((seconds + release) * SR)
    t = np.arange(n) / SR
    r = np.random.default_rng(int(key * 77 + seed))
    env = np.clip(t / attack, 0, 1) ** 1.6 * np.clip((seconds + release - t) / release, 0, 1) ** 1.6
    if swell:
        env *= ramp(n, *swell)
    f = hz(key)
    formants = ((690, 130, 1.), (1140, 170, .62), (2700, 260, .20), (3300, 320, .10))
    out = np.zeros((2, n))
    for p in range(6):
        vib = .0052 * np.sin(TAU * r.uniform(4.6, 5.6) * t + r.uniform(0, TAU)) * np.clip((t - .2) / .7, 0, 1)
        phase = TAU * np.cumsum(f * (1 + vib + r.normal(0, .0032))) / SR + r.uniform(0, TAU)
        s = np.zeros(n)
        for h in range(1, 24):
            g = f * h
            if g > 5000:
                break
            weight = h ** -.75 * (.10 + sum(a * np.exp(-((g - c) / (1.6 * w)) ** 2) for c, w, a in formants))
            s += weight * np.sin(h * phase + r.uniform(0, TAU))
        angle = r.uniform(.12, .88) * np.pi / 2
        out += np.stack([s * np.cos(angle), s * np.sin(angle)])
    return out * env / 3.2


def horn(key, seconds, attack=.09, release=.35, power=.7, seed=0):
    """Brass: the tone opens with the breath."""
    n = int((seconds + release) * SR)
    t = np.arange(n) / SR
    env = np.clip(t / attack, 0, 1) * (.82 + .18 * np.exp(-3 * t)) * np.clip((seconds + release - t) / release, 0, 1) ** 1.4
    f = hz(key)
    out = np.zeros((2, n))
    r = np.random.default_rng(int(key * 31 + seed))
    for p in range(3):
        vib = .0022 * np.sin(TAU * 4.9 * t + p) * np.clip((t - .4) / .5, 0, 1) - .010 * np.exp(-t * 28)
        phase = TAU * np.cumsum(f * (1 + vib + r.normal(0, .0016))) / SR + p
        s = np.zeros(n)
        for h in range(1, 15):
            if f * h > 9000:
                break
            peak = np.exp(-((f * h - 480) / 700) ** 2) + .55 * np.exp(-f * h / 1500)
            s += peak * env ** (1 + .45 * (h - 1) * (1.35 - power)) * np.sin(h * phase)
        angle = (.35 + .15 * p) * np.pi / 2
        out += np.stack([s * np.cos(angle), s * np.sin(angle)])
    return out / 5


def piano(key, seconds=3.5, touch=.6):
    n = int(seconds * SR)
    t = np.arange(n) / SR
    f = hz(key)
    s = np.zeros(n)
    for h in range(1, 13):
        g = f * h * np.sqrt(1 + .0004 * h * h)
        if g > 10000:
            break
        decay = (.55 + .012 * key / 10) * (1 + .42 * h) * (f / 330) ** .45
        for d in (-.0004, .0005):
            s += h ** -(1.9 - .7 * touch) * np.sin(TAU * g * (1 + d) * t) * (.75 * np.exp(-decay * t * 1.6) + .25 * np.exp(-decay * t * .45))
    s += .10 * touch * band(np.random.default_rng(key).standard_normal(n), 150, 1400) * np.exp(-t * 70)
    return s * np.clip(t / .003, 0, 1) * np.clip((seconds - t) / .4, 0, 1) / 2.4


def bell(key, seconds=2.6, hard=.5):
    """Celesta and glass."""
    n = int(seconds * SR)
    t = np.arange(n) / SR
    f = hz(key)
    s = np.sin(TAU * f * t + hard * np.exp(-6 * t) * np.sin(TAU * f * 3.01 * t)) * np.exp(-2.1 * t)
    s += .28 * np.sin(TAU * f * 2.76 * t) * np.exp(-6 * t) + .12 * np.sin(TAU * f * 5.4 * t) * np.exp(-12 * t)
    return s * np.clip(t / .002, 0, 1) * np.clip((seconds - t) / .2, 0, 1) * .6


def harp(key, seconds=2.2):
    n = int(seconds * SR)
    t = np.arange(n) / SR
    f = hz(key)
    s = sum(h ** -1.5 * np.abs(np.sin(h * 1.1)) * np.sin(TAU * f * h * t) * np.exp(-(1.5 + .9 * h) * t) for h in range(1, 10) if f * h < 11000)
    return s * np.clip(t / .003, 0, 1) * np.clip((seconds - t) / .2, 0, 1) * .8


def drum(f=62, seconds=1.8, slap=.5, seed=0, bend=1.9, ring=2.6):
    """From a kettledrum to a taiko: a skin that starts higher than it rests, and the stick on it."""
    n = int(seconds * SR)
    t = np.arange(n) / SR
    phase = TAU * np.cumsum(f * (1 + (bend - 1) * np.exp(-t * 26))) / SR
    s = np.sin(phase) * np.exp(-ring * t) + .42 * np.sin(1.504 * phase) * np.exp(-ring * 1.8 * t) + .22 * np.sin(2.3 * phase) * np.exp(-ring * 3 * t)
    noise = np.random.default_rng(seed + 11).standard_normal(n)
    s += slap * band(noise, 180, 2600) * np.exp(-t * 42) + .30 * slap * band(noise, 70, 420) * np.exp(-t * 13)
    return np.tanh(1.5 * s) * np.clip(t / .0015, 0, 1) * np.clip((seconds - t) / .3, 0, 1)


def boom(seconds=4.5, f=41, seed=3):
    """The deep hit under everything large."""
    n = int(seconds * SR)
    t = np.arange(n) / SR
    phase = TAU * np.cumsum(f * (1 + 1.6 * np.exp(-t * 9))) / SR
    s = np.sin(phase) * np.exp(-1.6 * t) + .45 * np.sin(2 * phase + .4) * np.exp(-2.4 * t) + .30 * np.sin(3.98 * phase) * np.exp(-3.4 * t)
    r = np.random.default_rng(seed)
    s += .75 * band(r.standard_normal(n), 35, 300) * np.exp(-2.6 * t) + .60 * band(r.standard_normal(n), 300, 5000) * np.exp(-7 * t)
    return np.tanh(1.8 * s) * np.clip(t / .002, 0, 1) * np.clip((seconds - t) / .8, 0, 1)


def cymbal(seconds=3., rise=0., seed=5):
    """Struck, or with [rise] swelling up to its end."""
    n = int((seconds + rise) * SR)
    t = np.arange(n) / SR
    r = np.random.default_rng(seed)
    s = np.stack([band(r.standard_normal(n), 3200, 12000) + .5 * band(r.standard_normal(n), 900, 3500) for _ in range(2)])
    env = np.where(t < rise, (t / max(rise, 1e-3)) ** 3.2, np.exp(-1.7 * (t - rise))) if rise else np.exp(-1.7 * t) * np.clip(t / .003, 0, 1)
    return s * env * np.clip((seconds + rise - t) / .5, 0, 1) * .22


def drip(f, seconds=.32, up=1.9):
    """A drop that falls into water: the pitch jumps up as the bubble closes."""
    n = int(seconds * SR)
    t = np.arange(n) / SR
    phase = TAU * np.cumsum(f * (1 + (up - 1) * np.clip(t / .11, 0, 1) ** 1.6)) / SR
    return np.sin(phase) * np.exp(-15 * t) * np.clip(t / .003, 0, 1)


# ---- the score ----
D1, A1, D2, Fs2, G2, A2, Bb2, B2, C3, Cs3, D3 = 26, 33, 38, 42, 43, 45, 46, 47, 48, 49, 50


def score():
    m = Stage()

    def strings(at, keys, seconds, gain, **how):
        for i, k in enumerate(keys):
            m.put(at, ensemble(k, seconds, seed=i, **how), gain, hall=.55)

    def voices(at, keys, seconds, gain, **how):
        for i, k in enumerate(keys):
            m.put(at, choir(k, seconds, seed=i, **how), gain, hall=.75)

    def horns(at, keys, seconds, gain, **how):
        for i, k in enumerate(keys):
            m.put(at, horn(k, seconds, seed=i, **how), gain, hall=.55)

    def tune(notes, player, gain, **how):
        for at, key, seconds in notes:
            player(at, key if isinstance(key, tuple) else (key,), seconds, gain, **how)

    def runs(at, keys, step, gain, tone=harp, spread=.5):
        for i, k in enumerate(keys):
            m.put(at + i * step, tone(k), gain * (.8 + .2 * (i % 2 == 0)), pan=spread * np.sin(i * 1.3), hall=.5)

    def taiko(at, gain, f=58, **how):
        m.put(at, drum(f, seed=int(at * 100) % 97, **how), gain, pan=.18 * np.sin(at * 7), hall=.4)

    def roll(at, seconds, start, end, f=66):
        n = int(seconds / .0834)
        for i in range(n):
            q = i / n
            m.put(at + i * .0834, drum(f, .7, slap=.32, seed=i, ring=5), start + (end - start) * q ** 1.7, pan=.25 * (-1) ** i * .6, hall=.4)

    # 1 Out of the dark. One held note, then everything at once.
    strings(0, (D2, A2), 1.6, .13, attack=1.2, release=.5, bright=.2)
    m.put(BURST - 1.4, cymbal(2.6, rise=1.4), .30, hall=.5)
    m.put(BURST, boom(4, 37), .52, hall=.35)
    taiko(BURST, .42, slap=.8)
    strings(BURST, (D2, D3, 57, 62, 66), 2.9, .125, attack=.10, release=.9, bright=.65)
    strings(BURST, (76, 81), 2.9, .060, attack=.7, release=1.2, bright=.7)
    voices(BURST, (62, 66, 69, 74), 2.9, .085, attack=.35, release=1.2)
    runs(BURST + .1, (62, 66, 69, 74, 78, 81, 86, 90, 93), .11, .11)
    for at, bass, chord, top in ((4.5, Bb2, (53, 58, 62, 65), 1.5), (6, C3, (55, 60, 64, 67), 1.5), (7.5, A2, (57, 62, 64, 69), 1.5)):
        strings(at, (bass - 12, bass) + chord, top, .115, attack=.22, release=.6, bright=.55)
        voices(at, chord[1:], top, .055, attack=.3, release=.7)
        taiko(at, .26)
        runs(at, [k + 12 for k in chord] + [k + 24 for k in chord], .1875 / 2 * 2, .065)
    tune([(3, 69, .70), (3.75, 74, .72), (4.5, 77, 1.05), (5.625, 76, .34), (6, 79, .72), (6.75, 76, .70), (7.5, 74, .70), (8.25, 76, .72)],
         horns, .30, power=.75)
    roll(7.5, 1.5, .05, .30)
    m.put(HEART - 1.6, cymbal(2.4, rise=1.6, seed=6), .34, hall=.5)

    # 2 The sun at work. A chord with every beat of its heart.
    chords = [(38, (62, 66, 69)), (37, (61, 64, 69)), (35, (59, 62, 66)), (31, (59, 62, 67)), (30, (62, 66, 69)), (31, (59, 64, 67))]
    m.put(HEART, boom(3.5, 37, seed=4), .34, hall=.3)
    for i, (bass, chord) in enumerate(chords):
        at = HEART + 1.5 * i
        strings(at, (bass, bass + 12) + chord, 1.42, .108, attack=.12, release=.5, bright=.55)
        voices(at, [k + (12 if k < 64 else 0) for k in chord], 1.42, .060, attack=.22, release=.7)
        m.put(at, drum(hz(bass + 12), 1.5, slap=.3), .30, hall=.4)
        m.put(at + .26, drum(hz(bass + 12), 1.2, slap=.2), .17, hall=.4)
        full = [k + 12 for k in chord] + [chord[0] + 24]
        runs(at, [full[j] for j in (0, 1, 2, 3, 2, 1, 2, 1)], .1875, .075)
    air = [(0, 78, 1.08), (1.125, 79, .36), (1.5, 76, 1.45), (3, 74, .72), (3.75, 78, .72), (4.5, 83, 1.08), (5.625, 81, .36), (6, 81, 1.45), (7.5, 79, .72), (8.25, 78, .72)]
    tune([(HEART + a, (k, k - 12), s) for a, k, s in air], strings, .135, attack=.07, release=.35, bright=.85, players=7)
    tune([(HEART + a, k - 12, s) for a, k, s in air], horns, .15, power=.6)

    # 3 It stops. The bass slides down by half steps, the tick of the works comes later and later.
    for at, keys, s in ((0, (43, 55, 58, 62, 70), 1.4), (1.5, (42, 54, 57, 60, 69), 1.1), (2.75, (41, 53, 56, 62, 68), .55), (3.375, (40, 52, 56, 58, 67), .6)):
        strings(GREY + at, keys, s, .115, attack=.08, release=.25, bright=.45 + .1 * at, tremolo=9 + 1.5 * at, swell=((0, .6), (.8, 1), (1, .5)))
    horns(GREY + 2.75, (41, 48), 1.15, .20, attack=.7, power=1)
    roll(GREY + 2.5, 1.5, .04, .40, 52)
    m.put(WAVE - 1.5, cymbal(.25, rise=1.5, seed=7), .40, hall=.4)
    m.put(WAVE, boom(6, 33, seed=8), .85, hall=.5)
    taiko(WAVE, .60, 46, slap=1., ring=1.5)
    horns(WAVE, (26, 33, 38, 39), 1.5, .34, attack=.02, release=1.4, power=1)
    strings(WAVE, (26, 38, 39, 50), 1.6, .15, attack=.02, release=2.2, bright=.7)
    # What is left: a thin tone very high up and a cello that finds no end.
    strings(WAVE + 1.4, (93,), 4.2, .020, attack=1.6, release=1.6, bright=.3, players=3)
    tune([(WAVE + 2, 50, 1.4), (WAVE + 3.5, 48, 1.0), (WAVE + 4.6, 46, 1.6)], strings, .125, attack=.35, release=.9, bright=.35, players=2)

    # 4 The question: three notes that rise and stay open.
    strings(ASK, (50, 57), 4.4, .030, attack=1.8, release=.8, bright=.2)
    for at, key, touch in ((.75, 62, .3), (1.5, 69, .55), (2.25, 74, .55), (3, 76, .65)):
        m.put(ASK + at, piano(key, 4, touch), .17, pan=-.08, hall=.6)
    runs(ASK + 3.1, (74, 76, 81, 83, 86, 88, 93, 95), .17, .050, bell, .8)
    strings(ASK + 3.6, (57, 62, 64, 69, 76), 1.9, .085, attack=1.8, release=.12, bright=.7, tremolo=11)
    m.put(HIT - 1.7, cymbal(.12, rise=1.6, seed=9), .30, hall=.4)
    # The drop meets the ground.
    m.put(HIT, boom(4.5, 37, seed=10), .62, hall=.4)
    taiko(HIT, .50, slap=.9)
    m.put(HIT, cymbal(3.4, seed=12), .26, hall=.5)
    strings(HIT, (38, 50, 57, 62, 66, 74), 2.1, .120, attack=.04, release=.9, bright=.7)
    voices(HIT, (62, 66, 69, 74, 78), 2.1, .095, attack=.10, release=1.1)
    strings(HIT + 2.25, (43, 50, 59, 62, 67), 2.2, .085, attack=.4, release=.7, bright=.45)
    voices(HIT + 2.25, (62, 67, 71), 2.1, .055, attack=.4, release=.8)
    runs(HIT + .05, (74, 78, 81, 86, 90, 93, 98), .08, .080, bell, .8)
    # Now the question gets the note it was missing.
    for at, key in ((.375, 69), (.75, 74), (1.125, 76), (1.5, 78), (2.625, 79), (3, 78), (3.375, 74), (3.75, 76)):
        m.put(HIT + at, piano(key, 3.4, .6), .16, pan=-.08, hall=.55)
        m.put(HIT + at, bell(key + 12), .055, pan=.2, hall=.6)

    # 5 One after the other. A pulse sets in, every landing is the next step of the scale.
    for i in range(24):
        at = CREW + i * .375
        root = 38 if i < 8 else 35 if i < 12 else 31 if i < 16 else 33
        grow = .5 + .5 * i / 23
        for k in ((root, root + 12, root + 19) if i % 2 == 0 else (root + 12, root + 24)):
            m.put(at, ensemble(k, .10, attack=.012, release=.16, bright=.8, players=4, seed=i), .20 * grow, hall=.35)
        if i >= 4:
            m.put(at, drum(84 if i % 2 else 66, .6, slap=.5, seed=i, ring=6), .10 * grow, pan=.3 * (-1) ** i, hall=.35)
    steps = (62, 66, 69, 71, 74, 76, 78)
    under = ((62, 66, 69), (62, 66, 69), (59, 62, 66), (59, 62, 66), (59, 62, 67), (59, 62, 67), (57, 61, 64))
    for i, k in enumerate(steps):
        at = CREW + 1.5 + .75 * i
        m.put(at, bell(k + 12, 2.2, .8), .13, pan=(i - 3) / 5, hall=.5)
        m.put(at, piano(k, 2, .8), .12, pan=(i - 3) / 6, hall=.4)
        horns(at, (k,), .55, .12 + .018 * i, power=.6 + .04 * i)
        taiko(at, .22 + .03 * i)
        strings(at, under[i], .72, .035 + .009 * i, attack=.10, release=.3, bright=.5)
    strings(CREW + 6.75, (33, 45, 57, 62, 64, 69), .72, .10, attack=.05, release=.2, bright=.7)
    strings(CREW + 7.5, (33, 45, 57, 61, 64, 69, 76), 1.45, .115, attack=.06, release=.25, bright=.8, swell=((0, .7), (1, 1)))
    voices(CREW + 7.5, (69, 73, 76), 1.45, .080, attack=.15, release=.3)
    horns(CREW + 7.5, (57, 64, 69), 1.4, .19, power=.8)
    taiko(CREW + 7.5, .45)

    # 6 Ignition, and off.
    strings(LAUNCH, (33, 45, 57, 61, 64), 1.42, .10, attack=.05, release=.1, bright=.7, tremolo=10.7, swell=((0, .45), (1, 1)))
    roll(LAUNCH, 1.5, .10, .48, 58)
    tune([(LAUNCH + .75, (57, 64), .30), (LAUNCH + 1.125, (57, 64), .30)], horns, .22, power=.9)
    m.put(LIFT - 1.4, cymbal(2.6, rise=1.4, seed=13), .42, hall=.5)
    m.put(LIFT, boom(4, 35, seed=14), .60, hall=.35)

    def tutti(at, bass, chord, s, power=1.):
        strings(at, (bass, bass + 12) + chord, s, .118 * power, attack=.05, release=.4, bright=.8)
        voices(at, [k + 12 if k < 62 else k for k in chord], s, .088 * power, attack=.10, release=.6)
        horns(at, (bass + 12, chord[0], chord[1]), s, .13 * power, power=.85)
    beats = [(LIFT, 34, (58, 62, 65), 1.45), (LIFT + 1.5, 36, (60, 64, 67), 1.45), (LIFT + 3, 31, (59, 62, 67), .72), (LIFT + 3.75, 33, (57, 61, 64), .72)]
    for at, bass, chord, s in beats:
        tutti(at, bass, chord, s)
    for i in range(12):
        # The drums ride along: heavy on the beat, light between.
        taiko(LIFT + i * .375, .44 if i % 4 == 0 else .26 if i % 2 == 0 else .15, 56 if i % 4 == 0 else 74, slap=.8)
        for j in (0, 1):
            k = beats[min(3, i // 4 if i < 8 else 2 + (i - 8) // 2)][2][(i * 2 + j) % 3] + 12
            m.put(LIFT + i * .375 + j * .1875, ensemble(k, .08, attack=.01, release=.12, bright=.9, players=4, seed=i), .14, hall=.35)
    hero = [(0, 74, .72), (.75, 77, .72), (1.5, 79, .72), (2.25, 76, .72), (3, 79, .36), (3.375, 81, .36), (3.75, 83, .36), (4.125, 85, .36)]
    tune([(LIFT + a, (k, k - 12), s) for a, k, s in hero], strings, .150, attack=.04, release=.25, bright=.95, players=7)
    tune([(LIFT + a, k - 12, s) for a, k, s in hero], horns, .27, power=.95)
    roll(TITLE - .75, .75, .15, .50, 58)
    m.put(TITLE - 1, cymbal(3.6, rise=1., seed=15), .50, hall=.5)
    # The name.
    m.put(TITLE, boom(5.5, 37, seed=16), .80, hall=.4)
    taiko(TITLE, .60, 50, slap=1., ring=1.8)
    tutti(TITLE, 26, (62, 66, 69), 2.9, 1.1)
    strings(TITLE, (38, 74, 78, 81, 86), 2.9, .105, attack=.04, release=.8, bright=.95, players=7)
    tune([(TITLE, (86, 74), 1.45), (TITLE + 1.5, (85, 73), .36), (TITLE + 1.875, (81, 69), .36), (TITLE + 2.25, (78, 66), .72)], horns, .15, power=.8)
    runs(TITLE + .08, (74, 78, 81, 86, 90, 93, 98, 102), .07, .085, bell, .9)
    tutti(TITLE + 3, 34, (58, 62, 65), 1.45, .80)
    tutti(TITLE + 4.5, 36, (60, 64, 67), 1.45, .80)
    tune([(TITLE + 3, (77, 65), 1.08), (TITLE + 4.125, (74, 62), .36), (TITLE + 4.5, (76, 64), .72), (TITLE + 5.25, (79, 67), .72)], strings, .150, attack=.06, release=.3, bright=.8, players=7)
    for at in (3, 3.75, 4.5, 5.25):
        taiko(TITLE + at, .30)
    m.put(TITLE + 5, cymbal(3, rise=1., seed=17), .30, hall=.5)
    m.put(TITLE + 6, boom(5, 37, seed=18), .42, hall=.4)
    tutti(TITLE + 6, 26, (62, 66, 69), 2.6, .72)
    strings(TITLE + 6, (78, 81), 3, .085, attack=.05, release=1.6, bright=.7)
    # It grows quiet while somebody makes up their mind.
    for at, keys in ((9, (43, 50, 59, 62, 66)), (12, (38, 50, 57, 62, 66)), (15, (43, 50, 59, 64, 67)), (18, (38, 50, 57, 62, 66))):
        strings(TITLE + at, keys, 3, .058 * (1 - .022 * (at - 9)), attack=.8, release=1.4, bright=.32)
    for at, key in ((9, 69), (9.75, 74), (10.5, 76), (11.25, 78), (12.75, 81), (13.5, 78), (15, 69), (15.75, 74), (16.5, 76), (17.25, 78), (18.75, 74)):
        m.put(TITLE + at, piano(key, 4, .4), .13, pan=-.08, hall=.6)
        m.put(TITLE + at, bell(key + 12, 3, .3), .030, pan=.25, hall=.7)
    return m.master()


# ---- the effects ----
def effects():
    e = Stage()

    def whoosh(at, seconds, points, gain, pan=(0, 0), width=1., peak=.5, seed=0, hall=.3):
        n = int(seconds * SR)
        s = sweep(n, points, width, seed) * ramp(n, (0, 0), (peak * .6, .35), (peak, 1), (peak + (1 - peak) * .4, .4), (1, 0)) ** 1.3
        e.put(at, s, 1.7 * gain, np.linspace(pan[0], pan[1], n), hall)

    def glitter(at, seconds, count, gain, low=84, high=108, seed=0, fall=False):
        r = np.random.default_rng(seed + 300)
        scale = [k for k in range(low, high) if k % 12 in (2, 4, 6, 9, 11)]
        for i in range(count):
            q = i / count
            key = scale[int(np.clip(((1 - q) if fall else q) * len(scale) + r.normal(0, 2.5), 0, len(scale) - 1))]
            e.put(at + seconds * q + r.uniform(0, .05), bell(key, .9, .2), gain * r.uniform(.35, 1) * (1 - .5 * q), r.uniform(-.9, .9), .55)

    def rumble(at, seconds, points, gain, seed=0, crackle=.4, pan=0.):
        n = int(seconds * SR)
        r = np.random.default_rng(seed + 60)
        low = band(r.standard_normal(n), 28, 130) + .55 * band(r.standard_normal(n), 130, 700)
        spit = band(r.standard_normal(n) * (r.random(n) > .996) * 6, 300, 4200)
        shake = .75 + .25 * band(r.standard_normal(n), .5, 14)
        e.put(at, (low * shake + crackle * spit) * ramp(n, *points), gain, pan, .22)

    # 1
    n = int(1.5 * SR)
    t = np.arange(n) / SR
    e.put(0, np.sin(TAU * 1480 * t + 2 * np.sin(TAU * 5 * t)) * (t / 1.5) ** 2, .030, 0, .8)
    for at in (.15, .85):
        e.put(at, drum(44, .8, slap=.05, ring=6), .32)
    whoosh(.35, 1.2, ((0, 180), (1, 5200)), .30, peak=.96, width=.8, seed=1)
    e.put(BURST, boom(4, 40, seed=21), .62, hall=.3)
    whoosh(BURST, 3.2, ((0, 5200), (.25, 1100), (1, 160)), .52, (-.3, .3), 1.5, .05, 2)
    glitter(BURST + .15, 2.6, 46, .040, seed=1, fall=True)
    # Worlds go by on both sides.
    for i, (at, side) in enumerate(((3.1, 1), (3.9, -1), (4.6, 1), (5.2, -1))):
        whoosh(at, 1.5, ((0, 240), (.5, 760), (1, 190)), .17, (.2 * side, .95 * side), .7, .5, 5 + i)
    whoosh(HEART - 2, 2.35, ((0, 150), (.85, 3600), (1, 700)), .50, (0, 0), 1.1, .86, 11)
    e.put(HEART, boom(3, 46, seed=22), .30)

    # 2 A question goes in as a small breath and comes back as a drop. The same clock as in heart().
    n = int(8.8 * SR)
    t = np.arange(n) / SR
    hum = sum(np.sin(TAU * f * t + np.sin(TAU * .7 * t + f)) / (i + 1) for i, f in enumerate((73.4, 146.8, 220, 293.7)))
    e.put(HEART, hum * (.75 + .25 * np.sin(TAU * t / 1.5 - 1.2)) * ramp(n, (0, 0), (.1, 1), (.9, 1), (1, 0)), .036, 0, .5)
    for i in range(6):
        e.put(HEART + 1.5 * i + .02, drum(52, .8, slap=.10, ring=5), .34)
        e.put(HEART + 1.5 * i + .28, drum(47, .8, slap=.06, ring=6), .22)
    tones = (74, 76, 78, 81, 83, 86, 88, 90, 93)
    for i in range(9):
        for lap in range(-1, 6):
            into = 3.6 * (lap + .52 - i * .389)
            home = 3.6 * (lap + 1 - .02 - i * .389)
            side = np.sin(i * 2.4) * .7
            if 1.4 < into < 8.8:
                e.put(HEART + into, bell(tones[i] - 12, .7, .9), .050, side * .3, .45)
            if 1.8 < home < 8.9:
                e.put(HEART + home, drip(hz(tones[i])), .115, side, .45)

    # 3 The works runs down.
    for k, at in enumerate((.10, .55, 1.05, 1.65, 2.40, 3.35)):
        n = int(.12 * SR)
        t = np.arange(n) / SR
        tick = (np.sin(TAU * (2300 - 190 * k) * t) * np.exp(-90 * t) + .7 * np.sin(TAU * (640 - 40 * k) * t) * np.exp(-55 * t))
        e.put(GREY + at, tick, .20 + .03 * k, .2 * (-1) ** k, .5)
    for at, g in ((.02, .34), (.28, .22), (1.57, .36), (3.27, .42)):
        e.put(GREY + at, drum(46 - 2 * at, 1, slap=.08, ring=4), g)
    r = np.random.default_rng(77)
    for i in range(58):
        # Answers patter down, dull and without a tone.
        at = GREY + .3 + i * .062 + r.uniform(.7, 1.6)
        if at < WAVE + 1.5:
            n = int(.07 * SR)
            e.put(at, band(r.standard_normal(n), 700, 2400) * np.exp(-np.arange(n) / SR * 85), .045, r.uniform(-.9, .9), .3)
    whoosh(WAVE - 1.25, 1.3, ((0, 260), (.9, 2600), (1, 3000)), .58, (0, 0), 1.2, .97, 31)
    e.put(WAVE, boom(6.5, 31, seed=32), .95, hall=.45)
    whoosh(WAVE + .02, 3.6, ((0, 2600), (.2, 520), (1, 90)), .62, (0, 0), 1.6, .04, 33)
    for i in range(26):
        # The crust sets and cracks.
        at = WAVE + .25 + 2.8 * (i / 26) ** 1.5
        n = int(.05 * SR)
        e.put(at, band(r.standard_normal(n), 900, 5200) * np.exp(-np.arange(n) / SR * r.uniform(90, 220)), .16 * (1 - i / 34), r.uniform(-.5, .5), .4)
    for k, at in enumerate((.35, .55, .8, 1.05, 1.35, 1.6)):
        # The worlds go out from the nearest to the farthest.
        n = int(.9 * SR)
        t = np.arange(n) / SR
        e.put(WAVE + at, np.sin(TAU * np.cumsum(hz(74 - 3 * k) * np.exp(-1.1 * t)) / SR) * np.exp(-4.5 * t), .070, (-.7, .6, -.4, .7, -.2, .4)[k], .6)
    n = int((HIT - WAVE - 1.2) * SR)
    e.put(WAVE + 1.4, sweep(n, ((0, 210), (.2, 330), (.42, 240), (.63, 410), (.8, 260), (1, 300)), .55, 34)
          * ramp(n, (0, 0), (.2, 1), (.45, .5), (.65, .8), (.9, .5), (1, 0)), .085, .5 * np.sin(np.linspace(0, 9, n)), .5)

    # 4
    e.put(ASK + 1.5, bell(81, 2, .3), .10, 0, .7)
    e.put(ASK + 1.5, drip(420, .4, 2.4), .11, 0, .5)
    glitter(ASK + 3.0, 1.5, 22, .034, seed=4)
    n = int(2.4 * SR)
    t = np.arange(n) / SR
    glow = sum(np.sin(TAU * f * (1 + .02 * t) * t + i) for i, f in enumerate((587.3, 740, 880, 1174.7))) * (t / 2.4) ** 2.2 * (.8 + .2 * np.sin(TAU * (4 + 3 * t) * t))
    e.put(ASK + 3.1, glow, .030, 0, .6)
    whoosh(HIT - .62, .64, ((0, 3400), (1, 700)), .36, (0, 0), .5, .92, 41)
    e.put(HIT, boom(4, 44, seed=42), .72, hall=.35)
    whoosh(HIT, 2.8, ((0, 700), (.12, 4200), (1, 420)), .46, (0, 0), 1.6, .08, 43)
    for i in range(24):
        e.put(HIT + .10 + r.gamma(2., .27), drip(r.uniform(500, 1500), .28, r.uniform(1.5, 2.3)), .070 * r.uniform(.4, 1), r.uniform(-.8, .8), .4)
    glitter(HIT + .1, 2.4, 40, .034, seed=5)
    for k, at in enumerate((.55, 1.25)):
        e.put(HIT + at, drip(hz(86 + 4 * k), .16, 1.35), .085, 0, .3)

    # 5 Every hop: a small arc in the air, the splash, and somebody wakes up.
    cry = ((90, 1.35), (81, 1.2), (88, 1.3), (76, 1.18), (84, 1.3), (79, 1.25), (86, 1.4))
    for i in range(7):
        at = CREW + 1.5 + .75 * i
        side = (i - 3) / 3.6
        whoosh(at - .55, .6, ((0, 500), (.5, 1700), (1, 900)), .15, (side - .25, side), .5, .6, 50 + i)
        e.put(at, drum(78, .5, slap=.35, seed=i, ring=8), .26, side)
        for j in range(5):
            e.put(at + .02 + .035 * j, drip(r.uniform(600, 1300) * (1 + .06 * i), .22), .080 * (1 - .12 * j), side + r.uniform(-.2, .2), .35)
        key, bend = cry[i]
        for j in (0, 1):
            e.put(at + .24 + .12 * j, drip(hz(key + 3 * j), .15, bend), .070, side, .3)
    whoosh(CREW + 7.35, 1.6, ((0, 240), (.75, 3000), (1, 1500)), .30, (0, 0), 1., .8, 60)
    glitter(CREW + 7.5, 1.4, 26, .032, seed=6)

    # 6 Engines: ignition, thrust, and each rocket on its own way across the picture.
    rumble(LAUNCH, 7.5, ((0, .05), (.08, .42), (.19, .75), (.21, 1), (.36, .62), (.65, .2), (1, 0)), .62, 1, .55)
    for i in range(7):
        e.put(LAUNCH + .15 + .16 * i, boom(.9, 70, seed=70 + i), .15, (i - 3) / 3.4, .25)
    e.put(LIFT, boom(4, 38, seed=80), .62, hall=.3)
    for i in range(7):
        side = (i - 3) / 3
        whoosh(LIFT + .1875 * i, 3.1, ((0, 220), (.3, 950), (1, 330)), .19, (side, side * .35), .8, .28, 81 + i)
        land = LIFT + .1875 * i + 3
        e.put(land, bell(steps_of_landing[i], 1.8, .7), .105, side * .7, .6)
        e.put(land, drip(hz(steps_of_landing[i] - 12), .35), .10, side * .7, .4)
        whoosh(land, .8, ((0, 2800), (1, 500)), .10, (side * .7, side * .7), 1., .08, 90 + i)
    whoosh(TITLE - .9, .92, ((0, 300), (1, 4600)), .34, (0, 0), 1., .96, 97)
    e.put(TITLE, boom(5, 36, seed=98), .85, hall=.4)
    whoosh(TITLE, 2.6, ((0, 5200), (.3, 1500), (1, 240)), .36, (-.6, .6), 1.4, .05, 99)
    glitter(TITLE + .05, 3, 60, .036, seed=7)
    return e.master(2.6, .8)


steps_of_landing = (74, 78, 81, 83, 86, 88, 90)


def tone(sound, low, high, corner):
    """Shapes the whole mix in decibels: [low] below 130 Hz, [high] above [corner]. Nothing below what a phone or headphones play."""
    n = sound.shape[1]
    f = np.fft.rfftfreq(n, 1 / SR)
    shelf = 10 ** ((low / (1 + (f / 130) ** 2) + high / (1 + (corner / np.maximum(f, .1)) ** 2)) / 20)
    return np.fft.irfft(np.fft.rfft(sound) * shelf / np.sqrt(1 + (34 / np.maximum(f, .1)) ** 8), n)


def write(sound, path, loud, low, high, corner):
    n = sound.shape[1]
    t = np.arange(n) / SR
    sound = tone(sound, low, high, corner) * np.clip((END + 4 - t) / 6, 0, 1) ** 1.5
    # A gentle glue: loud passages are held back a little, quiet ones keep their distance.
    level = np.sqrt(np.convolve((sound ** 2).mean(axis=0), np.ones(8820) / 8820, 'same')) + 1e-6
    knee = np.quantile(level, .80)
    sound = sound * np.where(level > knee, (knee / level) ** .35, 1) * loud / knee
    # Rounded peaks instead of clipped ones, with room for the encoder.
    sound = .80 * np.tanh(sound / .80)
    pcm = (sound.T * 32767).astype('<i2')[:int((END + 4) * SR)]
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '2', '-i', 'pipe:0', '-c:a', 'aac', '-b:a', '144k', '-map_metadata', '-1',
                    '-fflags', '+bitexact', str(path)], input=pcm.tobytes(), check=True)


if __name__ == '__main__':
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    write(score(), out / 'story_music.m4a', .17, -4, 11, 1500)
    write(effects(), out / 'story_effects.m4a', .11, -7, 6, 2500)
