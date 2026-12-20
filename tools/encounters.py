"""Original 8-bar battle cues. The five boss guilds have different meters of accents,
chord progressions, percussion, and lead voices. Each member has a distinct motif."""
from math import sin, tau, exp
from functools import lru_cache
from array import array
from random import Random

# Scale intervals in natural minor. 7 denotes the next octave.
HOUSES = [
    ([0, 0, 5, 6, 0, 2, 5, 4], (0, 1.5, 2.5), 'horn', 120),
    ([0, 3, 5, 4, 0, 6, 3, 4], (0, .75, 2, 3.5), 'pulse', 138),
    ([0, 5, 2, 6, 3, 5, 6, 4], (0, 1, 2.5, 3), 'choir', 114),
    ([0, 6, 3, 5, 0, 3, 6, 4], (0, 1.5, 2, 3.25), 'saw', 148),
    ([0, 2, 6, 3, 5, 6, 0, 4], (0, 1.5, 2.75, 3.5), 'horn', 132),
    ([0, 1, 0, 5, 3, 1, 0, 4], (0, .5, 2, 2.5, 3.5), 'choir', 102)
]
THEMES = [
    [(0,0),(.75,2),(1,4),(2.5,7),(3.5,6)],
    [(0,7),(.5,6),(1,4),(1.5,3),(3,2)],
    [(0,0),(1.5,4),(2,5),(2.75,4),(3,2)],
    [(0,4),(.5,4),(.75,5),(1.5,7),(3,9)],
    [(.5,2),(1,0),(1.5,2),(2.5,4),(3,3),(3.5,2)],
    [(0,7),(1,4),(1.75,0),(2,2),(3.5,4)]
]
SR=22050

@lru_cache(maxsize=384)
def synth(key, length, voice):
    rng=Random(87)
    step=tau*440*2**((key-69)/12)/SR
    out=array('f')
    last=0
    for j in range(length):
        t=j/SR
        a=j*step
        env=min(1,t*75,(length-j)/650)*exp(-1.7*j/length)
        if voice=='drum':
            x=sin(a+21*(1-exp(-31*t)))+.24*sin(a*2)
            env=min(1,t*480)*exp(-11*t)*min(1,(length-j)/150)
        elif voice=='snare':
            noise=rng.uniform(-1,1)
            x=.32*sin(a)+.72*(noise-last*.6)
            last=noise
            env=min(1,t*750)*exp(-17*t)*min(1,(length-j)/200)
        elif voice=='horn':
            x=.61*sin(a)+.29*sin(2.003*a)+.20*sin(3*a)+.11*sin(4*a)
        elif voice=='pulse':
            x=sin(a+.9*sin(a*2)*exp(-7*t))
        elif voice=='choir':
            x=.4*sin(a)+.24*sin(a*.994)+.25*sin(a*1.006)+.16*sin(a*3.003)
            env*=min(1,t*10)
        elif voice=='saw':
            x=sin(a)+.38*sin(2*a)+.26*sin(3*a)+.14*sin(4*a)+.11*sin(5*a)
        else:
            x=.84*sin(a)+.24*sin(2*a)
        out.append(x*env)
    return out

def battles(folder, mix):
    for boss in range(31):
        house,member=divmod(boss,6)
        changes,kicks,lead,bpm=HOUSES[house]
        beat=60/(bpm+member*2)
        root=[38,33,36,35,40,37][member]-(2 if house==5 else 0)
        scale=[0,1 if house==5 else 2,3,5,7,8,10]
        def pitch(d):
            return root+12*(d//7)+scale[d%7]
        track=mix(32*beat)
        samples=track.data
        count=len(samples)
        def add(t,d,duration,gain,instrument):
            idx=round(t*beat*SR)%count
            for x in synth(pitch(d),round(duration*beat*SR),instrument):
                samples[idx]+=gain*x
                idx+=1
                if idx==count: idx=0
        for bar,chord in enumerate(changes):
            t=4*bar
            # Percussive low synth, bowed ostinato and staggered chord bed
            for hit in kicks:
                add(t+hit,-2,1.3,.51 if hit==0 else .34,'drum')
                add(t+hit,chord,.77,.31,'bass')
            for hit in ([1,3] if bar<7 else [1,2.5,3,3.5,3.75]):
                add(t+hit,10,.64,.19,'snare')
            for i,interval in enumerate([0,4,9]):
                add(t+.04*i,chord+interval+7,4.35,.115,'choir')
            for i in range(8):
                dy=[0,4,7,4,2,4,7,9][(i+member)%8]
                add(t+i*.5,chord+dy+7,.40,.115 if i%2 else .16,'saw')
            melody=THEMES[member]
            for i,(offset,d) in enumerate(melody):
                degree=chord+14+(d if bar%2==0 else melody[-i-1][1])
                if bar==7 and i==len(melody)-1: degree=21
                length=(melody[i+1][0] if i+1<len(melody) else 4)-offset
                add(t+offset,degree,length+.09,.26,lead)
                add(t+offset+.75,degree,.53,.055,'pulse')
                if bar>=4: add(t+offset,degree-7,length+.18,.155,'horn')
        track.write(folder,'rival_%02d'%boss,.74)
