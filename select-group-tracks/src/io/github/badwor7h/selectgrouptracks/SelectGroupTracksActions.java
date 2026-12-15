package io.github.badwor7h.selectgrouptracks;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;

/** Select All Tracks in this Group: a row in the track right-click menu, and a Bitwig action with no key. */
public final class SelectGroupTracksActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        actions.action("select_group_tracks_select_all", "Select All Tracks in this Group")
               .in(Menu.selection("track"))
               .category("selection")
               .icon("select_all_icon")
               .visibleWhen(SelectGroupTracks::visible)
               .onRun(SelectGroupTracks::run);
    }
}
