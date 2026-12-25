# Project: Export Cue Sections

Export each cue marker section of the arrangement as its own file, from Bitwig's Export Audio dialog: like Cubase's cycle markers or Reaper's regions.

**Download:** [`export-cue-sections-0.11.5.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/export-cue-sections-0.11.5/export-cue-sections-0.11.5.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/export-cue-sections-0.11.5) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=export-cue-sections&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS.

## Where

In the black **Time Range** box, a third button joins Arrangement and Loop Region: **Cue Sections**.

- **Cue Sections** lights up (orange) and shows the section list in the same box, under the three buttons. Clicking it again keeps it on.
- **Arrangement** / **Loop Region** set From / To as in Bitwig, and turn Cue Sections off.
- While Cue Sections is on, From / To are dimmed: they aren't used.

## The section list

Above the list, two switches for every cue at once:

- **Length | Position:** Length counts "From" and "To" from each cue ("From" is 0, "To" is the section's length). Position shows where the section starts and ends in the project (bars from 1.1.1.00, as Bitwig's ruler).
- **Seconds | Bars:** the unit for all values. Switch, type a value, switch back: it converts.

Then two lines per cue marker, in Bitwig's From / To columns:

- **Line 1:** the cue icon in the cue's colour, then the name (white; shortens with "..." to fit). Click either to skip the section: it greys out, and its From / To fade; click again to bring it back. **Shift-click** keeps only that section; Shift-click it again to bring all back.
- **Line 2:** **From** (read-only) · **To**, where the section ends.
  - Dimmed To: the next cue marker (the last one: the end of the arrangement). Drag or type it to set your own; it turns bright.
  - **Right-click** your own To: back to the next cue marker. Sections may overlap.
- A cue with no length (the next cue marker sits at the same place, usually an accidental duplicate, or it's at the arrangement's end) shows greyed: it exports nothing until you set its To.
- Bars follow the project's time signature from the cue (a beat is the signature's beat: an eighth in 6/8).
- The list grows until the dialog has no more room, then scrolls. The line at the bottom says how many sections will be exported.
- Hover a value or switch for a hint.

Skips, your own ends (kept in seconds) and both switches are remembered.

## Export

Each ticked section is exported with everything else you chose in the dialog: tracks, formats, sample rate, dither, real-time, pre-fader. Files are named `<file name> - <cue name>` in the folder you chose. With Export: Filename Patterns, the `[Cue]` and `[Cue #]` tags put the cue's name and number anywhere in the name instead. The sections are exported one after another; the progress window says "Exporting 15s (2 of 4)". Cancel stops the rest. The folder opens once, after the last section.

Typing a length and clicking elsewhere keeps the value when **Interface: Click Away Keeps Typed Value** is installed; otherwise press Enter, as in Bitwig.

Needs nothing else: no framework.

With **Project: Export Snapshots** (1.0.0+) installed, an export snapshot also keeps the Cue Sections choices: on / off, both switches, the skipped sections and your own ends.

Works next to **Export: Stems with Bus Effects** (and its Superpowers version). While Cue Sections is on, the sections are exported as Bitwig exports them, without that mod's group, return and master effects; with Cue Sections off, that mod's option works as usual.

## How it works

Hooks into the Export Audio dialog's construction to add the button, switches and list, and into the start of the export to run one Bitwig export pass per ticked section instead of the single export with that section's range and file names. The log gets `[export-cue-sections] …` lines.
