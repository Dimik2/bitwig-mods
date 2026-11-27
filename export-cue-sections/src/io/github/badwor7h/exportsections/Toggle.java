package io.github.badwor7h.exportsections;

import bitwig.obf.CNg; // a plain boolean value a checkbox shows and changes

/** A checkbox value that runs something when it changes. */
final class Toggle extends CNg {
    Runnable onChange;
    /** A click can only turn it on (Cue Sections stays lit when clicked again); force() turns it off. */
    boolean sticky;
    private boolean forcing;

    void force(boolean v) {
        forcing = true;
        try { setBoolValue(v); } finally { forcing = false; }
    }

    Toggle(boolean initial) {
        super(initial);
    }

    @Override
    public void setBoolValue(boolean v) {
        boolean old = getBoolValue();
        if (sticky && old && !v && !forcing) return; // a click on a lit Cue Sections keeps it lit
        super.setBoolValue(v);
        Runnable r = onChange;
        if (r != null && old != v) r.run();
    }
}
