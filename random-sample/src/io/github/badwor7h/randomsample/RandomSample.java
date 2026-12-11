package io.github.badwor7h.randomsample;

import bitwig.obf.DyF;  // an audio event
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
import com.bitwig.flt.document.core.iface.clipboard.clip.ArrangerClipInsertionPoint;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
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

    static final String VERSION = "1.0.0";
    static final Bml.Mod MOD = Bml.mod("random-sample");
    static final String ACTION_ID = "random_sample_insert_at_pointer";
    static final String LABEL = "Insert Random Sample from Browser Results";

    /** Shown when the mouse isn't over a place this mod loads samples into. */
    static final String WHERE = "To load a random sample, point at a Sampler, a track lane or between devices";

    static final String REPLACE_ID = "random_sample_replace_at_pointer";
    static final String REPLACE_LABEL = "Replace with Random Sample from Browser Results";

    private static File lastFile;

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
            runAt(widget, mouse);
        } catch (Throwable t) {
            log("Insert Random Sample failed", t);
            toast("Insert Random Sample failed: " + t);
        }
    }

    /** Picks and inserts at a mouse position noted earlier (a right-click menu's). */
    static void runAt(Object widget, Pointer.Mouse mouse) {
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
            Library.samples(session, files -> insert(files, mouse), problem -> toast("Insert Random Sample: " + problem));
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

    private static void insert(List<File> files, Pointer.Mouse mouse) {
        try {
            if (files.isEmpty()) {
                toast("The browser shows no audio files here");
                return;
            }
            File pick = pick(files);
            log("picked " + pick + " (1 of " + files.size() + ")");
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
