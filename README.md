# BADWOR7H's Bitwig mods

Mods for [Bitwig Studio](https://www.bitwig.com/), built for the [Patchbay](https://github.com/shaboogen-dev/Patchbay) mod loader (BML).

| Mod | What it does | Version |
| --- | --- | --- |
| [Arranger: Convert Loop to Time Selection](loop-to-time-selection/) | The reverse of Loop Time Selection: right-click the loop region (or press a key you assign) and the loop's range becomes the time selection. | 0.1.0 |
| [Arranger: ElevenLabs Integration](elevenlabs-integration/) | ElevenLabs inside Bitwig: Voice Changer on audio clips, Text to Speech and Sound Effects on the timeline, each added on a new track below. | 1.1.1 |
| [Browser: Instant Sample Preview](browser-instant-sample-preview/) | Arrow through samples in the browser and hear every one right away: removes the 300 ms the browser waits before previewing when you move quickly. | 1.0.0 |
| [Devices: Close / Reopen All Windows](close-plugin-windows/) | One shortcut closes every open plug-in window and Bitwig device window of the project in front; pressed again, it reopens them. | 1.0.1 |
| [Interface: Click Away Keeps Typed Value](commit-typed-values/) | Clicking away from a field you're typing into keeps the value, like Enter. | 0.3.1 |
| [Interface: Snap & Grid Controls](snap-grid-controls/) | Bitwig 5's snap and grid controls back: one-click Grid, Grid Offset and Events buttons under Snap (with Bitwig 5's Snap icon), an optional Adaptive Grid button, and the scroll bar's grid label clickable (adaptive) and draggable (grid size; Alt/Option: triplet, quintole, septole), also under the zoom area. | 1.0.2 |
| [Interface: Transport Display Shape](transport-display-shape/) | The black transport display in the top bar gets the same height, position, corner rounding and spacing as the toolbar buttons beside it. Shape only, so themes still colour it. | 0.1.1 |
| [Piano Roll: Consolidate Notes](consolidate-notes/) | Consolidate on selected notes in the Editor's Tracks view: their range becomes one clip on each of their tracks. Right-click menu, or Cmd+J. | 0.2.1 |
| [Project: Export Cue Sections](export-cue-sections/) | Export each cue marker section as its own file, from Export Audio's Time Range box. | 0.11.3 |
| [Project: Export Filename Patterns](export-filename-patterns/) | Name exported files your way: a Filename… button in Export Audio sets tag patterns such as `[Project Name] - [Track Name] - [BPM]`, one for tracks and one for the master, with a live example. | 1.0.0 |
| [Project: Export Snapshots](export-snapshots/) | Save the whole Export Audio window (formats, options, range, tracks, Cue Sections, Bus FX icons) as a snapshot of the project, and put it back from a Snapshots… menu. | 1.1.0 |
| [Project: Export Stems with Bus FX](export-stem-fx/) | Adds Dry, Group FX, Return FX and Master FX versions of chosen tracks to Export Audio, next to the regular stems, switched on per track by icons in the track list. | 1.0.0 |

## Installing

**With [Patchbay Launcher](https://github.com/arius77R/patchbay-launcher):** this repository is listed in the launcher's Sources, so the mods can be found, installed and updated there, together with the frameworks they need.

**By hand:**

1. Install Patchbay and run Bitwig through it once.
2. Download the mod's ZIP from [Releases](https://github.com/Dimik2/bitwig-mods/releases).
3. Quit Bitwig, then add the ZIP in Patchbay: **Add Mod…** on the Mods page (or Ctrl/Cmd+O, or drop the ZIP on the Patchbay window). This works on every platform.

   Or, on macOS, unzip it into the `mods` folder of your newest BML install with this Terminal command. Set `MOD` and `V` to the mod's folder name and version from the table, and change the ZIP path if yours differs:

   ```
   MOD=export-cue-sections; V=0.11.3; M="$(ls -d "$HOME/Library/Application Support/PatchbayLauncher/installs"/BML-*-macos | sort -V | tail -1)/mods"; echo "installing into: $M"; rm -rf "$M/$MOD" && unzip -q -o ~/Downloads/$MOD-$V.zip -d "$M" && grep '"version"' "$M/$MOD/mod.json"
   ```

4. Start Bitwig through Patchbay.

## Bitwig versions

Mods hook into Bitwig's internal code, which changes with every Bitwig release and differs between platforms. Patchbay translates a mod to other versions and platforms only when it's written against Bitwig 6.1.4's names. Mods built against another version (6.1.7 here) load only on that exact version and platform.

## Building from source

Each mod folder's `mod.json` is the manifest of its latest release, exactly as it ships in the ZIP (Patchbay Launcher reads it from here).

Export Cue Sections and Click Away Keeps Typed Value have `src/`, `mod.json` and `build.json` in the layout of [shaboogen-dev/Mods](https://github.com/shaboogen-dev/Mods), and build with the Patchbay mod kit as described in [Patchbay's SDK docs](https://github.com/shaboogen-dev/Patchbay/tree/main/docs/sdk).

The other mods use Patchbay frameworks, so they build with their own `build.sh` (see the comments at its top) from `mod.source.json`.

Click Away Keeps Typed Value uses Bitwig 6.1.4's names, so building it needs Bitwig 6.1.4's `bitwig.jar`.
