package io.github.badwor7h.exportfilenames;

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
 * Bitwig's multi-line text field (eeu) whose editor shows every known [Tag] of a file-name pattern in
 * its category's colour.
 *
 * <p>edN paints a line's text in one colour: ymo(line) if set, else its style's. Our editor makes
 * ymo() transparent and, after super, draws the text itself in runs (plain / tag colour) at the
 * editor's own character positions (scr(i): x and line top; baseline = top + ascent). Selected text
 * is left to Bitwig. eeu makes its editor in MgQ(een); we return ours, built as edN.beI(een) does.
 */
final class TagField extends eeu {
    private static final Pattern TAG = NamePattern.KNOWN; // only the tags the mod knows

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

        /** Fully transparent: Bitwig's own (unselected) text is hidden; we draw it all ourselves. */
        private static final SZB CLEAR = new SZB(0f, 0f, 0f, 0f);

        /**
         * A line's text colour (edN's line painter uses it for unselected text, instead of pKg()).
         * 0.9.8 hides Bitwig's text this way and draws every character itself after super: 0.9.7 drew
         * coloured words over Bitwig's white ones and showed a white fringe and a slight offset.
         */
        @Override
        public SZB ymo(int line) {
            return CLEAR;
        }

        @Override
        public void beI(ijY g, uXa clip) {
            super.beI(g, clip); // background work, the selection's text; the rest is transparent
            try {
                paintText(g);
            } catch (Throwable t) {
                if (!logged) {
                    logged = true;
                    FilenamePatterns.log("tag colour failed", t);
                }
            }
        }

        /**
         * Every character, in runs: plain text in Bitwig's text colour (its style's, as edN.pKg() reads it), a known tag (brackets
         * included, 0.10.2) in its category colour. Same font (EDy()) and baseline (line top + ascent)
         * as edN's own painter; a run starts at its first character's x (scr(i)).
         */
        private void paintText(ijY g) {
            String s = text.get();
            if (s == null || s.isEmpty()) return;
            g.beI(EDy());
            double ascent = g.PJ3().beI();
            SZB plain; // edN.pKg() is private: the same, from the editor's style
            try { plain = yAy().XUO().beI(this); } catch (Throwable t) { plain = new SZB(0.85f, 0.85f, 0.85f, 1f); }
            if (plain == null) plain = new SZB(0.85f, 0.85f, 0.85f, 1f);
            SZB[] colours = new SZB[s.length()];
            Matcher m = TAG.matcher(s);
            while (m.find()) {
                SZB c = colour(NamePattern.known(m.group().substring(1, m.group().length() - 1)));
                for (int i = m.start(); i < m.end(); i++) colours[i] = c; // brackets too (0.10.2)
            }
            // Selected characters: Bitwig draws them itself (in the selection's text colour, past ymo());
            // drawing ours too doubled them with a fringe (0.10.4). The selection is iPK()..E2Q().
            int selA = -1, selB = -1;
            try { int x = iPK(), y = E2Q(); selA = Math.min(x, y); selB = Math.max(x, y); } catch (Throwable ignored) { }
            boolean[] skip = new boolean[s.length()];
            for (int i = Math.max(0, selA); i < Math.min(selB, s.length()); i++) skip[i] = true;
            int start = 0;
            DoublePoint a = scr(0);
            for (int i = 1; i <= s.length(); i++) {
                boolean end = i == s.length();
                DoublePoint b = end ? null : scr(i);
                boolean newLine = !end && (s.charAt(i - 1) == '\n' || Math.abs(b.Gef() - a.Gef()) > 0.5);
                boolean newColour = !end && (colours[i] != colours[start] || skip[i] != skip[start]);
                if (end || newLine || newColour) {
                    String run = s.substring(start, i).replace("\n", "");
                    if (!run.isEmpty() && !skip[start]) g.beI(a.beI(), a.Gef() + ascent, run, colours[start] == null ? plain : colours[start]);
                    start = i;
                    a = b;
                }
            }
        }

        /** The tag's category colour (NamePattern.CATEGORY_RGB, drawn as given), one SZB per colour. */
        private static final java.util.Map<Integer, SZB> COLOURS = new java.util.concurrent.ConcurrentHashMap<>();

        private static SZB colour(String tag) {
            int[] c = NamePattern.rgb(tag);
            return COLOURS.computeIfAbsent((c[0] << 16) | (c[1] << 8) | c[2], k -> new SZB(c[0] / 255f, c[1] / 255f, c[2] / 255f, 1f));
        }
    }
}
