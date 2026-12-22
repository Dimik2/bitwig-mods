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
        // The framework has no pad: a placeholder row, whose widget MetronomeSound's hook replaces
        preferences.dropdown("zone", MetronomeSound.ZONE_LABEL, "Pad unavailable")
                   .in(section)
                   .value(() -> 0, i -> { });
        preferences.slider("ring_hz", MetronomeSound.HZ_LABEL, 100, 1500).wholeNumbers()
                   .in(section)
                   .value(MetronomeSound::ringHz, MetronomeSound::setRingHz);
        preferences.slider("ring_ms", MetronomeSound.MS_LABEL, 20, 500).wholeNumbers()
                   .in(section)
                   .value(MetronomeSound::ringMs, MetronomeSound::setRingMs);
    }
}
