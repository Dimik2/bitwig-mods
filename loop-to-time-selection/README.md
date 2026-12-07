# Arranger: Convert Loop to Time Selection

The reverse of Bitwig's **Loop Time Selection**: the arranger's loop becomes the time selection.

**Download:** [`loop-to-time-selection-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/loop-to-time-selection-0.1.0/loop-to-time-selection-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/loop-to-time-selection-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=loop-to-time-selection&expanded=true)

## Where to find it

Right-click the loop region in the arranger's timeline and choose **Convert Loop to Time Selection**.

## First minute

1. Set a loop in the arranger.
2. Right-click the loop region and choose **Convert Loop to Time Selection**.
3. The loop's start and end are now the time selection, ready to consolidate, copy, delete or bounce. The loop itself doesn't change.

Which tracks the selection covers: the tracks of the current time selection; with none, every track.

## Shortcut

The action has no key of its own. In **Settings > Shortcuts**, category **Arranger**, give **Convert Loop to Time Selection** a key. The key works while the arranger (or another timeline editor) has focus, so a key Bitwig already uses stays Bitwig's everywhere else.

## Known limits

- In the Editor panel, the key converts that editor's loop only when a time selection already exists there (it keeps its lanes).
- One Bitwig version and platform only (below).

## Support

| Bitwig | OS | Right-click menu | Shortcut |
| --- | --- | --- | --- |
| 6.1.7 | macOS | tested live | untested |
| other versions | Windows, Linux, macOS | doesn't load | doesn't load |

## Live check

1. Right-click the loop region: the menu shows **Convert Loop to Time Selection** with Bitwig's time-selection icon.
2. With no time selection: choosing it selects the loop's range on every track.
3. With a time selection on some tracks: choosing it selects the loop's range on those tracks.
4. With a key assigned and the arranger focused: the key does the same as 2 and 3.

Requires **Framework: Actions and Menus** (`action-menu-composition-framework`).

## Changelog

- **0.1.0**: first release.

## Release

- Mod ID: `loop-to-time-selection`
- Author: BADWOR7H
- Built against: Bitwig Studio 6.1.7 / macOS
