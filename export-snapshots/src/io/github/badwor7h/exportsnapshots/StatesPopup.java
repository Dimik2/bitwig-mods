package io.github.badwor7h.exportsnapshots;

import bitwig.obf.dBz; // a button
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.dvv; // Bitwig's dialog base
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a label
import bitwig.obf.ekS; // a colour a widget can take

import java.util.function.Consumer;

/**
 * Save Snapshot: a name (the next free "Snapshot N"), a quiet line saying snapshots belong to this
 * project, Cancel / Save. Saving under an existing name asks a second click before replacing it.
 */
final class StatesPopup extends dvv {
    /** The popup's width, in layout units. */
    private static final long WIDTH = 280;

    private final Store store;
    private final Consumer<String> onSave;
    private final TextValue name;
    private dwy note;
    private String confirmReplace; // the name the next click on Save replaces
    private boolean done;

    StatesPopup(Store store, Consumer<String> onSave) {
        super();
        this.store = store;
        this.onSave = onSave;
        this.name = new TextValue(store.nextName(), t -> { confirmReplace = null; say(""); });
        XhI();
        a_(Units.fixed(WIDTH));
        H_();
        neH("Save Snapshot");
        Bqd(true);
        Ml2(true);
    }

    void open(dwF clicked) {
        dwF root = ExportSnapshots.root(clicked);
        MgQ(root);
        ExportSnapshots.log("save popup opened over " + (root == null ? "null" : root.getClass().getName()));
    }

    @Override
    public void sCA(dXL content) {
        dXL col = dXL.unz(4);
        try {
            col.IvP(left(dwy.LYs("Name")));
            bitwig.obf.eey field = bitwig.obf.eey.Gef(name); // Bitwig's one-line text field
            try { field.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { }
            col.IvP(field);
            col.sCA(4L);
            // Where it goes: the list of snapshots is in the Snapshots menu itself
            col.IvP(left(quiet(content, "Saved with this project: other projects have their own snapshots.")));
            note = quiet(content, "");
            col.IvP(left(note));
            col.sCA(4L);
            dXL buttons = dXL.BBg(6);
            buttons.unz(0.5f);
            buttons.ocs();
            buttons.IvP(dBz.beI("Cancel", (Runnable) this::BCC));
            buttons.IvP(dBz.beI("Save", (Runnable) this::ke_));
            col.IvP(buttons);
        } catch (Throwable t) {
            ExportSnapshots.log("popup build failed", t);
            col.IvP(dwy.LYs("Error: " + t)); // the window explains itself
        }
        content.beI(col, 1f);
    }

    /** Save. */
    @Override
    public void ke_() {
        String n = Store.clean(String.valueOf(name.getValue()));
        if (n.isEmpty()) {
            say("Type a name first");
            return;
        }
        if (store.exists(n) && !n.equalsIgnoreCase(confirmReplace)) {
            confirmReplace = n;
            say("“" + n + "” exists: click Save again to replace it");
            return;
        }
        if (done) return;
        done = true;
        try {
            super.ke_(); // closes the popup
        } catch (Throwable t) {
            ExportSnapshots.log("popup close", t);
        }
        try {
            onSave.accept(n);
        } catch (Throwable t) {
            ExportSnapshots.log("save failed", t);
        }
    }

    /** Bitwig's own button row is never shown: the popup has its own buttons at the bottom. */
    @Override
    public void beI(dXL buttons) {
        super.beI(dXL.BBg(0));
    }

    private void say(String text) {
        try { if (note != null) note.dvk(text); } catch (Throwable ignored) { }
    }

    private static dXL left(dwF w) {
        dXL r = dXL.BBg(0);
        r.unz(0.5f);
        r.IvP(w);
        r.ocs();
        return r;
    }

    private static dwy quiet(dwF context, String text) {
        dwy label = dwy.LYs(text);
        try {
            label.beI((bitwig.obf.eld) context.MXz().Bqk()); // small font, as the track header's "Sends"
            label.sCA((ekS) context.mum().dYz()); // quiet colour
        } catch (Throwable t) {
            ExportSnapshots.log("quiet label style not applied", t);
        }
        return label;
    }
}
