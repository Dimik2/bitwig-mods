# Browser: Pop-up Browser Enhancements

New layouts for the pop-up browser, the one that opens when you add a device or replace a sample. They use the space Bitwig's layout leaves empty, so you see more results and more filters at once. There's also a long list of smaller improvements, most of which work with Bitwig's own layout too. The ones for stars, collections and the play button apply to the side browser as well.

**Download:** [`popup-browser-enhancements-0.1.2.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/popup-browser-enhancements-0.1.2/popup-browser-enhancements-0.1.2.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/popup-browser-enhancements-0.1.2) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=popup-browser-enhancements&expanded=true)

## Layouts

Right-click in the pop-up browser and choose **Pop-up Browser Layout**. The open browser changes right away. You can also choose the layout in **Settings > Mods > Pop-up Browser Enhancements**.

Each layout keeps its own window size, divider positions and collapsed info pane.

**Split** (the default): title and search at the top, filters and results side by side, info at the bottom.

<details>
<summary>Screenshot: Split</summary>

![Split: title and search at the top, filters at the left, results at the right, info at the bottom](split.png)

</details>

**Stack**: everything from top to bottom, so names and paths get the full width.

<details>
<summary>Screenshot: Stack</summary>

![Stack: search, filters, results and info from top to bottom](stack.png)

</details>

**Sidebar**: filters and info at the left, results at full height at the right.

<details>
<summary>Screenshot: Sidebar</summary>

![Sidebar: filters and info at the left, results at the right](sidebar.png)

</details>

**Bitwig's Default**: Bitwig's own layout, for when you only want the improvements below.

The sources are in a row at the top. To have them at the left, as in Bitwig, switch off **Sources at the Top** in the same menu.

## Also, in every layout

**Finding things**

- **Back button**, left of the search field: returns to what you had before you opened a device's presets, chose another source or changed a filter, with your filters, search text and selected result. Up to 30 steps.
- **Samples**: the filter you had open last time is open again.
- **Full folder paths** in the info pane: long folder names continue on the next line instead of being cut off.
- **Switching layouts** in the open browser keeps your filters, search and Back steps.

**Results**, in the side browser too

- **Stars line up**, whether or not a device has presets.
- **Every collection shows**, where Bitwig shows a single "many collections" icon for more than four.
- Collection dots sit to the left of the star, evenly spaced.
- **Play and stop take the place of a sample's icon**, so they don't cover its name, star or collections. You can still drag a sample by its icon.

**Window**

- **Remembers its position**: drag it by its empty area and it opens there next time.
- **Double-click the empty area** to center it from left to right.
- **Resizes from every edge and corner** once you've moved it.
- **Sources at the Top**: the sources are in a row above everything, so the browser gets their width. You can switch it off.

**Collapsed view**

- Keeps its **search field** and shows **8 results** instead of 3 or 4.
- Gets wider for a long search, and doesn't shrink when nothing is found.
- Cancel and OK are at the bottom right, close together.

![The collapsed view with its search field](collapsed.png)

## Also, in Split, Stack and Sidebar

- **One title line** with the source's icon and name, the Instrument, Audio FX and Note FX buttons and the star, instead of a big icon with empty space around it.
- **Larger search text**, so what you type stands out from the results.
- **Collapsible info pane**, with the arrow in its header.
- **The info pane adapts**: in a wide window, Split and Stack put the details side by side, so the lists get more height. It also grows a little when that's enough to show everything without scrolling.
- **The left pane keeps its share of the width** when you resize the window (Split and Sidebar). Double-click a divider to reset it.
- **Live Preview, Cancel and OK** stay in the same place in all three layouts.

<details>
<summary>Screenshot: a sample in Split</summary>

![A sample in Split, with its full folder path](split-sample.png)

</details>

<details>
<summary>Screenshot: a sample in Sidebar</summary>

![The same sample in Sidebar, where the path continues on more lines](sidebar-sample.png)

</details>

## Settings

**Settings > Mods > Pop-up Browser Enhancements**

- **Layout**: Split, Stack, Sidebar or Bitwig's Default. Used the next time the browser opens.
- **Sources at the Top**: on by default. Off, they are at the left, as in Bitwig.
- **Customize Fonts (Right-Click Menu)**: adds the title's font, size and capitals and the search text's size to the layout menu. Off by default.
- **Remember Position (Double-Click Empty Space to Center)**: on by default. Switching it off forgets the place.

## Good to know

- Back starts over when the browser closes. Selecting another result isn't a step of its own.
- Before you remove the mod, switch to Bitwig's Default and open the pop-up browser once for devices and once for samples. Bitwig saves the window's size for each, and this puts its own sizes back.

## Changelog

- **0.1.2**: first release.

## Release

- Mod ID: `popup-browser-enhancements`
- Author: BADWOR7H
- Needs: Framework: Settings (`preferences-composition-framework`)
- Built against: Bitwig Studio 6.1.7 / macOS
