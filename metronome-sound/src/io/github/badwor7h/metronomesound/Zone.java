package io.github.badwor7h.metronomesound;

/** The part of the spectrum Filtered lets through: its middle (Hz) and its width (octaves). */
final class Zone {
    static final double MIN = 20, MAX = 20000, NARROW = 0.3, WIDE = 10;
    static final Zone DEFAULT = of(500, 2.6);

    final double centre, octaves;

    private Zone(double centre, double octaves) {
        this.centre = centre;
        this.octaves = octaves;
    }

    static Zone of(double centre, double octaves) {
        return new Zone(clamp(centre, MIN * 2, MAX / 2), clamp(octaves, NARROW, WIDE));
    }

    double low() { return Math.max(MIN, centre / Math.pow(2, octaves / 2)); }

    double high() { return Math.min(MAX, centre * Math.pow(2, octaves / 2)); }

    private static double clamp(double v, double lo, double hi) {
        return Double.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v));
    }
}
