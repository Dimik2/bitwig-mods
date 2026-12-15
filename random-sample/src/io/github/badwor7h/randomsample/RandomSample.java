package io.github.badwor7h.randomsample;

import bitwig.obf.DyF;  // an audio event
import bitwig.obf.GRp;  // a selection model
import bitwig.obf.ee;   // an editor, for placing copies
import bitwig.obf.rBG;  // the arranger editor
import bitwig.obf.VfZ;  // a timeline clip, as copied
import bitwig.obf.ila;  // an insertion job
import bitwig.obf.Jy;   // a browser session
import bitwig.obf.OUi;  // where content goes (an insertion point)
import bitwig.obf.PiG;  // a container that can delete one of its events
import bitwig.obf.Uuc;  // content: audio files, as dropped from the browser
import bitwig.obf.cHs;  // the side browser
import bitwig.obf.drf;  // Bitwig's UI
import bitwig.obf.dwF;  // a widget
import bitwig.obf.gZu;  // a timeline event
import bitwig.obf.lYN;  // how content is inserted
import bitwig.obf.rtB;  // insertion settings (Bitwig's default)
import bitwig.obf.spA;  // an arranger lane
import bml.actions.ActionContext;
import bml.api.Bml;
import com.bitwig.base.io.Lpf; // a file, as content holds it
import com.bitwig.ramona.core.m1k;
import com.bitwig.flt.document.core.iface.clipboard.clip.ArrangerClipInsertionPoint;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Browser: Random Sample from Results. Picks a random audio file from what the side browser shows
 * (its source, folder, filters and search text) and puts it where the mouse is, as if it had been
 * dragged there from the browser: a Sampler gets it as its sample (the device and its settings stay),
 * an arranger lane gets a clip at the start of the bar (or in place of the clip under the mouse), and
 * so on, wherever Bitwig takes a dropped sample. It never replaces a whole device.
 */
final class RandomSample {
    private RandomSample() { }

    static final String VERSION = "1.1.0";
    static final Bml.Mod MOD = Bml.mod("random-sample");
    static final bml.api.Settings STORE = MOD.settings();
    /** Settings keys (stored in users' settings: never change them). */
    static final String KEEP_LENGTH = "keep_length";
    static final String LINKED = "linked_clips";
    static final String ACTION_ID = "random_sample_insert_at_pointer";
    static final String LABEL = "Insert Random Sample from Browser Results";

    /** Shown when the mouse isn't over a place this mod loads samples into. */
    static final String WHERE = "To load a random sample, point at a Sampler, a track lane or between devices";

    static final String REPLACE_ID = "random_sample_replace_at_pointer";
    static final String REPLACE_LABEL = "Replace with Random Sample from Browser Results";

    private static File lastFile;

    /** Replaced clips keep the length of the clip they replace (off: the new sample's own length). */
    static boolean keepLength() {
        try {
            return STORE.getBoolean(KEEP_LENGTH, false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Clips replaced together share one linked clip (off: each is its own clip). On by default. */
    static boolean linkedClips() {
        try {
            return STORE.getBoolean(LINKED, true);
        } catch (Throwable t) {
            return true;
        }
    }

    static void store(String key, Boolean value) {
        try {
            STORE.putBoolean(key, Boolean.TRUE.equals(value));
            STORE.flush();
            log("setting " + key + " = " + value);
        } catch (Throwable t) {
            log("saving the setting " + key + " failed", t);
        }
    }

    // ---------------------------------------------------------------- menus

    /** Where the mouse was when a right-click menu opened (the menu item is elsewhere by the time it runs). */
    private static Pointer.Mouse menuMouse;
    /** What the last opened menu is over: null = nothing takes a sample, else whether it would replace. */
    private static Boolean menuReplaces;
    private static long menuAt;

    /** Selection menus that can get a row: empty arranger time, arranger clips and audio events, devices, Sampler zones. */
    static final java.util.Set<String> MENU_KINDS = java.util.Set.of(
        "arranger_clip_time_selection", "arranger_clip", "arranger_audio_note", "arranger_clip_audio_note",
        "device", "zone", "zone_group", "component");

    /** The Insert row: shown when the menu is over a place that takes a sample and nothing would be replaced. */
    static boolean insertVisible(ActionContext context) {
        Boolean r = menuState(context);
        return r != null && !r;
    }

    /** The Replace row: shown over an arranger clip or a Sampler that has a sample. */
    static boolean replaceVisible(ActionContext context) {
        Boolean r = menuState(context);
        return r != null && r;
    }

    /** Looks once per opened menu (both rows ask) at what is under the mouse. */
    private static Boolean menuState(ActionContext context) {
        String kind = context.selectionKind();
        if (kind == null || !MENU_KINDS.contains(kind)) return null;
        long now = System.nanoTime();
        if (now - menuAt < 300_000_000L && menuMouse != null) return menuReplaces;
        menuAt = now;
        menuReplaces = null;
        try {
            menuMouse = Pointer.mouse(context.widget());
            Plan plan = menuMouse == null ? null : plan(menuMouse, content(new File("random.wav")));
            if (plan != null && plan.allowed()) {
                boolean device = "device".equals(kind);
                // In a device's menu, only over a Sampler (never offer to replace a whole device)
                if (!device || plan.samplerHasSample != null) menuReplaces = plan.replaces();
            }
            if (menuMouse != null) {
                Selection.Clips sel = Selection.clipSelection(context.selection(), (dwF) menuMouse.window());
                if (sel != null) menuReplaces = true; // selected clips win, wherever the menu is
            }
            log("menu opened: " + kind + " → " + (menuReplaces == null ? "no row" : menuReplaces ? "Replace row" : "Insert row"));
        } catch (Throwable t) {
            log("checking the menu's place failed", t);
        }
        return menuReplaces;
    }

    // ---------------------------------------------------------------- what is under the mouse

    /** Where a sample would go and what it would replace. */
    record Plan(Pointer.Target target, spA lane, double beat, DyF clip, Boolean samplerHasSample, boolean replacesDevice) {
        /** False where Bitwig's drop would replace a whole device (this mod never does that). */
        boolean allowed() { return !replacesDevice; }

        boolean replaces() { return clip != null || Boolean.TRUE.equals(samplerHasSample); }
    }

    static Plan plan(Pointer.Mouse mouse, Uuc content) {
        Pointer.Target target = Pointer.target(mouse, content);
        if (target == null) return null;
        OUi point = target.point();
        String p = String.valueOf(point);
        boolean replacesDevice = point instanceof com.bitwig.flt.document.core.iface.clipboard.device.DeviceChainInsertionPoint
            && p.contains("shouldReplace=true");
        spA lane = null;
        double beat = 0;
        DyF clip = null;
        if (point instanceof ArrangerClipInsertionPoint acp && acp.PJ3() instanceof spA l) {
            lane = l;
            beat = acp.gNZ();
            for (Object o : events(lane)) {
                if (o instanceof DyF d && beat >= d.ie() - 1e-9 && beat < d.oiY() - 1e-9) {
                    clip = d;
                    break;
                }
            }
        }
        Boolean samplerHasSample = null;
        if (Pointer.sampleSlot(target)) {
            samplerHasSample = false;
            try {
                if (point instanceof com.bitwig.flt.document.core.iface.clipboard.sample.SamplerResourceComponentSampleInsertionPoint s) {
                    String sample = s.wGt().beI().bM_(); // the Sampler's sample resource
                    samplerHasSample = sample != null && !sample.isBlank();
                    log("Sampler's sample: " + sample);
                } else {
                    samplerHasSample = true; // a multisample zone has a sample
                }
            } catch (Throwable t) {
                log("reading the Sampler's sample failed", t);
                samplerHasSample = true;
            }
        }
        return new Plan(target, lane, beat, clip, samplerHasSample, replacesDevice);
    }

    static void run(ActionContext context) {
        try {
            Object widget = context.widget();
            boolean fromMenu = context.menu() != null;
            log("--- Insert Random Sample, version " + VERSION + ", from " + (fromMenu ? "menu " + context.selectionKind() : "shortcut")
                + ", widget " + (widget == null ? null : widget.getClass().getName()));
            Pointer.Mouse mouse = fromMenu && menuMouse != null ? menuMouse : Pointer.mouse(widget);
            menuAt = 0;
            runAt(widget, mouse, context.selection());
        } catch (Throwable t) {
            log("Insert Random Sample failed", t);
            toast("Insert Random Sample failed: " + t);
        }
    }

    /** Picks and inserts at a mouse position noted earlier (a right-click menu's). */
    static void runAt(Object widget, Pointer.Mouse mouse) {
        runAt(widget, mouse, null);
    }

    /** {@code selection}: the menu's selection, if any (else the selection of the view under the mouse). */
    static void runAt(Object widget, Pointer.Mouse mouse, Object selection) {
        try {
            if (mouse == null) {
                toast("Random Sample: can't tell where the mouse is");
                return;
            }
            Jy session = session(widget, mouse);
            if (session == null) {
                toast("Show the Browser panel: the random sample comes from its results");
                return;
            }
            // The mouse position is the one at the press; the search may take a moment.
            Library.samples(session, files -> insert(files, mouse, selection), problem -> toast("Insert Random Sample: " + problem));
        } catch (Throwable t) {
            log("Insert Random Sample failed", t);
            toast("Insert Random Sample failed: " + t);
        }
    }

    /** The side browser's session: of the window the mouse is in, else of the project window. */
    private static Jy session(Object actionWidget, Pointer.Mouse mouse) {
        for (dwF root : new dwF[] {mouse.window(), Pointer.root(actionWidget)}) {
            cHs browser = find(root, cHs.class);
            if (browser == null) continue;
            try {
                Jy session = browser.UnB();
                Object value = session.ZRB(); // the search text, for the log
                Object text = value instanceof Supplier<?> sup ? sup.get() : null;
                log("side browser search text: \"" + text + "\"");
                return session;
            } catch (Throwable t) {
                log("reading the side browser's session failed", t);
            }
        }
        log("no side browser found");
        return null;
    }

    /** The first widget of a class under {@code root}, depth first. */
    private static <T> T find(dwF root, Class<T> type) {
        if (root == null) return null;
        List<dwF> stack = new ArrayList<>();
        stack.add(root);
        int seen = 0;
        while (!stack.isEmpty() && seen++ < 200_000) {
            dwF w = stack.remove(stack.size() - 1);
            if (type.isInstance(w)) return type.cast(w);
            try {
                int n = w.KkD();
                for (int i = n - 1; i >= 0; i--) {
                    dwF c = w.n_(i);
                    if (c != null) stack.add(c);
                }
            } catch (Throwable ignored) { }
        }
        return null;
    }

    // ---------------------------------------------------------------- picking and inserting

    private static void insert(List<File> files, Pointer.Mouse mouse, Object selection) {
        try {
            if (files.isEmpty()) {
                toast("The browser shows no audio files here");
                return;
            }
            File pick = pick(files);
            log("picked " + pick + " (1 of " + files.size() + ")");
            lYN how0 = rtB.Gef.BBg();
            // Selected arranger clips come first, wherever the mouse is
            Selection.Clips selected = Selection.clipSelection(selection, (dwF) mouse.window());
            if (selected != null) {
                log("replacing the " + selected.clips().size() + " selected clip(s); the mouse position doesn't matter");
                replaceClips(pick, selected.clips(), selected.model(), selected.editor(), how0);
                return;
            }
            Plan plan = plan(mouse, content(pick));
            if (plan == null) {
                toast(WHERE);
                return;
            }
            if (!plan.allowed()) {
                toast(WHERE);
                return;
            }
            Pointer.Target target = plan.target();
            log("target: " + target.widget().getClass().getName() + " → " + target.point());
            OUi point = target.point();
            lYN how = rtB.Gef.BBg(); // Bitwig's default insertion, as the browser inserts a file

            // No clip selected: the clip under the mouse
            if (plan.lane() != null && point instanceof ArrangerClipInsertionPoint acp && plan.clip() != null) {
                log("no clip selected: replacing the clip under the mouse");
                replaceClips(pick, List.of(plan.clip()), null, acp.wGt(), how);
                return;
            }
            // Samplers: every selected Sampler when 2 or more are selected and the mouse is over one of them
            if (point instanceof com.bitwig.flt.document.core.iface.clipboard.sample.SamplerResourceComponentSampleInsertionPoint s) {
                List<Selection.Sampler> samplers = Selection.selectedSamplers(s.wGt());
                boolean mine = false;
                for (Selection.Sampler x : samplers) if (Selection.within(s.wGt(), x.device())) mine = true;
                if (samplers.size() >= 2 && mine) {
                    replaceSamplers(pick, samplers, how);
                    return;
                }
            }

            // An arranger lane: over a clip, replace it at its start; else the start of the bar under the mouse
            spA lane = plan.lane();
            Set<Object> before = null;
            boolean replaced = false;
            DyF old = plan.clip();
            if (lane != null && point instanceof ArrangerClipInsertionPoint acp) {
                double beat = plan.beat();
                double start;
                if (old != null) {
                    start = old.ie();
                    replaced = true;
                    log(String.format("replacing the clip %.4f..%.4f under the mouse", old.ie(), old.oiY()));
                } else {
                    double bar = barLength(acp);
                    start = Math.floor(beat / bar + 1e-6) * bar;
                    log(String.format("beat %.4f snapped to the bar at %.4f (bar %.4f beats)", beat, start, bar));
                }
                point = new ArrangerClipInsertionPoint(lane, start, acp.wGt(), acp.ZRB());
            }

            // Deleting the last pick and starting the new insertion share one Undo step, where Bitwig allows
            com.bitwig.flt.document.core.master.dEy undo = null;
            if (replaced) {
                undo = new com.bitwig.flt.document.core.master.dEy();
                try {
                    log("undo step begun: " + undo.beI(lane, "Insert Random Sample"));
                } catch (Throwable t) {
                    log("beginning the undo step failed", t);
                    undo = null;
                }
                if (!delete(old)) log("the old clip stays; the new one is added at its start");
            }
            if (lane != null) before = events(lane);
            spA insertLane = lane;
            Set<Object> eventsBefore = before;
            boolean wasReplace = replaced;
            boolean started;
            try {
            started = point.beI(pick, how, new com.bitwig.base.async.Pv() {
                @Override
                public void taskCompleted() {
                    drf.EO().asyncExec(() -> inserted(pick, insertLane, eventsBefore, wasReplace));
                }

                @Override
                public void beI(Exception failure) {
                    log("Bitwig's import of " + pick + " failed", failure);
                    drf.EO().asyncExec(() -> toast("Couldn't insert " + pick.getName() + ": " + failure.getMessage()));
                }
            });
            } finally {
                if (undo != null) {
                    try {
                        undo.Gef();
                    } catch (Throwable t) {
                        log("ending the undo step failed", t);
                    }
                }
            }
            log("insertion started: " + started);
            if (!started) toast("Bitwig refused to insert " + pick.getName() + " there");
            lastFile = pick;
        } catch (Throwable t) {
            log("inserting failed", t);
            toast("Insert Random Sample failed: " + t);
        }
    }


    // ---------------------------------------------------------------- replacing clips: one Undo step, nothing dropped elsewhere

    private static final java.util.concurrent.ScheduledExecutorService TIMER =
        java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "random-sample-timer");
            t.setDaemon(true);
            return t;
        });

    /** How long Bitwig may take to read a sample before the replace gives up. */
    private static final long PREPARE_TIMEOUT_MS = 30_000;

    /**
     * Replaces arranger clips with one random sample. Bitwig first reads the sample without putting it
     * anywhere (nothing shows up in the arrangement). Once it is read, the old clips go and the new ones
     * come in at once, inside one Undo step: one Cmd+Z puts the old clips back.
     */
    private static void replaceClips(File pick, List<DyF> clips, GRp model, rBG editor, lYN how) {
        List<DyF> targets = new ArrayList<>(clips);
        targets.sort(Comparator.comparingDouble(DyF::ie));
        int n = targets.size();
        spA[] lanes = new spA[n];
        double[] starts = new double[n];
        double[] lengths = new double[n];
        for (int i = 0; i < n; i++) {
            DyF c = targets.get(i);
            lanes[i] = Selection.lane(c);
            starts[i] = c.ie();
            lengths[i] = c.oiY() - c.ie();
            if (lanes[i] == null) {
                toast("Can't find the clip's track");
                return;
            }
        }
        boolean keep = keepLength();
        boolean linked = linkedClips();
        log("replacing " + n + " clip(s) with " + pick.getName() + " (keep length " + keep + ", linked " + linked + ")");
        lastFile = pick;
        Uuc content = content(pick);
        // with "keep length" off, a new clip still ends where the next replaced clip on its lane starts
        double[] room = new double[n];
        for (int i = 0; i < n; i++) {
            room[i] = Double.MAX_VALUE;
            for (int j = 0; j < n; j++) {
                if (j != i && lanes[j] == lanes[i] && starts[j] > starts[i] + 1e-9) room[i] = Math.min(room[i], starts[j] - starts[i]);
            }
        }
        if (editor == null) log("no arranger editor found; inserting without one");
        ArrangerClipInsertionPoint first = new ArrangerClipInsertionPoint(lanes[0], starts[0], editor, null);
        prepare(first, content, how, System.currentTimeMillis(), () ->
            replaceNow(pick, content, how, first, targets, lanes, starts, lengths, room, keep, linked, model, editor));
    }

    /** Whether an insertion job still waits for Bitwig to read its file. */
    private static boolean waiting(ila job) {
        return job != null && "GqW".equals(job.getClass().getSimpleName());
    }

    /** Has Bitwig read the content for this place (no insertion), then runs {@code then} on the UI thread. */
    private static void prepare(OUi point, Uuc content, lYN how, long since, Runnable then) {
        try {
            ila job = point.beI(content, how);
            if (job == null) {
                log("Bitwig can't read the sample for this place");
                toast("Bitwig couldn't read " + content);
                return;
            }
            if (!waiting(job)) {
                log("sample read (" + job.getClass().getName() + ", " + (System.currentTimeMillis() - since) + " ms)");
                then.run();
                return;
            }
            if (System.currentTimeMillis() - since > PREPARE_TIMEOUT_MS) {
                toast("Bitwig took too long to read the sample");
                return;
            }
            try {
                job.Heb(); // starts reading the file; inserts nothing
            } catch (Throwable t) {
                log("reading the sample failed", t);
                toast("Bitwig couldn't read the sample: " + t.getMessage());
                return;
            }
            TIMER.schedule(() -> drf.EO().asyncExec(() -> prepare(point, content, how, since, then)),
                40, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Throwable t) {
            log("preparing the sample failed", t);
            toast("Replace with Random Sample failed: " + t);
        }
    }

    /** The sample is read: in one Undo step, delete the old clips and put the new ones in their places. */
    private static void replaceNow(File pick, Uuc content, lYN how, ArrangerClipInsertionPoint point, List<DyF> targets, spA[] lanes, double[] starts,
                                   double[] lengths, double[] room, boolean keep, boolean linked, GRp model, rBG editor) {
        com.bitwig.flt.document.core.master.dEy undo = beginUndo(lanes[0], "Replace with Random Sample");
        List<DyF> made = new ArrayList<>();
        boolean waitForFirst = false;
        Set<Object> all = Collections.newSetFromMap(new IdentityHashMap<>());
        try {
            for (DyF old : targets) {
                if (!delete(old)) log("  an old clip stays");
            }
            Set<Object> before = events(lanes[0]);
            all.addAll(allEvents(lanes));
            ila job = point.beI(content, how);
            log("  inserting with " + (job == null ? null : job.getClass().getName()) + (waiting(job) ? " (still reading: the clip may come in a second step)" : ""));
            if (job == null) {
                toast("Bitwig refused to insert " + pick.getName() + " there");
                return;
            }
            Runnable[] later = new Runnable[1];
            job.Gef(done(pick, () -> {
                if (later[0] != null) later[0].run();
            }));
            DyF first = newClip(lanes[0], before);
            if (first == null) {
                // Bitwig put it in later: the copies follow in a second step
                log("  the new clip isn't on the lane yet; the other clips follow when it is");
                waitForFirst = true;
                later[0] = () -> {
                    DyF f = newClip(lanes[0], before);
                    if (f == null) {
                        log("  the new clip never showed up");
                        return;
                    }
                    com.bitwig.flt.document.core.master.dEy second = beginUndo(lanes[0], "Replace with Random Sample");
                    List<DyF> m = new ArrayList<>();
                    try {
                        spread(f, lanes, starts, lengths, room, keep, linked, editor, m);
                        strays(lanes, all, m);
                    } finally {
                        endUndo(second);
                    }
                    reselect(model, m);
                };
            } else {
                spread(first, lanes, starts, lengths, room, keep, linked, editor, made);
                strays(lanes, all, made);
            }
        } catch (Throwable t) {
            log("replacing the clips failed", t);
            toast("Replace with Random Sample failed: " + t);
        } finally {
            endUndo(undo);
        }
        if (!waitForFirst) {
            log("replaced: " + made.size() + " new clip(s), one Undo step");
            reselect(model, made);
        }
    }

    /** The first clip is in: trim it if asked, and copy it to the other places. */
    private static void spread(DyF first, spA[] lanes, double[] starts, double[] lengths, double[] room, boolean keep, boolean linked,
                               ee editor, List<DyF> made) {
        log(String.format("  new clip %.4f..%.4f (wanted at %.4f)", first.ie(), first.oiY(), starts[0]));
        double natural = first.ckt();
        if (Math.abs(first.ie() - starts[0]) > 1e-6) {
            try {
                first.scr(starts[0]);
                log(String.format("  moved the new clip to %.4f..%.4f", first.ie(), first.oiY()));
            } catch (Throwable t) {
                log("  moving the new clip failed", t);
            }
        }
        fit(first, keep ? lengths[0] : Math.min(natural, room[0]));
        made.add(first);
        for (int i = 1; i < lanes.length; i++) {
            try {
                VfZ copy = first.LUX();
                m1k.beI(copy);
                copy.scr(starts[i]);
                double want = keep ? lengths[i] : Math.min(natural, room[i]);
                if (Math.abs(copy.ckt() - want) > 1e-6) copy.Bqk(want);
                Set<Object> before = events(lanes[i]);
                lanes[i].GGt().beI(copy, editor);
                DyF d = copy instanceof DyF x && !before.contains(x) ? x : newClip(lanes[i], before);
                if (d != null) made.add(d);
                log(String.format("  copy %d at %.4f..%.4f", i, copy.ie(), copy.oiY()));
            } catch (Throwable t) {
                log("  copying to place " + i + " failed", t);
            }
        }
        if (!linked) {
            // Bitwig's own Make Unique, on every new clip but the first
            for (int i = 1; i < made.size(); i++) {
                try {
                    made.get(i).el();
                } catch (Throwable t) {
                    log("  making clip " + i + " unique failed (it stays linked)", t);
                }
            }
            log("  made " + (made.size() - 1) + " clip(s) unique");
        }
    }

    /** Deletes, in the same Undo step, clips that showed up on these lanes but aren't the new ones. */
    private static void strays(spA[] lanes, Set<Object> before, List<DyF> made) {
        int n = 0;
        for (Object o : allEvents(lanes)) {
            if (!before.contains(o) && o instanceof DyF d && !Selection.containsSame(made, d)) {
                log(String.format("  removing an extra clip %.4f..%.4f", d.ie(), d.oiY()));
                if (delete(d)) n++;
            }
        }
        if (n > 0) log("  removed " + n + " extra clip(s)");
    }

    /** The events on all these lanes. */
    private static Set<Object> allEvents(spA[] lanes) {
        Set<Object> s = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Object> done = Collections.newSetFromMap(new IdentityHashMap<>());
        for (spA l : lanes) if (done.add(l)) s.addAll(events(l));
        return s;
    }

    /** Sets a clip's length, when it differs. */
    private static void fit(DyF clip, double length) {
        try {
            if (Math.abs(clip.ckt() - length) > 1e-6) clip.Bqk(length);
        } catch (Throwable t) {
            log("  setting the clip's length failed", t);
        }
    }

    /** A clip on the lane that wasn't there before. */
    private static DyF newClip(spA lane, Set<Object> before) {
        for (Object o : events(lane)) {
            if (!before.contains(o) && o instanceof DyF d) return d;
        }
        return null;
    }

    private static void reselect(GRp model, List<DyF> clips) {
        if (model == null || clips.isEmpty()) return;
        drf.EO().asyncExec(() -> Selection.select(model, clips));
    }

    // ---------------------------------------------------------------- replacing Samplers

    /** Gives every selected Sampler the same random sample, in one Undo step where Bitwig allows. */
    private static void replaceSamplers(File pick, List<Selection.Sampler> samplers, lYN how) {
        log("replacing the sample of " + samplers.size() + " Sampler(s) with " + pick.getName());
        com.bitwig.flt.document.core.master.dEy undo = beginUndo(samplers.get(0).device(), "Replace with Random Samples");
        try {
            for (Selection.Sampler s : samplers) {
                OUi point = new com.bitwig.flt.document.core.iface.clipboard.sample.SamplerResourceComponentSampleInsertionPoint(s.component(), null);
                log("  " + s.device() + " ← " + pick.getName());
                if (!point.beI(pick, how, done(pick, null))) log("  Bitwig refused " + pick.getName());
            }
        } finally {
            endUndo(undo);
        }
        lastFile = pick;
    }

    // ---------------------------------------------------------------- helpers

    private static com.bitwig.flt.document.core.master.dEy beginUndo(com.bitwig.ramona.core.ytz on, String label) {
        try {
            com.bitwig.flt.document.core.master.dEy undo = new com.bitwig.flt.document.core.master.dEy();
            log("undo step begun: " + undo.beI(on, label));
            return undo;
        } catch (Throwable t) {
            log("beginning the undo step failed", t);
            return null;
        }
    }

    private static void endUndo(com.bitwig.flt.document.core.master.dEy undo) {
        if (undo == null) return;
        try {
            undo.Gef();
        } catch (Throwable t) {
            log("ending the undo step failed", t);
        }
    }

    /** Logs Bitwig's report on an insertion, then runs {@code after} on the UI thread. */
    private static com.bitwig.base.async.Pv done(File pick, Runnable after) {
        return new com.bitwig.base.async.Pv() {
            @Override
            public void taskCompleted() {
                log("Bitwig reports " + pick.getName() + " inserted");
                if (after != null) drf.EO().asyncExec(after);
            }

            @Override
            public void beI(Exception failure) {
                log("Bitwig's import of " + pick + " failed", failure);
                drf.EO().asyncExec(() -> toast("Couldn't insert " + pick.getName() + ": " + failure.getMessage()));
            }
        };
    }

    /** One bar in beats (quarter notes), from the project's time signature; 4 if it can't be read. */
    private static double barLength(ArrangerClipInsertionPoint point) {
        try {
            bitwig.obf.TsE signature = point.Bqk().XzC().xDy(); // the project's transport, its time signature
            int numerator = signature.dvk().getIntegerValue();
            int denominator = signature.GwM().getIntegerValue();
            if (numerator > 0 && denominator > 0) return numerator * 4.0 / denominator;
            log("odd time signature " + numerator + "/" + denominator);
        } catch (Throwable t) {
            log("reading the time signature failed", t);
        }
        return 4;
    }

    /** A random file, not the last one picked when there's a choice. */
    private static File pick(List<File> files) {
        if (files.size() == 1) return files.get(0);
        for (int i = 0; i < 8; i++) {
            File f = files.get(ThreadLocalRandom.current().nextInt(files.size()));
            if (!f.equals(lastFile)) return f;
        }
        return files.get(ThreadLocalRandom.current().nextInt(files.size()));
    }

    /** After Bitwig reports the import done (for the log). */
    private static void inserted(File pick, spA lane, Set<Object> before, boolean replaced) {
        log("Bitwig reports " + pick.getName() + " inserted" + (replaced ? " (replacing the clip)" : ""));
        if (lane == null) return;
        for (Object o : events(lane)) {
            if (!before.contains(o) && o instanceof DyF d) log(String.format("new clip %.4f..%.4f beats", d.ie(), d.oiY()));
        }
    }

    /** The events on a lane. */
    static Set<Object> events(spA lane) {
        Set<Object> s = Collections.newSetFromMap(new IdentityHashMap<>());
        try (java.util.stream.Stream<?> events = lane.IKw()) {
            for (var it = events.iterator(); it.hasNext(); ) s.add(it.next());
        } catch (Throwable t) {
            log("listing the lane's events failed", t);
        }
        return s;
    }

    /** Deletes an audio event from its parent, as Strip Silence does. */
    private static boolean delete(DyF event) {
        try {
            Object parent = event.K_();
            log("deleting the old clip from " + (parent == null ? null : parent.getClass().getName()));
            if (parent instanceof PiG p) {
                p.Gef((gZu) event);
                return true;
            }
            log("its parent can't delete events; adding instead of replacing");
        } catch (Throwable t) {
            log("deleting the old clip failed; adding instead of replacing", t);
        }
        return false;
    }

    /** Files as Bitwig's content for a drop (the browser's own file drop). */
    static Uuc content(File file) {
        List<Lpf> list = new ArrayList<>();
        if (file != null) list.add(new Lpf(file));
        return new Uuc(list);
    }

    // ---------------------------------------------------------------- feedback and logging

    static void toast(String text) {
        log("toast: " + text);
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
