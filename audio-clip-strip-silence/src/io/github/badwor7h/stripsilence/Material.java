package io.github.badwor7h.stripsilence;

import io.github.badwor7h.stripsilence.Plan.Pass;
import io.github.badwor7h.stripsilence.Plan.Piece;
import io.github.badwor7h.stripsilence.Plan.Span;
import io.github.badwor7h.stripsilence.SilenceDetector.Envelope;
import io.github.badwor7h.stripsilence.SilenceDetector.Params;
import io.github.badwor7h.stripsilence.SilenceDetector.Region;

import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleUnaryOperator;

/**
 * The selected audio, as the popup's chart shows it and as the edit cuts it: both ask the same
 * methods, so what the chart shows is what OK does. No Bitwig classes (tested offline).
 */
final class Material {
    /** A region of a clip: the content beats it covers and the file seconds they play. */
    record Part(double contentStart, double contentEnd, double fileStart, double fileEnd, File file) { }

    /** A clip on the timeline (beats). Only from..to is worked on: the whole clip, or its clicked part. */
    record Clip(double start, double end, List<Pass> passes, List<Part> parts, double from, double to) {
        double length() { return Math.max(0, to - from); }
    }

    /** What some settings would remove. Seconds are as heard, at the project's tempo. */
    record Summary(int silentParts, double removedSeconds, double totalSeconds) { }

    final List<Clip> clips;
    private final DoubleUnaryOperator seconds; // timeline beats to seconds
    private final double minBeats;
    private final Map<File, Object> files = new ConcurrentHashMap<>(); // an Envelope, or why it can't be read: a Format or a String
    private volatile boolean loaded;

    Material(List<Clip> clips, DoubleUnaryOperator seconds, double minBeats) {
        this.clips = clips;
        this.seconds = seconds;
        this.minBeats = minBeats;
    }

    // ---------------------------------------------------------------- reading

    /** Reads every file's levels; returns at once when that's done already. Safe from any thread. */
    void load() {
        if (loaded) return;
        for (Clip c : clips) for (Part p : c.parts()) read(p.file());
        loaded = true;
    }

    boolean loaded() { return loaded; }

    /** Finds the files that can't be read, from their headers alone: quick enough before the popup opens. */
    void check() {
        for (Clip c : clips) for (Part p : c.parts()) {
            if (files.containsKey(p.file())) continue;
            try {
                SilenceDetector.check(p.file());
            } catch (Throwable t) {
                read(p.file()); // fails the same way, and is remembered
            }
        }
    }

    /** The clips in a format that can't be read, though Bitwig plays it: bouncing them to WAV helps. */
    List<Integer> bounceable() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < clips.size(); i++)
            for (Part p : clips.get(i).parts()) if (files.get(p.file()) instanceof Format) { out.add(i); break; }
        return out;
    }

    /** The formats of those clips: "MP3", "FLAC, MP3". */
    String formats() {
        Set<String> out = new java.util.TreeSet<>();
        for (Object o : files.values()) if (o instanceof Format f) out.add(f.name());
        return String.join(", ", out);
    }

    /** An audio format only Bitwig reads. */
    private record Format(String name) {
        @Override public String toString() { return name + " (WAV and AIFF only)"; }
    }

    private Object read(File f) {
        return files.computeIfAbsent(f, k -> {
            try {
                return SilenceDetector.envelope(k);
            } catch (UnsupportedAudioFileException e) {
                String n = k.getName();
                return new Format(n.contains(".") ? n.substring(n.lastIndexOf('.') + 1).toUpperCase(java.util.Locale.ROOT) : n);
            } catch (Throwable t) {
                return k.getName();
            }
        });
    }

    private Envelope envelope(File f) {
        return read(f) instanceof Envelope e ? e : null;
    }

    /** What couldn't be read, in words; empty if everything could. */
    Collection<String> unreadable() {
        Set<String> out = new LinkedHashSet<>();
        for (Object o : files.values()) if (!(o instanceof Envelope)) out.add(o.toString());
        return out;
    }

    boolean anyReadable() {
        for (Object o : files.values()) if (o instanceof Envelope) return true;
        return false;
    }

    // ---------------------------------------------------------------- what gets removed

    /** Each clip's silent spans, in timeline beats. Audio that can't be read is never silent. */
    List<List<Span>> silent(Params p) {
        Map<File, List<Region>> kept = new java.util.HashMap<>();
        List<List<Span>> out = new ArrayList<>();
        for (Clip c : clips) {
            List<Piece> pieces = new ArrayList<>();
            boolean readable = false;
            for (Part part : c.parts()) {
                Envelope e = envelope(part.file());
                if (e != null) readable = true;
                List<Region> keep = e == null ? List.of(new Region(part.fileStart(), part.fileEnd()))
                    : kept.computeIfAbsent(part.file(), f -> detect(f, e, p));
                pieces.add(new Piece(part.contentStart(), part.contentEnd(), part.fileStart(), part.fileEnd(), keep));
            }
            List<Span> spans = new ArrayList<>();
            if (readable) for (Span s : Plan.silent(c.passes(), pieces, minBeats)) {
                double a = Math.max(s.start(), c.from()), b = Math.min(s.end(), c.to());
                if (b - a >= minBeats) spans.add(new Span(a, b));
            }
            out.add(spans);
        }
        return out;
    }

    private record Grouped(double windowMs, float[] peaks) { }
    private final Map<File, Grouped> grouped = new ConcurrentHashMap<>(); // kept while the other settings change

    private List<Region> detect(File f, Envelope e, Params p) {
        int group = SilenceDetector.group(e, p.windowMs());
        Grouped g = grouped.get(f);
        if (g == null || g.windowMs() != p.windowMs())
            grouped.put(f, g = new Grouped(p.windowMs(), SilenceDetector.grouped(e.peaks(), group)));
        return SilenceDetector.detect(e, g.peaks(), group, p).keep();
    }

    Summary summary(List<List<Span>> silent) {
        int n = 0;
        double removed = 0, total = 0;
        for (int i = 0; i < clips.size(); i++) {
            Clip c = clips.get(i);
            total += seconds.applyAsDouble(c.to()) - seconds.applyAsDouble(c.from());
            for (Span s : silent.get(i)) {
                n++;
                removed += seconds.applyAsDouble(s.end()) - seconds.applyAsDouble(s.start());
            }
        }
        return new Summary(n, removed, total);
    }

    // ---------------------------------------------------------------- the chart: the clips side by side

    private double total() {
        double t = 0;
        for (Clip c : clips) t += c.length();
        return t;
    }

    /** Where each clip after the first begins, 0 to 1 across the chart. */
    double[] borders() {
        double total = total(), at = 0;
        double[] out = new double[Math.max(0, clips.size() - 1)];
        for (int i = 0; i < out.length; i++) out[i] = (at += clips.get(i).length()) / Math.max(1e-9, total);
        return out;
    }

    /** The highest level in each of {@code columns} equal steps across the chart, linear 0 to 1. */
    float[] levels(int columns) {
        float[] out = new float[Math.max(1, columns)];
        double perBeat = out.length / Math.max(1e-9, total()), left = 0;
        for (Clip c : clips) {
            for (Pass pass : c.passes()) for (Part part : c.parts()) {
                Envelope e = envelope(part.file());
                double len = part.contentEnd() - part.contentStart();
                if (e == null || !(len > 0)) continue;
                double shift = pass.arrStart() - pass.contentStart(); // content beat + shift = timeline beat
                double a = Math.max(Math.max(pass.arrStart(), c.from()), part.contentStart() + shift);
                double b = Math.min(Math.min(pass.arrEnd(), c.to()), part.contentEnd() + shift);
                if (!(b > a)) continue;
                double perContent = (part.fileEnd() - part.fileStart()) / len;
                double x0 = left + (a - c.from()) * perBeat, x1 = left + (b - c.from()) * perBeat;
                for (int x = Math.max(0, (int) x0); x < Math.min(out.length, Math.ceil(x1)); x++) {
                    double ta = Math.max(a, c.from() + (x - left) / perBeat), tb = Math.min(b, c.from() + (x + 1 - left) / perBeat);
                    double fa = part.fileStart() + (ta - shift - part.contentStart()) * perContent;
                    double fb = part.fileStart() + (tb - shift - part.contentStart()) * perContent;
                    int i0 = Math.max(0, (int) (fa / e.step())), i1 = Math.min(e.peaks().length, Math.max(i0 + 1, (int) Math.ceil(fb / e.step())));
                    for (int i = i0; i < i1; i++) if (e.peaks()[i] > out[x]) out[x] = e.peaks()[i];
                }
            }
            left += c.length() * perBeat;
        }
        return out;
    }

    /** Which of the chart's columns are removed: those that are silent for more than half their width. */
    boolean[] removed(List<List<Span>> silent, int columns) {
        double[] share = new double[Math.max(1, columns)];
        double perBeat = share.length / Math.max(1e-9, total()), left = 0;
        for (int i = 0; i < clips.size(); i++) {
            Clip c = clips.get(i);
            for (Span s : silent.get(i)) {
                double x0 = left + (s.start() - c.from()) * perBeat, x1 = left + (s.end() - c.from()) * perBeat;
                for (int x = Math.max(0, (int) x0); x < Math.min(share.length, Math.ceil(x1)); x++)
                    share[x] += Math.min(x + 1, x1) - Math.max(x, x0);
            }
            left += c.length() * perBeat;
        }
        boolean[] out = new boolean[share.length];
        for (int x = 0; x < out.length; x++) out[x] = share[x] > 0.5;
        return out;
    }

    // ---------------------------------------------------------------- Auto

    private static final double FLOOR = -96;
    private static final int AUTO_WINDOW = 10; // ms

    static double db(double linear) {
        return linear <= 0 ? FLOOR : Math.max(FLOOR, 20 * Math.log10(linear));
    }

    /**
     * Settings measured from the audio itself; null when there is nothing to measure.
     * <ul>
     *   <li>Silent below: a little above the noise in the quiet parts (the lowest level the audio
     *       settles at), but always well under the sound.</li>
     *   <li>Min silence: between the short gaps and the long pauses, where the gap lengths jump most.</li>
     *   <li>Keep after: how long the sounds take to fade into the noise.</li>
     * </ul>
     */
    Params auto() {
        List<double[]> runs = new ArrayList<>(); // the levels of each used stretch of audio, in dB
        Set<String> seen = new java.util.HashSet<>();
        for (Clip c : clips) for (Part p : c.parts()) {
            Envelope e = envelope(p.file());
            if (e == null || !seen.add(p.file() + "|" + p.fileStart() + "|" + p.fileEnd())) continue;
            float[] g = SilenceDetector.grouped(e.peaks(), AUTO_WINDOW);
            double step = e.step() * AUTO_WINDOW;
            int a = Math.max(0, (int) (p.fileStart() / step)), b = Math.min(g.length, (int) Math.ceil(p.fileEnd() / step));
            if (b <= a) continue;
            double[] run = new double[b - a];
            for (int i = a; i < b; i++) run[i - a] = db(g[i]);
            runs.add(run);
        }
        int bins = (int) -FLOOR + 1;
        double[] raw = new double[bins];
        int n = 0;
        for (double[] r : runs) for (double v : r) { raw[(int) Math.round(v - FLOOR)]++; n++; }
        if (n == 0) return null;
        // the level the sound itself reaches: the loudest tenth begins here
        int sound = bins - 1;
        for (double above = 0; sound > 0 && (above += raw[sound]) < n * 0.1; ) sound--;
        if (sound + FLOOR <= -84) return null; // silent throughout
        double[] h = new double[bins]; // smoothed over 5 dB
        for (int i = 0; i < bins; i++) for (int k = -2; k <= 2; k++) if (i + k >= 0 && i + k < bins) h[i] += raw[i + k] / 5;
        // the noise: the lowest level that holds a real share of the time, climbing to its peak
        int noise = 0;
        double under = 0;
        while (noise < bins - 1 && (under += raw[noise]) < n * 0.02) noise++;
        while (noise < bins - 1 && h[noise + 1] >= h[noise] && h[noise] > 0) noise++;
        int edge = noise; // its upper edge
        while (edge < bins - 1 && h[edge] > h[noise] * 0.15) edge++;
        double threshold = Math.min(Math.max(edge + FLOOR + 8, -60), Math.min(sound + FLOOR - 15, -20));
        threshold = Math.max(-84, Math.round(threshold * 2) / 2.0);

        List<Double> gaps = new ArrayList<>(), tails = new ArrayList<>(); // ms
        for (double[] r : runs) {
            int from = -1;
            boolean on = false;
            for (int i = 0; i < r.length; i++) {
                if (!on && r[i] >= threshold) {
                    if (from >= 0) gaps.add((i - from) * (double) AUTO_WINDOW);
                    on = true;
                } else if (on && r[i] < threshold - 6) {
                    on = false;
                    from = i;
                    int t = i;
                    while (t < r.length && t - i < 60 && r[t] > edge + FLOOR && r[t] < threshold) t++;
                    tails.add((t - i) * (double) AUTO_WINDOW);
                }
            }
        }
        gaps.removeIf(g -> g < 30);
        java.util.Collections.sort(gaps);
        java.util.Collections.sort(tails);
        double minSilence = 250, jump = 2;
        for (int i = 1; i < gaps.size(); i++) {
            double lo = gaps.get(i - 1), hi = gaps.get(i);
            if (hi / lo > jump && lo <= 1000 && hi >= 150) {
                jump = hi / lo;
                minSilence = Math.sqrt(lo * hi);
            }
        }
        minSilence = Math.max(100, Math.min(1000, Math.round(minSilence / 10) * 10.0));
        double tail = tails.isEmpty() ? 100 : tails.get((int) (tails.size() * 0.75)) + 30;
        double post = Math.max(50, Math.min(400, Math.round(tail / 10) * 10.0));
        return new Params(threshold, 6, minSilence, 20, 10, post, AUTO_WINDOW);
    }
}
