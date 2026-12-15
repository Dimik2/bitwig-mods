# Arranger: Select All Tracks in this Group

Bitwig's Select All selects every track in the project. This mod adds **Select All Tracks in this Group** to the track right-click menu, with the same icon as Select All. It selects every track inside the group, so you can arm, colour, route or edit them together.

**Download:** [`select-group-tracks-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/select-group-tracks-0.1.0/select-group-tracks-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/select-group-tracks-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=select-group-tracks&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay Actions framework (`action-menu-composition-framework`).

## How to use it

- Right-click a group track and choose **Select All Tracks in this Group**.
- Right-click a track inside a group and choose the same row: "this group" is then the group that holds the track.
- With several tracks selected, the tracks of each of their groups are selected together.
- It is also a Bitwig action under Selection, so you can give it a key in Settings > Shortcuts or run it from the Commander. There it works on the current track selection.

## What gets selected

- Every track inside the group, at any depth: its tracks, the groups nested in it, and the tracks inside those.
- The group track itself is not selected.
- Tracks outside the group are deselected.
- The row doesn't show for tracks at the top level of the project, since they aren't in a group.

## Changelog

- **0.1.0**: first release.
