package io.github.badwor7h.missingfiles;

import bitwig.obf.Km;   // what the preview shows
import bitwig.obf.cFJ;  // builds the preview's details
import bitwig.obf.dAc;  // a widget
import bitwig.obf.dYb;  // a place whose widget follows a value
import bitwig.obf.EnZ;  // a background task
import bitwig.obf.Kpw;  // a file type
import bitwig.obf.cEA;  // the preview: a file's name, location, details and waveform
import bitwig.obf.cLX;  // a file's row in the file list
import bitwig.obf.cMc;  // Bitwig's own search for missing files
import bitwig.obf.cMk;  // the Project panel's file list
import bitwig.obf.cLW;  // points a project's file at another file on disk
import bitwig.obf.dBz;  // a button
import bitwig.obf.dMt;  // a context menu
import bitwig.obf.dXL;  // a row or column of widgets
import bitwig.obf.dwF;  // a widget
import bitwig.obf.eoq;  // a row of the file list
import bitwig.obf.uXa;  // a rectangle
import bitwig.obf.Dp;   // what the preview shows
import bitwig.obf.Jy;   // a browser
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.iface.bMt; // a project
import com.bitwig.flt.document.core.iface.rMD; // a file the project uses
import com.bitwig.flt.widget.core.timeline.btF; // an arranger lane
import com.bitwig.graphics.ijY; // a drawing surface
import com.bitwig.windowing_system.Jpp; // a file dialog

import java.io.File;
import java.util.List;

/**
 * Project: Missing Files Enhancements. Every place the mod hooks into Bitwig is here:
 * the clips that use a file ({@link ShowClips}), a missing file's last path ({@link LastPath}),
 * and finding or replacing files ({@link FindFiles}).
 */
public final class MissingFiles {
    static final String ID = "missing-files-enhancements";
    static final String VERSION = "0.3.2";
    static final Bml.Mod MOD = Bml.mod(ID);

    private MissingFiles() { }

    // ---------------------------------------------------------------- the clips that use a file

    /** The file list builds the menu for the row under the mouse here. */
    @Hook(target = cMk.class, method = "beI(LdMt;Leoq;Ljava/util/List;Leqw;)V", at = At.BEFORE_RETURN, id = "file-menu")
    public static void fileMenu(@This cMk list, @Arg(0) dMt menu, @Arg(1) eoq row, @Arg(2) List<?> rows) {
        try {
            ShowClips.addTo(menu, list, row, rows);
        } catch (Throwable t) {
            fail("adding to the file list's menu failed", t);
        }
    }

    private static btF painting;

    /** An arranger lane starts drawing its clips. */
    @Hook(target = btF.class, method = "sCA(Lcom/bitwig/graphics/ijY;DDLcom/bitwig/base/geom/uXa;)V", at = At.ENTRY, id = "lane-drawing")
    public static void laneDrawing(@This btF lane) {
        painting = lane;
    }

    /** The end of it: the found clips flash on top. */
    @Hook(target = btF.class, method = "sCA(Lcom/bitwig/graphics/ijY;DDLcom/bitwig/base/geom/uXa;)V", at = At.REPLACE_CALL,
          callOwner = ijY.class, call = "GwM()V", occurrence = 4, id = "lane-drawn")
    public static void laneDrawn(ijY g) {
        g.GwM();
        btF lane = painting;
        painting = null;
        try {
            if (lane != null) Flash.draw(lane, g);
        } catch (Throwable t) {
            Flash.stop();
            fail("flashing the clips failed", t);
        }
    }

    // ---------------------------------------------------------------- a missing file's last path

    private static cMk building;

    /** The file list is being built. */
    @Hook(target = cMk.class, method = "Gef(Lcom/bitwig/flt/document/core/iface/bMt;)V", at = At.ENTRY, id = "list-built")
    public static void listBuilt(@This cMk list) {
        building = list;
    }

    /** Its preview is being built. */
    @Hook(target = cMk.class, method = "Gef(Lcom/bitwig/flt/document/core/iface/bMt;)V", at = At.REPLACE_CALL, callOwner = cEA.class,
          call = "beI(LDp;Lcom/bitwig/flt/document/core/iface/bMt;LJy;ZZZ)LcEA;", occurrence = 1, id = "list-preview")
    public static cEA listPreview(Dp shown, bMt project, Jy browser, boolean a, boolean b, boolean c) {
        LastPath.expect(building);
        building = null;
        try {
            return cEA.beI(shown, project, browser, a, b, c);
        } finally {
            LastPath.expect(null);
        }
    }

    /** The preview's first part, where a file's name and location are: ours goes above it and shows for missing files. */
    @Hook(target = cEA.class, method = "Gef(LDp;Lcom/bitwig/flt/document/core/iface/bMt;LJy;ZZZ)V", at = At.REPLACE_CALL,
          callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 1, id = "preview-first")
    public static void previewFirst(dXL column, dwF first) {
        try {
            LastPath.addTo(column);
        } catch (Throwable t) {
            fail("adding the last path failed", t);
        }
        column.IvP(first);
    }

    private static Km located;

    /** The preview's location is being built. Without a browser it's the Project panel's. */
    @Hook(target = cFJ.class, method = "beI(LJy;LKm;)LdwF;", at = At.ENTRY, id = "location")
    public static void location(@Arg(0) Jy browser, @Arg(1) Km shown) {
        located = browser == null ? shown : null;
    }

    /** Bitwig puts the plain path here for a file that isn't from the browser: ours has a title and folders to click. */
    @Hook(target = cFJ.class, method = "beI(LJy;LKm;)LdwF;", at = At.REPLACE_CALL, callOwner = dYb.class, call = "Gef(LdAc;)V", occurrence = 1, id = "location-plain")
    public static void locationPlain(dYb place, dAc plain) {
        Km shown = located;
        located = null;
        dAc ours = null;
        try {
            if (shown != null) ours = LastPath.location(shown);
        } catch (Throwable t) {
            fail("showing the location failed", t);
        }
        place.Gef(ours != null ? ours : plain);
    }

    /** Another file is selected in the list. */
    @Hook(target = cMk.class, method = "Gef(Lcom/bitwig/flt/document/core/iface/rMD;)V", at = At.ENTRY, id = "file-selected")
    public static void fileSelected(@This cMk list) {
        try {
            LastPath.selected(list);
        } catch (Throwable t) {
            fail("showing the last path failed", t);
        }
    }

    // ---------------------------------------------------------------- finding and replacing files

    /** The first button under the list, by its icon: Find All. The menu of what's left opens at it. */
    @Hook(target = cMk.class, method = "Gef(Lcom/bitwig/flt/document/core/iface/bMt;)V", at = At.REPLACE_CALL, callOwner = dBz.class,
          call = "byf(Ljava/lang/String;)V", occurrence = 1, id = "find-all-button")
    public static void findAllButton(dBz button, String icon) {
        button.byf(icon);
        FindFiles.button(building, button);
    }

    private static cMk finding;

    /** Find All was clicked. */
    @Hook(target = cMk.class, method = "fBD()V", at = At.ENTRY, id = "find-all")
    public static void findAll(@This cMk list) {
        finding = list;
    }

    /** Bitwig would ask for a folder now: first look where no folder is needed. */
    @Hook(target = cMk.class, method = "fBD()V", at = At.REPLACE_CALL, callOwner = Jpp.class, call = "wGt()V", occurrence = 1, id = "find-all-dialog")
    public static void findAllDialog(Jpp dialog) {
        cMk list = finding;
        finding = null;
        try {
            if (list != null) {
                FindFiles.everywhere(list, dialog);
                return;
            }
        } catch (Throwable t) {
            fail("searching without a folder failed", t);
        }
        dialog.wGt();
    }

    /** A folder was chosen for Find All. */
    @Hook(target = cMk.class, method = "beI(Ljava/io/File;)V", at = At.REPLACE_CALL, callOwner = cMc.class, call = "scr()V", occurrence = 1, id = "find-all-folder")
    public static void findAllInFolder(cMc search) {
        searchInstead(search);
    }

    /** A folder was chosen for one missing file. */
    @Hook(target = cLX.class, method = "beI(Lcom/bitwig/windowing_system/Jpp;)V", at = At.REPLACE_CALL, callOwner = cMc.class, call = "scr()V", occurrence = 1, id = "find-one-folder")
    public static void findOneInFolder(cMc search) {
        searchInstead(search);
    }

    private static void searchInstead(cMc search) {
        try {
            FindFiles.inFolder(search.sCA, search.Bqk);
        } catch (Throwable t) {
            fail("searching the folder failed, so Bitwig searches it", t);
            ((EnZ) search).scr();
        }
    }

    /** The dialog that replaces a file takes one file type: for audio, it takes all of them. */
    @Hook(target = cLX.class, method = "fpX()V", at = At.REPLACE_CALL, callOwner = Jpp.class, call = "beI(LKpw;)V", occurrence = 1, id = "replace-types")
    public static void replaceTypes(Jpp dialog, Kpw type) {
        dialog.beI(type);
        try {
            FindFiles.allowOtherFormats(dialog, type);
        } catch (Throwable t) {
            fail("allowing other formats failed", t);
        }
    }

    /** A file was chosen in that dialog. */
    @Hook(target = cLX.class, method = "beI(Lcom/bitwig/windowing_system/Jpp;)V", at = At.REPLACE_CALL, callOwner = cLW.class,
          call = "beI(Lcom/bitwig/flt/document/core/iface/rMD;Ljava/io/File;)V", occurrence = 1, id = "replace-chosen")
    public static void replaceChosen(rMD file, File with) {
        Runnable check = null;
        try {
            check = FindFiles.beforeReplacing(file, with);
        } catch (Throwable t) {
            fail("comparing the files failed", t);
        }
        FindFiles.link(file, with);
        if (check != null) check.run();
    }

    // ---------------------------------------------------------------- messages

    static void toast(String text) {
        try {
            bml.notifications.Notifications.toast(text);
        } catch (RuntimeException | LinkageError failure) {
            fail("showing a message failed", failure);
        }
    }

    private static boolean failureLogged;

    static void fail(String what, Throwable failure) {
        if (failureLogged) return;
        failureLogged = true;
        MOD.log(what, failure);
    }

}
