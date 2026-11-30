package io.github.badwor7h.elevenlabs;

import bitwig.obf.cJw; // the Settings page base: BBg(label, widget) its labelled row helper
import bitwig.obf.dwF; // a widget
import bitwig.obf.eey; // a one-line text editor (eeb is the search field)
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;

/**
 * The API key's text field in Settings. Framework: Preference Menu Registration builds each labelled
 * row with Bitwig's helper {@code cJw.BBg(String label, dwF widget)}, which joins the label widget and
 * the control ({@code cJw.Gef(dwF, dwF)}). The ENTRY hook notes the label; for this mod's row the
 * join gets a text field instead of the placeholder dropdown. Bitwig's own rows are keyed, not
 * labelled "API key", so only a mod's row with that exact label is changed.
 */
public final class KeyHooks {
    static final String LABEL = "API key";
    static final String PLACEHOLDER = "elevenlabs-integration";
    static final long KEY_W = 190; // layout units

    private static final ThreadLocal<String> ROW = new ThreadLocal<>();

    private KeyHooks() { }

    @Hook(id = "settings-row-label", target = cJw.class, method = "BBg(Ljava/lang/String;LdwF;)LdwF;", at = At.ENTRY)
    public static void rowLabel(@Arg(0) String label) {
        ROW.set(LABEL.equals(label) ? label : null);
    }

    @Hook(id = "settings-row-widget", target = cJw.class, method = "BBg(Ljava/lang/String;LdwF;)LdwF;", at = At.REPLACE_CALL,
          callOwner = cJw.class, call = "Gef(LdwF;LdwF;)LdwF;")
    public static dwF rowJoin(dwF label, dwF widget) {
        String ours = ROW.get();
        ROW.remove();
        if (ours != null) {
            try {
                KeyValue value = new KeyValue();
                eey field = eey.Gef(value);
                dim(field, VoiceChanger.key());
                value.onChange = k -> dim(field, k);
                Ui.later(() -> {
                    dim(field, VoiceChanger.key()); // again once its editor exists
                    // Full brightness while it has the focus (editing), dim again when it loses it
                    bitwig.obf.NVD refocus = e -> dim(field, VoiceChanger.key());
                    try {
                        field.fBD(refocus);
                        bitwig.obf.eej editor = field.Iba();
                        if (editor != null) editor.fBD(refocus);
                    } catch (Throwable t) {
                        VoiceChanger.log("Settings: focus listener failed", t);
                    }
                });
                field.a_(Units.atLeast(KEY_W)); // the rest of the row
                // Bitwig's own row (cJw.Gef): gap 3, children centred vertically, the label left-aligned in a
                // box. Only the label column's fixed width (aCo.JTf()) is left out, so the field starts
                // right after the label and takes the rest of the row.
                bitwig.obf.dXL row = bitwig.obf.dXL.BBg(3);
                row.unz(0.5f);
                label.Bqk(0f);
                bitwig.obf.doV labelBox = bitwig.obf.doV.beI(label, 0, 0, 0, 0);
                labelBox.cCV(true);
                row.IvP(labelBox);
                row.sCA(8L);
                row.beI(field, 1f);
                row.sCA(8L);
                row.IvP(keyLink());
                VoiceChanger.log("Settings: API key field added");
                return row;
            } catch (Throwable t) {
                VoiceChanger.log("Settings: API key field failed, placeholder kept", t);
            }
        }
        return cJw.Gef(label, widget);
    }

    static final String KEYS_URL = "https://elevenlabs.io/app/developers/api-keys";
    static final double SET_OPACITY = 0.45;

    /**
     * A set key is shown dimmed: the widget's opacity (dxu.eLj, 0–1, read by its colours through
     * YU()), on the field and on its editor, which draws the text.
     */
    static void dim(eey field, String key) {
        boolean editing = false;
        try {
            editing = field.jtI() != bitwig.obf.dqZ.beI; // focused (dqZ.beI is NOT_FOCUSED)
            bitwig.obf.eej editor = field.Iba();
            if (editor != null) editing |= editor.jtI() != bitwig.obf.dqZ.beI;
        } catch (Throwable ignored) { }
        double o = editing || key == null || key.isBlank() ? 1.0 : SET_OPACITY;
        try {
            field.eLj(o);
            bitwig.obf.eej editor = field.Iba();
            if (editor != null) editor.eLj(o);
        } catch (Throwable t) {
            VoiceChanger.log("Settings: key dimming failed", t);
        }
    }

    /**
     * "Get a key" at the end of the row: Bitwig's own link button, dBL.beI(text, url). Its default
     * style is "Text link" (the theme's Link Text colour, lit on hover with Link Text Rollover), and
     * Bitwig opens the address in the browser. On the same line as the field, so the row keeps one
     * line's height (0.6.4's line under it put the row off-centre with the mod's name).
     */
    private static dwF keyLink() {
        bitwig.obf.dBL link = bitwig.obf.dBL.beI("Get a key", KEYS_URL);
        try { link.zzi(KEYS_URL); } catch (Throwable ignored) { } // the address as its tooltip
        return link;
    }
}
