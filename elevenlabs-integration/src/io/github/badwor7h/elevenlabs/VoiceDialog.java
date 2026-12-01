package io.github.badwor7h.elevenlabs;

import bitwig.obf.SZB; // a colour
import bitwig.obf.dAW; // a checkbox with its title
import bitwig.obf.dBz; // a button (also a frameless clickable text)
import bitwig.obf.dDu; // a dropdown
import bitwig.obf.dOD; // a slider
import bitwig.obf.dVg; // a scroll view
import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.doI; // binds a widget property to a value
import bitwig.obf.doV; // margins and a background around one widget
import bitwig.obf.dvv; // Bitwig's dialog base (OK / Cancel)
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a label
import bitwig.obf.eeb; // Bitwig's search field
import bitwig.obf.egG; // a theme colour
import bitwig.obf.ekS; // a colour a widget can take

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * "ElevenLabs Voice Changer". Left: a voice browser (search, Refresh, a list on a black tile with
 * Name · Language · Type; the chosen voice has the browser's blue selection). Right: the web Voice
 * Changer's settings (model, stability, similarity, style exaggeration, speaker boost, background
 * noise removal), credits left, the clip's length and cost. OK converts.
 */
final class VoiceDialog extends dvv {
    record Choices(ElevenLabs.Voice voice, int model, boolean removeNoise, ElevenLabs.Settings settings, String text, double speed,
                   double cloneStrength, ElevenLabs.Effects effects) {
        Choices withVoiceId(String id) {
            return new Choices(voice.inMyVoices(id), model, removeNoise, settings, text, speed, cloneStrength, effects);
        }
    }

    /** Text to Speech: the same window with a text box, its models and Speed instead of the clip's settings. */
    record TtsSetup(List<ElevenLabs.TtsModel> models, int modelIndex, String text, double speed, double cloneStrength,
                    ElevenLabs.Effects effects) { }

    private final TtsSetup tts;
    private TextValue ttsText;
    private Num speed, clone;
    private dwy lastLeft, lastRight, stabilityLeft, stabilityRight;
    private dwF styleBlock, cloneBlock, speedBlock, boostRow, tagsBlock;
    private bitwig.obf.eeu textField;
    // Text to Speech's audio effects (ElevenLabs' audio_effects), under Speed
    private List<ElevenLabs.Effect> fxList = List.of();
    private Choice fxFilter, fxEnv, fxNoise, fxDistance;
    /** Distance as on ElevenLabs' page: Near, Medium, Far (sent as 0, 0.5, 1; the page's values are unverified). */
    static final String[] DISTANCES = {"Near", "Medium", "Far"};
    static final double[] DISTANCE_VALUES = {0, 0.5, 1};
    static final String FX_NONE = "None";

    /** The voice-changer models: ElevenLabs' list (VoiceChanger.models()), set before the dialog is made. */
    static volatile String[] MODELS = {"Eleven Multilingual v2", "Eleven English v2"};
    static volatile String[] MODEL_IDS = {"eleven_multilingual_sts_v2", "eleven_english_sts_v2"};
    /** Whether each Voice Changer model takes Style and Speaker boost (/v1/models), as for Text to Speech. */
    static volatile boolean[] MODEL_STYLE = {true, true}, MODEL_BOOST = {true, true};

    // Sizes in layout units (1 unit is about 2.3 px)
    static final long NAME_W = 205, LANG_W = 85, TYPE_W = 62, LIST_W = NAME_W + LANG_W + TYPE_W + 10, LIST_H = 430;
    static final long SIDE_W = Filters.width(), PERCENT_W = 38, PLAY_W = 12, LIST_H_MIN = 180, MIN_COL_W = 30, DIVIDER_W = 2, MAIN_H_MIN = 330;
    /** Bitwig's scroll bar is 12 units wide (dUo); the list tile pads 3 on each side. */
    static final long BAR_W = 12, TILE_PAD = 3, ROW_PAD_RIGHT = 2; // doV.beI(w, left, right, top, bottom)
    static final long REFRESH_W = 50, SEARCH_MIN_W = 80;

    private static final String ROW_STYLE = "Hover Icon button"; // Bitwig's frameless, lit-on-hover button

    private List<ElevenLabs.Voice> voices;
    private dXL listColumn;
    private ElevenLabs.Voice chosen;
    private String query = "";
    /** A list row: its box, its three texts, and the voice it shows now. */
    private static final class Slot {
        doV box;
        dBz play;
        bitwig.obf.dXi[] splits;
        dBz[] cells;
        ElevenLabs.Voice voice;
    }

    private final List<Slot> slots = new ArrayList<>();
    private int sortColumn = 0; // a column of My Voices
    private boolean sortDown = false;
    private final dBz[] headers = new dBz[NCOL];
    private final dBz[] arrows = new dBz[NCOL];
    static final long ARROW_W = 12;
    private final Choice model;
    private final Toggle noise;
    private final Toggle boost;
    private final Num stability, similarity, style;
    private final double seconds; // the clip's audio length, NaN when the whole file goes
    private final String fileNote;
    private volatile String credits = "";
    private dwy costLabel;
    private final Toggle showDefault;
    private final Consumer<Choices> onOk;
    private boolean refreshing;
    private dwF rootWidget;
    private boolean columnsSet;   // dragged by the user: kept; otherwise fitted to the longest texts
    private eeb search;
    private bitwig.obf.dXi[] headSplits;
    private boolean syncing;
    private final com.bitwig.flt.document.core.master.CmH project;

    private ekS black, blue, white, grey, quiet, orange;

    VoiceDialog(List<ElevenLabs.Voice> voices, String voiceId, int modelIndex, boolean removeNoise,
                ElevenLabs.Settings settings, double seconds, String fileNote, boolean defaults,
                com.bitwig.flt.document.core.master.CmH project, Consumer<Choices> onOk) {
        this(voices, voiceId, modelIndex, removeNoise, settings, seconds, fileNote, defaults, project, onOk, null);
    }

    VoiceDialog(List<ElevenLabs.Voice> voices, String voiceId, int modelIndex, boolean removeNoise,
                ElevenLabs.Settings settings, double seconds, String fileNote, boolean defaults,
                com.bitwig.flt.document.core.master.CmH project, Consumer<Choices> onOk, TtsSetup tts) {
        super();
        this.tts = tts;
        if (tts != null) topGrowth = growthFor(listHeight()); // before the list and text are built, so nothing jumps
        if (tts != null) {
            this.ttsText = new TextValue(tts.text(), t -> { updateCost(); updateDuration(); Ui.later(this::fitTextHeight); });
            this.speed = new Percent(70, 120, tts.speed() * 100);
            this.clone = new Percent(tts.cloneStrength() * 100);
            ElevenLabs.Effects fx = tts.effects() == null ? ElevenLabs.Effects.NONE : tts.effects();
            this.fxList = VoiceChanger.effects();
            this.fxFilter = new Choice(fxName("filter", fx.filter()));
            this.fxEnv = new Choice(fxName("environment", fx.environment()));
            this.fxNoise = new Choice(fxName("noise", fx.noise()));
            this.fxDistance = new Choice(DISTANCES[fx.distance() < 0.25 ? 0 : fx.distance() < 0.75 ? 1 : 2]);
        }
        this.project = project;
        this.voices = voices;
        for (ElevenLabs.Voice v : voices) if (v.id().equals(voiceId)) chosen = v;
        if (chosen == null && !voices.isEmpty()) chosen = voices.get(0);
        String[] names = modelNames();
        this.model = new Choice(names[modelIndex >= 0 && modelIndex < names.length ? modelIndex : 0]);
        this.model.onChange = () -> { updateCost(); updateDuration(); applyModel(); };
        this.noise = new Toggle(removeNoise);
        this.boost = new Toggle(settings.speakerBoost());
        this.stability = new Percent(settings.stability() * 100);
        this.similarity = new Percent(settings.similarity() * 100);
        this.style = new Percent(settings.style() * 100);
        this.seconds = seconds;
        this.fileNote = fileNote;
        this.showDefault = new Toggle(defaults);
        this.showDefault.onChange = () -> {
            VoiceChanger.STORE.putBoolean("show_default_voices", showDefault.getBoolValue());
            view();
        };
        this.onOk = onOk;
        XhI();
        // Bitwig's dialog gives itself a width rule (lW 250/400/unbounded) but no height rule, so its
        // maximum height is its natural one. A window opens no taller than its content's maximum
        // (dwe.Bqr clamps ly_() to uzt()), so every opening was short (0.6.x). Unbounded height here.
        // Its size as a popup: at least the minimum, opening at the size it had when last closed
        // (or the default), and free to grow. A popup takes its content's preferred size; Bitwig's
        // dialog gives itself a width rule (lW 250/400/unbounded) and no height rule (its natural one).
        // Free to grow when the popup is resized. Its opening size is the list's preferred size
        // (see browser()): a popup lays out at its content's natural size, and a preferred height
        // on the dialog itself was ignored (0.7.0 opened at 600 x 820 asked, shown short).
        Gef(Units.prefer(MAIN_H_MIN, openHeight()));
        H_();
        neH(tts != null ? TextToSpeech.TITLE : VoiceChanger.TITLE);
        Bqd(true);
        Ml2(true);
    }

    private static ekS rgb(String name, int r, int g, int b) {
        try {
            return (ekS) egG.beI(name, SZB.beI(r, g, b));
        } catch (Throwable t) {
            return null;
        }
    }

    /** The theme's colours, read from a widget on screen; fixed colours where the theme has none. */
    private void colours(dwF w) {
        white = rgb("voice chosen", 240, 240, 240);
        grey = rgb("voice", 160, 160, 160);
        quiet = rgb("voice detail", 115, 115, 115);
        try {
            black = (ekS) w.mum().jao(); // the black of Bitwig's button rows and browser lists
        } catch (Throwable t) {
            black = rgb("voice list", 18, 18, 18);
        }
        blue = rgb("voice selection", 61, 100, 137); // the browser's selection blue, measured from its screenshot
        orange = rgb("section title", 239, 128, 51); // the orange of Bitwig's menu category titles
    }

    @Override
    public void sCA(dXL content) {
        try {
            colours(content);
        } catch (Throwable t) {
            VoiceChanger.log("colours failed", t);
        }
        dXL main = dXL.BBg(12);
        main.beI(part("voice list", this::browser), 1f);
        main.IvP(part("settings", this::side));
        if (tts != null) {
            // Text to Speech: above the voice list and the settings, two columns that line up with them:
            // TEXT as wide as VOICES, TAGS as wide as the side panel
            dXL all = dXL.unz(3);
            dXL top = dXL.BBg(12);
            dXL left = dXL.unz(3);
            left.IvP(sectionTitle("Text"));
            left.beI(part("text box", this::textBox), 1f); // grows with the window (0.12.2)
            top.beI(left, 1f);
            tagsBlock = part("tags", this::tags);
            tagsBlock.a_(Units.fixed(SIDE_W));
            top.IvP(tagsBlock);
            // The top is sized by the mod (followResize): a weight on it grew only one part (0.12.2–0.12.7)
            all.IvP(top);
            all.sCA(6L);
            all.IvP(separator());
            all.sCA(GAP);
            all.beI(main, 1f);
            main.Gef(Units.atLeast(MAIN_H_MIN));
            content.Gef(Units.prefer(MAIN_H_MIN, openHeight() + TEXT_H + 40));
            content.beI(all, 1f);
            VoiceChanger.inBackground("credits", this::loadCredits);
            // Before the popup opens, not on the next UI tick: it opened with every setting shown,
            // then dropped the ones the model doesn't take, a visible jump (0.12.4's video)
            applyModel();
            fitTextHeight();
            return;
        }
        // A window is never taller than its content's maximum height: these rows had it at their
        // natural height (0.5–0.6 only resized across). At least the natural height, unbounded above.
        // Preferred heights all the way up: a rule's preferred value is what the popup opens at, and
        // atLeast(330) here made every opening 330 tall (0.6–0.7.0)
        main.Gef(Units.prefer(MAIN_H_MIN, openHeight()));
        content.Gef(Units.prefer(MAIN_H_MIN, openHeight()));
        content.beI(main, 1f);
        VoiceChanger.inBackground("credits", this::loadCredits);
        applyModel(); // Style and Speaker boost for the chosen model, before the popup opens
    }

    /** One half of the window; if building it fails, the error shows in its place (and in the log). */
    private dwF part(String what, java.util.function.Supplier<dwF> build) {
        try {
            return build.get();
        } catch (Throwable t) {
            VoiceChanger.log("building the " + what + " failed", t);
            StackTraceElement at = null;
            for (StackTraceElement e : t.getStackTrace())
                if (e.getClassName().startsWith("io.github.badwor7h")) { at = e; break; }
            dXL col = dXL.unz(2);
            col.IvP(dwy.LYs("The " + what + " failed:"));
            col.IvP(dwy.LYs(String.valueOf(t)));
            if (at != null) col.IvP(dwy.LYs("at " + at.getMethodName() + ":" + at.getLineNumber()));
            return col;
        }
    }

    // ---- left: the voice browser ----

    // ---- left: the voice browser, two lists: My Voices (the account's) and Explore (ElevenLabs' library) ----

    static final int NCOL = 8;
    private static final String[] HEADINGS = {"Name", "Language", "Accent", "Gender", "Type", "Used", "Cloned", "Added"};
    static final int COL_USED = 5, COL_CLONED = 6, COL_ADDED = 7;
    /** Explore: the columns ElevenLabs can sort the whole library by (its sort order for each). */
    static final String[] SERVER_SORT = {null, null, null, null, null, "usage_character_count_1y", "cloned_by_count", "created_date"};
    private boolean explore;
    private final List<ElevenLabs.Voice> exploreVoices = new ArrayList<>();
    private int explorePage, exploreTotal;
    private boolean exploreMore, exploreLoading;
    private volatile int exploreSeq; // the newest Explore request; older answers are dropped
    private Choice modeChoice;
    private dBz loadMore, addButton, openButton;
    private dwF rowMy, rowExplore;
    private int exploreSortColumn = -1; // Explore: -1 is ElevenLabs' trending order
    private boolean exploreSortDown;
    private String serverSort = "trending";
    private final Filters filters = new Filters();
    private dwy exploreCount;
    private double[] shares = new double[NCOL - 1];
    private dwF[] headCells;

    /** My Voices has no usage numbers: Used and Cloned are only shown in Explore. */
    private boolean shown(int col) {
        return explore || (col != COL_USED && col != COL_CLONED);
    } // each divider's share of what is right of the previous one

    private String[] headings() {
        return HEADINGS;
    }

    /** A voice's text in a column. */
    static String cellText(ElevenLabs.Voice v, int col) {
        return switch (col) {
            case 0 -> v.name();
            case 1 -> v.language();
            case 2 -> v.accent();
            case 3 -> v.gender();
            case 4 -> v.type();
            case COL_USED -> compact(v.used());
            case COL_CLONED -> compact(v.cloned());
            default -> v.dateUnix() <= 0 ? "" : java.time.LocalDate.ofInstant(java.time.Instant.ofEpochSecond(v.dateUnix()), java.time.ZoneId.systemDefault()).toString();
        };
    }

    /** 1234567 → "1.2M", 8900 → "8.9K", unknown → "". */
    static String compact(long n) {
        if (n < 0) return "";
        if (n >= 1_000_000) return String.format(java.util.Locale.ROOT, "%.1fM", n / 1e6).replace(".0M", "M");
        if (n >= 10_000) return Math.round(n / 1e3) + "K";
        if (n >= 1_000) return String.format(java.util.Locale.ROOT, "%.1fK", n / 1e3).replace(".0K", "K");
        return String.valueOf(n);
    }

    /** The number a numeric column sorts by (unknown last). */
    static long sortNumber(ElevenLabs.Voice v, int col) {
        return switch (col) {
            case COL_USED -> v.used();
            case COL_CLONED -> v.cloned();
            default -> v.dateUnix();
        };
    }

    private dwF browser() {
        explore = VoiceChanger.STORE.getBoolean("explore", false);
        filters.load();
        loadColumns();
        dXL col = dXL.unz(3);
        col.IvP(sectionTitle("Voices"));

        dXL top = dXL.BBg(4);
        top.unz(0.5f); // centred vertically, as Bitwig's own rows
        search = eeb.beI(new TextValue("", q -> { query = q; filter(); }));
        search.a_(Units.atLeast(SEARCH_MIN_W)); // no maximum: it takes all the width Refresh leaves
        try { search.beI("Search voices"); } catch (Throwable ignored) { } // grey text while empty
        try { search.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { } // the same height as the language search
        top.beI(search, 1f);
        keepFocusOnEnter();
        dBz refresh = dBz.beI("Refresh", this::refresh);
        refresh.a_(Units.fixed(REFRESH_W)); // as wide as its word (natural size still spread it, 0.6.1)
        try { refresh.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { }
        top.IvP(refresh);
        col.IvP(top);

        // My Voices | Explore: Bitwig's own two-way switch (dDc, the grey and orange option buttons of
        // Settings' choice rows, as Framework: Preference Menu Registration builds them); Filters at the right
        dXL modes = dXL.BBg(8);
        modes.unz(0.5f);
        modeChoice = new Choice(explore ? MODES[1] : MODES[0]);
        modeChoice.onChange = () -> setMode(MODES[1].equals(modeChoice.getValue()));
        bitwig.obf.dDc modeSwitch = bitwig.obf.dDc.beI(modeChoice, MODES);
        try { modeSwitch.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { } // standard height
        modeSwitch.a_(Units.atLeast(160)); // as wide as the list below it
        modes.beI(modeSwitch, 1f);
        col.IvP(modes);

        dXL head = dXL.BBg(0);
        dwF[] hs = new dwF[NCOL];
        headCells = hs;
        for (int i = 0; i < NCOL; i++) {
            int col_ = i;
            dBz h = dBz.wLf(headings()[i]);
            try { h.mEL(ROW_STYLE); } catch (Throwable ignored) { }
            try { h.beI(0f); } catch (Throwable ignored) { }
            h.sCA(() -> sortBy(col_));
            headers[i] = h;
            // The sort direction: Bitwig's own small stepper arrow, after the heading's word
            dXL cell = dXL.BBg(0);
            cell.unz(0.5f);
            cell.IvP(h);
            try {
                dBz arrow = dBz.cdX();
                arrow.byf("stepper_arrow_up.svg");
                try { arrow.mEL(ROW_STYLE); } catch (Throwable ignored) { }
                arrow.a_(Units.fixed(ARROW_W));
                arrow.sCA(() -> sortBy(col_));
                arrows[i] = arrow;
                cell.IvP(arrow);
            } catch (Throwable t) {
                VoiceChanger.log("sort arrow failed", t);
            }
            cell.ocs();
            cell.a_(Units.atLeast(MIN_COL_W));
            hs[i] = cell;
        }
        headSplits = columns(hs, true);
        head.beI(headSplits[0], 1f);
        // The heading spans the tile; the rows sit inside its padding, left of the scroll bar. Pad the
        // heading the same so its dividers stand over the rows' dividers (the columns are shares).
        col.IvP(doV.beI(head, (int) TILE_PAD, (int) (TILE_PAD + BAR_W + ROW_PAD_RIGHT), 0, 0)); // left, right, top, bottom

        listColumn = dXL.unz(0);
        dVg scroll = dVg.MgQ(listColumn);
        scroll.wGt(false); // no horizontal scrolling
        scroll.PJ3(true);  // vertical scrolling
        dwF bars = scroll;
        try {
            bars = bitwig.obf.dUr.beI(scroll); // Bitwig's scroll bars around the view (windows dSK)
        } catch (Throwable t) {
            VoiceChanger.log("scroll bars not added", t);
        }
        doV tile = doV.beI(bars, 3, 3, 3, 3);
        try { tile.beI(tile.EO().qJX()); } catch (Throwable t) { VoiceChanger.log("list frame style not set", t); } // rounded, as the preview block's tile (aYu)
        try {
            if (black != null) tile.unz(black); // a black tile, as Bitwig's browser lists
        } catch (Throwable t) {
            VoiceChanger.log("list background not set", t);
        }
        // The list's opening size: as it was last closed, or wide enough for the longest texts, and
        // tall enough for about 20 voices
        long listW = VoiceChanger.STORE.getInt("list_width_8col", 0), listH = listHeight() - topGrowth;
        if (listW < LIST_W) listW = Math.min(LIST_W_MAX, neededListWidth());
        askedListW = listW;
        if (!columnsSet) {
            fitColumns(); // again, now that the list's width is known
            setColumns();
        }
        tile.a_(Units.prefer(LIST_W, listW));
        tile.Gef(Units.prefer(LIST_H_MIN, listH));
        scroll.a_(Units.prefer(LIST_W + PLAY_W, listW - 2 * TILE_PAD));
        scroll.Gef(Units.prefer(LIST_H_MIN, listH - 2 * TILE_PAD));
        listTile = tile;
        VoiceChanger.log("list size asked: " + listW + " x " + listH);
        col.beI(tile, 1f); // the list takes the window's extra height

        // The preview: Bitwig's own preview block (waveform, playhead, play/stop, volume, auto-preview)
        // on the mod's own cue player
        try {
            bitwig.obf.Aut player = Previews.player(project);
            if (player != null) {
                dwF block = bitwig.obf.aYu.beI(player);
                col.IvP(block);
                VoiceChanger.log("preview block: " + block.getClass().getSimpleName());
            }
        } catch (Throwable t) {
            VoiceChanger.log("preview block failed", t);
        }

        // Under the list, one row: at the left what belongs to the list (My Voices' default-voices
        // switch; Explore's count and Load more), at the right what belongs to the chosen voice
        dXL bottom = dXL.BBg(8);
        bottom.unz(0.5f);
        dXL ticks = dXL.BBg(12);
        ticks.unz(0.5f);
        ticks.IvP(dAW.beI("Show ElevenLabs' default voices", showDefault));
        rowMy = ticks;
        bottom.IvP(ticks);
        dXL ex = dXL.BBg(8);
        ex.unz(0.5f);
        exploreCount = quiet("");
        ex.IvP(exploreCount);
        loadMore = button("Load more", () -> loadExplore(false));
        ex.IvP(loadMore);
        rowExplore = ex;
        bottom.IvP(ex);
        bottom.ocs();
        openButton = button("Open on ElevenLabs", this::openChosen);
        tip(openButton, "Opens the chosen voice's page on elevenlabs.io in your browser");
        bottom.IvP(openButton);
        addButton = button("Add to My Voices", this::addChosen);
        tip(addButton, "Saves the chosen Explore voice to your My Voices on ElevenLabs (saved Library voices don't use voice slots)");
        bottom.IvP(addButton);
        col.IvP(bottom);

        applyMode();
        if (explore) {
            // The last Explore page for this same search right away, then the fresh one (the list
            // was empty for about a second on every opening, 0.12.4's video)
            try {
                Object[] cached = VoiceChanger.cachedExplore(exploreSignature());
                if (cached != null) {
                    @SuppressWarnings("unchecked") List<ElevenLabs.Voice> v = (List<ElevenLabs.Voice>) cached[1];
                    exploreVoices.addAll(v);
                    exploreTotal = (int) (long) (Long) cached[0];
                    exploreMore = true;
                    explorePage = 0;
                    view();
                }
            } catch (Throwable t) {
                VoiceChanger.log("explore cache not used", t);
            }
            loadExplore(true);
        }
        VoiceChanger.log("voice list built: " + slots.size() + " rows, " + (explore ? "Explore" : "My Voices"));
        return col;
    }

    static final String[] MODES = {"My Voices", "Explore"};

    private void filtersChanged() {
        filters.save();
        if (explore) loadExplore(true);
        else view();
    }

    private void setMode(boolean ex) {
        if (ex == explore) return;
        explore = ex;
        VoiceChanger.STORE.putBoolean("explore", ex);
        loadColumns();
        setColumns();
        applyMode();
        if (ex && exploreVoices.isEmpty()) loadExplore(true);
    }

    /** Shows what belongs to the current list: tab colours, headings, Explore's controls, the rows. */
    private void applyMode() {
        try {
            rowMy.t_(!explore);
            rowExplore.t_(explore);
        } catch (Throwable t) {
            VoiceChanger.log("mode switch failed", t);
        }
        for (int i = 0; i < NCOL; i++) {
            try { headers[i].BBg(headings()[i]); } catch (Throwable ignored) { }
            try { if (headCells != null) headCells[i].t_(shown(i)); } catch (Throwable ignored) { }
        }
        view();
    }

    /** Explore: the first page again (new search or order), or the next page. ElevenLabs searches. */
    private void loadExplore(boolean fresh) {
        if (!fresh && (exploreLoading || !exploreMore)) return;
        int seq = ++exploreSeq;
        int page = fresh ? 0 : explorePage + 1;
        String q = query, sort = serverSort;
        Map<String, String> f = filters.query();
        java.util.List<String> langs = new java.util.ArrayList<>(filters.languages());
        String signature = exploreSignature();
        exploreLoading = true;
        updateExploreRow();
        VoiceChanger.inBackground("explore", () -> {
            try {
                ElevenLabs.Page p = libraryPage(q, sort, page, f, langs);
                Ui.later(() -> {
                    if (seq != exploreSeq) return; // a newer search is on its way
                    exploreLoading = false;
                    if (fresh) exploreVoices.clear();
                    java.util.Set<String> have = new java.util.HashSet<>();
                    for (ElevenLabs.Voice v : exploreVoices) have.add(v.id());
                    for (ElevenLabs.Voice v : p.voices()) if (have.add(v.id())) exploreVoices.add(v);
                    explorePage = page;
                    exploreMore = p.hasMore();
                    exploreTotal = p.total();
                    if (page == 0) try { VoiceChanger.cacheExplore(signature, p.total(), p.voices()); } catch (Throwable ignored) { }
                    if (explore && !columnsSet) {
                        fitColumns();
                        setColumns();
                    }
                    view();
                    VoiceChanger.log("explore: \"" + q + "\" " + sort + " " + f + " page " + page + ": " + p.voices().size() + " voices, total " + p.total() + ", more " + p.hasMore());
                });
            } catch (Exception e) {
                Ui.later(() -> {
                    if (seq != exploreSeq) return;
                    exploreLoading = false;
                    updateExploreRow();
                });
                VoiceChanger.log("explore failed", e);
                Ui.toast("Couldn't search ElevenLabs' voice library: " + e.getMessage());
            }
        });
    }

    static final int EXPLORE_PAGE = 100;

    /** The search an Explore page answers: the text, the order, the filters and the languages. */
    private String exploreSignature() {
        return query + "|" + serverSort + "|" + new java.util.TreeMap<>(filters.query()) + "|" + filters.languages();
    }

    /**
     * One page of the library. The API filters by one language at a time, so with several chosen
     * languages it asks once per language and interleaves the answers (each in ElevenLabs' order),
     * dropping repeats; there are more pages while any language has more.
     */
    private static ElevenLabs.Page libraryPage(String q, String sort, int page, Map<String, String> f, java.util.List<String> langs) throws java.io.IOException {
        if (langs.isEmpty()) return ElevenLabs.sharedVoices(VoiceChanger.key(), q, sort, page, EXPLORE_PAGE, f);
        int per = langs.size() == 1 ? EXPLORE_PAGE : Math.max(20, EXPLORE_PAGE / langs.size());
        java.util.List<java.util.List<ElevenLabs.Voice>> lists = new java.util.ArrayList<>();
        boolean more = false;
        int total = 0;
        for (String lang : langs) {
            Map<String, String> fl = new java.util.LinkedHashMap<>(f);
            fl.put("language", lang);
            ElevenLabs.Page p = ElevenLabs.sharedVoices(VoiceChanger.key(), q, sort, page, per, fl);
            lists.add(p.voices());
            more |= p.hasMore();
            total += p.total();
        }
        java.util.List<ElevenLabs.Voice> out = new java.util.ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; ; i++) {
            boolean any = false;
            for (java.util.List<ElevenLabs.Voice> l : lists) {
                if (i < l.size()) {
                    any = true;
                    if (seen.add(l.get(i).id())) out.add(l.get(i));
                }
            }
            if (!any) break;
        }
        return new ElevenLabs.Page(out, more, total);
    }

    private void updateExploreRow() {
        try {
            String n = exploreLoading ? "Searching…"
                : exploreVoices.size() + (exploreTotal > exploreVoices.size() ? " of " + String.format("%,d", exploreTotal) : "") + " voices";
            exploreCount.dvk(n);
            loadMore.t_(exploreMore && !exploreLoading);
            addButton.t_(chosen != null && chosen.shared());
            openButton.t_(chosen != null && !chosen.page().isEmpty());
        } catch (Throwable t) {
            VoiceChanger.log("explore row failed", t);
        }
    }

    /** A framed button as wide as its text (a framed button's natural size spread it, 0.9.1). */
    private static dBz button(String text, Runnable run) {
        dBz b = dBz.beI(text, run);
        b.a_(Units.fixed(Math.round(textWidth(text) * UNITS_PER_CHAR) + 24));
        return b;
    }

    /** Open on ElevenLabs: the chosen voice's page in the browser, as Bitwig opens its own links. */
    private void openChosen() {
        ElevenLabs.Voice v = chosen;
        if (v == null || v.page().isEmpty()) return;
        try {
            bitwig.obf.drf.EO().sCA(openButton, v.page());
            VoiceChanger.log("opened " + v.page());
        } catch (Throwable t) {
            VoiceChanger.log("opening the voice's page failed", t);
        }
    }

    /** Add to My Voices: saves the chosen Explore voice to the account, then reloads My Voices. */
    private void addChosen() {
        ElevenLabs.Voice v = chosen;
        if (v == null || !v.shared()) return;
        VoiceChanger.inBackground("add voice", () -> {
            try {
                ElevenLabs.addShared(VoiceChanger.key(), v);
                VoiceChanger.log("added " + v.name() + " to My Voices");
                Ui.toast("Added " + v.name() + " to My Voices");
                List<ElevenLabs.Voice> mine = VoiceChanger.fetchVoices();
                Ui.later(() -> {
                    voices = mine;
                    view();
                });
            } catch (Exception e) {
                VoiceChanger.log("adding a voice failed", e);
                Ui.toast("Couldn't add " + v.name() + ": " + e.getMessage());
            }
        });
    }

    /** The column shares the user dragged to (per list), or shares fitted to the longest texts. */
    private void loadColumns() {
        String saved = VoiceChanger.STORE.get(explore ? "cols_explore" : "cols_my", null);
        columnsSet = false;
        try {
            if (saved != null) {
                String[] p = saved.split(",");
                if (p.length == NCOL - 1) {
                    for (int i = 0; i < p.length; i++) shares[i] = Double.parseDouble(p[i]);
                    hideColumns();
                    columnsSet = true;
                    return;
                }
            }
        } catch (NumberFormatException ignored) { }
        fitColumns();
    }

    /** Zero width for the columns the current list doesn't show. */
    private void hideColumns() {
        for (int i = 0; i < NCOL - 1; i++) if (!shown(i)) shares[i] = 0;
    }

    /** The longest text of each column of the current list (with its heading), in textWidth units plus room. */
    private double[] columnWidths() {
        double[] w = new double[NCOL];
        for (int i = 0; i < NCOL; i++) w[i] = textWidth(headings()[i] + "    "); // and its sort arrow
        for (ElevenLabs.Voice v : explore ? exploreVoices : voices)
            for (int i = 0; i < NCOL; i++) w[i] = Math.max(w[i], textWidth(cellText(v, i)));
        double pad = textWidth("MM"); // the room Bitwig leaves around a text
        for (int i = 0; i < NCOL; i++) w[i] = shown(i) ? w[i] + pad : 0;
        return w;
    }

    /**
     * Each column as wide as its longest text, as a share of the row: the window's width is then
     * spread over the columns in those shares, so a wider window shows more of every column.
     */
    private void fitColumns() {
        double[] w = columnWidths();
        // In layout units, against the list's real width: when everything doesn't fit, Name gives up
        // room first (down to a minimum), then Language, so the short columns stay whole
        double total = 0;
        for (int i = 0; i < NCOL; i++) {
            w[i] *= UNITS_PER_CHAR;
            total += w[i];
        }
        double room = rowWidth();
        if (room > 0 && total > room) {
            double deficit = total - room;
            double[] mins = {NAME_MIN_W, LANG_MIN_W};
            for (int i = 0; i < 2 && deficit > 0; i++) {
                double give = Math.min(deficit, Math.max(0, w[i] - mins[i]));
                w[i] -= give;
                deficit -= give;
            }
        }
        for (int i = 0; i < NCOL - 1; i++) {
            double rest = 0;
            for (int j = i; j < NCOL; j++) rest += w[j];
            shares[i] = w[i] / rest;
        }
        VoiceChanger.log("columns fitted: " + java.util.Arrays.toString(shares));
    }

    /**
     * A text's width in relative units, from typical proportional-font character widths. Only the
     * ratios between columns matter here, so no font has to be loaded (no AWT inside Bitwig).
     */
    static double textWidth(String s) {
        double w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ("iljtfrI.,;:'|!() ".indexOf(c) >= 0) w += 0.30;
            else if ("mwMW".indexOf(c) >= 0) w += 0.85;
            else if (Character.isUpperCase(c) || Character.isDigit(c) || c == '+') w += 0.65;
            else w += 0.53;
        }
        return w;
    }

    /**
     * Enter in a text field runs "Commit text", which ends editing and takes the focus away (0.6.1):
     * editing the search after that needed a click. The search filters as you type, so its Enter
     * keeps the focus and does nothing else (it must still be taken, or it would reach the dialog's OK).
     */
    private void keepFocusOnEnter() {
        Runnable apply = () -> {
            try {
                bitwig.obf.eej editor = search.Iba();
                if (editor == null) {
                    VoiceChanger.log("search Enter: no editor yet");
                    return;
                }
                bitwig.obf.dom commit = bitwig.obf.ees.GwM; // "Commit text"
                for (int guard = 0; guard < 8; guard++) {
                    bitwig.obf.dog old = editor.beI(commit);
                    if (old == null || old == enterAction) break;
                    editor.BBg(old);
                }
                if (editor.beI(commit) != enterAction) {
                    if (enterAction == null) enterAction = bitwig.obf.dog.beI(commit, () -> { });
                    editor.a_(enterAction);
                }
                VoiceChanger.log("search Enter keeps the focus");
            } catch (Throwable t) {
                VoiceChanger.log("search Enter not changed", t);
            }
        };
        apply.run();
        Ui.later(apply); // again once the field is on screen: its own action is added when it starts
    }

    private bitwig.obf.dog enterAction;

    private dwy quiet(String text) {
        dwy l = dwy.LYs(text);
        try {
            if (quiet != null) l.sCA(quiet);
        } catch (Throwable ignored) { }
        return l;
    }

    /** A row: four left-aligned frameless texts on a box that turns blue when its voice is chosen. */
    private dwF newSlot() {
        Slot slot = new Slot();
        dXL r = dXL.BBg(0);
        r.unz(0.5f);
        slot.cells = new dBz[NCOL];
        for (int i = 0; i < NCOL; i++) {
            dBz c = dBz.wLf("");
            slot.cells[i] = c;
            try { c.mEL(ROW_STYLE); } catch (Throwable ignored) { }
            try { c.beI(0f); } catch (Throwable ignored) { } // text at the left, as a Settings label
            c.a_(Units.atLeast(MIN_COL_W));
            c.sCA(() -> { if (slot.voice != null) choose(slot.voice); });
        }
        slot.splits = columns(slot.cells, false);
        r.beI(slot.splits[0], 1f);
        // Right padding = the scroll bar's width too: Bitwig's scroll bar is drawn over the rows, not
        // beside them, so without it the rows were 12 units wider than the heading and every
        // proportional column started a little further right than its heading (0.9.19)
        slot.box = doV.beI(r, 0, (int) (ROW_PAD_RIGHT + BAR_W), 0, 2);
        slots.add(slot);
        return slot.box;
    }

    /** Fills the rows with the current list (My Voices: searched and sorted here; Explore: as ElevenLabs sent it). */
    /**
     * How well a voice's name matches the search, scored as Bitwig's own browser does (its search-word
     * relevance code): names and searches are split into words (punctuation only separates them);
     * each search word counts where it first starts a name word, worth 10 less its distance from its
     * place in the search (at least 1), plus 1 when it comes after the previous word in the name.
     * So "storyteller deep" puts "Storyteller - Deep & Calm" (21) above "Kael - Deep Storyteller" (18).
     */
    static int nameMatch(String name, String query) {
        String[] n = words(name).split(" "), q = words(query).split(" ");
        int score = 0, previous = Integer.MAX_VALUE;
        for (int i = 0; i < q.length; i++) {
            int at = -1;
            for (int j = 0; j < n.length && at < 0; j++) if (!q[i].isEmpty() && n[j].startsWith(q[i])) at = j;
            if (at < 0) continue;
            score += Math.max(1, 10 - Math.abs(at - i));
            if (at > previous) score++;
            previous = at;
        }
        return score;
    }

    private static String words(String s) {
        return s.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    private void view() {
        List<ElevenLabs.Voice> list = new ArrayList<>();
        int sc = explore ? exploreSortColumn : sortColumn;
        boolean down = explore ? exploreSortDown : sortDown;
        if (explore) {
            list.addAll(exploreVoices);
        } else {
            boolean defaults = showDefault.getBoolValue();
            for (ElevenLabs.Voice v : voices)
                if (v.matches(query) && filters.keeps(v) && (defaults || !v.category().equals("premade") || v == chosen)) list.add(v);
        }
        if (sc >= 0) { // the loaded rows, sorted here by the clicked column
            java.util.Comparator<ElevenLabs.Voice> by;
            if (sc >= COL_USED) {
                // numbers: unknown always last
                by = (a, b) -> {
                    long x = sortNumber(a, sc), y = sortNumber(b, sc);
                    boolean ux = x <= 0 && sc == COL_ADDED || x < 0, uy = y <= 0 && sc == COL_ADDED || y < 0;
                    if (ux != uy) return ux ? 1 : -1;
                    return down ? Long.compare(y, x) : Long.compare(x, y);
                };
            } else {
                java.util.Comparator<ElevenLabs.Voice> text = java.util.Comparator.comparing(
                    (ElevenLabs.Voice v) -> cellText(v, sc), String.CASE_INSENSITIVE_ORDER);
                java.util.Comparator<ElevenLabs.Voice> dir = down ? text.reversed() : text;
                by = (a, b) -> {
                    boolean ea = cellText(a, sc).isEmpty(), eb = cellText(b, sc).isEmpty();
                    if (ea != eb) return ea ? 1 : -1; // empty always last
                    return dir.compare(a, b);
                };
            }
            by = by.thenComparing(ElevenLabs.Voice::name, String.CASE_INSENSITIVE_ORDER);
            list.sort(by);
        }
        else if (!query.isBlank()) {
            // No column sort: names that match the search best first. ElevenLabs ranks Explore by
            // trend, not by the name, so a voice named exactly as typed sat 26th (1.0.6)
            list.sort(java.util.Comparator.comparingInt((ElevenLabs.Voice v) -> -nameMatch(v.name(), query))); // stable: ties keep ElevenLabs' order
        }
        while (slots.size() < list.size()) {
            try {
                listColumn.IvP(newSlot());
            } catch (Throwable t) {
                VoiceChanger.log("adding a row failed", t);
                break;
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            ElevenLabs.Voice v = i < list.size() ? list.get(i) : null;
            slot.voice = v;
            try {
                if (v != null) {
                    for (int c = 0; c < NCOL; c++) {
                        slot.cells[c].BBg(shown(c) ? cellText(v, c) : "");
                        slot.cells[c].t_(shown(c));
                    }
                    // The voice's description (ElevenLabs'), on hover over its name
                    slot.cells[0].zzi(wrapTip(v.description().isEmpty() ? v.name() : v.description()));
                }
                slot.box.t_(v != null);
            } catch (Throwable t) {
                VoiceChanger.log("row update failed", t);
            }
            paint(slot);
        }
        for (int i = 0; i < NCOL; i++) {
            try {
                if (arrows[i] != null) {
                    boolean on = i == sc;
                    arrows[i].t_(on);
                    if (on) arrows[i].byf(down ? "stepper_arrow_down.svg" : "stepper_arrow_up.svg");
                }
            } catch (Throwable ignored) { }
        }
        if (rowExplore != null) updateExploreRow();
        VoiceChanger.log("list: " + (explore ? "Explore" : "My Voices") + ", search \"" + query + "\": " + list.size() + " voices");
    }

    /**
     * The columns as Bitwig's splitters, nested (as Pre-5 Side Browser's pane): each divider sets its
     * column's share of what is right of the previous divider; the last column takes the rest. The
     * heading's dividers are draggable; every row's follow them.
     */
    private bitwig.obf.dXi[] columns(dwF[] cells, boolean heading) {
        bitwig.obf.dXi[] sp = new bitwig.obf.dXi[NCOL - 1];
        dwF right = cells[NCOL - 1];
        for (int i = NCOL - 2; i >= 0; i--) {
            sp[i] = bitwig.obf.dXi.beI(com.bitwig.base.geom.mLC.beI, cells[i], right);
            // (int): with a long, Java picked dXi.beI(double) (the position) and unz(double) (a getter),
            // so the divider kept Bitwig's default width in every version before 0.9.4
            sp[i].beI((int) DIVIDER_W);          // the divider's own room
            sp[i].unz((int) DIVIDER_W);          // and its width while hovered or dragged
            sp[i].beI(bitwig.obf.dXg.sCA);       // SPLITTER_SETS_FIRST_PROPORTION: columns grow with the window
            sp[i].sCA(shares[i]);
            right = sp[i];
        }
        if (heading) {
            for (int i = 0; i < NCOL - 1; i++) {
                int which = i;
                sp[i].PJ3(event -> columnMoved(which, sp[which]));
            }
        }
        return sp;
    }

    /** A heading divider moved: keep the share (per list), move every row's divider with it. */
    private void columnMoved(int which, bitwig.obf.dXi split) {
        if (syncing) return;
        syncing = true;
        try {
            if (!shown(which)) return;
            double p = Math.max(0.05, Math.min(0.95, split.VsA()));
            shares[which] = p;
            columnsSet = true;
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < shares.length; i++) b.append(i == 0 ? "" : ",").append(shares[i]);
            VoiceChanger.STORE.put(explore ? "cols_explore" : "cols_my", b.toString());
            for (Slot slot : slots) {
                if (slot.splits != null) slot.splits[which].sCA(p);
            }
        } catch (Throwable t) {
            VoiceChanger.log("column resize failed", t);
        } finally {
            syncing = false;
        }
    }

    /** Puts every row's and the heading's dividers at the current shares. */
    private void setColumns() {
        syncing = true;
        try {
            for (int i = 0; i < NCOL - 1; i++) {
                if (headSplits != null) headSplits[i].sCA(shares[i]);
                for (Slot slot : slots) if (slot.splits != null) slot.splits[i].sCA(shares[i]);
            }
        } catch (Throwable t) {
            VoiceChanger.log("columns not set", t);
        } finally {
            syncing = false;
        }
    }

    /**
     * A click on a heading sorts the list by that column; a second click reverses it. In Explore,
     * Used, Cloned and Added first ask ElevenLabs for the whole library in that order (most first),
     * then the loaded rows are sorted here like the other columns.
     */
    private void sortBy(int column) {
        if (explore) {
            boolean same = column == exploreSortColumn;
            exploreSortDown = same ? !exploreSortDown : column >= COL_USED; // numbers: most first
            exploreSortColumn = column;
            String server = SERVER_SORT[column];
            if (server != null && !same && !server.equals(serverSort)) {
                serverSort = server;
                loadExplore(true);
            }
            view();
            return;
        }
        if (column == sortColumn) sortDown = !sortDown;
        else {
            sortColumn = column;
            sortDown = column >= COL_USED; // numbers: most first
        }
        view();
    }

    private void paint(Slot slot) {
        boolean on = slot.voice != null && slot.voice == chosen;
        try {
            ekS bg = on ? blue : black;
            if (bg != null) slot.box.unz(bg);
        } catch (Throwable t) {
            VoiceChanger.log("row background failed", t);
        }
        for (int i = 0; i < NCOL; i++) {
            try {
                ekS c = on ? white : (i == 0 ? grey : quiet);
                if (c != null) slot.cells[i].sCA(c);
            } catch (Throwable ignored) { }
        }
    }

    private void choose(ElevenLabs.Voice v) {
        boolean changed = v != chosen;
        chosen = v;
        for (Slot slot : slots) paint(slot);
        if (rowExplore != null) updateExploreRow();
        if (changed) { updateCost(); applyModel(); }
        if (changed && v != null) Previews.load(v); // into the preview block; it plays if its auto-preview is on
    }

    /** The search changed: My Voices filters at once; Explore asks ElevenLabs after a short pause. */
    private void filter() {
        if (!explore) {
            view();
            return;
        }
        int seq = ++typing;
        Thread t = new Thread(() -> {
            try { Thread.sleep(SEARCH_PAUSE_MS); } catch (InterruptedException ignored) { }
            if (seq == typing) Ui.later(() -> { if (explore) loadExplore(true); });
        }, "voice-changer-search");
        t.setDaemon(true);
        t.start();
    }

    private volatile int typing;
    static final long SEARCH_PAUSE_MS = 400;

    private void refresh() {
        if (explore) {
            loadExplore(true);
            loadCreditsLater();
            return;
        }
        if (refreshing) return;
        refreshing = true;
        Ui.toast("Getting your ElevenLabs voices…");
        VoiceChanger.inBackground("refresh", () -> {
            try {
                List<ElevenLabs.Voice> fresh = VoiceChanger.fetchVoices();
                Ui.later(() -> {
                    refreshing = false;
                    String id = chosen == null ? "" : chosen.id();
                    voices = fresh;
                    if (!columnsSet) {
                        fitColumns();
                        setColumns();
                    }
                    if (chosen == null || !chosen.shared()) {
                        chosen = null;
                        for (ElevenLabs.Voice v : fresh) if (v.id().equals(id)) chosen = v;
                        if (chosen == null && !fresh.isEmpty()) chosen = fresh.get(0);
                    }
                    view();
                    Ui.toast("Voice list updated: " + VoiceChanger.countText(fresh));
                    VoiceChanger.log("refresh: " + fresh.size() + " voices");
                });
            } catch (Exception e) {
                refreshing = false;
                VoiceChanger.log("voice list refresh failed", e);
                Ui.toast("Couldn't get the voice list: " + e.getMessage());
            }
        });
        loadCreditsLater();
    }

    // ---- right: the web Voice Changer's settings ----

    // Hover texts: ElevenLabs' own descriptions of these settings (API reference, voice settings),
    // shortened
    static final String TIP_MODEL = "The speech-to-speech model. Multilingual v2 works in many languages; English v2 is for English only.";
    static final String TIP_STABILITY = "How stable the voice is and how much each take varies. Lower values give a broader emotional range; higher values can sound monotonous, with limited emotion.";
    static final String TIP_SIMILARITY = "How closely the result should stick to the chosen voice. If your recording is poor, a high value can also copy its artifacts and noise.";
    static final String TIP_STYLE = "Amplifies the style of the original speaker. It can make the result a little less stable and takes longer; ElevenLabs recommends keeping it at 0.";
    static final String TIP_BOOST = "Boosts the similarity to the original speaker. It takes slightly more processing, so the conversion is a little slower.";
    static final String TIP_NOISE = "Removes the background noise from your audio with ElevenLabs' audio isolation before the voice is changed.";

    /** Gaps in the settings column: at least {@code GAP}, growing to {@code GAP_MAX} with the window. */
    static final long GAP = 10, GAP_MAX = 40;
    /** Between the settings (Model, the sliders, Effects): tighter than GAP as the column grew (0.12.3). */
    static final long SET_GAP = 5;

    private dwF side() {
        dXL col = dXL.unz(3); // the same spacing as the left column, so both search fields line up
        // The voice list's filters at the top, always shown (Explore's; gender, age and quality also
        // filter My Voices); the conversion settings at the bottom, above the cost line and OK
        col.IvP(sectionTitle("Filters"));
        filters.listBackground = black;
        col.beI(filters.panel(this::filtersChanged, SIDE_W), 1f); // its language list takes the free height
        col.sCA(6L);
        col.IvP(separator()); // under the section, as Settings' sections
        col.sCA(GAP);
        col.IvP(sectionTitle("Settings"));
        col.IvP(tipped(dwy.LYs("Model"), tts != null ? TIP_TTS_MODEL : TIP_MODEL));
        dDu models = dDu.beI(model, modelNames());
        models.a_(Units.fixed(SIDE_W));
        try { models.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { } // standard height
        col.IvP(models);
        col.sCA(SET_GAP);
        col.IvP(slider("Stability", "More variable", "More stable", stability, 50, TIP_STABILITY));
        stabilityLeft = lastLeft;
        stabilityRight = lastRight;
        col.sCA(SET_GAP);
        col.IvP(slider("Similarity", "Low", "High", similarity, 75, TIP_SIMILARITY));
        col.sCA(SET_GAP);
        // Text to Speech shows the settings the chosen model takes, as ElevenLabs' web page does
        // (applyModel): each block carries its own gap, so a hidden one leaves no gap behind
        styleBlock = withGap(slider("Style Exaggeration", "None", "Exaggerated", style, 0, TIP_STYLE));
        col.IvP(styleBlock);
        if (tts != null) {
            cloneBlock = withGap(slider("Clone strength", "Low", "High", clone, 0, TIP_CLONE));
            col.IvP(cloneBlock);
            speedBlock = withGap(slider("Speed", "Slower", "Faster", speed, 100, TIP_SPEED));
            col.IvP(speedBlock);
            effects(col);
        }
        boostRow = tipped(dAW.beI("Speaker boost", boost), TIP_BOOST);
        col.IvP(boostRow);
        if (tts == null) {
            col.sCA(SET_GAP);
            col.IvP(tipped(dAW.beI("Remove Background Noise", noise), TIP_NOISE));
        }
        col.sCA(6L);
        col.IvP(separator()); // under the section
        col.sCA(GAP);

        // The info line in the web Voice Changer's words: credits remaining at the left (its hover
        // text says the cost), total duration at the right
        // Two lines: the cost and credits together don't fit beside the duration in the side panel
        dXL info = dXL.BBg(0);
        info.unz(0.5f);
        durationLabel = quiet(durationText());
        info.IvP(durationLabel);
        info.ocs();
        col.IvP(info);
        dXL credit = dXL.BBg(0);
        credit.unz(0.5f);
        costLabel = quiet(creditsText());
        tip(costLabel, costTip());
        credit.IvP(costLabel);
        credit.ocs();
        col.IvP(credit);
        col.sCA(6L);
        dXL buttons = dXL.BBg(6);
        buttons.unz(0.5f);
        dBz cancel = dBz.beI("Cancel", (Runnable) this::BCC);
        dBz ok = dBz.beI("OK", (Runnable) this::ke_);
        buttons.beI(cancel, 1f);
        buttons.beI(ok, 1f);
        col.IvP(buttons);
        col.a_(Units.fixed(SIDE_W));
        return col;
    }

    /**
     * A widget at its natural width with its hover text. Bitwig puts a tooltip by the hovered widget's
     * bounds; a label in a column is as wide as the column, so its tooltip opened far right of the
     * pointer (0.6.2). In a row with a stretch after it, the widget is only as wide as its text.
     */
    /** A widget with a tooltip, in a row only as wide as the widget (no stretch after it). */
    static dwF tight(dwF w, String text) {
        dXL inner = dXL.BBg(0);
        inner.unz(0.5f);
        inner.IvP(w);
        tip(inner, text);
        tip(w, text);
        return inner;
    }

    static dwF tipped(dwF w, String text) {
        // The tooltip on a row holding only the widget: a plain label (dwy) shows no tooltip of its
        // own (0.9.x: the slider titles' never showed), a row does
        dXL inner = dXL.BBg(0);
        inner.unz(0.5f);
        inner.IvP(w);
        tip(inner, text);
        tip(w, text);
        dXL row = dXL.BBg(0);
        row.unz(0.5f);
        row.IvP(inner);
        row.ocs();
        return row;
    }

    /** Bitwig's separator line (dYZ) across a column, muted like Settings' section lines. */
    static dwF separator() {
        try {
            bitwig.obf.dYZ line = bitwig.obf.dYZ.beI(bitwig.obf.egG.beI("section line", new bitwig.obf.SZB(1f, 1f, 1f, 0.09f)));
            // Translucent white: a little lighter than the panel whether the window is focused or not
            // (a fixed grey 58 was darker than the focused panel and nearly invisible unfocused)
            line.BBg = com.bitwig.base.geom.mLC.Gef; // across a column, as dYZ.IKw()
            return line;
        } catch (Throwable t) {
            VoiceChanger.log("separator failed", t);
            return dXL.BBg(0);
        }
    }

    /** A section title as Bitwig's menus show categories (GRANULAR, SPECTRAL…): orange capitals. */
    dwF sectionTitle(String text) {
        // As Bitwig builds its category titles (boD): a dwC label, the "Uppercase header" font and
        // the theme's orange (egM.fBD()); a plain dwy label drew the bold font as regular (0.9.6–0.9.7)
        // Not boD's dwC: that is Bitwig's VERTICAL text label (its orientation is mLC.Gef, its widget
        // class "vertical_text_label_widget"), which drew the titles sideways in 0.9.8-0.9.10
        dwy l = dwy.LYs(text.toUpperCase(java.util.Locale.ROOT));
        sectionLabels.add(l);
        sectionStyle(l);
        try { l.Gef(bitwig.obf.zfc.beI()); } catch (Throwable ignored) { }
        try { l.Bqk(0f); } catch (Throwable ignored) { }
        dXL row = dXL.BBg(0);
        row.unz(0.5f);
        row.IvP(l);
        row.ocs();
        return row;
    }

    private final List<dwy> sectionLabels = new ArrayList<>();

    /**
     * Bitwig's "Uppercase header" font (bold, 10.25; it has no getter in ehe, so by name). Set again
     * once the popup is open: before that the label's fonts are the defaults, whose bold face drew
     * regular (0.9.6 "Bold" looked thin next to the Stretch menu's GRANULAR).
     */
    private void sectionStyle(dwy l) {
        try {
            bitwig.obf.ehb f = l.jl_().jao().beI("Uppercase header");
            if (f == null) f = l.jl_().jao().scr();
            // The cast picks the public font SETTER dvS.beI(eld), as boD calls it. Without it the call
            // compiled to dvR.beI(ehb), a protected font-CHANGED handler, so no font was ever set and
            // every title drew in the default regular font (0.9.6-0.9.11)
            l.beI((bitwig.obf.eld) f);
        } catch (Throwable t) {
            VoiceChanger.log("section font not set", t);
        }
        try {
            // A direct colour (dvS.sCA(SZB), the label's own colour field). The theme's orange
            // (jl_().Q1().fBD()) drew white on a plain label in 0.9.11-0.9.12
            l.sCA(SZB.beI(239, 128, 51));
        } catch (Throwable t) {
            try { if (orange != null) l.sCA(orange); } catch (Throwable ignored) { }
        }
    }

    /** The hover text of a widget (Bitwig's tooltip). */
    /** Longest tooltip line, in characters. */
    static final int TIP_LINE_MAX = 48;

    /**
     * Breaks a tooltip into even lines of at most TIP_LINE_MAX characters.
     * Bitwig wraps long tooltips itself, but its box keeps the full wrap width,
     * so the words moved to the next line leave blank space at the right.
     * Even lines, each shorter than Bitwig's wrap width, avoid that.
     */
    static String wrapTip(String text) {
        if (text == null) return "";
        StringBuilder out = new StringBuilder();
        for (String para : text.split("\n")) {
            if (out.length() > 0) out.append('\n');
            String t = para.trim().replaceAll("\\s+", " ");
            if (t.length() <= TIP_LINE_MAX) { out.append(t); continue; }
            int lines = (t.length() + TIP_LINE_MAX - 1) / TIP_LINE_MAX;
            int target = Math.min(TIP_LINE_MAX, (t.length() + lines - 1) / lines + 4);
            int len = 0;
            for (String word : t.split(" ")) {
                if (len > 0 && len + 1 + word.length() > target) { out.append('\n'); len = 0; }
                else if (len > 0) { out.append(' '); len++; }
                out.append(word);
                len += word.length();
            }
        }
        return out.toString();
    }

    static void tip(dwF w, String text) {
        try {
            w.zzi(wrapTip(text));
        } catch (Throwable t) {
            VoiceChanger.log("tooltip not set", t);
        }
    }

    /** One line: the clip's length, its cost and the credits left. */
    private long creditsLeft = -1;

    private void updateCost() {
        try {
            if (costLabel != null) {
                costLabel.dvk(creditsText());
                tip(costLabel, costTip());
            }
        } catch (Throwable t) {
            VoiceChanger.log("cost line not updated", t);
        }
    }

    /** "Costs 50 credits · 85,514 credits remaining" (the web's words; the cost shown, not only in the hover text). */
    private String creditsText() {
        String cost = tts != null || Double.isFinite(seconds) ? String.format("Costs %,d credits", cost()) : "Costs depend on the file's length";
        return creditsLeft < 0 ? cost : cost + String.format(" · %,d credits remaining", creditsLeft);
    }

    /** "0:02 total duration" (the part of the clip that is sent). */
    private String durationText() {
        if (tts != null) {
            int max = maxChars();
            return String.format("%,d characters", characters()) + (max > 0 ? String.format(" of %,d", max) : "");
        }
        if (!Double.isFinite(seconds)) return fileNote;
        long s = Math.round(seconds);
        return (clipCount > 1 ? clipCount + " clips · " : "") + String.format("%d:%02d total duration", s / 60, s % 60);
    }

    /** The web's hover text for the credits: what this conversion costs and how cost is counted. */
    private String costTip() {
        String cost = tts != null || Double.isFinite(seconds) ? String.format("Costs %,d credits.", cost()) : "Costs depend on the file's length.";
        String left = creditsLeft < 0 ? "" : String.format(" You have %,d credits left.", creditsLeft);
        String rate = "";
        if (chosen != null && chosen.multiplier() != 1)
            rate = String.format(java.util.Locale.ROOT, "\n\n%s's rate multiplier: ×%s", chosen.name(), trim(chosen.multiplier()));
        if (chosen != null && chosen.fiatRate() > 0)
            rate += String.format(java.util.Locale.ROOT, "\nIts owner's rate: $%s per 1,000 credits", trim(chosen.fiatRate()));
        return cost + left + rate + (tts != null
            ? "\n\nCost is based on the number of characters, selected model, and voice's rate multiplier."
            : "\n\nCost is based on length of the audio, selected model, and voice's rate multiplier.");
    }

    private static String trim(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    /** The conversion's credits: the audio's length × the chosen voice's rate multiplier. */
    private long cost() {
        double m = chosen == null ? 1 : chosen.multiplier();
        if (tts != null) {
            ElevenLabs.TtsModel tm = tts.models().get(modelIndex());
            return Math.round(characters() * tm.costPerChar() * m);
        }
        return Math.round((baseCredits >= 0 ? baseCredits : Audio.credits(seconds)) * m);
    }

    // ---- Text to Speech ----

    static final String TIP_TTS_MODEL = "The text-to-speech model. ElevenLabs lists them; their cost per character and the longest text differ.";
    static final String TIP_SPEED = "Adjusts the speed of the voice. 100% is the default speed; lower values slow the speech down, higher values speed it up.";

    private String[] modelNames() {
        if (tts == null) return MODELS;
        String[] n = new String[tts.models().size()];
        for (int i = 0; i < n.length; i++) n[i] = tts.models().get(i).name();
        return n;
    }

    private int modelIndex() {
        String[] n = modelNames();
        for (int i = 0; i < n.length; i++) if (n[i].equals(model.getValue())) return i;
        return 0;
    }

    private int characters() {
        return ttsText == null ? 0 : String.valueOf(ttsText.getValue()).strip().length();
    }

    private int maxChars() {
        return tts == null ? 0 : tts.models().get(modelIndex()).maxChars();
    }

    private void updateDuration() {
        try { if (durationLabel != null) durationLabel.dvk(durationText()); } catch (Throwable ignored) { }
    }

    /** The text to speak: Bitwig's multi-line text input (edN) on a black rounded tile, as the lists. */
    private dwF textBox() {
        try {
            // eeu: Bitwig's multi-line text FIELD (it wraps the editor edN, as eey wraps the one-line
            // editor, and takes clicks, focus and typing). A bare edN took no clicks or typing (0.11.0–0.11.2)
            bitwig.obf.eeu box;
            try {
                box = TagField.of(ttsText, () -> String.valueOf(ttsText.getValue())); // tints the [tags]
            } catch (Throwable t) {
                VoiceChanger.log("tag field failed, plain field", t);
                box = bitwig.obf.eeu.beI(ttsText);
            }
            textField = box;
            Ui.later(this::fitTextHeight);
            box.a_(Units.atLeast(100));
            box.Gef(Units.fixed(TEXT_H));
            doV tile = doV.beI(box, 4, 4, 4, 4);
            try { tile.beI(tile.EO().qJX()); } catch (Throwable ignored) { }
            try { if (black != null) tile.unz(black); } catch (Throwable ignored) { }
            tile.a_(Units.atLeast(100));
            return tile;
        } catch (Throwable t) {
            VoiceChanger.log("text box failed", t);
            bitwig.obf.eey line = bitwig.obf.eey.Gef(ttsText); // a one-line field rather than none
            line.a_(Units.atLeast(100));
            return line;
        }
    }

    static final long TEXT_H = 4 * 13 + 10; // at least 4 lines; a taller window gives it more (1.0.6)
    /** ElevenLabs' own tooltip (from a screenshot of the web page). */
    static final String TIP_CLONE = "Sets how much the model follows the voice's recordings.\n"
        + "• Low: more versatile across content, but may lose some of the voice's unique nuances.\n"
        + "• High: closest to the voice's recordings, quirks included.\n\n"
        + "Only available for Professional Voice Clones.";

    /**
     * ElevenLabs' suggested audio tags (Eleven v3 and v4), as its Text to Speech page lists them. A
     * click adds the tag at the end of the text; tags are written in square brackets in the text.
     */
    static final String[][] TAGS = {
        {"Emotion", "weak", "angry", "bored", "menacing", "playful", "tired", "excited"},
        {"Vocalizations", "clears throat", "coughing", "chuckling", "sighing", "sniffling", "yawning", "laughing",
            "sharp exhale", "scoffing", "humming", "panting", "gasping"},
        {"Delivery", "whispering", "singing", "slowly", "softly", "pause", "voice breaking"},
        {"Character", "sleepy drowsy voice", "witch voice", "drunken voice"},
        {"Sound effects", "keyboard typing", "echoing", "knocking on door", "bell ringing", "phone ringing", "dog barking",
            "crowd cheering", "applause", "rain falling"},
    };
    static final long TAG_GAP = 2;
    static final String TIP_TAGS = "Audio tags steer how a line is said: Eleven v3 and v4 read words in square brackets as directions. A click adds the tag at the text cursor; you can also type your own.";

    /**
     * The tags, always shown (collapsible until 0.11.16): the section title "TAGS" level with "TEXT",
     * then the groups on a black rounded scroll tile exactly as tall as the text box beside it.
     */
    private dwF tags() {
        dXL outer = dXL.unz(3); // as the TEXT column: title, 3 units, tile
        dXL col = dXL.unz(0); // rows close together
        outer.IvP(tight(sectionTitle("Tags"), TIP_TAGS));
        long rowMax = SIDE_W - 2 * TILE_PAD - BAR_W - 8;
        for (String[] group : TAGS) {
            // the group's name on its own line, moved right by the tag buttons' own inner padding,
            // so the names and the tags' text start at the same x (0.11.16 had the tags further right)
            col.IvP(doV.beI(dwy.LYs(group[0]), (int) TAG_TEXT_INSET, 0, 0, 0));
            dXL row = null;
            long used = 0;
            for (int i = 1; i < group.length; i++) {
                String tag = "[" + group[i] + "]";
                long w = Math.round(textWidth(tag) * UNITS_PER_CHAR * TAG_FONT_SCALE) + 4;
                if (row == null || used + w > rowMax) {
                    if (row != null) row.ocs(); // the tags at the left, the rest of the row empty
                    row = dXL.BBg((int) TAG_GAP);
                    row.unz(0.5f);
                    col.IvP(row);
                    used = 0;
                }
                dBz b = tagButton(tag);
                b.a_(Units.fixed(w));
                row.IvP(b);
                used += w + TAG_GAP;
            }
            if (row != null) row.ocs();
            col.sCA(4L);
        }
        col.a_(Units.prefer(60, rowMax));
        bitwig.obf.dVg scroll = bitwig.obf.dVg.MgQ(doV.beI(col, 4, 4, 4, 4));
        scroll.wGt(false);
        scroll.PJ3(true);
        scroll.a_(Units.prefer(60, SIDE_W - 2 * TILE_PAD - BAR_W));
        scroll.Gef(Units.fixed(TEXT_H + 8 - 2 * TILE_PAD));
        dwF bars = scroll;
        try { bars = bitwig.obf.dUr.beI(scroll); } catch (Throwable t) { VoiceChanger.log("tag scroll bars not added", t); }
        doV tile = doV.beI(bars, (int) TILE_PAD, (int) TILE_PAD, (int) TILE_PAD, (int) TILE_PAD);
        try { tile.beI(tile.EO().qJX()); } catch (Throwable ignored) { }
        try { if (black != null) tile.unz(black); } catch (Throwable ignored) { }
        tagsBox = tile;
        tagsScroll = scroll;
        outer.beI(tile, 1f); // as tall as the text tile beside it, growing with it
        return outer;
    }

    /** How far a tag button's text sits right of its left edge (measured on a screenshot, 0.11.16). */
    static final long TAG_TEXT_INSET = 5;

    private doV tagsBox;
    private bitwig.obf.dVg tagsScroll;

    /** Small text a little narrower than the list's: Bitwig's "Small" font measured about 0.85 of it (estimate). */
    static final double TAG_FONT_SCALE = 1.0; // the regular font now (0.85 was for Small)

    /**
     * A tag as quiet small text that lights up under the pointer, not a framed button: Bitwig's
     * frameless text button (dBz.wLf) in its "Borderless button" style (a background on hover, as
     * the toolbar's text buttons), in the Small font. The plain "Hover Icon button" style didn't
     * change on hover (the API key's link, 0.6.5).
     */
    private dBz tagButton(String tag) {
        dBz b = dBz.wLf(tag);
        try { b.mEL(ROW_STYLE); } catch (Throwable t) { VoiceChanger.log("tag style not set", t); } // "Hover Icon button"
        // the regular font, as the rest of the window (Small until 0.11.11)
        b.sCA((Runnable) () -> addTag(tag));
        return b;
    }


    /**
     * Puts a tag where the text cursor is (replacing a selection), as typing it would: the field's
     * editor (eeu.MvA(), an eeC) inserts text at its cursor with m_(String); iPK() is the selection's
     * start (the cursor). A space goes before it when the character before isn't one. If that fails,
     * the tag goes at the end.
     */
    private void addTag(String tag) {
        String t = String.valueOf(ttsText.getValue());
        try {
            if (textField != null) {
                bitwig.obf.edN ed = textField.MvA();
                int at = Math.max(0, Math.min(t.length(), ed.iPK()));
                boolean spaceBefore = at > 0 && !Character.isWhitespace(t.charAt(at - 1));
                boolean spaceAfter = at >= t.length() || !Character.isWhitespace(t.charAt(at));
                ed.m_((spaceBefore ? " " : "") + tag + (spaceAfter ? " " : ""));
                // Back to the text: a click on a tag gives the keyboard to the tag's button, so
                // shortcuts (Cmd+A, Cmd+C…) and typing went nowhere until the text was clicked again.
                // dwF.ju_() takes the focus, as Bitwig's own text popup (dMz) does for its editor.
                try { ed.ju_(); } catch (Throwable f) { VoiceChanger.log("text focus not restored", f); }
                VoiceChanger.log("tag " + tag + " at " + at);
                return;
            }
        } catch (Throwable e) {
            VoiceChanger.log("tag not inserted at the cursor", e);
        }
        String sep = t.isEmpty() || t.endsWith(" ") || t.endsWith("\n") ? "" : " ";
        ttsText.setFromMod(t + sep + tag + " ");
    }

    /** One line of the text box, in units (measured on a screenshot: about 13). */
    static final long TEXT_LINE_H = 13, TEXT_H_MAX = 20 * 13 + 10; // past 20 lines the field scrolls (eeu has its own scroll view)

    /**
     * The text box grows with its text: the preferred height is the number of lines (the editor's own
     * count, wrapped lines included: edN.UnB(), or the line breaks) times a line, never below the
     * default and at most TEXT_H_MAX; the voice list below gives up the room.
     */
    private void fitTextHeight() {
        if (textField == null) return;
        try {
            String t = String.valueOf(ttsText.getValue());
            int lines = t.split("\n", -1).length;
            try { lines = Math.max(lines, textField.MvA().UnB()); } catch (Throwable ignored) { }
            long h = Math.max(TEXT_H, Math.min(TEXT_H_MAX, lines * TEXT_LINE_H + 10));
            if (h != textHeight || topGrowth != appliedGrowth) {
                textHeight = h;
                appliedGrowth = topGrowth;
                // Its lines, plus its share of what the window grew since it opened (followResize)
                long g = h + topGrowth;
                // At least its lines, up to its share: a fixed g raised the window's minimum with every
                // bit of growth until the window couldn't move (1.0.2–1.0.4's log)
                textField.Gef(Units.upTo(h, g));
                if (tagsScroll != null) tagsScroll.Gef(Units.upTo(h + 8 - 2 * TILE_PAD, g + 8 - 2 * TILE_PAD)); // the tags: the text tile's height
            }
        } catch (Throwable e) {
            VoiceChanger.log("text box height not fitted", e);
        }
    }

    private long textHeight = -1;
    /** Extra height the text box and tags got from a taller window, and what was last applied. */
    private long topGrowth, appliedGrowth;
    /** The top's share of the window's height at opening: its share of any growth too. */
    /**
     * The text box and tags take TEXT_SHARE of the height the voice list and they share above the
     * list's minimum, so they grow and shrink together with the window. Measured from the
     * opening height (0.12.8–1.0.1), the text never grew: the window opens about as tall as the
     * screen allows, so it could only shrink, and the text was already at its 7-line minimum.
     */
    static final double TEXT_SHARE = 0.12;

    private static long growthFor(long shared) {
        return Math.max(0, Math.round(TEXT_SHARE * (shared - LIST_H_MIN)));
    }
    private volatile boolean closed;

    /**
     * The popup tells nothing when it's resized, so its height is checked 10 times a second while it
     * is open: when it changed, the text box and tags get their share of the growth since opening
     * (TEXT_SHARE of what they share with the voice list), the lists the rest. So all of them
     * grow and shrink together (0.12.8).
     */
    private void followResize() {
        VoiceChanger.background("resize", () -> {
            while (!closed) {
                try { Thread.sleep(100); } catch (InterruptedException e) { return; }
                Ui.later(() -> {
                    try {
                        // The voice list's height (the dialog's own gPa doesn't follow the popup):
                        // with what the text box already has, the height the two share
                        if (listTile == null) return;
                        long h = listTile.gPa();
                        if (h <= 0) return;
                        long grow = growthFor(h + appliedGrowth);
                        if (Math.abs(grow - topGrowth) >= 2) {
                            VoiceChanger.log("resize: list " + h + ", text +" + grow);
                            topGrowth = grow;
                            fitTextHeight();
                        }
                    } catch (Throwable t) {
                        closed = true;
                        VoiceChanger.log("resize follow stopped", t);
                    }
                });
            }
        });
    }

    /**
     * The audio effects, as on ElevenLabs' Text to Speech page, under Speed: an "Effects" tick, then
     * (while it's on) Filter, Distance, Space and Noise as one-line rows (title, then the dropdown).
     */
    private void effects(dXL col) {
        // A tick, as Speaker boost (the only fold in the window until 1.0.0): off sets every effect to None
        Toggle on = new Toggle(!chosenEffects().none());
        col.IvP(tipped(dAW.beI("Effects", on), TIP_FX));
        dXL body = dXL.unz(0);
        body.sCA(2L);
        body.IvP(fxRow("Filter", fxFilter, fxNames("filter"), TIP_FX_FILTER));
        body.sCA(SET_GAP);
        body.IvP(fxRow("Distance", fxDistance, DISTANCES, TIP_FX_DISTANCE));
        body.sCA(SET_GAP);
        body.IvP(fxRow("Space", fxEnv, fxNames("environment"), TIP_FX_ENV));
        body.sCA(SET_GAP);
        body.IvP(fxRow("Noise", fxNoise, fxNames("noise"), TIP_FX_NOISE));
        body.sCA(SET_GAP);
        body.t_(on.getBoolValue());
        col.IvP(body);
        on.onChange = () -> {
            boolean now = on.getBoolValue();
            if (!now) {
                fxFilter.setValue(FX_NONE);
                fxDistance.setValue(DISTANCES[0]);
                fxEnv.setValue(FX_NONE);
                fxNoise.setValue(FX_NONE);
            }
            body.t_(now);
        };
    }

    /** "Title   [dropdown]" on one line, the dropdown taking the rest of the width. */
    private dwF fxRow(String title, Choice value, String[] names, String tooltip) {
        dXL row = dXL.BBg(10);
        row.unz(0.5f);
        row.IvP(tight(dwy.LYs(title), tooltip));
        dDu menu = dDu.beI(value, names);
        try { menu.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { }
        row.beI(menu, 1f);
        row.a_(Units.fixed(SIDE_W));
        return row;
    }


    private String[] fxNames(String kind) {
        List<String> n = new ArrayList<>();
        n.add(FX_NONE);
        for (ElevenLabs.Effect e : fxList) if (e.kind().equals(kind)) n.add(e.name());
        return n.toArray(new String[0]);
    }

    private String fxName(String kind, String id) {
        if (id != null) for (ElevenLabs.Effect e : fxList) if (e.kind().equals(kind) && e.id().equals(id)) return e.name();
        return FX_NONE;
    }

    private String fxId(String kind, Choice c) {
        String name = String.valueOf(c.getValue());
        for (ElevenLabs.Effect e : fxList) if (e.kind().equals(kind) && e.name().equals(name)) return e.id();
        return null;
    }

    private ElevenLabs.Effects chosenEffects() {
        if (fxFilter == null) return ElevenLabs.Effects.NONE;
        int d = java.util.Arrays.asList(DISTANCES).indexOf(String.valueOf(fxDistance.getValue()));
        return new ElevenLabs.Effects(fxId("filter", fxFilter), DISTANCE_VALUES[Math.max(0, d)], fxId("environment", fxEnv),
            fxId("noise", fxNoise));
    }

    static final String TIP_FX_FILTER = "A filter preset that colours the voice, such as a phone line or an old radio.";
    static final String TIP_FX_DISTANCE = "How far the speaker sounds from the microphone. Further away rolls off the lows and highs and, with an environment, moves the balance toward the reverb.";
    static final String TIP_FX_ENV = "A reverb space for the voice, such as a small room or a hall. Rendered in stereo, with a tail of a few seconds after the speech.";
    static final String TIP_FX_NOISE = "A background sound looped under the voice, such as a café or keyboard typing.";
    static final String TIP_FX = "Effects ElevenLabs applies to the speech: a filter, the distance from the microphone, a space and a background noise. They don't change the cost.";

    /** A block with the gap after it, so hiding the block hides its gap too. */
    private static dwF withGap(dwF block) {
        dXL c = dXL.unz(0);
        c.IvP(block);
        c.sCA(SET_GAP);
        return c;
    }

    /**
     * The settings the chosen text-to-speech model takes, as ElevenLabs' page shows them: Style and
     * Speaker boost when /v1/models says the model can use them; Clone strength for Eleven v4 (its
     * docs: for professional voice clones fine-tuned for v4); Stability's ends "Creative"/"Robust"
     * for v3 and v4, as their page, "More variable"/"More stable" otherwise.
     */
    private void applyModel() {
        if (tts == null) {
            // Voice Changer: Style and Speaker boost only for the models that take them (0.12.5)
            try {
                int mi = modelIndex();
                boolean[] st = MODEL_STYLE, bo = MODEL_BOOST;
                if (styleBlock != null) styleBlock.t_(mi >= st.length || st[mi]);
                if (boostRow != null) boostRow.t_(mi >= bo.length || bo[mi]);
            } catch (Throwable t) {
                VoiceChanger.log("model settings not applied", t);
            }
            return;
        }
        try {
            ElevenLabs.TtsModel m = tts.models().get(modelIndex());
            boolean expressive = m.v3() || m.v4();
            if (styleBlock != null) styleBlock.t_(m.style());
            if (boostRow != null) boostRow.t_(m.boost());
            // Clone strength: Eleven v4 with a Professional Voice Clone only, as the web page says
            if (cloneBlock != null) cloneBlock.t_(m.v4() && chosen != null && "professional".equals(chosen.category()));
            if (speedBlock != null) speedBlock.t_(true);
            if (tagsBlock != null) tagsBlock.t_(expressive); // audio tags: Eleven v3 and v4
            if (stabilityLeft != null) stabilityLeft.dvk(expressive ? "Creative" : "More variable");
            if (stabilityRight != null) stabilityRight.dvk(expressive ? "Robust" : "More stable");
        } catch (Throwable t) {
            VoiceChanger.log("model settings not applied", t);
        }
    }

    private int clipCount = 1;
    private long baseCredits = -1;

    /** Several clips: how many, and their credits added up (each rounded on its own). Before open(). */
    void clips(int count, long credits) {
        clipCount = count;
        baseCredits = count > 1 ? credits : -1;
        // The side panel is built when the dialog is made, before this is called: update its lines
        try { if (durationLabel != null) durationLabel.dvk(durationText()); } catch (Throwable ignored) { }
        try { updateCost(); } catch (Throwable ignored) { }
    }

    private dwy durationLabel;

    /**
     * Bitwig's own OK and Cancel are built into a row that is never shown: the dialog needs them to
     * exist (an empty override, 0.4.1, opened it empty), but Cancel and OK sit under the cost line.
     * Hiding the real row hid the content too (0.4.2–0.4.3); the per-button setters didn't hide them (0.4.5).
     */
    @Override
    public void beI(dXL buttons) {
        super.beI(dXL.BBg(0));
    }

    /** A titled slider from 0 to 1 with its two end words, as on the web. */
    private dwF slider(String title, String left, String right, Num value, double defaultValue, String tooltip) {
        dXL block = dXL.unz(1);
        block.IvP(tipped(dwy.LYs(title), tooltip));
        // The end words carry the same tooltip, each on its own word (a tooltip is placed by the
        // hovered widget's bounds, so one across the whole row would show at its far right)
        dXL ends = dXL.BBg(0);
        ends.unz(0.5f);
        lastLeft = quiet(left);
        lastRight = quiet(right);
        ends.IvP(tight(lastLeft, tooltip));
        ends.ocs();
        ends.IvP(tight(lastRight, tooltip));
        block.IvP(ends);
        try {
            // As Framework: Preference Menu Registration builds Bitwig's slider (the Contrast rows)
            dOD bar = dOD.IKw();
            bar.fmw(false); // not whole steps
            bar.nhI(value.min); // its range: a percentage (Speed: 70–120)
            bar.IvP(value.max);
            bar.mYH(false);
            bar.iMb(false);
            doI.beI(bar.FyV(), value); // bind its position and value
            doI.beI(bar.HOV(), value);
            bar.f_(value);
            // Double-click: back to ElevenLabs' default. A "set to default" listener (dPs.zzi(NVD),
            // the XnJ list) comes before typing a value in dPw's double-click action; the white
            // field beside the bar is for typing
            try {
                bar.zzi((bitwig.obf.NVD) e -> value.setDoubleValue(defaultValue));
            } catch (Throwable t) {
                VoiceChanger.log("slider reset not added", t);
            }
            doV frame = doV.sCA(bar, 2);
            try {
                frame.beI(bar.EO().rw3().BBg()); // the theme's frame colours
                frame.unz((ekS) bar.mum().jao());
            } catch (Throwable t) {
                VoiceChanger.log("slider frame style not applied", t);
            }
            frame.Gef(bitwig.obf.Xyf.Gef);          // its height: Bitwig's standard, as in Settings
            // The value beside it in a white number field, as Settings' Contrast rows (35, 0, 100)
            bitwig.obf.dPn field = bitwig.obf.dPn.beI(value);
            try {
                field.af(false);
                field.f_(value);
            } catch (Throwable t) {
                VoiceChanger.log("number field style not applied", t);
            }
            try {
                field.MgQ(new Percent.Format(value.min, value.max).jD_()); // "55%"
            } catch (Throwable t) {
                VoiceChanger.log("percent format not applied", t);
            }
            field.a_(Units.fixed(PERCENT_W));
            field.Gef(bitwig.obf.Xyf.Gef);
            dXL line = dXL.BBg(3);
            line.unz(0.5f);
            line.beI(frame, 1f);
            line.IvP(field);
            line.a_(Units.fixed(SIDE_W));
            block.IvP(line);
        } catch (Throwable t) {
            VoiceChanger.log("slider " + title + " failed", t);
            block.IvP(quiet(String.format("%.2f", value.get())));
        }
        return block;
    }

    private void loadCreditsLater() {
        VoiceChanger.inBackground("credits", this::loadCredits);
    }

    private void loadCredits() {
        long left;
        try {
            left = ElevenLabs.creditsLeft(VoiceChanger.key());
        } catch (Exception e) {
            VoiceChanger.log("credits failed", e);
            left = -1;
        }
        creditsLeft = left;
        Ui.later(() -> {
            try {
                if (costLabel != null) {
                    costLabel.dvk(creditsText());
                    tip(costLabel, costTip());
                }
            } catch (Throwable e) {
                VoiceChanger.log("credits label not updated", e);
            }
        });
    }

    /** Kept by Cancel (null: Cancel keeps nothing). */
    Consumer<Choices> onRemember;

    private Choices currentChoices() {
        ElevenLabs.Settings s = new ElevenLabs.Settings(Math.round(stability.get()) / 100.0, Math.round(similarity.get()) / 100.0,
            Math.round(style.get()) / 100.0, boost.getBoolValue());
        String text = tts == null ? "" : String.valueOf(ttsText.getValue()).strip();
        return new Choices(chosen, modelIndex(), noise.getBoolValue(), s, text, tts == null ? 1 : Math.round(speed.get()) / 100.0,
            tts == null ? 0 : Math.round(clone.get()) / 100.0, tts == null ? null : chosenEffects());
    }

    @Override
    public void ke_() {
        Choices c = null;
        try {
            int mi = modelIndex();
            ElevenLabs.Settings s = new ElevenLabs.Settings(Math.round(stability.get()) / 100.0, Math.round(similarity.get()) / 100.0,
                Math.round(style.get()) / 100.0, boost.getBoolValue());
            String text = tts == null ? "" : String.valueOf(ttsText.getValue()).strip();
            if (tts != null && text.isEmpty()) {
                Ui.toast("Type the text to speak first");
                return;
            }
            if (tts != null && maxChars() > 0 && text.length() > maxChars()) {
                Ui.toast(String.format("%s takes up to %,d characters; this text has %,d", model.getValue(), maxChars(), text.length()));
                return;
            }
            if (chosen != null) c = currentChoices();
        } catch (Throwable t) {
            VoiceChanger.log("reading the dialog failed", t);
        }
        closed = true;
        rememberSize();
        stopPreview();
        super.ke_();
        if (c != null) onOk.accept(c);
        else Ui.toast("Choose a voice first");
    }

    /**
     * Opens as a window of its own (as All Lanes View's window: Bitwig's dialog shown with the
     * own-window placement aEv.beI), resizable, at the size and place it had last time.
     */
    void open(Object clicked) {
        dwF w = clicked instanceof dwF d ? d : null;
        if (w != null) {
            for (int guard = 0; guard < 200; guard++) {
                dwF up;
                try {
                    up = w.oRH();
                } catch (Throwable t) {
                    break;
                }
                if (up == null) break;
                w = up;
            }
        }
        rootWidget = w;
        // A popup (rather than a separate window: it keeps the focus on what's being edited,
        // and Bitwig's own window frame for dialogs glitched and jumped to full screen, 0.6.9)
        MgQ(w);
        VoiceChanger.log("opened as a popup");
        if (tts != null) followResize();
        Ui.later(() -> {
            for (dwy l : sectionLabels) sectionStyle(l);
            try {
                if (!sectionLabels.isEmpty()) VoiceChanger.log("section font: " + sectionLabels.get(0).fxI());
            } catch (Throwable ignored) { }
        });
    }

    @Override
    public void BCC() { // Cancel
        // Cancel keeps the choices too (model, voice, settings, text), as a closed window should
        // open as it was left; only OK makes speech (1.0.3)
        try { if (onRemember != null && chosen != null) onRemember.accept(currentChoices()); } catch (Throwable t) { VoiceChanger.log("choices not kept", t); }
        closed = true;
        rememberSize();
        stopPreview();
        super.BCC();
    }

    /** The list's default height, and its widest default width, in layout units. */
    static final long LIST_H_DEFAULT = 560, TTS_LIST_H_DEFAULT = 380, LIST_W_MAX = 1500;
    /** Layout units per textWidth() unit: measured on a screenshot (a 16.3 name was 174 units). */
    static final double UNITS_PER_CHAR = 11;
    private doV listTile;

    /** The list's opening height: as last closed, or the default. */
    private long listHeight() {
        // Text to Speech keeps its own: the list plus the text box's share of the height (sizeKey)
        long h = VoiceChanger.STORE.getInt(sizeKey(), 0);
        // Text to Speech opens shorter by default: with its text and tags on top it otherwise opens at
        // about the screen's height and can't grow (1.0.2)
        return h < LIST_H_MIN ? (tts != null ? TTS_LIST_H_DEFAULT : LIST_H_DEFAULT) : h;
    }

    /** The whole content's opening height: the list and what's above and below it. */
    private long openHeight() {
        return listHeight() + AROUND_LIST_H;
    }

    /** Search row, heading, preview block and the checkbox row, in layout units (approximate). */
    static final long AROUND_LIST_H = 185; // with the My Voices | Explore row

    static final double NAME_MIN_W = 160, LANG_MIN_W = 110;

    /** The rows' width in layout units: the list as laid out, else the width it opens at. */
    private double rowWidth() {
        long w = 0;
        try { if (listTile != null) w = listTile.iAR(); } catch (Throwable ignored) { }
        if (w <= 0) w = askedListW;
        return w - 2 * TILE_PAD - BAR_W - ROW_PAD_RIGHT - (NCOL - 1) * DIVIDER_W;
    }

    private long askedListW;

    /** The list width that shows every name, language and type whole. */
    private long neededListWidth() {
        double total = 0;
        for (double x : columnWidths()) total += x * UNITS_PER_CHAR;
        return Math.round(total) + (NCOL - 1) * DIVIDER_W + BAR_W + 2 * TILE_PAD + ROW_PAD_RIGHT;
    }

    /** Keeps the popup's size (layout units) for the next opening. */
    private String sizeKey() {
        return tts != null ? "tts_list_height_2" : "list_height"; // _2: drops the near-screen-high size 1.0.2 kept
    }

    private void rememberSize() {
        try {
            if (listTile == null) return;
            long w = listTile.iAR(), h = listTile.gPa();
            if (w < LIST_W / 2 || h < LIST_H_MIN / 2) return; // not laid out
            VoiceChanger.STORE.putInt("list_width_8col", (int) w);
            VoiceChanger.STORE.putInt(sizeKey(), (int) (h + appliedGrowth));
            VoiceChanger.log("list size kept: " + w + " x " + h + " (dialog " + iAR() + " x " + gPa() + ")"
                + (textField != null ? ", text box " + textField.gPa() + " high (fitted " + textHeight + ")" : ""));
        } catch (Throwable t) {
            VoiceChanger.log("popup size not kept", t);
        }
    }

    /**
     * OK and Cancel stop the playing preview: closing a popup doesn't always reach iy_() (the
     * preview kept playing after OK and Cancel, 0.9.21).
     */
    private static void stopPreview() {
        try {
            Previews.release();
        } catch (Throwable t) {
            VoiceChanger.log("stopping the preview failed", t);
        }
    }

    @Override
    public void iy_() { // closed for good
        closed = true;
        rememberSize();
        try {
            Previews.release();
        } catch (Throwable ignored) { }
        super.iy_();
    }
}
