package io.github.badwor7h.sorttracksbyclipstart;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;

/** Sort Tracks by Clip Start: a row in the track right-click menu, and a Bitwig action with no key. */
public final class SortTracksActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        // Stored in users' shortcut settings: never change it.
        actions.action("sort_tracks_by_clip_start_run", "Sort Tracks by Clip Start")
               .in(Menu.selection("track"))
               .category("arranger")
               .icon("sort_icon")
               .visibleWhen(SortTracks::visible)
               .onRun(SortTracks::run);
    }
}
