package io.github.badwor7h.missingfiles;

import bitwig.obf.MkI;  // a file's state
import bitwig.obf.NVD;  // a listener
import bitwig.obf.cMk;  // the Project panel's file list
import bitwig.obf.Fx;   // file types' icons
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
import bitwig.obf.ekS;  // a theme colour
import bitwig.obf.ekg;  // the theme
import bitwig.obf.eld;  // a font of the theme
import bitwig.obf.gJn;  // a width rule: may get narrower than its text
import bitwig.obf.lsH;  // an observable value
import bitwig.obf.drf;  // Bitwig's UI
import com.bitwig.base.geom.JDx; // an alignment
import com.bitwig.flt.document.core.iface.OCz; // where a file was on some computer
import com.bitwig.flt.document.core.iface.rMD; // a file the project uses
import com.bitwig.flt.packaging.core.Hvv; // a file of a package
import com.bitwig.ramona.core.EO;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A missing file's name and last known path above the waveform preview, laid out as Bitwig shows a
 * present file's name and location there. Folders that are gone are dimmed. UI thread only.
 */
final class LastPath {
    /** What's shown: {@code title} is LAST LOCATION or PACKAGE. A new object each time, so the widget is built again. */
    private record Shown(String name, String icon, String title, List<String> parts, int exist, String tooltip) {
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
            return new Shown(f.sCA(), icon, "PACKAGE", List.of(packaged.beI().beI(), packaged.beI().Gef()), 2, packaged.toString());
        }
        if (path.isEmpty()) return new Shown(f.sCA(), icon, "LAST LOCATION", List.of("Not known"), 0, null);
        String folder = path.replace('\\', '/');
        folder = folder.substring(0, Math.max(0, folder.lastIndexOf('/')));
        List<String> parts = new ArrayList<>(Arrays.asList(folder.split("/")));
        parts.removeIf(String::isEmpty);
        int exist = 0;
        File at = new File("/");
        for (String part : parts) {
            at = new File(at, part);
            if (!at.isDirectory()) break;
            exist++;
        }
        // the same start as Bitwig's: the home folder or the disk, not everything above it
        int skip = 0;
        String home = System.getProperty("user.home", "");
        if (!home.isEmpty() && (folder + "/").startsWith(home + "/")) skip = home.split("/").length - 2;
        else if (folder.startsWith("/Volumes/")) skip = 1;
        skip = Math.max(0, Math.min(skip, parts.size() - 1));
        return new Shown(f.sCA(), icon, "LAST LOCATION", List.copyOf(parts.subList(skip, parts.size())), Math.max(0, exist - skip), path);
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
        ekS quiet = (ekS) theme.Q1().ie();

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

        dYq path = dYq.LXi();
        path.sCA(0);
        path.Anf(0);
        path.dNa(true);
        for (int i = 0; i < s.parts.size(); i++) {
            dvR part = dvR.Heb(s.parts.get(i));
            if (i >= s.exist) part.sCA(quiet);
            doV box = doV.beI(part, i == 0 ? 0 : 4, 4, 1, 1);
            box.beI(JDx.Bqk);
            path.IvP(box);
            if (i < s.parts.size() - 1) {
                dvR slash = dvR.Heb("/");
                slash.beI(JDx.Bqk);
                slash.sCA(quiet);
                path.IvP(slash);
            }
        }
        doV tile = doV.beI(path, 4, 0, 3, 3);
        tile.beI(theme.pUD().qJX());
        tile.cCV(true);

        dvR title = dvR.Heb(s.title);
        title.beI((eld) theme.jao().mEL());
        dXL all = dXL.Gef(2, new dwF[] { head, doV.beI(title, 4, 4, 12, 0), tile });
        if (s.tooltip != null) all.zzi(s.tooltip);
        return all;
    }
}
