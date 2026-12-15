# Changelog: ElevenLabs Integration

## 1.2.0 (2026-12-15)

- **Voice Isolator:** new item in an arranger audio clip's right-click menu. It sends the part of the file the clip plays to ElevenLabs' Voice Isolator and adds the voice alone on a new track below, at the clip's place and length, like Voice Changer. No window and no settings; works on several clips at once, up to 20 minutes per clip. A tick in Settings > Mods hides it.
- **Fix, Voice Changer:** a clip that plays part of an OGG, MP3, FLAC, M4A or other non-WAV/AIFF file now sends only that part. Before, the whole file was sent, so a slice of a long recording came back as the whole recording. Such files are decoded with Bitwig's own decoders (only the clip's stretch), falling back to macOS's afconvert or ffmpeg; if none can read the file, the mod says so instead of sending all of it. Voice Isolator works the same way.
- **Voice Changer:** the window counts the real length and cost of such clips instead of showing "Whole MP3 file".

## 1.1.0 (2026-12-01)

- **Text to Speech:** audio tags in the text box show as purple text (#B645C5, ElevenLabs' own tag colour) instead of orange boxes behind the words.
- **Voice search:** with a search typed and no column sort, the best name matches come first. It scores names the way Bitwig's own browser does: punctuation only separates words, each search word counts where it starts a word in the name, and words in the typed order rank higher. Before, results kept ElevenLabs' trending order, so an exact name could sit far down the list.
- **Text to Speech:** Cancel keeps the model, voice, settings, effects and text for next time, as OK does. Before, only OK saved them, so the model could fall back to Eleven Multilingual v2.

## 1.0.0 (2026-11-30)

First release, as ElevenLabs Integration (the 0.x builds were called ElevenLabs Voice Changer).

- **Voice Changer:** re-voice one or more arranger audio clips with your voices or the ElevenLabs voice library (search, sortable columns, filters, previews). Results land on a new track below, at the clips' positions and lengths, with loops and rearranged pieces kept.
- **Text to Speech:** from the timeline's line or a range: text box with clickable audio tags (Eleven v3/v4), settings that follow the model, and optional effects (Filter, Distance, Space, Noise).
- **Sound Effects:** from the timeline's line or a range: prompt, SFX v3/v2, Auto or set duration (a range sets it), prompt influence, Loop (a looping sound fills a longer range). The notification says what it cost.
- Settings > Mods: API key and a tick for each part.

**Updating from a 0.x build (ElevenLabs Voice Changer):** the mod's ID changed, so delete the old `elevenlabs-voice-changer` folder from your mods folder and paste your API key again in Settings > Mods > ElevenLabs Integration.
