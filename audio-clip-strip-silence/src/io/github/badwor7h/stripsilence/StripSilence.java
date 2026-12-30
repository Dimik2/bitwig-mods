package io.github.badwor7h.stripsilence;

import bitwig.obf.Arq; // a bounce
import bitwig.obf.AwH; // something on the timeline: start, end, move
import bitwig.obf.Duo; // a panel with clips, which Bitwig's clip commands work on
import bitwig.obf.DyF; // an audio event (an arranger audio clip)
import bitwig.obf.EmB; // a Bounce in Place
import bitwig.obf.Eoh; // a panel model (the arranger, the Editor)
import bitwig.obf.Exo; // the arranger's editor model
import bitwig.obf.IKw; // the selected tracks, as the track selection lists them
import bitwig.obf.LVL; // a panel section, which knows its panel
import bitwig.obf.Nur; // fade shapes
import bitwig.obf.PKG; // one result of a Bounce in Place
import bitwig.obf.PiG; // a collection of timeline events (Bitwig's Delete Events lives here)
import bitwig.obf.PuF; // Bitwig's clip commands
import bitwig.obf.Pws; // an editor model (what Bitwig's own Split runs against)
import bitwig.obf.TKQ; // the point under the cursor in the Editor
import bitwig.obf.YLc; // the arranger's or the Editor's area
import bitwig.obf.ZSE; // a selection target that lists its selected objects
import bitwig.obf.bjt; // a view's selection that belongs to a panel area
import bitwig.obf.bju; // a view's selection
import bitwig.obf.bjv; // the arranger's timeline context
import bitwig.obf.bjw; // a timeline's selections (clips, tracks)
import bitwig.obf.drf; // the application
import bitwig.obf.dwF; // a widget
import bitwig.obf.eOj; // an arranger clip (a container of events)
import bitwig.obf.eg; // a tempo map: beats to seconds (beI) and back (Gef)
import bitwig.obf.iC2; // a clip's loop region
import bitwig.obf.jzl; // a lane's event list
import bitwig.obf.poA; // one region of an audio event, playing part of a sample file
import bitwig.obf.qAn; // the clip launcher's editor model
import bitwig.obf.spA; // a track's lane
import bitwig.obf.tRn; // a lane's events (Bitwig's Consolidate lives here)
import bitwig.obf.vT; // where a bounce taps the track: before its devices, its fader, ...
import bml.actions.ActionContext;
import bml.notifications.Notifications;
import com.bitwig.flt.document.core.master.dEy; // an undoable change (begin with a label, finish)
import com.bitwig.flt.document.core.master.fRJ; // a sample file resource
import com.bitwig.flt.document.core.master.hoV; // Bitwig's split of timeline events at positions
import com.bitwig.flt.document.core.master.sJU; // a track
import io.github.badwor7h.stripsilence.Plan.Span;
import io.github.badwor7h.stripsilence.SilenceDetector.Params;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Audio Editor: Strip Silence. Splits the selected audio clips (or every audio clip on the selected
 * tracks) around their silent parts and deletes those parts, optionally closing the gaps. One Undo step.
 * Runs on Bitwig's UI thread (actions run there); only reading audio files happens in the background.
 */
final class StripSilence {
    private static final String NAME = "Strip Silence";
    /** Silences shorter than this many beats are left (avoids slivers from rounding). */
    private static final double MIN_BEATS = 1.0 / 256.0;

    private StripSilence() { }

    /**
     * What was right-clicked: the audio clips to work on.
     *
     * @param tracks  how many track headers they came from; 0 when clips were clicked
     * @param clicked the clicked part of a clip in the Editor (timeline beats), for clips with several
     * @param panel   where the clips are, for Bitwig's own clip commands; may be null
     */
    private record Target(List<DyF> events, int tracks, Map<DyF, double[]> clicked, Pws editor, Duo panel) {
        boolean fromTracks() { return tracks > 0; }
    }

    /** The clips' own objects next to what the chart and the edit work from, in the same order. */
    private record Work(Material material, List<DyF> events) { }

    /** "Strip Silence…": the popup, then the edit with its settings. */
    static void open(ActionContext context) {
        guarded(() -> {
            Target t = target(context);
            if (t == null || !(context.widget() instanceof dwF window)) return;
            while (window.oRH() != null) window = window.oRH(); // up to the window's root widget
            show(t, window);
        });
    }

    private static void show(Target t, dwF window) {
        Work work = work(t);
        if (work.events().isEmpty()) { toast("no audio clips here"); return; }
        pending = null; // a bounce still running won't open another popup
        work.material().check();
        StripSilenceDialog dialog = new StripSilenceDialog(t.fromTracks(), work.material(),
            (p, closeGaps, fades, fadeMs) -> guarded(() -> strip(t, work, p, closeGaps, fades ? fadeMs : 0)),
            () -> guarded(() -> bounce(t, work, window)));
        dialog.MgQ(window); // show it over the window
        dialog.read(); // in the background
    }

    static void guarded(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            Log.log("failed", t);
            toast(t.getClass().getSimpleName() + " (details in Bitwig's log)");
        }
    }

    static void toast(String text) {
        try {
            Notifications.toast(NAME + ": " + text);
        } catch (Throwable t) {
            Log.log("could not show \"" + text + "\"", t);
        }
    }

    // ---------------------------------------------------------------- what was clicked

    /** The arranger's timeline context, kept by {@link StripSilenceHooks}: the selection for shortcuts. */
    private static volatile WeakReference<bjv> timeline;

    static void timelineContextCreated(bjv context) {
        timeline = new WeakReference<>(context);
    }

    /** The arranger's timeline context, or null before there is one. */
    private static bjv timeline() {
        WeakReference<bjv> t = timeline;
        return t == null ? null : t.get();
    }

    /**
     * The audio clips to work on; null (with a message) if there are none. From a right-click: what was
     * clicked. From a shortcut or the Commander: the selected clips, else the selected tracks.
     */
    private static Target target(ActionContext context) {
        List<Object> selections = new ArrayList<>();
        if (context.selection() != null) selections.add(context.selection());
        else if (timeline() != null) {
            bjw all = timeline().lU_();
            selections.add(all.MgQ()); // clips
            selections.add(all.BBg()); // tracks
        }
        for (Object selection : selections) {
            if (!(selection instanceof bju view) || view.unz() == null) continue;
            Map<DyF, double[]> clicked = new IdentityHashMap<>();
            List<DyF> events = new ArrayList<>();
            int tracks = collect(view, events, clicked);
            if (events.isEmpty()) continue;
            Pws editor = editor(view);
            if (editor == null) { toast("couldn't find the arranger"); return null; }
            if (editor instanceof qAn) { toast("Clip Launcher clips aren't supported"); return null; }
            return new Target(events, tracks, clicked, editor, panel(view, tracks > 0));
        }
        toast(context.selection() != null ? "no audio clips here" : "select audio clips or tracks in the arranger");
        return null;
    }

    /** Adds the selection's audio events; returns how many tracks they come from, 0 for clips. */
    private static int collect(bju view, List<DyF> events, Map<DyF, double[]> clicked) {
        Object selected = view.unz().ogS();
        if (selected instanceof IKw selectedTracks) {
            int tracks = 0;
            for (Object o : selectedTracks.bJ_()) {
                if (!(o instanceof sJU track)) continue;
                tracks++;
                if (track.bU_() == null) continue; // its arranger lane
                try (Stream<?> all = track.bU_().IKw()) { // the lane's events
                    all.forEach(e -> { if (e instanceof DyF a) events.add(a); });
                }
            }
            return tracks;
        }
        if (selected instanceof ZSE list) {
            for (Object o : list.bJ_()) {
                if (o instanceof DyF a) events.add(a);
                else if (o instanceof eOj clip && clip.qVz() instanceof DyF a) events.add(a); // a clip holding one event
            }
        } else if (view instanceof bjt owned && owned.BBg() instanceof YLc editorArea) {
            underCursor(editorArea, events, clicked);
        }
        return 0;
    }

    /** A right-click on audio that isn't selected, in the Editor: the event under the cursor, and which part of it. */
    private static void underCursor(YLc area, List<DyF> events, Map<DyF, double[]> clicked) {
        for (Object o : area.BBg()) if (o instanceof DyF a && !events.contains(a)) events.add(a);
        if (events.size() != 1) return;
        DyF e = events.get(0);
        long parts;
        try (Stream<?> regions = e.vws()) { parts = regions.filter(r -> r instanceof poA).count(); }
        if (parts < 2 || e.Xit()) return; // one part, or looping
        for (Object o : area.Tai()) {
            if (!(o instanceof TKQ point)) continue;
            double from = e.ie() + Math.max(point.af(), 0), to = Math.min(e.ie() + point.SQL(), e.oiY()); // the part's place in the event
            if (to > from) clicked.put(e, new double[] {from, to});
        }
    }

    /** The editor model of the panel the selection is in; track headers have none, so then the arranger's. */
    private static Pws editor(bju view) {
        Pws found = editor(() -> view instanceof bjt owned ? owned.BBg() : null);
        // Only when that has none: asking the arranger's own area for the panel above it throws.
        if (found == null) found = editor(() -> view instanceof bjt owned && owned.BBg() instanceof LVL section ? section.gG_() : null);
        if (found == null) found = editor(() -> timeline() == null ? null : timeline().BBg());
        return found;
    }

    /** That panel's editor, or null when there's no such panel, or no editor that Bitwig's split can use. */
    private static Pws editor(Supplier<Object> panel) {
        try {
            Pws editor = panel.get() instanceof Eoh p ? p.gm_() : null;
            return editor != null && editor.lY_() != null ? editor : null; // the split needs its tempo map
        } catch (RuntimeException e) {
            return null; // Bitwig has none here
        }
    }

    /** Only Bounce in Place needs it, so without one the rest still works. */
    private static Duo panel(bju view, boolean fromTracks) {
        try {
            if (!fromTracks && view.unz() instanceof Duo d) return d; // the selection model is the panel itself
            bju clips = timeline() == null ? null : timeline().lU_().MgQ();
            return clips != null && clips.unz() instanceof Duo d ? d : null;
        } catch (RuntimeException e) {
            Log.log("no panel for Bounce in Place", e);
            return null;
        }
    }

    // ---------------------------------------------------------------- where the clips are

    /** Reads where the clips are and which file seconds they play; the audio itself is read later. */
    private static Work work(Target t) {
        List<DyF> events = new ArrayList<>(t.events());
        if (!t.fromTracks()) events.sort(Comparator.comparingDouble(DyF::ie)); // in the order they play
        List<DyF> used = new ArrayList<>();
        List<Material.Clip> clips = new ArrayList<>();
        for (DyF e : events) {
            Material.Clip c = clip(e, t.clicked().get(e));
            if (c == null) continue;
            used.add(e);
            clips.add(c);
        }
        eg tempo = t.editor().lY_();
        return new Work(new Material(clips, tempo::beI, MIN_BEATS), used);
    }

    private static Material.Clip clip(DyF e, double[] only) {
        double start = e.ie(), end = e.oiY(); // on the timeline, in beats
        if (e.dA_() == null || !(end > start)) return null; // its lane
        List<Material.Part> parts = new ArrayList<>();
        try (Stream<?> regions = e.vws()) {
            regions.forEach(o -> {
                File f = o instanceof poA r ? file(r) : null;
                if (f != null && o instanceof poA r) parts.add(new Material.Part(r.ie(), r.oiY(), r.odI(), r.oHY(), f)); // content beats; file seconds
            });
        }
        if (parts.isEmpty()) return null;
        iC2 loop = e.Xit() ? e.vce() : null; // the loop region, in content beats, while looping is on
        List<Plan.Pass> passes = Plan.passes(start, end, e.dC_(), loop != null, loop == null ? 0 : loop.ie(), loop == null ? 0 : loop.oiY());
        return new Material.Clip(start, end, passes, parts, only == null ? start : only[0], only == null ? end : only[1]);
    }

    /** A region's file on disk, or null. */
    private static File file(poA region) {
        fRJ sample = region.GKF();
        return sample == null ? null : sample.tWW();
    }

    // ---------------------------------------------------------------- the edit

    /** One clip's edit: its lane, span and silent spans in timeline beats. */
    private record Job(DyF event, spA lane, double start, double end, List<Span> silent) { }

    /** @param fadeMs the length of the fades, 0 for none */
    private static void strip(Target t, Work work, Params params, boolean closeGaps, double fadeMs) {
        Material m = work.material();
        List<List<Span>> silent = m.silent(params);
        List<Job> jobs = new ArrayList<>();
        for (int i = 0; i < m.clips.size(); i++) {
            DyF e = work.events().get(i);
            Material.Clip c = m.clips.get(i);
            if (!silent.get(i).isEmpty()) jobs.add(new Job(e, e.dA_(), c.start(), c.end(), silent.get(i)));
        }
        String skipped = m.unreadable().isEmpty() ? "" : " (skipped: " + String.join(", ", m.unreadable()) + ")";
        if (jobs.isEmpty()) { toast("no silence found" + skipped); return; }

        Pws editor = t.editor();
        int removed = 0;
        dEy change = new dEy(); // an undoable change, as Bitwig's own edits use
        boolean began = change.beI(jobs.get(0).lane(), NAME); // begin one Undo step on the lane's document
        try {
            if (t.fromTracks() && closeGaps) {
                removed = ripple(jobs, editor, fadeMs);
            } else {
                for (Job job : jobs) {
                    List<DyF> kept = new ArrayList<>();
                    removed += apply(job, editor, closeGaps, kept);
                    for (DyF d : kept) fade(d, fadeMs, editor);
                    if (!t.fromTracks() && !(editor instanceof Exo)) consolidate(job, kept, editor); // run from the Editor: keep one clip
                }
            }
        } catch (Throwable e) {
            toast("stopped part-way. Undo once to restore");
            throw e;
        } finally {
            if (began) change.Gef(); // finish it
        }
        toast("removed " + count(removed, "silent part") + " in " + (t.fromTracks() ? count(t.tracks(), "track") : count(jobs.size(), "clip")) + skipped);
    }

    private static String count(int n, String what) {
        return n + " " + what + (n == 1 ? "" : "s");
    }

    /** Split, delete the silent pieces, optionally close the gaps. Returns how many pieces were deleted. */
    private static int apply(Job job, Pws editor, boolean closeGaps, List<DyF> kept) {
        if (!(job.lane().GGt() instanceof jzl events)) return 0; // the lane's event list
        List<Object> pieces = new ArrayList<>();
        pieces.add(job.event());
        for (double cut : Plan.cuts(job.start(), job.end(), job.silent())) // Bitwig's split: the right part is a new event, handed to the consumer
            hoV.beI(cut, null, events, new ArrayList<>(pieces), editor, pieces::add);
        int deleted = 0;
        for (Object o : pieces) {
            if (!(o instanceof DyF d)) continue;
            if (!Plan.isSilent(d.ie(), d.oiY(), job.silent())) kept.add(d);
            else if (d.K_() instanceof PiG collection) { // where the piece lives
                collection.Gef(d); // Bitwig's Delete Events, for one event
                deleted++;
            }
        }
        if (closeGaps) {
            kept.sort(Comparator.comparingDouble(DyF::ie));
            for (DyF d : kept) {
                double shift = Plan.shiftFor(d.ie(), job.silent());
                if (shift > 1e-6) d.scr(d.ie() - shift); // move: a clip keeps its length when its start changes
            }
        }
        return deleted;
    }

    /**
     * Track-level Close Gaps: each clip is split and its silent parts deleted as at clip level; then
     * everything on the track's lane after a removed silence moves left by that silence's length, in
     * time order, so the track closes up.
     */
    private static int ripple(List<Job> jobs, Pws editor, double fadeMs) {
        Map<spA, List<Job>> byLane = new LinkedHashMap<>();
        for (Job j : jobs) byLane.computeIfAbsent(j.lane(), k -> new ArrayList<>()).add(j);
        int removed = 0;
        for (Map.Entry<spA, List<Job>> e : byLane.entrySet()) {
            spA lane = e.getKey();
            List<DyF> kept = new ArrayList<>();
            List<Span> spans = new ArrayList<>();
            for (Job j : e.getValue()) {
                removed += apply(j, editor, false, kept);
                spans.addAll(j.silent());
            }
            spans.sort(Comparator.comparingDouble(Span::start));
            List<AwH> items = new ArrayList<>();
            try (Stream<?> all = lane.IKw()) { // everything on the lane
                all.forEach(o -> { if (o instanceof AwH item) items.add(item); });
            }
            items.sort(Comparator.comparingDouble(AwH::ie));
            for (AwH item : items) {
                double shift = Plan.shiftFor(item.ie(), spans);
                if (shift > 1e-6) item.scr(item.ie() - shift); // move: its length is kept
            }
            for (DyF d : kept) fade(d, fadeMs, editor);
        }
        return removed;
    }

    /**
     * Fades a kept piece in and out over {@code ms}, set on the clip as Bitwig's own Fade-In and
     * Fade-Out set them (length, curve 1, Bitwig's default shape), the length converted through
     * Bitwig's tempo map so it is {@code ms} of real time at any tempo.
     */
    private static void fade(DyF piece, double ms, Pws editor) {
        double a = piece.ie(), b = piece.oiY(); // where it is, in beats
        if (!(ms > 0) || !(b > a)) return;
        double sec = ms / 1000.0;
        eg tempo = editor.lY_();
        double x = editor.sCA(a), y = editor.sCA(b);
        double in = tempo.Gef(tempo.beI(x) + sec) - x; // seconds to beats, from the start
        double out = y - tempo.Gef(tempo.beI(y) - sec); // and before the end
        double max = (b - a) / 3;
        piece.beI(Math.min(in, max)); // fade-in length
        piece.sCA(1.0);
        piece.beI(Nur.Gef); // fade-in shape: Bitwig's default
        piece.Gef(Math.min(out, max)); // fade-out length
        piece.MgQ(1.0);
        piece.Gef(Nur.Gef); // fade-out shape
    }

    /**
     * Run from inside a clip (the Editor), the kept pieces become one clip again: Bitwig's own
     * Consolidate over the time they take, on their lane.
     */
    private static void consolidate(Job job, List<DyF> kept, Pws editor) {
        double end = job.start();
        for (DyF d : kept) end = Math.max(end, d.oiY());
        try {
            if (!kept.isEmpty() && job.lane().GGt() instanceof tRn events) events.Gef(job.start(), end, editor);
        } catch (RuntimeException e) {
            Log.log("the parts stay separate clips", e); // the silence is removed all the same
        }
    }

    // ---------------------------------------------------------------- Bounce in Place, for formats that can't be read here

    /** A clip sent to Bitwig's Bounce in Place: where to find its result. */
    private record Sent(DyF event, sJU track, double start) { }
    /** A running bounce, and the popup to open again with its results. */
    private record Pending(List<DyF> list, List<Sent> sent, Target target, dwF window) { }
    private static Pending pending;

    /** Bitwig's own Bounce in Place on the clips the popup can't read. */
    private static void bounce(Target t, Work work, dwF window) {
        List<DyF> list = new ArrayList<>();
        List<Sent> sent = new ArrayList<>();
        for (int i : work.material().bounceable()) {
            DyF e = work.events().get(i);
            list.add(e);
            sent.add(new Sent(e, e.vNR(), e.ie())); // its track and start
        }
        PuF commands = PuF.qJX();
        if (t.panel() == null || !commands.Bqk((Collection<?>) list)) { // can it bounce these now?
            toast("Bitwig can't bounce these clips right now. Is the audio engine on?");
            return;
        }
        pending = new Pending(list, sent, t, window);
        commands.beI(list, t.panel(), vT.beI); // as the menu's Bounce in Place: before the track's devices
    }

    /** Any bounce has ended; {@code finished} is false when it was cancelled or failed. */
    static void bounceEnded(Arq job, boolean finished) {
        Pending p = pending;
        if (p == null || !(job instanceof EmB inPlace) || inPlace.Gef != p.list()) return; // not one of ours
        pending = null;
        if (!finished) return;
        List<DyF> made = new ArrayList<>();
        for (Object o : inPlace.byf()) if (o instanceof PKG result && result.PJ3() != null) made.add(result.PJ3());
        List<DyF> events = new ArrayList<>(p.target().events());
        Set<File> files = new LinkedHashSet<>();
        for (Sent s : p.sent()) {
            events.remove(s.event());
            for (DyF m : made) {
                if (m.vNR() != s.track() || Math.abs(m.ie() - s.start()) > 1e-3) continue;
                events.add(m);
                files.addAll(files(m));
            }
        }
        Target t = new Target(events, p.target().tracks(), Map.of(), p.target().editor(), p.target().panel());
        Thread wait = new Thread(() -> {
            try {
                for (int i = 0; i < 50 && !readable(files); i++) Thread.sleep(100); // up to 5 s for the file's last bytes
            } catch (InterruptedException e) {
                return;
            }
            drf.EO().asyncExec(() -> guarded(() -> show(t, p.window()))); // on Bitwig's UI thread
        }, NAME + " bounce");
        wait.setDaemon(true);
        wait.start();
    }

    private static Set<File> files(DyF e) {
        Set<File> out = new LinkedHashSet<>();
        try (Stream<?> regions = e.vws()) {
            regions.forEach(o -> { if (o instanceof poA r && file(r) != null) out.add(file(r)); });
        }
        return out;
    }

    private static boolean readable(Set<File> files) {
        for (File f : files) {
            try { SilenceDetector.check(f); } catch (Throwable t) { return false; }
        }
        return true;
    }
}
