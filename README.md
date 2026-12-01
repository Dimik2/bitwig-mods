# BADWOR7H's Bitwig mods

Mods for [Bitwig Studio](https://www.bitwig.com/), built for the [Patchbay](https://github.com/shaboogen-dev/Patchbay) mod loader (BML).

| Mod | What it does | Version | Built for |
| --- | --- | --- | --- |
| [Device Windows: Close / Reopen All](close-plugin-windows/) | One shortcut closes every open plug-in window and Bitwig device window of the project in front; pressed again, it reopens them. | 1.0.0 | Bitwig 6.1.7, macOS |
| [Editor: Snap & Grid Controls](snap-grid-controls/) | Bitwig 5's snap and grid controls back: one-click Grid, Grid Offset and Events buttons under Snap (with Bitwig 5's Snap icon), and the scroll bar's grid label clickable (adaptive) and draggable (grid size; Alt/Option: triplet, quintole, septole). | 1.0.0 | Bitwig 6.1.7, macOS |
| [ElevenLabs Integration](elevenlabs-integration/) | ElevenLabs inside Bitwig: Voice Changer on audio clips, Text to Speech and Sound Effects on the timeline, each added on a new track below. | 1.1.0 | Bitwig 6.1.7, macOS |
| [Export: Cue Sections](export-cue-sections/) | Export each cue marker section as its own file, from Export Audio's Time Range box. | 0.10.7 | Bitwig 6.1.7, macOS |
| [Export: Snapshots](export-snapshots/) | Save the whole Export Audio window (formats, options, range, tracks, Cue Sections) as a snapshot of the project, and put it back from a Snapshots… menu. | 1.0.0 | Bitwig 6.1.7, macOS |
| [Fields: Click Away Keeps Typed Value](commit-typed-values/) | Clicking away from a field you're typing into keeps the value, like Enter. | 0.3.0 | Bitwig 6.0–6.1.7, Windows, macOS, Linux (tested on macOS 6.1.7) |
| [Notes: Consolidate](consolidate-notes/) | Consolidate on selected notes in the Editor's Tracks view: their range becomes one clip on each of their tracks. Right-click menu, or Cmd+J. | 0.2.0 | Bitwig 6.1.7, macOS |

## Installing

1. Install Patchbay and run Bitwig through it once.
2. Download the mod's ZIP from [Releases](https://github.com/Dimik2/bitwig-mods/releases).
3. Quit Bitwig, then add the ZIP in Patchbay: **Add Mod…** on the Mods page (or Ctrl/Cmd+O, or drop the ZIP on the Patchbay window). This works on every platform.

   Or, on macOS, unzip it into the `mods` folder of your newest BML install with this Terminal command. Set `MOD` and `V` to the mod's folder name and version from the table, and change the ZIP path if yours differs:

   ```
   MOD=export-cue-sections; V=0.10.7; M="$(ls -d "$HOME/Library/Application Support/PatchbayLauncher/installs"/BML-*-macos | sort -V | tail -1)/mods"; echo "installing into: $M"; rm -rf "$M/$MOD" && unzip -q -o ~/Downloads/$MOD-$V.zip -d "$M" && grep '"version"' "$M/$MOD/mod.json"
   ```

4. Start Bitwig through Patchbay.

## Bitwig versions

Mods hook into Bitwig's internal code, which changes with every Bitwig release and differs between platforms. Patchbay translates a mod to other versions and platforms only when it's written against Bitwig 6.1.4's names. Mods built against another version (6.1.7 here) load only on that exact version and platform, as listed in the table.

## Building from source

Each mod folder has `src/`, `mod.json` and `build.json` in the layout of [shaboogen-dev/Mods](https://github.com/shaboogen-dev/Mods), and builds with the Patchbay mod kit as described in [Patchbay's SDK docs](https://github.com/shaboogen-dev/Patchbay/tree/main/docs/sdk).

Device Windows: Close / Reopen All, Editor: Snap & Grid Controls, ElevenLabs Integration, Export: Snapshots and Notes: Consolidate are the exceptions: they use Patchbay frameworks, so they build with their own `build.sh` (see the comments at its top) from `mod.source.json`.

Fields: Click Away Keeps Typed Value uses Bitwig 6.1.4's names, so building it needs Bitwig 6.1.4's `bitwig.jar`.
