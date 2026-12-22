package io.github.badwor7h.metronomesound;

/** What Bitwig's own click does in a resonator: used to keep the ring's loudness and accent steady. */
final class Ring {
    private static final double SR = 48000;
    private Ring() { }

    /** Bitwig's click: a 5.8 ms square wave fading out, 1200 Hz on the downbeat, 600 Hz on other beats. */
    static double[] click(double hz) {
        int n = (int) (256 * SR / 44100);
        double[] x = new double[(int) (SR / 20)]; // the ring peaks within the first few milliseconds
        for (int i = 0; i < n; i++) x[i] = Math.signum(Math.sin(2 * Math.PI * hz * i / SR)) * (0.5 + 0.5 * Math.cos(Math.PI * i / n));
        return x;
    }

    /** The highest level of the click after a resonator (0 dB at its centre) at {@code hz} with {@code q}. */
    static double peak(double[] x, double hz, double q) {
        double w = 2 * Math.PI * Math.min(hz, SR * 0.45) / SR, al = Math.sin(w) / (2 * q), a0 = 1 + al;
        double b = al / a0, a1 = -2 * Math.cos(w) / a0, a2 = (1 - al) / a0, x1 = 0, x2 = 0, y1 = 0, y2 = 0, p = 0;
        for (double v : x) {
            double y = b * v - b * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = v; y2 = y1; y1 = y;
            p = Math.max(p, Math.abs(y));
        }
        return p;
    }

    /** The Q whose ring falls by 60 dB in {@code ms}. */
    static double q(double hz, double ms) {
        return Math.max(0.5, Math.min(1000, ms / 1000 * hz * Math.PI / Math.log(1000)));
    }
    static double db(double r) { return 20 * Math.log10(r); }

    private static final double[] DOWNBEAT = click(1200), BEAT = click(600);

    /** Two bands (hz, q, gain in dB); the second one is off when its hz is 0. */
    record Bands(double hz1, double q1, double db1, double hz2, double q2, double db2) { }

    /**
     * A ring at {@code hz} for {@code ms}. A resonator answers the downbeat's and the other beats' click
     * at different levels depending on its pitch, so a second band keeps the downbeat the stronger one:
     * an overtone the downbeat excites most, or an octave below for beats that would vanish.
     */
    static Bands tune(double hz, double ms) {
        if (last == null || last.hz1 != hz || lastMs != ms) { // every open project asks for the same one
            last = work(hz, ms);
            lastMs = ms;
        }
        return last;
    }

    private static Bands last;
    private static double lastMs;

    private static Bands work(double hz, double ms) {
        double q1 = q(hz, ms), d = peak(DOWNBEAT, hz, q1), b = peak(BEAT, hz, q1);
        double g1 = 0.5 / Math.max(d, b), hz2 = 0, q2 = 1, g2 = 0;
        if (d / b < 1.4) {
            double best = 1.1;
            for (int k = 2; k <= 12 && k * hz <= 2400; k++) {
                double qk = q(k * hz, ms * 0.7), dk = peak(DOWNBEAT, k * hz, qk), bk = peak(BEAT, k * hz, qk);
                if (dk / bk > best) { best = dk / bk; hz2 = k * hz; q2 = qk; g2 = (dk / bk < 2 ? 0.9 : 0.55) / dk; }
            }
        } else if (d / b > 3) {
            hz2 = hz / 2;
            q2 = q(hz2, ms);
            g2 = 0.4 / peak(BEAT, hz2, q2);
        }
        Bands t = new Bands(hz, q1, db(g1), hz2, q2, g2 == 0 ? 0 : db(g2));
        double[] l = levels(t);
        double even = db(0.7 / Math.max(l[0], l[1])); // the same loudness at every pitch and length
        return new Bands(hz, q1, t.db1 + even, hz2, q2, g2 == 0 ? 0 : t.db2 + even);
    }

    /** The bands' peak levels added up, for a downbeat and for another beat (for tests). */
    static double[] levels(Bands t) {
        double g1 = Math.pow(10, t.db1 / 20), g2 = t.hz2 == 0 ? 0 : Math.pow(10, t.db2 / 20);
        return new double[] {
            peak(DOWNBEAT, t.hz1, t.q1) * g1 + (g2 == 0 ? 0 : peak(DOWNBEAT, t.hz2, t.q2) * g2),
            peak(BEAT, t.hz1, t.q1) * g1 + (g2 == 0 ? 0 : peak(BEAT, t.hz2, t.q2) * g2)};
    }
}
