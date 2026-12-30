package io.github.badwor7h.rgbcolorpicker;

/** Hue (0 to 360), saturation and lightness (0 to 1) to 24-bit RGB and back. */
final class Hsl {
    private Hsl() { }

    static int rgb(double hue, double sat, double light) {
        double c = (1 - Math.abs(2 * light - 1)) * sat, h = (((hue % 360) + 360) % 360) / 60;
        double x = c * (1 - Math.abs(h % 2 - 1)), m = light - c / 2;
        double[][] k = {{c, x, 0}, {x, c, 0}, {0, c, x}, {0, x, c}, {x, 0, c}, {c, 0, x}};
        double[] v = k[Math.min(5, (int) h)];
        return byte8(v[0] + m) << 16 | byte8(v[1] + m) << 8 | byte8(v[2] + m);
    }

    private static int byte8(double v) { return (int) Math.round(Math.max(0, Math.min(1, v)) * 255); }

    static double[] of(int rgb) {
        double r = (rgb >> 16 & 255) / 255d, g = (rgb >> 8 & 255) / 255d, b = (rgb & 255) / 255d;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min, l = (max + min) / 2;
        if (d == 0) return new double[] {0, 0, l};
        double h = max == r ? (g - b) / d + (g < b ? 6 : 0) : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
        return new double[] {h * 60, d / (1 - Math.abs(2 * l - 1)), l};
    }

    /** The colour in a pasted or typed code: RRGGBB or RGB, with or without #, or RRGGBBAA without its alpha. -1: none. */
    static int parse(String text) {
        if (text == null) return -1;
        String s = text.trim().replaceFirst("^(#|0[xX])", "").replaceAll("[;\"'\\s]", "");
        if (!s.matches("[0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) return -1;
        if (s.length() == 3) s = s.replaceAll("(.)", "$1$1");
        return Integer.parseInt(s.substring(0, 6), 16);
    }

    static String hex(int rgb) { return String.format("#%06X", rgb & 0xFFFFFF); }
}
