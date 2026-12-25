"""Offline soundtrack and tactile effects. No samples, soundfonts or network access.
Python writes a chart at a time to the JDK's source launcher and packages its PCM for Android.
"""
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
from array import array
import wave
import xml.etree.ElementTree as ET

from encounters import BATTLES
from effects import CUES, effects
from score import ORBIT, arrange

SR = 24000
MUSIC = {'orbit_music': ORBIT, **{f'rival_{i:02}': chart for i, chart in enumerate(BATTLES)}}


def render(folder, pieces, compress=True):
    folder.mkdir(exist_ok=True, parents=True)
    ogg = compress and shutil.which('ffmpeg')
    with tempfile.TemporaryDirectory() as work, subprocess.Popen(
            ['java', '-Xmx320m', str(Path(__file__).with_name('OrbitSynth.java')), str(Path(work) / 'track.pcm')],
            stdin=subprocess.PIPE, stdout=subprocess.PIPE, text=True, encoding='ascii') as synth:
        for name, seconds, loop, level, events in pieces:
            frames = round(seconds * SR)
            channels = 2 if loop else 1
            header = f'{SR} {frames} {int(loop)} {level} {len(events)}\n'
            notes = ''.join(' '.join(map(str, event)) + '\n' for event in events)
            synth.stdin.write(header + notes)
            synth.stdin.flush()
            if synth.stdout.readline().strip() != 'rendered':
                raise RuntimeError(f'Renderer failed on {name}')
            pcm = (Path(work) / 'track.pcm').read_bytes()
            if len(pcm) != frames * 2 * channels:
                raise RuntimeError(f'Incomplete audio for {name}')
            # A cheap level check on every build, including the uncompressed offline fallback.
            samples = array('h', pcm)
            if sys.byteorder != 'little':
                samples.byteswap()
            rms = (sum(x*x for x in samples[::37]) / len(samples[::37])) ** .5 / 32768
            if not ((.065 < rms < .20) if loop else (.002 < rms < .205)):
                raise ValueError(f'Abnormal RMS for {name}: {rms:.4f}')
            wav, vorbis = folder / (name + '.wav'), folder / (name + '.ogg')
            if loop and ogg:
                subprocess.run([ogg, '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR),
                                '-ac', '2', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '1.4',
                                '-metadata', 'title=' + MUSIC[name].title, str(vorbis)], input=pcm, check=True)
                wav.unlink(missing_ok=True)
            else:
                vorbis.unlink(missing_ok=True)
                with wave.open(str(wav), 'wb') as out:
                    out.setparams((channels, 2, SR, 0, 'NONE', 'PCM'))
                    out.writeframes(pcm)
        synth.stdin.close()
        if synth.wait():
            raise RuntimeError('Audio renderer failed')


def songs():
    for name, chart in MUSIC.items():
        yield name, chart.seconds, True, .105, arrange(chart)


def write_titles(values):
    """The preview and the encoded tracks read from the same score, orbit first."""
    root = ET.Element('resources')
    titles = ET.SubElement(root, 'string-array', name='orbit_tracks', translatable='false')
    for song in MUSIC.values():
        ET.SubElement(titles, 'item').text = f'{song.title} · {song.meter}/4 · {song.bpm} BPM'
    values.mkdir(exist_ok=True, parents=True)
    ET.ElementTree(root).write(values / 'score.xml', encoding='utf-8', xml_declaration=True)


if __name__ == '__main__':
    from itertools import chain
    render(Path(sys.argv[1]), chain(effects(), songs()))
    if len(sys.argv) > 2:
        write_titles(Path(sys.argv[2]))
