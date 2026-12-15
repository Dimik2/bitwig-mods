package io.github.badwor7h.recentsearchmyprojects;

import bitwig.obf.aCj; // the Dashboard's Projects page: the Recent / My Projects / Templates list and its search field
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Dashboard: Search from Recent Projects Switches to My Projects.
 *
 * The Dashboard's search field filters whichever list is shown. On Recent Projects it only finds recent projects.
 * Bitwig calls aCj.beI(String) after every change of the search text (with the previous text; the new one is
 * already in the page's field sCA), and that method then filters every list, My Projects included. This mod hooks the
 * start of that call (at its end the previous text is no longer a live local, which fails Bitwig's verifier).
 * When a search starts while Recent Projects is shown, it shows My Projects instead, exactly as clicking
 * My Projects does (Bitwig's own aCj.beI(list, index)). When the search is cleared, it goes back to Recent Projects,
 * unless you picked another list in between.
 */
public final class RecentSearchMyProjects {
    static final String ID = "recent-search-my-projects";
    static final String VERSION = "0.1.1";
    static final Bml.Mod MOD = Bml.mod(ID);

    /** The Dashboard's list indexes (aCj builds its nav with these): 0 Recent, 1 My Projects, 2 Templates, 3 Quick Start. */
    static final int RECENT = 0, MY_PROJECTS = 1;

    /** Pages where this mod moved a search from Recent to My Projects. */
    private static final Map<aCj, Boolean> MOVED = Collections.synchronizedMap(new WeakHashMap<>());

    private RecentSearchMyProjects() { }

    @Hook(target = aCj.class, method = "beI(Ljava/lang/String;)V", at = At.ENTRY, id = "search-changed")
    public static void searchChanged(@This aCj page, @Arg(0) String before) {
        try {
            String now = page.sCA;
            boolean wasEmpty = before == null || before.trim().isEmpty();
            boolean isEmpty = now == null || now.trim().isEmpty();
            int shown = shownIndex(page);
            if (!isEmpty && wasEmpty) {
                if (shown == RECENT) {
                    page.beI(page.ymo.Gef(), MY_PROJECTS); // what clicking My Projects does
                    MOVED.put(page, Boolean.TRUE);
                } else {
                    MOVED.remove(page); // a search started on another list: leave it there
                }
            } else if (isEmpty && !wasEmpty) {
                if (MOVED.remove(page) != null && shown == MY_PROJECTS) {
                    page.beI(page.scr.Gef(), RECENT); // what clicking Recent Projects does
                }
            }
        } catch (Throwable t) {
            log("switching the Dashboard list failed", t);
        }
    }

    private static int shownIndex(aCj page) {
        Object v = page.iMb.getValue();
        return v instanceof Integer ? (Integer) v : -1;
    }

    // ---------------------------------------------------------------- logging

    private static volatile boolean failedOnce;

    /** Logs a failure once to Bitwig's log; Bitwig's own behaviour carries on. */
    static void log(String text, Throwable t) {
        if (failedOnce) return;
        failedOnce = true;
        try {
            MOD.log(text, t);
        } catch (Throwable ignored) {
        }
    }
}
