package io.github.badwor7h.closepluginwindows;

import bml.actions.ActionContext;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.master.CmH; // a project
import com.bitwig.flt.document.core.master.device.BsG; // a project's device windows: sCA the open ones, unz true while Bitwig hides them all (project not in front)
import com.bitwig.flt.document.core.master.device.sgH; // a device: bqN() window shown, zNO() hide it, XUO(true) show it (as its window button does)
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * One action: closes every open plug-in window and Bitwig device window of the project in front.
 * Pressed again while none is open, it reopens the windows it closed.
 */
public final class ClosePluginWindows {
    static final String ID = "close-plugin-windows";
    static final String VERSION = "1.0.1";
    static final Bml.Mod MOD = Bml.mod(ID);

    /** Every project's window list, held weakly so closed projects go. */
    private static final List<WeakReference<BsG>> MANAGERS = new ArrayList<>();

    /** The windows the last press closed, with the list they were in. */
    private record Closed(WeakReference<BsG> manager, WeakReference<sgH> device) {
    }

    private static final List<Closed> CLOSED = new ArrayList<>();

    private ClosePluginWindows() {
    }

    /** Notes each project's device-window list as Bitwig makes it. */
    @Hook(target = BsG.class, method = "<init>", at = At.BEFORE_RETURN, id = "note-device-window-list")
    public static void noteManager(@This BsG manager) {
        synchronized (MANAGERS) {
            MANAGERS.removeIf(r -> r.get() == null);
            MANAGERS.add(new WeakReference<>(manager));
        }
        log("noted a project's device-window list (" + MANAGERS.size() + " known)");
    }

    static void run(ActionContext context) {
        try {
            List<BsG> active = activeManagers();
            List<Closed> closing = new ArrayList<>();
            for (BsG m : active) {
                List<Object> open;
                try {
                    open = new ArrayList<>(m.sCA); // copy: closing removes from it
                } catch (Throwable t) {
                    log("reading the open-window list failed", t);
                    continue;
                }
                for (Object o : open) {
                    if (o instanceof sgH d && isShown(d)) closing.add(new Closed(new WeakReference<>(m), new WeakReference<>(d)));
                }
            }
            log("run: " + active.size() + " project(s) in front, " + closing.size() + " window(s) open");
            if (!closing.isEmpty()) {
                int n = 0;
                for (Closed c : closing) {
                    sgH d = c.device.get();
                    try {
                        d.zNO();
                        n++;
                        log("closed " + name(d) + " (" + d.getClass().getSimpleName() + ")");
                    } catch (Throwable t) {
                        log("closing " + name(d) + " failed", t);
                    }
                }
                synchronized (CLOSED) {
                    CLOSED.clear();
                    CLOSED.addAll(closing);
                }
                log("closed " + n + " of " + closing.size());
                return;
            }
            reopen(active);
        } catch (Throwable t) {
            log("run failed", t);
        }
    }

    /** Nothing open: reopen the windows the last press closed, in projects that are still in front. */
    private static void reopen(List<BsG> active) {
        List<Closed> toOpen;
        synchronized (CLOSED) {
            toOpen = new ArrayList<>(CLOSED);
            CLOSED.clear();
        }
        if (toOpen.isEmpty()) {
            log("nothing open and nothing to reopen");
            return;
        }
        int n = 0;
        for (Closed c : toOpen) {
            BsG m = c.manager.get();
            sgH d = c.device.get();
            if (m == null || d == null || !active.contains(m)) {
                log("skipped a window: its project is gone or not in front");
                continue;
            }
            try {
                CmH project = d.cc_();
                if (project == null || project != m.Gef) {
                    log("skipped " + name(d) + ": no longer in the project");
                    continue;
                }
                d.XUO(true);
                n++;
                log("reopened " + name(d));
            } catch (Throwable t) {
                log("reopening " + name(d) + " failed", t);
            }
        }
        log("reopened " + n + " of " + toOpen.size());
    }

    /** The window lists of projects Bitwig isn't hiding (the project in front). */
    private static List<BsG> activeManagers() {
        List<BsG> out = new ArrayList<>();
        synchronized (MANAGERS) {
            MANAGERS.removeIf(r -> r.get() == null);
            for (WeakReference<BsG> r : MANAGERS) {
                BsG m = r.get();
                if (m == null) continue;
                try {
                    if (!m.unz) out.add(m);
                } catch (Throwable t) {
                    log("reading a list's hidden flag failed", t);
                }
            }
        }
        return out;
    }

    private static boolean isShown(sgH d) {
        try {
            return d.bqN();
        } catch (Throwable t) {
            log("bqN failed", t);
            return false;
        }
    }

    private static String name(sgH d) {
        if (d == null) return "(gone)";
        try {
            String s = d.af();
            return s == null ? "?" : s;
        } catch (Throwable t) {
            return "?";
        }
    }

    static void log(String s) {
        MOD.log(s);
    }

    static void log(String s, Throwable t) {
        MOD.log(s, t);
    }
}
