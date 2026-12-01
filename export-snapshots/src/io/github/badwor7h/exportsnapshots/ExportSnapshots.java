package io.github.badwor7h.exportsnapshots;

import bitwig.obf.cKJ; // the Export Audio dialog
import bitwig.obf.dBz; // a button
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.dvv; // Bitwig's dialog base: its bottom row holds Cancel / OK
import bitwig.obf.dwF; // a widget
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.iface.bMt; // a project, as the dialog sees it
import com.bitwig.flt.document.core.master.CmH; // the project document

import java.io.File;
import java.util.Map;

/**
 * Export: Snapshots. One hook: when a dialog builds its bottom row (the left part, before the
 * stretch and Cancel / OK), the Export Audio dialog gets "Snapshots…": a menu to put back or save
 * the whole window. Snapshots are JSON files in the project's folder, under export-snapshots.
 */
public final class ExportSnapshots {
    static final Bml.Mod MOD = Bml.mod("export-snapshots");
    static final String VERSION = "1.0.1";

    private ExportSnapshots() {
    }

    // ---------- log: Bitwig's log (the development builds also wrote a debug file; removed for release) ----------

    static void log(String s) {
        MOD.log(s);
    }

    static void log(String s, Throwable t) {
        MOD.log(s, t);
    }

    // ---------- the hook ----------

    @Hook(id = "dialog-bottom-row", target = dvv.class, method = "sCA(LdXL;)V", at = At.ENTRY)
    public static void bottomRow(@This dvv dialog, @Arg(0) dXL row) {
        if (!(dialog instanceof cKJ export)) return;
        try {
            Buttons b = new Buttons(export);
            b.add(row);
            log("buttons " + VERSION + " added to Export Audio");
        } catch (Throwable t) {
            log("could not add the state buttons", t);
        }
    }

    /** The Snapshots button, for one open Export Audio dialog. */
    static final class Buttons {
        static final String ITEM_ICON = "play.svg";  // as the browser's Snapshots menu rows
        static final String SAVE_ICON = "plus.svg";  // as its "Save Snapshot..." (Bitwig's save_snapshot action)
        final cKJ dialog;
        dBz button;

        Buttons(cKJ dialog) {
            this.dialog = dialog;
        }

        void add(dXL row) {
            button = dialog.VNw("Snapshots\u2026"); // Bitwig's own dialog button, as Cancel / OK
            button.sCA((Runnable) this::menu);
            try {
                button.zzi("Save these export settings as a snapshot,\nor put a saved one back.");
            } catch (Throwable t) {
                log("could not set the button tooltip", t);
            }
            row.IvP(button);
        }

        /** The project's folder, or null (with a notification) when it can't hold snapshots. */
        Store store() {
            bMt project = dialog.fBD();
            if (!(project instanceof CmH doc)) {
                toast("Export snapshots need a project");
                log("project is " + (project == null ? "null" : project.getClass().getName()));
                return null;
            }
            File folder = null;
            try {
                folder = doc.PJ3().beI();
            } catch (Throwable t) {
                log("could not read the project folder", t);
            }
            log("project folder: " + folder);
            File[] projects = folder == null ? null : folder.listFiles((d, n) -> n.toLowerCase().endsWith(".bwproject"));
            if (projects == null || projects.length == 0) {
                // An unsaved project lives in Bitwig's temporary folder, which goes away
                toast("Save the project first to keep export snapshots with it");
                return null;
            }
            return new Store(folder);
        }

        /**
         * Bitwig's own menu, laid out as the browser's Snapshots menu: the orange SNAPSHOTS title, one row
         * per snapshot (icon, name, × at the right), then "+ Save Snapshot…". It opens upwards from the button.
         */
        private void menu() {
            try {
                Store store = store();
                if (store == null) return;
                java.util.List<String> names = store.names();
                log("menu: " + names.size() + " snapshots in " + store.dir);
                bitwig.obf.dMt menu = bitwig.obf.dMt.MgQ(button);
                try {
                    menu.wGt(new bitwig.obf.Zdz("Snapshots", "Snapshots")); // the title row (dMk); Zdz = literal text (a plain String is a translation key: it showed blank)
                } catch (Throwable t) {
                    log("menu title", t);
                }
                for (String n : names) row(menu, store, n);
                bitwig.obf.dLy save = menu.beI("Save Snapshot\u2026", (Runnable) () -> Ui.later(() -> saveClicked(store)));
                try { save.wGt(SAVE_ICON); } catch (Throwable t) { log("save icon", t); }
                // Left edges lined up, the menu's bottom at the button's top (dQF.beI: before the anchor)
                menu.beI(new bitwig.obf.dQP(button, bitwig.obf.dQF.Gef, bitwig.obf.dQF.beI), true);
                log("menu shown");
            } catch (Throwable t) {
                log("Snapshots menu failed", t);
                toast("Snapshots menu failed");
            }
        }

        /** One snapshot row, built as Bitwig's dMt.beI(label, pick, close), with an icon on the name. */
        private void row(bitwig.obf.dMt menu, Store store, String n) {
            bitwig.obf.dLy item = bitwig.obf.dLy.beI(n);
            item.beI((Runnable) () -> openSnapshot(store, n));
            try { item.wGt(ITEM_ICON); } catch (Throwable t) { log("item icon", t); }
            bitwig.obf.dLy close = bitwig.obf.dLy.beI(bitwig.obf.dLX.sCA);
            close.wGt("close.svg");
            final dXL[] rowBox = new dXL[1];
            close.beI((Runnable) () -> deleteSnapshot(store, n, rowBox[0]));
            close.a_(bitwig.obf.Xyf.ZRB);
            rowBox[0] = dXL.beI(0, new dwF[] {item, close});
            menu.Anf(rowBox[0]);
        }

        private void openSnapshot(Store store, String name) {
            try {
                Map<String, Object> state = store.read(name);
                toast(State.apply(dialog, state, name));
            } catch (Throwable t) {
                log("could not open snapshot " + name, t);
                toast("Could not open snapshot \u201C" + name + "\u201D");
            }
        }

        private void deleteSnapshot(Store store, String name, dwF row) {
            boolean ok = store.delete(name);
            log("delete " + name + ": " + ok);
            if (!ok) {
                toast("Could not delete snapshot \u201C" + name + "\u201D");
                return;
            }
            toast("Deleted snapshot \u201C" + name + "\u201D");
            try {
                if (row != null) row.t_(false);
            } catch (Throwable t) {
                log("could not hide the deleted row", t);
            }
        }

        private void saveClicked(Store store) {
            try {
                new StatesPopup(store, name -> {
                    try {
                        Map<String, Object> state = State.capture(dialog);
                        File f = store.write(name, state);
                        log("saved " + f);
                        toast("Saved snapshot \u201C" + Store.clean(name) + "\u201D");
                    } catch (Throwable t) {
                        log("could not save snapshot " + name, t);
                        toast("Could not save snapshot \u201C" + name + "\u201D");
                    }
                }).open(button);
            } catch (Throwable t) {
                log("Save Snapshot failed", t);
                toast("Save Snapshot failed");
            }
        }
    }

    /** Runs on Bitwig's UI thread after the current event (a menu closes before the popup opens). */
    static final class Ui {
        static void later(Runnable r) {
            bitwig.obf.drf.EO().asyncExec(() -> {
                try { r.run(); } catch (Throwable t) { log("UI task failed", t); }
            });
        }
    }

    /** Bitwig's own short notification (Framework: Notifications). */
    static void toast(String text) {
        log("notify: " + text);
        try {
            bml.notifications.Notifications.toast(text);
        } catch (Throwable t) {
            log("notification failed", t);
        }
    }

    /** The topmost widget above w: popups anchor there (anchoring to the button failed 1 time in 5). */
    static dwF root(dwF w) {
        for (int guard = 0; w != null && guard < 200; guard++) {
            dwF up;
            try {
                up = w.oRH();
            } catch (Throwable t) {
                break;
            }
            if (up == null) break;
            w = up;
        }
        return w;
    }
}
