/*
 * Offline instruments for soundtrack.py. Executed once by the JDK in source-file mode.
 * No synth, samples or Java classes from this file ship in the app.
 */
import java.io.*;
import java.util.Random;
import static java.lang.Math.*;

final class OrbitSynth {
    // Linear interpolation keeps the upper notes clean while hundreds of voices share the table.
    private static final int CYCLE = 16384;
    private static final double[] TABLE = new double[CYCLE + 1];
    static {
        for (int i = 0; i <= CYCLE; i++) TABLE[i] = sin(2 * PI * i / CYCLE);
    }

    private static double wave(double cycles) {
        double x = cycles * CYCLE;
        int i = (int) floor(x);
        int k = i & (CYCLE - 1);
        return TABLE[k] + (x - i) * (TABLE[k + 1] - TABLE[k]);
    }
    private static double ease(double x) {
        if (x >= 1) return 1;
        if (x <= 0) return 0;
        return x * x * (3 - 2 * x);
    }

    enum Voice {
        tine, mallet, celesta, bell, pizz, harp, guitar, velvet, whistle, reed, brass, vox, pulse,
        pad, strings, bass, sub, kick, snare, rim, hat, brush, tom, swell, air, pop, fall, chime, thunk, purr
    }

    private final int sr, frames;
    private final boolean loop;
    private final double level;
    private final float[] left, right, hall, duck;
    private final Random dice = new Random(704);

    OrbitSynth(int rate, int length, boolean music, double level) {
        sr = rate;
        frames = length;
        loop = music;
        this.level = level;
        left = new float[frames];
        right = new float[frames];
        hall = new float[frames];
        duck = new float[frames];
    }

    void note(Voice voice, double start, double key, double duration, double gain, double pan, double send) {
        int at = (int) round(start * sr);
        int n = (int) round(duration * sr);
        if (!loop && (at < 0 || at + n > frames)) throw new IllegalArgumentException("Clipped effect " + voice);
        at = floorMod(at, frames);
        double hz = 440 * pow(2, (key - 69) / 12.);
        double l = gain * sqrt(1 - pan), r = gain * sqrt(1 + pan);
        // All oscillators start together. Separate players drift apart through the note.
        double phase = dice.nextDouble(), noise = 0, soft = 0, slow = 0;
        int random = dice.nextInt();
        for (int i = 0; i < n; i++) {
            double t = (double) i / sr, age = (double) i / n, tail = (double) (n - 1 - i) / sr;
            double a = t * hz, v = 0;
            double edge = ease(t / .003) * ease(tail / .016);
            if (voice.ordinal() >= Voice.kick.ordinal() || voice == Voice.whistle) {
                random ^= random << 13;
                random ^= random >>> 17;
                random ^= random << 5;
                noise = random / 2147483648.;
                soft += .48 * (noise - soft);
                slow += .11 * (soft - slow);
            }
            switch (voice) {
                case tine -> {
                    // Soft electric piano, quick metallic tine above a much longer body.
                    double fm = (.178 * exp(-12 * t) + .038) * wave(2.003 * a);
                    v = (.73 * wave(a + fm) + .27 * wave(1.0021 * a + fm)
                            + .14 * exp(-6 * t) * wave(3.008 * a)) * ease(t / .009)
                            * exp(-1.85 * age) * ease(tail / .16);
                }
                case mallet -> v = (wave(a) + .37 * wave(3.982 * a) * exp(-22 * t)
                        + .16 * wave(6.11 * a) * exp(-52 * t)) * exp(-4.4 * age);
                case celesta -> v = (wave(a) + .33 * exp(-4 * t) * wave(2.01 * a)
                        + .19 * wave(5.43 * a) * exp(-12 * t)) * exp(-3.45 * age) * (1 + .07 * wave(5 * t));
                case bell -> v = (.69 * wave(a) + .31 * wave(.9979 * a) + .24 * wave(2.702 * a) * exp(-4 * t)
                        + .08 * wave(4.14 * a) * exp(-7 * t)) * exp(-3 * age) * ease(t / .012);
                case pizz -> v = (wave(a + .038 * (1 - exp(-120 * t))) + exp(-15 * t)
                        * (.47 * wave(2 * a) + .51 * wave(3.006 * a) + .25 * wave(4.97 * a)))
                        * exp(-4.1 * age) * ease(t / .008);
                case harp -> v = (wave(a) + (.39 * wave(2.001 * a) + .19 * wave(3.008 * a)) * exp(-5 * t)
                        + .06 * wave(5.02 * a) * exp(-14 * t)) * exp(-3.05 * age) * ease(t / .006);
                case guitar -> {
                    double p = a + .09 * (1 - exp(-22 * t));
                    v = (.82 * wave(p) + .18 * wave(.997 * p) + .29 * wave(2.003 * p)
                            + exp(-6 * t) * (.28 * wave(3 * p) - .17 * wave(5 * p) + .12 * wave(6 * p)))
                            * exp(-2.45 * age) * ease(tail / .06);
                }
                case velvet, whistle, reed, brass, vox, pulse -> {
                    // Small scoops on winds, delayed vibrato and a slow opening filter on the brass.
                    double p = a + .022 * wave(4.9 * t + phase) * ease(t / .22);
                    double bloom = ease(t / .13);
                    v = switch (voice) {
                        case velvet -> .72 * wave(p + .09 * exp(-6 * t) * wave(1.002 * p)) + .28 * wave(.996 * p);
                        case whistle -> wave(p + .16 * exp(-55 * t)) + .13 * wave(2 * p) + .055 * wave(3.01 * p) + (.16 * exp(-16 * t) + .038) * (soft - slow);
                        case reed -> .89 * wave(p) + .29 * wave(3 * p) + .14 * wave(5.001 * p) + .08 * wave(2 * p);
                        case brass -> .54 * wave(p) + .24 * wave(p * .995) + .22 * wave(p * 1.004)
                                + bloom * (.47 * wave(2 * p) + .29 * wave(3 * p) + .18 * wave(4 * p) + .09 * wave(5 * p));
                        case vox -> .6 * wave(p) + .21 * wave(p * .996) + .19 * wave(p * 1.006)
                                + .14 * wave(2 * p) + .34 * wave(3 * p) + .11 * wave(4 * p);
                        default -> wave(p + .09 * wave(p) * exp(-4 * t)) + .3 * wave(3.002 * p) + .10 * wave(5 * p);
                    };
                    double attack = switch (voice) {
                        case brass, vox -> .085;
                        case pulse -> .008;
                        default -> .031;
                    };
                    v *= ease(t / min(attack, duration * .23)) * ease(tail / min(.19, .45 * duration))
                            * exp((voice == Voice.pulse ? -2.95 : -.72) * age);
                }
                case pad, strings -> {
                    double p = a + .012 * wave(4.2 * t + phase);
                    v = .36 * wave(p) + .32 * wave(.996 * a) + .32 * wave(a * 1.003)
                            + .14 * wave(2.002 * a + .04 * wave(.51 * t));
                    if (voice == Voice.strings)
                        v += .24 * wave(2 * p) + .19 * wave(2.991 * a) + .11 * wave(4.02 * a) + .086 * wave(5 * p);
                    v *= ease(age * 5) * ease((1 - age) * 3.2) * (.86 + .14 * wave(.33 * t + phase));
                }
                case bass, sub -> {
                    double p = a + .057 * (1 - exp(-45 * t));
                    v = wave(p) + .31 * wave(2 * p) + .15 * wave(3 * p);
                    if (voice == Voice.bass)
                        v += exp(-11 * t) * (.39 * wave(2 * p) + .24 * wave(4 * p) + .23 * wave(5 * p) + .16 * wave(7 * p));
                    v *= ease(t / .009) * ease(tail / .065) * exp((voice == Voice.sub ? -.45 : -1.5) * age);
                }
                case kick -> {
                    double p = a + 1.66 * (1 - exp(-41 * t)) + .47 * (1 - exp(-130 * t));
                    v = (wave(p) + .24 * wave(2 * p) + .35 * soft * exp(-180 * t)) * exp(-11 * t);
                    duck[at] = max(duck[at], (float) (.27 * ease(t / .006) * ease(tail / .04) * exp(-13 * t)));
                }
                case snare -> v = (.61 * wave(a + .32 * (1 - exp(-90 * t))) + .24 * wave(1.48 * a)) * exp(-31 * t)
                        + (1.24 * (soft - slow) + .25 * (noise - soft)) * exp(-19 * t);
                case rim -> v = (.83 * wave(a) + .54 * wave(1.62 * a) + .5 * (soft - slow)) * exp(-52 * t);
                case hat -> v = (noise - soft + .24 * (soft - slow)) * exp(-5.4 * age);
                case brush -> v = (soft - slow + .28 * (noise - soft)) * ease(t / .025) * exp(-3.9 * age);
                case tom -> v = (wave(a + .71 * (1 - exp(-33 * t))) + .29 * wave(a * 1.59)
                        + .4 * soft * exp(-30 * t)) * exp(-5 * age);
                case swell, air -> {
                    double env = wave(.5 * (voice == Voice.swell ? age * age : age));
                    v = env * env * (2.1 * slow + (.19 + .51 * age) * (soft - slow) + .11 * wave(a * (.8 + .16 * age)));
                }
                case pop -> v = (wave(a - .31 * (1 - exp(-80 * t))) + .27 * wave(2.01 * a)) * exp(-5.8 * age);
                case fall -> {
                    double p = a * (1.09 - .23 * age);
                    v = (wave(p + .045 * wave(p * 2)) + .3 * wave(2 * p) + .17 * wave(3 * p))
                            * exp(-3.4 * age) * ease(t / .009);
                }
                case chime -> v = (wave(a) + .2 * wave(a * 2.003) + .08 * wave(3.011 * a) * exp(-23 * t))
                        * exp(-4.6 * age) * ease(t / .007);
                case thunk -> v = (.72 * wave(a + .54 * (1 - exp(-71 * t))) + .54 * slow + .34 * soft) * exp(-6 * age);
                case purr -> v = (.65 * wave(a * (1.14 - .35 * age)) + .28 * wave(2 * a) + .35 * slow)
                        * (.76 + .24 * wave(t * 27)) * ease(t / .022) * ease(tail / .13);
            }
            v *= edge;
            left[at] += (float) (v * l);
            right[at] += (float) (v * r);
            hall[at] += (float) (v * gain * send);
            if (++at == frames) at = 0;
        }
    }

    // Damped, unequal lengths on either ear. Prime the delay lines with the end of the piece.
    private void room(float[] channel, double[] times) {
        for (double seconds : times) {
            float[] line = new float[(int) round(seconds * sr)];
            float low = 0, body = 0;
            int k = 0;
            for (int i = loop ? -min(frames, sr * 2) : 0; i < frames; i++) {
                int pos = i < 0 ? frames + i : i;
                low += .53f * (line[k] - low);
                body += .043f * (low - body);
                float reflected = low - body;
                if (i >= 0) channel[pos] += .30f * reflected;
                line[k] = hall[pos] + .73f * reflected;
                if (++k == line.length) k = 0;
            }
        }
    }

    private void mix(OutputStream output) throws IOException {
        room(left, new double[]{.0311, .0427, .0557, .0683, .0893, .1117});
        room(right, new double[]{.0343, .0397, .0503, .0731, .0827, .1061});
        // Light bass de-emphasis in the *meter*, to match perceived levels across different arrangements.
        double sum = 0, peak = 0;
        for (float[] channel : new float[][]{left, right}) {
            double dc = 0, low = 0;
            for (int i = loop ? -min(frames, sr / 4) : 0; i < frames; i++) {
                int pos = i < 0 ? frames + i : i;
                double x = channel[pos];
                dc += .004 * (x - dc);
                x = (x - dc) * (1 - duck[pos]);
                low += .039 * (x - low);
                if (i < 0) continue;
                // Taper only a few milliseconds around the Vorbis codec boundary.
                if (loop) x *= ease(min(i, frames - 1 - i) / (.004 * sr));
                else x *= ease((frames - 1 - i) / (.038 * sr));
                sum += (x - .68 * low) * (x - .68 * low);
                peak = max(peak, abs(x));
                channel[i] = (float) x;
            }
        }
        if (!(peak > 0) || !Double.isFinite(sum)) throw new IOException("Invalid signal");
        double gain = loop ? min(level / sqrt(sum / (2 * frames)), 1.12 / peak) : level / peak;
        byte[] pcm = new byte[frames * (loop ? 4 : 2)];
        int at = 0;
        for (int i = 0; i < frames; i++) {
            for (int ear = 0; ear < (loop ? 2 : 1); ear++) {
                double x = gain * (loop ? (ear == 0 ? left[i] : right[i]) : (left[i] + right[i]) * .5);
                int y = (int) round(32767 * (loop ? .89 * tanh(x / .89) : x));
                pcm[at++] = (byte) y;
                pcm[at++] = (byte) (y >> 8);
            }
        }
        output.write(pcm);
        output.flush();
    }

    // One header (rate, frames, loop, level, event count) followed by the notes of that piece.
    public static void main(String[] args) throws IOException {
        var input = new BufferedReader(new InputStreamReader(System.in));
        for (String line; (line = input.readLine()) != null;) {
            String[] h = line.split(" ");
            OrbitSynth synth = new OrbitSynth(Integer.parseInt(h[0]), Integer.parseInt(h[1]),
                    h[2].equals("1"), Double.parseDouble(h[3]));
            for (int i = Integer.parseInt(h[4]); i > 0; --i) {
                String[] e = input.readLine().split(" ");
                synth.note(Voice.valueOf(e[0]), Double.parseDouble(e[1]), Double.parseDouble(e[2]),
                        Double.parseDouble(e[3]), Double.parseDouble(e[4]), Double.parseDouble(e[5]), Double.parseDouble(e[6]));
            }
            // Never mix binary audio with the launcher's diagnostic output.
            try (var pcm = new FileOutputStream(args[0])) {
                synth.mix(pcm);
            }
            System.out.println("rendered");
        }
    }
}
