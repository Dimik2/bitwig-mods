package io.github.badwor7h.exportfilenames;

import bitwig.obf.JW; // a text value a text field shows and edits
import bitwig.obf.hrY; // Bitwig's observable value base

import java.util.function.Consumer;

/**
 * The pattern's text for the field. A file name is one line: a typed line break is taken out and
 * counts as Enter ({@code onEnter}).
 */
final class TextValue extends hrY implements JW {
    private volatile String value;
    private final Consumer<String> onChange;
    private final Runnable onEnter;

    TextValue(String initial, Consumer<String> onChange, Runnable onEnter) {
        this.value = initial == null ? "" : initial;
        this.onChange = onChange;
        this.onEnter = onEnter;
    }

    @Override
    public Object getValue() {
        return value;
    }

    @Override
    public void setValue(Object next) {
        String v = next == null ? "" : next.toString();
        if (v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
            String one = v.replace("\r", "").replace("\n", "");
            // The field must be told here (it holds the line break), but after this event
            FilenamePatterns.Ui.later(() -> {
                setFromMod(one);
                if (onEnter != null) onEnter.run();
            });
            return;
        }
        String old = value;
        if (v.equals(old)) return;
        value = v;
        // No change event here: the field itself sent this edit, and an event makes it reset its own
        // text and selection, so the next key overwrote the last one (ElevenLabs 0.3.0).
        try {
            onChange.accept(v);
        } catch (Throwable t) {
            FilenamePatterns.log("text change failed", t);
        }
    }

    /** A change made by the mod (Reset, a removed line break): the field is told, so it shows it. */
    void setFromMod(String next) {
        String old = value;
        String v = next == null ? "" : next;
        value = v;
        try {
            // Bitwig's text model reads the text to show from the event's FIRST value (MNh.Gef(), the 2nd
            // argument): passing (old, new) made Bitwig Default show the previous text, so it seemed
            // to work only on every second click (0.1.0)
            fireValueChanged(this, v, old);
        } catch (Throwable t) {
            FilenamePatterns.log("text field not told", t);
        }
        try {
            onChange.accept(v);
        } catch (Throwable t) {
            FilenamePatterns.log("text change failed", t);
        }
    }
}
