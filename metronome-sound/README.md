# Transport: Metronome Sound

Bitwig's metronome is a short, bright square-wave click, and its sound can't be changed. This mod lets you choose something softer or more tonal in Settings.

**Download:** [`metronome-sound-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/metronome-sound-0.1.0/metronome-sound-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/metronome-sound-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=metronome-sound&expanded=true)

## Settings

**Settings > Mods > Metronome Sound**. Changes are heard right away.

- **Bitwig Default**: Bitwig's own click, untouched. The mod starts with this one, so pick a sound after installing.
- **Filtered**: Bitwig's click with the lows and highs cut. In the **Frequency Range** pad, drag left or right to move the range, up to widen it and down to narrow it. Double-click resets it.

  ![Filtered, with its Frequency Range pad](filtered.png)

- **Resonant Ping**: the click rings a tuned resonator, so it becomes a short note. **Pitch** goes from 100 to 1500 Hz, **Length** from 20 to 500 ms. The downbeat stays the stronger one.

  ![Resonant Ping, with Pitch and Length](ping.png)

The choice is the same for every project and is kept when you restart Bitwig.

## How it works

The mod sends the metronome through a **hidden FX chain**: a hidden track with Bitwig's own devices on it, two Filters for Filtered and a Resonator Bank for Resonant Ping. The click itself is still Bitwig's, so timing, pre-roll, ticks and the metronome volume work as before.

- **No added latency:** Bitwig reports 0 samples for the chain with either sound.
- **Nothing in your projects:** the hidden track isn't saved, so projects open as usual without the mod.

## Good to know

- When you open a project, the chosen sound comes in after a few seconds. Until then you hear Bitwig's click.
- Around 460-520, 800 and 980 Hz, Resonant Ping's downbeat stands out less than at other pitches.

## Changelog

- **0.1.0**: first release.

## Release

- Mod ID: `metronome-sound`
- Author: BADWOR7H
- Needs: Framework: Settings (`preferences-composition-framework`)
- Built against: Bitwig Studio 6.1.7 / macOS
