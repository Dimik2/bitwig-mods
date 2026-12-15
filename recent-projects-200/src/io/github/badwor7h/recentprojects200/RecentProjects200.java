package io.github.badwor7h.recentprojects200;

import com.bitwig.flt.prefs.Sis; // one recent-project entry
import com.bitwig.flt.prefs.p1W; // Bitwig's preferences, which keep the recent projects list

import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;

/**
 * Dashboard: 200 Recent Projects.
 *
 * When a project is opened or saved, Bitwig puts it at the top of the recent list in p1W.sCA(String),
 * then deletes entries while the list is longer than 42:
 *   while (Iba() > 42) remove(Gef(42), true);
 * Two call replacements in that loop keep 200 instead: the size check (2nd Iba call) reports 0 while the list
 * fits in 200, and the entry to remove (2nd Gef(int) call) is the one at index 200.
 */
public final class RecentProjects200 {
    static final String ID = "recent-projects-200";
    static final String VERSION = "0.1.1";
    static final int LIMIT = 200;
    static final Bml.Mod MOD = Bml.mod(ID);

    private RecentProjects200() { }

    /** The loop's size check. Bitwig keeps trimming while this is above 42. */
    @Hook(target = p1W.class, method = "sCA(Ljava/lang/String;)V", at = At.REPLACE_CALL,
          callOwner = p1W.class, call = "Iba()I", occurrence = 2, id = "trim-size")
    public static int trimSize(p1W prefs) {
        int size = prefs.Iba();
        return size > LIMIT ? size : 0;
    }

    /** The entry Bitwig removes: the first one past the limit, so the newest 200 stay. */
    @Hook(target = p1W.class, method = "sCA(Ljava/lang/String;)V", at = At.REPLACE_CALL,
          callOwner = p1W.class, call = "Gef(I)Lcom/bitwig/flt/prefs/Sis;", occurrence = 2, id = "trim-entry")
    public static Sis trimEntry(p1W prefs, int index) {
        try {
            if (prefs.Iba() > LIMIT) return prefs.Gef(LIMIT);
        } catch (Throwable t) {
            log("picking the entry to remove failed, using Bitwig's own", t);
        }
        return prefs.Gef(index);
    }

    private static volatile boolean logged;

    /** Logs a failure once to Bitwig's log; Bitwig's own behaviour carries on. */
    static void log(String what, Throwable t) {
        if (logged) return;
        logged = true;
        try {
            MOD.log(what, t);
        } catch (Throwable ignored) {
        }
    }
}
