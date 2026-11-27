package io.github.badwor7h.exportsections;

import bitwig.obf.dPX; // a number field's text format (whole text, typing)
import bitwig.obf.dPg; // a number field's parts: each drawn in its own box and dragged with its own step

import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * The From / To fields' formats. Each digit group is its own part, so dragging a part moves that
 * digit: seconds by 1 / 0.1 / 0.01 / 0.001, bars by a bar / a beat / a sixteenth / a hundredth of
 * a sixteenth. The dots are part of the parts' texts (Bitwig draws parts side by side, each right-
 * aligned in a box measured from its widest text), spaced with Bitwig's thin space.
 *
 * Bitwig sizes the field from the widest texts, so the first part is measured for the project's
 * largest whole number only: the field is no wider than its digits need, and ↺ sits right at them.
 */
final class Formats {
    private Formats() {
    }

    /** Zeros for the widest whole number: "000" for 3 digits. */
    static String zeros(int digits) {
        return "0".repeat(Math.max(1, digits));
    }

    /** "15.250": parts "15." "2" "5" "0". */
    static final class Seconds implements dPX, dPg {
        private static final double[] STEP = {1.0, 0.1, 0.01, 0.001};
        private final String[] widest;

        Seconds(int wholeDigits) {
            widest = new String[] {zeros(wholeDigits) + ".", "0", "0", "0"};
        }

        @Override public String beI(double v) { return String.format(Locale.ROOT, "%.3f", v); }
        @Override public String beI(double v, boolean a, boolean b) { return beI(v); }
        @Override public double beI(String text, double fallback) {
            try {
                double d = Double.parseDouble(text.toLowerCase(Locale.ROOT).replace("s", "").replace(",", ".").replace(" ", "").replace(" ", "").trim());
                return Double.isFinite(d) ? d : fallback;
            } catch (Throwable t) {
                return fallback;
            }
        }
        @Override public int beI() { return 4; }
        @Override public String beI(int part) { return part == 0 ? "seconds" : part == 1 ? "tenths" : part == 2 ? "hundredths" : part == 3 ? "thousandths" : null; }
        @Override public String beI(double v, int part) {
            if (part < 0 || part > 3) return null;
            int[] p = Sections.splitSeconds(v);
            return part == 0 ? p[0] + "." : Integer.toString(p[part]);
        }
        @Override public double Gef(int part) { return part >= 0 && part < 4 ? STEP[part] : 0; }
        @Override public String sCA(int part) { return part >= 0 && part < 4 ? widest[part] : null; }
        @Override public char sCA() { return THIN; }
    }

    /**
     * Bars.beats.sixteenths.hundredths; parts "3." "2." "1." "50". Two countings:
     * from the cue, a length counted from 0 ("3.2.1.50", as Bitwig's clip lengths);
     * from the project start, a position counted from 1 ("4.3.2.50", as Bitwig's From / To).
     * Both follow the project's time signature (a beat is the signature's beat: an eighth in 6/8).
     * Values are always beats: a length from the cue, or a position from the project start.
     */
    static final class Bars implements dPX, dPg {
        private final String[] widest;
        final double start;
        final Sections.Meter meter;
        final BooleanSupplier fromStart;

        Bars(double start, Sections.Meter meter, int barDigits, BooleanSupplier fromStart) {
            this.start = start;
            this.meter = meter;
            this.fromStart = fromStart;
            this.widest = new String[] {zeros(barDigits) + ".", "0.", "0.", "00"};
        }

        private int[] split(double v) {
            if (!fromStart.getAsBoolean()) return Sections.splitBars(start, v, meter);
            int[] p = Sections.splitBars(0, v, meter);
            return new int[] {p[0] + 1, p[1] + 1, p[2] + 1, p[3]};
        }

        @Override public String beI(double v) {
            int[] p = split(v);
            return p[0] + "." + p[1] + "." + p[2] + "." + String.format(Locale.ROOT, "%02d", p[3]);
        }
        @Override public String beI(double v, boolean a, boolean b) { return beI(v); }
        @Override public double beI(String text, double fallback) {
            return fromStart.getAsBoolean()
                ? Sections.parseBars(text, 0, meter, fallback, 1)      // a position, from 1.1.1.00
                : Sections.parseBars(text, start, meter, fallback);    // a length from the cue
        }
        @Override public int beI() { return 4; }
        @Override public String beI(int part) { return part == 0 ? "bars" : part == 1 ? "beats" : part == 2 ? "sixteenths" : part == 3 ? "hundredths" : null; }
        @Override public String beI(double v, int part) {
            if (part < 0 || part > 3) return null;
            int[] p = split(v);
            return part == 3 ? String.format(Locale.ROOT, "%02d", p[3]) : p[part] + ".";
        }
        /** Drag steps: a bar and a beat as long as at the cue; a sixteenth; a hundredth of one. */
        @Override public double Gef(int part) {
            try {
                if (part == 0) return Sections.barLength(meter, start);
                if (part == 1) return Sections.beatLength(meter, start);
            } catch (Throwable t) {
                return part == 0 ? 4.0 : 1.0;
            }
            return part == 2 ? 0.25 : part == 3 ? 0.0025 : 0;
        }
        @Override public String sCA(int part) { return part >= 0 && part < 4 ? widest[part] : null; }
        @Override public char sCA() { return THIN; }
    }

    /**
     * Bitwig's own From / To fields return this (U+2006, a sixth of an em): the field puts it around
     * every '.', ':' and ',' it draws, which spaces the dots as in Bitwig's positions.
     */
    static final char THIN = ' ';
}
