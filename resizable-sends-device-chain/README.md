# Inspector: Resizable Sends & Device Chain

In the Track Inspector, Bitwig decides how much height the device chain gets and how much the sends and the fader get. With many sends or devices, one of them is always cut off. With this mod you drag the line between them.

**Download:** [`resizable-sends-device-chain-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/resizable-sends-device-chain-0.1.0/resizable-sends-device-chain-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/resizable-sends-device-chain-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=resizable-sends-device-chain&expanded=true)

![Left: the line to drag, under the track's output chooser. Right: another track, with the line dragged down](resize.png)

## How to use it

The line is just under the track's output chooser. The cursor changes when you're on it.

- **Drag up** to see more sends at once.
- **Drag down** to see more of the device chain, remote controls or modulations. It stops where the fader's volume in dB would disappear.
- **Double-click** to go back to Bitwig's own size.

The size is the same for every track and is kept when you restart Bitwig. Nothing is saved in your projects. Until you drag the line, the Inspector looks as it does without the mod.

## Pairs well with

[Panel: Streamlined Views](https://github.com/shaboogen-dev/Mods/tree/main/panel-sides) by shaboogen. Its setting **Device panel across the full width** puts the device panel under the whole window, which makes the Inspector shorter, so choosing what gets the room matters more.

## Good to know

- In a very short window the sends can still get smaller than that limit, as they do without the mod.

## Changelog

- **0.1.0**: first release.

## Release

- Mod ID: `resizable-sends-device-chain`
- Author: BADWOR7H
- Built against: Bitwig Studio 6.1.7 / macOS
