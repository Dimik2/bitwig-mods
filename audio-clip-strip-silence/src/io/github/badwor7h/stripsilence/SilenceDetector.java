package io.github.badwor7h.stripsilence;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds the parts of an audio file that are NOT silent. Pure Java, no Bitwig classes: tested offline.
 *
 * <p>How it works:
 * <ol>
 *   <li>The file is cut into short windows (10 ms in the popup). Each window's level is its peak, across all channels, in dBFS.</li>
 *   <li>A window at or above the open threshold is "sound". Hysteresis: once sound has started, it only ends
 *       when the level drops below the close threshold (threshold minus hysteresis), so a decaying tail
 *       hovering around the threshold doesn't chatter on and off.</li>
 *   <li>Silences shorter than {@code minSilenceMs} are bridged (they stay in the clip).</li>
 *   <li>Sounds shorter than {@code minSoundMs} are dropped (clicks, single noise spikes).</li>
 *   <li>Each kept region is widened by {@code preMs} before and {@code postMs} after, so attacks and
 *       tails aren't cut; regions that then overlap are merged.</li>
 * </ol>
 * Reads WAV and AIFF (8/16/24/32-bit integer, 32/64-bit float) through javax.sound.sampled.
 */
final class SilenceDetector {

    /** Detection settings. Times in milliseconds, levels in dBFS. */
    public record Params(double thresholdDb, double hysteresisDb, double minSilenceMs, double minSoundMs,
                         double preMs, double postMs, double windowMs) {
        public Params {
            if (!(windowMs > 0)) throw new IllegalArgumentException("window must be > 0 ms");
            if (hysteresisDb < 0) throw new IllegalArgumentException("hysteresis must be >= 0 dB");
            if (minSilenceMs < 0 || minSoundMs < 0 || preMs < 0 || postMs < 0)
                throw new IllegalArgumentException("times must be >= 0 ms");
        }
    }

    /** A part of the file to keep, in seconds from the file's start. */
    public record Region(double start, double end) {
        public double length() { return end - start; }
    }

    /** The result: kept regions plus the file's length, both in seconds. */
    public record Result(List<Region> keep, double fileSeconds) {
    }

    private SilenceDetector() { }

    /** A file's peak level in 1 ms steps (linear, 0 to 1): read once, then any settings can be tried on it. */
    public record Envelope(float[] peaks, double step, double fileSeconds) { }

    /** Reads a WAV/AIFF file's levels. Throws UnsupportedAudioFileException for other formats. */
    public static Envelope envelope(File file) throws IOException, UnsupportedAudioFileException {
        try (InputStream raw = new BufferedInputStream(Files.newInputStream(file.toPath()), 1 << 16);
             AudioInputStream in = AudioSystem.getAudioInputStream(raw)) {
            return envelope(in);
        }
    }

    /** Whether the file can be read, from its header alone; throws what reading it would. */
    static void check(File file) throws IOException, UnsupportedAudioFileException {
        try (InputStream raw = new BufferedInputStream(Files.newInputStream(file.toPath()), 1 << 16);
             AudioInputStream in = AudioSystem.getAudioInputStream(raw)) {
            Decoder.of(in.getFormat());
        }
    }

    static Envelope envelope(AudioInputStream in) throws IOException, UnsupportedAudioFileException {
        AudioFormat f = in.getFormat();
        Decoder dec = Decoder.of(f);
        int channels = f.getChannels(), frameBytes = f.getFrameSize(), sampleBytes = frameBytes / channels;
        double rate = f.getSampleRate();
        int per = Math.max(1, (int) Math.round(rate / 1000));
        float[] peaks = new float[1 << 16];
        int count = 0, fill = 0;
        float peak = 0;
        long frames = 0;
        byte[] buf = new byte[frameBytes * 16384];
        int have = 0, n;
        while ((n = in.read(buf, have, buf.length - have)) > 0) {
            have += n;
            int whole = have / frameBytes;
            for (int i = 0, at = 0; i < whole; i++) {
                for (int c = 0; c < channels; c++, at += sampleBytes) {
                    float v = Math.abs(dec.sample(buf, at));
                    if (v > peak) peak = v;
                }
                if (++fill == per) {
                    if (count == peaks.length) peaks = java.util.Arrays.copyOf(peaks, count * 2);
                    peaks[count++] = peak;
                    peak = 0;
                    fill = 0;
                }
            }
            frames += whole;
            int rest = have - whole * frameBytes;
            System.arraycopy(buf, whole * frameBytes, buf, 0, rest);
            have = rest;
        }
        if (fill > 0) {
            if (count == peaks.length) peaks = java.util.Arrays.copyOf(peaks, count + 1);
            peaks[count++] = peak;
        }
        return new Envelope(java.util.Arrays.copyOf(peaks, count), per / rate, frames / rate);
    }

    /** The kept parts of a file whose levels are already read. */
    static Result detect(Envelope e, Params p) {
        int group = group(e, p.windowMs());
        return detect(e, grouped(e.peaks(), group), group, p);
    }

    /** The same with the levels grouped before, by {@link #group}: they stay the same while other settings change. */
    static Result detect(Envelope e, float[] grouped, int group, Params p) {
        return new Result(regions(grouped, e.step() * group, e.fileSeconds(), p), e.fileSeconds());
    }

    static int group(Envelope e, double windowMs) {
        return Math.max(1, (int) Math.round(windowMs / 1000.0 / e.step()));
    }

    /** The highest level of every {@code group} steps. */
    static float[] grouped(float[] peaks, int group) {
        if (group == 1) return peaks;
        float[] out = new float[(peaks.length + group - 1) / group];
        for (int i = 0; i < peaks.length; i++) if (peaks[i] > out[i / group]) out[i / group] = peaks[i];
        return out;
    }

    /** The core, on per-window linear peaks. */
    static List<Region> regions(float[] peaks, double winSec, double fileSeconds, Params p) {
        double open = dbToLin(p.thresholdDb());
        double close = dbToLin(p.thresholdDb() - p.hysteresisDb());

        // 1. raw sound runs, with hysteresis
        List<double[]> runs = new ArrayList<>();
        boolean on = false;
        int startWin = 0;
        for (int i = 0; i < peaks.length; i++) {
            float v = peaks[i];
            if (!on && v >= open) { on = true; startWin = i; }
            else if (on && v < close) { on = false; runs.add(new double[]{startWin * winSec, i * winSec}); }
        }
        if (on) runs.add(new double[]{startWin * winSec, fileSeconds});

        // 2. bridge short silences
        double minSil = p.minSilenceMs() / 1000.0;
        List<double[]> bridged = new ArrayList<>();
        for (double[] r : runs) {
            if (!bridged.isEmpty() && r[0] - bridged.get(bridged.size() - 1)[1] < minSil)
                bridged.get(bridged.size() - 1)[1] = r[1];
            else bridged.add(r.clone());
        }

        // 3. drop short sounds
        double minSnd = p.minSoundMs() / 1000.0;
        bridged.removeIf(r -> r[1] - r[0] < minSnd);

        // 4. pad, clamp, merge overlaps
        double pre = p.preMs() / 1000.0, post = p.postMs() / 1000.0;
        List<Region> out = new ArrayList<>();
        for (double[] r : bridged) {
            double s = Math.max(0, r[0] - pre), e = Math.min(fileSeconds, r[1] + post);
            if (!out.isEmpty() && s <= out.get(out.size() - 1).end()) {
                Region last = out.remove(out.size() - 1);
                out.add(new Region(last.start(), Math.max(last.end(), e)));
            } else {
                out.add(new Region(s, e));
            }
        }
        return out;
    }

    static double dbToLin(double db) { return Math.pow(10.0, db / 20.0); }

    /** Reads one sample as -1..1 from raw bytes, for every PCM layout javax.sound delivers. */
    private interface Decoder {
        float sample(byte[] b, int off);

        static Decoder of(AudioFormat f) throws UnsupportedAudioFileException {
            int bits = f.getSampleSizeInBits();
            boolean be = f.isBigEndian();
            AudioFormat.Encoding enc = f.getEncoding();
            if (enc.equals(AudioFormat.Encoding.PCM_FLOAT)) {
                if (bits == 32) return (b, o) -> Float.intBitsToFloat(int32(b, o, be));
                if (bits == 64) return (b, o) -> (float) Double.longBitsToDouble(int64(b, o, be));
            } else if (enc.equals(AudioFormat.Encoding.PCM_SIGNED)) {
                switch (bits) {
                    case 8: return (b, o) -> b[o] / 128f;
                    case 16: return (b, o) -> (short) (be ? ((b[o] << 8) | (b[o + 1] & 0xff)) : ((b[o + 1] << 8) | (b[o] & 0xff))) / 32768f;
                    case 24: return (b, o) -> {
                        int v = be ? ((b[o] << 16) | ((b[o + 1] & 0xff) << 8) | (b[o + 2] & 0xff))
                                   : ((b[o + 2] << 16) | ((b[o + 1] & 0xff) << 8) | (b[o] & 0xff));
                        return v / 8388608f;
                    };
                    case 32: return (b, o) -> int32(b, o, be) / 2147483648f;
                    default: break;
                }
            } else if (enc.equals(AudioFormat.Encoding.PCM_UNSIGNED) && bits == 8) {
                return (b, o) -> ((b[o] & 0xff) - 128) / 128f;
            }
            throw new UnsupportedAudioFileException("unsupported sample format: " + f);
        }

        private static int int32(byte[] b, int o, boolean be) {
            return be ? ((b[o] << 24) | ((b[o + 1] & 0xff) << 16) | ((b[o + 2] & 0xff) << 8) | (b[o + 3] & 0xff))
                      : ((b[o + 3] << 24) | ((b[o + 2] & 0xff) << 16) | ((b[o + 1] & 0xff) << 8) | (b[o] & 0xff));
        }

        private static long int64(byte[] b, int o, boolean be) {
            long v = 0;
            for (int i = 0; i < 8; i++) v |= (b[o + (be ? 7 - i : i)] & 0xffL) << (8 * i);
            return v;
        }
    }
}
