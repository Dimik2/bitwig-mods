package io.github.badwor7h.rgbcolorpicker;
public class HslTest {
    public static void main(String[] a) {
        for (int c = 0; c < 1 << 24; c++) {
            double[] h = Hsl.of(c);
            if (Hsl.rgb(h[0], h[1], h[2]) != c) throw new AssertionError(Hsl.hex(c));
        }
        // The drawn field (hue at half lightness, then white or black laid over it) equals the picked colour
        for (int h = 0; h < 360; h += 7) for (int s = 0; s <= 10; s++) for (int l = 0; l <= 20; l++) {
            int mid = Hsl.rgb(h, s / 10d, .5), want = Hsl.rgb(h, s / 10d, l / 20d);
            double t = Math.abs(l / 10d - 1), over = l > 10 ? 255 : 0;
            for (int i = 0; i < 24; i += 8)
                if (Math.abs((mid >> i & 255) * (1 - t) + over * t - (want >> i & 255)) > 1.01) throw new AssertionError(h + " " + s + " " + l);
        }
        Object[][] codes = {{"#4A7CD1", 0x4A7CD1}, {" 4a7cd1; ", 0x4A7CD1}, {"#fff", 0xFFFFFF}, {"0x010203", 0x010203},
            {"#4A7CD1FF", 0x4A7CD1}, {"", -1}, {"red", -1}, {"#12345", -1}, {null, -1}};
        for (Object[] c : codes) if (Hsl.parse((String) c[0]) != (Integer) c[1]) throw new AssertionError(c[0]);
        System.out.println("HSL ok: all 16777216 colours survive the round trip");
    }
}
