package io.github.badwor7h.stripsilence;

/** The mod's lines in Bitwig's log. */
final class Log {
    static final String VERSION = "1.0.0";

    private Log() { }

    static void log(String text) { Prefs.MOD.log(text); }

    static void log(String text, Throwable t) { Prefs.MOD.log(VERSION + " " + text, t); }
}
