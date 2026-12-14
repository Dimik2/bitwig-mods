# Inspector: Default Track Monitoring

Bitwig starts every new track with the monitor mode **Auto**, so a new audio track starts monitoring its input the moment you arm it. This mod lets you choose the mode new audio and hybrid tracks start with. By default, new audio tracks start with monitoring **Off**.

![The mod's settings](settings.png)

**Download:** [`new-track-monitoring-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/new-track-monitoring-0.1.0/new-track-monitoring-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/new-track-monitoring-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=new-track-monitoring&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay Settings framework (`preferences-composition-framework`).

## Settings

Settings > Mods > Default Track Monitoring:

- **Monitoring on new audio tracks** (Off): Off, Auto or On.
- **Monitoring on new hybrid tracks** (Auto, Bitwig's own): Off, Auto or On.

Changes apply to the next track you create, without a restart. Instrument tracks keep Bitwig's Auto.

## Good to know

- Only brand-new tracks get the mode: tracks made with Create Audio Track (or Hybrid), added next to the selected track, made by a controller script, or Bitwig's first tracks in a new project. Tracks in projects you open, pasted or duplicated tracks, and tracks you convert to another type keep their mode.
- You can still change any track's monitoring by hand as before.

## Changelog

- **0.1.0**: first release.
