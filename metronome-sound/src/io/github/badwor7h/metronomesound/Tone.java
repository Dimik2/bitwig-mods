package io.github.badwor7h.metronomesound;

/** Resonant Ping's pitch (Hz) and length (ms, until it has fallen by 60 dB), in whole numbers. */
record Tone(int hz, int ms) {
    static final int LOW = 100, HIGH = 1500, SHORT = 20, LONG = 500;
    static final Tone DEFAULT = new Tone(880, 150);
    private static final String[] NAMES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

    static Tone of(double hz, double ms) {
        return new Tone((int) Math.round(Math.max(LOW, Math.min(HIGH, hz))), (int) Math.round(Math.max(SHORT, Math.min(LONG, ms))));
    }

    /** From a place on the pad, 0 to 1 each way; both are logarithmic, as pitch and time are heard. */
    static Tone at(double x, double y) { return of(Pad.exp(x, LOW, HIGH), Pad.exp(y, SHORT, LONG)); }

    double[] at() { return new double[] {Pad.log(hz, LOW, HIGH), Pad.log(ms, SHORT, LONG)}; }

    /** The nearest note, numbered as Bitwig does (440 Hz is A3), and how many cents off it the pitch is. */
    String note() {
        double key = 69 + 12 * Math.log(hz / 440.0) / Math.log(2);
        int near = (int) Math.round(key), cents = (int) Math.round(100 * (key - near));
        return NAMES[near % 12] + (near / 12 - 2) + (cents == 0 ? "" : String.format(" %+d ct", cents));
    }

    String text() { return hz + " Hz (" + note() + "), " + ms + " ms"; }

    /** Where every C is on the pad. */
    static double[] octaves() {
        double[] x = new double[3];
        for (int i = 0; i < 3; i++) x[i] = Pad.log(440 * Math.pow(2, (48 + 12 * i - 69) / 12.0), LOW, HIGH);
        return x;
    }
}
