# Project: Export Snapshots

Save the whole Export Audio window as a **snapshot** of the project, and put it back with one click: the formats you export, their settings, the sample rate, the options, From / To, the ticked tracks, the folder the export dialog opens in, the Cue Sections choices (with Export: Cue Sections 0.10.5 or newer), and which Bus FX icons are on (with Project: Export Stems with Bus FX; a snapshot saved without them turns them off).

**Download:** [`export-snapshots-1.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/export-snapshots-1.1.0/export-snapshots-1.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/export-snapshots-1.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=export-snapshots&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Notifications framework.

## Where

In Export Audio, on the left of **Cancel / OK**: **Snapshots…** opens a menu upwards, laid out as the browser's Snapshots menu:

- **SNAPSHOTS**: one row per snapshot of this project. Click a name to put it back; **×** deletes it.
- **+ Save Snapshot…**: type a name (it suggests "Snapshot 1", "Snapshot 2", …) and click **Save**. Saving under a name that exists asks a second click before replacing it.

What happened shows as a Bitwig notification, for example *Opened snapshot "Stems" · 1 track not found*.

## Where snapshots are kept

One JSON file per snapshot in the project's folder: `<project folder>/export-snapshots/<name>.json`. They travel with the project folder, and you can copy one into another project's `export-snapshots` folder by hand. The project must be saved first (an unsaved project lives in a temporary folder).

Tracks are matched by their ID in the project, so renaming or moving a track keeps it in the snapshot. In another project they are matched by their Group/Track names.
