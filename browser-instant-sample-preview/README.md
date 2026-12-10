# Browser: Instant Sample Preview

Arrow through samples in the browser and hear every one right away, at any speed.

**Download:** [`browser-instant-sample-preview-1.0.1.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/browser-instant-sample-preview-1.0.1/browser-instant-sample-preview-1.0.1.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/browser-instant-sample-preview-1.0.1) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=browser-instant-sample-preview&expanded=true)

## Why

Bitwig's browser holds back each new selection for **300 ms** whenever you move faster than that: it only passes the selection on to the preview once you've paused. Press down more than about three times a second (faster than quarter notes at 180 BPM) and you hear nothing until you stop; hold the arrow and nothing plays at all. It has been that way since at least Bitwig 3, and it doesn't depend on how fast your drive is.

## What it changes

- The browser passes every selection on at once, so each sample starts as you reach it, about 30 ms after the key press on a fast drive.
- Holding the arrow plays through the list, one sample per key repeat.
- The preview player's own wait between quick selections is cut from 100 ms to 20 ms.
- In **Sync to project** preview mode Bitwig loads each file twice before playing it, the second time to analyse its tempo more accurately. The mod plays it after the first load. If a synced loop ever previews at a slightly wrong tempo, this is why.

There's nothing to switch on: install it and browse.

## Good to know

- On slow network or USB drives every sample you pass is now loaded, where Bitwig used to skip the ones you went past quickly.
- The same applies when you scroll the browser with a hardware controller's encoder.

## Changelog

- **1.0.1**: built against Bitwig 6.1.7 instead of 6.1.10. Nothing else changed.
- **1.0.0**: first release.

## Release

- Mod ID: `browser-instant-sample-preview`
- Author: BADWOR7H
- Built against: Bitwig Studio 6.1.7 / macOS
