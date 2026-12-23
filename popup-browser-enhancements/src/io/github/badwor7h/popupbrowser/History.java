package io.github.badwor7h.popupbrowser;

import bitwig.obf.DL; // a filter
import bitwig.obf.HLP; // a size rule
import bitwig.obf.Jy; // a browser session: source, filters, search text, selection
import bitwig.obf.WV; // a browser source
import bitwig.obf.cFX; // the pop-up browser
import bitwig.obf.cjx; // a fixed size, in units
import bitwig.obf.dBz; // a button
import bitwig.obf.drf; // Bitwig's UI thread
import bitwig.obf.dwF; // a widget

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * What a pop-up browser showed before: a copy of its session each time presets are opened or the source changes, both of
 * which clear the filters, and each time a click changes a filter, which can clear a selection of several values. The
 * Back button puts the last copy back. Copying and putting back are Bitwig's own, as its "Show Presets" button does them
 * when it's pressed again.
 */
final class History {
    private static final int LIMIT = 30;
    /** Opening presets also changes the source: one step, not two. */
    private static final long SAME_STEP_NANOS = 150_000_000L;

    /** The histories of the open pop-up browsers, by session. Used on Bitwig's UI thread. */
    private static final Map<Jy, History> OPEN = new IdentityHashMap<>();

    private final cFX browser;
    private final Jy session;
    private final Deque<Jy> steps = new ArrayDeque<>();
    private final dBz button;
    private boolean goingBack;
    private long lastStep;
    /** The session before the last mouse press or after the last change, and its filters in words. */
    private Jy before;
    private String beforeState;
    /** Whether the mouse was pressed since the filters were last compared. Changes without that are Bitwig's own. */
    private boolean pressed;
    private boolean comparing;

    private History(cFX browser, Jy session) {
        this.browser = browser;
        this.session = session;
        button = dBz.cdX(); // an icon button
        button.byf("fold_arrow_left_big.svg"); // its icon
        button.mEL("Hover Icon button"); // its style
        button.a_((HLP) new cjx(27L)); // its width
        button.Gef((HLP) new cjx(PopupBrowser.searchHeight())); // its height: the search field's
        button.scr("Back to the previous source and filters"); // its tooltip
        button.sCA((Runnable) this::back); // a click
        showState();
    }

    /** Starts a history for a pop-up browser that's being built, and gives its Back button. */
    static dwF start(cFX browser, Jy session) {
        History history = new History(browser, session);
        History replaced = OPEN.get(session); // the layout was switched in the open window
        if (replaced != null) {
            history.steps.addAll(replaced.steps);
            history.showState();
        }
        OPEN.put(session, history);
        return history.button;
    }

    /** Whether a session is that of an open pop-up browser. */
    static boolean isOpen(Object session) {
        return OPEN.containsKey(session);
    }

    /** The pop-up browser is closed. */
    static void end(cFX browser) {
        OPEN.values().removeIf(h -> h.browser == browser);
    }

    /** Presets are about to be shown. */
    static void beforePresets(Jy session) {
        History history = OPEN.get(session);
        if (history != null) history.keep();
    }

    /** The source is about to change. */
    static void beforeSource(Jy session, WV source) {
        History history = OPEN.get(session);
        if (history != null && !Objects.equals(session.GKF(), source)) history.keep(); // GKF(): the source now
    }

    /** The mouse is about to be pressed somewhere: what it changes, if anything, is known only later. */
    static void mousePressed() {
        for (History history : OPEN.values()) {
            try {
                history.look();
                history.pressed = true;
            } catch (Throwable t) {
                PopupBrowser.log("history: could not look before a click", t);
            }
        }
    }

    /** A filter is changing: compared when Bitwig is done with this click. */
    static void filtersChanged(Jy session) {
        History history = OPEN.get(session);
        if (history == null || history.comparing) return;
        history.comparing = true;
        drf.EO().asyncExec(history::compare);
    }

    private void look() {
        before = session.BBg(true);
        beforeState = state();
    }

    private void compare() {
        comparing = false;
        if (OPEN.get(session) != this) return; // closed
        try {
            if (pressed && before != null && !goingBack && System.nanoTime() - lastStep >= SAME_STEP_NANOS && !state().equals(beforeState)) {
                push(before);
            }
            pressed = false;
            look();
        } catch (Throwable t) {
            PopupBrowser.log("history: could not compare the filters", t);
        }
    }

    /** The source, favorites and filters with their selected values. */
    private String state() {
        StringBuilder state = new StringBuilder().append(session.GKF()).append('|').append(session.VsA());
        for (Object each : session.IDq()) {
            DL filter = (DL) each;
            state.append('|').append(filter.BCC()).append(filter.UnB() ? "=" + filter.bcT() : ""); // its name; whether it's on; its condition
        }
        return state.toString();
    }

    private void keep() {
        long now = System.nanoTime();
        if (goingBack || !steps.isEmpty() && now - lastStep < SAME_STEP_NANOS) return;
        push(session.BBg(true)); // a copy, with the selection
    }

    private void push(Jy step) {
        steps.push(step);
        lastStep = System.nanoTime();
        while (steps.size() > LIMIT) steps.removeLast();
        showState();
    }

    private void back() {
        Jy step = steps.poll();
        if (step == null) return;
        goingBack = true;
        try {
            session.beI(step, true); // takes over the copy's state, with the selection
            pressed = false; // what changed now isn't a new step
            session.qGB = null; // the copy "Show Presets" would put back: used up
        } catch (Throwable t) {
            PopupBrowser.log("history: could not go back", t);
        } finally {
            goingBack = false;
            showState();
        }
    }

    /** The button is dimmed while there's nothing to go back to. */
    private void showState() {
        button.Jej().setBoolValue(!steps.isEmpty()); // whether it's enabled
    }
}
