package io.github.badwor7h.elevenlabs;

import bitwig.obf.JW;
import bitwig.obf.SZB;
import bitwig.obf.edN; // Bitwig's multi-line text editor (inside the field)
import bitwig.obf.eem; // the text-model adapter for a JW value
import bitwig.obf.een; // a text model
import bitwig.obf.eeu; // Bitwig's multi-line text field
import com.bitwig.base.geom.DoublePoint;
import com.bitwig.base.geom.uXa;
import com.bitwig.graphics.ijY;

import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bitwig's multi-line text field (eeu) whose editor shows every [audio tag] in ElevenLabs' tag
 * colour (#B645C5), as Export: Filename Patterns colours its tags.
 *
 * <p>edN paints a line's text in one colour: ymo(line) if set, else its style's. Our editor makes
 * ymo() transparent and, after super, draws the text itself in runs (plain / tag colour) at the
 * editor's own character positions (scr(i): x and line top; baseline = top + ascent). Selected
 * text is left to Bitwig.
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

        /** ElevenLabs' colour for audio tags on its web page. */
        static final SZB TAG_COLOUR = new SZB(0xB6 / 255f, 0x45 / 255f, 0xC5 / 255f, 1f);
        private static final SZB CLEAR = new SZB(0f, 0f, 0f, 0f);

        /** Bitwig's own unselected text is hidden; paintText draws it all (no fringe from drawing twice). */
        @Override
        public SZB ymo(int line) {
            return CLEAR;
        }

        @Override
        public void beI(ijY g, uXa clip) {
            super.beI(g, clip);
            try {
                paintText(g);
            } catch (Throwable t) {
                if (!logged) {
                    logged = true;
                    VoiceChanger.log("tag colour failed", t);
                }
            }
        }

        /** Every unselected character, in runs of one colour per line, with edN's font and baseline. */
        private void paintText(ijY g) {
            String s = text.get();
            if (s == null || s.isEmpty()) return;
            g.beI(EDy());
            double ascent = g.PJ3().beI();
            SZB plain; // edN.pKg() is private: the same, from the editor's style
            try { plain = yAy().XUO().beI(this); } catch (Throwable t) { plain = null; }
            if (plain == null) plain = new SZB(0.85f, 0.85f, 0.85f, 1f);
            boolean[] tag = new boolean[s.length()];
            Matcher m = TAG.matcher(s);
            while (m.find()) for (int i = m.start(); i < m.end(); i++) tag[i] = true;
            int selA = -1, selB = -1; // Bitwig draws the selected characters itself
            try { int x = iPK(), y = E2Q(); selA = Math.min(x, y); selB = Math.max(x, y); } catch (Throwable ignored) { }
            boolean[] skip = new boolean[s.length()];
            for (int i = Math.max(0, selA); i < Math.min(selB, s.length()); i++) skip[i] = true;
            int start = 0;
            DoublePoint a = scr(0);
            for (int i = 1; i <= s.length(); i++) {
                boolean end = i == s.length();
                DoublePoint b = end ? null : scr(i);
                boolean newLine = !end && (s.charAt(i - 1) == '\n' || Math.abs(b.Gef() - a.Gef()) > 0.5);
                boolean newRun = !end && (tag[i] != tag[start] || skip[i] != skip[start]);
                if (end || newLine || newRun) {
                    String run = s.substring(start, i).replace("\n", "");
                    if (!run.isEmpty() && !skip[start]) g.beI(a.beI(), a.Gef() + ascent, run, tag[start] ? TAG_COLOUR : plain);
                    start = i;
                    a = b;
                }
            }
        }
    }
}
