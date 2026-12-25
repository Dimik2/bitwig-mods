package io.github.badwor7h.exportsections;

import bitwig.obf.cKJ; // the Export Audio dialog
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.dwF; // a widget
import bitwig.obf.T2r;
import bitwig.obf.XuP;
import bitwig.obf.cEF;
import bitwig.obf.rll; // the render settings the task runs with
import bitwig.obf.vT;
import bitwig.obf.yvd;
import bitwig.obf.zN;
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.iface.bMt; // a project, as the dialog sees it
import com.bitwig.flt.document.core.master.CmH; // the project document
import com.bitwig.flt.document.core.master.Gcs; // the render settings' output part

import java.util.List;

/**
 * Export: Cue Sections. Hooks:
 * 1. dialog build (entry): read the project's cue sections for this dialog;
 * 2. dialog build, Loop Region added to the Time Range buttons: add the Cue Sections toggle after it;
 * 3. dialog build, From / To block added: note it (dimmed while the sections are on);
 * 4. dialog build, the button row added to the black Time Range column: add the section list under it;
 * 4b. Arrangement / Loop Region: their actions also turn Cue Sections off;
 * 5. document export (entry): note what is exported (tracks, files, range);
 * 6. document export, its first check: with Cue Sections on, run one pass per ticked section instead.
 */
public final class ExportSections {
    static final Bml.Mod MOD = Bml.mod("export-cue-sections");
    static final String VERSION = "0.11.5";

    private static final ThreadLocal<Request> REQUEST = new ThreadLocal<>();

    /** The panel of the dialog that was opened last: the export reads its ticks and lengths. */
    static volatile SectionPanel panel;

    private ExportSections() {
    }

    /**
     * Lets Export: Presets read and restore the Cue Sections state of the open Export window.
     * Mods load in separate class loaders, so the bridge is plain JDK types in the system properties.
     */
    static final String STATE_GET = "io.github.badwor7h.export-cue-sections.state.get";
    static final String STATE_SET = "io.github.badwor7h.export-cue-sections.state.set";
    /** Tells Export: Filename Patterns that [Cue] / [Cue #] placeholders are filled (0.11.0+). */
    static final String CUE_TOKENS = "io.github.badwor7h.export-cue-sections.cue-tokens";

    static {
        try {
            java.util.Properties p = System.getProperties();
            // Filename Patterns writes "[Cue Name]" / "[Cue #]" only when it finds them listed here (0.11.5)
            p.put(CUE_TOKENS, Sections.CUE_TOKEN + "," + Sections.CUE_NO_TOKEN + "," + Sections.CUE_TAG + "," + Sections.CUE_NO_TAG);
            p.put(STATE_GET, (java.util.function.Supplier<java.util.Map<String, String>>) () -> {
                SectionPanel sp = panel;
                return sp == null ? null : sp.state();
            });
            p.put(STATE_SET, (java.util.function.Consumer<java.util.Map<String, String>>) m -> {
                SectionPanel sp = panel;
                if (sp != null) sp.apply(m);
            });
        } catch (Throwable t) {
            MOD.log("could not register the state bridge", t);
        }
    }

    static void log(String s) {
        MOD.log(s);
    }

    static void log(String s, Throwable t) {
        MOD.log(s, t);
    }

    /** The panel of the dialog being built, from its first line to the end of the Time Range box. */
    private static final ThreadLocal<SectionPanel> BUILDING = new ThreadLocal<>();

    private static final String BUILD = "Gef(Lcom/bitwig/flt/document/core/iface/bMt;)V";

    @Hook(id = "dialog-start", target = cKJ.class, method = BUILD, at = At.ENTRY)
    public static void dialogStart(@This cKJ dialog, @Arg(0) bMt project) {
        try {
            SectionPanel p = new SectionPanel(project instanceof CmH doc ? doc : null);
            BUILDING.set(p);
        } catch (Throwable t) {
            log("could not read the cue sections", t);
            BUILDING.remove();
        }
    }

    @Hook(id = "cue-sections-button", target = cKJ.class, method = BUILD,
          at = At.REPLACE_CALL, callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 5)
    public static void addButton(dXL buttonRow, dwF loopRegion) {
        buttonRow.IvP(loopRegion); // Bitwig's own
        SectionPanel p = BUILDING.get();
        if (p == null) return;
        try {
            p.addButton(buttonRow);
        } catch (Throwable t) {
            log("could not add the Cue Sections button", t);
        }
    }

    @Hook(id = "from-to-block", target = cKJ.class, method = BUILD,
          at = At.REPLACE_CALL, callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 6)
    public static void noteFromTo(dXL column, dwF fromTo) {
        column.IvP(fromTo); // Bitwig's own
        SectionPanel p = BUILDING.get();
        if (p != null) p.fromTo(fromTo);
    }

    /** The call that adds the button row to the black column: the section list goes under it, in the same box. */
    @Hook(id = "section-list", target = cKJ.class, method = BUILD,
          at = At.REPLACE_CALL, callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 7)
    public static void addList(dXL column, dwF buttons) {
        SectionPanel p = BUILDING.get();
        BUILDING.remove();
        if (p == null) {
            column.IvP(buttons);
            return;
        }
        try {
            p.addList(column, buttons);
            panel = p;
        } catch (Throwable t) {
            log("could not add the section list", t);
            try {
                if (!column.jm_().contains(buttons)) column.IvP(buttons);
            } catch (Throwable ignored) { }
        }
    }

    /** Arrangement and Loop Region: Bitwig's action, and Cue Sections off (they set From / To). */
    @Hook(id = "arrangement-button", target = cKJ.class, method = BUILD,
          at = At.REPLACE_CALL, callOwner = bitwig.obf.dBz.class, call = "sCA(Ljava/lang/Runnable;)V", occurrence = 1)
    public static void arrangementButton(bitwig.obf.dBz button, Runnable action) {
        button.sCA(rangeButton(action));
    }

    @Hook(id = "loop-region-button", target = cKJ.class, method = BUILD,
          at = At.REPLACE_CALL, callOwner = bitwig.obf.dBz.class, call = "sCA(Ljava/lang/Runnable;)V", occurrence = 2)
    public static void loopRegionButton(bitwig.obf.dBz button, Runnable action) {
        button.sCA(rangeButton(action));
    }

    private static Runnable rangeButton(Runnable action) {
        return () -> {
            try {
                SectionPanel p = panel;
                if (p != null) p.useBitwigRange();
            } catch (Throwable t) {
                log("could not turn Cue Sections off", t);
            }
            if (action != null) action.run(); // Bitwig's own: set From / To
        };
    }

    private static final String EXPORT =
        "Gef(Ljava/util/List;[Ljava/lang/String;ZZLzN;ZLXuP;ZLcEF;ZLT2r;DDLvT;Lyvd;ZZI)V";

    /**
     * Document export (entry): note everything the export was asked for. The settings arguments are
     * needed to build the render settings for the section passes ourselves (see exportGate).
     */
    @Hook(id = "note-export-request", target = CmH.class, method = EXPORT, at = At.ENTRY)
    public static void noteRequest(@This CmH document, @Arg(0) List tracks, @Arg(1) String[] paths,
                                   @Arg(2) boolean wave, @Arg(3) boolean a3, @Arg(4) zN a4, @Arg(5) boolean a5,
                                   @Arg(6) XuP a6, @Arg(7) boolean a7, @Arg(8) cEF a8, @Arg(9) boolean a9,
                                   @Arg(10) T2r a10, @Arg(11) double from, @Arg(12) double to, @Arg(13) vT a13,
                                   @Arg(14) yvd a14, @Arg(15) boolean a15, @Arg(16) boolean a16, @Arg(17) int a17) {
        try {
            REQUEST.set(new Request(document, tracks, paths, wave, from, to,
                new Options(a3, a4, a5, a6, a7, a8, a9, a10, a13, a14, a15, a16, a17)));
        } catch (Throwable t) {
            REQUEST.remove();
        }
    }

    /**
     * Document export, its first check ("can the project export now?"). With Cue Sections on, the
     * section passes start here and the check answers no, so Bitwig's single export doesn't run.
     * <p>
     * Before 0.11.2 the mod replaced the call that starts Bitwig's export task. Another mod that
     * replaces that same call (Export: Stems with Bus Effects) then stopped Bitwig from launching:
     * Patchbay can't chain two replacements of a void call. This check is a call no other known mod
     * replaces, and with Cue Sections off it answers exactly as Bitwig would.
     */
    @Hook(id = "export-gate", target = CmH.class, method = EXPORT,
          at = At.REPLACE_CALL, callOwner = CmH.class, call = "U3g()Z", occurrence = 1)
    public static boolean exportGate(CmH document) {
        boolean bitwigSays = document.U3g(); // Bitwig's own check
        Request request = REQUEST.get();
        REQUEST.remove();
        SectionPanel p = panel;
        if (!bitwigSays || p == null || !p.enabled() || request == null || request.document() != document) {
            return bitwigSays; // Bitwig's own export (or none)
        }
        SectionQueue queue;
        rll settings;
        try {
            log("export " + VERSION + ": tracks=" + (request.tracks() == null ? -1 : request.tracks().size())
                + " paths=" + java.util.Arrays.toString(request.paths()) + " wave=" + request.wave()
                + " from=" + request.from() + " to=" + request.to());
            settings = settings(request);
            queue = SectionQueue.plan(request, p);
        } catch (Throwable t) {
            log("could not plan the section export; exporting as Bitwig does", t);
            return true;
        }
        if (queue != null) queue.start(settings); // null: refused with a message (nothing ticked)
        return false; // Bitwig's single export doesn't run
    }

    /** The render settings, built as Bitwig's document export builds them before it starts its task. */
    private static rll settings(Request r) {
        Options o = r.options();
        rll s = rll.Bqk();
        Gcs g = s.kwH();
        g.beI(o.a15());
        g.beI(o.a14());
        g.unz(o.a15());
        g.JTf(r.wave());
        g.beI(o.a17());
        g.gNZ(o.a3());
        g.beI(o.a4());
        g.SQL(o.a5());
        g.beI(o.a6());
        g.dvk(o.a7());
        g.beI(o.a8());
        g.scr(o.a9());
        g.beI(o.a10());
        s.Gef(o.a13());
        s.sCA(o.a16());
        return s;
    }

    /** The export's other settings, in the order of Bitwig's document export arguments 3 to 17. */
    record Options(boolean a3, zN a4, boolean a5, XuP a6, boolean a7, cEF a8, boolean a9, T2r a10,
                   vT a13, yvd a14, boolean a15, boolean a16, int a17) {
    }

    record Request(CmH document, List tracks, String[] paths, boolean wave, double from, double to,
                   Options options) {
    }
}
