# Interface: Liquid Glass

Turns Bitwig's solid grey interface into see-through glass on macOS: panels, lists, devices, buttons, menus and tooltips, each as solid or as clear as you like. macOS only; on other systems it does nothing.

**Download:** [`liquid-glass-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/liquid-glass-0.1.0/liquid-glass-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/liquid-glass-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=liquid-glass&expanded=true)

![Bitwig Studio with the Liquid Glass mod: see-through panels, devices and a right-click menu](screenshot.png)

*The rounded panel corners come from Framework: Interface, not from this mod.*

## A first minute

1. Open **Settings > Mods > Liquid Glass**.
2. Under **Behind the window**, choose what shows through: Liquid Glass, Liquid Glass clear, frosted blur or your wallpaper's tint.
3. Pick an **Opacity preset**, then move the sliders to taste. Everything applies at once.
4. If what is behind the window gets in the way, raise **Blur** or lower **Luminance**.

## Settings

- **Blur** and **Luminance** change only what is behind the window: more blurred, darker or lighter. Panels keep their colours.
- **Opacity preset**
  - *Keep the darks*: lists, lanes and the workspace stay dark, bars and devices turn to glass.
  - *See through the darks*: the opposite, with the lighter panels letting a little through.
- **Overall opacity** makes everything clearer or more solid at once and keeps the proportions of the sliders below it. Dialogs aren't affected, so Settings stays readable.
- **Opacity sliders** for the toolbar and bottom bar, toolbar buttons, grey panels, black panels, workspace background, track lanes, devices, buttons, knobs, panel outlines, menus and tooltips, and dialogs.
- **See-through** switches turn the glass off for a whole area, such as the mixer or the browser.

Blur, Luminance and Overall opacity are remembered separately for each backdrop.

## Good to know

- Liquid Glass needs macOS 26 or newer. On older versions the mod uses frosted blur instead.
- Menus and tooltips show Bitwig itself, blurred, underneath them. Dialogs, the Dashboard and Settings included, are part of Bitwig's window, so they show what is behind the whole window.
- Undocked panels and dialogs that open in a window of their own stay solid.
- Themes and other interface mods keep working: only dark greys turn to glass, colours stay.
- With Framework: Interface installed, its rounded panel corners turn to glass too. It isn't needed.

## Requirements

Framework: Settings. Patchbay Launcher installs it for you.

## Credits

Inspired by dreirox's Liqwig Glass for Windows.

## Changelog

**0.1.0** First release.
