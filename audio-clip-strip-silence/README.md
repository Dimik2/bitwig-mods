# Audio Editor: Strip Silence

Cut the silence out of audio clips in one go: clips are split around their silent parts and those parts are deleted. A chart of the selected audio shows what stays and what goes while you drag the threshold, and the settings start from what the audio itself measures.

**Download:** [`audio-clip-strip-silence-1.0.1.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/audio-clip-strip-silence-1.0.1/audio-clip-strip-silence-1.0.1.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/audio-clip-strip-silence-1.0.1) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=audio-clip-strip-silence&expanded=true)

![Dragging the threshold line in the chart: the parts that will be removed turn grey, and the text counts them](demo.gif)

Built for Bitwig Studio 6.1.7 on macOS. Needs the [Action & Menu Composition Framework](https://github.com/shaboogen-dev/Patchbay/tree/main/frameworks/action-menu-composition-framework) and [Notifications Framework](https://github.com/shaboogen-dev/Patchbay/tree/main/frameworks/notifications-framework).

## How to use it

1. Right-click audio clips in the arranger, or track headers for every audio clip on those tracks, and choose **Strip Silence…**
2. Look at the chart: orange stays, grey is removed. Drag the line if you want more or less gone.
3. Press OK. The whole edit is one Undo step.

It also works on audio in the Editor: only the part you right-click is stripped, and the clip stays one clip. To use a key, assign one to Strip Silence in Settings > Shortcuts. It then works on the selected clips or, with none selected, the selected tracks.

## Settings

- **Silent below:** anything quieter counts as silence. Drag the line in the chart, or double-click the value to type one. Double-click the chart to go back to the measured settings.
- **Min silence:** only quiet gaps at least this long are removed. Raise it to keep notes or words that are close together in one piece.
- **Min sound:** sounds shorter than this are ignored, like clicks. Lower it if short notes disappear.
- **Keep before** and **Keep after:** extra time kept around each sound, so attacks and release tails aren't cut.
- **Fades:** a short fade-in and fade-out on every kept part. Starts from Bitwig's own anti-click fade setting and length.
- **Close gaps:** from clips, the kept parts slide together inside each clip. From track headers, the silent time is removed, so later clips on the track move left.

## Good to know

- It reads WAV and AIFF. For other formats, such as MP3, the popup offers Bitwig's own **Bounce in Place** and opens again with the bounced audio. Without that, those clips stay as they are.
- The chart shows the audio file's own level. Clip gain and effects don't change it.
- Clip Launcher clips aren't supported.
- The result is ordinary clips, so projects open the same without the mod.

## Changelog

- **1.0.1**: first release.
