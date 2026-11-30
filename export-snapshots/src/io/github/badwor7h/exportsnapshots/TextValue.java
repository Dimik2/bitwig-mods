package io.github.badwor7h.exportsnapshots;

import bitwig.obf.JW; // a text value a text field shows and edits
import bitwig.obf.hrY; // Bitwig's observable value base

import java.util.function.Consumer;

/** A text value for a text field; every change goes to {@code onChange}. */
final class TextValue extends hrY implements JW {
    private volatile String value;
    private final Consumer<String> onChange;

    TextValue(String initial, Consumer<String> onChange) {
        this.value = initial == null ? "" : initial;
        this.onChange = onChange;
    }

    @Override
    public Object getValue() {
        return value;
    }

    @Override
    public void setValue(Object next) {
        String old = value;
        String v = next == null ? "" : next.toString();
        if (v.equals(old)) return;
        value = v;
        // No change event here: the field itself sent this edit, and an event makes it reset its own
        // text and selection, so the next key overwrote the last one (0.3.0).
        try {
            onChange.accept(v);
        } catch (Throwable t) {
            ExportSnapshots.log("text change failed", t);
        }
    }

    /** A change made by the mod (a tag button): the field is told, so it shows the new text. */
    void setFromMod(String next) {
        String old = value;
        String v = next == null ? "" : next;
        if (v.equals(old)) return;
        value = v;
        try {
            fireValueChanged(this, old, v);
        } catch (Throwable t) {
            ExportSnapshots.log("text field not told", t);
        }
        try {
            onChange.accept(v);
        } catch (Throwable t) {
            ExportSnapshots.log("text change failed", t);
        }
    }
}
