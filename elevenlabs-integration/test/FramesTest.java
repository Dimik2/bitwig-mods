package io.github.badwor7h.elevenlabs;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * A file Java can't read (an OGG here) goes through Bitwig's decoder: only the needed stretch is
 * decoded, by seeking or by reading past the start, and the clip's part comes out right.
 */
public class FramesTest {
    static final int RATE = 44100;

    /** 10 s of stereo; second k holds the level (1000 * (k + 1)) / 32767 on both channels. */
    static Audio.Frames fake(boolean seekable, int[] reads) {
        return new Audio.Frames() {
            long at;
            public int channels() { return 2; }
            public int rate() { return RATE; }
            public long frames() { return 10L * RATE; }
            public boolean seek(long f) { if (!seekable) return false; at = f; return true; }
            public int read(float[] buf, int k) {
                reads[0]++;
                int n = (int) Math.min(k, 10L * RATE - at);
                for (int i = 0; i < n; i++) {
                    float v = 1000f * ((at + i) / RATE + 1) / 32767f;
                    buf[2 * i] = v;
                    buf[2 * i + 1] = v;
                }
                at += Math.max(0, n);
                return n;
            }
            public void close() { }
            public String toString() { return "fake " + (seekable ? "seeking" : "streaming") + " decoder"; }
        };
    }

    public static void main(String[] a) throws Exception {
        File ogg = new File("/nowhere/long take.ogg");
        for (boolean seekable : new boolean[] {true, false}) {
            int[] reads = {0};
            Audio.framesForTest = f -> fake(seekable, reads);
            Path work = Files.createTempDirectory("frames");

            Audio.Upload up = Audio.prepare(ogg, 3.0, 5.0, work, Audio.VOICE_CHANGER);
            check(Math.abs(up.seconds() - 2.0) < 0.01, seekable + " slice length " + up.seconds());
            byte[] w = Files.readAllBytes(up.file());
            check(DecodeTest.level(w, 0.1) == 4000 && DecodeTest.level(w, 1.9) == 5000,
                seekable + " slice content " + DecodeTest.level(w, 0.1) + " " + DecodeTest.level(w, 1.9));
            check(up.trimmed(), "marked as trimmed");
            if (seekable) check(reads[0] < 20, "seeking source read only the part: " + reads[0] + " reads");

            Clip clip = new Clip(ogg, 1, 8, 0, 4, "take", null, 2, null, "", null,
                List.of(new Clip.Seg(0, 2, 7, 8), new Clip.Seg(2, 4, 1, 2)));
            Audio.Upload up2 = Audio.prepare(clip, work, Audio.ISOLATOR);
            check(Math.abs(up2.seconds() - 2.0) < 0.01, seekable + " pieces length " + up2.seconds());
            byte[] w2 = Files.readAllBytes(up2.file());
            check(DecodeTest.level(w2, 0.5) == 8000 && DecodeTest.level(w2, 1.5) == 2000,
                seekable + " pieces content " + DecodeTest.level(w2, 0.5) + " " + DecodeTest.level(w2, 1.5));

            // To the end of the file when the clip doesn't say where it stops
            Audio.Upload up3 = Audio.prepare(ogg, 9.0, Double.NaN, work, Audio.VOICE_CHANGER);
            check(Math.abs(up3.seconds() - 1.0) < 0.01, seekable + " tail length " + up3.seconds());
        }
        Audio.framesForTest = null;
        System.out.println("FRAMES OK");
    }

    static void check(boolean ok, String w) { if (!ok) throw new AssertionError(w); }
}
