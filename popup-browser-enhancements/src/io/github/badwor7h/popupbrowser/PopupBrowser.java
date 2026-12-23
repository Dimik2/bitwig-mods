package io.github.badwor7h.popupbrowser;

import bitwig.obf.Aut; // the preview player of a result
import bitwig.obf.aYN; // what a pop-up browser is opened for, and whether it's expanded
import bitwig.obf.aYO; // the rules that place the pop-up browser
import bitwig.obf.cCs; // a sound's length and tempo
import bitwig.obf.cDe; // a browser's strip with the sources
import bitwig.obf.cDH; // the base of both browsers
import bitwig.obf.dEm; // a list of results
import bitwig.obf.cCX; // the play and stop icon over a sound's row
import bitwig.obf.cDk; // what kinds of files there are
import bitwig.obf.cDy; // the star and collection dots of one browser result
import bitwig.obf.cEG; // builds the rows of a browser's results
import bitwig.obf.cFJ; // builds the info pane
import bitwig.obf.cFQ; // the pop-up browser's window
import bitwig.obf.cFU; // the pop-up browser's strip with the sources
import bitwig.obf.cFX; // the pop-up browser
import bitwig.obf.cGa; // a sound's row, with the play icon over it
import bitwig.obf.cHd; // the sources in it
import bitwig.obf.cHg; // a source's icon
import bitwig.obf.cjx; // a fixed size, in units
import bitwig.obf.dAc; // a widget, as containers take it
import bitwig.obf.dAI; // a button
import bitwig.obf.dAW; // a checkbox with a text
import bitwig.obf.dBC; // a button that can be on
import bitwig.obf.dBz; // a button with an icon
import bitwig.obf.Dix; // a smallest size, in units
import bitwig.obf.DL; // a filter
import bitwig.obf.dLt; // makes the widget for a value
import bitwig.obf.dMt; // a menu
import bitwig.obf.doV; // a widget with space around it
import bitwig.obf.dqJ; // a place for a widget that may be bigger than it
import bitwig.obf.dqz; // passes mouse events to widgets
import bitwig.obf.drf; // Bitwig's UI thread
import bitwig.obf.dtS; // the rules that place a pop-up
import bitwig.obf.dtV; // the frame that places a pop-up
import bitwig.obf.dtX; // the drag that moves a pop-up
import bitwig.obf.dUr; // a scroll view with scroll bars
import bitwig.obf.dVg; // the part of it that scrolls and draws the fades
import bitwig.obf.dvU; // where a text too long for its place is cut
import bitwig.obf.dwe; // a window
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a one-line text
import bitwig.obf.dXi; // Bitwig's splitter
import bitwig.obf.dXL; // a row or column of widgets
import bitwig.obf.dXO; // widgets in one place, one of them shown
import bitwig.obf.dXx; // the info pane's table
import bitwig.obf.dYb; // a place whose widget follows a value
import bitwig.obf.dYP; // which side edges can be dragged: Gef = left, sCA = right, MgQ = both
import bitwig.obf.dYq; // widgets that wrap like words
import bitwig.obf.dYU; // a frame that can be resized
import bitwig.obf.dYV; // the drag that resizes it
import bitwig.obf.dYZ; // a line
import bitwig.obf.dZl; // a gap in a row or column
import bitwig.obf.dZo; // widgets one over the other
import bitwig.obf.dZP; // a line with a left, a middle and a right part
import bitwig.obf.dZS; // which of its other edges can be dragged: Gef = top, sCA = bottom, MgQ = both
import bitwig.obf.edN; // a text of several lines
import bitwig.obf.eeb; // the search field
import bitwig.obf.ege; // a frame around a widget
import bitwig.obf.egY; // Bitwig's font files
import bitwig.obf.ehb; // a font
import bitwig.obf.ehJ; // the space around a widget
import bitwig.obf.ekS; // a colour, as widgets take it
import bitwig.obf.eld; // a font, as widgets take it
import bitwig.obf.emV; // a button's style
import bitwig.obf.eqz; // a mouse press
import bitwig.obf.FQ; // a folder path, as the info pane shows it
import bitwig.obf.gJn; // a size rule for texts
import bitwig.obf.GS; // a collection; unz() is true for Favorites
import bitwig.obf.HLP; // a size rule
import bitwig.obf.JW; // a text value
import bitwig.obf.Jy; // a browser session
import bitwig.obf.Km; // a result's details
import bitwig.obf.lIU; // a yes/no value
import bitwig.obf.m32; // yes when one of some values is
import bitwig.obf.NKg; // a widget's natural size
import bitwig.obf.rb; // what results are sorted by
import bitwig.obf.sFY; // the opposite of a yes/no value
import bitwig.obf.SYP; // a size rule: what the content prefers, between two sizes in units
import bitwig.obf.TrK; // a text worked out from another value
import bitwig.obf.uB1; // a value that can be watched
import bitwig.obf.ud; // what can be a session's open filter
import bitwig.obf.We; // a source whose icon can be clicked
import bitwig.obf.wQ; // what a row shows: a result
import bitwig.obf.wQ1; // the sizes a widget's content can have
import bitwig.obf.wV; // a browser session
import bitwig.obf.WV; // a browser source
import bitwig.obf.wZ; // a folder of a location
import bitwig.obf.Xyf; // Bitwig's sizes
import bitwig.obf.yN; // a result
import bitwig.obf.ZF; // the saved size of a pop-up browser
import bitwig.obf.zfc; // any size a widget can have

import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;

import com.bitwig.base.geom.JDx; // an alignment
import com.bitwig.base.geom.mLC; // an orientation
import com.bitwig.base.io.Lpf; // a file
import com.bitwig.flt.library.metadata.master.JHy; // metadata of a result
import com.bitwig.flt.library.metadata.master.sgH; // metadata of a file
import com.bitwig.ramona.core.EO; // a property that can be tied to a value

import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.Date;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.List;
import java.util.stream.Stream;

/**
 * The pop-up browser (the one that opens to insert or replace something) with other layouts, and rows whose stars line up.
 *
 * Bitwig builds it as: a strip with the sources; a column with the source's title and icon and the filters; the results;
 * and at the right the info pane with Live Preview, Cancel and OK. The hooks here change single calls of that code. Three
 * layouts put these parts elsewhere, so the right-hand pane goes and the empty areas are used:
 *
 * Split: title and search field at the top, filters left and results right, info pane at the bottom.
 * Stack: the same from top to bottom, the filters above the results.
 * Sidebar: title, filters and info pane in the left column, search field and results in the right one.
 *
 * In the fourth one, Bitwig's own, everything stays where it is and only what isn't about the layout is changed.
 */
public final class PopupBrowser {
    private static final Bml.Mod MOD = Bml.mod("popup-browser-enhancements");

    /** The method that builds the pop-up browser. */
    private static final String BUILD = "beI(Lcom/bitwig/flt/document/core/iface/bMt;LJy;LaYN;LJy;Ljava/lang/Runnable;Ljava/lang/Runnable;Z)V";
    /** The method that adds the star, dots and arrow to a result's row. */
    private static final String ROW_END = "beI(LwQ;LdXL;)V";

    /** The info pane of the pop-up browser being built on this thread. */
    private static final ThreadLocal<dwF> INFO = new ThreadLocal<>();

    private PopupBrowser() { }

    // ---------------------------------------------------------------- the info pane

    // A selected sound has a preview player and needs a higher info pane. The height only changes between sounds and
    // other results, not while Bitwig loads the next one, and each kind of pop-up browser starts as it was last.

    /** Whether a sound's info shows, or did last. */
    private static volatile boolean sound;
    /** The setting that keeps this for the kind of pop-up browser built last. */
    private static volatile String soundSetting = "sound_other";
    /** The kind of metadata the last sound had. */
    private static volatile Class<?> soundKind;

    static boolean sound() {
        return sound;
    }

    private static void startSound(cFX browser) {
        try {
            Object purpose = browser == null || browser.LUX() == null ? null : browser.LUX().Bqk(); // what it's opened for
            soundSetting = "sound_" + (purpose == null ? "other" : purpose.getClass().getSimpleName());
            sound = setting(soundSetting, 0) == 1;
        } catch (Throwable t) {
            log("could not tell whether sounds are chosen", t);
        }
    }

    /** The preview player or the result's metadata changed. */
    private static void checkSound(Request of) {
        if (of.preview == null) return;
        drf.EO().asyncExec(() -> checkSoundNow(of, true));
        CompletableFuture.delayedExecutor(300, TimeUnit.MILLISECONDS).execute(() -> drf.EO().asyncExec(() -> checkSoundNow(of, false)));
    }

    private static void checkSoundNow(Request of, boolean loading) {
        try {
            Object metadata = of.result.af().getValue();
            if (metadata == null) return; // not known yet
            boolean now = of.preview.GwM().getBoolValue(); // whether the preview player shows
            if (now) soundKind = metadata.getClass();
            else if (loading || metadata.getClass() == soundKind) return;
            if (now == sound) return;
            sound = now;
            save(soundSetting, now ? 1 : 0);
            InfoSplitter.layoutInfoAgain();
        } catch (Throwable t) {
            log("could not tell whether a sound is selected", t);
        }
    }

    /** Bitwig puts the results and the info pane side by side: the info pane is kept aside, a hidden widget takes its place. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXi.class, call = "beI(Lcom/bitwig/base/geom/mLC;LdwF;LdwF;)LdXi;", occurrence = 1, id = "keep-info-aside")
    public static dXi keepInfoAside(mLC orientation, dwF results, dwF info) {
        INFO.remove();
        startSound(BUILDING.get());
        if (original()) return dXi.beI(orientation, results, info);
        try {
            if (shown == SPLIT) results.unz((ekS) BUILDING.get().wBT()); // what shows at the round corners
            if (shown == STACK) {
                cFX browser = BUILDING.get();
                results.unz((ekS) browser.wBT()); // Bitwig made it black: it's what shows at the round corners
                return InfoSplitter.stackedInfo(results, info);
            }
            dXL nothing = dXL.BBg(0); // an empty row
            nothing.t_(false); // hidden
            dXi split = dXi.beI(orientation, results, nothing);
            INFO.set(info);
            return split;
        } catch (Throwable t) {
            log("could not keep the info pane aside", t);
            return dXi.beI(orientation, results, info);
        }
    }

    /** The left column: title, notice, filters. The filters become filters, splitter, info pane. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "Gef(I[LdwF;)LdXL;", occurrence = 2, id = "info-under-filters")
    public static dXL infoUnderFilters(int spacing, dwF[] parts) {
        dwF info = INFO.get();
        INFO.remove();
        cFX browser = BUILDING.get();
        BUILDING.remove(); // the filters, the title and the search field are built
        PLACING.set(browser);
        openLastFilter(browser);
        if (original()) return dXL.Gef(spacing, withFoldArrow(browser, parts));
        if (infoBelow()) {
            INFO_BELOW.set(info); // only the split layout has it here
            return stackedColumn(browser, spacing, parts);
        }
        if (info != null) {
            try {
                dwF[] mine = parts.clone();
                mine[mine.length - 1] = InfoSplitter.columns(parts[parts.length - 1], info);
                dXL column = dXL.Gef(spacing, mine);
                dXL level = dXL.BBg(0); // with the space the other layouts have around everything: the title is at the same pixel
                level.sCA((long) AREA_GAP);
                level.beI(column, 1f);
                return level;
            } catch (Throwable t) {
                log("could not place the info pane under the filters", t);
                dwF[] all = Arrays.copyOf(parts, parts.length + 1);
                all[parts.length] = info; // OK and Cancel are in it, so it must be somewhere
                return dXL.Gef(spacing, all);
            }
        }
        return dXL.Gef(spacing, parts);
    }

    /** Bitwig's layout with the sources at the top: the arrow that collapses the browser goes to the bottom left, below the filters. */
    private static dwF[] withFoldArrow(cFX browser, dwF[] parts) {
        if (browser == null || browser.LUX() == null || !onTop(browser)) return parts;
        dXL line = dXL.BBg(0);
        line.IvP(foldArrow(browser.byf, browser.LUX()));
        line.ocs(); // the free space
        dwF[] mine = Arrays.copyOf(parts, parts.length + 1);
        mine[parts.length] = doV.beI(line, 8, 0, 4, 7); // where it is in the collapsed view
        return mine;
    }

    // ---------------------------------------------------------------- the collapsed view

    /** The collapsed view's height, in units: the search field and 8 results. Bitwig's is 95: 3 and a half results. */
    private static final long COLLAPSED_HEIGHT = 241;

    /** Bitwig hides the search field in the collapsed view: left visible. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 10, id = "keep-search-field")
    public static void keepSearchField(EO visible, uB1 expanded) {
        // not tied to the expanded view
    }

    /** The line under the search field: left visible too. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 11, id = "keep-search-line")
    public static void keepSearchLine(EO visible, uB1 expanded) {
        // not tied to the expanded view
    }

    /** The collapsed view's height rule: Bitwig takes its smallest height. */
    @Hook(target = cFX.class, method = "GwM(Z)V", at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "Gef(LHLP;)V", occurrence = 1, id = "collapsed-height")
    public static void collapsedHeight(cFX browser, HLP smallest) {
        browser.Gef((HLP) new cjx(COLLAPSED_HEIGHT));
    }

    /** The collapsed view's width rule: Bitwig takes the smallest its rows need, so without results it got too narrow for the search text. */
    @Hook(target = cFX.class, method = "GwM(Z)V", at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "a_(LHLP;)V", occurrence = 1, id = "collapsed-width")
    public static void collapsedWidth(cFX browser, HLP smallest) {
        browser.a_((HLP) new CollapsedWidth(browser));
    }

    /** The collapsed view's Cancel and OK, at its right side: Bitwig has them at the top, 40 units apart. Ours: at the bottom, where the big ones are. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "Gef(I[LdwF;)LdXL;", occurrence = 3, id = "collapsed-buttons")
    public static dXL collapsedButtons(int spacing, dwF[] buttons) {
        dXL column = dXL.unz(0);
        column.ocs(); // the free space
        for (int i = 0; i < buttons.length; i++) {
            if (i > 0) column.sCA(8L);
            column.IvP(buttons[i]);
        }
        column.sCA(2L); // OK is level with the arrow at the left, which is 4 units higher
        return column;
    }

    /** What the rows and the search text need, but never less than when it was opened. */
    private static final class CollapsedWidth implements HLP {
        /** The least it has in any case and the most it gets for a long search text, in units, and how long the first results may take to come, in milliseconds. */
        private static final long LEAST = 279, MOST = 480, OPENING = 1500;
        /** The room after the text, in units. */
        private static final long AFTER = 6;

        private final WeakReference<cFX> browser;
        private long since, opened; // opened: the widest while opening, in pixels
        private long last, beside = -1; // the last width; everything beside the search text, in pixels, once it's laid out like this
        private boolean asked;

        CollapsedWidth(cFX browser) {
            this.browser = new WeakReference<>(browser);
        }

        private long width(wQ1 content) {
            long needed = content.beI(), now = System.nanoTime(); // the smallest width of what it shows
            if (since == 0) since = now;
            if ((now - since) / 1_000_000 < OPENING) opened = Math.max(opened, needed);
            long width = Math.max(content.beI(LEAST), Math.max(opened, needed));
            try {
                width = Math.max(width, Math.min(content.beI(MOST), forText(content)));
            } catch (Throwable t) {
                log("could not measure the search text", t);
            }
            last = width;
            return width;
        }

        /** The width at which the whole search text shows; 0: not known yet. */
        private long forText(wQ1 content) {
            cFX shows = browser.get();
            eeb field = searchField.get();
            if (shows == null || field == null || field.of_() == null || !(field.of_().oRH() instanceof dwF view)) return 0; // the part of the field the text scrolls in
            if (beside < 0) {
                if (last > 0 && Math.abs(shows.rtK() - last) <= 2 && view.rtK() > 0) {
                    beside = shows.rtK() - view.rtK();
                } else {
                    if (!asked && last > 0) {
                        asked = true;
                        searchTextChanged(field); // lays out once more, then it's known
                    }
                    return 0;
                }
            }
            return beside + field.of_().scr(field.EVg()) + content.beI(AFTER); // scr(): a text's width in it; EVg(): its text
        }

        @Override public long beI(wQ1 content) { return width(content); } // preferred
        @Override public long Gef(wQ1 content) { return width(content); } // smallest
        @Override public long sCA(wQ1 content) { return width(content); } // largest
    }

    /** The search text changed: the collapsed view may get wider or narrower. */
    @Hook(target = eeb.class, method = "Gef(Ljava/lang/String;)V", at = At.ENTRY, id = "search-text-changed")
    public static void searchTextChanged(@This eeb field) {
        if (field != searchField.get()) return; // another search field
        drf.EO().asyncExec(() -> {
            try {
                if (field != searchField.get() || !field.TUb()) return; // gone meanwhile
                field.of_().eAJ(); // lay out again
                field.eAJ();
            } catch (Throwable t) {
                log("could not lay out the search field again", t);
            }
        });
    }

    // ---------------------------------------------------------------- Back

    /** The row with the search field: the Back button goes before the field. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "beI(LdwF;F)V", occurrence = 1, id = "back-button")
    public static void backButton(dXL row, dwF search, float weight) {
        try {
            cFX browser = BUILDING.get();
            dwF back = History.start(browser, browser.UnB()); // UnB(): its session
            row.sCA(infoBelow() ? 0L : 6L); // above the lists' icons
            row.IvP(back);
        } catch (Throwable t) {
            log("could not add the Back button", t);
        }
        row.beI(search, weight);
        if (!original()) row.sCA(3L); // the field's x above the results' arrows
    }

    /** Presets of a device are about to be shown (true) or left (false). */
    @Hook(target = Jy.class, method = "scr(Z)V", at = At.ENTRY, id = "before-presets")
    public static void beforePresets(@This Jy session, @Arg(0) boolean show) {
        try {
            if (show) History.beforePresets(session);
        } catch (Throwable t) {
            log("could not keep the filters before presets", t);
        }
    }

    /** Another source is about to be chosen. */
    @Hook(target = Jy.class, method = "beI(LWV;)V", at = At.ENTRY, id = "before-source")
    public static void beforeSource(@This Jy session, @Arg(0) WV source) {
        try {
            History.beforeSource(session, source);
        } catch (Throwable t) {
            log("could not keep the filters before another source", t);
        }
    }

    /** A mouse button is pressed anywhere in Bitwig, before anything reacts to it. */
    @Hook(target = dqz.class, method = "beI(Leqz;)V", at = At.ENTRY, id = "mouse-pressed")
    public static void mousePressed(@Arg(0) eqz press) {
        History.mousePressed();
    }

    /** A session is about to search again because a filter changed. */
    @Hook(target = Jy.class, method = "ppC()V", at = At.ENTRY, id = "filters-changed")
    public static void filtersChanged(@This Jy session) {
        History.filtersChanged(session);
    }

    /** The pop-up browser is thrown away. */
    @Hook(target = cFX.class, method = "iy_()V", at = At.ENTRY, id = "browser-closed")
    public static void browserClosed(@This cFX browser) {
        History.end(browser);
    }

    // ---------------------------------------------------------------- the device type buttons

    /** The pop-up browser being built on this thread, and its Instrument, Audio FX and Note FX buttons. */
    private static final ThreadLocal<cFX> BUILDING = new ThreadLocal<>();
    private static final ThreadLocal<dwF> TYPES = new ThreadLocal<>();

    @Hook(target = cFX.class, method = BUILD, at = At.ENTRY, id = "build-starts")
    public static void buildStarts(@This cFX browser) {
        BUILDING.set(browser);
        INFO_BELOW.remove();
        TYPES.remove();
        shown = layout();
    }

    /** Bitwig puts the buttons after the last filter, wherever that is. In the pop-up browser they go in the title line. */
    @Hook(target = cDH.class, method = "BBg(LJy;)LdwF;", at = At.REPLACE_CALL,
            callOwner = dYq.class, call = "IvP(LdwF;)V", occurrence = 2, id = "keep-types-aside")
    public static void keepTypesAside(dYq filters, dwF types) {
        if (BUILDING.get() != null && !original()) TYPES.set(types);
        else filters.IvP(types); // the side browser
    }

    // ---------------------------------------------------------------- the title line

    /** The method that builds the area above the filters: title and star, below them the source's icon. */
    private static final String TITLE = "unz(LJy;)LdwF;";

    /** The pop-up browser and session whose title area is being built on this thread. */
    private static final ThreadLocal<cFX> BROWSER = new ThreadLocal<>();
    private static final ThreadLocal<Jy> SESSION = new ThreadLocal<>();

    @Hook(target = cFX.class, method = TITLE, at = At.ENTRY, id = "title-starts")
    public static void titleStarts(@This cFX browser, @Arg(0) Jy session) {
        BROWSER.set(browser);
        SESSION.set(session);
    }

    /**
     * The row with the source's icon under the title. Only instrument sources keep it: there it also has the arrows
     * to the previous and next kind of instrument and the button that shows the filters.
     */
    @Hook(target = cFX.class, method = TITLE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "BBg(I)LdXL;", occurrence = 1, id = "icon-row")
    public static dXL iconRow(int spacing) {
        dXL row = dXL.BBg(spacing);
        if (original()) return row;
        try {
            cFX.beI(row.Afd(), BROWSER.get().sSO()); // shown while the source is an instrument source
        } catch (Throwable t) {
            log("could not hide the icon row", t);
        }
        return row;
    }

    // The title's font and the search text's size can be changed in the right-click menu while that's switched on in Settings.
    private static final int TITLE_LIGHT = 0, TITLE_SIZE = 20;
    static final String[] TITLE_FONTS = {"Light", "Regular", "Medium", "Semibold", "Italic", "CP Mono", "Source Code Pro"};
    /** The title shown last. */
    private static volatile WeakReference<dwy> titleLabel = new WeakReference<>(null);

    static boolean customFonts() {
        return setting("customize_fonts", 0) == 1;
    }

    static void saveCustomFonts(boolean custom) {
        save("customize_fonts", custom ? 1 : 0);
    }

    /** One of the font settings; the normal value while customizing is off. */
    private static int fontSetting(String name, int normal) {
        return customFonts() ? setting(name, normal) : normal;
    }

    static int titleFontNumber() {
        int font = fontSetting("title_font", TITLE_LIGHT);
        return font >= 0 && font < TITLE_FONTS.length ? font : TITLE_LIGHT;
    }

    static int titleSize() {
        return fontSetting("title_size", TITLE_SIZE);
    }

    static boolean titleCapitals() {
        return fontSetting("title_capitals", 1) == 1;
    }

    /** The title's font: Bitwig's light one at 20 units, or the chosen one. */
    private static ehb titleFont; // made when first needed: this class loads before Bitwig has started
    private static String titleFontName;

    private static ehb titleFont() {
        try {
            int font = titleFontNumber(), size = titleSize();
            String name = "Pop-up browser title " + TITLE_FONTS[font] + " " + size;
            if (titleFont == null || !name.equals(titleFontName)) {
                titleFont = ehb.beI(name, switch (font) {
                    case 1 -> egY.Gef;
                    case 2 -> egY.sCA;
                    case 3 -> egY.MgQ;
                    case 4 -> egY.BBg;
                    case 5 -> egY.unz;
                    case 6 -> egY.Anf;
                    default -> egY.beI;
                }, (float) size);
                titleFontName = name;
            }
            return titleFont;
        } catch (Throwable t) {
            log("could not make the title font", t);
            return cFJ.beI().jao().beI("Popup overlay"); // the same at 19
        }
    }

    // ---- the search text's size, in all layouts

    private static WeakReference<eeb> searchField = new WeakReference<>(null);
    /** Bitwig's font for it, and ours: the same in another size. */
    private static ehb bitwigsSearchFont, searchFont;
    private static final int SEARCH_MIN = 9, SEARCH_MAX = 22;

    /** Between the lists' 11 units, which is also Bitwig's size for it, and the title's 20. */
    private static final int SEARCH_SIZE = 13;

    /** The size, in units; 0: Bitwig's, which its own layout keeps until another one is chosen. */
    private static int searchSize() {
        return fontSetting("search_size", original() ? 0 : SEARCH_SIZE);
    }

    /** Gives the search field of the pop-up browser built last its font. */
    private static void searchFont() {
        try {
            eeb field = searchField.get();
            if (field == null || field.of_() == null) return; // of_(): its text editor
            if (bitwigsSearchFont == null) bitwigsSearchFont = field.of_().xGy(); // its font
            int size = searchSize();
            if (size <= 0 || size == Math.round(bitwigsSearchFont.SQL())) { // SQL(): a font's size
                field.of_().beI((ehb) null); // Bitwig's
                field.of_().OCx(); // draw again
                return;
            }
            if (searchFont == null || searchFont.SQL() != size) searchFont = ehb.beI("Pop-up browser search " + size, bitwigsSearchFont.Bqk(), (float) size);
            field.of_().beI(searchFont);
            field.of_().OCx(); // draw again: a new font alone does that only when the field gets higher
        } catch (Throwable t) {
            log("could not set the search text's size", t);
        }
    }

    /** The item to change the search text's size, on the open pop-up browser too. */
    private static void searchItem(dMt view) {
        int now = searchSize() > 0 ? searchSize() : bitwigsSearchFont != null ? Math.round(bitwigsSearchFont.SQL()) : 11;
        MenuNumber.slider(view, "Search Text Size", SEARCH_MIN, SEARCH_MAX, now, size -> {
            save("search_size", size);
            searchFont();
        });
    }

    /** The items to change the title's font, on the open pop-up browser too. */
    private static void titleItems(dMt view, cFX browser) {
        dMt fonts = view.sCA("Title Font");
        for (int i = 0; i < TITLE_FONTS.length; i++) {
            int font = i;
            titleItem(fonts, TITLE_FONTS[i], i == titleFontNumber(), () -> changeTitle("title_font", font));
        }
        MenuNumber.slider(view, "Title Size", 10, 28, titleSize(), size -> changeTitle("title_size", size));
        titleItem(view, "Title in Capitals", titleCapitals(), () -> {
            save("title_capitals", titleCapitals() ? 0 : 1);
            drf.EO().asyncExec(() -> rebuild(browser)); // after the menu has closed
        });
    }

    /** Saves a setting of the title and shows it on the open pop-up browser's title. */
    private static void changeTitle(String setting, int value) {
        save(setting, value);
        try {
            dwy label = titleLabel.get();
            if (label != null) label.beI((eld) titleFont());
        } catch (Throwable t) {
            log("could not change the title font", t);
        }
    }

    private static void titleItem(dMt menu, String name, boolean chosen, Runnable click) {
        m32 no = new m32();
        menu.beI(name, click, chosen ? new sFY(no) : no);
    }

    /** The title line being built on this thread. */
    private static final ThreadLocal<dXL> LINE = new ThreadLocal<>();

    /** The title row's height that the space around it is made for, in units. */
    private static final int TITLE_ROW = 24;

    /** The size of the source's icon in the title: as the sources' icons in the strip, lying or standing. */
    private static int titleIcon() {
        return sourcesOnTop() ? SOURCE_SIZE : 32;
    }

    /** The star is 14.6 units: scaled to 17. */
    private static final double STAR_SCALE = 1.17;

    /** The star in the title line, at the size of the other icons there. */
    @Hook(target = cFX.class, method = TITLE, at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "sCA(LJy;)LdwF;", occurrence = 1, id = "star-size")
    public static dwF starSize(cFX browser, Jy session) {
        dwF star = browser.sCA(session);
        if (!original() && star instanceof dAI button) {
            button.beI((double) STAR_SCALE); // the icon's scale
            button.a_((HLP) new cjx(18)); // its width: no empty space around the star
        }
        return star;
    }

    /** The gap above the title: the line has its own height now. */
    @Hook(target = cFX.class, method = TITLE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "sCA(J)LdZl;", occurrence = 1, id = "title-top-gap")
    public static dZl titleTopGap(dXL column, long gap) {
        return column.sCA(original() ? gap : 0L);
    }

    /** Bitwig's title line: title in the middle, star at the right. Ours: icon, title, and at the right the device type buttons and the star. */
    @Hook(target = cFX.class, method = TITLE, at = At.REPLACE_CALL,
            callOwner = dZP.class, call = "beI(LdwF;LdwF;LdwF;)LdZP;", occurrence = 1, id = "title-line")
    public static dZP titleLine(dwF left, dwF title, dwF star) {
        cFX browser = BROWSER.get();
        Jy session = SESSION.get();
        BROWSER.remove();
        SESSION.remove();
        LINE.remove();
        dwF types = TYPES.get();
        TYPES.remove();
        if (original()) return dZP.beI(left, title, star);
        try {
            dYb icon = dYb.IKw(); // a place whose widget follows a value
            icon.beI((dLt) source -> smallIcon(browser, source));
            cFX.beI(icon.MvA(), session.odI()); // the value: the source
            dXL line = dXL.BBg(0); // a row
            line.unz(0.5f); // centred vertically
            line.sCA(10L); // the icon's picture (it has empty edges) starts where the filter list's icons do
            line.IvP(icon);
            line.sCA(4L); // between icon and title, besides the icon's empty edge
            line.IvP(doV.beI(title(browser, session), 0, 0, 0, 2)); // a bit higher: its capitals are level with the icon
            line.sCA(6L);
            line.ocs(); // the free space
            if (types != null) {
                types.a_((HLP) NKg.beI()); // no wider than its buttons: it would share the free space
                line.IvP(types);
            }
            line.IvP(star);
            line.sCA(infoBelow() ? 6L : 9L); // as far from the edge as the icon at the left; Split and Stack: above the results' arrows
            LINE.set(line);
            return dZP.beI((dwF) null, (dwF) null, (dwF) null); // left out below
        } catch (Throwable t) {
            log("could not build the title line", t);
            return dZP.beI(left, title, star);
        }
    }

    @Hook(target = cFX.class, method = TITLE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 4, id = "add-title-line")
    public static void addTitleLine(dXL column, dwF bitwigsLine) {
        dXL line = LINE.get();
        LINE.remove();
        // with this space around a row of 24 units, its middle is level with the middle of the left strip's first icon;
        // the higher the icon or the title, the less space, so nothing below moves
        int row = Math.max(titleIcon(), Math.round(titleSize() * 1.2f) + 2);
        int more = Math.max(0, Math.min(12, row - TITLE_ROW)) / 2;
        column.IvP(line != null ? doV.beI(line, 0, 0, (infoBelow() ? 6 : 10) - more, (infoBelow() ? 8 : 11) - more) : bitwigsLine);
    }

    /** The source's name in light capitals, bigger than normal text and in the brightest text colour. */
    private static dwF title(cFX browser, Jy session) {
        JW name = new TrK(browser.beI(session), text -> titleCapitals() ? String.valueOf(text).toUpperCase() : String.valueOf(text));
        dwy label = dwy.BBg(name); // a text that follows a value
        label.beI((eld) titleFont());
        titleLabel = new WeakReference<>(label);
        label.sCA((ekS) browser.mum().DYQ()); // its colour: "Lighter Text"
        label.Gef(dvU.MgQ); // cut at the right when there's no room, as Bitwig's title
        label.Bqk(0f); // left-aligned
        return label;
    }

    /** The source's icon at the size of the strip's icons; a click does what it does on Bitwig's big icon. */
    private static dwF smallIcon(cFX browser, Object source) {
        cHg icon = cHg.beI((WV) source, titleIcon(), false, false);
        if (source instanceof We clickable) icon.beI((Runnable) () -> browser.beI(clickable));
        return icon;
    }

    /** The icon in the icon row: 120 units for instrument sources. */
    @Hook(target = cFX.class, method = "iMb(Ljava/lang/Object;)LdwF;", at = At.REPLACE_CALL,
            callOwner = cHg.class, call = "beI(LWV;IZZ)LcHg;", occurrence = 1, id = "small-source-icon")
    public static cHg smallSourceIcon(WV source, int size, boolean a, boolean b) {
        return cHg.beI(source, original() ? size : size > 100 ? 40 : 24, a, b);
    }

    // ---------------------------------------------------------------- the rows

    // Both browsers share this code, so rows change in both. The space for the "show presets" arrow is kept free where devices
    // with and without presets are listed together. Not for sounds, and not for other results without that arrow in the side
    // browser: long names need the room there.

    /** Whether the row being built on this thread keeps the arrow's space free although its result can't have presets. */
    private static final ThreadLocal<Boolean> KEEPS_ARROW_SPACE = new ThreadLocal<>();

    @Hook(target = cEG.class, method = ROW_END, at = At.ENTRY, id = "row-starts")
    public static void rowStarts(@This cEG rows, @Arg(0) wQ result) {
        boolean keeps = false;
        try {
            Lpf file = result.mEL();
            keeps = History.isOpen(rows.scr) && (file == null || !cDk.beI(file.Gef())); // scr: the browser's session; beI: whether it's a sound
        } catch (Throwable t) {
            log("could not tell what a row is for", t);
        }
        KEEPS_ARROW_SPACE.set(keeps);
    }

    /** Whether the arrow of the row being built on this thread shows. */
    private static final ThreadLocal<uB1> ARROW_SHOWN = new ThreadLocal<>();

    /** Bitwig ties the "show presets" arrow's visibility to whether there are presets: done as Bitwig does, and noted. */
    @Hook(target = cEG.class, method = ROW_END, at = At.REPLACE_CALL,
            callOwner = cEG.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 1, id = "note-arrow-shown")
    public static void noteArrowShown(EO visible, uB1 hasPresets) {
        ARROW_SHOWN.set(hasPresets);
        cEG.beI(visible, hasPresets); // binds a property to a value
    }

    /** The space between two widgets of a row, and the arrow's width. A widget without content gets no room, so these are gaps. */
    private static final long ROW_SPACING = 3, ARROW = 21;

    /** The gap after the arrow: before it, the arrow's own space, there only while the arrow is hidden. */
    @Hook(target = cEG.class, method = ROW_END, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "sCA(J)LdZl;", occurrence = 1, id = "arrow-space")
    public static dZl arrowSpace(dXL row, long gap) {
        uB1 hasPresets = ARROW_SHOWN.get();
        ARROW_SHOWN.remove();
        if (hasPresets != null) {
            try {
                // Afd(): a widget's visibility; sFY: the opposite of a value
                cEG.beI(row.sCA(ROW_SPACING).Afd(), new sFY(hasPresets));
                cEG.beI(row.sCA(ARROW).Afd(), new sFY(hasPresets));
            } catch (Throwable t) {
                log("could not reserve the arrow's space", t);
            }
        }
        return row.sCA(gap);
    }

    /** A result that can't have presets ends with a gap of 8, or with the arrow's space and its gap of 4. */
    @Hook(target = cEG.class, method = ROW_END, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "sCA(J)LdZl;", occurrence = 2, id = "no-arrow-space")
    public static dZl noArrowSpace(dXL row, long gap) {
        Boolean keeps = KEEPS_ARROW_SPACE.get();
        if (keeps == null || !keeps) return row.sCA(gap);
        row.sCA(ROW_SPACING);
        row.sCA(ARROW);
        return row.sCA(4L);
    }

    /** The method that puts the star and dots of a result in a row. */
    private static final String DOTS = "dNa()V";

    /** The collections a result is in: Favorites goes last, so the star is always beside the arrow and dots grow to its left. */
    @Hook(target = cDy.class, method = DOTS, at = At.REPLACE_CALL,
            callOwner = Stream.class, call = "toList()Ljava/util/List;", occurrence = 1, id = "star-last")
    public static List<?> starLast(Stream<?> collections) {
        List<Object> dots = new ArrayList<>(), stars = new ArrayList<>();
        collections.forEach(c -> (c instanceof GS g && g.unz() ? stars : dots).add(c));
        dots.addAll(stars);
        return dots;
    }

    /** Whether the row being built on this thread gets our play button. */
    private static final ThreadLocal<Boolean> PLAY_AT_ICON = new ThreadLocal<>();

    /** A sound's row: Bitwig shows the play icon at its right, over the star, collections or a long name. Ours is over the sound's icon. */
    @Hook(target = cEG.class, method = "beI(LwQ;)LdwF;", at = At.REPLACE_CALL,
            callOwner = cGa.class, call = "beI(Ljava/lang/Object;Lcom/bitwig/base/io/Lpf;LdwF;LAut;LdEm;)LcGa;", occurrence = 1, id = "play-at-icon")
    public static cGa playAtIcon(Object result, Lpf file, dwF row, Aut player, dEm results) {
        boolean hasIcon = result instanceof wQ found && hasIcon(found) && row.KkD() > 0; // KkD(): how many parts
        PLAY_AT_ICON.set(hasIcon);
        cGa sound;
        try {
            sound = cGa.beI(result, file, row, player, results);
        } finally {
            PLAY_AT_ICON.remove();
        }
        try {
            if (hasIcon) PlayButton.place(sound, row.n_(0), results); // n_(0): the first part, the icon
        } catch (Throwable t) {
            log("could not place a play button", t);
        }
        return sound;
    }

    /** Whether a result's row starts with an icon: a picture of its own (LYs) or one of Bitwig's (BCC), as a sound's waveform. */
    private static boolean hasIcon(wQ result) {
        String bitwigs = result.BCC();
        return result.LYs() != null || bitwigs != null && !bitwigs.isEmpty();
    }

    @Hook(target = cGa.class, method = "Gef(Ljava/lang/Object;Lcom/bitwig/base/io/Lpf;LdwF;LAut;LdEm;)V", at = At.REPLACE_CALL,
            callOwner = cCX.class, call = "IDq()LcCX;", occurrence = 1, id = "own-play-button")
    public static cCX ownPlayButton() {
        return Boolean.TRUE.equals(PLAY_AT_ICON.get()) ? PlayButton.create() : cCX.IDq();
    }

    /** The gap between two collections of a result, the star included, in units. Bitwig's is 0. */
    private static final int BETWEEN_COLLECTIONS = 4;

    @Hook(target = cDy.class, method = DOTS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "BBg(I)LdXL;", occurrence = 1, id = "dot-spacing")
    public static dXL dotSpacing(int spacing) {
        return dXL.BBg(BETWEEN_COLLECTIONS);
    }

    /** Bitwig counts the collections, to show one "many collections" icon for more than 4: never more than 4, so all are shown. */
    @Hook(target = cDy.class, method = DOTS, at = At.REPLACE_CALL,
            callOwner = List.class, call = "size()I", occurrence = 1, id = "show-all-collections")
    public static int showAllCollections(List<?> collections) {
        return 0;
    }

    // ================================================================ the stack and split layouts
    //
    // Chosen in Bitwig's Settings or in the right-click menu. Both have the title line and the search field at the top and
    // the info pane at the bottom, at full width. Between them, the stack has the filters above the results; the split
    // layout has the filters at the left and the results at the right.

    /** The info pane of the split layout being built on this thread. */
    private static final ThreadLocal<dwF> INFO_BELOW = new ThreadLocal<>();

    /** The search field's row with its line, and the parts above the filters, of the pop-up browser being built on this thread. */
    private static final ThreadLocal<dwF> SEARCH = new ThreadLocal<>();
    private static final ThreadLocal<dwF> TOP = new ThreadLocal<>();

    /** Split and Stack: title and search field at the top, the info pane at the bottom, both at full width. */
    private static boolean infoBelow() {
        return shown == SPLIT || shown == STACK;
    }

    /** Bitwig's own layout: everything is where Bitwig puts it, and only what isn't about the layout is changed. */
    private static boolean original() {
        return shown == BITWIGS;
    }

    // ---------------------------------------------------------------- the panes

    /** The smallest height of the results, in units: 5 rows of 23 and the space around them. */
    private static final long FEWEST_RESULTS = 5 * 23 + 8;

    /** Bitwig's results column: search field, line, results, a notice. The first two are kept for the top. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "Gef(I[LdwF;)LdXL;", occurrence = 1, id = "stacked-results")
    public static dXL results(int spacing, dwF[] parts) {
        SEARCH.remove();
        TOP.remove();
        cFX browser = BUILDING.get();
        if (original()) {
            BUTTONS.remove();
            FADED = null;
            return dXL.Gef(spacing, parts);
        }
        parts[2].Gef((HLP) new Dix(FEWEST_RESULTS)); // its smallest height
        if (!infoBelow()) return dXL.Gef(spacing, withButtons(browser, parts));
        BUTTONS.remove();
        SEARCH.set(parts[0]);
        dXL list = dXL.Gef(spacing, Arrays.copyOfRange(parts, 2, parts.length));
        return dXL.Gef(0, new dwF[] {rounded(browser, list)});
    }

    /** Bitwig's left column: title, the source's own sources, filters. Only the filters stay, the rest goes to the top. */
    private static dXL stackedColumn(cFX browser, int spacing, dwF[] parts) {
        dwF title = parts[0], sources = parts[1], search = SEARCH.get();
        SEARCH.remove();
        sources.beI((JDx) JDx.beI); // at the left
        dwF head = dXL.Gef(0, title, sources);
        if (browser.LUX() != null) cFX.beI(head.Afd(), browser.LUX().af()); // the collapsed view shows only the search field and results
        TOP.set(dXL.Gef(0, head, rounded(browser, search)));
        return dXL.Gef(spacing, Arrays.copyOfRange(parts, 2, parts.length));
    }

    /** The space between two areas of the stack and around them, in units: as thick as the side browser's divider. */
    static final int AREA_GAP = 4;

    /** A black area of the stack, with the round corners of the side browser's search field. */
    private static doV rounded(cFX browser, dwF content) {
        doV area = doV.sCA(content, 0);
        area.unz((ekS) browser.mum().VNw()); // black, as the results
        area.beI((ege) browser.EO().qJX()); // Bitwig's "Display Frame"
        return area;
    }

    /** The space around the filter's list in the sidebar layout, in units. */
    private static final int FILTER_SPACE = 3;

    /** The filter's list, below the filters: with round corners, and in the sidebar layout with space around it. */
    @Hook(target = cDH.class, method = "BBg(LJy;)LdwF;", at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 2, id = "round-filter-list")
    public static void roundFilterList(dXL column, dwF list) {
        cFX browser = BUILDING.get();
        if (browser == null || original()) column.IvP(list); // the side browser
        else if (infoBelow()) column.IvP(rounded(browser, list));
        else column.IvP(doV.beI(rounded(browser, list), 0, FILTER_SPACE, 0, FILTER_SPACE));
    }

    /** The search field's height. Bitwig's is 39 units. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = eeb.class, call = "Gef(LHLP;)V", occurrence = 1, id = "stacked-search-height")
    public static void searchHeight(eeb field, HLP height) {
        field.Gef(original() ? height : (HLP) new cjx(searchHeight()));
        searchField = new WeakReference<>(field);
        searchFont(); // the field is new: it has Bitwig's font
    }

    static long searchHeight() {
        return infoBelow() ? 31 : original() ? 39 : 44; // Sidebar: as high as the title line
    }

    /** Sidebar: Cancel and OK float over the results' bottom right corner. */
    private static dwF[] withButtons(cFX browser, dwF[] parts) {
        FADED = null;
        dwF[] buttons = BUTTONS.get();
        BUTTONS.remove();
        if (buttons == null) return parts;
        dXL row = dXL.BBg(6);
        for (dwF button : buttons) {
            button.a_((HLP) new cjx(100)); // its width
            row.IvP(button);
        }
        doV corner = doV.beI(row, 12, 8, 0, 5); // at the very place they have in the stack and split layouts; the space at both sides also counts for the smallest width
        corner.beI((JDx) JDx.byf); // bottom right
        if (browser.LUX() != null) cFX.beI(corner.Afd(), browser.LUX().af()); // the collapsed view has its own small buttons
        dwF[] mine = parts.clone();
        mine[2] = dZo.beI(new dwF[] {parts[2], corner}); // one over the other
        if (parts[2] instanceof dUr scroll) FADED = new Faded(new WeakReference<>(scroll.FOm()), new WeakReference<>(browser));
        return mine;
    }

    /** The results' scroll view that Cancel and OK float over, and its browser. */
    private record Faded(WeakReference<dVg> view, WeakReference<cFX> browser) { }
    private static volatile Faded FADED;
    /** The height of the fade at the bottom of those results, in units: past the buttons. Bitwig's fades are 16. */
    private static final int FADE = 84, BITWIGS_FADE = 16;

    /** A scroll view draws the fade at its bottom edge: higher and denser where Cancel and OK float over the results. */
    @Hook(target = dVg.class, method = "Gef(Lcom/bitwig/graphics/ijY;)V", at = At.REPLACE_CALL,
            callOwner = dVg.class, call = "beI(Lcom/bitwig/graphics/ijY;Lcom/bitwig/base/geom/PPR;I)V", occurrence = 2, id = "fade-behind-buttons")
    public static void bottomFade(dVg view, com.bitwig.graphics.ijY canvas, com.bitwig.base.geom.PPR edge, int size) {
        Faded faded = FADED;
        if (faded != null && faded.view.get() == view) {
            cFX browser = faded.browser.get();
            if (browser != null && (browser.LUX() == null || browser.LUX().af().Anf())) { // expanded: the buttons show
                int high = size * FADE / BITWIGS_FADE;
                view.beI(canvas, edge, high);
                view.beI(canvas, edge, high); // twice: darker
                return;
            }
        }
        view.beI(canvas, edge, size);
    }

    /** Cancel and OK of the pop-up browser being built on this thread. */
    private static final ThreadLocal<dwF[]> BUTTONS = new ThreadLocal<>();

    /**
     * The space around the results, inside their scroll view: left, right, top, bottom. Split and Stack: the results' icons are
     * below the filter list's. Sidebar: the last results can be scrolled clear of Cancel and OK.
     */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = ehJ.class, call = "beI(IIII)LehJ;", occurrence = 1, id = "results-space")
    public static ehJ resultsSpace(int left, int right, int top, int bottom) {
        return original() ? ehJ.beI(left, right, top, bottom) : infoBelow() ? ehJ.beI(3, right, 4, 4) : ehJ.beI(left, right, top, 44);
    }

    /** Bitwig's splitter between the left column and the rest: ours has the filters above the rest. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXi.class, call = "beI(Lcom/bitwig/base/geom/mLC;LdwF;LdwF;)LdXi;", occurrence = 2, id = "stacked-filters")
    public static dXi filtersAboveResults(mLC orientation, dwF filters, dwF rest) {
        return switch (shown) {
            case STACK -> InfoSplitter.stackedFilters(filters, rest);
            case SPLIT -> InfoSplitter.splitFilters(filters, rest);
            case BITWIGS -> dXi.beI(orientation, filters, rest);
            default -> InfoSplitter.sidebarLeft(filters, rest);
        };
    }

    /** That splitter goes into the window: the top goes above it. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXO.class, call = "IvP(LdwF;)V", occurrence = 3, id = "stacked-top")
    public static void addTop(dXO window, dwF panes) {
        dwF top = TOP.get();
        TOP.remove();
        dwF info = INFO_BELOW.get();
        INFO_BELOW.remove();
        if (top != null && info != null) panes = InfoSplitter.splitInfo(panes, info);
        window.IvP(top == null ? panes : doV.sCA(dXL.Gef(AREA_GAP, top, panes), AREA_GAP));
    }

    /** Bitwig ties the info pane's and the left column's widths to its settings: not for the stacked panes' heights, and never for the left column. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 5, id = "stacked-info-size")
    public static void infoSize(EO position, uB1 saved) {
        if (shown != STACK) cFX.beI(position, saved);
    }

    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 6, id = "stacked-filters-size")
    public static void filtersSize(EO position, uB1 saved) {
        if (original()) cFX.beI(position, saved);
        // ours has the left column's part of the window's width, so it follows the window
    }

    /** The left column shows in the expanded view. The stacked filters also hide while the instrument overview shows, which has none. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 9, id = "stacked-filters-shown")
    public static void filtersShown(EO visible, uB1 expanded) {
        uB1 overview = OVERVIEW.get();
        OVERVIEW.remove();
        // yes when not (collapsed or overview)
        cFX.beI(visible, infoBelow() && overview != null ? new sFY(new m32(new uB1[] {new sFY(expanded), overview})) : expanded);
    }

    /** Whether the instrument overview shows, for the pop-up browser being built on this thread. */
    private static final ThreadLocal<uB1> OVERVIEW = new ThreadLocal<>();

    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = cFX.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 4, id = "note-overview")
    public static void noteOverview(EO shownPart, uB1 overview) {
        OVERVIEW.set(overview);
        cFX.beI(shownPart, overview);
    }

    // ---------------------------------------------------------------- the open filter

    // Bitwig opens a filter by itself only when the source is changed. Where sounds are chosen, the filter opened there last opens again.

    /** Where the open filter's name is kept for the kind of pop-up browser built last. */
    private static String filterSetting() {
        return "filter_" + soundSetting;
    }

    /** A filter is clicked: it opens, or closes if it's the open one. */
    @Hook(target = cDH.class, method = "BBg(Lud;)V", at = At.ENTRY, id = "filter-clicked")
    public static void filterClicked(@This cDH browser, @Arg(0) ud filter) {
        try {
            if (!(browser instanceof cFX) || !(filter instanceof DL clicked)) return;
            boolean closes = browser.UnB().VCp() == clicked; // the session's open filter
            MOD.settings().put(filterSetting(), closes ? "" : clicked.BCC()); // its name
        } catch (Throwable t) {
            log("could not remember the open filter", t);
        }
    }

    private static void openLastFilter(cFX browser) {
        if (browser == null || !sound || openFilter(browser)) return;
        drf.EO().asyncExec(() -> openFilter(browser)); // it may not be ready yet
    }

    /** Whether that's settled. */
    private static boolean openFilter(cFX browser) {
        try {
            String name = MOD.settings().get(filterSetting(), "");
            Jy session = browser.UnB();
            if (name == null || name.isEmpty() || session.VCp() != null) return true; // none, or one is open
            for (Object each : session.IDq()) {
                DL filter = (DL) each;
                if (!name.equals(filter.BCC()) || !filter.UnB()) continue; // another one, or not shown
                session.Gef((ud) filter);
                return true;
            }
            return false;
        } catch (Throwable t) {
            log("could not open the last filter", t);
            return true;
        }
    }

    // ---------------------------------------------------------------- the sources at the top

    /** The icons' size in the lying strip, in units. In Bitwig's standing one it's 32, in the side browser's lying one 24. */
    private static final int SOURCE_SIZE = 28;

    /** What the pop-up browser is opened for, while its lying strip is being built on this thread. */
    private static final ThreadLocal<aYN> LYING = new ThreadLocal<>();
    /** The lying strip built last. */
    private static volatile WeakReference<cDe> topStrip = new WeakReference<>(null);

    /** Bitwig's strip with the sources stands at the left of the pop-up browser. It can also lie at the top. */
    @Hook(target = cFX.class, method = "ocs()LcDe;", at = At.REPLACE_CALL,
            callOwner = cFU.class, call = "beI(LwV;LaYN;)LcFU;", occurrence = 1, id = "sources-strip")
    public static cFU sourcesStrip(wV session, aYN state) {
        if (state == null || !sourcesOnTop()) return cFU.beI(session, state);
        LYING.set(state);
        try {
            cFU strip = cFU.beI(session, state);
            strip.a_((HLP) null); // its width: Bitwig's is as narrow as its icons
            strip.Gef((HLP) NKg.beI()); // its height: as low as its icons
            topStrip = new WeakReference<>(strip);
            return strip;
        } finally {
            LYING.remove();
        }
    }

    /** The sources in the strip: one after the other in the strip's direction. */
    @Hook(target = cDe.class, method = "beI(LwV;)V", at = At.REPLACE_CALL,
            callOwner = cHd.class, call = "beI(LJy;ILjava/util/function/Consumer;ZLcom/bitwig/base/geom/mLC;)LcHd;", occurrence = 1, id = "sources-direction")
    public static cHd sourcesDirection(Jy session, int size, Consumer choose, boolean big, mLC direction) {
        return LYING.get() == null ? cHd.beI(session, size, choose, big, direction) : cHd.beI(session, SOURCE_SIZE, choose, big, mLC.beI); // horizontal
    }

    /** The strip's parts: the button for all sources and the sources. The standing one also has the arrow that collapses the browser; ours is at the bottom left. */
    @Hook(target = cDe.class, method = "beI(LwV;)V", at = At.REPLACE_CALL,
            callOwner = cDe.class, call = "beI(LcHd;LdBC;)LdwF;", occurrence = 1, id = "sources-parts")
    public static dwF sourcesParts(cDe strip, cHd sources, dBC all) {
        aYN state = LYING.get();
        if (state == null) return strip.beI(sources, all);
        all.a_((HLP) new cjx(SOURCE_SIZE)); // its width
        all.Gef((HLP) new cjx(SOURCE_SIZE)); // its height
        all.beI((double) SOURCE_SIZE / 34); // its icon's scale, as Bitwig sets it for its sizes
        sources.a_((HLP) NKg.beI()); // its width: it would fill the strip
        dXL row = dXL.BBg(0);
        row.unz(0.5f); // centred vertically
        row.IvP(all);
        row.ocs(); // free space at both sides of the sources: they're in the middle
        row.IvP(sources);
        row.ocs();
        row.sCA((long) SOURCE_SIZE); // as wide as the button at the left
        return row;
    }

    /** The arrow that collapses and expands the browser, as Bitwig makes it. */
    private static dBC foldArrow(cDe strip, aYN state) {
        dBC fold = dBC.beI((lIU) state.af()); // on while the browser is expanded
        fold.beI((emV) strip.jl_().iOJ().beI("Rounded fold right/up")); // its style
        fold.a_((HLP) Xyf.sCA); // its width
        fold.Gef((HLP) Xyf.sCA); // its height
        fold.zzi(drf.wLf("browser.collapse.tooltip"));
        cFX.beI(fold.Jej(), strip.ie().j_()); // off while all sources show
        return fold;
    }

    /** The whole pop-up browser: strip, line, everything else, and the collapsed view's buttons. */
    @Hook(target = cFX.class, method = BUILD, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "beI(I[LdwF;)LdXL;", occurrence = 3, id = "sources-place")
    public static dXL sourcesPlace(int spacing, dwF[] parts) {
        cFX browser = PLACING.get();
        PLACING.remove();
        try {
            if (browser != null && parts.length == 4 && onTop(browser) && parts[0] instanceof doV space) {
                boolean shows = parts[1].Afd().getBoolValue(); // Bitwig hides strip and line where there are no sources
                space.GwM(14); // left: the first icon starts where the title's does
                space.kwH(14); // right
                space.JTf(5); // above
                space.fmw(4); // below
                dYZ line = dYZ.IKw(); // a lying line
                line.unz((ekS) browser.mum().MvA()); // its colour, as Bitwig's
                dXL top = dXL.Gef(0, new dwF[] {space, line});
                top.t_(shows);
                aYN state = browser.LUX();
                // collapsed it looks as Bitwig's: the arrow at the bottom left
                dXL left = dXL.unz(0);
                left.ocs(); // the free space
                left.IvP(foldArrow(browser.byf, state));
                doV corner = doV.beI(left, 8, 7, 7, 7);
                dXL all = dXL.beI(spacing, new dwF[] {corner, parts[1], parts[2], parts[3]});
                if (shows) {
                    cFX.beI(top.Afd(), state.af()); // expanded
                    cFX.beI(corner.Afd(), state.af().j_()); // not
                    cFX.beI(parts[1].Afd(), state.af().j_());
                } else corner.t_(false);
                return dXL.Gef(0, new dwF[] {top, all});
            }
        } catch (Throwable t) {
            log("could not place the sources at the top", t);
        }
        return dXL.beI(spacing, parts);
    }

    /** The pop-up browser being built on this thread, until its parts are put together. */
    private static final ThreadLocal<cFX> PLACING = new ThreadLocal<>();

    private static boolean onTop(cFX browser) {
        cDe strip = topStrip.get();
        return strip != null && browser.byf == strip;
    }

    static boolean sourcesOnTop() {
        return setting("sources_on_top", 1) == 1;
    }

    static void saveSourcesOnTop(boolean top) {
        save("sources_on_top", top ? 1 : 0);
    }

    // ---------------------------------------------------------------- the info pane's last line

    /** Bitwig's row with Cancel and OK, as wide as the pane. Ours: Live Preview at the left; in Split and Stack the buttons at the right. */
    @Hook(target = cFX.class, method = "dvk(Z)LdwF;", at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "beI(I[LdwF;)LdXL;", occurrence = 1, id = "stacked-buttons")
    public static dXL buttons(int spacing, dwF[] buttons) {
        if (original()) {
            BUTTONS.remove();
            return dXL.beI(spacing, buttons);
        }
        dXL row = dXL.BBg(6);
        row.unz(0.5f); // centred vertically
        lIU live = livePreview(BUILDING.get());
        dAW check = null;
        if (live != null) {
            check = dAW.PJ3("Live Preview");
            cFX.beI(check.vce(), live); // its state
        }
        BUTTONS.remove();
        cFX browser = BUILDING.get();
        if (browser != null && browser.LUX() != null && onTop(browser)) {
            row.IvP(foldArrow(browser.byf, browser.LUX())); // where it is in the collapsed view
            row.sCA(5L); // Live Preview starts where the title starts
        } else row.sCA(10L); // Live Preview starts where the info starts
        if (check != null) row.IvP(check);
        row.ocs(); // the free space
        if (!infoBelow()) {
            BUTTONS.set(buttons); // they go over the results
            dXL raised = dXL.unz(0);
            raised.IvP(row);
            raised.sCA(3L); // as high as in the stack and split layouts
            return raised;
        }
        for (dwF button : buttons) {
            button.a_((HLP) new cjx(100)); // its width
            row.IvP(button);
        }
        row.sCA(0L); // with the row's spacing: OK ends below the star and the dice
        return row;
    }

    /** The space around that line. */
    @Hook(target = cFX.class, method = "dvk(Z)LdwF;", at = At.REPLACE_CALL,
            callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 1, id = "last-line-space")
    public static doV lastLineSpace(dwF line, int left, int right, int top, int bottom) {
        return doV.beI(line, left, right, top, infoBelow() ? 1 : bottom);
    }

    /** The space around "Select content...": less, so the pane can be low. */
    @Hook(target = cFX.class, method = "BBg(Ljava/lang/String;)LdAc;", at = At.REPLACE_CALL,
            callOwner = doV.class, call = "sCA(LdwF;I)LdoV;", occurrence = 1, id = "hint-space")
    public static doV hintSpace(dwF hint, int space) {
        if (original()) return doV.sCA(hint, space);
        if (hint instanceof edN text) text.Gef(0.5f); // its lines are centred
        hint.a_((HLP) new OwnWidth()); // as wide as its text, so it's centred: it would fill the pane, with the text at the left
        return doV.sCA(hint, 10);
    }

    /** A size rule: what the content prefers, less when there's no room, never more. */
    private static final class OwnWidth implements HLP {
        @Override public long beI(wQ1 content) { return content.Gef(); } // preferred
        @Override public long Gef(wQ1 content) { return content.beI(); } // smallest
        @Override public long sCA(wQ1 content) { return content.Gef(); } // largest: the preferred
    }

    private static lIU livePreview(cFX browser) {
        return browser == null || browser.LUX() == null || browser.LUX().Bqk() == null ? null : browser.LUX().Bqk().gNZ();
    }

    // ---------------------------------------------------------------- the info pane's contents

    /** The method that builds the pane for a result: header, presets button, details, Live Preview. */
    private static final String PANE = "Gef(LKm;)LdXL;";

    private static final ThreadLocal<cFX> PANE_BROWSER = new ThreadLocal<>();
    private static final ThreadLocal<Km> RESULT = new ThreadLocal<>();

    @Hook(target = cFX.class, method = PANE, at = At.ENTRY, id = "pane-starts")
    public static void paneStarts(@This cFX browser, @Arg(0) Km result) {
        PANE_BROWSER.set(browser);
        SPACED.remove();
        RESULT.set(result);
    }

    /** The header's arrows. Split and Stack: "Show Presets" goes before them. */
    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 1, id = "stacked-presets-button")
    public static void headerEnd(dXL header, dwF arrows) {
        cFX browser = PANE_BROWSER.get();
        Km result = RESULT.get();
        PANE_BROWSER.remove();
        RESULT.remove();
        if (original()) { // Bitwig's info pane has the window's whole height: nothing to collapse
            FOLD.clear();
            header.IvP(arrows);
            return;
        }
        if (infoBelow() && browser != null) {
            dAI presets = browser.beI(result);
            presets.a_((HLP) new cjx(225)); // its width
            header.IvP(presets);
        }
        dBz fold = dBz.cdX(); // an icon button
        fold.mEL("Hover Icon button"); // its style
        fold.a_((HLP) new cjx(21)); // its width
        fold.Gef((HLP) new cjx(21)); // its height
        fold.sCA((Runnable) () -> saveInfoCollapsed(!infoCollapsed())); // a click
        dXL end = dXL.BBg(3); // closer than the header's parts: the arrows are below the results' stars
        end.unz(0.5f); // centred vertically
        end.IvP(arrows);
        end.IvP(fold);
        header.IvP(end);
        FOLD = new WeakReference<>(fold);
        showFold();
    }

    // the parts of the info pane shown last that change when it's collapsed
    private static volatile WeakReference<dBz> FOLD = new WeakReference<>(null);
    private static volatile WeakReference<dwF> PRESETS_LINE = new WeakReference<>(null), DETAILS_VIEW = new WeakReference<>(null);

    /** The collapsed info pane's height, in units: its header and last line. */
    static final int COLLAPSED_INFO = 62;

    /** Each layout has its own. */
    static boolean infoCollapsed() {
        return setting("info_collapsed_" + shown, 0) == 1;
    }

    static void saveInfoCollapsed(boolean collapsed) {
        save("info_collapsed_" + shown, collapsed ? 1 : 0);
        try {
            showFold();
            InfoSplitter.layoutInfoAgain();
        } catch (Throwable t) {
            log("could not collapse or expand the info pane", t);
        }
    }

    private static void showFold() {
        boolean collapsed = infoCollapsed();
        dBz fold = FOLD.get();
        if (fold != null) {
            fold.byf(collapsed ? "fold_arrow_up_big.svg" : "fold_arrow_down_big.svg"); // its icon
            fold.scr(collapsed ? "Show info" : "Hide info"); // its tooltip
        }
        dwF presets = PRESETS_LINE.get(), details = DETAILS_VIEW.get();
        if (presets != null) presets.t_(!collapsed && !infoBelow()); // Split and Stack: the button is in the header
        if (details != null) details.t_(!collapsed);
    }

    /** The info pane's scroll view with the details; null: none, or it's Bitwig's own layout. */
    static dwF details() {
        return DETAILS_VIEW.get();
    }

    /** The scroll view with the details. */
    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 4, id = "details-view")
    public static void detailsView(dXL pane, dwF view) {
        if (original()) {
            DETAILS_VIEW.clear();
            pane.IvP(view);
            return;
        }
        DETAILS_VIEW = new WeakReference<>(view);
        view.t_(!infoCollapsed());
        pane.IvP(view);
        InfoSplitter.measureLater(); // another device or sound may need another height
    }

    /** Where the info pane's contents start, in units: its icon is below the list's icons. Bitwig's is 12. */
    private static int infoLeft(int bitwigs) {
        return original() ? bitwigs : 11;
    }

    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 1, id = "header-space")
    public static doV headerSpace(dwF header, int left, int right, int top, int bottom) {
        return doV.beI(header, infoLeft(left), right, top, bottom);
    }

    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 2, id = "presets-space")
    public static doV presetsSpace(dwF button, int left, int right, int top, int bottom) {
        return doV.beI(button, infoLeft(left), right, top, bottom);
    }

    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 3, id = "details-space")
    public static doV detailsSpace(dwF details, int left, int right, int top, int bottom) {
        return doV.beI(details, infoLeft(left), right, top, infoBelow() ? 0 : bottom);
    }

    /** "Show Presets" under the header: hidden when it's in the header. */
    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 3, id = "stacked-no-presets-line")
    public static void presetsLine(dXL pane, dwF button) {
        if (original()) {
            PRESETS_LINE.clear();
            pane.IvP(button);
            return;
        }
        PRESETS_LINE = new WeakReference<>(button);
        button.t_(!infoBelow() && !infoCollapsed());
        pane.IvP(button);
    }

    /** Whether the info pane being built on this thread has its free space above the preview player. */
    private static final ThreadLocal<Boolean> SPACED = new ThreadLocal<>();

    /** The preview player: at the bottom, with the free space above it, so it stays there when the details get higher or lower. */
    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 5, id = "player-at-bottom")
    public static void playerAtBottom(dXL pane, dwF player) {
        if (infoBelow()) {
            pane.ocs(); // the free space
            SPACED.set(true);
        }
        pane.IvP(player);
    }

    /** Live Preview under the details: hidden, it's in the last line. */
    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 6, id = "stacked-no-preview-line")
    public static void previewLine(dXL pane, dwF check) {
        if (!original()) check.t_(false);
        pane.IvP(check);
    }

    /** The gaps above and below that Live Preview. */
    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "sCA(J)LdZl;", occurrence = 1, id = "no-gap-above-preview")
    public static dZl gapAbovePreview(dXL pane, long gap) {
        boolean spaced = SPACED.get() != null;
        SPACED.remove();
        if (original()) return pane.sCA(gap);
        if (infoBelow() && !spaced) return pane.ocs(); // the free space, if any: the header stays at the top and the last line at the bottom
        dZl none = pane.sCA(0L);
        none.t_(false); // hidden: no space between it and its neighbours either
        return none;
    }

    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "sCA(J)LdZl;", occurrence = 2, id = "no-gap-below-preview")
    public static dZl gapBelowPreview(dXL pane, long gap) {
        if (original()) return pane.sCA(gap);
        dZl none = pane.sCA(0L);
        none.t_(false); // hidden: no space between it and its neighbours either
        return none;
    }

    /** The method that builds the details, for both browsers. */
    private static final String DETAILS = "beI(LKm;LJy;LAut;Z)LdXL;";

    /** Where the details being built on this thread go: all of them, those at full width, two columns below, and the table in the left one. In the sidebar layout it's all one column. */
    private record Columns(dXL all, dXL wide, dXL left, dXL right, dXL table, Request of) { }
    /** What the details about to be built on this thread are for. */
    private record Request(Km result, Jy session, Aut preview, boolean sideBrowser) { }
    private static final ThreadLocal<Request> REQUEST = new ThreadLocal<>();
    /** The same when they stay where Bitwig puts them. */
    private static final ThreadLocal<Request> AS_BITWIG = new ThreadLocal<>();
    private static final ThreadLocal<Columns> COLUMNS = new ThreadLocal<>();

    @Hook(target = cFX.class, method = PANE, at = At.REPLACE_CALL,
            callOwner = cFJ.class, call = DETAILS, occurrence = 1, id = "stacked-details")
    public static dXL details(Km result, Jy session, Aut preview, boolean sideBrowser) {
        (original() ? AS_BITWIG : REQUEST).set(new Request(result, session, preview, sideBrowser));
        try {
            return cFJ.beI(result, session, preview, sideBrowser);
        } finally {
            AS_BITWIG.remove();
            REQUEST.remove();
            COLUMNS.remove();
        }
    }

    /** The details' column. Split and Stack: a row of two columns. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "unz(I)LdXL;", occurrence = 1, id = "details-columns")
    public static dXL detailsColumns(int spacing) {
        Request request = REQUEST.get();
        REQUEST.remove();
        if (request == null) return dXL.unz(spacing);
        if (!infoBelow()) {
            dXL column = dXL.unz(spacing);
            COLUMNS.set(new Columns(column, column, column, column, dXL.unz(ROW_GAP), request));
            return column;
        }
        if (broad) return blocks(spacing, request);
        Columns c = new Columns(dXL.unz(2), dXL.unz(spacing), dXL.unz(spacing), dXL.unz(spacing), dXL.unz(ROW_GAP), request);
        dXL row = dXL.BBg(24);
        row.unz(0f); // at the top
        row.beI(c.left, 1f); // equal widths
        row.beI(c.right, 1f);
        c.right.a_((HLP) new Fill()); // the collections alone are narrower than half
        c.all.IvP(c.wide);
        c.all.IvP(row);
        COLUMNS.set(c);
        return c.all;
    }

    /** The space between two blocks of the broad info pane, in units. */
    private static final int BLOCK_GAP = 20;
    /** Whether the details being built on this thread are blocks in one row. Kept with their columns. */
    private static boolean inBlocks(Columns c) {
        return c.left == c.table;
    }

    /** The broad info pane: the description in a line, and below it everything else side by side, each a block with its label above its value. */
    private static dXL blocks(int spacing, Request request) {
        dXL table = dXL.BBg(BLOCK_GAP), right = dXL.BBg(BLOCK_GAP);
        table.unz(0f); // at the top
        right.unz(0f);
        Columns c = new Columns(dXL.unz(2), dXL.unz(spacing), table, right, table, request);
        dXL row = dXL.BBg(BLOCK_GAP);
        row.unz(0f);
        row.IvP(table);
        row.beI(right, 1f); // the location in it gets the rest
        right.a_((HLP) new Fill());
        c.all.IvP(c.wide);
        c.all.IvP(row);
        COLUMNS.set(c);
        return c.all;
    }

    /** A block: a label above its value, not narrower than its neighbours, so the blocks stay where they are from one result to the next. */
    private static dwF block(dwF label, dwF value) {
        dXL column = dXL.unz(3);
        label.beI((JDx) JDx.beI); // at the left
        value.beI((JDx) JDx.beI);
        value.a_((HLP) gJn.beI()); // no wider than its text: some values are buttons
        dqJ line = dqJ.beI(value, true, true); // may be bigger than the value
        line.Gef((HLP) new cjx(21)); // texts and buttons are level
        column.IvP(label);
        column.IvP(line);
        doV block = doV.beI(column, 4, 0, 2, 0); // as the labels "Collections" and "Location"
        block.a_((HLP) new SYP(84, 190)); // its width
        return block;
    }

    /** Whether the table being built on this thread is a row of blocks. */
    private static final ThreadLocal<Boolean> BLOCKS = new ThreadLocal<>();

    /** The table's lines go one below the other; blocks side by side. */
    @Hook(target = cFJ.class, method = "beI(Z[LdwF;)LdXL;", at = At.REPLACE_CALL,
            callOwner = dXx.class, call = "sCA(I)LdXx;", occurrence = 1, id = "table-direction")
    public static dXx tableDirection(int spacing) {
        if (BLOCKS.get() == null) return dXx.sCA(spacing);
        dXx row = dXx.beI(BLOCK_GAP);
        row.unz(0f); // at the top
        return row;
    }

    /** Whether the info pane at full width is so wide that everything goes side by side. */
    private static volatile boolean broad;
    /** The width for that, in units. A sound has fewer blocks. */
    static final int BROAD_FROM = 800, SOUND_BROAD_FROM = 600;

    static boolean broad() {
        return broad;
    }

    /** The info pane's width, at each layout. When it gets broad or no longer is, its contents are built again. */
    static void infoWidth(double units) {
        int from = sound ? SOUND_BROAD_FROM : BROAD_FROM;
        boolean now = units >= (broad ? from - 10 : from);
        if (now == broad || units < 50) return; // or not laid out yet
        broad = now;
        drf.EO().asyncExec(() -> {
            try {
                dwF details = DETAILS_VIEW.get();
                dwF pane = details == null ? null : (dwF) details.oRH(); // its parent
                if (pane != null && pane.oRH() instanceof dYb place) place.fBD(); // the place that follows the selected result
                InfoSplitter.layoutInfoAgain();
            } catch (Throwable t) {
                log("could not rearrange the info pane", t);
            }
        });
    }

    /** The columns, if this is the column of details they stand in for. */
    private static Columns columnsOf(dXL column) {
        Columns c = COLUMNS.get();
        return c != null && c.all == column ? c : null;
    }

    /** The space above a "Location" or "Collections" label being built on this thread, instead of Bitwig's 12 units. */
    private static final ThreadLocal<Integer> LABEL_SPACE = new ThreadLocal<>();

    /** Set while the info pane's table is built on this thread: type, category, vendor and so on. */
    private static final ThreadLocal<Boolean> TABLE = new ThreadLocal<>();
    /** The height of the table's lines, the space between them and the width of their labels, in units. */
    private static final int ROW_HEIGHT = 17, ROW_GAP = 4, LABEL_WIDTH = 84;

    /** A widget built while a value is set. */
    private static <T> dwF with(ThreadLocal<T> setting, T value, Supplier<dwF> widget) {
        setting.set(value);
        try {
            return widget.get();
        } finally {
            setting.remove();
        }
    }

    /** The method that builds a line of the table from its label and its value. */
    private static final String TABLE_LINE = "beI(LdwF;LdwF;Z)LdwF;";

    /** The lines are as high as their texts, which differ: all the same, so they're evenly spaced. */
    @Hook(target = cFJ.class, method = "beI(Ljava/lang/String;Ljava/lang/Object;Z)LdwF;", at = At.REPLACE_CALL,
            callOwner = cFJ.class, call = TABLE_LINE, occurrence = 1, id = "table-line")
    public static dwF tableLine(dwF label, dwF value, boolean sideBySide) {
        if (TABLE.get() != null && BLOCKS.get() != null && sideBySide) return block(label, value);
        dwF line = cFJ.beI(label, value, sideBySide);
        if (TABLE.get() == null || !sideBySide) return line;
        dqJ even = dqJ.beI(line, true, true); // may be bigger than the line
        even.Gef((HLP) new cjx(ROW_HEIGHT));
        return even;
    }

    /** The labels are as wide as their texts need: all the same, so the values start at one place. */
    @Hook(target = cFJ.class, method = TABLE_LINE, at = At.REPLACE_CALL,
            callOwner = dqJ.class, call = "beI(LdwF;ZZ)LdqJ;", occurrence = 1, id = "table-label")
    public static dqJ tableLabel(dwF label, boolean wide, boolean high) {
        dqJ place = dqJ.beI(label, wide, high);
        if (TABLE.get() != null) place.a_((HLP) new cjx(LABEL_WIDTH));
        return place;
    }

    @Hook(target = cFJ.class, method = "beI(Ljava/lang/String;)LdwF;", at = At.REPLACE_CALL,
            callOwner = doV.class, call = "beI(LdwF;IIII)LdoV;", occurrence = 1, id = "label-space")
    public static doV labelSpace(dwF label, int left, int right, int top, int bottom) {
        Integer space = LABEL_SPACE.get();
        return doV.beI(label, left, right, space != null ? space : top, bottom);
    }

    /** Bitwig centres "Last Modified" above its date. Ours is a line like type, category and vendor above it. */
    private static void lastModified(Columns c, dwF bitwigs) {
        try {
            dYb line = dYb.IKw(); // a place whose widget follows a value
            line.beI((dLt) metadata -> metadata instanceof sgH file
                    ? table(inBlocks(c), () -> cFJ.beI("Last Modified", (Object) new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(file.iEE())), true))
                    : dXL.BBg(0));
            cFX.beI(line.MvA(), c.of.result.af()); // the value: the result's metadata
            line.a_((HLP) zfc.beI());
            if (c.of.session != null) cFX.beI(line.Afd(), c.of.session.edx().sCA(rb.sCA)); // shown when Bitwig shows it
            c.table.IvP(line);
        } catch (Throwable t) {
            log("could not build the Last Modified line", t);
            c.left.IvP(bitwigs);
            return;
        }
        doV hidden = doV.sCA(bitwigs, 0);
        hidden.t_(false);
        c.all.IvP(hidden);
    }

    /** The free space after the details. Below two columns: none, so nothing scrolls before it has to. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "ocs()LdZl;", occurrence = 1, id = "details-end")
    public static dZl detailsEnd(dXL column) {
        dZl end = column.ocs();
        if (columnsOf(column) != null && infoBelow()) end.t_(false);
        return end;
    }

    /** Detail 1: description. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 1, id = "details-1")
    public static void details1(dXL column, dwF part) {
        Columns c = columnsOf(column);
        if (c == null) column.IvP(part);
        else c.wide.IvP(part);
    }

    /** The table or a line of it. */
    private static dwF table(boolean blocks, Supplier<dwF> widget) {
        if (!blocks) return with(TABLE, true, widget);
        dwF table = with(BLOCKS, true, () -> with(TABLE, true, widget));
        if (table instanceof cCs tempo) tempo.a_((HLP) new SYP(0, 240)); // a sound's length and tempo: it would fill the pane
        return table;
    }

    /** Detail 2: type, category, vendor and so on. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 2, id = "details-2")
    public static void details2(dXL column, dwF part) {
        Columns c = columnsOf(column);
        if (c == null) column.IvP(part);
        else {
            Request of = c.of;
            if (part instanceof dYb place)
                place.beI((dLt) metadata -> metadata instanceof JHy m ? table(inBlocks(c), () -> cFJ.beI(of.result, m, of.preview, !of.sideBrowser)) : null);
            c.table.IvP(part);
            if (!inBlocks(c)) {
                c.table.a_((HLP) new Least(TABLE_WIDTH)); // in a narrow window the other column gets less than half
                c.left.IvP(c.table);
            }
        }
    }

    /** Detail 3: last modified. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 3, id = "details-3")
    public static void details3(dXL column, dwF part) {
        Columns c = columnsOf(column);
        if (c == null) column.IvP(part);
        else lastModified(c, part);
    }

    /** Detail 4: the sound's waveform. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 4, id = "details-4")
    public static void details4(dXL column, dwF part) {
        Columns c = columnsOf(column);
        if (c == null) column.IvP(part);
        else c.wide.IvP(part);
    }

    /** The location being built on this thread. */
    private static final ThreadLocal<FolderNames> FOLDERS = new ThreadLocal<>();
    /** The location that goes below the collections being built on this thread. */
    private static final ThreadLocal<dwF> LOCATION = new ThreadLocal<>();

    /** Detail 5: location. Split and Stack: below the collections, or with a preview player at full width below both columns. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 5, id = "details-5")
    public static void details5(dXL column, dwF part) {
        LOCATION.remove();
        Columns c = columnsOf(column);
        if (c == null) {
            Request of = AS_BITWIG.get(); // null in the side browser
            if (of != null) nameFolders(of, part, false, false);
            column.IvP(part);
            return;
        }
        nameFolders(c.of, part, false, false);
        if (!infoBelow()) {
            LOCATION.set(part); // below the collections, as in the other layouts
            if (c.of.result.byf() == null) details6End(c);
            return;
        }
        if (c.of.session != null && c.of.preview != null) {
            try {
                uB1 player = c.of.preview.GwM(); // whether the preview player shows
                dwF full = cFJ.beI(c.of.session, c.of.result); // the location once more
                nameFolders(c.of, full, true, inBlocks(c));
                cFX.beI(full.Afd(), player);
                cFX.beI(part.Afd(), new sFY(player)); // not
                c.all.IvP(full);
                c.all.IvP(watchPlayer(c));
            } catch (Throwable t) {
                log("could not place the location at full width", t);
            }
        }
        LOCATION.set(part);
        if (c.of.result.byf() == null) details6End(c); // no collections
    }

    /** Something hidden, only to be told when the preview player shows or hides. */
    private static dwF watchPlayer(Columns c) {
        dYb watch = dYb.IKw();
        watch.t_(false);
        watch.beI((dLt) shows -> {
            checkSound(c.of);
            return dXL.BBg(0);
        });
        cFX.beI(watch.MvA(), c.of.preview.GwM());
        return watch;
    }

    /** The location after the collections. */
    private static void details6End(Columns c) {
        dwF location = LOCATION.get();
        LOCATION.remove();
        if (location == null) return;
        if (inBlocks(c)) c.right.beI(location, 1f);
        else c.right.IvP(location);
    }

    /** A location whose folder names can be as wide as its line. */
    private static void nameFolders(Request of, dwF location, boolean fullWidth, boolean oneLine) {
        Jy session = of.session;
        if (!(location instanceof dYb place) || session == null) return;
        boolean below = infoBelow(); // oneLine: the label is before the path, not above it
        FolderNames folders = new FolderNames(place, fullWidth, oneLine ? LABEL_ASIDE : 0);
        place.beI((dLt) value -> {
            if (!(value instanceof FQ path)) return null;
            checkSound(of);
            return with(FOLDERS, folders.start(), () -> !below ? cFJ.beI(session, path)
                    : with(LABEL_SPACE, oneLine ? 5 : 2, () -> oneLine ? with(ONE_LINE, true, () -> cFJ.beI(session, path)) : cFJ.beI(session, path)));
        });
    }

    /** Set while a location with its label before the path is built on this thread. */
    private static final ThreadLocal<Boolean> ONE_LINE = new ThreadLocal<>();
    /** The width of the label "Location" and the space around it, in units. */
    private static final int LABEL_ASIDE = 84;

    /** A location's label and path, or a package's. */
    @Hook(target = cFJ.class, method = "beI(LJy;LFQ;)LdwF;", at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "Gef(I[LdwF;)LdXL;", occurrence = 1, id = "package-line")
    public static dXL packageLine(int spacing, dwF[] parts) {
        FolderNames folders = FOLDERS.get();
        if (folders != null) folders.isPackage();
        return locationLine(spacing, parts);
    }

    @Hook(target = cFJ.class, method = "beI(LJy;LFQ;)LdwF;", at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "Gef(I[LdwF;)LdXL;", occurrence = 2, id = "location-line")
    public static dXL locationLine(int spacing, dwF[] parts) {
        if (ONE_LINE.get() == null) return dXL.Gef(spacing, parts);
        dXL line = dXL.BBg(8);
        line.unz(0f); // at the top: the label is level with the path's first line
        line.IvP(parts[0]);
        FolderNames folders = FOLDERS.get();
        if (folders != null) folders.holds(parts[1]);
        line.beI(parts[1], 1f); // the rest of the width
        return line;
    }

    /** The width a "Last Modified" line needs, in units: the longest label, the date and the space around them. */
    private static final int TABLE_WIDTH = 192;

    /** A size rule: what the content wants, but not less than a size in units. */
    private record Least(long units) implements HLP {
        @Override public long beI(wQ1 content) { return Math.max(content.beI(units), content.Gef()); } // preferred
        @Override public long Gef(wQ1 content) { return Math.max(content.beI(units), content.beI()); } // smallest
        @Override public long sCA(wQ1 content) { return Math.max(content.beI(units), content.sCA()); } // largest
    }

    /** A size rule: as wide as there is room. */
    private static final class Fill implements HLP {
        @Override public long beI(wQ1 content) { return content.Gef(); } // preferred
        @Override public long Gef(wQ1 content) { return content.beI(); } // smallest
        @Override public long sCA(wQ1 content) { return 1_000_000; } // largest, in pixels
    }

    /** The text of the folder's button being built on this thread, if it's only a part of the name. */
    private static final ThreadLocal<String> PART = new ThreadLocal<>();
    /** The folder whose button was built last on this thread, and the other parts of its name. */
    private static final ThreadLocal<wZ> FOLDER = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> PARTS = new ThreadLocal<>();

    /** A folder of the path: a name longer than a line becomes several buttons, one per line, which all filter by that folder. */
    @Hook(target = cFJ.class, method = "beI(LJy;LFQ;)LdwF;", at = At.REPLACE_CALL,
            callOwner = cFJ.class, call = "beI(LwZ;Z)LdwF;", occurrence = 1, id = "folder-parts")
    public static dwF folderParts(wZ folder, boolean first) {
        FOLDER.remove();
        PARTS.remove();
        FolderNames folders = FOLDERS.get();
        List<String> parts = folders == null ? List.of() : folders.split(folder.BBg()); // its name
        if (parts.size() < 2) return cFJ.beI(folder, first);
        FOLDER.set(folder);
        PARTS.set(parts);
        return folderPart(folder, first, parts.get(0));
    }

    private static dwF folderPart(wZ folder, boolean first, String text) {
        PART.set(text);
        try {
            return cFJ.beI(folder, first);
        } finally {
            PART.remove();
        }
    }

    @Hook(target = cFJ.class, method = "beI(LwZ;Z)LdwF;", at = At.REPLACE_CALL,
            callOwner = dBC.class, call = "gNZ(Ljava/lang/String;)LdBC;", occurrence = 1, id = "folder-text")
    public static dBC folderText(String name) {
        String part = PART.get();
        return dBC.gNZ(part != null ? part : name);
    }

    @Hook(target = cFJ.class, method = "beI(LJy;LFQ;)LdwF;", at = At.REPLACE_CALL,
            callOwner = dYq.class, call = "IvP(LdwF;)V", occurrence = 1, id = "folder-parts-added")
    public static void folderPartsAdded(dYq path, dwF firstPart) {
        path.IvP(firstPart);
        wZ folder = FOLDER.get();
        List<String> parts = PARTS.get();
        FOLDER.remove();
        PARTS.remove();
        if (folder == null || parts == null) return;
        for (String text : parts.subList(1, parts.size())) {
            dwF part = folderPart(folder, false, text);
            part.beI((JDx) JDx.Bqk); // its place in the line, as Bitwig sets it
            path.IvP(part);
        }
    }

    /** A folder's name: Bitwig lets it be 180 units wide. */
    @Hook(target = cFJ.class, method = "beI(LwZ;Z)LdwF;", at = At.REPLACE_CALL,
            callOwner = dBC.class, call = "a_(LHLP;)V", occurrence = 1, id = "folder-width")
    public static void folderWidth(dBC name, HLP bitwigs) {
        FolderNames folders = FOLDERS.get();
        if (folders == null) name.a_(bitwigs); // the side browser
        else folders.add(name);
    }

    /** Detail 6: collections. */
    @Hook(target = cFJ.class, method = DETAILS, at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 6, id = "details-6")
    public static void details6(dXL column, dwF part) {
        Columns c = columnsOf(column);
        if (c == null) column.IvP(part);
        else {
            Jy session = c.of.result.byf();
            if (infoBelow() && part instanceof dYb place && session != null) place.beI((dLt) result -> result instanceof yN item ? with(LABEL_SPACE, 2, () -> cFJ.beI(session.WYl(), item)) : null);
            c.right.IvP(part);
            if (inBlocks(c)) part.a_((HLP) new SYP(140, 220)); // its width
            details6End(c);
        }
    }

    // ---------------------------------------------------------------- the layouts in the right-click menu

    /** The browser whose right-click menu is being built on this thread, if it's the pop-up browser. */
    private static final ThreadLocal<cFX> MENU_OF = new ThreadLocal<>();

    @Hook(target = cDH.class, method = "beI(LdMt;Leqw;)V", at = At.ENTRY, id = "menu-starts")
    public static void menuStarts(@This cDH browser) {
        if (browser instanceof cFX popup) MENU_OF.set(popup);
        else MENU_OF.remove();
    }

    /** Before "Browser Settings", which is a submenu: another one with the layouts. */
    @Hook(target = cDH.class, method = "beI(LdMt;Leqw;)V", at = At.REPLACE_CALL,
            callOwner = dMt.class, call = "beI(Ljava/lang/String;Ljava/lang/String;)LdMt;", occurrence = 1, id = "menu-layouts")
    public static dMt menuLayouts(dMt menu, String name, String icon) {
        cFX browser = MENU_OF.get();
        MENU_OF.remove();
        if (browser != null) {
            try {
                dMt view = menu.beI(NAME + " Layout", "detail_editor/layer_list.svg"); // a submenu and its icon
                for (int i = 0; i < LAYOUTS.length; i++) {
                    int layout = i;
                    m32 no = new m32(); // yes when one of no values is: never
                    lIU chosen = layout == shown ? new sFY(no) : no;
                    view.beI(LAYOUTS[layout], (Runnable) () -> switchLayout(browser, layout), chosen);
                }
                view.fpX(); // a line above the next item
                m32 no = new m32();
                boolean top = onTop(browser);
                view.beI("Sources at the Top", (Runnable) () -> {
                    saveSourcesOnTop(!top);
                    drf.EO().asyncExec(() -> rebuild(browser)); // after the menu has closed
                }, top ? new sFY(no) : no);
                if (customFonts()) {
                    view.fpX(); // a line above the next item
                    if (!original()) titleItems(view, browser); // Bitwig's layout has Bitwig's title
                    searchItem(view);
                }
            } catch (Throwable t) {
                log("could not add the layouts to the menu", t);
            }
        }
        return menu.beI(name, icon);
    }

    private static void switchLayout(cFX browser, int layout) {
        saveLayout(layout);
        if (layout == shown) return;
        drf.EO().asyncExec(() -> { // after the menu has closed
            if (browser.LUX() != null) fitSize(browser.LUX(), layout);
            rebuild(browser);
        });
    }

    /** Puts a new pop-up browser with the chosen layout in the open window. The session stays, and with it what's shown. */
    private static void rebuild(cFX old) {
        try {
            if (!(old.oRH() instanceof cFQ window) || window.unz != old) return; // oRH(): its parent. Closed meanwhile
            cFX browser = cFX.beI(window.BBg.byf().ae_(), window.BBg, (Runnable) window::fBD, (Runnable) window::dYz); // OK and Cancel, as Bitwig does it
            window.unz = browser;
            window.beI((dAc) browser);
            old.iy_(); // thrown away
            browser.qGB().ju_(); // the search field gets the keyboard
        } catch (Throwable t) {
            log("could not switch the layout in the open window", t);
        }
    }

    // ---------------------------------------------------------------- the position on screen

    // Bitwig shows the pop-up browser above or below what it's opened for. Once it's dragged it has a place of its own,
    // which Bitwig forgets when it closes. The next one starts at that place instead.

    /** Whether a pop-up is being dragged. */
    private static boolean dragged;

    /** The frame that places a pop-up is made: with a saved place, it starts as if it had been dragged there. */
    @Hook(target = dtV.class, method = "Gef(LdtS;Ldwe;LdwF;)V", at = At.ENTRY, id = "place-popup")
    public static void place(@This dtV frame, @Arg(0) dtS rules, @Arg(1) dwe window) {
        try {
            if (!(rules instanceof aYO popup)) return; // not the pop-up browser
            fitSize(popup.beI, layout());
            if (!rememberPosition()) return;
            int x = setting("position_x", -1), y = setting("position_y", -1);
            if (x < 0 || y < 0) return; // never dragged
            double scale = window.Lna(); // pixels per unit
            frame.iMb = Math.round(x * scale);              // from the left
            frame.PJ3 = Math.round(y * scale);              // from the bottom or the top
            frame.gNZ = setting("position_from_bottom", 0) == 1;
            frame.ymo = true;                               // has a place of its own
        } catch (Throwable t) {
            log("could not place the pop-up", t);
        }
    }

    @Hook(target = dtX.class, method = "beI(LdLk;)V", at = At.ENTRY, id = "popup-dragged")
    public static void popupDragged(@This dtX drag) {
        dragged = true;
    }

    /** When a pop-up's empty area was last clicked, in nanoseconds; 0: not since the last double-click or drag. */
    private static long lastClick;
    /** The longest time between the clicks of a double-click, in milliseconds. */
    private static final long DOUBLE_CLICK = 700;

    /**
     * Whether this release ends a double-click. Bitwig's own click count often starts again when the hand moves a bit
     * between the clicks, and a bit of movement makes a click a drag, so both are judged here.
     */
    private static boolean doubleClicked(dtX drag) {
        double way = drag.IvP(); // how far the mouse went while pressed, in pixels
        if (dragged && way >= drag.beI.wGt(16L)) { // really dragged
            lastClick = 0;
            return false;
        }
        long now = System.nanoTime(), since = lastClick == 0 ? -1 : (now - lastClick) / 1_000_000;
        boolean second = since >= 0 && since <= DOUBLE_CLICK;
        lastClick = second ? 0 : now;
        return second;
    }

    /** The mouse is released on a pop-up's empty area: after dragging it, its place is saved; a double-click centres it between Bitwig's left and right edge. */
    @Hook(target = dtX.class, method = "beI(LdLg;)V", at = At.ENTRY, id = "popup-dropped")
    public static void popupDropped(@This dtX drag) {
        try {
            dtV frame = drag.beI;
            if (!(frame.sCA instanceof aYO)) return; // not the pop-up browser
            boolean twice = doubleClicked(drag), moved = dragged;
            dragged = false;
            if (!twice && !moved) return;
            if (twice) {
                com.bitwig.base.geom.uXa window = frame.dNa(); // Bitwig's window, in pixels: MgQ = left, unz = width
                put(frame, window.MgQ() + (window.unz() - frame.jTs.rtK()) / 2, frame.jTs.KLw()); // KLw(): its top, which stays
            }
            savePosition(frame);
        } catch (Throwable t) {
            log("could not save the position", t);
        }
    }

    /** Puts a pop-up at a place, in pixels, as if it had been dragged there. */
    private static void put(dtV frame, long left, long top) {
        frame.wGt = left;
        frame.Heb = top;
        frame.ymo = true; // has a place of its own
        frame.scr = true; // which is new
        frame.eAJ(); // lay out again
    }

    /** Saves the place the pop-up was last put at. */
    private static void savePosition(dtV frame) {
        if (!rememberPosition()) return;
        long x = frame.wGt, y = frame.Heb, height = frame.jTs.cBV(), window = frame.dNa().Anf(); // in pixels
        // as Bitwig does: above the lower edge of what it's opened for, its bottom edge stays when its height changes
        boolean fromBottom = frame.BBg != null && y < frame.BBg.Bqk();
        double scale = frame.Lna();
        save("position_x", (int) Math.max(0, Math.round(x / scale)));
        save("position_y", (int) Math.max(0, Math.round((fromBottom ? window - y - height : y) / scale)));
        save("position_from_bottom", fromBottom ? 1 : 0);
    }

    // ---------------------------------------------------------------- resizing from every edge and corner

    // A pop-up with a place of its own keeps its left edge and either its top or its bottom edge, and Bitwig only lets
    // the other two be dragged. Here all four can be: while one is dragged, the opposite one stays.

    /** The frame of the pop-up that's being laid out, if it's the pop-up browser at a place of its own. */
    private static dtV free;
    /** While the left edge is dragged: where the right one stays, in pixels. */
    private static long rightEdge = -1;

    @Hook(target = dtV.class, method = "iK_()V", at = At.ENTRY, id = "popup-layout")
    public static void popupLayout(@This dtV frame) {
        free = frame.sCA instanceof aYO && frame.ymo ? frame : null;
        if (original() && frame.sCA instanceof aYO) FolderNames.fitLater(); // the other layouts do this when their panes are laid out
        if (free != null && rightEdge >= 0) frame.iMb = rightEdge - frame.jTs.Ter(); // Ter(): the width it's getting
    }

    @Hook(target = dtV.class, method = "sCA(JJJJ)V", at = At.REPLACE_CALL,
            callOwner = dYU.class, call = "sCA(LdYP;)V", occurrence = 1, id = "resize-left-right")
    public static void leftAndRight(dYU frame, dYP edge) {
        frame.sCA((dYP) (free != null && free.jTs == frame ? dYP.MgQ : edge)); // MgQ: both
    }

    @Hook(target = dtV.class, method = "UnB()V", at = At.REPLACE_CALL,
            callOwner = dYU.class, call = "sCA(LdZS;)V", occurrence = 1, id = "resize-top")
    public static void topAndBottom(dYU frame, dZS edge) {
        frame.sCA((dZS) (free != null && free.jTs == frame ? dZS.MgQ : edge)); // MgQ: both
    }

    @Hook(target = dtV.class, method = "UnB()V", at = At.REPLACE_CALL,
            callOwner = dYU.class, call = "sCA(LdZS;)V", occurrence = 2, id = "resize-bottom")
    public static void bottomAndTop(dYU frame, dZS edge) {
        topAndBottom(frame, edge);
    }

    /** An edge or corner is pressed: the opposite one is noted. */
    @Hook(target = dYV.class, method = "beI(LdLf;)V", at = At.ENTRY, id = "resize-starts")
    public static void resizeStarts(@This dYV drag) {
        rightEdge = -1;
        dtV frame = free;
        if (frame == null || frame.jTs != drag.sCA) return;
        dYU box = frame.jTs;
        long left = box.um(), top = box.KLw(); // in pixels
        if (drag.MgQ == dYP.Gef) rightEdge = left + box.rtK(); // the left edge is dragged
        else frame.iMb = left;
        if (drag.BBg == dZS.Gef) { // the top edge
            frame.gNZ = true; // placed from the bottom
            frame.PJ3 = frame.dNa().Anf() - top - box.cBV();
        } else if (drag.BBg == dZS.sCA) { // the bottom edge
            frame.gNZ = false; // placed from the top
            frame.PJ3 = top;
        }
    }

    /** The edge is released: placed as if dragged there, and saved. */
    @Hook(target = dYV.class, method = "beI(LdLg;)V", at = At.ENTRY, id = "resize-ends")
    public static void resizeEnds(@This dYV drag) {
        rightEdge = -1;
        dtV frame = free;
        if (frame == null || frame.jTs != drag.sCA) return;
        try {
            put(frame, frame.jTs.um(), frame.jTs.KLw());
            savePosition(frame);
        } catch (Throwable t) {
            log("could not save the position after resizing", t);
        }
    }

    // ---------------------------------------------------------------- the size it has at first

    /** The window's size when the mod is new, in units. After that it's what the user makes it, saved by Bitwig. */
    private static final int WIDTH = 826, HEIGHT = 751;

    /** Up to this difference, in units, two layouts have the same size. */
    private static final int SAME = 6;

    /** Instead of a layout: the size is still Bitwig's, this mod hasn't set one. */
    private static final int UNTOUCHED = -1;

    /**
     * Bitwig keeps one size for each kind of pop-up browser. Here each layout has its own: when the layout changes,
     * the size in use is kept for the old one and exchanged for the new one's.
     */
    private static void fitSize(aYN state, int layout) {
        try {
            String kind = state.Bqk().getClass().getSimpleName(); // what it's opened for
            int before = setting("size_of_" + kind, UNTOUCHED); // whose size is in use
            save("size_of_" + kind, layout);
            if (before == layout) return;
            if (before == UNTOUCHED && layout == BITWIGS) return; // it is Bitwig's
            ZF saved = state.Bqk().Heb();
            int oldWidth = (int) saved.PJ3(), oldHeight = (int) saved.mEL();
            String keep = "size_" + (before == UNTOUCHED ? BITWIGS : before) + "_" + kind, use = "size_" + layout + "_" + kind;
            save(keep + "_w", oldWidth);
            save(keep + "_h", oldHeight);
            int width = setting(use + "_w", 0), height = setting(use + "_h", 0);
            if (width <= 0 || height <= 0) { // the first time in this layout: the default size after Bitwig's, else no change
                boolean fromBitwigs = layout != BITWIGS && (before == UNTOUCHED || before == BITWIGS);
                width = fromBitwigs ? WIDTH : oldWidth;
                height = fromBitwigs ? HEIGHT : oldHeight;
            }
            // nearly the same size wasn't meant to be another one: then nothing moves
            if (Math.abs(width - oldWidth) <= SAME && Math.abs(height - oldHeight) <= SAME) {
                width = oldWidth;
                height = oldHeight;
            }
            saved.BBg(width);
            saved.Bqk(height);
        } catch (Throwable t) {
            log("could not set the size", t);
        }
    }

    static boolean rememberPosition() {
        return setting("remember_position", 1) == 1;
    }

    /** Switching it off also forgets the place. */
    static void saveRememberPosition(boolean remember) {
        save("remember_position", remember ? 1 : 0);
        if (!remember) save("position_x", -1);
    }

    // ---------------------------------------------------------------- the layouts

    /** What the mod is called in Bitwig's menus and Settings. */
    static final String NAME = "Pop-up Browser";

    /** The layouts, as Bitwig's menus and Settings show them. */
    static final String[] LAYOUTS = {"Split", "Stack", "Sidebar", "Bitwig's Default"};
    static final int SPLIT = 0, STACK = 1, SIDEBAR = 2, BITWIGS = 3;

    /** The layout of the pop-up browser opened last. The setting is read when one opens. */
    static volatile int shown;

    static int layout() {
        int layout = setting("layout", SPLIT);
        return layout >= 0 && layout < LAYOUTS.length ? layout : SPLIT;
    }

    static void saveLayout(int layout) {
        save("layout", layout);
    }

    // ---------------------------------------------------------------- settings and log

    /** A saved number; the normal one if there's none. */
    static int setting(String name, int normal) {
        try {
            return MOD.settings().getInt(name, normal);
        } catch (Throwable t) {
            log("could not read " + name, t);
            return normal;
        }
    }

    static void save(String name, int value) {
        try {
            MOD.settings().putInt(name, value);
        } catch (Throwable t) {
            log("could not save " + name, t);
        }
    }

    static void log(String message, Throwable t) {
        MOD.log(message, t);
    }
}
