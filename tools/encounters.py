"""Original charts in the order of Modules.kt. One cell = an eighth. '-' sustains and '.' is silence.
Each melodic line may leave space at the end of its bar. The two drum bars alternate.
K = kick, S = brushed snare, R = wood rim, T = floor tom, k and r are ghost notes.
"""
from dataclasses import dataclass


@dataclass(frozen=True)
class Chart:
    name: str
    title: str
    bpm: int
    groove: str
    voices: str
    chords: str
    melody: str
    gesture: str
    swing: float = .04

    @property
    def meter(self):
        return len(self.groove.split()[0]) // 2

    @property
    def bars(self):
        if self.gesture == 'home':
            return 32
        return {3: 32, 4: 24, 5: 24, 6: 16, 7: 16}[self.meter]

    @property
    def seconds(self):
        return self.bars * self.meter * 60 / self.bpm


BATTLES = (
    Chart('Graf Skonto', 'Zwei Prozent Swing', 107, 'K.Rk..S. K.R..kSr', 'pizz reed tine',
          'Dm9 G13 Cmaj9 A7 Dm9 Em7 Fmaj7 A7',
          'F4 A4 . C5 - A4 | B4 - A4 G4 . D4 | E4 G4 B4 - . G4 E4 | C#4 - . E4 G4 |'
          '. D4 F4 A4 - C5 D5 | B4 G4 - . D5 | C5 - A4 G4 A4 - | . E4 G4 C#5 - A4', 'coins', .15),
    Chart('Wünschdirwas', 'Eine Sternschnuppe mehr', 94, 'K..R.k K.kR.T', 'celesta whistle harp',
          'Gmaj9 D6 Em9 Cmaj9 Am9 D13 Bm7 Dsus',
          'D5 - B4 A4 G4 | A4 - - F#4 A4 | B4 - G5 F#5 E5 | D5 - - . B4 |'
          'C5 E5 - . B4 A4 | F#4 - A4 B4 E5 | D5 - - B4 | . A4 D5 - E5', 'wish', .09),
    Chart('Docktor Wackelkontakt', 'Einmal neu einstecken', 122, 'K..kS..R K.R.S.k.', 'pulse mallet guitar',
          'Em9 Bm7 Cmaj9 D6 Em9 G6 Am7 B7',
          'E4 E4 . B4 - . G4 | F#4 . F#4 D4 - B3 | E4 - . G4 B4 . E5 | D5 . . A4 F#4 |'
          'B4 . E5 E5 - B4 | D5 B4 . G4 - A4 | C5 . A4 . E4 A4 C5 | B4 - . F#4 D#4 . B3', 'contact', .01),
    Chart('Lizenzkrake', 'Acht Arme tief', 112, 'K..T..K..R.k K..R.kK.T..r', 'mallet vox harp',
          'Cm9 Gm7 Abmaj7 Eb6 Fm9 Bb13 Abmaj7 G7',
          'G4 - C5 Eb5 - D5 C5 - - . G4 | Bb4 - - G4 D4 - . F4 G4 | Ab4 C5 - Eb5 - C5 . G4 - - | Bb4 - G4 F4 Eb4 - - |'
          'C4 F4 Ab4 C5 - - . Eb5 C5 - | D5 - Bb4 G4 F4 - . D4 F4 | G4 Ab4 C5 - Eb5 - - D5 C5 | B4 - - G4 . . D4 F4 G4 -', 'tentacles', .073),
    Chart('Sub-Netti', 'Geteilte Galaxie', 115, 'K.R.K.S.r. K.R.k.S.K.', 'harp pulse mallet',
          'F#m9 Amaj7 E6 Bm9 Dmaj9 A6 G#ø C#7',
          'F#4 A4 C#5 . E5 - C#5 . G#4 | A4 E5 - C#5 . A4 - | G#4 B4 . E5 C#5 B4 - G#4 | F#4 - D4 F#4 A4 - C#5 |'
          'D5 C#5 A4 . F#4 - A4 E5 | C#5 - B4 A4 . E4 - | B4 D5 . F#5 E5 D5 - B4 | G#4 - F4 G#4 . B4 C#5 -', 'packets', .015),
    Chart('Lord Latenz', 'Späte Antwort', 82, 'K...S..k K..rS.K.', 'velvet bell tine',
          'Bm9 Em9 A13 Dmaj9 Gmaj9 Em7 F#sus F#7',
          '. B4 - . . F#4 | . . G4 B4 - . E4 | . C#5 - B4 G4 | . . F#4 A4 - - |'
          'B4 - A4 G4 . . D4 | . . E4 G4 B4 | . C#5 - B4 . F#4 | . A#4 - . E4', 'latency', .13),
    Chart('Ticketoni', 'Dringend, dringender', 128, 'K.S.KkR. K.Sr.kST', 'reed pizz guitar',
          'Gm7 C9 Dm7 F6 Bbmaj9 A7 Dm9 D7',
          'D5 D5 . Bb4 G4 - F4 | E4 G4 . Bb4 C5 - | A4 D5 F5 - E5 D5 | C5 A4 - . G4 A4 |'
          'F4 Bb4 D5 . F5 - D5 | E5 C#5 . A4 G4 E4 | F4 - A4 C5 D5 . F5 | F#5 - D5 A4 C5', 'queue', .11),
    Chart('Doppelmoppel', 'Zwei im Spiegel', 102, 'K..RS.k. K.k.S..R', 'mallet celesta pizz',
          'Cmaj9 Em7 Dm9 G13 Am9 Em7 Fmaj9 Gsus',
          'E4 G4 B4 - | G4 B4 D5 - | F4 A4 E5 - | D5 B4 A4 G4 |'
          'E5 - C5 B4 | D5 - B4 G4 | A4 C5 G5 - | D5 C5 A4 -', 'twins', .08),
    Chart('Jochen Join', 'Gemeinsamer Schlüssel', 108, 'K..S.K.R K.R.k.S.', 'guitar whistle tine',
          'Am9 D9 Gmaj9 Cmaj9 F#m7 B7 Em9 E7',
          'A4 . E5 C5 - B4 | . F#4 A4 C5 D5 - | B4 - D5 G5 - F#5 | E5 . B4 C5 G4 |'
          'A4 C#5 - E5 . A4 | B4 D#5 - F#5 . D#5 | E5 B4 G4 . B4 E5 | . D5 B4 G#4 - E4', 'join', .096),
    Chart('Gräfin NULL', 'Die fehlende Eins', 88, '...R.k ..K..T', 'bell strings celesta',
          'Dm9 Bbmaj9 Fmaj9 C6 Gm9 Dm7 Em7b5 Asus',
          '. . A4 - F4 | . D5 - - | . . C5 A4 G4 | . . E4 - |'
          '. Bb4 D5 - A4 | . . F4 E4 D4 | . G4 - Bb4 | . . E5 - D5', 'null', 0),
    Chart('Komma Kalle', 'Satzzeichen-Samba', 118, 'K.rK.S.r K.R.kR.S', 'whistle guitar mallet',
          'Fmaj9 Gm7 Am7 D7 Gm9 C13 Am7 C9',
          'A4 . C5 D5 . C5 A4 | . G4 Bb4 D5 - G4 | C5 . E5 D5 C5 - | . A4 F#4 A4 C5 . A4 |'
          'Bb4 D5 . A5 G5 - F5 | E5 . D5 C5 Bb4 G4 | A4 C5 - . E5 C5 | D5 . G4 E4 G4 -', 'comma', .034),
    Chart('Schleifenheinz', 'Einmal um den Ring', 119, 'K..R.K..S.K.R. K..R.K.rS..kR.', 'pulse harp tine',
          'Em9 Cmaj9 Am7 D13 Gmaj9 Am9 Bm7 B7',
          'E4 B4 G4 E4 B4 G4 F#4 - . B4 G4 | E4 B4 G4 E4 B4 G4 E5 - D5 C5 - | A4 E5 C5 A4 E5 C5 G4 - . A4 B4 | A4 D5 F#4 A4 D5 F#4 E5 - - D5 |'
          'B4 G4 D5 B4 G4 D5 F#5 - E5 D5 B4 | C5 A4 E5 C5 A4 E5 G5 - . E5 C5 | B4 F#4 D5 B4 F#4 D5 A4 - G4 F#4 - | B4 F#4 D#5 B4 . D#5 F#5 - - . B4', 'ring', .025),
    Chart('Frau Freigabe', 'Siegel im Sternenstaub', 98, 'K..RS..R K.k.S.T.', 'harp brass pizz',
          'Cm7 Fm7 Bb9 Ebmaj9 Abmaj7 Dø Gsus G7',
          'G4 - Eb4 . C4 G4 | Ab4 - C5 . F4 Ab4 | Bb4 D5 - . F5 D5 | G4 - - Bb4 G4 |'
          'C5 Eb5 - G5 F5 - Eb5 | D5 - Ab4 C5 F4 | G4 C5 D5 - F5 - | D5 B4 - . G4 B4', 'seal', .066),
    Chart('Bilanzakrobatin', 'Auf dem Drahtseil', 110, 'K.R.k.S.R. K.k.R.T..R', 'celesta guitar harp',
          'Dmaj9 F#m7 Gmaj9 A13 Bm9 Em9 G6 A9',
          'F#4 A4 C#5 E5 - C#5 A4 F#4 | A4 C#5 E5 . F#5 E5 C#5 A4 | B4 D5 F#5 - A5 F#5 D5 B4 | A4 - G4 E4 C#4 E4 G4 - |'
          'D5 . B4 F#4 D4 F#4 B4 D5 | E4 G4 B4 D5 - B4 G4 E4 | G4 B4 . E5 D5 B4 G4 - | C#5 B4 A4 G4 - A4 B4 C#5', 'balance', .105),
    Chart('Rudi Rendite', 'Steile Kurve', 126, 'K.S.K.Sk K.S.KkS.', 'brass pulse guitar',
          'Am7 Bm7 Cmaj9 D6 Em9 G6 Fmaj7 E7',
          'E4 - A4 C5 - . A4 | F#4 - B4 D5 - . B4 | G4 - C5 E5 - . C5 | A4 - D5 F#5 - E5 D5 |'
          'B4 E5 G5 - . E5 | D5 B4 . G4 B4 D5 | C5 A4 . E4 F4 A4 | B4 G#4 B4 D5 E5 -', 'rise', .012),
    Chart('Deckungsbeiträger', 'Über der Schwelle', 96, 'K.k.S..R K..kS.T.', 'velvet brass mallet',
          'Fm9 Dbmaj9 Ab6 Eb9 Bbm9 Cm7 Dbmaj7 C7',
          'F4 - C5 - . Ab4 | F4 - C5 - . Db5 | C5 - Bb4 Ab4 . F4 | G4 Bb4 F5 - - |'
          'Db5 - Bb4 F4 Db4 - | G4 - Eb4 C4 . C5 | Db5 - F5 Ab5 - F5 | E5 - G4 Bb4 C5', 'threshold', .099),
    Chart('Abschreibär', 'Kleine schwere Schritte', 85, 'K..T.R K.T..r', 'reed mallet pizz',
          'Em7 D6 Cmaj7 B7 Am9 G6 F#ø B7',
          'B4 - G4 E4 | A4 - F#4 D4 | G4 - E4 C4 | F#4 - D#4 B3 |'
          'E4 - C4 . E4 | D4 - B3 D4 G4 | C4 - A3 E4 | B3 - F#4 D#4 -', 'bear', .105),
    Chart('Leasingsirene', 'Die fünfte Welle', 101, 'K..R..k..S.. K.T..rK..R..', 'vox harp bell',
          'Bm9 Gmaj9 Dmaj9 A6 Em9 F#m7 Gmaj9 F#sus',
          'F#4 - - A4 B4 - C#5 - - D5 - | B4 - - G4 D4 - F#4 - - . A4 | A4 - D5 F#5 - - E5 C#5 - - | B4 - - C#5 A4 - F#4 - - |'
          'G4 - - B4 E5 - F#5 - G5 - | E5 - C#5 - - A4 C#5 - - | B4 D5 - F#5 - - A5 G5 F#5 - | E5 - - B4 - C#5 F#4 - - A4', 'tide', .047),
    Chart('Faximilian', 'Papierflieger', 116, 'K.rRS.kR K..kSr.T', 'pulse whistle pizz',
          'Dm7 Am7 Gm9 A7 Bbmaj9 F6 Em7b5 A7',
          'A4 D5 A4 . D5 . F5 | E5 E5 . C5 . A4 | Bb4 D5 . A4 G4 . D4 | E4 C#5 . A4 G4 - |'
          'F4 F4 Bb4 D5 . C5 | A4 . C5 . A4 F4 | G4 Bb4 . D5 Bb4 . G4 | E4 G4 . C#5 A4', 'fax', .02),
    Chart('Else ERP', 'Alles greift ineinander', 112, 'K..RS.K. K.R.S.kR', 'tine guitar mallet',
          'Gmaj9 Am7 Bm9 Em9 Cmaj9 Am9 Dsus D13',
          'G4 A4 B4 - D5 . F#5 | E5 - C5 B4 A4 . E4 | F#4 B4 - C#5 D5 F#5 | G5 - E5 B4 G4 - |'
          'E4 G4 B4 D5 - E5 | C5 - A4 E4 G4 B4 | A4 D5 - G5 E5 - | F#5 E5 C5 B4 A4 F#4', 'handoff', .055),
    Chart('Flaschenhals', 'Nadelöhr', 99, 'K.r.S..k K..rS..T', 'whistle velvet mallet',
          'Cm9 Bb6 Abmaj9 Gsus Fm9 Abmaj7 Dø G7',
          'C4 G4 C5 Eb5 G5 - | D4 F4 Bb4 D5 F5 - | Eb4 G4 C5 Eb5 - | F4 G4 C5 - |'
          'Ab4 C5 - - | C5 - - | . . C5 Ab4 F4 D4 | G4 B4 D5 F5 - G5', 'bottle', .085),
    Chart('Käpt’n Kritischer Pfad', 'Kein Tag Puffer', 124, 'K..T.RK..T.S K..T.rK..S.T', 'brass strings harp',
          'Dm9 Fmaj9 C6 Bbmaj9 Gm9 Dm7 Em7b5 A7',
          'D4 - A4 D5 - - C5 - A4 F4 - | A4 - C5 F5 - - E5 - D5 C5 - | G4 - E4 G4 - A4 C5 - - E5 | D5 - A4 F4 - - Bb4 - C5 D5 |'
          'G4 - D5 G5 - - F5 D5 - Bb4 | A4 - F4 D4 - F4 A4 - - | E4 G4 Bb4 D5 - - C5 Bb4 - G4 | A4 - - C#5 - E5 A5 - - E5 C#5', 'voyage', .045),
    Chart('Frau Änderungswunsch', 'Kleine Planänderung', 113, 'K.R..K.S.r K.R.K..S.T', 'guitar celesta tine',
          'Cmaj9 Am9 Fmaj9 G13 Cmaj9 Cm9 Abmaj7 G7',
          'E4 G4 B4 . D5 - C5 G4 | E4 G4 A4 . C5 - B4 G4 | F4 A4 C5 . E5 - D5 C5 | B4 G4 A4 B4 - E5 D5 - |'
          'E4 G4 B4 . D5 - C5 G4 | Eb4 G4 Bb4 . D5 - C5 G4 | Eb4 G4 Ab4 . C5 - Bb4 Ab4 | G4 . B4 D5 F5 E5 D5 B4', 'change', .097),
    Chart('Abnahmegeist', 'Spuren im Nebel', 87, 'K..r.. ..T..R', 'vox bell pad',
          'F#m9 Dmaj9 Bm9 C#sus F#m7 Amaj7 Gmaj9 C#7',
          'C#5 - - A4 | . E5 - - | D5 - B4 F#4 - | . G#4 - - |'
          'A4 - C#5 F#5 - | E5 - - C#5 | B4 A4 - G4 D4 | . G#4 B4 G#4 -', 'ghost', .035),
    Chart('Abo-Kadabra', 'Immer zum Ersten', 118, 'K..R.K.S K.Rk.S.R', 'bell pizz harp',
          'Am9 E7 Am9 G6 Fmaj9 Dm9 Em7 E7',
          'A4 . E5 C5 A4 - B4 | G#4 B4 D5 . E5 - | A4 . E5 C5 A4 - B4 | D5 G5 . D5 B4 - |'
          'A4 . E5 C5 G5 F5 E5 | F4 A4 C5 E5 - D5 | B4 G4 E4 . G4 B4 D5 | E5 - B4 G#4 - E4', 'magic', .103),
    Chart('Professor Stichprobe', 'Jede dritte Note', 104, 'K.r.K.S.R. K.R.S.k.R.', 'pizz reed mallet',
          'Em9 Am9 D13 Gmaj9 Cmaj9 F#ø Bsus B7',
          'B4 . . G4 . . E4 . . B3 | C4 . . E4 . . A4 B4 C5 | D5 . . A4 . . F#4 . E4 | G4 B4 D5 F#5 - . B4 |'
          'E5 . . C5 . . G4 . B4 | A4 . . C5 . . E5 - C5 | F#4 B4 E5 . F#5 E5 - B4 | D#5 . . B4 . . F#4 -', 'sample', .082),
    Chart('Datenelster', 'Glänzende Fundstücke', 129, 'K.k.S.rK K.RkS..r', 'celesta pulse guitar',
          'C#m9 E6 Amaj9 B6 F#m9 C#m7 Amaj7 G#7',
          'G#4 C#5 . E5 G#5 . C#5 | B4 E5 . G#5 F#5 E5 | A4 . C#5 E5 . B5 A5 | F#5 D#5 . B4 G#4 |'
          'C#5 A4 F#4 . A4 C#5 E5 | D#5 E5 . G#5 E5 . C#5 | B4 . E5 C#5 A4 . G#4 | C5 D#5 F#5 D#5 . G#4', 'glints', .012),
    Chart('Baron Backup', 'Sicherer Hafen', 93, 'K..TS..R K.T.S.K.', 'brass guitar tine',
          'Bbmaj9 F6 Gm9 Ebmaj9 Cm9 Gm7 Eb6 F13',
          'F4 - Bb4 D5 - C5 Bb4 | A4 - - F4 . C5 | Bb4 D5 F5 - A5 G5 | G4 - F4 Eb4 - . Bb4 |'
          'G4 - C5 Eb5 - D5 C5 | D5 - . G4 Bb4 D5 | F4 - G4 Bb4 C5 - G4 | A4 C5 D5 - C5 A4 F4', 'restore', .071),
    Chart('Tarif Tanja', 'Geben und Nehmen', 110, 'K.R.k.S. K..RS.kR', 'reed whistle guitar',
          'Gm9 Ebmaj7 F9 Dm7 Cm9 F13 Bbmaj9 D7',
          'Bb4 D5 - F5 . D5 | . G4 Bb4 G4 Eb4 - | A4 C5 - Eb5 . C5 | . F4 A4 F4 D4 - |'
          'Eb4 G4 Bb4 D5 . G4 | A4 C5 Eb5 - D5 C5 | Bb4 F4 D4 . F4 Bb4 D5 | F#4 A4 C5 A4 - F#4', 'debate', .126),
    Chart('Geschäftsführung', 'Drei Sätze', 117, 'K..R.K..S..K.T K..S.T..R.kS..', 'strings brass tine',
          'Bm9 A6 Gmaj9 F#7 Em9 Dmaj9 C#ø F#7',
          'B3 F#4 B4 - - . B4 D5 F#5 - - . C#5 | A4 E5 C#5 - - . F#4 A4 C#5 - | B4 D5 G5 - - . F#5 D5 B4 - - . A4 | A#4 C#5 F#5 - - . E5 C#5 A#4 - |'
          'E4 G4 B4 - - F#5 E5 B4 G4 - - | F#4 A4 D5 - - A4 C#5 E5 F#5 - - | E5 B4 G4 - - E4 G4 B4 C#5 - - B4 | A#4 - C#5 F#5 - - E5 C#5 A#4 - . F#4', 'three', .02),
    Chart('Prüfungskommission', 'Die letzte Frage', 101, 'K..T.K.R.S..T. K..S.K.T..K.R.', 'brass tine strings',
          'Dm9 Bbmaj9 Fmaj9 C6 Gm9 Dm9 Bbmaj7 A7',
          'A4 - D5 F5 - - E5 - . A4 C5 D5 - | F4 - A4 Bb4 - - D5 - C5 A4 - - | A4 - C5 F5 - - G5 - . E5 C5 A4 - | G4 - - C5 E5 - D5 - C5 G4 - |'
          'Bb4 - D5 A5 - - G5 F5 D5 - - . A4 | F4 - A4 D5 - - E5 A4 C5 D5 - - | F4 - Bb4 D5 - - F5 - A5 G5 F5 D5 - | E5 - C#5 A4 - E4 G4 - A4 C#5 - . E5', 'exam', .039),
    Chart('Singularität', 'Hinter dem Licht', 80, 'K...T..r.. K..T...K..', 'velvet vox bell',
          'Dm9 Ebmaj7 Dm9 Cm9 Bbmaj9 Gm9 Ebmaj9 Asus',
          'D5 - - A4 - F4 - E4 | Eb4 - - G4 - D5 - - | A4 - F4 - E4 - D4 - | G4 - - . Eb4 D4 - |'
          'Bb3 F4 - A4 - - C5 D5 | D5 - Bb4 - A4 - - G4 | G4 - F4 Eb4 - - D4 | E4 - A4 - - . E5 - D5', 'horizon', 0),
)
