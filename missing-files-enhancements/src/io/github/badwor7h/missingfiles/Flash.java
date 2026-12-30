package io.github.badwor7h.missingfiles;

import bitwig.obf.DyF;  // an audio clip
import bitwig.obf.SZB;  // a colour
import bitwig.obf.drf;  // Bitwig's UI
import com.bitwig.flt.widget.core.timeline.btF; // an arranger lane
import com.bitwig.graphics.ijY; // a drawing surface
import com.bitwig.ramona.core.ytz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lights the found clips up a few times. Only drawn over the lanes: the project and its selection don't change. UI thread only. */
final class Flash {
    private static final int FLASHES = 3;
    private static final long ONE = 420, FRAME = 25, WAIT = 150; // ms
    private static final float STRONGEST = 0.6f;

    /** The clips by what they are in (their lane, and the lane's timeline). */
    private static Map<Object, List<DyF>> clips = Map.of();
    private static final Set<btF> LANES = Collections.newSetFromMap(new IdentityHashMap<>());
    private static long start;
    private static int round;

    private Flash() { }

    static void start(List<DyF> found) {
        Map<Object, List<DyF>> byParent = new IdentityHashMap<>();
        for (DyF clip : found) {
            Object o = clip.K_();
            for (int i = 0; i < 6 && o instanceof ytz y; i++) {
                byParent.computeIfAbsent(o, k -> new ArrayList<>()).add(clip);
                if (o instanceof bitwig.obf.spA) break;
                o = y.K_();
            }
        }
        clips = byParent;
        LANES.clear();
        start = System.nanoTime() + WAIT * 1_000_000;
        tick(++round);
    }

    static void stop() {
        clips = Map.of();
        LANES.clear();
        round++;
    }

    private static double elapsed() {
        return (System.nanoTime() - start) / 1e6;
    }

    private static void tick(int mine) {
        drf.EO().beI(() -> {
            try {
                if (mine != round) return;
                List<btF> lanes = new ArrayList<>(LANES);
                boolean over = elapsed() > FLASHES * ONE;
                if (over) stop();
                for (btF lane : lanes) if (!lane.L_()) lane.OCx(); // repaint
                if (!over) tick(mine);
            } catch (Throwable t) {
                stop();
                MissingFiles.fail("flashing the clips failed", t);
            }
        }, FRAME);
    }

    /** After Bitwig has drawn a lane. */
    static void draw(btF lane, ijY g) {
        if (clips.isEmpty()) return;
        Object timeline = lane.VmZ();
        if (timeline == null) return;
        List<DyF> here = clips.get(timeline);
        if (here == null) here = clips.get(((bitwig.obf.YDC) timeline).Anf());
        if (here == null) return;
        LANES.add(lane);
        double t = elapsed();
        if (t < 0 || t > FLASHES * ONE) return;
        // up fast, down slowly
        double phase = (t % ONE) / ONE;
        double light = phase < 0.2 ? phase / 0.2 : 1 - (phase - 0.2) / 0.8;
        SZB white = new SZB(1.0, 1.0, 1.0, STRONGEST * light);
        double height = lane.cBV();
        for (DyF clip : here) {
            double x = lane.r_(clip.ie()), right = lane.r_(clip.oiY());
            g.sCA(white);
            g.Gef(x, 0.0, Math.max(2.0, right - x), height);
            g.scr(); // fill
        }
        g.GwM();
    }
}
