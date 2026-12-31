package io.github.badwor7h.trackbackgroundcolors;

import bml.preferences.Checkbox;
import bml.preferences.Choice;
import bml.preferences.NumberField;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** The mod's section in Settings. */
public final class ColorSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        Section section = preferences.section(preferences.page("mods", "Mods"), "track_background_colors", "Track Background Colors");
        Choice color = preferences.dropdown("color", "Color tracks by",
                        "Parent group (Bitwig's default)", "Track's own color", "Top-level group", "Group tracks only", "No color")
                .in(section)
                .value(TrackBackgroundColors::mode, TrackBackgroundColors::setMode);
        NumberField strength = preferences.slider("strength", "Color strength (%)", 1, TrackBackgroundColors.MAX_STRENGTH)
                .wholeNumbers()
                .in(section)
                .value(TrackBackgroundColors::strength, TrackBackgroundColors::setStrength);
        Checkbox groups = preferences.checkbox("groups_too", "Same color for a group and its tracks")
                .in(section)
                .value(TrackBackgroundColors::groupsToo, TrackBackgroundColors::setGroupsToo);
        try {
            color.hint("Which color the arranger shows behind each track's clips");
            strength.hint("Bitwig's own is " + TrackBackgroundColors.STOCK_STRENGTH).enabled(TrackBackgroundColors::tints);
            groups.hint("Off, as in Bitwig: the group track is grey, or has the color of the group around it").enabled(TrackBackgroundColors::groupsTooApplies);
        } catch (LinkageError older) {
            // before Framework: Settings 1.3: no hints, nothing greyed out
        }
    }
}
