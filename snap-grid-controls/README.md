# Interface: Snap & Grid Controls

Bitwig 6 moved the snap modes and the beat grid into the editor's Settings menu. This mod brings Bitwig 5's one-click controls back, in Bitwig's own look.

**Download:** [`snap-grid-controls-1.0.2.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/snap-grid-controls-1.0.2/snap-grid-controls-1.0.2.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/snap-grid-controls-1.0.2) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=snap-grid-controls&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay Settings framework (`preferences-composition-framework`).

## Snap buttons

The editor's side column (bottom right of the arranger and the editors) reads, top to bottom:

| Button | Bitwig 6 menu item | Shortcut |
|---|---|---|
| Follow Playback | moved above Snap, as in the Settings menu | |
| Snap | Time Snapping, with Bitwig 5's icon | S |
| Grid | Snap to Beat Grid | Shift+, |
| Grid Offset | Snap Relative to Original Event | Shift+. |
| Events | Snap to Other Events | Shift+/ |
| Adaptive (optional, off by default) | Adaptive beat grid | |

Below them, the rest of the column as Bitwig has it (Auto-Fades in audio editors, Settings).

The mode buttons use Bitwig's own icons (Bitwig 5's, still shipped with Bitwig 6), lit while on and dimmed while off like the editor's tool buttons. They work whether Time Snapping is on or off. Bitwig 5's Snap icon replaces Bitwig 6's wherever Bitwig shows it.

## Grid label

The grid label in the editor's scroll bar (e.g. `[1/16]`):

- **Click**: switches the adaptive grid (follows zoom) on or off.
- **Drag** up for a finer grid, down for a coarser one, from 8/1 to 1/64.
- **Alt/Option+drag**: straight, triplet, quintole, septole (up towards septole; it stops at both ends).

Like Bitwig's Beat Grid menu, dragging switches the adaptive grid off. Hovering the label lists all three in Bitwig's info bar. The label keeps working when the scroll bar's zoom area is over it.

## Settings

Settings > Mods > Snap & Grid Controls:

- Snap mode buttons: Grid, Grid Offset, Events (on; requires a Bitwig restart);
- Adaptive Grid button (off; requires a Bitwig restart);
- Grid label drag and click (on; works at once);
- Grid label works under the scroll bar's zoom area (on; works at once).
