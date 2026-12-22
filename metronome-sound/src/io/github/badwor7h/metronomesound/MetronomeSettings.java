package io.github.badwor7h.metronomesound;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** Settings > Mods > Metronome Sound. */
public final class MetronomeSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        Page mods = preferences.page("mods", "Mods");
        Section section = preferences.section(mods, "metronome_sound", "Metronome Sound");
        preferences.dropdown("sound", MetronomeSound.SOUND_LABEL, MetronomeSound.NAMES)
                   .in(section)
                   .value(MetronomeSound::sound, MetronomeSound::setSound);
        // The framework has no pads: placeholder rows, whose widgets MetronomeSound's hook replaces
        preferences.dropdown("zone", MetronomeSound.ZONE_LABEL, "Pad unavailable")
                   .in(section)
                   .value(() -> 0, i -> { });
        preferences.dropdown("ping", MetronomeSound.PING_LABEL, "Pad unavailable")
                   .in(section)
                   .value(() -> 0, i -> { });
    }
}
