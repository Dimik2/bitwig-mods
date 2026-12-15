package io.github.badwor7h.elevenlabs;

import bml.preferences.Page;
import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;
import bml.preferences.Section;

/**
 * Settings > Mods > ElevenLabs Integration > API key. Framework: Preference Menu Registration has
 * no text field, so it declares a placeholder row labelled {@link KeyHooks#LABEL}, and
 * {@link KeyHooks} swaps the row's widget for Bitwig's own text field as Settings builds it.
 */
public final class KeySettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        Page mods = preferences.page("mods", "Mods");
        Section section = preferences.section(mods, "elevenlabs_integration", "ElevenLabs Integration");
        preferences.dropdown("api_key", KeyHooks.LABEL, KeyHooks.PLACEHOLDER)
                   .in(section)
                   .value(() -> 0, i -> { });
        // Which parts of the mod show in Bitwig's menus
        preferences.checkbox("enable_voice_changer", "Voice Changer: in audio clips' right-click menu")
                   .in(section)
                   .value(() -> VoiceChanger.STORE.getBoolean("enable_voice_changer", true),
                          v -> { VoiceChanger.STORE.putBoolean("enable_voice_changer", v); VoiceChanger.STORE.flush(); });
        preferences.checkbox("enable_voice_isolator", "Voice Isolator: in audio clips' right-click menu")
                   .in(section)
                   .value(() -> VoiceChanger.STORE.getBoolean("enable_voice_isolator", true),
                          v -> { VoiceChanger.STORE.putBoolean("enable_voice_isolator", v); VoiceChanger.STORE.flush(); });
        preferences.checkbox("enable_text_to_speech", "Text to Speech: in the arranger's time selection menu")
                   .in(section)
                   .value(() -> VoiceChanger.STORE.getBoolean("enable_text_to_speech", true),
                          v -> { VoiceChanger.STORE.putBoolean("enable_text_to_speech", v); VoiceChanger.STORE.flush(); });
        preferences.checkbox("enable_sound_effects", "Sound Effects: in the arranger's time selection menu")
                   .in(section)
                   .value(() -> VoiceChanger.STORE.getBoolean("enable_sound_effects", true),
                          v -> { VoiceChanger.STORE.putBoolean("enable_sound_effects", v); VoiceChanger.STORE.flush(); });
    }
}
