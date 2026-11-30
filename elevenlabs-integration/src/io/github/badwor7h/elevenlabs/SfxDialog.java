package io.github.badwor7h.elevenlabs;

import bitwig.obf.SZB; // a colour
import bitwig.obf.dAW; // a checkbox with its title
import bitwig.obf.dBz; // a button
import bitwig.obf.dDu; // a dropdown
import bitwig.obf.dOD; // a slider
import bitwig.obf.dPX; // a number field's text format
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.doI; // binds a widget property to a value
import bitwig.obf.doV; // margins and a background around one widget
import bitwig.obf.dvv; // Bitwig's dialog base (OK / Cancel)
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a label
import bitwig.obf.ekS; // a colour a widget can take

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * "ElevenLabs Sound Effects", laid out as the Text to Speech window without the voice browser: the
 * PROMPT on the left (as TEXT), SETTINGS on the right in the side panel's width (Model, Duration
 * with Auto, Prompt influence, Loop), the cost line, Cancel and OK. As ElevenLabs' Sound Effects page.
 */
final class SfxDialog extends dvv {
    /** The models: SFX v3 (newest) and SFX v2 (ElevenLabs' default, deprecated 1 March 2027). */
    static final String[] MODEL_IDS = {"eleven_text_to_sound_v3", "eleven_text_to_sound_v2"};
    static final String[] MODEL_NAMES = {"SFX v3", "SFX v2"};

    /** What OK hands on. seconds is null for Auto. */
    record Choices(String prompt, String modelId, Double seconds, double influence, boolean loop) { }

    private final TextValue prompt;
    private final Choice model;
    private final Toggle auto, loop;
    private final Num duration;
    private final Percent influence;
    private final double selectionSeconds;
    private final Consumer<Choices> onOk;
    private dwy costLabel, lengthLabel;
    private dwF durationBlock;
    private long creditsLeft = -1;
    private ekS quiet, black;
    private final List<dwy> sectionLabels = new ArrayList<>();

    SfxDialog(String text, String modelId, boolean auto, double seconds, double influence, boolean loop,
              double selectionSeconds, Consumer<Choices> onOk) {
        super();
        this.prompt = new TextValue(text, t -> updateCost());
        int mi = 0;
        for (int i = 0; i < MODEL_IDS.length; i++) if (MODEL_IDS[i].equals(modelId)) mi = i;
        this.model = new Choice(MODEL_NAMES[mi]);
        this.auto = new Toggle(auto);
        this.auto.onChange = () -> { applyAuto(); updateCost(); };
        this.duration = new Num(0.5, 30, seconds);
        this.duration.onEdit = this::updateCost;
        this.influence = new Percent(influence * 100);
        this.loop = new Toggle(loop);
        this.selectionSeconds = selectionSeconds;
        this.onOk = onOk;
        XhI();
        a_(Units.prefer(520, 760));
        Gef(Units.prefer(300, 380));
        H_();
        neH(SoundEffects.TITLE);
        Bqd(true);
        Ml2(true);
    }

    @Override
    public void sCA(dXL content) {
        quiet = rgb("sfx detail", 115, 115, 115);
        try { black = (ekS) content.mum().jao(); } catch (Throwable t) { black = rgb("sfx tile", 18, 18, 18); }
        dXL main = dXL.BBg(12);
        dXL left = dXL.unz(3);
        left.IvP(sectionTitle("Prompt"));
        left.beI(promptBox(), 1f);
        main.beI(left, 1f);
        main.IvP(side());
        content.beI(main, 1f);
        applyAuto();
        VoiceChanger.inBackground("credits", this::loadCredits);
    }

    private dwF promptBox() {
        bitwig.obf.eeu box = bitwig.obf.eeu.beI(prompt); // Bitwig's multi-line text field, as Text to Speech's
        box.a_(Units.atLeast(160));
        box.Gef(Units.atLeast(60));
        doV tile = doV.beI(box, 4, 4, 4, 4);
        try { tile.beI(tile.EO().qJX()); } catch (Throwable ignored) { }
        try { if (black != null) tile.unz(black); } catch (Throwable ignored) { }
        VoiceDialog.tip(box, TIP_PROMPT);
        return tile;
    }

    private dwF side() {
        long w = VoiceDialog.SIDE_W;
        dXL col = dXL.unz(3);
        col.IvP(sectionTitle("Settings"));
        col.IvP(VoiceDialog.tipped(dwy.LYs("Model"), TIP_MODEL));
        dDu models = dDu.beI(model, MODEL_NAMES);
        models.a_(Units.fixed(w));
        try { models.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { }
        col.IvP(models);
        col.sCA(VoiceDialog.SET_GAP);
        col.IvP(VoiceDialog.tipped(dAW.beI("Auto duration", auto), TIP_AUTO));
        col.sCA(VoiceDialog.SET_GAP);
        durationBlock = slider("Duration", "0.5 s", "30 s", duration, Double.isFinite(selectionSeconds) && selectionSeconds > 0
            ? clampSeconds(selectionSeconds) : 5, new SecondsFormat(), TIP_DURATION);
        col.IvP(durationBlock);
        col.sCA(VoiceDialog.SET_GAP);
        col.IvP(slider("Prompt influence", "More creative", "Follows the prompt", influence, 30, new Percent.Format(), TIP_INFLUENCE));
        col.sCA(VoiceDialog.SET_GAP);
        col.IvP(VoiceDialog.tipped(dAW.beI("Loop", loop), TIP_LOOP));
        col.ocs(); // the rest of the height above the cost line
        col.sCA(6L);
        col.IvP(VoiceDialog.separator());
        col.sCA(VoiceDialog.GAP);
        lengthLabel = quietLabel(lengthText());
        col.IvP(row(lengthLabel));
        costLabel = quietLabel(costText());
        VoiceDialog.tip(costLabel, TIP_COST);
        col.IvP(row(costLabel));
        col.sCA(6L);
        dXL buttons = dXL.BBg(6);
        buttons.unz(0.5f);
        buttons.beI(dBz.beI("Cancel", (Runnable) this::BCC), 1f);
        buttons.beI(dBz.beI("OK", (Runnable) this::ke_), 1f);
        col.IvP(buttons);
        col.a_(Units.fixed(w));
        return col;
    }

    private static dXL row(dwF w) {
        dXL r = dXL.BBg(0);
        r.unz(0.5f);
        r.IvP(w);
        r.ocs();
        return r;
    }

    static double clampSeconds(double s) {
        return Math.max(0.5, Math.min(30, Math.round(s * 10) / 10.0));
    }

    private void applyAuto() {
        try { if (durationBlock != null) durationBlock.t_(!auto.getBoolValue()); } catch (Throwable ignored) { }
    }

    // ---- the info lines ----

    private String lengthText() {
        if (Double.isFinite(selectionSeconds) && selectionSeconds > 0)
            return String.format(Locale.ROOT, "Selection: %.1f s%s", selectionSeconds,
                selectionSeconds > 30 ? " (loop fills it)" : "");
        return "Starts at the clicked line";
    }

    /** ElevenLabs' docs: 40 credits a second with a set length; with Auto, about 200 a generation. */
    private long cost() {
        return auto.getBoolValue() ? 200 : Math.round(40 * duration.get());
    }

    private String costText() {
        String c = (auto.getBoolValue() ? "About " : "Costs ") + String.format(Locale.ROOT, "%,d credits", cost());
        return creditsLeft >= 0 ? c + String.format(Locale.ROOT, " · %,d credits remaining", creditsLeft) : c;
    }

    private void updateCost() {
        try { if (costLabel != null) costLabel.dvk(costText()); } catch (Throwable ignored) { }
    }

    private void loadCredits() {
        try {
            creditsLeft = ElevenLabs.creditsLeft(VoiceChanger.key());
        } catch (Exception e) {
            VoiceChanger.log("credits failed", e);
        }
        Ui.later(this::updateCost);
    }

    // ---- OK / Cancel ----

    @Override
    public void beI(dXL buttons) {
        super.beI(dXL.BBg(0)); // Bitwig's own row is never shown: Cancel and OK sit under the cost line
    }

    @Override
    public void ke_() {
        String text = String.valueOf(prompt.getValue()).strip();
        if (text.isEmpty()) {
            Ui.toast("Describe the sound first");
            return;
        }
        int mi = 0;
        for (int i = 0; i < MODEL_NAMES.length; i++) if (MODEL_NAMES[i].equals(model.getValue())) mi = i;
        Choices c = new Choices(text, MODEL_IDS[mi], auto.getBoolValue() ? null : clampSeconds(duration.get()),
            Math.round(influence.get()) / 100.0, loop.getBoolValue());
        super.ke_();
        onOk.accept(c);
    }

    void open(Object clicked) {
        dwF w = clicked instanceof dwF d ? d : null;
        if (w != null) {
            for (int guard = 0; guard < 200; guard++) {
                dwF up;
                try { up = w.oRH(); } catch (Throwable t) { break; }
                if (up == null) break;
                w = up;
            }
        }
        MgQ(w);
        Ui.later(() -> { for (dwy l : sectionLabels) sectionStyle(l); }); // as VoiceDialog: once open
    }

    // ---- widgets, as in VoiceDialog ----

    private static ekS rgb(String name, int r, int g, int b) {
        try { return (ekS) bitwig.obf.egG.beI(name, SZB.beI(r, g, b)); } catch (Throwable t) { return null; }
    }

    private dwy quietLabel(String text) {
        dwy l = dwy.LYs(text);
        try { if (quiet != null) l.sCA(quiet); } catch (Throwable ignored) { }
        return l;
    }

    private dwF sectionTitle(String text) {
        dwy l = dwy.LYs(text.toUpperCase(Locale.ROOT));
        sectionLabels.add(l);
        sectionStyle(l);
        try { l.Gef(bitwig.obf.zfc.beI()); } catch (Throwable ignored) { }
        try { l.Bqk(0f); } catch (Throwable ignored) { }
        return row(l);
    }

    private static void sectionStyle(dwy l) {
        try {
            bitwig.obf.ehb f = l.jl_().jao().beI("Uppercase header");
            if (f == null) f = l.jl_().jao().scr();
            l.beI((bitwig.obf.eld) f); // the font setter (see VoiceDialog.sectionStyle)
        } catch (Throwable t) {
            VoiceChanger.log("section font not set", t);
        }
        try { l.sCA(SZB.beI(239, 128, 51)); } catch (Throwable ignored) { }
    }

    /** A titled slider with its end words and a number field, as VoiceDialog's. */
    private dwF slider(String title, String left, String right, Num value, double defaultValue, dPX format, String tooltip) {
        dXL block = dXL.unz(1);
        block.IvP(VoiceDialog.tipped(dwy.LYs(title), tooltip));
        dXL ends = dXL.BBg(0);
        ends.unz(0.5f);
        ends.IvP(VoiceDialog.tight(quietLabel(left), tooltip));
        ends.ocs();
        ends.IvP(VoiceDialog.tight(quietLabel(right), tooltip));
        block.IvP(ends);
        try {
            dOD bar = dOD.IKw();
            bar.fmw(false);
            bar.nhI(value.min);
            bar.IvP(value.max);
            bar.mYH(false);
            bar.iMb(false);
            doI.beI(bar.FyV(), value);
            doI.beI(bar.HOV(), value);
            bar.f_(value);
            try { bar.zzi((bitwig.obf.NVD) e -> value.setDoubleValue(defaultValue)); } catch (Throwable ignored) { }
            doV frame = doV.sCA(bar, 2);
            try {
                frame.beI(bar.EO().rw3().BBg());
                frame.unz((ekS) bar.mum().jao());
            } catch (Throwable ignored) { }
            frame.Gef(bitwig.obf.Xyf.Gef);
            bitwig.obf.dPn field = bitwig.obf.dPn.beI(value);
            try { field.af(false); field.f_(value); } catch (Throwable ignored) { }
            try { field.MgQ(format.jD_()); } catch (Throwable t) { VoiceChanger.log("number format not applied", t); }
            field.a_(Units.fixed(VoiceDialog.PERCENT_W + 6));
            field.Gef(bitwig.obf.Xyf.Gef);
            dXL line = dXL.BBg(3);
            line.unz(0.5f);
            line.beI(frame, 1f);
            line.IvP(field);
            line.a_(Units.fixed(VoiceDialog.SIDE_W));
            block.IvP(line);
        } catch (Throwable t) {
            VoiceChanger.log("slider " + title + " failed", t);
        }
        return block;
    }

    /** "12.5 s"; typing "12.5", "12,5" or "12.5s" works. */
    static final class SecondsFormat implements dPX {
        @Override public String beI(double v) { return String.format(Locale.ROOT, "%.1f s", v); }
        @Override public String beI(double v, boolean a, boolean b) { return beI(v); }
        @Override public double beI(String text, double fallback) {
            try {
                double d = Double.parseDouble(text.toLowerCase(Locale.ROOT).replace("s", "").replace(",", ".").trim());
                return Double.isFinite(d) ? clampSeconds(d) : fallback;
            } catch (Throwable t) {
                return fallback;
            }
        }
    }

    // ---- hover texts (ElevenLabs' docs, in short) ----
    static final String TIP_PROMPT = "Describe the sound: what makes it, where, and how it develops. "
        + "Audio terms work too (riser, impact, drone, foley).";
    static final String TIP_MODEL = "SFX v3 is ElevenLabs' newest sound effects model: it follows multi-part prompts more "
        + "closely and handles vocal and musical sounds better. SFX v2 is being retired on 1 March 2027.";
    static final String TIP_AUTO = "Let ElevenLabs pick the length from the prompt.";
    static final String TIP_DURATION = "The sound's length, 0.5 to 30 seconds. With a time range selected it starts at the range's length.";
    static final String TIP_INFLUENCE = "How closely the sound follows the prompt. Higher follows it more closely, with less variation.";
    static final String TIP_LOOP = "Makes a sound that loops smoothly. With a time range longer than the sound, the clip loops to fill it.";
    static final String TIP_COST = "ElevenLabs' docs: 40 credits a second when the length is set; with Auto, about 200 credits a generation. "
        + "The notification afterwards says what it actually cost.";
}
