package io.github.badwor7h.newtrackmonitoring;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** Settings > Mods > Default Track Monitoring: the monitor mode a new audio or hybrid track starts with. */
public final class MonitoringSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        Page mods = preferences.page("mods", "Mods");
        Section section = preferences.section(mods, "new_track_monitoring", "Default Track Monitoring");
        preferences.choice("audio_mode", "Monitoring on new audio tracks", "Off", "Auto", "On")
                   .in(section)
                   .value(NewTrackMonitoring::audioMode, NewTrackMonitoring::setAudioMode);
        preferences.choice("hybrid_mode", "Monitoring on new hybrid tracks", "Off", "Auto", "On")
                   .in(section)
                   .value(NewTrackMonitoring::hybridMode, NewTrackMonitoring::setHybridMode);
    }
}
