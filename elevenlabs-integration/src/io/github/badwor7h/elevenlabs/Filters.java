package io.github.badwor7h.elevenlabs;

import bitwig.obf.dXL; // a column or row of widgets
import bitwig.obf.dwF; // a widget
import bitwig.obf.dwy; // a label

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.List;

/**
 * The voice filters, as on ElevenLabs' Explore page: each a row with its title at the left and
 * Bitwig's grey and orange option buttons (dDc) at the right; then Languages, toggle buttons of
 * which several can be on. They become query parameters of /v1/shared-voices; gender, age, quality
 * and languages also filter My Voices here.
 */
final class Filters {
    /** One filter: its title, options, the option that means "no filter", API parameter and values. */
    record Filter(String key, String title, String[] options, String defaultOption, String param, String[] values, String tooltip) { }

    static final Filter[] ALL = {
        new Filter("quality", "Quality", new String[] {"Studio", "Any"}, "Any", "category", new String[] {"high_quality", null},
            "Studio: voices recorded at studio quality (ElevenLabs' High Quality category)."),
        new Filter("gender", "Gender", new String[] {"Male", "Female", "Neutral", "Any"}, "Any", "gender",
            new String[] {"male", "female", "neutral", null},
            "The voice's gender, as its owner labelled it."),
        new Filter("age", "Age", new String[] {"Young", "Middle", "Old", "Any"}, "Any", "age",
            new String[] {"young", "middle_aged", "old", null},
            "How old the voice sounds, as its owner labelled it. Middle: middle aged."),
        new Filter("notice", "Notice period", new String[] {"30d", "90d", "1y", "2y", "Any"}, "Any", "min_notice_period_days",
            new String[] {"30", "90", "365", "730", null},
            "The time you can continue using a voice after its owner decides to remove it from the library."),
        new Filter("rates", "Custom rates", new String[] {"Exclude", "Include"}, "Include", "include_custom_rates",
            new String[] {"false", null}, "Voice has additional cost per character used."),
        new Filter("moderation", "Live moderation", new String[] {"Exclude", "Include"}, "Include", "include_live_moderated",
            new String[] {"false", null}, "Text gets reviewed for offensive content before speech generation. It may add latency."),
    };

    /** Languages as ElevenLabs' Explore page lists them, alphabetical (ISO 639-1 codes; the API's language filter). */
    static final String[][] LANGUAGES = {
        {"af", "Afrikaans"},
        {"am", "Amharic"},
        {"ar", "Arabic"},
        {"hy", "Armenian"},
        {"as", "Assamese"},
        {"ast", "Asturian"},
        {"az", "Azerbaijani"},
        {"be", "Belarusian"},
        {"bn", "Bengali"},
        {"bs", "Bosnian"},
        {"bg", "Bulgarian"},
        {"my", "Burmese"},
        {"ca", "Catalan"},
        {"ceb", "Cebuano"},
        {"zh", "Chinese"},
        {"hr", "Croatian"},
        {"cs", "Czech"},
        {"da", "Danish"},
        {"nl", "Dutch"},
        {"en", "English"},
        {"et", "Estonian"},
        {"fil", "Filipino"},
        {"fi", "Finnish"},
        {"fr", "French"},
        {"gl", "Galician"},
        {"ka", "Georgian"},
        {"de", "German"},
        {"el", "Greek"},
        {"gu", "Gujarati"},
        {"ha", "Hausa"},
        {"he", "Hebrew"},
        {"hi", "Hindi"},
        {"hu", "Hungarian"},
        {"is", "Icelandic"},
        {"id", "Indonesian"},
        {"ga", "Irish"},
        {"it", "Italian"},
        {"ja", "Japanese"},
        {"jv", "Javanese"},
        {"kn", "Kannada"},
        {"kk", "Kazakh"},
        {"km", "Khmer"},
        {"ko", "Korean"},
        {"ky", "Kyrgyz"},
        {"lo", "Lao"},
        {"lv", "Latvian"},
        {"lt", "Lithuanian"},
        {"lb", "Luxembourgish"},
        {"mk", "Macedonian"},
        {"ms", "Malay"},
        {"ml", "Malayalam"},
        {"mt", "Maltese"},
        {"mr", "Marathi"},
        {"mn", "Mongolian"},
        {"ne", "Nepali"},
        {"no", "Norwegian"},
        {"ps", "Pashto"},
        {"fa", "Persian"},
        {"pl", "Polish"},
        {"pt", "Portuguese"},
        {"pa", "Punjabi"},
        {"ro", "Romanian"},
        {"ru", "Russian"},
        {"sr", "Serbian"},
        {"sd", "Sindhi"},
        {"sk", "Slovak"},
        {"sl", "Slovenian"},
        {"so", "Somali"},
        {"es", "Spanish"},
        {"sw", "Swahili"},
        {"sv", "Swedish"},
        {"ta", "Tamil"},
        {"te", "Telugu"},
        {"th", "Thai"},
        {"tr", "Turkish"},
        {"uk", "Ukrainian"},
        {"ur", "Urdu"},
        {"uz", "Uzbek"},
        {"vi", "Vietnamese"},
        {"cy", "Welsh"},
        {"zu", "Zulu"},
    };

    private final Map<String, Choice> values = new LinkedHashMap<>();
    private final Map<String, Toggle> langs = new LinkedHashMap<>();

    Filters() {
        for (Filter f : ALL) values.put(f.key(), new Choice(f.defaultOption()));
        for (String[] l : LANGUAGES) langs.put(l[0], new Toggle(false));
    }

    /** The widest option of a filter, in layout units, as a button. */
    private static double optionW(Filter f) {
        double each = 0;
        for (String o : f.options()) each = Math.max(each, VoiceDialog.textWidth(o) * VoiceDialog.UNITS_PER_CHAR + OPTION_PAD);
        return each;
    }

    private static double titleW(String t) {
        return VoiceDialog.textWidth(t) * VoiceDialog.UNITS_PER_CHAR + 10;
    }

    /**
     * The side panel's width in layout units: every filter's title and whole-word buttons on one row
     * ("Middle Aged" was cut at 250), and the language grid; at least 250.
     */
    static long width() {
        double widest = 0;
        for (Filter f : ALL) widest = Math.max(widest, titleW(f.title()) + FILTER_GAP + optionW(f) * f.options().length);
        return Math.max(250, Math.round(widest));
    }

    void load() {
        for (Filter f : ALL) {
            String v = VoiceChanger.STORE.get("filter_" + f.key(), f.defaultOption());
            boolean known = false;
            for (String o : f.options()) known |= o.equals(v);
            values.get(f.key()).setValue(known ? v : f.defaultOption());
        }
        Set<String> on = new LinkedHashSet<>(java.util.Arrays.asList(VoiceChanger.STORE.get("filter_languages", "").split(",")));
        for (Map.Entry<String, Toggle> e : langs.entrySet()) e.getValue().setBoolValue(on.contains(e.getKey()));
    }

    void save() {
        for (Filter f : ALL) VoiceChanger.STORE.put("filter_" + f.key(), String.valueOf(values.get(f.key()).getValue()));
        VoiceChanger.STORE.put("filter_languages", String.join(",", languages()));
    }

    private String chosen(Filter f) {
        return String.valueOf(values.get(f.key()).getValue());
    }

    /** The API value of the chosen option ("middle_aged" for "Middle"), or null for Any. */
    private String chosenValue(Filter f) {
        String c = chosen(f);
        for (int i = 0; i < f.options().length; i++) if (f.options()[i].equals(c)) return f.values()[i];
        return null;
    }

    /** The chosen language codes (none: any language). */
    Set<String> languages() {
        Set<String> out = new LinkedHashSet<>();
        for (Map.Entry<String, Toggle> e : langs.entrySet()) if (e.getValue().getBoolValue()) out.add(e.getKey());
        return out;
    }

    /** The query parameters for /v1/shared-voices, except the language (one request per language). */
    Map<String, String> query() {
        Map<String, String> q = new LinkedHashMap<>();
        for (Filter f : ALL) {
            String c = chosen(f);
            for (int i = 0; i < f.options().length; i++)
                if (f.options()[i].equals(c) && f.values()[i] != null) q.put(f.param(), f.values()[i]);
        }
        return q;
    }

    /** My Voices: does the voice pass gender, age, quality and languages? (The others are the library's only.) */
    boolean keeps(ElevenLabs.Voice v) {
        String g = chosenValue(ALL[1]), a = chosenValue(ALL[2]), qual = chosen(ALL[0]);
        if (g != null && !norm(v.gender()).equals(norm(g))) return false;
        if (a != null && !norm(v.age()).equals(norm(a))) return false;
        if ("Studio".equals(qual) && !"high_quality".equals(v.category())) return false;
        Set<String> l = languages();
        return l.isEmpty() || v.speaks(l);
    }

    private static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replace("_", "").replace(" ", "").replace("-", "");
    }

    static final long TILE_PAD = 3, BAR_W = 12, LANG_LIST_MIN_H = 90, LANG_LIST_H = 160;
    private dwy langLabel;
    private final List<dwF> langRows = new java.util.ArrayList<>();
    private final List<String> langNames = new java.util.ArrayList<>();
    /** The black of the voice list, for the language list's tile. */
    bitwig.obf.ekS listBackground;

    /** The width the ticked languages' text can use: the panel less the Clear button and a gap. */
    private long langTextW = 200;
    static final long FILTER_GAP = 10;
    /**
     * Room around a button's word, in units. "Middle Aged" measured 64 units on screen, as estimated;
     * it was cut at about 66 (0.9.12) and had 19 to spare at 83 (0.9.13), so 10 keeps a word whole.
     */
    static final double OPTION_PAD = 10;

    /** What's ticked: "Any", the names while they fit in one line, else how many. */
    String langTitle() {
        List<String> on = new java.util.ArrayList<>();
        for (String[] l : LANGUAGES) if (langs.get(l[0]).getBoolValue()) on.add(l[1]);
        if (on.isEmpty()) return "Any";
        String all = String.join(", ", on);
        if (on.size() == 1 || VoiceDialog.textWidth(all) * VoiceDialog.UNITS_PER_CHAR <= langTextW) return all;
        return on.size() + " languages";
    }

    private void updateLangLabel() {
        try { if (langLabel != null) langLabel.dvk(langTitle()); } catch (Throwable ignored) { }
    }

    /** Typing in the language search box: only the languages whose name (or code) contains it. */
    private void filterLanguages(String q) {
        String s = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        for (int i = 0; i < langRows.size(); i++) {
            try { langRows.get(i).t_(s.isEmpty() || langNames.get(i).contains(s)); } catch (Throwable ignored) { }
        }
    }

    /** Clear all filters: every filter back to Any / Include, no languages. */
    void clear() {
        clearing = true;
        try {
            for (Filter f : ALL) values.get(f.key()).setValue(f.defaultOption());
            for (Toggle t : langs.values()) t.setBoolValue(false);
        } finally {
            clearing = false;
        }
        updateLangLabel();
        if (changed != null) changed.run(); // one reload for all of them
    }

    private boolean clearing;
    private Runnable changed;

    /** The filters for the side panel. */
    dwF panel(Runnable onChangeOuter, long width) {
        changed = onChangeOuter;
        Runnable onChange = () -> { if (!clearing) onChangeOuter.run(); };
        dXL col = dXL.unz(3); // the voice column's spacing, so this search lines up with the voice search

        // Languages first, as the web's dropdown but laid out in the panel: a search box (its grey
        // "Language" text stands for the title), the list with ticks (several can be ticked; a voice
        // that speaks any of them passes), then what's ticked and a Clear for the languages only.
        // The list takes the free height.
        bitwig.obf.eeb search = bitwig.obf.eeb.beI(new TextValue("", this::filterLanguages));
        try { search.beI("Language"); } catch (Throwable ignored) { } // grey text while empty
        try { search.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { } // the voice search's height
        dXL srow = dXL.BBg(4);
        srow.unz(0.5f);
        srow.beI(search, 1f);
        col.IvP(srow);

        dXL chosen = dXL.BBg(6);
        chosen.unz(0.5f);
        langTextW = width - (Math.round(VoiceDialog.textWidth("Clear") * VoiceDialog.UNITS_PER_CHAR) + 24) - 12;
        langLabel = dwy.LYs(langTitle());
        try { langLabel.sCA((bitwig.obf.ekS) langLabel.mum().dYz()); } catch (Throwable ignored) { } // quiet
        chosen.IvP(langLabel);
        chosen.ocs();
        bitwig.obf.dBz clearLangs = bitwig.obf.dBz.beI("Clear", (Runnable) this::clearLanguages);
        clearLangs.a_(Units.fixed(Math.round(VoiceDialog.textWidth("Clear") * VoiceDialog.UNITS_PER_CHAR) + 24));
        chosen.IvP(clearLangs);
        col.IvP(chosen);

        dXL list = dXL.unz(2);
        langRows.clear();
        langNames.clear();
        for (String[] l : LANGUAGES) {
            Toggle t = langs.get(l[0]);
            if (t == null) continue;
            bitwig.obf.dAW row = bitwig.obf.dAW.beI(l[1], t); // Bitwig's checkbox with its title
            langRows.add(row);
            langNames.add(l[1].toLowerCase(Locale.ROOT) + " " + l[0]);
            list.IvP(row);
        }
        long inner = width - 2 * TILE_PAD - BAR_W;
        list.a_(Units.prefer(60, inner - 4)); // the rows fill the width, so the scroll bar sits at the right
        bitwig.obf.dVg scroll = bitwig.obf.dVg.MgQ(bitwig.obf.doV.beI(list, 2, 2, 2, 2));
        scroll.wGt(false);
        scroll.PJ3(true);
        scroll.a_(Units.prefer(60, inner));
        scroll.Gef(Units.prefer(LANG_LIST_MIN_H, LANG_LIST_H));
        dwF bars = scroll;
        try { bars = bitwig.obf.dUr.beI(scroll); } catch (Throwable t) { VoiceChanger.log("language scroll bars not added", t); }
        bitwig.obf.doV tile = bitwig.obf.doV.beI(bars, (int) TILE_PAD, (int) TILE_PAD, (int) TILE_PAD, (int) TILE_PAD);
        try { tile.beI(tile.EO().qJX()); } catch (Throwable t) { VoiceChanger.log("language list frame style not set", t); } // rounded, as the preview block's tile
        try { if (listBackground != null) tile.unz(listBackground); } catch (Throwable ignored) { } // black, as the voice list
        tile.a_(Units.prefer(80, width));
        tile.Gef(Units.prefer(LANG_LIST_MIN_H, LANG_LIST_H));
        col.beI(tile, 1f); // takes the free height of the panel


        for (Toggle t : langs.values()) {
            t.onChange = () -> {
                updateLangLabel();
                onChange.run();
            };
        }

        // The other filters, as the web: the title, then its buttons filling the rest of the row
        col.sCA(8L);
        for (Filter f : ALL) {
            Choice c = values.get(f.key());
            c.onChange = onChange;
            // The title, a gap, then its buttons filling the rest of the row
            dXL row = dXL.BBg(0);
            row.unz(0.5f);
            dwy title = dwy.LYs(f.title());
            // tight: tipped() ends in a stretch, which took the row's spare width from the buttons (0.9.13)
            row.IvP(f.tooltip() != null ? VoiceDialog.tight(title, f.tooltip()) : title);
            row.sCA(FILTER_GAP);
            bitwig.obf.dDc buttons = bitwig.obf.dDc.beI(c, f.options());
            try { buttons.Gef(bitwig.obf.Xyf.Gef); } catch (Throwable ignored) { } // standard height
            long rest = width - Math.round(titleW(f.title())) - FILTER_GAP;
            buttons.a_(Units.prefer(Math.round(optionW(f) * f.options().length * 0.6), rest));
            row.beI(buttons, 1f);
            col.IvP(row);
        }

        // As the web's "Clear all filters", across the whole panel
        col.sCA(6L);
        bitwig.obf.dBz clearButton = bitwig.obf.dBz.beI("Clear all filters", (Runnable) this::clear);
        clearButton.a_(Units.prefer(100, width));
        dXL clearRow = dXL.BBg(0);
        clearRow.beI(clearButton, 1f);
        col.IvP(clearRow);
        return col;
    }

    /** The languages' own Clear: unticks every language, one reload. */
    private void clearLanguages() {
        boolean any = false;
        clearing = true;
        try {
            for (Toggle t : langs.values()) { any |= t.getBoolValue(); t.setBoolValue(false); }
        } finally {
            clearing = false;
        }
        updateLangLabel();
        if (any && changed != null) changed.run();
    }
}
