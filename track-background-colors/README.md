# Arranger: Track Background Colors

Since version 6, Bitwig colors the background of arranger tracks by the group they're in. This mod lets you choose which color that is and how strong, or turn it off.

**Download:** [`track-background-colors-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/track-background-colors-0.1.0/track-background-colors-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/track-background-colors-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=track-background-colors&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay framework Settings (`preferences-composition-framework`).

## Settings

In **Settings > Patchbay > Track Background Colors**. Changes show at once.

**Color tracks by**

- **Parent group (Bitwig's default):** the color of the group the track is in.
- **Track's own color:** every track shows its own color, also outside groups.
- **Top-level group:** everything inside a group has one color, however many groups are nested in it.
- **Group tracks only:** only group tracks are colored, so they stand out like headers.
- **No color:** plain grey backgrounds.

**Color strength (%):** how much of the color is mixed into the background. Bitwig's own is 9.

**Same color for a group and its tracks:** colors the group track like the tracks inside it, so they read as one block. Off, as in Bitwig, the group track stays grey, or has the color of the group around it. For **Parent group** and **Top-level group**.

## Good to know

- Until you change a setting, the arranger looks as it does without the mod.
- A track without a color of its own uses its group's color, as in Bitwig.
- Only the drawing changes. Your tracks' colors and your projects stay as they are.

## Changelog

- **0.1.0**: first release.
