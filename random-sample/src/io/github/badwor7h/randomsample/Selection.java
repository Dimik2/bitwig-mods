package io.github.badwor7h.randomsample;

import bitwig.obf.DKS;  // a Sampler's sample component
import bitwig.obf.DyF;  // an audio event (clip)
import bitwig.obf.GRp;  // a selection model
import bitwig.obf.ZSE;  // a selection's list of objects
import bitwig.obf.bjs;  // the timeline's clip selection
import bitwig.obf.bju;  // a view's selection
import bitwig.obf.bjw;  // a timeline's selection group (clips, time, and the arranger editor)
import bitwig.obf.duY;  // a widget that carries a view's selection
import bitwig.obf.rBG;  // the arranger editor, for insertion points
import bitwig.obf.dwF;  // a widget
import bitwig.obf.spA;  // an arranger lane
import com.bitwig.ramona.core.IqI;
import com.bitwig.ramona.core.m1k;
import com.bitwig.ramona.core.ytz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Reads what is selected: arranger clips (Cmd+click or a mouse-drag rectangle) and Sampler devices. */
final class Selection {
    private Selection() { }

    /** Selected clips and the selection model that holds them (to select the new clips afterwards). */
    record Clips(GRp model, List<DyF> clips, rBG editor) { }

    /** A selected Sampler and its sample component. */
    record Sampler(ytz device, DKS component) { }

    /**
     * The selected arranger clips, wherever the mouse is: first the action's own selection, then the clip
     * selection of every timeline in {@code window}. Null when no clip is selected.
     */
    static Clips clipSelection(Object context, dwF window) {
        RandomSample.log("selection: action selection " + (context == null ? null : context.getClass().getName()));
        Clips c = fromView(context instanceof bju b ? b : null, "action selection");
        if (c != null) return c;
        if (window == null) return null;
        List<dwF> stack = new ArrayList<>();
        stack.add(window);
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        int visits = 0;
        while (!stack.isEmpty() && visits++ < 200_000) {
            dwF w = stack.remove(stack.size() - 1);
            try {
                if (w instanceof duY d) {
                    Object v = d.scr();
                    bjw group = v instanceof bjw g ? g : v instanceof bju b ? b.lU_() : null;
                    if (group != null && seen.add(group)) {
                        c = fromGroup(group, w.getClass().getName());
                        if (c != null) return c;
                    }
                }
                int n = w.KkD();
                for (int i = n - 1; i >= 0; i--) {
                    dwF ch = w.n_(i);
                    if (ch != null) stack.add(ch);
                }
            } catch (Throwable ignored) { }
        }
        RandomSample.log("selection: no selected clips (" + seen.size() + " timeline(s) looked at)");
        return null;
    }

    private static Clips fromView(bju view, String where) {
        if (view == null) return null;
        try {
            if (view instanceof bjs s) return of(s, view.lU_(), where);
            return view.lU_() == null ? null : fromGroup(view.lU_(), where);
        } catch (Throwable t) {
            RandomSample.log("reading the clip selection failed", t);
            return null;
        }
    }

    private static Clips fromGroup(bjw group, String where) {
        try {
            return of(group.MgQ(), group, where);
        } catch (Throwable t) {
            RandomSample.log("reading a timeline's clips failed", t);
            return null;
        }
    }

    private static Clips of(bjs clips, bjw group, String where) {
        if (clips == null) return null;
        Set<Object> objects = Collections.newSetFromMap(new IdentityHashMap<>());
        add(objects, clips);
        List<DyF> found = clips(objects);
        if (objects.isEmpty()) return null;
        RandomSample.log("selection (" + where + "): " + objects.size() + " object(s), " + found.size() + " arranger clip(s)"
            + (objects.size() > found.size() ? " " + kinds(objects) : ""));
        if (found.isEmpty()) return null;
        rBG editor = null;
        try {
            if (group != null) editor = group.mR_();
        } catch (Throwable t) {
            RandomSample.log("reading the arranger editor failed", t);
        }
        return new Clips(clips.unz(), found, editor);
    }

    private static void add(Set<Object> into, bju selection) {
        try {
            if (selection.unz().ogS() instanceof ZSE list) into.addAll(list.bJ_());
        } catch (Throwable t) {
            RandomSample.log("reading a selection failed", t);
        }
    }

    /** The class names of selected objects, for the log. */
    private static String kinds(Set<Object> objects) {
        Set<String> names = new java.util.TreeSet<>();
        for (Object o : objects) names.add(o == null ? "null" : o.getClass().getName());
        return names.toString();
    }

    /** Audio clips that sit on an arranger lane. */
    static List<DyF> clips(Set<Object> objects) {
        List<DyF> out = new ArrayList<>();
        for (Object o : objects) {
            if (o instanceof DyF d && lane(d) != null) out.add(d);
        }
        return out;
    }

    /** The arranger lane a clip is on (null for an event inside a clip, as in the detail editor). */
    static spA lane(DyF clip) {
        Object o = clip;
        for (int i = 0; i < 12 && o instanceof ytz y; i++) {
            o = y.K_();
            if (o instanceof spA lane) return lane;
            if (o instanceof DyF) return null;
        }
        return null;
    }

    /** Selects these objects in place of the current selection. */
    static void select(GRp model, List<?> objects) {
        try {
            model.beI(new ArrayList<>(objects));
            RandomSample.log("selected " + objects.size() + " new clip(s)");
        } catch (Throwable t) {
            RandomSample.log("selecting the new clips failed", t);
        }
    }

    /** The selected Samplers of the device chain that holds {@code component}. */
    static List<Sampler> selectedSamplers(Object component) {
        List<Sampler> out = new ArrayList<>();
        try {
            com.bitwig.flt.document.core.master.device.sgH device = null;
            Object o = component;
            for (int i = 0; i < 30 && o instanceof ytz y; i++) {
                if (y instanceof com.bitwig.flt.document.core.master.device.sgH d) {
                    device = d;
                    break;
                }
                o = y.K_();
            }
            if (device == null) {
                RandomSample.log("no device above the sample component");
                return out;
            }
            Set<Object> objects = Collections.newSetFromMap(new IdentityHashMap<>());
            objects.addAll(device.r1f().Zzg().qaW().MgQ());
            out = samplers(objects);
            RandomSample.log("device selection: " + objects.size() + " device(s), " + out.size() + " Sampler(s)");
        } catch (Throwable t) {
            RandomSample.log("reading the device selection failed", t);
        }
        return out;
    }

    static List<Sampler> samplers(Set<Object> objects) {
        List<Sampler> out = new ArrayList<>();
        for (Object o : objects) {
            DKS c = sampleComponent(o);
            if (c != null) out.add(new Sampler((ytz) o, c));
        }
        return out;
    }

    /** The one sample component of a Sampler device, else null. */
    static DKS sampleComponent(Object device) {
        try {
            if (!(device instanceof ytz) || !(device instanceof IqI iqi)) return null;
            List<?> found = m1k.beI(iqi, DKS.class, null);
            if (found == null || found.size() != 1) return null;
            return found.get(0) instanceof DKS d ? d : null;
        } catch (Throwable t) {
            RandomSample.log("looking for a sample component failed", t);
            return null;
        }
    }

    /** Whether {@code inner} is {@code outer} or inside it. */
    static boolean within(Object inner, Object outer) {
        Object o = inner;
        for (int i = 0; i < 40 && o != null; i++) {
            if (o == outer) return true;
            o = o instanceof ytz y ? y.K_() : null;
        }
        return false;
    }

    /** Whether the list holds this very object. */
    static boolean containsSame(List<?> list, Object o) {
        for (Object x : list) if (x == o) return true;
        return false;
    }
}
