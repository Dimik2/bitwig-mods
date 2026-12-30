package io.github.badwor7h.stripsilence;

import io.github.badwor7h.stripsilence.SilenceDetector.Region;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure maths, no Bitwig classes (tested offline): which arranger beats of one clip are silent.
 *
 * <p>Bitwig's model:
 * <ul>
 *   <li>The clip (audio event) sits on the timeline from {@code start} to {@code end} (beats) and shows its
 *       content from {@code contentOffset}: arranger beat = start + (content beat - contentOffset).</li>
 *   <li>Its content holds regions. Each plays file seconds {@code fileStart..fileEnd} over content beats
 *       {@code contentStart..contentEnd}, linearly (the stretch).</li>
 * </ul>
 * Time with no region behind it (past the end of the file, before its start) plays nothing, so it is
 * silent too.
 */
final class Plan {
    /** A region of the clip: content beats and the file seconds they play. */
    public record Piece(double contentStart, double contentEnd, double fileStart, double fileEnd, List<Region> keep) { }

    /** One pass through the clip's content: arranger beats arrStart..arrEnd play content from contentStart on. */
    public record Pass(double arrStart, double arrEnd, double contentStart) { }

    /**
     * The clip's passes. Not looped: one pass from the play start. Looped: from the play start to the loop
     * end, then the loop region again and again (Bitwig's own rule, UFw's clip-time-to-content mapping).
     */
    public static List<Pass> passes(double start, double end, double playStart, boolean looping, double loopStart, double loopEnd) {
        List<Pass> out = new ArrayList<>();
        double len = loopEnd - loopStart;
        if (!looping || !(len > EPS)) {
            out.add(new Pass(start, end, playStart));
            return out;
        }
        double c = playStart;
        if (c >= loopEnd || c < loopStart) c = loopStart + (((c - loopStart) % len) + len) % len; // wrapped into the loop
        double x = start;
        double first = loopEnd - c;
        out.add(new Pass(x, Math.min(end, x + first), c));
        x += first;
        while (x < end - EPS) {
            out.add(new Pass(x, Math.min(end, x + len), loopStart));
            x += len;
        }
        return out;
    }

    /** Silent spans over several passes (a looped clip), merged and sorted. */
    public static List<Span> silent(List<Pass> passes, List<Piece> pieces, double minBeats) {
        List<Span> all = new ArrayList<>();
        for (Pass p : passes) all.addAll(silent(p.arrStart(), p.arrEnd(), p.contentStart(), pieces, 0));
        all.sort((x, y) -> Double.compare(x.start(), y.start()));
        List<Span> merged = new ArrayList<>();
        for (Span s : all) {
            if (!merged.isEmpty() && s.start() <= merged.get(merged.size() - 1).end() + EPS) {
                Span last = merged.remove(merged.size() - 1);
                merged.add(new Span(last.start(), Math.max(last.end(), s.end())));
            } else merged.add(s);
        }
        merged.removeIf(s -> s.length() < minBeats);
        return merged;
    }

    /** A silent span on the timeline, in arranger beats. */
    public record Span(double start, double end) {
        public double length() { return end - start; }
    }

    static final double EPS = 1e-6;

    private Plan() { }

    /**
     * Silent spans of the clip in arranger beats, merged and sorted, each at least {@code minBeats} long.
     */
    public static List<Span> silent(double start, double end, double contentOffset, List<Piece> pieces, double minBeats) {
        List<Span> out = new ArrayList<>();
        for (Piece p : pieces) {
            double cLen = p.contentEnd() - p.contentStart(), fLen = p.fileEnd() - p.fileStart();
            if (!(cLen > EPS) || !(fLen > EPS)) continue; // reversed or empty: leave alone
            double beatsPerSecond = cLen / fLen;
            // silent file spans inside this region = complement of the kept spans
            double cursor = p.fileStart();
            List<double[]> silentFile = new ArrayList<>();
            for (Region k : p.keep()) {
                double a = Math.max(k.start(), p.fileStart()), b = Math.min(k.end(), p.fileEnd());
                if (b <= a) continue;
                if (a > cursor) silentFile.add(new double[]{cursor, a});
                cursor = Math.max(cursor, b);
            }
            if (cursor < p.fileEnd()) silentFile.add(new double[]{cursor, p.fileEnd()});
            for (double[] s : silentFile) {
                double cA = p.contentStart() + (s[0] - p.fileStart()) * beatsPerSecond;
                double cB = p.contentStart() + (s[1] - p.fileStart()) * beatsPerSecond;
                double aA = start + (cA - contentOffset), aB = start + (cB - contentOffset);
                aA = Math.max(aA, start);
                aB = Math.min(aB, end);
                if (aB - aA > EPS) out.add(new Span(aA, aB));
            }
        }
        // Clip time no region covers plays nothing: silent as well.
        List<double[]> covered = new ArrayList<>();
        for (Piece p : pieces) {
            double a = start + (p.contentStart() - contentOffset), b = start + (p.contentEnd() - contentOffset);
            covered.add(new double[]{Math.max(a, start), Math.min(b, end)});
        }
        covered.sort((x, y) -> Double.compare(x[0], y[0]));
        double at = start;
        for (double[] c : covered) {
            if (c[1] <= c[0]) continue;
            if (c[0] - at > EPS) out.add(new Span(at, c[0]));
            at = Math.max(at, c[1]);
        }
        if (end - at > EPS) out.add(new Span(at, end));
        out.sort((x, y) -> Double.compare(x.start(), y.start()));
        List<Span> merged = new ArrayList<>();
        for (Span s : out) {
            if (!merged.isEmpty() && s.start() <= merged.get(merged.size() - 1).end() + EPS) {
                Span last = merged.remove(merged.size() - 1);
                merged.add(new Span(last.start(), Math.max(last.end(), s.end())));
            } else merged.add(s);
        }
        merged.removeIf(s -> s.length() < minBeats);
        return merged;
    }

    /** Split positions: every silent span edge strictly inside the clip, sorted, without duplicates. */
    public static double[] cuts(double start, double end, List<Span> silent) {
        List<Double> c = new ArrayList<>();
        for (Span s : silent)
            for (double x : new double[]{s.start(), s.end()})
                if (x > start + EPS && x < end - EPS && (c.isEmpty() || Math.abs(c.get(c.size() - 1) - x) > EPS)) c.add(x);
        return c.stream().mapToDouble(Double::doubleValue).toArray();
    }

    /** Whether a piece from start..end after splitting lies inside one silent span (so it is deleted). */
    public static boolean isSilent(double pieceStart, double pieceEnd, List<Span> silent) {
        for (Span s : silent)
            if (pieceStart >= s.start() - 1e-4 && pieceEnd <= s.end() + 1e-4) return true;
        return false;
    }

    /** Close Gaps: how far left a kept piece starting at {@code pieceStart} moves (the silence before it). */
    public static double shiftFor(double pieceStart, List<Span> silent) {
        double shift = 0;
        for (Span s : silent) if (s.end() <= pieceStart + 1e-4) shift += s.length();
        return shift;
    }
}
