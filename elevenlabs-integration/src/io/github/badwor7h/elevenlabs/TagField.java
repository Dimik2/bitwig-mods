package io.github.badwor7h.elevenlabs;

import bitwig.obf.JW;
import bitwig.obf.SZB;
import bitwig.obf.edN; // Bitwig's multi-line text editor (inside the field)
import bitwig.obf.eem; // the text-model adapter for a JW value
import bitwig.obf.een; // a text model
import bitwig.obf.eeu; // Bitwig's multi-line text field
import com.bitwig.base.geom.DoublePoint;
import com.bitwig.base.geom.uXa;
import com.bitwig.graphics.FontExtents;
import com.bitwig.graphics.ijY;

import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bitwig's multi-line text field (eeu) whose editor tints every [audio tag] in the text.
 *
 * <p>How Bitwig's editor (edN) paints, from its code: {@code beI(ijY)} draws the background, then
 * {@code Gef(ijY, uXa)} (the selection, only while there is one), then {@code beI(ijY, uXa)} (the
 * text), then the cursor. Our editor overrides {@code beI(ijY, uXa)}: a soft rounded box behind each
 * tag first, then Bitwig's text over it. Positions come
 * from the editor itself: {@code scr(i)} is character i's left edge and its line's top, and a line
 * is as tall as the font's ascent plus descent.
 *
 * <p>eeu makes its editor in {@code MgQ(een)}; we return ours, built as {@code edN.beI(een)} builds
 * one (new, {@code Gef(model)}, {@code H_()}).
 */
final class TagField extends eeu {
    private static final Pattern TAG = Pattern.compile("\\[[^\\[\\]\\n]{1,60}\\]");

    private final Supplier<String> text;

    private TagField(Supplier<String> text) {
        this.text = text;
    }

    /** A field bound to {@code value}, as {@code eeu.beI(JW)} makes one. */
    static TagField of(JW value, Supplier<String> text) {
        TagField f = new TagField(text);
        f.Gef(new eem(value));
        f.H_();
        return f;
    }

    @Override
    public edN MgQ(een model) {
        Editor e = new Editor(text);
        e.setModel(model);
        e.H_();
        return e;
    }

    static final class Editor extends edN {
        private final Supplier<String> text;
        private boolean logged;

        Editor(Supplier<String> text) {
            this.text = text;
        }

        void setModel(een m) {
            Gef(m);
        }

        /** Room around the text, in pixels, so a box around the first tag isn't cut at the edge. */
        static final int PAD_X = 6, PAD_Y = 4;

        /** The text's left inset (eeC.EQo(); everything places text from it): a few pixels more. */
        @Override
        public int EQo() {
            return super.EQo() + PAD_X;
        }

        /** A line's top (edN.byf(line) = line × line height): a few pixels lower. */
        @Override
        public long byf(int line) {
            return super.byf(line) + PAD_Y;
        }

        /**
         * Before the text is drawn. (0.11.9 drew in Gef(ijY, uXa), the selection step, which Bitwig
         * only runs while text is selected: the boxes showed only then.)
         */
        @Override
        public void beI(ijY g, uXa clip) {
            try {
                tint(g);
            } catch (Throwable t) {
                if (!logged) {
                    logged = true;
                    VoiceChanger.log("tag tint failed", t);
                }
            }
            super.beI(g, clip); // the text, over the boxes
        }

        private void tint(ijY g) {
            String s = text.get();
            if (s == null || s.indexOf('[') < 0) return;
            FontExtents fe = g.PJ3();
            double lineH = fe.beI() + fe.Gef(); // ascent + descent
            if (!logged) {
                logged = true;
                DoublePoint p0 = scr(0);
                VoiceChanger.log(String.format("tag tint: font %.1f/%.1f/%.1f/%.1f/%.1f, char0 at %.1f,%.1f, width %d px",
                    fe.beI(), fe.Gef(), fe.sCA(), fe.MgQ(), fe.BBg(), p0.beI(), p0.Gef(), rtK()));
            }
            java.util.List<double[]> boxes = new java.util.ArrayList<>(); // x0, x1, line top
            Matcher m = TAG.matcher(s);
            while (m.find()) {
                // One box per line the tag sits on (a long tag can wrap)
                int from = m.start();
                DoublePoint a = scr(from);
                for (int i = from + 1; i <= m.end(); i++) {
                    DoublePoint b = scr(i);
                    boolean lineEnds = Math.abs(b.Gef() - a.Gef()) > 0.5;
                    if (lineEnds || i == m.end()) {
                        DoublePoint end = lineEnds ? scr(i - 1) : b;
                        // Bigger than the word and the line, so it reads as a tag, not a selection
                        // Past the word only where a space (or the text's edge) gives room, so it
                        // never covers a letter that touches the tag
                        double left = roomBefore(s, from) ? reach(s, from, false) : 0;
                        double right = roomAfter(s, lineEnds ? i - 1 : i) ? reach(s, lineEnds ? i - 1 : i, true) : 0;
                        double x0 = a.beI() - left, x1 = (lineEnds ? end.beI() + charWidth(s, i - 1) : end.beI()) + right;
                        if (x1 > x0) boxes.add(new double[] {x0, x1, a.Gef()});
                        a = b;
                    }
                }
            }
            // Up and down past the line by BOX_Y, but when a box on the line above or below overlaps
            // this one across, both stop half way through the gap between the lines less a pixel
            // (0.11.17 and before: boxes on stacked lines overlapped)
            for (double[] bx : boxes) {
                double up = BOX_Y, down = BOX_Y;
                for (double[] o : boxes) {
                    if (o == bx || o[1] <= bx[0] || o[0] >= bx[1]) continue; // not over or under it
                    double pitch = o[2] - bx[2];
                    if (Math.abs(pitch) < 0.5) continue; // the same line
                    double half = Math.max(0, (Math.abs(pitch) - lineH) / 2 - 0.5);
                    if (pitch < 0) up = Math.min(up, half); else down = Math.min(down, half);
                }
                box(g, bx[0], bx[2] - up, bx[1] - bx[0], lineH + up + down);
            }
        }

        /**
         * How far a box may reach past its bracket: BOX_X, but when another tag follows (or comes
         * before) across the spaces, at most half the gap less a pixel, so two boxes never overlap.
         */
        private double reach(String s, int edge, boolean after) {
            try {
                int j = edge;
                if (after) {
                    while (j < s.length() && s.charAt(j) == ' ') j++;
                    if (j >= s.length() || s.charAt(j) != '[') return BOX_X;
                    DoublePoint a = scr(edge), b = scr(j);
                    if (Math.abs(a.Gef() - b.Gef()) > 0.5) return BOX_X; // the next tag is on another line
                    return Math.max(0, Math.min(BOX_X, (b.beI() - a.beI()) / 2 - 1));
                } else {
                    while (j > 0 && s.charAt(j - 1) == ' ') j--;
                    if (j <= 0 || s.charAt(j - 1) != ']') return BOX_X;
                    DoublePoint a = scr(j), b = scr(edge);
                    if (Math.abs(a.Gef() - b.Gef()) > 0.5) return BOX_X;
                    return Math.max(0, Math.min(BOX_X, (b.beI() - a.beI()) / 2 - 1));
                }
            } catch (Throwable t) {
                return BOX_X;
            }
        }

        private static boolean roomBefore(String s, int i) {
            return i <= 0 || Character.isWhitespace(s.charAt(i - 1));
        }

        private static boolean roomAfter(String s, int i) {
            return i >= s.length() || Character.isWhitespace(s.charAt(i));
        }

        private double charWidth(String s, int i) {
            DoublePoint p = scr(i), q = scr(Math.min(s.length(), i + 1));
            return Math.abs(q.Gef() - p.Gef()) < 0.5 ? q.beI() - p.beI() : 6;
        }

        /** A soft rounded box, as Bitwig fills one: colour, path, fill (cLB's order). */
        private static void box(ijY g, double x, double y, double w, double h) {
            g.sCA(TINT);
            g.sCA(x, y, w, h, 5.0);
            g.scr();
        }

        /** Brighter orange, more opaque (0.11.10 was 0.94/0.50/0.20 at 28%). */
        private static final SZB TINT = new SZB(1.0f, 0.56f, 0.18f, 0.45f);

        /** How far the box reaches past the word and the line, in pixels. */
        static final double BOX_X = 4, BOX_Y = 3;
    }
}
