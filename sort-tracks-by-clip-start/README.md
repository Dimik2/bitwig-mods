# Arranger: Sort Tracks by Clip Start

Select tracks, choose **Sort Tracks by Clip Start**, and they line up in the order they come in: the track whose first arranger clip starts earliest goes on top.

**Download:** [`sort-tracks-by-clip-start-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/sort-tracks-by-clip-start-0.1.0/sort-tracks-by-clip-start-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/sort-tracks-by-clip-start-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=sort-tracks-by-clip-start&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay frameworks Actions and Menus (`action-menu-composition-framework`) and Notifications (`notifications-framework`).

## How to use it

1. Select two or more tracks.
2. Right-click one of their headers and choose **Sort Tracks by Clip Start**.

It's also in the Commander, and in **Settings > Shortcuts**, category **Arranger**, where you can give it a key. The whole sort is one Undo step.

## Good to know

- Tracks that aren't selected stay where they are. The selected ones trade places among themselves.
- A selected group moves as one, by the earliest clip on any track inside it.
- Tracks never leave their group: those selected in different groups are sorted within each group.
- Tracks whose first clips start together keep their order. Tracks with no arranger clips go last.
- Only arranger clips count, muted ones too. Clip Launcher clips and automation don't.
- Effect tracks and the master stay where they are.

## Changelog

- **0.1.0**: first release.
