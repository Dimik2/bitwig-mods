package io.github.badwor7h.exportsections;
public class FormatsTest {
    static void eq(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a + " != " + b); }
    static void near(double a, double b) { if (Math.abs(a - b) > 1e-6) throw new AssertionError(a + " != " + b); }
    public static void main(String[] x) {
        Sections.Meter m44 = Sections.Meter.FOUR_FOUR;
        eq(Sections.barsText(0, 60.0, m44), "15.0.0.00"); eq(Sections.barsText(8, 14.0, m44), "3.2.0.00"); eq(Sections.barsText(0, 14.25, m44), "3.2.1.00");
        eq(Sections.barsText(0, 14.375, m44), "3.2.1.50"); eq(Sections.barsText(0, 15.9975, m44), "3.3.3.99"); eq(Sections.barsText(0, 15.99999, m44), "4.0.0.00");
        near(Sections.parseBars("3.2.1.50", 0, m44, -1), 14.375); near(Sections.parseBars("15", 0, m44, -1), 60.0); near(Sections.parseBars("x", 0, m44, -1.0), -1.0);
        Sections.Meter m34 = new Sections.Meter() { public int numerator(double p) { return 3; } public int denominator(double p) { return 4; } };
        eq(Sections.barsText(0, 12.0, m34), "4.0.0.00"); eq(Sections.barsText(0, 13.5, m34), "4.1.2.00"); near(Sections.parseBars("4.1.2", 0, m34, -1), 13.5);
        Sections.Meter m68 = new Sections.Meter() { public int numerator(double p) { return 6; } public int denominator(double p) { return 8; } };
        eq(Sections.barsText(0, 3.0, m68), "1.0.0.00"); eq(Sections.barsText(0, 3.5, m68), "1.1.0.00"); eq(Sections.barsText(0, 3.75, m68), "1.1.1.00");
        near(Sections.parseBars("2.3", 0, m68, -1), 7.5);
        // 4/4 for the first 8 beats, then 3/4
        Sections.Meter change = new Sections.Meter() { public int numerator(double p) { return p < 8 - 1e-9 ? 4 : 3; } public int denominator(double p) { return 4; } };
        eq(Sections.barsText(0, 14.0, change), "4.0.0.00"); eq(Sections.barsText(0, 15.0, change), "4.1.0.00"); near(Sections.parseBars("4.1", 0, change, -1), 15.0);
        eq(java.util.Arrays.toString(Sections.splitSeconds(15.25)), "[15, 2, 5, 0]"); eq(java.util.Arrays.toString(Sections.splitSeconds(2.7669)), "[2, 7, 6, 7]");
        // Positions as Bitwig shows them (from 1.1.1.00), with its thin spaces around the dots
        near(Sections.parseBars("1.1.1.00", 0, m44, -1, 1), 0.0); near(Sections.parseBars("4.3.2.50", 0, m44, -1, 1), 14.375);
        near(Sections.parseBars("4\u2006.\u20063\u2006.\u20062\u2006.\u200650", 0, m44, -1, 1), 14.375);
        System.out.println("FORMATS_TEST_OK");
    }
}
