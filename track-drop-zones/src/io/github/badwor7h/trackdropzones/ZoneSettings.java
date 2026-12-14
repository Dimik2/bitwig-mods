package io.github.badwor7h.trackdropzones;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/** Settings > Mods > Wider Track Drop Zones: which drags get the wider "between tracks" zone, and how far it reaches into each track. */
public final class ZoneSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        Page mods = preferences.page("mods", "Mods");
        Section section = preferences.section(mods, "track_drop_zones", "Wider Track Drop Zones");
        preferences.checkbox("files_on", "Wider zone between tracks for dragged files")
                   .in(section)
                   .value(TrackDropZones::filesOn, TrackDropZones::setFilesOn);
        preferences.checkbox("clips_on", "Wider zone between tracks for moved clips")
                   .in(section)
                   .value(TrackDropZones::clipsOn, TrackDropZones::setClipsOn);
        preferences.slider("zone_px", "Drop Zone in px from each edge",
                        TrackDropZones.ZONE_MIN, TrackDropZones.ZONE_MAX)
                   .wholeNumbers()
                   .in(section)
                   .value(TrackDropZones::zonePixels, TrackDropZones::setZonePixels);
    }
}
