# Project: Missing Files Enhancements

Makes missing files easier to get back, from the file list in Bitwig's Project panel.

**Download:** [`missing-files-enhancements-0.3.2.zip`](https://github.com/Dimik2/bitwig-mods/releases/download/missing-files-enhancements-0.3.2/missing-files-enhancements-0.3.2.zip) · [release notes](https://github.com/Dimik2/bitwig-mods/releases/tag/missing-files-enhancements-0.3.2) · [all versions](https://github.com/Dimik2/bitwig-mods/releases?q=missing-files-enhancements&expanded=true)

Built for Bitwig Studio 6.1.7 on macOS. Needs the Patchbay frameworks Actions and Menus (`action-menu-composition-framework`) and Notifications (`notifications-framework`).

## Find All finds more

Bitwig's **Find All** asks for a folder and links a file only if that folder holds exactly one file with its name. With this mod it needs no folder. It looks where the files were, in the project's folder and beside the project's other files, then in the folders around those.

- Files are recognized by their content, so renamed and moved files are found, and of several files with one name the right one is linked.
- Files converted to another lossless format (WAV, AIFF, FLAC) are found if the length and sample rate are the same.

If something is still missing, a menu opens at the button:

- **Replace … with** lists similar files, such as a converted file with another name, or an MP3 of a missing WAV, with their folder and length. Nothing uncertain is linked without you choosing it.
- **Search in a Folder…** searches a folder you choose.

Both are also in the right-click menu of a missing file.

## Locations you can click

Select a file, and the folders it is in show above the waveform preview. Click a folder to open it in Finder (or your system's file manager); the last one opens with the file selected.

A missing file shows its name and last known location the same way. Folders that no longer exist are dimmed.

## Replace a file with another format

**Replace** takes every audio format, so a WAV can be replaced with its FLAC. If the new file's audio is longer or shorter, a message says so.

## Show Clips in Arrangement

Right-click a file (or several selected ones) and choose **Show Clips in Arrangement**: every arranger clip that plays it is selected and flashes, and the arranger zooms to them. It works for any audio file in the list, missing or not. Clips in the launcher and samples in devices aren't shown.

## Changelog

- **0.3.2**: first release.
