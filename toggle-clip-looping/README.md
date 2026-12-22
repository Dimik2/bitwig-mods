# Commands: Toggle Clip Looping

Select one or more clips, press your shortcut, and their Looping turns on or off, without a trip to the Inspector. Works in the arranger and the clip launcher.

**Download:** [`toggle-clip-looping-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/toggle-clip-looping-0.1.0/toggle-clip-looping-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/toggle-clip-looping-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=toggle-clip-looping&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay frameworks Actions and Menus (`action-menu-composition-framework`) and Notifications (`notifications-framework`).

## How to use it

1. In **Settings > Shortcuts**, category **Editing**, give **Toggle Clip Looping** a key. It has none of its own. It's also in the Commander.
2. Select a clip.
3. Press your key. Press it again to switch back.

## Good to know

- With several clips selected, all of them end up the same: if Looping is off on any of them, it turns on for all; if it's on for all, it turns off for all. That is one Undo step.
- With notes or audio events selected in the Editor panel, it toggles the clip they are in.
- With no clip selected, nothing changes and a message says so.

## Changelog

- **0.1.0**: first release.
