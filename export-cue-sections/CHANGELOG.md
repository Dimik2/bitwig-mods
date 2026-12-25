# Changelog: Project: Export Cue Sections

## 0.11.5 (2026-12-25)

- With Export Filename Patterns 1.1.0, the cue placeholders in a file name read `[Cue Name]` and `[Cue #]` (as in the pattern) instead of `__cue__` and `__cueno__`. Both forms are filled.

## 0.11.4 (2026-12-15)

- **Skipped sections:** a skipped cue's From / To now fade with its name. Before, they looked the same as a section that will be exported.

## 0.11.3 (2026-12-07)

- **Tempo automation:** a section's end typed or dragged in seconds now exports at that length in projects with tempo automation. Before, seconds were converted at one fixed tempo, so a 6-second section could come out 5 seconds long. Seconds shown for sections that end at the next cue marker now follow the automation too.

## 0.11.2 (2026-12-06)

- Works together with Export: Stems with Bus Effects: with both installed, Bitwig didn't launch.
- With Export: Filename Patterns, the `[Cue]` and `[Cue #]` tags put the cue's name and number anywhere in the file name.
- The section list's tile now joins Bitwig's Time Range tile without a notch.

## 0.10.8 (2026-12-02)

- Renamed to Project: Export Cue Sections for Patchbay Launcher.

## 0.10.7 (2026-11-30)

- Export: Snapshots can save and recall the Cue Sections settings.
- Right-click a section's own end to set it back to the next cue marker.
- Cues with no length (an accidental duplicate, or a cue at the arrangement's end) show greyed, and a line under the list counts the sections that will be exported.
- Shift-click a cue to export only that one; Shift-click it again to bring all back.

## 0.9.5 (2026-11-28)

First release: export each cue marker section as its own file from the Export Audio dialog, with Length | Position and Seconds | Bars switches and an end you can set per section.
