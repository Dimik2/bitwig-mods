# Automation: Mute On in Time Selection

Select time on one or more tracks, press your shortcut, and each track gets Mute automation that is on exactly from the start to the end of the selection.

**Download:** [`mute-on-in-time-selection-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/mute-on-in-time-selection-0.1.0/mute-on-in-time-selection-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/mute-on-in-time-selection-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=mute-on-in-time-selection&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay frameworks Actions and Menus (`action-menu-composition-framework`) and Notifications (`notifications-framework`).

## How to use it

1. In **Settings > Shortcuts**, category **Arranger**, give **Mute On in Time Selection** a key. It has none of its own. It's also in the Commander.
2. In the arranger, make a time selection over one or more tracks.
3. Press your key.

The whole edit is one Undo step, however many tracks are selected.

## Good to know

- Outside the selection, Mute stays as it was. Existing Mute automation is kept there; points inside the selection are replaced.
- Everything in the selection is muted, group tracks included.
- A track muted with its Mute button and without Mute automation is left alone: it's silent already.
- It works on the arranger's time selection, not on selected clips or a selection in the Editor panel.
- If the selection crosses the edge or the loop end of a Mute automation clip, that track is skipped and a message says so.

## Changelog

- **0.1.0**: first release.
