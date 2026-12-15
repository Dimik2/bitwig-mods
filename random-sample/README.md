# Browser: Random Sample from Results

Puts a random audio file from the side browser's current results where the mouse is: on an arranger lane, or into a Sampler. Whatever the browser shows right now (its location or folder, filters and search text) is what it picks from.

**Download:** [`random-sample-1.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/random-sample-1.1.0/random-sample-1.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/random-sample-1.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=random-sample&expanded=true)

![Random samples on an arranger lane and in a Sampler, rerolled with a shortcut](demo.gif)

## Use

1. In the browser panel, narrow the results the way you'd browse by hand: type a word (*top loop*, *kick*, *vox*), pick a folder or set filters. With an empty search field, every audio file there counts.
2. Point at a place and press the shortcut, or right-click it:
   - **Empty arranger space:** a new clip at the start of the bar under the mouse.
   - **An arranger clip:** that clip is replaced, at its start. Press again to reroll.
   - **A Sampler,** anywhere on the device: its sample is replaced. The device and its settings stay.
3. Not happy? Press again. Each pick is one Undo step.

### Several clips or Samplers at once

Selected arranger clips (Cmd+click or a mouse-drag rectangle) always win: wherever the mouse is, every selected clip is replaced by the same random sample, and one Undo puts them all back. With no clip selected, it works on what's under the mouse: a clip, empty arranger time, a track's device chain or a Sampler. With 2 or more Samplers selected (and no clips), run it over one of them and they all get the same sample.

In Settings > Mods > Random Sample from Results:
- **Replaced clips keep their length** (off by default): each new clip gets the length of the clip it replaces. Off, each new clip is as long as the sample, but stops where the next replaced clip starts.
- **Replaced clips are linked clips** (on by default): off makes each replaced clip its own clip.

Give **Insert Random Sample from Browser Results** a key in Settings > Shortcuts (under Browser). In right-click menus it's **Insert…** over empty space and **Replace with…** over a clip or a loaded Sampler, with a dice icon.

## Good to know

- Only audio files are picked, never the same one twice in a row.
- It never replaces a whole device. Pointed anywhere it can't load a sample, it says where to point.
- It needs the browser panel open, since it picks from its results.

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## Release

- Mod ID: `random-sample`
- Author: BADWOR7H
- Needs: Framework: Actions and Menus, Framework: Notifications, Framework: Settings
- Built against: Bitwig Studio 6.1.7 / macOS
