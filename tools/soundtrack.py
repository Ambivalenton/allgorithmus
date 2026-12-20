"""Allgorithmus · Sternenpost. Original score and synthesizer. No input samples, libraries or soundfonts."""
from array import array
from functools import lru_cache
from math import sin, tau, exp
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
        if instrument == 'cloud':
            signal = .48*sin(a) + .25*sin(a*1.003) + .22*sin(.998*a) + .05*sin(2*a)
            env = sin(tau * .5 * j / total)**1.4
        elif instrument == 'base':
            signal = sin(a) + .12*sin(2*a)
            env = min(1, t*9)*exp(-t*1.35)
        elif instrument == 'glass':
            signal = sin(a + .28*exp(-7*t)*sin(2*a)) + .14*sin(3*a)
            env = min(1,t*120)*exp(-4.2*t/duration)
        else:
            signal = sin(a + .67*(1-exp(-27*t))) + .16*sin(2*a)
            env = min(1,t*220)*exp(-3.85*t/duration)
        out.append(signal * env * min(1, (total-j)/280))
    return out

class Mix:
    def __init__(self, seconds):
        self.data = array('f',[0])*round(seconds*SR)

    def note(self, when, key, seconds, gain, instrument='bell'):
        k = round(when*SR)
        count = len(self.data)
        for i,v in enumerate(voice(key,seconds,instrument)):
            self.data[(k+i)%count] += gain*v

    def write(self, folder, name, peak):
        scale = peak * 32767 / max(map(abs,self.data))
        samples = array('h',(round(x*scale) for x in self.data))
        if sys.byteorder!='little':
            samples.byteswap()
        with wave.open(str(folder/(name+'.wav')),'wb') as w:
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
    track.write(folder,'orbit_music',.51)
    motifs = {
        'hit_a':([66,69,76],.085,.40,.54),
        'hit_b':([62,69,73,78],.072,.36,.53),
        'hit_c':([69,74,78],.096,.38,.54),
        'again':([64,62],.135,.24,.25),
        'touch':([81],.02,.083,.15),
        'purchase':([74,81,86],.06,.27,.39),
        'star_day':([62,66,73,69,81],.12,.52,.52),
        'launch':([50,57,62,69,73],.088,.51,.49),
        'spark':([88,93],.04,.17,.22)
    }
    for name,(keys,offset,release,volume) in motifs.items():
        effect=Mix(release+offset*len(keys))
        for i,key in enumerate(keys):
            effect.note(i*offset,key,release,1/(1+.08*i))
        effect.write(folder,name,volume)

if __name__=='__main__':
    compose(Path(sys.argv[1]))
    from encounters import battles
    battles(Path(sys.argv[1]), Mix)
