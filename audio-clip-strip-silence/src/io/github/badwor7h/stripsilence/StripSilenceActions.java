package io.github.badwor7h.stripsilence;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;

/**
 * "Strip Silence…" in the right-click menu of arranger audio clips and track headers. It is a real
 * Bitwig action: it can have a shortcut (Settings > Shortcuts, under "Strip Silence") and is listed in
 * the Commander; from there it works on the arranger's selected clips, or the selected tracks.
 */
public final class StripSilenceActions implements ActionProvider {
    private static final Menu[] WHERE = {
        Menu.selection("arranger_clip"), Menu.selection("arranger_audio_note"), Menu.selection("track"),
        Menu.selection("arranger_clip_audio_note"), Menu.selection("arranger_clip_instrument_and_audio_note"), // the Editor's Clip view
        Menu.selection("arranger_instrument_and_audio_note")
    };

    @Override
    public void declare(Actions actions) {
        actions.category("audio_clip_strip_silence", "Strip Silence");
        actions.action("audio_clip_strip_silence", "Strip Silence…")
               .in(WHERE)
               .category("audio_clip_strip_silence")
               .icon("icon")
               .onRun(StripSilence::open);
    }
}
