package io.github.badwor7h.exportstemfx;

import bitwig.obf.Arq; // an export task (base class)
import bitwig.obf.cKJ; // the Export Audio dialog
import bitwig.obf.enO; // a tree table column
import bitwig.obf.eow; // a tree table (the dialog's track list)
import bitwig.obf.lKW; // the Export Audio task
import bitwig.obf.rll; // the render settings an export task runs with
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.iface.bMt; // a project, as the dialog sees it
import com.bitwig.flt.document.core.master.CmH; // the project document

/**
 * Project: Export Stems with Bus FX. Hooks:
 * 1. Export dialog build (entry): note the project the dialog is for;
 * 2. the dialog's track list, its Name column being added: give every row the Group / Return / Master FX icons;
 * 3. an export task starting: note what it renders (Bitwig's own single pass, or each Cue Sections pass);
 * 4. an export task ending: once the whole export is done, render the FX versions of the same passes;
 * 5. an export task cancelled: no FX versions for that export.
 * The mod never replaces the call that starts Bitwig's export, so it runs beside Export Cue Sections
 * (and any other export mod) instead of competing with it.
 */
public final class ExportStemFx {
    /** The mod's handle, made on first use: the icon hook can run while Bitwig is still starting. */
    private static final class Handle {
        static final Bml.Mod MOD = Bml.mod("export-stem-fx");
    }

    static Bml.Mod mod() {
        return Handle.MOD;
    }
    static final String VERSION = "1.0.1";

    /** The project of the dialog being built. */
    private static final ThreadLocal<CmH> BUILDING = new ThreadLocal<>();

    static {
        try {
            System.getProperties().put(FxNames.PROPERTY, FxNames.TOKEN + "," + FxNames.TAG); // Filename Patterns knows we are installed, and that "[Stem Version]" is understood
            System.getProperties().put(FxNames.ACTIVE, (java.util.function.Supplier<String>) Toggles::firstOn); // [Stem Version] shows only while an icon is on, with its name in the example
            // Export Snapshots saves and puts back the icons, as it does Cue Sections' state
            System.getProperties().put("io.github.badwor7h.export-stem-fx.state.get", (java.util.function.Supplier<java.util.Map<String, String>>) Toggles::state);
            System.getProperties().put("io.github.badwor7h.export-stem-fx.state.set", (java.util.function.Consumer<java.util.Map<String, String>>) Toggles::apply);
        } catch (Throwable t) {
            log("could not announce the bridges", t);
        }
    }

    private ExportStemFx() {
    }

    static void log(String s) {
        try {
            mod().log(s);
        } catch (Throwable ignored) {
            // not ready yet
        }
    }


    static void log(String s, Throwable t) {
        try {
            mod().log(s, t);
        } catch (Throwable ignored) {
            // not ready yet
        }
    }

    @Hook(id = "dialog-start", target = cKJ.class, method = "Gef(Lcom/bitwig/flt/document/core/iface/bMt;)V", at = At.ENTRY)
    public static void dialogStart(@This cKJ dialog, @Arg(0) bMt project) {
        try {
            BUILDING.set(project instanceof CmH doc ? doc : null);
            log("export dialog " + VERSION + " for " + (project == null ? "null" : project.getClass().getName()));
        } catch (Throwable t) {
            BUILDING.remove();
        }
    }

    /** The track list's Name column, as the dialog adds it: our cells (name + FX icons) first. */
    @Hook(id = "track-list-column", target = cKJ.class,
          method = "beI(Lcom/bitwig/flt/document/core/iface/uVN;)Leow;",
          at = At.REPLACE_CALL, callOwner = eow.class, call = "MgQ(LenO;)V", occurrence = 1)
    public static void addColumn(eow table, enO column) {
        try {
            FxColumn.install(column, BUILDING.get());
        } catch (Throwable t) {
            log("could not add the FX icons to the track list", t);
        }
        table.MgQ(column); // Bitwig's own
    }

    /**
     * An export task is made (by Bitwig, Cue Sections, or us): a file name with Filename Patterns' [Stem Version]
     * placeholder gets it removed for the regular file; the FX versions put their name there later.
     */
    @Hook(id = "task-paths", target = lKW.class,
          method = "<init>(Lcom/bitwig/flt/document/core/master/CmH;Ljava/util/List;[Ljava/lang/String;ZDD)V",
          at = At.ENTRY)
    public static void taskPaths(@Arg(2) String[] paths) {
        try {
            if (paths == null) return;
            for (int i = 0; i < paths.length; i++) {
                if (FxNames.has(paths[i])) paths[i] = FxNames.regular(paths[i]);
            }
        } catch (Throwable t) {
            log("could not read the [Stem Version] tag in the file names", t);
        }
    }

    /** An export task starts (Bitwig's, a Cue Sections pass, or one of ours). */
    @Hook(id = "task-start", target = lKW.class, method = "beI(Lrll;)V", at = At.ENTRY)
    public static void taskStart(@This lKW task, @Arg(0) rll settings) {
        try {
            if (task instanceof FxPassTask) return;
            Chain.started(task, settings);
        } catch (Throwable t) {
            log("could not note an export pass", t);
        }
    }

    /** An export task ended. */
    @Hook(id = "task-end", target = lKW.class, method = "beI(ZLjava/lang/String;)V", at = At.ENTRY)
    public static void taskEnd(@This lKW task, @Arg(0) boolean success) {
        try {
            if (task instanceof FxPassTask) return;
            Chain.ended(task, success);
        } catch (Throwable t) {
            log("could not note the end of an export pass", t);
        }
    }

    /** An export task was cancelled by the user. */
    @Hook(id = "task-cancel", target = Arq.class, method = "iMb()V", at = At.ENTRY)
    public static void taskCancel(@This Arq task) {
        try {
            if (task instanceof lKW && !(task instanceof FxPassTask)) Chain.cancelled();
        } catch (Throwable t) {
            log("could not note a cancel", t);
        }
    }
}
