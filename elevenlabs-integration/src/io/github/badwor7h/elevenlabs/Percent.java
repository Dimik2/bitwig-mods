package io.github.badwor7h.elevenlabs;

import bitwig.obf.O1e; // Bitwig's whole-number value (fields show it without decimals)
import bitwig.obf.dPX; // a number field's text format

import java.util.Locale;

/** A 0–100 slider value shown as a whole percentage ("55%"). */
class Percent extends Num implements O1e {
    Percent(double value) {
        this(0, 100, value);
    }

    /** A percentage with its own range (Text to Speech's Speed: 70–120%). */
    Percent(double min, double max, double value) {
        super(min, max, value);
        whole = true;
    }

    /** The field's text: "55%"; typing "55", "55%" or "55%" all work. */
    static final class Format implements dPX {
        private final double min, max;
        Format() { this(0, 100); }
        Format(double min, double max) { this.min = min; this.max = max; }
        @Override public String beI(double v) { return Math.round(v) + "%"; }
        @Override public String beI(double v, boolean a, boolean b) { return beI(v); }
        @Override public double beI(String text, double fallback) {
            try {
                double d = Double.parseDouble(text.toLowerCase(Locale.ROOT).replace("%", "").replace(",", ".").trim());
                return Double.isFinite(d) ? Math.max(min, Math.min(max, Math.round(d))) : fallback;
            } catch (Throwable t) {
                return fallback;
            }
        }
    }
}
