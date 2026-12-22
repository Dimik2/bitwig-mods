package io.github.badwor7h.muteonintimeselection;

import bitwig.obf.BrN; // an automation curve: beI() its points
import bitwig.obf.CnZ; // an automation lane, or one shown but not created yet: HGy() its track, tWW() its automation
import bitwig.obf.Exo; // the arranger's editor: iqe() a time selection is on, nhI() that selection
import bitwig.obf.LCN; // a point as its value is read: beI(domain)
import bitwig.obf.NSu; // a parameter's value domain
import bitwig.obf.Q2A; // a track's mixer module: sM3() its Mute
import bitwig.obf.QQZ; // a lane's automation: Fhl() its own curve, beI() its automation clips
import bitwig.obf.bjw; // an editor's model: mR_() the editor
import bitwig.obf.dj; // Bitwig's mapping from arranger time to a clip's own time
import bitwig.obf.dqZ; // a widget's focus state: sCA focused
import bitwig.obf.dwF; // a widget: Bqk(class) the widgets of a class below it, jtI() its focus state
import bitwig.obf.eIn; // an automation lane that exists
import bitwig.obf.eOj; // a clip (here an automation clip)
import bitwig.obf.gZu; // a point as the curve inserts it
import bitwig.obf.hmr; // the time selection: MgQ() its lanes, scr() and ZRB() its start and end (beats)
import bitwig.obf.iC2; // a clip's loop: ie() start, ckt() length
import bitwig.obf.jSU; // a point as the curve removes and indexes it
import bitwig.obf.oq1; // an automation point: ie() its time
import bitwig.obf.pgS; // a track's automation lanes: sCA(target) the lane of a parameter, Gef(target) a new one
import bitwig.obf.r1; // a point's kind
import bitwig.obf.spA; // a track's arranger lane: HGy() its track
import bitwig.obf.t2z; // a track's Mute parameter: dvk() muted
import bml.actions.ActionContext;
import bml.api.Bml;
import com.bitwig.flt.document.core.iface.Lpf; // what an automation lane automates
import com.bitwig.flt.document.core.master.PES; // a parameter as what an automation lane automates
import com.bitwig.flt.document.core.master.dEy; // an undoable change: beI(document, name) begins, Gef() finishes
import com.bitwig.flt.document.core.master.sJU; // a track: fxI() its mixer module, cHZ() its automation lanes
import com.bitwig.flt.widget.core.timeline.SYP; // what every timeline editor widget extends
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Mutes the arranger's time selection with automation: on every track in the selection, the Mute automation is
 * on from its start to its end and unchanged everywhere else. One Undo step for all tracks.
 */
final class MuteOnInTimeSelection {
    static final String ID = "mute-on-in-time-selection";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);
    private static final double EPS = MutePlan.EPS;

    private MuteOnInTimeSelection() {
    }

    static void run(ActionContext context) {
        try {
            Exo editor = arranger(context.widget());
            if (editor == null) return;
            hmr time = editor.nhI();
            double start = Math.min(time.scr(), time.ZRB());
            double end = Math.max(time.scr(), time.ZRB());
            List<?> lanes = time.MgQ();
            if (!editor.iqe() || !(end - start > EPS) || lanes == null || lanes.isEmpty()) {
                toast("Make a time selection in the arranger first");
                return;
            }
            mute(tracks(lanes), start, end);
        } catch (Throwable t) {
            log("failed", t);
            toast("Couldn't mute the time selection");
        }
    }

    /** The arranger's editor in this window; null (and the user is told) when there's none or the Editor panel has focus. */
    private static Exo arranger(Object widget) {
        Exo found = null;
        boolean elsewhere = false;
        if (widget instanceof dwF window) {
            for (Object o : window.Bqk(SYP.class).toList()) {
                SYP timeline = (SYP) o;
                bjw model = timeline.mB_();
                Object editor = model == null ? null : model.mR_();
                if (editor instanceof Exo arranger) {
                    if (found == null) found = arranger;
                } else if (editor != null && timeline.jtI() == dqZ.sCA) {
                    elsewhere = true;
                }
            }
        }
        if (found == null || elsewhere) {
            toast("Make a time selection in the arranger first");
            return null;
        }
        return found;
    }

    /** The tracks of the selected lanes (clip lanes and automation lanes), each once. */
    private static List<sJU> tracks(List<?> lanes) {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<sJU> tracks = new ArrayList<>();
        for (Object lane : lanes) {
            sJU track = lane instanceof spA clips ? clips.HGy() : lane instanceof CnZ automation ? automation.HGy() : null;
            Q2A mixer = track == null ? null : track.fxI();
            t2z mute = mixer == null ? null : mixer.sM3();
            if (mute != null && seen.add(mute)) tracks.add(track);
        }
        return tracks;
    }

    private static void mute(List<sJU> tracks, double start, double end) {
        if (tracks.isEmpty()) {
            toast("The time selection has no track that can be muted");
            return;
        }
        dEy undo = new dEy();
        if (!undo.beI(tracks.get(0).cc_(), "Mute On in Time Selection")) {
            log("the Undo step couldn't be started");
            toast("Couldn't mute the time selection");
            return;
        }
        int done = 0, failed = 0;
        String problem = null;
        try {
            for (sJU track : tracks) {
                try {
                    if (muteTrack(track, start, end)) done++;
                } catch (Refused r) {
                    failed++;
                    problem = r.getMessage();
                } catch (Throwable t) {
                    failed++;
                    log("a track failed", t);
                }
            }
        } finally {
            undo.Gef();
        }
        if (failed > 0) {
            toast(problem != null ? problem : "Couldn't mute " + failed + (failed == 1 ? " track" : " tracks"));
        } else if (done == 0) {
            toast("Already muted there");
        }
    }

    /** Returns false when the track is already muted for the whole range. */
    private static boolean muteTrack(sJU track, double start, double end) throws Refused {
        t2z mute = track.fxI().sM3();
        PES target = mute.dcC();
        pgS lanes = track.cHZ();
        if (lanes == null) throw new IllegalStateException("the track has no automation lanes");
        eIn lane = lanes.sCA((Lpf) target);
        if (lane == null) {
            // Muted by its button and never automated: silent already, and it must not start playing elsewhere.
            if (mute.dvk()) return false;
            lane = lanes.Gef((Lpf) target); // Bitwig's Add Automation Lane: a point at 0 with the current value
            if (lane == null) throw new IllegalStateException("Bitwig made no Mute lane");
        }
        Place place = place(lane.tWW(), start, end);
        BrN curve = place.curve();
        NSu domain = curve.bS_();
        List<?> points = new ArrayList<>(curve.beI());
        List<MutePlan.Point> values = new ArrayList<>();
        for (Object o : points) {
            oq1 p = (oq1) o;
            values.add(new MutePlan.Point(p.ie(), muted(p, domain)));
        }
        MutePlan plan = MutePlan.of(values, mute.dvk(), place.start(), place.end());
        if (plan.nothingToDo()) return false;
        for (int i : plan.remove()) curve.beI((jSU) points.get(i));
        for (MutePlan.Point p : plan.insert()) insert(curve, domain, p);
        return true;
    }

    private static void insert(BrN curve, NSu domain, MutePlan.Point p) {
        oq1 point = curve.beI(p.time(), p.muted() ? 1.0 : 0.0, r1.Gef, 0.0, domain);
        int index = curve.sCA(p.time(), false); // after any point at that time
        curve.sCA((gZu) point, index);
        curve.Gef((jSU) point);
    }

    private static boolean muted(oq1 point, NSu domain) {
        return ((LCN) point).beI(domain) >= 0.5;
    }

    private record Place(BrN curve, double start, double end) {
    }

    private static final class Refused extends Exception {
        Refused(String message) {
            super(message);
        }
    }

    /**
     * Where the points go: the lane's own curve, or, when the range is inside one pass of one automation clip,
     * that clip's curve in the clip's own time. After shaboogen's Add Automation Points.
     */
    private static Place place(QQZ automation, double start, double end) throws Refused {
        List<eOj> clips = new ArrayList<>();
        for (Object o : automation.beI()) {
            if (o instanceof eOj clip && clip.ie() < end - EPS && clip.oiY() > start + EPS) clips.add(clip);
        }
        if (clips.isEmpty()) return new Place(automation.Fhl(), start, end);
        eOj clip = clips.get(0);
        if (clips.size() > 1 || start < clip.ie() - EPS || end > clip.oiY() + EPS) {
            throw new Refused("The time selection crosses the edge of a Mute automation clip");
        }
        iC2 loop = clip.vce();
        double from = clipTime(clip, loop, start);
        double to = from + (end - start);
        double mappedEnd = clipTime(clip, loop, end);
        boolean atLoopEnd = clip.Xit() && Math.abs(to - (loop.ie() + loop.ckt())) < EPS && Math.abs(mappedEnd - loop.ie()) < EPS;
        if (Math.abs(mappedEnd - to) > EPS && !atLoopEnd) {
            throw new Refused("The time selection crosses the loop end of a Mute automation clip");
        }
        return new Place(clip.yy().np2(), from, to);
    }

    private static double clipTime(eOj clip, iC2 loop, double time) {
        return dj.beI(clip.ie(), clip.dC_(), clip.Xit(), loop.ie(), loop.ckt(), time);
    }

    // ---------------------------------------------------------------- feedback and logging

    private static void toast(String text) {
        try {
            bml.notifications.Notifications.toast(text);
        } catch (Throwable t) {
            log("toast failed", t);
        }
    }

    static void log(String s) {
        MOD.log(s);
    }

    static void log(String s, Throwable t) {
        MOD.log(s, t);
    }
}
