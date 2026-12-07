# Piano Roll: Consolidate Notes

Bitwig's Consolidate, for selected notes. Select notes in the Editor's Tracks view, right-click one and choose **Consolidate**: everything from the first selected note's start to the last one's end becomes one clip on each of their tracks, exactly as Bitwig's own Consolidate does on a time selection there. One Undo step.

**Download:** [`consolidate-notes-0.2.1.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/launcher-names-2026-12-02/consolidate-notes-0.2.1.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/launcher-names-2026-12-02) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=consolidate-notes&expanded=true)

## Cmd+J

The action has no key of its own. In **Settings > Shortcuts**, category **Detail Editor**, give **Consolidate Selected Notes** the key Cmd+J (Ctrl+J on Windows and Linux). Cmd+J already belongs to Bitwig's Consolidate, so when Bitwig asks, choose **Add**: the key then runs this mod's action while a note editor has focus and stays Bitwig's Consolidate everywhere else. The **Add** button comes from the mod **Shortcuts: Share a Key** (`shortcut-share-key`).

Requires **Framework: Actions and Menus** (`action-menu-composition-framework`).

## Release

- Mod ID: `consolidate-notes`
- Author: BADWOR7H
- Built against: Bitwig Studio 6.1.7 / macOS
