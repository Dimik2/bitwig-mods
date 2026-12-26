# Interface: Remember Window Layout

Bitwig opens with its windows where you left them: on the same monitor, at the same size and position, and maximized if they were. Every combination of monitors has its own layout, so working on the laptop alone doesn't undo your desk setup.

**Download:** [`remember-window-layout-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/remember-window-layout-0.1.0/remember-window-layout-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/remember-window-layout-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=remember-window-layout&expanded=true)

## A first minute

1. Put Bitwig's window where you want it, for example maximized on your big monitor. With a dual or triple display profile, place each window.
2. Wait a few seconds, quit Bitwig and start it again. The windows open the same way.

There's nothing to save by hand. A layout is updated about three seconds after you move or resize a window, and when Bitwig quits.

## What it remembers

- The monitor, position, size and maximized or full screen state of each of Bitwig's main windows.
- A separate layout for each combination of monitors and for each display profile. Connect or disconnect a monitor and the layout for the new combination is used.
- The same monitors arranged differently keep their layout: each window follows its monitor.
- On monitors it hasn't seen yet, Bitwig starts maximized if it was maximized last time.

## Why Bitwig forgets

When you move a window to another monitor, Bitwig saves its new position together with the monitor it was opened on. At the next start the two don't match, so Bitwig drops the saved position and the window goes back to its default monitor. This mod works out the monitor from where the window actually is.

## Settings

**Settings > Mods > Remember Window Layout** turns it off, which gives you Bitwig's own behaviour. Saved layouts are kept.

## Good to know

- Plug-in and device windows aren't included.
- Monitors are told apart by their size and arrangement. Two desks with identical monitors in the same arrangement share one layout.
- The last 30 layouts are kept.

## Requirements

Framework: Settings. Patchbay Launcher installs it for you.

## Changelog

**0.1.0** First release.
