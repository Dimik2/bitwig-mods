package io.github.badwor7h.elevenlabs;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;

/** "ElevenLabs Voice Changer…" and "ElevenLabs Voice Isolator" in an arranger audio clip's right-click menu. */
public final class VoiceActions implements ActionProvider {
    static Menu[] menus() {
        Menu[] m = new Menu[Clip.KINDS.size()];
        for (int i = 0; i < m.length; i++) m[i] = Menu.selection(Clip.KINDS.get(i));
        return m;
    }

    @Override
    public void declare(Actions actions) {
        VoiceChanger.log("version " + VoiceChanger.VERSION);
        Previews.setUp();
        actions.action("elevenlabs_voice_changer", "ElevenLabs Voice Changer")
               .in(menus())
               .menuLabel("ElevenLabs Voice Changer…")
               .menuOnly()
               .icon("voice_icon")
               .visibleWhen(c -> VoiceChanger.STORE.getBoolean("enable_voice_changer", true) && Clip.isAudio(c))
               .onRun(VoiceChanger::run);
        actions.action("elevenlabs_voice_isolator", "ElevenLabs Voice Isolator")
               .in(menus())
               .menuLabel("ElevenLabs Voice Isolator")
               .menuOnly()
               .icon("isolator_icon")
               .visibleWhen(c -> VoiceChanger.STORE.getBoolean("enable_voice_isolator", true) && Clip.isAudio(c))
               .onRun(VoiceIsolator::run);
        // Text to Speech: on the arranger's time selection, the thin line a click on empty space
        // leaves (first build: logs what the selection holds)
        actions.action("elevenlabs_text_to_speech", "ElevenLabs Text to Speech")
               .in(Menu.selection("arranger_clip_time_selection"))
               .menuLabel("ElevenLabs Text to Speech…")
               .menuOnly()
               .icon("tts_icon")
               .visibleWhen(c -> VoiceChanger.STORE.getBoolean("enable_text_to_speech", true))
               .onRun(TextToSpeech::run);
        actions.action("elevenlabs_sound_effects", "ElevenLabs Sound Effects")
               .in(Menu.selection("arranger_clip_time_selection"))
               .menuLabel("ElevenLabs Sound Effects…")
               .menuOnly()
               .icon("sfx_icon")
               .visibleWhen(c -> VoiceChanger.STORE.getBoolean("enable_sound_effects", true))
               .onRun(SoundEffects::run);
    }
}
