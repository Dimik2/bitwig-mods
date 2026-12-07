# Interface: Click Away Keeps Typed Value

When you type into a Bitwig field (an Inspector value, the tempo, a length in Export Audio) and then click somewhere else, Bitwig throws away what you typed. With this mod the click keeps it, the same as pressing Enter.

**Download:** [`commit-typed-values-0.3.1.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/launcher-names-2026-12-02/commit-typed-values-0.3.1.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/launcher-names-2026-12-02) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=commit-typed-values&expanded=true)

- Enter: keeps the value (unchanged).
- Escape: throws it away (unchanged).
- Clicking anywhere else, including another field or another app: keeps the value (new).

## Bitwig versions and platforms

From 0.3.0 the mod is written against Bitwig 6.1.4's names, so Patchbay translates it to every Bitwig version and platform it supports (6.0 to 6.1.7 on Windows, macOS and Linux).

- Tested: 0.2.0 on macOS, Bitwig 6.1.7.
- 0.3.0 on other versions and platforms isn't tested yet. If Patchbay greys it out or refuses it, please open an issue with your Bitwig version, your platform and Patchbay's message.

## How it works

Typing into a field opens a small text popup over it. When that popup closes for any reason other than Enter or Escape, Bitwig checks whether a mouse press caused the close and, if so, cancels. The mod replaces that one check in both of Bitwig's typing popups (the number-field one and the text-field one), so the popup always commits. Escape goes through its own cancel path and is untouched.

Two `REPLACE_CALL` hooks, no settings. The log gets one `[commit-typed-values] active: …` line per session.

## Notes

- Clicking a dialog's Cancel button while a field still has typed text commits that text first, then cancels the dialog.
- Fields that already kept their text on click-away (renaming, browser search) behave as before.
