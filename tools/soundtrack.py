"""Allgorithmus · Sternenpost. Original score and synthesizer. No input samples, libraries or soundfonts."""
from array import array
from functools import lru_cache
from math import sin, tau, exp
import shutil
import subprocess
from pathlib import Path
import sys
import wave

SR = 22050

@lru_cache(maxsize=256)
def voice(key, duration, instrument):
    f = 440 * 2 ** ((key - 69) / 12)
    total = int(SR * duration)
    out = array("f")
    for j in range(total):
        t = j / SR
        a = tau * f * t
        if instrument in ('felt', 'pearl', 'harp'):
            # A soft hammer and a quieter, slightly stretched overtone. No hard attack on phone speakers.
            bright = instrument != 'felt'
            attack = .012 if bright else .021
            env = sin(min(1, t / attack) * tau / 4)**2 * exp(-4.3 * t / duration)
            signal = .83*sin(a) + .17*sin(1.002*a) + (.16 if bright else .07)*sin(2.004*a)*exp(-9*t)
            if instrument == 'harp':
                signal += .095*sin(3.008*a)*exp(-13*t)
            elif instrument == 'pearl':
                signal += .06*sin(4.024*a)*exp(-22*t)
        elif instrument == 'cloud':
            signal = .48*sin(a) + .25*sin(a*1.003) + .22*sin(.998*a) + .05*sin(2*a)
            env = sin(tau * .5 * j / total)**1.4
        elif instrument == 'base':
            signal = sin(a) + .12*sin(2*a)
            env = min(1, t*9)*exp(-t*1.35)
        elif instrument == 'glass':
            signal = sin(a + .28*exp(-7*t)*sin(2*a)) + .14*sin(3*a)
            env = min(1,t*120)*exp(-4.2*t/duration)
        else:
            raise ValueError(instrument)
        out.append(signal * env * min(1, (total-j)/280))
    return out

class Mix:
    def __init__(self, seconds):
        self.data = array('f',[0])*round(seconds*SR)

    def note(self, when, key, seconds, gain, instrument='pearl'):
        k = round(when*SR)
        count = len(self.data)
        for i,v in enumerate(voice(key,seconds,instrument)):
            self.data[(k+i)%count] += gain*v

    def write(self, folder, name, peak, music=False):
        # Longer pieces use Vorbis when available. A plain Python offline build can still emit Android-ready PCM.
        scale = peak * 32767 / max(map(abs,self.data))
        samples = array('h',(round(x*scale) for x in self.data))
        if sys.byteorder!='little':
            samples.byteswap()
        wav = folder / (name + '.wav')
        ogg = folder / (name + '.ogg')
        if music and shutil.which('ffmpeg'):
            subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR),
                            '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '5',
                            str(ogg)], input=samples.tobytes(), check=True)
            wav.unlink(missing_ok=True)
            return
        ogg.unlink(missing_ok=True)
        with wave.open(str(wav),'wb') as w:
            w.setparams((1,2,SR,len(samples),'NONE','PCM'))
            w.writeframes(samples.tobytes())

def compose(folder):
    folder.mkdir(exist_ok=True,parents=True)
    # 16 bars, 84 bpm. The sustained voices overlap the loop boundary.
    beat = 60/84
    track = Mix(64*beat)
    changes = [
        (38,54,57,61,64),(35,50,54,57,61),(31,50,54,57,59),(33,49,52,59,62),
        (35,50,54,57,61),(30,49,52,57,61),(31,47,50,57,62),(33,50,52,57,59)
    ]
    phrase = [
        [(0,69),(1.5,73),(2,76)],[(.5,71),(2.5,66)],[(1,69),(1.5,66),(3,62)],[(.5,64),(2,59)],
        [(0,61),(1,66),(2.5,69),(3,73)],[(.5,69),(2.5,64)],[(0,62),(2,66),(3.5,71)],[(1,69)],
        [(0,76),(1,73),(3,69)],[(0,66),(1.5,71),(2.5,73)],[(.5,74),(2,71),(3,66)],[(.5,64),(2.5,61)],
        [(0,62),(1.5,69),(3,66)],[(1,64),(1.5,61),(2.5,57)],[(0,59),(1,62),(2.5,66)],[(.5,64),(3,61)]
    ]
    for bar,melody in enumerate(phrase):
        bass,*notes=changes[bar%8]
        pos=bar*4*beat
        track.note(pos,bass,2.7,.21,'base')
        for i,key in enumerate(notes):
            track.note(pos-.6+i*.044,key,4.27,.074,'cloud')
        for offset,key in melody:
            tick=pos+offset*beat
            track.note(tick,key,1.9,.14,'glass')
            track.note(tick+.75*beat,key,1.35,.032,'glass')
        if 3<=bar<15:
            for i,n in enumerate([0,2,1,3]):
                track.note(pos+(.5+i)*beat,notes[n]+12,.92,.032,'glass')
    track.write(folder, 'orbit_music', .51, music=True)
    for name, (keys, beats, tail, peak, voice_name) in CUES.items():
        # Leave room for the delayed reflections so a one-shot never wraps around to its attack.
        effect = Mix(beats[-1] + tail + .12)
        for i, (key, when) in enumerate(zip(keys, beats, strict=True)):
            strength = 1 - .06*i
            effect.note(when, key, tail, strength, voice_name)
            effect.note(when + .064, key, tail, .105*strength, 'felt')
            if tail > .32:
                effect.note(when + .014, key-12, tail*.85, .29*strength, 'felt')
        effect.write(folder, name, peak)


# MIDI pitches, onsets in seconds, decay, peak and timbre. The finish quotes the first three notes of hit_a.
CUES = {
    'hit_a': ((62, 66, 69), (0, .092, .19), .55, .40, 'pearl'),
    'hit_b': ((66, 69, 74), (0, .108, .18), .52, .39, 'harp'),
    'hit_c': ((62, 69, 71, 74), (0, .085, .152, .26), .52, .39, 'pearl'),
    'hit_d': ((57, 64, 69), (0, .115, .212), .55, .40, 'harp'),
    'hit_e': ((66, 71, 69, 74), (0, .08, .152, .244), .50, .40, 'pearl'),
    'hit_f': ((59, 62, 66, 71), (0, .099, .17, .265), .53, .39, 'harp'),
    'again': ((66, 62), (0, .153), .47, .28, 'felt'),
    'again_b': ((64, 59), (0, .16), .51, .28, 'felt'),
    'again_c': ((69, 66, 62), (0, .11, .215), .42, .27, 'felt'),
    'again_d': ((62, 57), (0, .138), .48, .29, 'felt'),
    'again_e': ((66, 64, 59), (0, .10, .208), .46, .28, 'felt'),
    'solved': ((62, 66, 69, 76, 74, 81), (0, .092, .19, .36, .51, .54), .90, .47, 'pearl'),
    'touch': ((69,), (0,), .098, .115, 'felt'),
    'purchase': ((69, 73, 76), (0, .063, .154), .35, .29, 'harp'),
    'star_day': ((59, 66, 71, 74, 78), (0, .104, .224, .405, .442), .73, .43, 'pearl'),
    'launch': ((50, 57, 64, 66, 69), (0, .107, .195, .26, .355), .66, .35, 'harp'),
    'spark': ((76, 81), (0, .055), .19, .16, 'pearl'),
    'unfold': ((62, 69), (0, .095), .265, .17, 'pearl'),
    'fold': ((69, 62), (0, .077), .22, .14, 'felt'),
    'link': ((66, 71), (0, .059), .24, .225, 'harp'),
}

if __name__=='__main__':
    compose(Path(sys.argv[1]))
    from encounters import battles
    battles(Path(sys.argv[1]), Mix, SR)
