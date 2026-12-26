package io.github.badwor7h.rememberwindowlayout;

import bitwig.obf.aDE; // Bitwig's main windows, as the display profile in use lays them out
import bitwig.obf.aDs; // one of Bitwig's main windows
import bitwig.obf.dSg; // a monitor
import bitwig.obf.dSm; // the connected monitors
import bitwig.obf.dqO; // a window position provider: a fixed position
import bitwig.obf.dqP; // a window size provider: a fixed size in pixels
import bitwig.obf.drf; // the application, for running code later on the UI thread
import bitwig.obf.dRi; // a monitor, as windows take it
import bitwig.obf.dxE; // a window position provider
import bitwig.obf.dxF; // a window size provider
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.app.Hvv; // Bitwig Studio's application object
import com.bitwig.flt.prefs.p1W; // Bitwig's preferences
import com.bitwig.windowing_system.mLC; // a window's state: beI = normal, Gef = maximized, sCA = minimized, MgQ = full screen
import io.github.badwor7h.rememberwindowlayout.Setups.Rect;
import io.github.badwor7h.rememberwindowlayout.Setups.Setup;
import io.github.badwor7h.rememberwindowlayout.Setups.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.TimerTask;

/**
 * Interface: Remember Window Layout.
 *
 * Remembers where Bitwig's main windows are, for each arrangement of monitors, and opens them there.
 *
 * Bitwig makes its main windows anew at startup, when a monitor is connected or disconnected, and when the
 * display profile changes. Each time, this mod gives the new windows the places saved for the monitors now
 * connected, before they're shown, and checks them shortly after. It saves when a window was moved or resized.
 * All of it runs on Bitwig's UI thread.
 *
 * Bitwig saves the places too, but with the monitor each window was opened on, even after it's moved to another.
 * It then finds the saved place outside that monitor and drops it. Here the monitor comes from the place itself.
 */
public final class WindowLayout {
    static final String ID = "remember-window-layout";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);

    private static final String ENABLED = "enabled", SETUPS = "setups";
    /** After the windows are shown: when they're checked, and from when on moves count as the user's. */
    private static final long[] CHECKS = {500, 1500};
    private static final long SETTLED = 2500;
    /**
     * A moved window is saved this long after the move, and only if the same monitors are still connected:
     * the system moves windows itself when a monitor goes, just before Bitwig learns of it.
     */
    private static final long KEEP_AFTER = 2500;

    private static List<Setup> setups;
    private static aDE windows;       // the windows in use
    private static List<Rect> madeFor; // the monitors they were made for
    private static Setup restored;    // what they were given, or null
    private static boolean settled, changed;
    private static Setup pending;     // seen after a move, not saved yet
    private static TimerTask pendingTimer;

    private WindowLayout() { }

    // ---------------------------------------------------------------- settings

    static boolean enabled() {
        return MOD.settings().getBoolean(ENABLED, true);
    }

    static void setEnabled(boolean on) {
        MOD.settings().putBoolean(ENABLED, on);
    }

    private static List<Setup> setups() {
        if (setups == null) setups = Setups.parse(MOD.settings().get(SETUPS, ""));
        return setups;
    }

    private static void save(Setup s) {
        if (!setups().isEmpty() && setups().get(0).equals(s)) return;
        setups = Setups.with(setups(), s);
        MOD.settings().put(SETUPS, Setups.format(setups));
    }

    // ---------------------------------------------------------------- hooks

    /** The main windows were made, with the places Bitwig saved or its own defaults, and aren't shown yet. */
    @Hook(target = aDE.class, method = "H_()V", at = At.BEFORE_RETURN, id = "windows-made")
    public static void windowsMade(@This aDE made) {
        try {
            windows = made;
            restored = null;
            settled = changed = false;
            drop();
            String profile = profile(made);
            List<Rect> displays = madeFor = displays();
            if (!enabled() || displays.isEmpty()) return;
            Setup s = Setups.find(setups(), profile, displays);
            if (s == null) s = maximizedAsBefore(made, profile, displays);
            if (s == null) return;
            List<aDs> list = list(made);
            for (int i = 0; i < list.size() && i < s.windows().size(); i++) place(list.get(i), s.windows().get(i), displays);
            restored = s;
        } catch (Throwable t) {
            failed("giving the windows their places failed", t);
        }
    }

    /** The main windows were shown (or hidden). */
    @Hook(target = aDE.class, method = "beI(Z)V", at = At.BEFORE_RETURN, id = "windows-shown")
    public static void windowsShown(@This aDE shown) {
        try {
            if (shown != windows || settled) return;
            for (long ms : CHECKS) later(() -> check(shown), ms);
            later(() -> settle(shown), SETTLED);
        } catch (Throwable t) {
            failed("starting the checks failed", t);
        }
    }

    /** Bitwig stores its windows' places: half a second after one was moved or resized. */
    @Hook(target = p1W.class, method = "rw3()V", at = At.BEFORE_RETURN, id = "windows-moved")
    public static void windowsMoved(@This p1W preferences) {
        try {
            if (!enabled() || windows == null || !settled) return;
            drop();
            if (!displays().equals(madeFor)) { // moved by the system, as a monitor came or went
                aDE of = windows;
                later(() -> adopt(of), KEEP_AFTER);
                return;
            }
            changed = true;
            Setup seen = look(windows);
            if (seen == null) return;
            aDE of = windows;
            pending = seen;
            pendingTimer = later(() -> { if (of == windows) keep(); }, KEEP_AFTER);
        } catch (Throwable t) {
            failed("reading the windows' places failed", t);
        }
    }

    /** The main windows are about to be closed: Bitwig quits, or makes them anew. */
    @Hook(target = aDE.class, method = "iy_()V", at = At.ENTRY, id = "windows-closing")
    public static void windowsClosing(@This aDE closing) {
        try {
            if (closing != windows) return;
            if (enabled() && settled && changed && displays().equals(madeFor)) {
                Setup seen = look(closing);
                if (seen != null) pending = seen;
                keep();
            }
            drop();
            windows = null;
        } catch (Throwable t) {
            failed("saving the windows' places failed", t);
        }
    }

    // ---------------------------------------------------------------- restoring

    /** New monitors: if the windows were maximized last time, they start maximized here too. */
    private static Setup maximizedAsBefore(aDE made, String profile, List<Rect> displays) {
        if (setups().isEmpty()) return null;
        List<Window> last = setups().get(0).windows();
        for (Window w : last) if (w.mode() != Setups.MAXIMIZED) return null;
        List<Window> now = new ArrayList<>();
        for (int i = 0; i < list(made).size(); i++) {
            int d = Math.min(i, displays.size() - 1);
            now.add(new Window(d, Setups.MAXIMIZED, null, displays.get(d)));
        }
        return new Setup(profile, displays, now);
    }

    /** Gives a window that isn't shown yet its monitor, place and state, as Bitwig does with the ones it saved. */
    private static void place(aDs window, Window saved, List<Rect> displays) {
        Rect r = Setups.opening(saved, displays);
        dSg monitor = monitors().unz(saved.display()); // unz: the monitor at a position in the list
        window.beI((dRi) monitor);
        window.beI((dxE) new dqO((long) r.x(), (long) r.y()));
        window.beI((dxF) new dqP((long) r.w(), (long) r.h()));
        window.beI(saved.mode() == Setups.MAXIMIZED ? mLC.Gef : saved.mode() == Setups.FULLSCREEN ? mLC.MgQ : mLC.beI);
    }

    /** Looks at the shown windows, and moves one that isn't where it should be. */
    private static void check(aDE shown) {
        if (shown != windows) return;
        Setup now = look(shown);
        if (restored == null || now == null || !now.isFor(restored.profile(), restored.displays())) return;
        List<aDs> list = list(shown);
        for (int i = 0; i < list.size() && i < restored.windows().size(); i++) {
            Window want = restored.windows().get(i), is = now.windows().get(i);
            if (want.mode() == Setups.FULLSCREEN || is.mode() == Setups.FULLSCREEN) continue;
            if (want.mode() == Setups.MAXIMIZED && is.mode() == Setups.MAXIMIZED && is.display() == want.display()) continue;
            Rect r = Setups.onScreen(want.shown(), want.display(), restored.displays());
            if (is.shown().near(r, 4)) continue;
            list.get(i).beI((long) r.x(), (long) r.y(), (long) r.w(), (long) r.h()); // sets a window's bounds
        }
    }

    /** The monitors changed and Bitwig kept its windows (it normally makes them anew): move them to their places. */
    private static void adopt(aDE of) {
        if (of != windows || !settled || displays().equals(madeFor)) return;
        madeFor = displays();
        restored = Setups.find(setups(), profile(of), madeFor);
        settled = changed = false;
        check(of);
        later(() -> settle(of), SETTLED);
    }

    private static void settle(aDE shown) {
        if (shown != windows || settled) return;
        settled = true;
        Setup now = look(shown);
        // The first time on these monitors: save what's there. Otherwise only the user's own moves are saved.
        if (enabled() && restored == null && now != null) save(now);
    }

    // ---------------------------------------------------------------- saving

    private static void keep() {
        Setup s = pending;
        drop();
        if (s == null || !s.displays().equals(madeFor) || !s.isFor(profile(windows), displays())) return;
        changed = false;
        save(s);
    }

    private static void drop() {
        pending = null;
        if (pendingTimer != null) pendingTimer.cancel();
        pendingTimer = null;
    }

    /** The windows as they are now; null if one is hidden or minimized. */
    private static Setup look(aDE of) {
        String profile = profile(of);
        List<Rect> displays = displays();
        Setup before = Setups.find(setups(), profile, displays);
        List<Window> out = new ArrayList<>();
        for (aDs w : list(of)) {
            mLC state = w.Lak(); // Lak: the window's state
            if (!w.vTn() || state == mLC.sCA) return null; // vTn: it's shown
            Rect r = new Rect((int) w.um(), (int) w.KLw(), (int) w.rtK(), (int) w.cBV()); // x, y, width, height
            // By its place: the monitor Bitwig names for it (vTt) stays the one it was opened on, also after it's moved.
            int d = Setups.displayOf(r, displays, -1);
            if (d < 0) return null;
            char mode = state == mLC.Gef ? Setups.MAXIMIZED : state == mLC.MgQ ? Setups.FULLSCREEN : Setups.NORMAL;
            int i = out.size();
            out.add(Setups.window(d, mode, r, before != null && i < before.windows().size() ? before.windows().get(i) : null));
        }
        return out.isEmpty() ? null : new Setup(profile, displays, out);
    }

    // ---------------------------------------------------------------- Bitwig

    private static dSm monitors() {
        return Hvv.mEL().GwM().JTf(); // the application's screen's monitors
    }

    private static List<Rect> displays() {
        dSm all = monitors();
        List<Rect> out = new ArrayList<>();
        for (int i = 0; i < all.kwH(); i++) out.add(rect(all.unz(i))); // kwH: how many
        return out;
    }

    private static Rect rect(dSg m) {
        return new Rect(m.nhI(), m.fmw(), m.neH(), m.XnJ()); // x, y, width, height
    }

    private static String profile(aDE of) {
        return of.kwH().LYs(); // kwH: the display profile; LYs: its ID
    }

    @SuppressWarnings("unchecked")
    private static List<aDs> list(aDE of) {
        return (List<aDs>) of.JTf(); // its windows
    }

    private static TimerTask later(Runnable run, long ms) {
        return drf.EO().beI(() -> { // runs once on the UI thread, after a while
            try {
                run.run();
            } catch (Throwable t) {
                failed("a check failed", t);
            }
        }, ms);
    }

    // ---------------------------------------------------------------- log (failures only, once)

    private static boolean failedOnce;

    static void failed(String text, Throwable t) {
        if (failedOnce) return;
        failedOnce = true;
        MOD.log(text, t);
    }
}
