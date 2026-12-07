package io.github.badwor7h.exportstemfx;

import bitwig.obf.dLh; // the mouse entered a widget
import bitwig.obf.dLj; // the mouse left a widget
import bitwig.obf.dXL; // a row or column of widgets

import java.util.function.Consumer;

/** A row of widgets that says when the mouse enters and leaves it (as Bitwig's own hover-revealed rows do). */
public final class HoverRow extends dXL {
    private Consumer<Boolean> onHover;

    HoverRow() {
        super();
    }

    static HoverRow make(int gap, Consumer<Boolean> onHover) {
        HoverRow r = new HoverRow();
        r.MgQ(com.bitwig.base.geom.mLC.beI); // horizontal, as dXL.BBg(int)
        r.H_();
        r.byf(gap);
        r.onHover = onHover;
        return r;
    }

    /** Bitwig sends mouse enter / leave only to widgets that say they track hover (as its hover-revealed rows do). */
    @Override
    public boolean iD_() {
        return true;
    }

    @Override
    public void beI(dLh event) {
        super.beI(event);
        hover(true);
    }

    @Override
    public void beI(dLj event) {
        super.beI(event);
        hover(false);
    }

    private void hover(boolean on) {
        try {
            if (onHover != null) onHover.accept(on);
        } catch (Throwable t) {
            ExportStemFx.log("hover failed", t);
        }
    }
}
