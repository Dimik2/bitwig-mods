package io.github.badwor7h.missingfiles;

import bitwig.obf.Km;   // what the preview shows
import bitwig.obf.MkI;  // a file's state
import bitwig.obf.NVD;  // a listener
import bitwig.obf.cMk;  // the Project panel's file list
import bitwig.obf.Fx;   // file types' icons
import bitwig.obf.SYP;  // a width from and to
import bitwig.obf.Xyf;  // Bitwig's standard sizes
import bitwig.obf.dBz;  // a button
import bitwig.obf.dYb;  // a place whose widget follows a value
import bitwig.obf.dYq;  // widgets in lines, as words in a text
import bitwig.obf.dXL;  // a row or column of widgets
import bitwig.obf.doI;  // binds a widget's property to a value
import bitwig.obf.doV;  // a widget with room around it
import bitwig.obf.dsq;  // an icon
import bitwig.obf.dvR;  // a text
import bitwig.obf.dwF;  // a widget
import bitwig.obf.dvU;  // how a text is cut off
import bitwig.obf.dwy;  // a text
import bitwig.obf.eiA;  // the buttons' styles
import bitwig.obf.eix;  // a button's style
import bitwig.obf.ekI;  // the look of one of its states
import bitwig.obf.ekS;  // a theme colour
import bitwig.obf.ekg;  // the theme
import bitwig.obf.eld;  // a font of the theme
import bitwig.obf.emc;  // a button's style
import bitwig.obf.gJn;  // a width rule: may get narrower than its text
import bitwig.obf.lsH;  // an observable value
import bitwig.obf.drf;  // Bitwig's UI
import com.bitwig.base.geom.JDx; // an alignment
import com.bitwig.base.platform.Platform; // opens folders with the system's file manager
import com.bitwig.flt.document.core.iface.OCz; // where a file was on some computer
import com.bitwig.flt.document.core.iface.rMD; // a file the project uses
import com.bitwig.flt.packaging.core.Hvv; // a file of a package
import com.bitwig.ramona.core.EO;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Where a file is, above the waveform preview, as Bitwig shows it in the browser: a title and the
 * folders, which open with a click. For a missing file its name and last known path, with the folders
 * that are gone dimmed. UI thread only.
 */
final class LastPath {
    /** One folder of a path. {@code folder} null: nothing to open. */
    private record Part(String name, File folder, boolean gone) { }

    /** What's shown: {@code title} is LAST LOCATION or PACKAGE. A new object each time, so the widget is built again. */
    private record Shown(String name, String icon, String title, List<Part> parts, String tooltip) {
        @Override public boolean equals(Object o) { return this == o; }
        @Override public int hashCode() { return System.identityHashCode(this); }
    }

    private static cMk expected;
    private static final List<LastPath> ALL = new ArrayList<>();

    private final WeakReference<cMk> list;
    private final lsH shown = new lsH(null);
    private rMD file;
    private final NVD changed = o -> drf.EO().asyncExec(this::update);

    private LastPath(cMk list) {
        this.list = new WeakReference<>(list);
    }

    /** The list whose preview is built next (null: none). */
    static void expect(cMk list) {
        expected = list;
    }

    static void addTo(dXL column) {
        cMk list = expected;
        expected = null;
        if (list == null) return; // another preview, such as the browser's
        ALL.removeIf(p -> p.list.get() == null || p.list.get().L_());
        LastPath path = new LastPath(list);
        dYb place = dYb.IKw();
        place.beI((bitwig.obf.dLt) o -> path.build((Shown) o));
        doI.beI((EO) place.TaR(), path.shown);
        column.IvP(place);
        ALL.add(path);
    }

    static void selected(cMk list) {
        FindFiles.remember(list);
        for (LastPath p : ALL) if (p.list.get() == list) p.select(list.sSO());
    }

    private void select(rMD now) {
        if (now == file) return;
        rMD before = file;
        file = now;
        if (before != null && !before.L_()) { // not when it was removed from the project
            before.unz(changed);
            before.Gef(changed);
        }
        if (file != null) {
            file.BBg(changed); // its state
            file.beI(changed); // its name
        }
        update();
    }

    private void update() {
        try {
            cMk of = list.get();
            boolean missing = file != null && of != null && !of.L_() && file.PJ3() == MkI.beI;
            boolean was = shown.getValue() != null;
            shown.setValue(missing ? describe(file) : null);
            if (was && !missing && file != null && of != null && !of.L_() && file == of.sSO()) {
                of.iMb.beI(file.beI()); // found again: Bitwig's preview only follows the selection
            }
        } catch (Throwable t) {
            MissingFiles.fail("showing the last path failed", t);
        }
    }

    // ---- what is known

    private static Shown describe(rMD f) {
        String icon = null;
        try {
            if (f.Anf() != null) icon = Fx.Gef(f.Anf());
        } catch (RuntimeException ignored) {
            // shown without an icon
        }
        String path = path(f);
        Hvv packaged = f.MgQ();
        if (path.isEmpty() && packaged != null) {
            List<Part> parts = List.of(new Part(packaged.beI().beI(), null, false), new Part(packaged.beI().Gef(), null, false));
            return new Shown(f.sCA(), icon, "PACKAGE", parts, packaged.toString());
        }
        if (path.isEmpty()) return new Shown(f.sCA(), icon, "LAST LOCATION", List.of(new Part("Not known", null, true)), null);
        return new Shown(f.sCA(), icon, "LAST LOCATION", parts(new File(path.replace('\\', '/')).getParentFile()), path);
    }

    /** The folders down to this one, from the home folder or the disk on, as Bitwig's browser shows them. */
    private static List<Part> parts(File folder) {
        String home = System.getProperty("user.home", "");
        List<Part> out = new ArrayList<>();
        for (File at = folder; at != null; at = at.getParentFile()) {
            String name = at.getName();
            if (name.isEmpty()) name = at.getPath().replace("\\", "").replace("/", ""); // a disk on Windows, such as C:
            if (name.isEmpty()) break;
            boolean there = at.isAbsolute() && at.isDirectory();
            out.add(0, new Part(name, there ? at : null, !there));
            if (at.getPath().equals(home) || "/Volumes".equals(at.getParent())) break;
        }
        return out;
    }

    /** The path Bitwig looked at last, else one the project remembers, also from another computer. "" when there's none. */
    static String path(rMD f) {
        if (f.ZRB() != null && !f.ZRB().isEmpty()) return f.ZRB();
        if (f.ymo() != null && !f.ymo().MgQ().isEmpty()) return f.ymo().MgQ();
        for (Object o : f.scr().beI()) if (o instanceof OCz place && !place.MgQ().isEmpty()) return place.MgQ();
        return "";
    }

    // ---- how it looks: as Bitwig's cFJ builds a present file's header and location

    private dwF build(Shown s) {
        if (s == null) return null;
        ekg theme = com.bitwig.flt.app.Hvv.mEL().oiY();

        dXL head = dXL.fpX();
        head.unz(0.5f);
        head.ymo(0.5f);
        head.byf(3);
        if (s.icon != null) {
            dsq icon = dsq.beI(s.icon);
            icon.beI((ekS) bitwig.obf.egG.Gef);
            head.IvP(icon);
        }
        head.sCA(6L);
        dwy name = dwy.LYs(s.name);
        name.a_(gJn.beI());
        name.Gef(dvU.MgQ);
        name.beI((eld) theme.jao().scr());
        head.IvP(name);
        head.sCA(20L);

        dXL all = dXL.Gef(2, new dwF[] { head, title(s.title), tile(s.parts, null) });
        if (s.tooltip != null) all.zzi(s.tooltip);
        return all;
    }

    /** For a file that's there: what replaces the plain path Bitwig shows without a title. It follows the preview. */
    static dwF location(Km shown) {
        dYb place = dYb.IKw();
        place.beI((bitwig.obf.dLt) o -> {
            String folder = (String) o;
            if (folder == null || folder.isEmpty()) return null;
            List<Part> parts = parts(new File(folder));
            if (parts.isEmpty()) return null;
            dXL all = dXL.Gef(2, new dwF[] { title("LOCATION"), tile(parts, shown) });
            all.zzi(folder);
            return all;
        });
        doI.beI((EO) place.TaR(), shown.fmw());
        return place;
    }

    private static dwF title(String text) {
        dvR title = dvR.Heb(text);
        title.beI((eld) com.bitwig.flt.app.Hvv.mEL().oiY().jao().mEL());
        return doV.beI(title, 4, 4, 12, 0);
    }

    /** {@code shown}: the file that's in the last folder, null when it's missing. */
    private static dwF tile(List<Part> parts, Km shown) {
        ekg theme = com.bitwig.flt.app.Hvv.mEL().oiY();
        ekS quiet = (ekS) theme.Q1().dYz();
        eix link = link(theme);
        dYq path = dYq.LXi();
        path.sCA(0);
        path.Anf(0);
        path.dNa(true);
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            boolean last = i == parts.size() - 1;
            dwF box;
            if (part.folder != null) {
                box = button(part, last ? shown : null, link);
                if (i == 0) box.Bqk(0.0f);
            } else {
                dvR text = dvR.Heb(part.name);
                if (part.gone) text.sCA(quiet);
                box = doV.beI(text, i == 0 ? 0 : 4, 4, 1, 1);
            }
            box.beI(JDx.Bqk);
            path.IvP(box);
            if (!last) {
                dvR slash = dvR.Heb("/");
                slash.beI(JDx.Bqk);
                slash.sCA(quiet);
                path.IvP(slash);
            }
        }
        doV tile = doV.beI(path, 4, 0, 3, 3);
        tile.beI(theme.pUD().qJX());
        tile.cCV(true);
        return tile;
    }

    /** Plain text, grey as the folders in Bitwig's browser, and white under the mouse. */
    private static eix link(ekg theme) {
        eix style = eiA.beI(theme, "Folder link", 1.0);
        style.PJ3().beI((ekS) theme.Q1().ie());
        style.Gef((ekI) style.PJ3().Bqk());
        style.BCC().beI((ekS) theme.Q1().fBD());
        style.LYs().beI((ekS) theme.Q1().fBD());
        return style;
    }

    /** A folder that opens with a click. The last one opens with the file selected. */
    private static dwF button(Part part, Km shown, eix link) {
        dBz button = dBz.wLf(part.name);
        button.beI((emc) link);
        button.a_(new SYP(0L, 180L)); // Bitwig's own limits for a folder in the browser
        button.Gef(Xyf.beI);
        button.zzi(shown == null ? "Open " + part.folder.getPath() : "Show the file in " + part.folder.getPath());
        button.sCA(() -> open(button, part.folder, shown));
        return button;
    }

    private static void open(dwF at, File folder, Km shown) {
        try {
            File file = shown == null || shown.Bqk() == null || shown.Bqk().mEL() == null ? null : shown.Bqk().mEL().beI();
            if (file != null && file.isFile()) {
                drf.EO().Gef(at, file); // Bitwig's Show in Finder / Explorer
                return;
            }
        } catch (RuntimeException | LinkageError failure) {
            MissingFiles.fail("showing the file failed", failure);
        }
        if (!folder.isDirectory()) {
            MissingFiles.toast(folder.getName() + " isn't there any more");
            return;
        }
        Thread thread = new Thread(() -> {
            try {
                Platform.beI(folder.getPath());
            } catch (Throwable t) {
                MissingFiles.fail("opening a folder failed", t);
                drf.EO().asyncExec(() -> MissingFiles.toast("Couldn't open " + folder.getName()));
            }
        }, MissingFiles.ID + "-open");
        thread.setDaemon(true);
        thread.start();
    }
}
