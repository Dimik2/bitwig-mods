package io.github.badwor7h.elevenlabs;

import bitwig.obf.CNg; // a plain boolean value a checkbox shows and changes

/** A checkbox value; {@code onChange} runs after a change. */
final class Toggle extends CNg {
    Runnable onChange;

    Toggle(boolean initial) {
        super(initial);
    }

    @Override
    public void setBoolValue(boolean v) {
        boolean old = getBoolValue();
        super.setBoolValue(v);
        Runnable r = onChange;
        if (r != null && old != v) {
            try {
                r.run();
            } catch (Throwable t) {
                VoiceChanger.log("checkbox change failed", t);
            }
        }
    }
}
