package io.github.badwor7h.randomsample;

import bitwig.obf.dKU; // a drag event over a widget (as Bitwig sends while something is dragged)
import bitwig.obf.dKm; // a widget that takes drops: it says where dropped content goes
import bitwig.obf.dou; // a window's surface, which owns its input handler
import bitwig.obf.dqz; // a window's input handler: knows where the mouse was last
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwe; // a window's root widget
import bitwig.obf.OUi; // where dropped content goes (an insertion point)
import bitwig.obf.aaq; // dropped or pasted content
import com.bitwig.base.geom.IqI; // a point in whole pixels

import java.util.ArrayList;
import java.util.List;

/**
 * What is under the mouse: Bitwig's last mouse position in its window, the widgets under it from the
 * window down, and the first of them that takes a dropped sample there, asked exactly as Bitwig asks
 * while a file is dragged over it. Bitwig's UI thread.
 */
final class Pointer {
    private Pointer() { }

    /** The window the mouse is in and the position in it. */
    record Mouse(dwe window, dou surface, dqz input, double x, double y) { }

    /** A drop target and where the content would go. */
    record Target(dwF widget, OUi point, String chain) { }

    /** The root widget of a widget's window. */
    static dwF root(Object widget) {
        if (!(widget instanceof dwF w)) return null;
        for (int i = 0; i < 500 && w.oRH() != null; i++) w = w.oRH();
        return w;
    }

    /** Bitwig's last mouse position, from the input handler of the window {@code anyWidget} is in. */
    static Mouse mouse(Object anyWidget) {
        dwF root = root(anyWidget);
        if (!(root instanceof dwe window)) {
            RandomSample.log("the action's widget has no window: " + (root == null ? null : root.getClass().getName()));
            return null;
        }
        dou surface = window.kI_();
        if (surface == null) return null;
        dqz input = surface.unz;                 // the surface's input handler
        dwe mouseWindow = input.wGt;             // the window the last mouse event was in
        if (mouseWindow == null) mouseWindow = window;
        double x = input.Heb, y = input.iMb;     // where it was, in that window
        RandomSample.log(String.format("mouse at %.1f, %.1f in %s (action window %s, same=%s)",
            x, y, mouseWindow.getClass().getName(), window.getClass().getName(), mouseWindow == window));
        dou mouseSurface = mouseWindow.kI_();
        return new Mouse(mouseWindow, mouseSurface != null ? mouseSurface : surface, input, x, y);
    }

    /**
     * The widgets under the mouse, from the deepest up to the window, each with the mouse position in
     * its own coordinates. Walks the widget tree by each visible child's place in the window
     * ({@code kKc()}, as Bitwig maps a drop into a widget) and size, the topmost child first.
     * (Bitwig's own hit tests stopped at the docking area, {@code drN}, everywhere.)
     */
    /**
     * The widgets under the mouse, from the deepest up to the window, each with the mouse position in
     * its own coordinates. Walks the widget tree by each visible child's place in the window and size:
     * places ({@code kKc()}) are in the window's pixels like the mouse position, sizes ({@code iAR()},
     * {@code gPa()}) in layout units, so times the window's scale ({@code Lna()}, 1.75 on Dimik's Mac).
     * Panels lie in layers over each other (an empty overlay on top), so it takes the child whose
     * walk reaches deepest, the topmost one on a tie. (Bitwig's own hit tests stopped at the overlay.)
     */
    static List<Object[]> chain(Mouse m, boolean topmost) {
        double scale = 1;
        try {
            scale = m.window().Lna();
        } catch (Throwable t) {
            RandomSample.log("reading the window's scale failed", t);
        }
        int[] visits = {0};
        List<dwF> path = topmost ? topmost(m.window(), m.x(), m.y(), scale, visits, 0)
                                 : deepest(m.window(), m.x(), m.y(), scale, visits, 0);
        RandomSample.log(String.format("  %s walk: window scale %.3f, %d widgets looked at, %d deep",
            topmost ? "topmost" : "deepest", scale, visits[0], path.size()));
        List<Object[]> chain = new ArrayList<>();
        for (int i = path.size() - 1; i >= 0; i--) {
            dwF c = path.get(i);
            double lx = m.x(), ly = m.y();
            try {
                IqI at = c.kKc();
                lx = m.x() - at.MgQ();
                ly = m.y() - at.Anf();
            } catch (Throwable ignored) { }
            chain.add(new Object[] {c, lx, ly});
        }
        return chain;
    }

    /**
     * The path through the topmost visible child under the point at each level that holds something
     * there: a child with a widget of its own under the point, or a drop target. Skips empty overlays
     * but keeps a layer drawn over another, such as the Sampler's sample view over its waveform.
     */
    private static List<dwF> topmost(dwF w, double x, double y, double scale, int[] visits, int depth) {
        List<dwF> path = new ArrayList<>();
        path.add(w);
        if (depth >= 200 || visits[0] >= 50_000) return path;
        int n = 0;
        try {
            n = w.KkD();
        } catch (Throwable ignored) { }
        for (int i = n - 1; i >= 0; i--) {
            try {
                dwF c = w.n_(i);
                visits[0]++;
                if (c == null || !c.KrW()) continue;
                IqI at = c.kKc();
                double left = at.MgQ(), top = at.Anf();
                if (x < left || y < top || x >= left + c.iAR() * scale || y >= top + c.gPa() * scale) continue;
                List<dwF> sub = topmost(c, x, y, scale, visits, depth + 1);
                if (sub.size() > 1 || c instanceof dKm) {
                    path.addAll(sub);
                    return path;
                }
            } catch (Throwable ignored) { }
        }
        return path;
    }

    /** The deepest path of visible widgets under the point, from {@code w} down. */
    private static List<dwF> deepest(dwF w, double x, double y, double scale, int[] visits, int depth) {
        List<dwF> best = new ArrayList<>();
        if (depth < 200 && visits[0] < 50_000) {
            int n = 0;
            try {
                n = w.KkD();
            } catch (Throwable ignored) { }
            for (int i = n - 1; i >= 0; i--) { // the last child is drawn on top
                try {
                    dwF c = w.n_(i);
                    visits[0]++;
                    if (c == null || !c.KrW()) continue; // hidden
                    IqI at = c.kKc();                     // its place in the window, in pixels
                    double left = at.MgQ(), top = at.Anf();
                    if (x < left || y < top || x >= left + c.iAR() * scale || y >= top + c.gPa() * scale) continue;
                    List<dwF> sub = deepest(c, x, y, scale, visits, depth + 1);
                    if (sub.size() > best.size()) best = sub;
                } catch (Throwable ignored) { }
            }
        }
        List<dwF> path = new ArrayList<>();
        path.add(w);
        path.addAll(best);
        return path;
    }

    /**
     * The innermost widget under the mouse that takes {@code content} dropped there, and where it
     * would go, or null. Bitwig's own question to a drop target while a file is dragged over it.
     */
    static Target target(Mouse m, aaq content) {
        // 1. What Bitwig shows as hovered: its hover chain follows every mouse move.
        List<Object[]> hover = hoverChain(m);
        if (hover != null) {
            Target t = target(m, content, hover);
            if (t != null && sampleSlot(t)) return t;
            RandomSample.log("  hover chain gave " + (t == null ? "nothing" : t.point().getClass().getSimpleName()) + "; trying the position");
        }
        // 2. The widgets under the last mouse position.
        Target t = target(m, content, chain(m, true));
        return t != null ? t : target(m, content, chain(m, false));
    }

    /** A Sampler's or a multisample zone's own sample: the place to replace the sample, not the device. */
    static boolean sampleSlot(Target t) {
        String n = t.point().getClass().getName();
        return n.contains("Sampler") || n.contains("Multisample");
    }

    /**
     * Bitwig's hovered widgets, innermost first: the input handler's hover chain ({@code dqz.scr},
     * a {@code dqy} whose deque holds the hovered widgets that track hover, innermost on top) and
     * every parent up to the window.
     */
    @SuppressWarnings("rawtypes")
    static List<Object[]> hoverChain(Mouse m) {
        try {
            java.util.Deque hovered = ((bitwig.obf.dqy) m.input().scr).Gef;
            Object top = hovered == null ? null : hovered.peek();
            RandomSample.log("  hovered (innermost): " + (top == null ? null : top.getClass().getName())
                + ", " + (hovered == null ? 0 : hovered.size()) + " in the hover chain");
            if (!(top instanceof dwF w)) return null;
            List<Object[]> chain = new ArrayList<>();
            for (; w != null; w = w.oRH()) {
                double lx = m.x(), ly = m.y();
                try {
                    IqI at = w.kKc();
                    lx = m.x() - at.MgQ();
                    ly = m.y() - at.Anf();
                } catch (Throwable ignored) { }
                chain.add(new Object[] {w, lx, ly});
            }
            return chain;
        } catch (Throwable t) {
            RandomSample.log("reading Bitwig's hover chain failed", t);
            return null;
        }
    }

    private static Target target(Mouse m, aaq content, List<Object[]> chain) {
        Target t = firstTarget(m, content, chain);
        if (t == null || sampleSlot(t)) return t;
        // Over a Sampler (anywhere on the device, not only its waveform): its own sample, not the device
        // chain. The nearest widget around the mouse that holds a sample slot is the device under it.
        for (Object[] c : chain) {
            if (c[0] == t.widget()) break;
            Target slot = slotIn((dwF) c[0], m, content, new int[] {0});
            if (slot != null) {
                RandomSample.log("  the device under the mouse has a sample slot: " + slot.widget().getClass().getName());
                return slot;
            }
        }
        // Bitwig would replace the device under the mouse (its title strip, its side panel or frame): if that
        // device is a Sampler, its own sample slot instead. The slot whose sample component belongs to the
        // very device Bitwig would replace (the device at the drop's index in its chain).
        if (t.point() instanceof com.bitwig.flt.document.core.iface.clipboard.device.DeviceChainInsertionPoint chainPoint
                && String.valueOf(chainPoint).contains("shouldReplace=true")) {
            Object device = null;
            try {
                device = chainPoint.PJ3(); // the device the drop would replace
            } catch (Throwable e) {
                RandomSample.log("reading the device to replace failed", e);
            }
            List<Target> slots = new ArrayList<>();
            slotsIn(t.widget(), m, content, slots, new int[] {0});
            RandomSample.log("  Bitwig would replace " + (device == null ? null : device.getClass().getName()) + "; " + slots.size() + " sample slot(s) in the chain");
            for (Target slot : slots) {
                if (device != null && belongsTo(slot, device)) {
                    RandomSample.log("  that device is a Sampler: its sample slot (" + slot.widget().getClass().getName() + ") instead of replacing it");
                    return slot;
                }
            }
        }
        return t;
    }

    /** Whether a sample slot's component is part of {@code device} (walking up the document's parents). */
    private static boolean belongsTo(Target slot, Object device) {
        try {
            if (!(slot.point() instanceof com.bitwig.flt.document.core.iface.clipboard.sample.SamplerResourceComponentSampleInsertionPoint s)) return false;
            Object o = s.wGt(); // the Sampler's sample component
            for (int i = 0; i < 30 && o != null; i++) {
                if (o == device) return true;
                o = o instanceof com.bitwig.ramona.core.ytz y ? y.K_() : null;
            }
        } catch (Throwable e) {
            RandomSample.log("matching a sample slot to its device failed", e);
        }
        return false;
    }

    /** Every sample slot inside {@code w}. */
    private static void slotsIn(dwF w, Mouse m, aaq content, List<Target> out, int[] visits) {
        if (visits[0]++ > 20_000) return;
        Target t = slotHere(w, m, content);
        if (t != null) {
            out.add(t);
            return;
        }
        int n = 0;
        try {
            n = w.KkD();
        } catch (Throwable ignored) { }
        for (int i = 0; i < n; i++) {
            try {
                dwF c = w.n_(i);
                if (c != null && c.KrW()) slotsIn(c, m, content, out, visits);
            } catch (Throwable ignored) { }
        }
    }

    /** {@code w} itself as a sample slot, or null. */
    private static Target slotHere(dwF w, Mouse m, aaq content) {
        if (!(w instanceof dKm target)) return null;
        try {
            if (!target.kY_()) return null;
            IqI at = w.kKc();
            dKU event = new dKU(w, m.surface(), System.nanoTime(), m.input().wLf, false, m.input().mEL,
                m.x() - at.MgQ(), m.y() - at.Anf(), m.x(), m.y(), 0, 0, 0, 0, null);
            OUi point = target.beI(content, event);
            if (point == null || !point.byf(content)) return null;
            OUi exact = point.beI(content);
            Target t = new Target(w, exact != null ? exact : point, "");
            return sampleSlot(t) ? t : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** A sample slot (Sampler or multisample zone drop target) inside {@code w}, depth first. */
    private static Target slotIn(dwF w, Mouse m, aaq content, int[] visits) {
        if (visits[0]++ > 5_000) return null;
        if (w instanceof dKm target) {
            try {
                if (target.kY_()) {
                    IqI at = w.kKc();
                    double lx = m.x() - at.MgQ(), ly = m.y() - at.Anf();
                    dKU event = new dKU(w, m.surface(), System.nanoTime(), m.input().wLf, false, m.input().mEL,
                        lx, ly, m.x(), m.y(), 0, 0, 0, 0, null);
                    OUi point = target.beI(content, event);
                    if (point != null && point.byf(content)) {
                        OUi exact = point.beI(content);
                        Target t = new Target(w, exact != null ? exact : point, "");
                        if (sampleSlot(t)) return t;
                    }
                }
            } catch (Throwable ignored) { }
        }
        int n = 0;
        try {
            n = w.KkD();
        } catch (Throwable ignored) { }
        for (int i = 0; i < n; i++) {
            try {
                dwF c = w.n_(i);
                if (c == null || !c.KrW()) continue;
                Target t = slotIn(c, m, content, visits);
                if (t != null) return t;
            } catch (Throwable ignored) { }
        }
        return null;
    }

    private static Target firstTarget(Mouse m, aaq content, List<Object[]> chain) {
        StringBuilder names = new StringBuilder();
        for (Object[] c : chain) names.append(c[0].getClass().getName()).append(c[0] instanceof dKm ? "*" : "").append(" < ");
        RandomSample.log("under the mouse, deepest first (* takes drops): " + names);
        for (Object[] c : chain) {
            if (!(c[0] instanceof dKm target)) continue;
            dwF widget = (dwF) c[0];
            String name = widget.getClass().getName();
            try {
                if (!target.kY_()) {
                    RandomSample.log("  " + name + " takes no drops now");
                    continue;
                }
                double lx = (Double) c[1], ly = (Double) c[2];
                dKU event = new dKU(widget, m.surface(), System.nanoTime(), m.input().wLf, false, m.input().mEL,
                    lx, ly, m.x(), m.y(), 0, 0, 0, 0, null);
                OUi point = target.beI(content, event);
                if (point == null) {
                    RandomSample.log("  " + name + ": no place for the sample here");
                    continue;
                }
                boolean takes = point.byf(content);
                RandomSample.log(String.format("  %s at %.1f, %.1f: %s, takes it=%s", name, lx, ly, point, takes));
                if (!takes) continue;
                OUi exact = point.beI(content); // as Bitwig settles the point for this content
                return new Target(widget, exact != null ? exact : point, names.toString());
            } catch (Throwable t) {
                RandomSample.log("  asking " + name + " where a sample would go failed", t);
            }
        }
        return null;
    }
}
