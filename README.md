# BADWOR7H's Bitwig mods

Mods for [Bitwig Studio](https://www.bitwig.com/), built for the [Patchbay](https://github.com/shaboogen-dev/Patchbay) mod loader (BML).

| Mod | What it does | Version | Built for |
| --- | --- | --- | --- |
| [Fields: Click Away Keeps Typed Value](commit-typed-values/) | Clicking away from a field you're typing into keeps the value, like Enter. | 0.2.0 | Bitwig 6.1.7, macOS |

## Installing

1. Install Patchbay and run Bitwig through it once.
2. Download the mod's ZIP from [Releases](https://github.com/Dimik2/bitwig-mods/releases).
3. Quit Bitwig, then unzip the mod into the `mods` folder of your newest BML install. On macOS, this Terminal command does it (change the ZIP path if yours differs):

   ```
   M="$(ls -d "$HOME/Library/Application Support/PatchbayLauncher/installs"/BML-*-macos | sort -V | tail -1)/mods"; echo "installing into: $M"; rm -rf "$M/commit-typed-values" && unzip -q -o ~/Downloads/commit-typed-values-0.2.0.zip -d "$M" && grep '"version"' "$M/commit-typed-values/mod.json"
   ```

4. Start Bitwig through Patchbay.

## Bitwig versions

Mods hook into Bitwig's internal code, which changes with every Bitwig release and differs between platforms. Each mod lists the exact Bitwig version and platform it was built for. On any other version it may not load until it's rebuilt.

## Building from source

Each mod folder has `src/`, `mod.json` and `build.json` in the layout of [shaboogen-dev/Mods](https://github.com/shaboogen-dev/Mods), and builds with the Patchbay mod kit as described in [Patchbay's SDK docs](https://github.com/shaboogen-dev/Patchbay/tree/main/docs/sdk).
