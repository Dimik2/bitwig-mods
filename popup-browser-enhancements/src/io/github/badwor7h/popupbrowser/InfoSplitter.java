package io.github.badwor7h.popupbrowser;

import bitwig.obf.dAc; // a widget, as containers take it
import bitwig.obf.dLf; // a mouse press; Gef() is its click count
import bitwig.obf.dLg; // a mouse release
import bitwig.obf.dLk; // a mouse drag step
import bitwig.obf.dVg; // a scroll view; jE_() = its contents
import bitwig.obf.dXg; // which part of a splitter its position sizes; Gef = the second part's size
import bitwig.obf.dXi; // Bitwig's splitter
import bitwig.obf.dXk; // the splitter's drag handler
import bitwig.obf.drf; // the application
import bitwig.obf.dtt; // a mouse handler
import bitwig.obf.dwF; // a widget
import bitwig.obf.eqw; // modifier keys
import bitwig.obf.eqx; // a mouse button

import java.lang.ref.WeakReference;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Bitwig's splitter between two panes. One pane has a height that's dragged and saved, the other gets the rest. Side by
 * side, the left pane's part of the width is saved, so it grows and shrinks with the window.
 */
final class InfoSplitter extends dXi {
    /** The setting for the info pane's height in the stack and split layouts, after the layout's beginning: each has its own. */
    private static final String WIDE_INFO = "wide_info_height";
    /** The same setting while a sound is selected: the preview player and the location's own lines need more. */
    private static final String SOUND_INFO = "sound_info_height";
    /** The heights at which those panes show everything: a device with two lines of description, the most any of Bitwig's needs, and a sound with one line of location; more lines are added. They can't be higher, and a bit lower snaps to them. */
    private static final int FITS = 206, SOUND_FITS = 221, SNAP = 26;
    /** The same when the pane is so wide that everything is side by side. */
    private static final String BROAD_INFO = "broad_info_height", BROAD_SOUND_INFO = "broad_sound_info_height";
    private static final int BROAD_FITS = 147, BROAD_SOUND_FITS = 186; // a sound's: with one line of location

    /** The settings for the left pane's part of the width, in ten-thousandths. */
    private static final String SPLIT_LEFT = "split_filters_share", SIDEBAR_LEFT = "sidebar_left_share";
    private static final double WHOLE = 10_000;

    /** The setting for the info pane's height in the sidebar layout. */
    private static final String INFO = "info_height";

    private static final String OF_STACK = "stack_", OF_SPLIT = "split_";

    /** The setting its size is saved in, after the layout's beginning. */
    private String pane;
    private String of = "";
    /** The sized pane's height until it's dragged, and what the other pane keeps at that height in a low window, in units. Side by side: its part of the width, and nothing. */
    private int start;
    private final int other;

    private boolean dragging;
    private double dragStart;
    private boolean reset;

    /** The splitter above the info pane of the pop-up browser built last. */
    private static volatile WeakReference<InfoSplitter> infoSplitter = new WeakReference<>(null);

    private static InfoSplitter remember(InfoSplitter splitter) {
        infoSplitter = new WeakReference<>(splitter);
        return splitter;
    }

    /** The info pane was collapsed or expanded. */
    static void layoutInfoAgain() {
        InfoSplitter splitter = infoSplitter.get();
        if (splitter != null) splitter.eAJ(); // lay out again
    }

    private boolean collapsed() {
        return isInfo() && PopupBrowser.infoCollapsed();
    }

    /** Sidebar: filters and info pane. The info pane is sized: down to its collections, with Live Preview, Cancel and OK. */
    static InfoSplitter columns(dwF filters, dwF info) {
        return remember(new InfoSplitter(filters, info, INFO, 348, 200));
    }

    private static InfoSplitter wideInfo(dwF above, dwF info, String of) {
        InfoSplitter splitter = new InfoSplitter(above, info, WIDE_INFO, FITS, 200); // or a sound's: set at each layout
        splitter.of = of;
        return splitter;
    }

    /** Whether it's the info pane at full width, whose starting height is also its largest. */
    private boolean wide() {
        return pane.equals(WIDE_INFO) || pane.equals(SOUND_INFO) || pane.equals(BROAD_INFO) || pane.equals(BROAD_SOUND_INFO);
    }

    /** Stack: results and info pane. The info pane is sized. */
    static InfoSplitter stackedInfo(dwF results, dwF info) {
        return remember(wideInfo(results, info, OF_STACK));
    }

    /** Stack: filters and everything below them. Bitwig then sets that the first part, the filters, is sized. */
    static InfoSplitter stackedFilters(dwF filters, dwF below) {
        return new InfoSplitter(filters, below, "stacked_filters_height", 193, 400);
    }

    /** Bitwig sets its dividers' thickness to 1 unit: the stack's and split layout's are as thick as the side browser's. */
    @Override
    public void beI(int thickness) {
        super.beI(pane != null && !pane.equals(INFO) && !pane.equals(SIDEBAR_LEFT) ? PopupBrowser.AREA_GAP : thickness);
    }

    /** Split: filters and results, side by side. Bitwig then sets that the first part, the filters, is sized. */
    static InfoSplitter splitFilters(dwF filters, dwF results) {
        return new InfoSplitter(filters, results, SPLIT_LEFT, 4205, 0);
    }

    /** Sidebar: the left column and the results. */
    static InfoSplitter sidebarLeft(dwF left, dwF results) {
        return new InfoSplitter(left, results, SIDEBAR_LEFT, 4604, 0);
    }

    /** Split: filters and results together, and the info pane below. */
    static InfoSplitter splitInfo(dwF panes, dwF info) {
        return remember(wideInfo(panes, info, OF_SPLIT));
    }

    /** The size that's divided, in units. */
    private double total() {
        return (sideBySide() ? rtK() : cBV()) / Lna(); // width or height in pixels; pixels per unit
    }

    private boolean sideBySide() {
        return pane.equals(SPLIT_LEFT) || pane.equals(SIDEBAR_LEFT);
    }

    /** The info pane's largest height: what its contents need, or in the sidebar layout half the window. */
    private double largest() {
        if (wide()) return start;
        if (pane.equals(INFO)) return (total() + PopupBrowser.searchHeight()) / 2; // with the title line above the filters
        return Double.MAX_VALUE;
    }

    /** Whether everything is side by side in it: then it has one height, because in a lower one something would always be cut. */
    private boolean oneHeight() {
        return pane.equals(BROAD_INFO) || pane.equals(BROAD_SOUND_INFO);
    }

    /** The position while it's dragged: not past the largest height. */
    @Override
    public void beI(double position) {
        super.beI(!dragging ? position : oneHeight() ? fitting(start) : Math.min(position, fitting(largest())));
    }

    // ---- no scrolling for a few pixels: the contents are measured, and a pane that's only a bit too low gets higher

    /** How much higher it gets by itself, in units: at its default height (which is meant to show everything) up to three lines, else one. */
    private static final int ROOM = 60;
    /** From this change of the width on, in units, the contents may need another height. */
    private static final int OTHER_WIDTH = 40;

    /** The height at which everything seen lately shows; 0: not known. It stays when the next device needs less, so the pane doesn't jump. */
    private double fits;
    private double fitsWidth;
    private String fitsPane = "";
    /** The height before it's made higher. */
    private double wanted;

    private boolean isInfo() {
        return pane.endsWith("info_height");
    }

    /** A height, or a bit more if everything shows then. */
    private double fitting(double height) {
        int room = wide() && height >= start ? ROOM : SNAP;
        return isInfo() && fitsNow() && fits > height && fits - height <= room ? fits : height;
    }

    /** Whether what was measured is for contents arranged as now. A window's layout passes through other widths, so nothing is forgotten here. */
    private boolean fitsNow() {
        return (pane + start).equals(fitsPane) && Math.abs(rtK() / Lna() - fitsWidth) < OTHER_WIDTH;
    }

    /** When the contents are measured after a layout, in milliseconds, and which of these are still to come. */
    private static final int[] WAITS = {0, 60, 200};
    private static final boolean[] MEASURING = new boolean[WAITS.length];

    /** Measures the contents once they're laid out: soon, and again a bit later. */
    static void measureLater() {
        for (int i = 0; i < WAITS.length; i++) {
            if (MEASURING[i]) continue;
            MEASURING[i] = true;
            int which = i;
            CompletableFuture.delayedExecutor(WAITS[i], TimeUnit.MILLISECONDS).execute(() -> drf.EO().asyncExec(() -> {
                MEASURING[which] = false;
                try {
                    InfoSplitter splitter = infoSplitter.get();
                    if (splitter != null) splitter.measure();
                } catch (Throwable t) {
                    PopupBrowser.log("could not measure the info pane", t);
                }
            }));
        }
    }

    private void measure() {
        if (dragging || !isInfo() || collapsed() || !(PopupBrowser.details() instanceof dVg view)) return;
        dwF contents = view.jE_();
        if (contents == null || view.cBV() <= 0 || contents.cBV() <= view.cBV()) return; // not laid out yet, or everything shows
        double hidden = (contents.cBV() - view.cBV()) / Lna(); // in units
        double height = Math.ceil(scr + hidden);
        if (fitsNow() && height <= fits) return;
        if (height - wanted > (wide() && wanted >= start ? ROOM : SNAP)) return; // much more: scrolling is right
        fits = height;
        fitsWidth = rtK() / Lna();
        fitsPane = pane + start;
        eAJ(); // lay out again
    }

    private InfoSplitter(dwF first, dwF second, String pane, int start, int other) {
        this.pane = pane;
        this.start = start;
        this.other = other;
        Anf(sideBySide()); // left and right parts, or top and bottom ones
        H_();        // Bitwig's initialisation
        beI((dAc) first);
        Gef((dAc) second);
        beI((int) 1);       // the line's thickness, as Bitwig's other lines in this window
        beI(dXg.Gef);       // the position is the second part's size
    }

    /** Lays out the two parts. */
    @Override
    public void iK_() {
        if (!dragging) {
            if (wide()) {
                PopupBrowser.infoWidth(rtK() / Lna()); // pixels; pixels per unit
                boolean sound = PopupBrowser.sound();
                if (PopupBrowser.broad()) {
                    pane = sound ? BROAD_SOUND_INFO : BROAD_INFO;
                    start = sound ? BROAD_SOUND_FITS + FolderNames.furtherHeight() : BROAD_FITS;
                } else {
                    pane = sound ? SOUND_INFO : WIDE_INFO;
                    start = sound ? SOUND_FITS + FolderNames.furtherHeight() : FITS;
                }
            }
            if (collapsed()) scr = PopupBrowser.COLLAPSED_INFO;
            else {
                int saved = PopupBrowser.setting(of + pane, 0); // 0: the default
                if (oneHeight() || wide() && saved >= start - SNAP && saved < start) saved = start;
                if (sideBySide()) scr = (saved > 0 ? saved : start) / WHOLE * total();
                else {
                    wanted = Math.min(largest(), saved > 0 ? saved : Math.min(start, Math.max(start / 2.0, total() - other)));
                    scr = fitting(wanted);
                }
            }
        }
        super.iK_();
        FolderNames.fitLater(); // the info pane may be wider or narrower
        if (isInfo() && !dragging) measureLater();
    }

    /** A drag starts. */
    @Override
    public void YfP() {
        dragging = true;
        if (collapsed()) PopupBrowser.saveInfoCollapsed(false); // dragging it opens it
        dragStart = VsA(); // the position
        super.YfP();
    }

    /** A drag ends. */
    @Override
    public void EVg() {
        super.EVg();
        if (dragging && !reset && VsA() != dragStart) {
            PopupBrowser.save(of + pane, (int) Math.max(1, Math.round(sideBySide() ? VsA() / total() * WHOLE : VsA())));
        }
        dragging = false;
        eAJ(); // lay out again: a pane that's a bit too low gets higher
    }

    /** The handler for the mouse at a point: Bitwig's, but our drag where it gives its splitter drag. */
    @Override
    public dtt Gef(eqx button, double x, double y, eqw modifiers, int clicks) {
        dtt handler = super.Gef(button, x, y, modifiers, clicks);
        return handler instanceof dXk ? new Drag(this) : handler;
    }

    /** Bitwig's splitter drag, with a double-click that goes back to the starting height. */
    private static final class Drag extends dXk {
        private final InfoSplitter splitter;

        Drag(InfoSplitter splitter) {
            super(splitter);
            this.splitter = splitter;
        }

        /** The status bar's text for a double-click. */
        @Override
        public String unz(double x, double y, eqw modifiers) {
            return "Reset to default";
        }

        @Override
        public void beI(dLf press) {
            splitter.reset = press.Gef() == 2;
            if (splitter.reset) {
                PopupBrowser.save(splitter.of + splitter.pane, splitter.sideBySide() ? splitter.start : 0);
                splitter.eAJ(); // lay out again
            } else super.beI(press);
        }

        @Override
        public void beI(dLk step) {
            if (!splitter.reset) super.beI(step);
        }

        @Override
        public void beI(dLg release) {
            super.beI(release);
            splitter.reset = false;
        }
    }
}
