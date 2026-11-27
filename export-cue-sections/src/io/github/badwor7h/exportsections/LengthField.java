package io.github.badwor7h.exportsections;

import bitwig.obf.dPc; // a number field

/**
 * A From / To field that can be drawn dimmed (as Bitwig draws a disabled widget, at its disabled
 * opacity YU()) while staying enabled, so it can still be dragged and typed into.
 */
final class LengthField extends dPc {
    volatile boolean dimmed;
    private boolean painting;

    LengthField() {
        super();
        wBT(); // as Bitwig's own factory sets a number field up
        H_();
    }

    @Override
    public void c_(com.bitwig.graphics.ijY g) {
        if (dimmed && !painting) {
            painting = true;
            try {
                beI(g, YU()); // Bitwig's paint-with-opacity; it calls back into c_
            } catch (Throwable t) {
                super.c_(g);
            } finally {
                painting = false;
            }
            return;
        }
        super.c_(g);
    }
}
