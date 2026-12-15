package io.github.badwor7h.elevenlabs;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** A FLAC (not read by Java) is decoded and only the clip's part is sent. Needs afconvert or ffmpeg. */
public class DecodeTest {
    public static void main(String[] a) throws Exception {
        if (!new File("/usr/bin/afconvert").canExecute() && !new File("/usr/bin/ffmpeg").canExecute()
            && !new File("/opt/homebrew/bin/ffmpeg").canExecute() && !new File("/usr/local/bin/ffmpeg").canExecute()) {
            System.out.println("DECODE SKIPPED (no afconvert or ffmpeg)");
            return;
        }
        Path dir = Files.createTempDirectory("dec");
        // 10 s at 44.1 kHz, mono; second k holds the constant level 1000 * (k + 1)
        int rate = 44100;
        byte[] pcm = new byte[rate * 10 * 2];
        for (int i = 0; i < rate * 10; i++) {
            int v = 1000 * (i / rate + 1);
            pcm[2 * i] = (byte) v; pcm[2 * i + 1] = (byte) (v >> 8);
        }
        Path wav = dir.resolve("src.wav");
        Audio.writeWav(pcm, rate, wav);
        Path flac = dir.resolve("long take.flac");
        Process p = new ProcessBuilder("ffmpeg", "-v", "error", "-y", "-i", wav.toString(), flac.toString()).inheritIO().start();
        check(p.waitFor() == 0, "make flac");
        check(!Audio.readable(flac.toFile()), "flac is not read by Java");

        Path work = Files.createTempDirectory("work");
        Audio.Upload up = Audio.prepare(flac.toFile(), 3.0, 5.0, work, Audio.VOICE_CHANGER);
        check(Math.abs(up.seconds() - 2.0) < 0.01, "slice length " + up.seconds());
        byte[] w = Files.readAllBytes(up.file());
        check(level(w, 0.1) == 4000 && level(w, 1.9) == 5000, "slice content " + level(w, 0.1) + " " + level(w, 1.9));

        // Two pieces of the file in another order: seconds 7–8 then 1–2
        Clip clip = new Clip(flac.toFile(), 1, 8, 0, 4, "take", null, 2, null, "", null,
            List.of(new Clip.Seg(0, 2, 7, 8), new Clip.Seg(2, 4, 1, 2)));
        Audio.Upload up2 = Audio.prepare(clip, work, Audio.ISOLATOR);
        check(Math.abs(up2.seconds() - 2.0) < 0.01, "pieces length " + up2.seconds());
        byte[] w2 = Files.readAllBytes(up2.file());
        check(level(w2, 0.5) == 8000 && level(w2, 1.5) == 2000, "pieces content " + level(w2, 0.5) + " " + level(w2, 1.5));
        System.out.println("DECODE OK");
    }

    /** The sample at {@code sec} in a 44.1 kHz mono 16-bit WAV with a 44-byte header. */
    static int level(byte[] wav, double sec) {
        int i = 44 + 2 * (int) Math.round(sec * 44100);
        return (short) ((wav[i] & 0xff) | (wav[i + 1] << 8));
    }

    static void check(boolean ok, String w) { if (!ok) throw new AssertionError(w); }
}
