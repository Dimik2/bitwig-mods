package io.github.badwor7h.stripsilence;

import io.github.badwor7h.stripsilence.SilenceDetector;
import io.github.badwor7h.stripsilence.SilenceDetector.Params;
import io.github.badwor7h.stripsilence.SilenceDetector.Region;
import io.github.badwor7h.stripsilence.SilenceDetector.Result;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

/** Offline tests: synthesise files with known sound/silence layouts and check the kept regions. */
public final class SilenceDetectorTest {
    static final float RATE = 48000;
    static int failures = 0;

    public static void main(String[] args) throws Exception {
        Params p = new Params(-50, 6, 150, 20, 10, 80, 5); // -50 dB, 6 dB hyst, 150 ms min silence, 20 ms min sound, 10/80 ms pad

        // Layout: 0.5 s silence | 1 s tone | 1 s silence | 0.5 s tone | 0.5 s silence  (3.5 s)
        float[] sig = build(new double[][]{{0.5, 0}, {1.0, 0.5}, {1.0, 0}, {0.5, 0.5}, {0.5, 0}});
        for (String kind : List.of("pcm16", "pcm24", "float32", "stereo16", "aiff16")) {
            Result r = analyse(write(sig, kind), p);
            check(kind + ": two regions", r.keep().size() == 2);
            check(kind + ": length 3.5 s", near(r.fileSeconds(), 3.5, 0.001));
            if (r.keep().size() == 2) {
                check(kind + ": r1 start = 0.5 - pre", near(r.keep().get(0).start(), 0.49, 0.006));
                check(kind + ": r1 end = 1.5 + post", near(r.keep().get(0).end(), 1.58, 0.006));
                check(kind + ": r2 start", near(r.keep().get(1).start(), 2.49, 0.006));
                check(kind + ": r2 end", near(r.keep().get(1).end(), 3.08, 0.006));
            }
        }

        // A 100 ms gap is shorter than min silence (150 ms): bridged, one region.
        Result bridged = analyse(write(build(new double[][]{{0.3, 0}, {0.5, 0.5}, {0.1, 0}, {0.5, 0.5}, {0.3, 0}}), "pcm16"), p);
        check("short gap bridged", bridged.keep().size() == 1);

        // A 5 ms click is shorter than min sound (20 ms): dropped, file reported all silent.
        Result click = analyse(write(build(new double[][]{{0.5, 0}, {0.005, 0.9}, {0.5, 0}}), "pcm16"), p);
        check("click dropped, all silent", click.keep().isEmpty());

        // Quiet noise at -60 dB under a -50 dB threshold counts as silence; tone at -40 dB counts as sound.
        double noise = SilenceDetector_dbToLin(-60), tone = SilenceDetector_dbToLin(-40);
        Result quiet = analyse(write(build(new double[][]{{0.5, -noise}, {0.5, tone}, {0.5, -noise}}), "pcm24"), p);
        check("noise floor ignored", quiet.keep().size() == 1 && near(quiet.keep().get(0).start(), 0.49, 0.006));

        // Sound to the very end and from the very start: nothing to strip.
        Result full = analyse(write(build(new double[][]{{1.0, 0.5}}), "pcm16"), p);
        check("full sound: nothing to strip", full.keep().size() == 1 && near(full.keep().get(0).start(), 0, 1e-6) && near(full.keep().get(0).end(), full.fileSeconds(), 1e-6));

        System.out.println(failures == 0 ? "ALL PASSED" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    static Result analyse(File f, Params p) throws Exception { return SilenceDetector.detect(SilenceDetector.envelope(f), p); }

    static double SilenceDetector_dbToLin(double db) { return Math.pow(10, db / 20); }

    /** Segments of {seconds, amplitude}: amplitude > 0 → 440 Hz sine; < 0 → white noise of |amplitude|; 0 → silence. */
    static float[] build(double[][] segs) {
        int total = 0;
        for (double[] s : segs) total += (int) Math.round(s[0] * RATE);
        float[] out = new float[total];
        int i = 0;
        java.util.Random rnd = new java.util.Random(1);
        for (double[] s : segs) {
            int n = (int) Math.round(s[0] * RATE);
            for (int k = 0; k < n; k++, i++) {
                if (s[1] > 0) out[i] = (float) (s[1] * Math.sin(2 * Math.PI * 440 * i / RATE));
                else if (s[1] < 0) out[i] = (float) (-s[1] * (rnd.nextDouble() * 2 - 1));
            }
        }
        return out;
    }

    static File write(float[] sig, String kind) throws Exception {
        int ch = kind.startsWith("stereo") ? 2 : 1;
        boolean flt = kind.startsWith("float");
        int bits = kind.contains("24") ? 24 : flt ? 32 : 16;
        boolean be = kind.startsWith("aiff");
        int bps = bits / 8;
        ByteBuffer bb = ByteBuffer.allocate(sig.length * ch * bps).order(be ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
        for (float v : sig) for (int c = 0; c < ch; c++) {
            float s = c == 1 ? v * 0.5f : v;
            if (flt) bb.putFloat(s);
            else if (bits == 16) bb.putShort((short) Math.round(s * 32767));
            else { int x = Math.round(s * 8388607); if (be) { bb.put((byte) (x >> 16)); bb.put((byte) (x >> 8)); bb.put((byte) x); } else { bb.put((byte) x); bb.put((byte) (x >> 8)); bb.put((byte) (x >> 16)); } }
        }
        AudioFormat f = new AudioFormat(flt ? AudioFormat.Encoding.PCM_FLOAT : AudioFormat.Encoding.PCM_SIGNED,
                RATE, bits, ch, ch * bps, RATE, be);
        File out = File.createTempFile("ss-" + kind, be ? ".aif" : ".wav");
        out.deleteOnExit();
        try (AudioInputStream in = new AudioInputStream(new ByteArrayInputStream(bb.array()), f, sig.length)) {
            AudioSystem.write(in, be ? AudioFileFormat.Type.AIFF : AudioFileFormat.Type.WAVE, out);
        }
        return out;
    }

    static boolean near(double a, double b, double tol) { return Math.abs(a - b) <= tol; }

    static void check(String name, boolean ok) {
        if (!ok) { failures++; System.out.println("FAIL " + name); }
    }
}
