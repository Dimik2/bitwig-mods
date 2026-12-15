package io.github.badwor7h.randomsample;

import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;

/** The mod's ticks in Bitwig's Settings, on the Mods page. */
public final class RandomSampleSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        var page = preferences.page("mods", "Mods");
        var section = preferences.section(page, "random_sample", "Random Sample from Results");
        preferences.checkbox(RandomSample.KEEP_LENGTH, "Replaced clips keep their length")
                   .in(section)
                   .value(RandomSample::keepLength, v -> RandomSample.store(RandomSample.KEEP_LENGTH, v));
        preferences.checkbox(RandomSample.LINKED, "Replaced clips are linked clips")
                   .in(section)
                   .value(RandomSample::linkedClips, v -> RandomSample.store(RandomSample.LINKED, v));
    }
}
