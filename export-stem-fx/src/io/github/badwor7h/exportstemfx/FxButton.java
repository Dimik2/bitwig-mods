package io.github.badwor7h.exportstemfx;

import bitwig.obf.dAI;
import bitwig.obf.dBz;
import bitwig.obf.dLh; // the mouse entered a widget
import bitwig.obf.dLj; // the mouse left a widget

/**
 * An FX icon button. Bitwig's hover style paints a hovered icon in its own hover grey, over any colour set on it,
 * so a lit (white) icon keeps no hover: the button doesn't take the mouse-enter while it is lit.
 */
final class FxButton extends dBz {
    private boolean lit;
    private boolean pointed;
    private dLj lastLeave;

    private FxButton() {
    }

    /** Built the same way as dBz.cdX(). */
    static FxButton make() {
        FxButton b = new FxButton();
        b.sCA(dAI.ie(), dAI.byf);
        b.H_();
        return b;
    }

    void lit(boolean on) {
        if (on && !lit && pointed && lastLeave != null) {
            try {
                super.beI(lastLeave); // drop the hover it already has, so it shows white at once
            } catch (Throwable ignored) {
                // it clears when the mouse leaves
            }
        }
        lit = on;
    }

    @Override
    public void beI(dLh event) {
        pointed = true;
        if (lit) return;
        super.beI(event);
    }

    @Override
    public void beI(dLj event) {
        pointed = false;
        lastLeave = event;
        super.beI(event);
    }
}
