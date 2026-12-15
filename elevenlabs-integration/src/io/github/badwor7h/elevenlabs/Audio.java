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

    /** How much ElevenLabs takes in one request, and how to say it. */
    record Limit(double seconds, long bytes, String time, String size) { }

    static final Limit VOICE_CHANGER = new Limit(MAX_SECONDS, MAX_BYTES, "5 minutes", "50 MB");
    /**
     * Voice Isolator: ElevenLabs takes files up to 500 MB and 1 hour (docs, 2026-12). The mod reads a
     * clip's audio into memory inside Bitwig, so it stops at 20 minutes a clip.
     */
    static final Limit ISOLATOR = new Limit(20 * 60, 500L * 1024 * 1024, "20 minutes", "500 MB");
    static final float RATE = 44100f;

    /** What will be uploaded: the file, its length in seconds, and whether it is the clip's part only. */
    record Upload(Path file, double seconds, boolean trimmed, String note) { }

    private Audio() { }

    static boolean readable(File f) {
        String n = f.getName().toLowerCase();
        return n.endsWith(".wav") || n.endsWith(".wave") || n.endsWith(".aif") || n.endsWith(".aiff");
    }

    /**
     * Audio Java can read, for the part of {@code source} from {@code fromSec} to {@code toSec}:
     * {@code file} starts {@code offset} seconds into the source, which is {@code total} seconds long
     * (NaN when unknown).
     */
    record Decoded(File file, double offset, double total, String how) { }

    /** A decoder's output: interleaved float frames from a seekable source. */
    interface Frames extends AutoCloseable {
        int channels();
        int rate();
        /** Frames in the source, or a negative number when it doesn't say. */
        long frames();
        /** Moves to {@code frame}; false when this source can't seek. */
        boolean seek(long frame) throws Exception;
        /** Reads up to {@code count} frames into {@code buf}; 0 or less at the end. */
        int read(float[] buf, int count) throws Exception;
        @Override void close();
    }

    /**
     * The file itself when Java reads it (WAV, AIFF). Otherwise only the needed stretch, decoded by
     * Bitwig's own decoders (OGG, Opus, MP3, FLAC, M4A… whatever Bitwig plays, timed as Bitwig plays
     * it), or failing that the whole file as a 16-bit WAV made with macOS's afconvert or with ffmpeg
     * when installed. Throws when none can read it.
     */
    static Decoded decoded(File source, Path dir, double fromSec, double toSec) throws Exception {
        if (readable(source)) return new Decoded(source, 0, Double.NaN, "as is");
        StringBuilder why = new StringBuilder();
        try {
            Decoded d = bitwigDecode(source, dir, fromSec, toSec, why);
            if (d != null) return d;
        } catch (Throwable t) {
            why.append("Bitwig: ").append(t).append("; ");
        }
        File whole = external(source, dir, why);
        if (whole != null) return new Decoded(whole, 0, Double.NaN, "whole file");
        VoiceChanger.log("couldn't decode " + source + ": " + why);
        throw new IllegalStateException("couldn't read this " + ext(source) + " file to cut out the clip's part. Bounce the clip to WAV first.");
    }

    /** Stands in for Bitwig's decoders in the offline tests. */
    static java.util.function.Function<File, Frames> framesForTest;

    /** Bitwig's own decoder for this file, opened, or null outside Bitwig or when none takes it. */
    static Frames bitwigFrames(File source, StringBuilder why) throws Exception {
        if (framesForTest != null) return framesForTest.apply(source);
        Class<?> m, r;
        try {
            ClassLoader cl = Audio.class.getClassLoader();
            m = Class.forName("com.bitwig.samplefile.NativeAudioDecoderMethod", true, cl);
            r = Class.forName("com.bitwig.samplefile.NativeAudioFrameReader", false, cl);
        } catch (Throwable t) {
            why.append("Bitwig's decoders not found (").append(t.getClass().getSimpleName()).append("); ");
            return null;
        }
        // the JNI entry points: their names can't be obfuscated, but they are private, so opened here
        long[] ptrs = (long[]) jni(m, "getAllDecoderPointers").invoke(null);
        java.lang.reflect.Method supports = jni(m, "supportsFileName", long.class, String.class);
        java.lang.reflect.Method name = jni(m, "getName", long.class);
        java.lang.reflect.Method open = jni(m, "open", long.class, String.class, long.class);
        java.lang.reflect.Method channels = jni(r, "getChannelCount", long.class);
        java.lang.reflect.Method rate = jni(r, "getSampleRate", long.class);
        java.lang.reflect.Method count = jni(r, "getFrameCount", long.class);
        java.lang.reflect.Method canSeek = jni(r, "supportsSeek", long.class);
        java.lang.reflect.Method seek = jni(r, "seekToFrame", long.class, long.class);
        java.lang.reflect.Method read = jni(r, "readAsManyInterleavedFloatFramesAsPossible", long.class, float[].class, int.class, int.class);
        java.lang.reflect.Method close = jni(r, "close", long.class);
        String file = source.getName();
        for (long ptr : ptrs) {
            String dn = String.valueOf(name.invoke(null, ptr));
            if (!(boolean) supports.invoke(null, ptr, file) && !(boolean) supports.invoke(null, ptr, file.toLowerCase())) continue;
            long h;
            try {
                h = (long) open.invoke(null, ptr, source.getAbsolutePath(), 0L);
            } catch (java.lang.reflect.InvocationTargetException e) {
                why.append("Bitwig ").append(dn).append(": ").append(e.getCause()).append("; ");
                continue;
            }
            if (h == 0) {
                why.append("Bitwig ").append(dn).append(": not opened; ");
                continue;
            }
            final long hh = h;
            final int ch = (int) channels.invoke(null, h), sr = (int) rate.invoke(null, h);
            final long n = (long) count.invoke(null, h);
            final boolean seeks = (boolean) canSeek.invoke(null, h);
            return new Frames() {
                boolean closed;
                public int channels() { return ch; }
                public int rate() { return sr; }
                public long frames() { return n; }
                public String toString() { return "Bitwig's " + dn + " decoder"; }
                public boolean seek(long f) throws Exception {
                    if (!seeks) return false;
                    seek.invoke(null, hh, f);
                    return true;
                }
                public int read(float[] buf, int k) throws Exception {
                    return (int) read.invoke(null, hh, buf, 0, k);
                }
                public void close() {
                    if (closed) return;
                    closed = true;
                    try { close.invoke(null, hh); } catch (Throwable t) { VoiceChanger.log("decoder close", t); }
                }
            };
        }
        why.append("no Bitwig decoder for ").append(file).append("; ");
        return null;
    }

    private static java.lang.reflect.Method jni(Class<?> c, String name, Class<?>... args) throws Exception {
        java.lang.reflect.Method m = c.getDeclaredMethod(name, args);
        m.setAccessible(true);
        return m;
    }

    private static Decoded bitwigDecode(File source, Path dir, double fromSec, double toSec, StringBuilder why) throws Exception {
        Frames f = bitwigFrames(source, why);
        if (f == null) return null;
        try (f) {
            Path out = dir.resolve("decoded-" + Integer.toHexString(source.getAbsolutePath().hashCode())
                + "-" + System.nanoTime() + ".wav");
            long t0 = System.currentTimeMillis();
            Decoded d = rangeToWav(f, out, fromSec, toSec);
            VoiceChanger.log(String.format("decoded %s with %s in %d ms: %.3f s from %.3f s, %d ch %d Hz (file %.3f s)",
                source.getName(), f, System.currentTimeMillis() - t0, seconds(out), d.offset(), f.channels(), f.rate(), d.total()));
            return d;
        }
    }

    /**
     * Writes frames from just before {@code fromSec} to just after {@code toSec} (to the end when
     * {@code toSec} isn't finite) of {@code f} as a 16-bit WAV, seeking when it can.
     */
    static Decoded rangeToWav(Frames f, Path out, double fromSec, double toSec) throws Exception {
        int ch = f.channels(), rate = f.rate();
        if (ch <= 0 || rate <= 0) throw new IOException("decoder gave " + ch + " channels at " + rate + " Hz");
        long total = f.frames();
        long start = Double.isFinite(fromSec) ? Math.max(0, (long) Math.floor(fromSec * rate)) : 0;
        long end = Double.isFinite(toSec) ? (long) Math.ceil(toSec * rate) + rate / 10 : Long.MAX_VALUE;
        if (total > 0) {
            end = Math.min(end, total);
            start = Math.min(start, total);
        }
        float[] buf = new float[8192 * ch];
        long at = 0;
        if (start > 0 && f.seek(start)) at = start;
        try (java.io.OutputStream o = new java.io.BufferedOutputStream(Files.newOutputStream(out), 1 << 16)) {
            o.write(new byte[44]);
            byte[] b = new byte[buf.length * 2];
            long written = 0;
            while (at < end) {
                int want = (int) Math.min(8192, end - at);
                int got = f.read(buf, want);
                if (got <= 0) break;
                int skip = (int) Math.max(0, Math.min(got, start - at)); // a source that can't seek: drop what comes before
                int k = 0;
                for (int i = skip * ch; i < got * ch; i++) {
                    float v = buf[i];
                    int s = Float.isNaN(v) ? 0 : Math.round(Math.max(-1f, Math.min(1f, v)) * 32767f);
                    b[k++] = (byte) s;
                    b[k++] = (byte) (s >> 8);
                }
                o.write(b, 0, k);
                written += k;
                at += got;
            }
            if (written > 0xFFFFFFFFL - 44) throw new IOException("the decoded part is over 4 GB");
            o.flush();
            o.close();
            try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(out.toFile(), "rw")) {
                java.nio.ByteBuffer h = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                h.put("RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt((int) (36 + written))
                    .put("WAVEfmt ".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(16)
                    .putShort((short) 1).putShort((short) ch).putInt(rate).putInt(rate * ch * 2)
                    .putShort((short) (ch * 2)).putShort((short) 16)
                    .put("data".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt((int) written);
                raf.write(h.array());
            }
            if (written == 0) throw new IOException("the decoder gave no audio from " + start + " (of " + total + " frames)");
        }
        return new Decoded(out.toFile(), start / (double) rate, total > 0 ? total / (double) rate : Double.NaN, String.valueOf(f));
    }

    /** The whole file as a 16-bit WAV in {@code dir}, by afconvert or ffmpeg (once per folder), or null. */
    private static File external(File source, Path dir, StringBuilder why) throws Exception {
        Path out = dir.resolve("decoded-" + Integer.toHexString(source.getAbsolutePath().hashCode()) + ".wav");
        if (Files.isRegularFile(out) && Files.size(out) > 44) return out.toFile();
        String in = source.getAbsolutePath();
        List<List<String>> tries = new java.util.ArrayList<>();
        tries.add(List.of("/usr/bin/afconvert", "-f", "WAVE", "-d", "LEI16", in, out.toString()));
        for (String ff : new String[] {"/opt/homebrew/bin/ffmpeg", "/usr/local/bin/ffmpeg", "/usr/bin/ffmpeg"})
            if (new File(ff).canExecute()) {
                tries.add(List.of(ff, "-nostdin", "-v", "error", "-y", "-i", in, "-vn", "-acodec", "pcm_s16le", out.toString()));
                break;
            }
        for (List<String> cmd : tries) {
            if (!new File(cmd.get(0)).canExecute()) continue;
            Files.deleteIfExists(out);
            long t0 = System.currentTimeMillis();
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            byte[] said;
            try (InputStream o = p.getInputStream()) {
                said = o.readAllBytes(); // until the tool exits (its output is small)
            }
            boolean done = p.waitFor(10, java.util.concurrent.TimeUnit.MINUTES);
            if (!done) p.destroyForcibly();
            String text = new String(said, java.nio.charset.StandardCharsets.UTF_8).strip();
            if (done && p.exitValue() == 0 && Files.isRegularFile(out) && Files.size(out) > 44) {
                try (AudioInputStream check = AudioSystem.getAudioInputStream(out.toFile())) {
                    VoiceChanger.log(String.format("decoded %s with %s in %d ms: %.3f s, %s", source.getName(),
                        new File(cmd.get(0)).getName(), System.currentTimeMillis() - t0,
                        check.getFrameLength() / (double) check.getFormat().getFrameRate(), check.getFormat()));
                    return out.toFile();
                } catch (Exception e) {
                    why.append(new File(cmd.get(0)).getName()).append(": unreadable result ").append(e.getMessage()).append("; ");
                    Files.deleteIfExists(out);
                    continue;
                }
            }
            why.append(new File(cmd.get(0)).getName()).append(done ? " exit " + p.exitValue() : " timed out")
                .append(text.isEmpty() ? "" : " (" + (text.length() > 200 ? text.substring(0, 200) : text) + ")").append("; ");
        }
        Files.deleteIfExists(out);
        return null;
    }

    static Upload prepare(File source, double fromSec, double toSec, Path dir) throws Exception {
        return prepare(source, fromSec, toSec, dir, VOICE_CHANGER);
    }

    static Upload prepare(File source, double fromSec, double toSec, Path dir, Limit limit) throws Exception {
        // OGG, MP3, FLAC, M4A…: only the clip's stretch is decoded (1.1.1 and older sent the whole
        // file, and a slice of a long recording came back as the whole recording)
        Decoded d = decoded(source, dir, fromSec, toSec);
        double off = d.offset();
        try (AudioInputStream in = AudioSystem.getAudioInputStream(d.file())) {
            AudioFormat f = in.getFormat();
            float rate = f.getSampleRate();
            long totalFrames = in.getFrameLength();
            double partEnd = off + totalFrames / (double) rate; // where the decoded part ends in the source
            double fileSeconds = Double.isFinite(d.total()) ? d.total() : partEnd;
            double from = Double.isFinite(fromSec) ? Math.max(off, fromSec) : off;
            double to = Double.isFinite(toSec) && toSec > from ? Math.min(toSec, partEnd) : partEnd;
            if (to - from > limit.seconds() + 0.01)
                throw new IllegalStateException(String.format("the clip is %.0f s long; ElevenLabs takes up to %s at a time", to - from, limit.time()));
            if (to - from < 0.05) throw new IllegalStateException("the clip is too short");
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, f.getChannels(),
                f.getChannels() * 2, rate, false);
            try (AudioInputStream p = AudioSystem.getAudioInputStream(pcm, in)) {
                int ch = pcm.getChannels();
                long skipFrames = Math.round((from - off) * rate);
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
                if (Files.size(wav) > limit.bytes()) throw new IllegalStateException("the audio is over " + limit.size() + ", ElevenLabs' limit");
                boolean trimmed = from > 0.0005 || to < fileSeconds - 0.0005;
                return new Upload(wav, (out.length / 2.0) / outRate, trimmed,
                    String.format("%.3f–%.3f s of %.3f s (%s), %d ch %.0f Hz → mono %.0f Hz", from, to, fileSeconds, d.how(), ch, rate, outRate));
            }
        }
    }

    /**
     * The clip's audio as it plays: one stretch of the file, or for a clip of rearranged pieces of
     * one file, the pieces in play order with silence for the gaps between them.
     */
    static Upload prepare(Clip clip, Path dir) throws Exception {
        return prepare(clip, dir, VOICE_CHANGER);
    }

    static Upload prepare(Clip clip, Path dir, Limit limit) throws Exception {
        double total = clip.seconds();
        if (total > limit.seconds() + 0.01)
            throw new IllegalStateException(String.format("the clip is %.0f s long; ElevenLabs takes up to %s at a time", total, limit.time()));
        if (clip.continuous()) return prepare(clip.source(), clip.fromSec(), clip.toSec(), dir, limit);
        Decoded d = decoded(clip.source(), dir, clip.fromSec(), clip.toSec());
        double off = d.offset();
        try (AudioInputStream in = AudioSystem.getAudioInputStream(d.file())) {
            AudioFormat f = in.getFormat();
            float rate = f.getSampleRate();
            double partEnd = off + in.getFrameLength() / (double) rate;
            double from = Math.max(off, clip.fromSec()), to = Math.min(clip.toSec(), partEnd);
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, f.getChannels(), f.getChannels() * 2, rate, false);
            byte[] mono;
            try (AudioInputStream p = AudioSystem.getAudioInputStream(pcm, in)) {
                int ch = pcm.getChannels();
                skipFully(p, Math.round((from - off) * rate) * ch * 2L);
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
            if (Files.size(wav) > limit.bytes()) throw new IllegalStateException("the audio is over " + limit.size() + ", ElevenLabs' limit");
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
