# Fields: Click Away Keeps Typed Value

When you type into a Bitwig field (an Inspector value, the tempo, a length in Export Audio) and then click somewhere else, Bitwig throws away what you typed. With this mod the click keeps it, the same as pressing Enter.

- Enter: keeps the value (unchanged).
- Escape: throws it away (unchanged).
- Clicking anywhere else, including another field or another app: keeps the value (new).

Built for Bitwig Studio 6.1.7 on macOS.

## How it works

Typing into a field opens a small text popup over it. When that popup closes for any reason other than Enter or Escape, Bitwig checks whether a mouse press caused the close and, if so, cancels. The mod replaces that one check in both of Bitwig's typing popups (the number-field one and the text-field one), so the popup always commits. Escape goes through its own cancel path and is untouched.

Two `REPLACE_CALL` hooks, no settings. The log gets one `[commit-typed-values] active: …` line per session.

## Notes

- Clicking a dialog's Cancel button while a field still has typed text commits that text first, then cancels the dialog.
- Fields that already kept their text on click-away (renaming, browser search) behave as before.
