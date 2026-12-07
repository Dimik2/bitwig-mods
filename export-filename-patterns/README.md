# Project: Export Filename Patterns

Bitwig names exported files itself and doesn't let you change how. Tracks get their own name (in the folder you pick when there are several), and the master exported on its own gets "Project date time".

**Download:** [`export-filename-patterns-1.0.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/export-filename-patterns-1.0.0/export-filename-patterns-1.0.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/export-filename-patterns-1.0.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=export-filename-patterns&expanded=true)

This mod adds a **Filename…** button at the bottom left of Export Audio, next to Cancel / OK. It opens **Filename Patterns**. A **Master | Tracks** switch picks which of Bitwig's two cases the pattern is for:

- **Tracks**: any export of tracks, e.g. `[File #] [Track Name] - [Project Name] ([BPM])`.
- **Master**: the project's master exported on its own, e.g. `[Project Name] [File Version #]`.

The window opens on the case your ticked tracks are. In the text, each tag is underlined in its category's colour (muted tones: Project clay orange, Project Info dusty violet, Track slate blue, Export sage green, Date & Time sand, Cue Sections dusty rose, Bus FX copper), and the name the pattern gives is shown under it. The tags are listed by category below: a click puts one at the text cursor, and any other text is kept as typed.

| Category | Tags |
|---|---|
| Project | `[Project Name]` `[Key]` (Gmaj) `[Camelot]` (9B) `[BPM]` (128 BPM; when the tempo changes, its lowest and highest in the order they come: 120-128 BPM speeding up, 140-107 BPM slowing down) `[Time Signature]` (4-4) `[Length (s)]` (32s, 3m05s) `[Length (Bars)]` `[Total Tracks #]` |
| Project Info | `[Artist]` `[Title]` `[Album]` `[Genre]` `[Producer]` `[Writer]`, from Bitwig's project info |
| Track | `[Track Name]` `[Track #]` (number in its group) `[Track Position]` (place in the whole track list) `[Group Name]` `[Group Path]` (Drums - Kicks) `[Top Group Name]` |
| Export | `[File #]` `[Exported Tracks #]` `[File Version #]` (v1, or v2, v3… if the file exists) `[Sample Rate]` (48 kHz) `[Bit Depth]` (24-bit) |
| Date & Time | `[Year]` `[Month]` `[Month Name]` `[Day]` `[Weekday]` `[Hour]` `[Minute]` `[Second]`: combine them with any separator, e.g. `[Day].[Month].[Year]` |
| Cue Sections | `[Cue Name]` `[Cue #]`, shown while Export: Cue Sections (0.11.0+) is on and the project has cue markers |
| Bus FX | `[Stem Version]`: Dry, Group FX, Return FX or Master FX, the extra versions Project: Export Stems with Bus FX adds; empty in the regular file. Shown while one of its icons is on |

In Master mode, the Track tags, `[File #]` and `[Exported Tracks #]` are hidden: they mean nothing for one master file.

Every tag's tooltip shows the value it has right now. Patterns saved with the old short names (`[Project]`, `[Track]`, `[#]`…) still work and show the new names.

When a tag is empty, the separator next to it goes too: `[Group Name] - [Track Name]` gives `Kick` for a track outside a group. A tag in brackets takes both brackets: `[Track Name] ([Group Name])` gives `Kick`.

- Several tracks: every file in the chosen folder is named by the Tracks pattern. Bitwig still adds the extension, and 2, 3… to repeated names.
- One track: the Save dialog opens with the pattern's name, and what you type there is used.
- **Default** (right of the field) puts back Bitwig's own naming for the shown case (`[Track Name]`, or `[Project Name] [Year]-[Month]-[Day] [Hour][Minute]` for the master); with it the mod leaves Bitwig alone. While a Bus FX icon is on, the Tracks default ends with ` ([Stem Version])`, so the extra versions are named `Bass (Group FX)`.
- With Export: Cue Sections, ` - <cue name>` is added after the name, unless the pattern has `[Cue Name]` or `[Cue #]`; then the cue's name and number go there.

The patterns are kept for every project.

Built for Bitwig Studio 6.1.7 on macOS, with Patchbay. Needs the notifications framework.
