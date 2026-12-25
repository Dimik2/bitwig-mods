package io.github.badwor7h.exportfilenames;

import bitwig.obf.SZB;
import bitwig.obf.dBz;
import bitwig.obf.dLh; // the mouse entered a widget
import bitwig.obf.dLj; // the mouse left a widget
import bitwig.obf.dsl; // the button's text label

/**
 * A tag in the list (1.1.0): Bitwig's text button, built as dBz.wLf(text) does (dBz.Gef: a dsl
 * label from dAI.ie(), dAI.byf), whose text turns its category's colour while hovered, as it will
 * look in the pattern field. The label's colour override is dvS.sCA(SZB); SZB.scr means "none".
 */
final class TagButton extends dBz {
    private dsl label;
    private SZB hoverColour;

    private TagButton() {
        super();
    }

    static TagButton make(String text, SZB hoverColour) {
        TagButton b = new TagButton();
        b.label = dBz.ie();
        b.sCA(b.label, dBz.byf);
        b.H_();
        b.BBg(text);
        b.hoverColour = hoverColour;
        return b;
    }

    /** Bitwig sends mouse enter / leave only to widgets that say they track hover. */
    @Override
    public boolean iD_() {
        return true;
    }

    @Override
    public void beI(dLh event) {
        super.beI(event);
        colour(hoverColour);
    }

    @Override
    public void beI(dLj event) {
        super.beI(event);
        colour(SZB.scr);
    }

    private void colour(SZB c) {
        try {
            if (label != null && c != null) label.sCA(c);
        } catch (Throwable t) {
            FilenamePatterns.log("tag hover colour failed", t);
        }
    }
}
