package io.github.badwor7h.exportsections;

import bitwig.obf.dPc; // a number field

/**
 * A From / To field that can be drawn dimmed (as Bitwig draws a disabled widget, at its disabled
 * opacity YU()) while staying enabled, so it can still be dragged and typed into.
 */
final class LengthField extends dPc {
    volatile boolean dimmed;
    private boolean painting;
    /** Right-click (Bitwig's MENU button). */
    Runnable onRightClick;

    LengthField() {
        super();
        wBT(); // as Bitwig's own factory sets a number field up
        H_();
    }

    /**
     * Bitwig asks the field what each button would do (also just for the status bar's hints) and runs
     * the answer only on a real press. For the right button (Bitwig's MENU) the answer is a reset.
     */
    @Override
    public bitwig.obf.dtt beI(bitwig.obf.eqx button, double x, double y, bitwig.obf.eqw keys, int clicks) {
        try {
            if (onRightClick != null && "MENU".equals(String.valueOf(button))) return new RightPress(onRightClick);
        } catch (Throwable t) {
            ExportSections.log("could not read a press", t);
        }
        return super.beI(button, x, y, keys, clicks);
    }

    /** The answer for a right press; it does nothing itself (Bitwig also builds these just to ask). */
    private static final class RightPress extends bitwig.obf.dtt {
        final Runnable action;

        RightPress(Runnable action) {
            this.action = action;
        }
    }

    /** An action starts on this field: Bitwig calls this only on a real press. */
    @Override
    public void beI(bitwig.obf.dtt started) {
        super.beI(started);
        if (started instanceof RightPress press) {
            ExportSections.log("right-click on a To");
            try { press.action.run(); } catch (Throwable t) { ExportSections.log("could not reset a To", t); }
        }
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
