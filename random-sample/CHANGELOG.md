# Changelog: Browser: Random Sample from Results

## 1.1.0 (2026-12-15)

- **Selected clips:** with arranger clips selected (Cmd+click or a mouse-drag rectangle), every one of them is replaced by the same random sample, wherever the mouse is. With nothing selected, it works on what's under the mouse, as before.
- **One Undo step:** one Cmd+Z puts back all the replaced clips at once, with no extra clip left behind.
- **Clip lengths:** each new clip is as long as the sample, but stops where the next replaced clip on its track starts, so new clips never overlap.
- **Settings:** a new page in Settings > Mods with **Replaced clips keep their length** (off) and **Replaced clips are linked clips** (on). Turn linked clips off to make each replaced clip its own clip.
- **Several Samplers:** with 2 or more Samplers selected, they all get the same sample.
- The right-click menu shows **Replace with…** whenever clips are selected.
- Needs Framework: Settings (`preferences-composition-framework`) as well.

## 1.0.0 (2026-12-12)

First release: a random audio file from the side browser's current results, on an arranger lane or into a Sampler, from a shortcut or the right-click menus. Press again to reroll.
