package io.github.badwor7h.stripsilence;

import bml.api.Bml;
import bml.api.Settings;

/** Where the popup's ticks start: Bitwig's own fade preferences, and the last Close gaps. */
final class Prefs {
    static final Bml.Mod MOD = Bml.mod("audio-clip-strip-silence");
    private static final Settings STORE = MOD.settings();

    private Prefs() { }

    /** Bitwig's own preference: anti-click fades on splits (Settings). */
    static boolean fadesOn() {
        try { return bitwig.obf.XAe.beI().mFV(); } catch (Throwable t) { return false; } // the app's preferences
    }

    /** Bitwig's own preference: the anti-click fade length, in ms. */
    static double fadeMs() {
        try {
            double sec = bitwig.obf.XAe.beI().KPz(); // seconds
            return sec > 0 ? sec * 1000.0 : 5;
        } catch (Throwable t) {
            return 5;
        }
    }
    static boolean closeGaps() { return Boolean.parseBoolean(STORE.get("close_gaps", "false")); }

    static void closeGaps(boolean on) { STORE.put("close_gaps", Boolean.toString(on)); }
}
