# Arranger: Wider Track Drop Zones

To drop files onto a new track between two others, Bitwig makes you hit the thin line between the tracks. This mod widens that spot: near a track's top or bottom edge, Bitwig shows the "between tracks" line as if the mouse were on it, and the drop goes onto a new track there. In the middle of a track, drops land on the track as before.

**Download:** [`track-drop-zones-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/track-drop-zones-0.1.0/track-drop-zones-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/track-drop-zones-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=track-drop-zones&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay Settings framework (`preferences-composition-framework`).

## Where it works

- **Arranger:** between track rows, main tracks and effect tracks.
- **Clip launcher:** between its track rows in the Arranger view and between its track columns in the Mix view.

## Settings

Settings > Mods > Wider Track Drop Zones:

- **Wider zone between tracks for dragged files** (on): files from Finder or Bitwig's browser.
- **Wider zone between tracks for moved clips** (off): clips you drag inside Bitwig. This covers every drag that starts inside Bitwig, so devices dragged over tracks get the wider zone too.
- **Drop Zone in px from each edge** (15): 2 to 19. Past 19, the two edges of the smallest track height meet, so there's no middle left.

All settings work at once, without a restart.

## Good to know

- The mod moves the drag onto the line between the tracks before Bitwig sees it, so the line and the drop are Bitwig's own behaviour there.

## Changelog

- **0.1.0**: first release.
