package io.github.badwor7h.stripsilence;

import io.github.badwor7h.stripsilence.Plan;
import io.github.badwor7h.stripsilence.Plan.Piece;
import io.github.badwor7h.stripsilence.Plan.Span;
import io.github.badwor7h.stripsilence.SilenceDetector.Region;

import java.util.List;

/** Offline tests of the beat mapping, using the numbers from the real probe (project 140 BPM). */
public final class PlanTest {
    static int failures = 0;

    public static void main(String[] args) {
        double bps = 140 / 60.0; // beats per second at 140 BPM, unstretched

        // 1. Plain clip at 0, region 0..62.12 beats = file 0..26.624 s. Sound at 2-4 s and 10-12 s.
        List<Region> keep = List.of(new Region(2, 4), new Region(10, 12));
        Piece whole = new Piece(0, 62.122666, 0, 26.624, keep);
        List<Span> s = Plan.silent(0, 62.122666, 0, List.of(whole), 0.01);
        check("plain: 3 silent spans", s.size() == 3);
        check("plain: first silence 0..2s", near(s.get(0).start(), 0) && near(s.get(0).end(), 2 * bps));
        check("plain: middle 4..10s", near(s.get(1).start(), 4 * bps) && near(s.get(1).end(), 10 * bps));
        check("plain: last 12s..end", near(s.get(2).start(), 12 * bps) && near(s.get(2).end(), 62.122666));
        double[] cuts = Plan.cuts(0, 62.122666, s);
        check("plain: 4 cuts", cuts.length == 4);

        // 2. Trimmed: clip moved/trimmed so it starts at beat 4 showing content from beat 4 (audio stays in place).
        List<Span> t = Plan.silent(4, 62.122666, 4, List.of(whole), 0.01);
        check("trimmed: first silence starts at clip start", near(t.get(0).start(), 4) && near(t.get(0).end(), 2 * bps));

        // 3. Probe's last clip: region at content 45.81..62.12 beats plays file 19.63..26.624 s; clip at 0..72.32, offset 0.
        Piece late = new Piece(45.809494972229004, 62.122666358947754, 19.632640799632338, 26.624, List.of(new Region(21, 22)));
        List<Span> l = Plan.silent(0, 72.32213306427002, 0, List.of(late), 0.01);

        check("region: sound at 21 s maps to beat", near(l.get(0).end(), 45.8094949 + (21 - 19.6326408) * bps));
        check("region: empty clip time before the region merges into the first silence", near(l.get(0).start(), 0));
        check("region: empty clip time after the file is silent to the clip end", near(l.get(l.size() - 1).end(), 72.32213306427002));

        // 3b. Looped clip, as in the test (clip 38..76, play start 2, file region 0..17.24 beats, loop 0..17.24):
        // every repeat is analysed, nothing is treated as empty.
        Piece file = new Piece(0, 17.24333, 0, 17.24333 / bps, List.of(new Region(4 / bps, 6 / bps))); // sound at content 4..6 beats
        List<Plan.Pass> passes = Plan.passes(38, 76, 2, true, 0, 17.24333);
        check("loop: first pass from play start to loop end", near(passes.get(0).arrStart(), 38) && near(passes.get(0).arrEnd(), 38 + 15.24333) && near(passes.get(0).contentStart(), 2));
        check("loop: then repeats of the loop", passes.size() == 3 && near(passes.get(1).contentStart(), 0) && near(passes.get(2).arrEnd(), 76));
        List<Span> ls = Plan.silent(passes, List.of(file), 0.01);
        // sound in each pass: pass1 content 4..6 -> arr 40..42; pass2 starts 53.24333 -> 57.24333..59.24333; pass3 starts 70.48666 -> 74.48666..76
        check("loop: three sounds kept (silences between them)", ls.size() == 3);
        check("loop: first silence 38..40", near(ls.get(0).start(), 38) && near(ls.get(0).end(), 40));
        check("loop: second silence 42..57.24", near(ls.get(1).start(), 42) && near(ls.get(1).end(), 57.24333));
        check("loop: third silence 59.24..74.49", near(ls.get(2).start(), 59.24333) && near(ls.get(2).end(), 74.48666));
        check("loop: not looped = one pass", Plan.passes(0, 10, 3, false, 0, 4).size() == 1);

        // 4. Delete / close gaps helpers.
        check("isSilent", Plan.isSilent(4 * bps, 10 * bps, s) && !Plan.isSilent(2 * bps, 4 * bps, s));
        check("shift for 2nd sound = first 2 silences", near(Plan.shiftFor(10 * bps, s), 2 * bps + 6 * bps));

        // 5. All sound: nothing to do.
        check("all sound", Plan.silent(0, 10, 0, List.of(new Piece(0, 10, 0, 10, List.of(new Region(0, 10)))), 0.01).isEmpty());

        System.out.println(failures == 0 ? "PLAN ALL PASSED" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-4; }

    static void check(String name, boolean ok) { if (!ok) { failures++; System.out.println("FAIL " + name); } }
}
