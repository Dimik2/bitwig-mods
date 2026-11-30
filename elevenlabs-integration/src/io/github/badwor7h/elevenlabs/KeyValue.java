package io.github.badwor7h.elevenlabs;

import bitwig.obf.JW; // a text value a text field shows and edits
import bitwig.obf.hrY; // Bitwig's observable value base

/** The API key as the Settings text field shows it; a committed edit is checked with ElevenLabs and kept. */
final class KeyValue extends hrY implements JW {
    /** Called with the new key after each edit (the field dims while a key is set). */
    java.util.function.Consumer<String> onChange;

    @Override
    public Object getValue() {
        return VoiceChanger.key();
    }

    @Override
    public void setValue(Object next) {
        String old = VoiceChanger.key();
        String k = next == null ? "" : next.toString().strip();
        if (k.equals(old)) return;
        VoiceChanger.setKey(k); // no change event: the field sent this edit (an event made it reset its text)
        if (onChange != null) {
            try { onChange.accept(k); } catch (Throwable t) { VoiceChanger.log("key change view failed", t); }
        }
    }
}
