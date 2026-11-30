package io.github.badwor7h.elevenlabs;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.List;
import java.nio.file.Path;

/** The audio sent to and received from ElevenLabs. Pure Java (javax.sound.sampled); tested offline. */
final class Audio {
    static final double MAX_SECONDS = 5 * 60; // the Voice Changer's limit per request
    static final long MAX_BYTES = 50L * 1024 * 1024;
    static final float RATE = 44100f;

    /** What will be uploaded: the file, its length in seconds, and whether it is the clip's part only. */
    record Upload(Path file, double seconds, boolean trimmed, String note) { }

    private Audio() { }

    static boolean readable(File f) {
        String n = f.getName().toLowerCase();
        return n.endsWith(".wav") || n.endsWith(".wave") || n.endsWith(".aif") || n.endsWith(".aiff");
    }

    /**
     * The part of {@code source} from {@code fromSec} to {@code toSec}, as a mono 16-bit WAV in {@code dir}
     * (44.1 kHz when Java can convert the rate). WAV and AIFF only; other files go as they are.
     */
    static Upload prepare(File source, double fromSec, double toSec, Path dir) throws Exception {
        if (!readable(source)) {
            long size = source.length();
            if (size > MAX_BYTES) throw new IllegalStateException("the file is over 50 MB, ElevenLabs' limit");
            return new Upload(source.toPath(), Double.NaN, false, "sent the whole " + ext(source) + " file");
        }
        try (AudioInputStream in = AudioSystem.getAudioInputStream(source)) {
            AudioFormat f = in.getFormat();
            float rate = f.getSampleRate();
            long totalFrames = in.getFrameLength();
            double fileSeconds = totalFrames / (double) rate;
            double from = Double.isFinite(fromSec) ? Math.max(0, fromSec) : 0;
            double to = Double.isFinite(toSec) && toSec > from ? Math.min(toSec, fileSeconds) : fileSeconds;
            if (to - from > MAX_SECONDS + 0.01)
                throw new IllegalStateException(String.format("the clip is %.0f s long; ElevenLabs takes up to 5 minutes at a time", to - from));
            if (to - from < 0.05) throw new IllegalStateException("the clip is too short");
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, f.getChannels(),
                f.getChannels() * 2, rate, false);
            try (AudioInputStream p = AudioSystem.getAudioInputStream(pcm, in)) {
                int ch = pcm.getChannels();
                long skipFrames = Math.round(from * rate);
                long frames = Math.round((to - from) * rate);
                skipFully(p, skipFrames * ch * 2L);
                byte[] buf = readFully(p, frames * ch * 2L);
                byte[] mono = toMono(buf, ch);
                byte[] out = mono;
                float outRate = rate;
                if (Math.abs(rate - RATE) > 1) {
                    try {
                        out = resample(mono, rate, RATE);
                        outRate = RATE;
                    } catch (Exception e) {
                        VoiceChanger.log("rate " + rate + " kept: " + e);
                    }
                }
                Path wav = dir.resolve("upload.wav");
                writeWav(out, outRate, wav);
                if (Files.size(wav) > MAX_BYTES) throw new IllegalStateException("the audio is over 50 MB, ElevenLabs' limit");
                boolean trimmed = from > 0.0005 || to < fileSeconds - 0.0005;
                return new Upload(wav, (out.length / 2.0) / outRate, trimmed,
                    String.format("%.3f–%.3f s of %.3f s, %d ch %.0f Hz → mono %.0f Hz", from, to, fileSeconds, ch, rate, outRate));
            }
        }
    }

    /**
     * The clip's audio as it plays: one stretch of the file, or for a clip of rearranged pieces of
     * one file, the pieces in play order with silence for the gaps between them.
     */
    static Upload prepare(Clip clip, Path dir) throws Exception {
        if (clip.continuous() || !readable(clip.source())) return prepare(clip.source(), clip.fromSec(), clip.toSec(), dir);
        double total = clip.seconds();
        if (total > MAX_SECONDS + 0.01)
            throw new IllegalStateException(String.format("the clip is %.0f s long; ElevenLabs takes up to 5 minutes at a time", total));
        try (AudioInputStream in = AudioSystem.getAudioInputStream(clip.source())) {
            AudioFormat f = in.getFormat();
            float rate = f.getSampleRate();
            double fileSeconds = in.getFrameLength() / (double) rate;
            double from = Math.max(0, clip.fromSec()), to = Math.min(clip.toSec(), fileSeconds);
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, f.getChannels(), f.getChannels() * 2, rate, false);
            byte[] mono;
            try (AudioInputStream p = AudioSystem.getAudioInputStream(pcm, in)) {
                int ch = pcm.getChannels();
                skipFully(p, Math.round(from * rate) * ch * 2L);
                mono = toMono(readFully(p, Math.round((to - from) * rate) * ch * 2L), ch);
            }
            long base = Math.round(from * rate);
            ByteArrayOutputStream joined = new ByteArrayOutputStream();
            StringBuilder note = new StringBuilder();
            List<Clip.Seg> segs = clip.segs();
            for (int i = 0; i < segs.size(); i++) {
                Clip.Seg g = segs.get(i);
                long a = Math.max(0, Math.round(g.fileFrom() * rate) - base), b = Math.min(mono.length / 2, Math.round(g.fileTo() * rate) - base);
                if (b > a) joined.write(mono, (int) (a * 2), (int) ((b - a) * 2));
                note.append(String.format(" %.3f–%.3f s", g.fileFrom(), g.fileTo()));
                if (i + 1 < segs.size()) {
                    long gap = Math.round(Clip.gapSeconds(g, segs.get(i + 1)) * rate);
                    if (gap > 0) {
                        joined.write(new byte[(int) (gap * 2)]);
                        note.append(String.format(" +%.3f s silence", gap / (double) rate));
                    }
                }
            }
            byte[] out = joined.toByteArray();
            float outRate = rate;
            if (Math.abs(rate - RATE) > 1) {
                try {
                    out = resample(out, rate, RATE);
                    outRate = RATE;
                } catch (Exception e) {
                    VoiceChanger.log("rate " + rate + " kept: " + e);
                }
            }
            Path wav = dir.resolve("upload.wav");
            writeWav(out, outRate, wav);
            if (Files.size(wav) > MAX_BYTES) throw new IllegalStateException("the audio is over 50 MB, ElevenLabs' limit");
            return new Upload(wav, (out.length / 2.0) / outRate, true,
                segs.size() + " pieces in play order:" + note + String.format(", %d ch %.0f Hz → mono %.0f Hz", pcm.getChannels(), rate, outRate));
        }
    }

    static byte[] toMono(byte[] pcm16le, int channels) {
        if (channels == 1) return pcm16le;
        int frames = pcm16le.length / (2 * channels);
        byte[] out = new byte[frames * 2];
        for (int i = 0; i < frames; i++) {
            int sum = 0;
            for (int c = 0; c < channels; c++) {
                int o = (i * channels + c) * 2;
                sum += (short) ((pcm16le[o] & 0xff) | (pcm16le[o + 1] << 8));
            }
            int v = Math.round(sum / (float) channels);
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }

    /** Mono 16-bit resampling through Java's own converter. */
    static byte[] resample(byte[] mono, float from, float to) throws IOException {
        AudioFormat src = new AudioFormat(from, 16, 1, true, false);
        AudioFormat dst = new AudioFormat(to, 16, 1, true, false);
        try (AudioInputStream a = new AudioInputStream(new ByteArrayInputStream(mono), src, mono.length / 2);
             AudioInputStream b = AudioSystem.getAudioInputStream(dst, a)) {
            return b.readAllBytes();
        }
    }

    /** Raw 16-bit little-endian mono PCM (ElevenLabs' pcm_44100) as a WAV file. */
    static void writeWav(byte[] pcm16leMono, float rate, Path out) throws IOException {
        AudioFormat f = new AudioFormat(rate, 16, 1, true, false);
        try (AudioInputStream a = new AudioInputStream(new ByteArrayInputStream(pcm16leMono), f, pcm16leMono.length / 2)) {
            AudioSystem.write(a, AudioFileFormat.Type.WAVE, out.toFile());
        }
    }

    /**
     * The result as a WAV file that Bitwig places exactly over the original clip:
     * <ul>
     * <li>exactly {@code seconds} long (ElevenLabs' result can be a few milliseconds longer or
     * shorter): cut, or padded with silence;</li>
     * </ul>
     */
    static void writeFittedWav(byte[] pcm16leMono, int rate, double seconds, Path out) throws IOException {
        long frames = Math.max(1, Math.round(seconds * rate));
        byte[] data = java.util.Arrays.copyOf(pcm16leMono, (int) Math.min(Integer.MAX_VALUE - 64, frames * 2));
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(12 + 24 + 8 + data.length).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(4 + 24 + 8 + data.length);
        b.put("WAVE".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        b.put("fmt ".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(16)
            .putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(data.length).put(data);
        Files.write(out, b.array());
    }

    /** The length in seconds of a WAV file, or NaN. */
    static double seconds(Path wav) {
        try (AudioInputStream a = AudioSystem.getAudioInputStream(wav.toFile())) {
            return a.getFrameLength() / (double) a.getFormat().getFrameRate();
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    private static void skipFully(InputStream in, long n) throws IOException {
        byte[] tmp = new byte[65536];
        while (n > 0) {
            int r = in.read(tmp, 0, (int) Math.min(tmp.length, n));
            if (r < 0) return;
            n -= r;
        }
    }

    private static byte[] readFully(InputStream in, long n) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream((int) Math.min(n, Integer.MAX_VALUE - 8));
        byte[] tmp = new byte[65536];
        while (n > 0) {
            int r = in.read(tmp, 0, (int) Math.min(tmp.length, n));
            if (r < 0) break;
            b.write(tmp, 0, r);
            n -= r;
        }
        byte[] out = b.toByteArray();
        return out.length % 2 == 0 ? out : java.util.Arrays.copyOf(out, out.length - 1);
    }

    static String ext(File f) {
        String n = f.getName();
        int d = n.lastIndexOf('.');
        return d > 0 ? n.substring(d + 1).toUpperCase() : "audio";
    }

    /** ElevenLabs' credits for this much audio: 1,000 per minute. */
    static long credits(double seconds) {
        return Math.round(Math.ceil(seconds) * 1000.0 / 60.0);
    }

    /** A file name without characters macOS and Windows refuse. */
    static String safeName(String s) {
        String t = s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").strip();
        if (t.length() > 80) t = t.substring(0, 80).strip();
        return t.isEmpty() ? "Voice" : t;
    }

    /**
     * A WAV file in memory (ElevenLabs' wav_* formats): reads its format and data chunks, sets the
     * RIFF and data sizes when they are placeholders (a streamed file can say 0 or 0xFFFFFFFF), and
     * returns its length in seconds, or NaN if it isn't a WAV it can read.
     */
    static double fixWavHeader(byte[] w) {
        try {
            if (w.length < 44 || w[0] != 'R' || w[1] != 'I' || w[2] != 'F' || w[3] != 'F') return Double.NaN;
            java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(w).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            int channels = 0, rate = 0, bits = 0;
            int p = 12;
            while (p + 8 <= w.length) {
                String id = new String(w, p, 4, java.nio.charset.StandardCharsets.US_ASCII);
                long size = b.getInt(p + 4) & 0xFFFFFFFFL;
                if (id.equals("fmt ")) {
                    channels = b.getShort(p + 10);
                    rate = b.getInt(p + 12);
                    bits = b.getShort(p + 22);
                } else if (id.equals("data")) {
                    long room = w.length - (p + 8);
                    if (size == 0 || size > room) {
                        size = room;
                        b.putInt(p + 4, (int) size);
                        b.putInt(4, w.length - 8);
                    }
                    if (channels <= 0 || rate <= 0 || bits <= 0) return Double.NaN;
                    return size / (double) (rate * channels * (bits / 8));
                }
                p += 8 + (int) Math.min(size + (size & 1), w.length);
            }
        } catch (Throwable t) {
            VoiceChanger.log("wav header not read", t);
        }
        return Double.NaN;
    }
}
