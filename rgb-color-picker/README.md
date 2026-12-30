# Interface: RGB Color Picker

Give tracks, clips, scenes and cue markers any color, not only the ones in Bitwig's palettes. The swatches in the Inspector and in right-click menus become a color field of the same size: one drag sets the color, and you see it on the track or clip while you drag.

**Download:** [`rgb-color-picker-0.1.0.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/rgb-color-picker-0.1.0/rgb-color-picker-0.1.0.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/rgb-color-picker-0.1.0) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=rgb-color-picker&expanded=true)

![Dragging in the picker recolors a clip, Option-drag changes the saturation, and a pasted hex code sets an exact color](demo.gif)

Built for Bitwig Studio 6.1.7 on macOS. Needs no frameworks.

## How to use it

- **Pick a color:** drag in the field. Left to right is the hue, top to bottom goes from white to dark. The whole drag is one Undo step, and Escape while dragging brings the old color back.
- **Change the saturation:** drag the slim slider at the left. Or hold Option (Alt on Windows and Linux) while dragging in the field and move up or down, so any color takes a single drag.
- **Type or paste a color:** double-click the hex code in the field, enter another one and press Enter. `#4A7CD1`, `4A7CD1` and `#FFF` all work.
- **Remove a color:** click the x. The track or clip goes back to the color Bitwig gives it.

## Back to the swatches

The arrow beside the picker opens Bitwig's palette menu. **RGB Picker** at the top switches between the picker and the swatches, and choosing any palette brings the swatches back too.

## Good to know

- Bitwig draws very dark colors lighter than they are: black shows as a dark grey. The field ends at the darkest shade Bitwig draws, so the color you pick is the color you see. A darker hex code becomes that shade.
- For a track or clip without a color of its own, the picker shows the color Bitwig uses for it.
- Colors are saved the way Bitwig saves its own, so projects look the same without the mod.

## Changelog

- **0.1.0**: first release.
