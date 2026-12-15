# Arranger: ElevenLabs Integration

ElevenLabs inside Bitwig Studio, in four parts. Each one can be turned on or off in **Settings > Mods > ElevenLabs Integration**.

**Download:** [`elevenlabs-integration-1.2.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/elevenlabs-integration-1.2.0/elevenlabs-integration-1.2.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/elevenlabs-integration-1.2.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=elevenlabs-integration&expanded=true)

- **Voice Changer**: re-voices arranger audio clips.
- **Voice Isolator**: keeps only the voice of arranger audio clips, without the background.
- **Text to Speech**: speaks your text from a point on the timeline.
- **Sound Effects**: generates a sound from a prompt at a point on the timeline.

Every part runs in the background, leaves your original clips untouched, and adds its result on a new audio track below, at the right place and length. Undo removes it.

Author: BADWOR7H.

## Set up (once)

1. Copy your ElevenLabs API key from elevenlabs.io > Developers > API Keys.
2. Go to **Settings > Mods > ElevenLabs Integration > API key**, paste the key and press Enter. A notification tells you whether it works.

## Voice Changer

1. Select one or more arranger audio clips, right-click, and choose **ElevenLabs Voice Changer…**
2. Pick a voice:
   - **My Voices** lists your account's voices. **Explore** searches ElevenLabs' voice library.
   - You can sort by any column, filter by language, quality, gender, age and other options, and preview a voice before using it.
3. Choose the model and settings: Stability, Similarity, Style, Speaker boost and Remove Background Noise. The window shows the total length and the cost in credits.
4. Click OK. The result arrives on a new track below each clip's track, at the clip's position and length:
   - loops and rearranged pieces of a file are kept;
   - with several clips, each result goes where its original was.

## Voice Isolator

1. Select one or more arranger audio clips, right-click, and choose **ElevenLabs Voice Isolator**.
2. That's all: there is no window. The isolated voice arrives on a new track below each clip's track, at the clip's position and length, like Voice Changer's results.

It costs 1,000 credits per minute of audio. The notification afterwards says roughly how many it used.

## Text to Speech

1. Click an empty spot on a track, so the thin time-selection line appears (or select a time range). Right-click it and choose **ElevenLabs Text to Speech…**
2. Type your text. For Eleven v3 and v4, click **tags** such as [whispering] or [laughing] to insert them at the cursor. Tags are highlighted in the text.
3. Pick a voice and a model. The settings follow the model, as on ElevenLabs' site: Stability, Similarity, Style, Clone strength and Speed.
4. Optional **Effects**: Filter, Distance, Space and Noise.
5. Click OK. The speech starts at the line, on a new track below.

## Sound Effects

1. Click an empty spot on a track (or select a time range), right-click, and choose **ElevenLabs Sound Effects…**
2. Describe the sound. Then choose:
   - the model (SFX v3 or v2);
   - Auto duration, or a set length from 0.5 to 30 s;
   - prompt influence;
   - Loop.
3. With a range selected, the length starts at the range's length. With Loop on and a range longer than the sound, the clip loops to fill the range.
4. Click OK. The notification afterwards says how many credits the sound used.

## Notes

- Files are saved in the project's `samples` folder. While the project is unsaved, that is the temporary project folder Bitwig uses.
- The mod asks for the best audio quality your plan allows: WAV/PCM where your plan has it, otherwise MP3.
- Voice Changer sends only the part of the file a clip plays, up to 5 minutes per clip. Voice Isolator does the same, up to 20 minutes per clip. OGG, Opus, MP3, FLAC, M4A and other files are decoded with Bitwig's own decoders, so the part sent is exactly what Bitwig plays; macOS's afconvert (or ffmpeg, when installed) is the fallback.
- Voice Isolator returns the audio in the format ElevenLabs sends back (usually MP3).
- The API key is kept in the mod's own settings on this computer.

## Needs

Framework: Action and Menu Registration, Framework: Notifications, Framework: Preference Menu Registration.
