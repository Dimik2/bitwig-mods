package io.github.badwor7h.elevenlabs;

import bitwig.obf.hrY; // Bitwig's observable value base

/** A dropdown's value: one of its option strings. */
final class Choice extends hrY {
    private volatile Object value;
    /** Runs after a change (the user picked another option). */
    Runnable onChange;

    Choice(Object initial) {
        this.value = initial;
    }

    @Override
    public Object getValue() {
        return value;
    }

    @Override
    public void setValue(Object next) {
        Object old = value;
        if (next == null || next.equals(old)) return;
        value = next;
        try { fireValueChanged(this, old, next); } catch (Throwable ignored) { }
        Runnable r = onChange;
        if (r != null) {
            try { r.run(); } catch (Throwable t) { VoiceChanger.log("dropdown change failed", t); }
        }
    }
}
