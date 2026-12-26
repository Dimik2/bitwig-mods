package io.github.badwor7h.rememberwindowlayout;

import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** Settings > Mods > Remember Window Layout. */
public final class WindowLayoutSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        Section section = preferences.section(preferences.page("mods", "Mods"), "remember_window_layout", "Remember Window Layout");
        preferences.checkbox("enabled", "Restore windows, separately for each monitor setup")
                   .in(section)
                   .value(WindowLayout::enabled, WindowLayout::setEnabled);
    }
}
