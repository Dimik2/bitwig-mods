package io.github.badwor7h.stripsilence;
import io.github.badwor7h.stripsilence.Material.Clip;
import io.github.badwor7h.stripsilence.Material.Part;
import io.github.badwor7h.stripsilence.SilenceDetector.*;
import javax.sound.sampled.*;
import java.io.*;
import java.util.*;
public class MaterialTest {
    static final int R = 48000;
    static File wav(String name, double[] x) throws Exception {
        byte[] b = new byte[x.length * 3];
        for (int i = 0; i < x.length; i++) { int v = (int) (Math.max(-1, Math.min(1, x[i])) * 8388607); b[3*i]=(byte)v; b[3*i+1]=(byte)(v>>8); b[3*i+2]=(byte)(v>>16); }
        File f = File.createTempFile(name, ".wav"); f.deleteOnExit();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(b), new AudioFormat(R, 24, 1, true, false), x.length), AudioFileFormat.Type.WAVE, f);
        return f;
    }
    /** notes: start, length, release seconds, freq, level */
    static double[] synth(double sec, double noise, double[][] notes) {
        Random r = new Random(1); double[] x = new double[(int) (sec * R)];
        for (int i = 0; i < x.length; i++) x[i] = noise * r.nextGaussian();
        for (double[] n : notes) for (int i = 0; i < (n[1] + n[2] * 8) * R; i++) {
            int at = (int) (n[0] * R) + i; if (at >= x.length) break;
            double t = i / (double) R, env = t < n[1] ? 1 : Math.exp(-(t - n[1]) / n[2]);
            x[at] += n[4] * env * Math.sin(2 * Math.PI * n[3] * t);
        }
        return x;
    }
    static Material one(File f, double sec) {
        Clip c = new Clip(0, sec * 2, List.of(new Plan.Pass(0, sec * 2, 0)), List.of(new Part(0, sec * 2, 0, sec, f)), 0, sec * 2); // 120 BPM
        Material m = new Material(List.of(c), b -> b / 2, 1 / 256.0); m.load(); return m;
    }
    static void ok(boolean b, String what) { if (!b) throw new AssertionError(what); System.out.println("ok  " + what); }
    static void show(String name, Material m, Params p) {
        System.out.println(name + " auto=" + p + "\n   " + m.summary(m.silent(p)) + " spans(s) " + m.silent(p).get(0).stream().map(s -> String.format("%.2f-%.2f", s.start()/2, s.end()/2)).toList());
    }
    public static void main(String[] a) throws Exception {
        double[][] bass = { {1,.4,.05,41,.4},{1.55,.4,.05,46,.4},{2.1,.8,.1,41,.4}, {9,.4,.05,41,.35},{9.6,.4,.05,55,.4},{10.2,1.2,.15,41,.4} };
        Material m = one(wav("bass", synth(16, .001, bass)), 16); Params p = m.auto(); show("bass, hum noise", m, p);
        ok(m.silent(p).get(0).size() == 3, "bass: only the big pauses go");
        m = one(wav("stem", synth(16, 0, bass)), 16); p = m.auto(); show("bass, digital silence", m, p);
        ok(m.silent(p).get(0).size() == 3, "clean stem: only the big pauses go");
        ok(p.thresholdDb() <= -45, "clean stem: low threshold");
        double[][] vox = new double[14][]; Random r = new Random(4);
        for (int i = 0; i < 14; i++) vox[i] = new double[]{ i * .5 + (i > 6 ? 5 : 1), .25, .03, 220 + 20 * i, .05 + .4 * r.nextDouble() };
        m = one(wav("vox", synth(16, .003, vox)), 16); p = m.auto(); show("vocal, noisy room, dynamic", m, p);
        ok(m.silent(p).get(0).size() == 3, "vocal: phrases stay whole");
        m = one(wav("cont", synth(6, .0005, new double[][]{{0,6,.1,110,.5}})), 6); p = m.auto(); show("no pauses", m, p);
        ok(m.silent(p).get(0).isEmpty(), "continuous sound: nothing removed");
        ok(one(wav("zero", new double[R]), 1).auto() == null, "all silent: no auto");
        // the chart agrees with the edit; two clips side by side
        File f = wav("two", synth(4, 0, new double[][]{{1,1,.01,440,.5}}));
        List<Part> parts = List.of(new Part(0, 8, 0, 4, f));
        Material t = new Material(List.of(new Clip(0, 8, List.of(new Plan.Pass(0, 8, 0)), parts, 0, 8), new Clip(100, 104, List.of(new Plan.Pass(100, 104, 2)), parts, 100, 104)), b -> b / 2, 1 / 256.0);
        t.load(); Params q = new Params(-40, 6, 100, 10, 0, 0, 5);
        float[] lv = t.levels(120); boolean[] rm = t.removed(t.silent(q), 120);
        ok(Math.abs(t.borders()[0] - 2 / 3.0) < 1e-9, "border at two thirds");
        ok(lv[10] == 0 && lv[30] > .49 && lv[60] == 0 && lv[85] > .49 && lv[115] == 0, "levels land in the right columns");
        ok(rm[10] && !rm[30] && rm[60] && !rm[85] && rm[115], "removed columns match");
        // unreadable audio is never removed
        File mp3 = File.createTempFile("xmp", ".mp3"); mp3.deleteOnExit(); try (var o = new FileOutputStream(mp3)) { o.write(new byte[500]); }
        Material u = new Material(List.of(new Clip(0, 16, List.of(new Plan.Pass(0, 16, 0)), List.of(new Part(0, 8, 0, 4, f), new Part(8, 16, 0, 4, mp3)), 0, 16)), b -> b / 2, 1 / 256.0);
        u.check(); ok(u.bounceable().equals(List.of(0)) && u.formats().equals("MP3") && !u.loaded(), "the MP3 is found before reading");
        u.load(); ok(u.silent(q).get(0).stream().allMatch(s -> s.end() <= 8.001), "an MP3 part next to a WAV part is kept"); System.out.println(u.unreadable());
        // speed: a 10-minute stereo-sized file
        File big = wav("big", synth(600, .001, bass)); long t0 = System.nanoTime(); Material L = one(big, 600); long t1 = System.nanoTime(); Params lp = L.auto(); long t2 = System.nanoTime();
        for (int i = 0; i < 20; i++) L.removed(L.silent(new Params(-50 + i, 6, 200, 20, 10, 100, 5)), 800); long t3 = System.nanoTime(); L.levels(800);
        System.out.printf("10 min: read %d ms, auto %d ms, each drag step %.1f ms%n", (t1-t0)/1000000, (t2-t1)/1000000, (t3-t2)/2e7);
    }
}
