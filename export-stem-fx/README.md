# Project: Export Stems with Bus FX

Adds extra versions of chosen tracks to Bitwig's Export Audio, next to the regular stems:

- **Dry**: the track before its own devices.
- **Group FX**: the track through its groups (the outermost group's output).
- **Return FX**: the track, its groups and the effect tracks its sends feed, before the master's devices.
- **Master FX**: the full chain: groups, effect tracks and the master.

**Download:** [`export-stem-fx-1.0.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/export-stem-fx-1.0.0/export-stem-fx-1.0.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/export-stem-fx-1.0.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=export-stem-fx&expanded=true)

## How to use

In the Export Audio window, hover a track in the track list: four icons show at the right of its row, Dry, Group FX, Return FX and Master FX (effect tracks get Dry and Master FX only). Click one to turn that version on; it stays white. Hover an icon for what it includes. Only ticked tracks are exported, so tick the tracks whose versions you want. The icons are remembered per project and track.

The regular export runs first, as Bitwig (or Export Cue Sections) does it. Then each added version is rendered with its track soloed, and every solo is put back afterwards. Files are named `<file> (Group FX).wav` and so on.

## With Export Cue Sections

Every cue section gets its FX versions too: `Bass - Verse (Master FX).wav`.

## With Export Filename Patterns and Export Snapshots

- Export Filename Patterns shows a **Bus FX** category with a `[Stem Version]` tag while an icon is on: it puts the version's name (Dry, Group FX…) where you want it, and the regular file leaves it out. Its Default then ends with ` ([Stem Version])`.
- Export Snapshots saves which icons are on with each snapshot and puts them back.

## What it can't do exactly

- Effects that react to level (compressors, limiters) on a group, effect track or the master hear one track at a time.
- Each added version is one more real-time render, so the export takes longer.
- If Bitwig closes during the export, the solos stay as the export left them.
