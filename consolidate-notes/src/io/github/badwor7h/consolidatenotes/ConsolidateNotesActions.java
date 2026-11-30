package io.github.badwor7h.consolidatenotes;

import bitwig.obf.aOp; // the note editor widget inside a clip's own lane view
import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;
import com.bitwig.flt.widget.core.timeline.NL2; // the note editor widget for a track's or clip's notes
import com.bitwig.flt.widget.core.timeline.yqe; // the note editor widget for a clip's notes

/**
 * "Consolidate" in the notes' right-click menu in the Editor's Tracks view, and an action bound on the note
 * editors only, so Cmd+J added to it stays Bitwig's own Consolidate everywhere else.
 */
public final class ConsolidateNotesActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        ConsolidateNotes.log("version " + ConsolidateNotes.VERSION);
        // Stored in users' shortcut settings: never change it.
        actions.action("consolidate_notes_consolidate", "Consolidate Selected Notes")
               .menuLabel("Consolidate")
               .icon("consolidate_icon")
               .category("detail_editor")
               .bindOn(NL2.class, yqe.class, aOp.class)
               .in(Menu.selection("arranger_instrument_note"), Menu.selection("arranger_instrument_and_audio_note"))
               .visibleWhen(ConsolidateNotes::hasItems)
               .onRun(ConsolidateNotes::run);
    }
}
