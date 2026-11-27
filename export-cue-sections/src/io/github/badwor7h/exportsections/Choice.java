package io.github.badwor7h.exportsections;

import bitwig.obf.hrY; // Bitwig's observable value base (as its boolean value)

/** A switch value (Length | Position, Seconds | Bars): one of a fixed list of strings. */
final class Choice extends hrY {
    private volatile Object value;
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
        if (r != null) r.run();
    }
}
