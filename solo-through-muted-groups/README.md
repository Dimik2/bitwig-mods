# Mixer: Solo Plays Through Muted Groups

In Bitwig a soloed track stays silent when a group around it is muted. With this mod, solo wins: soloing a track inside a muted group unmutes that group, so you hear the track. When nothing inside the group is soloed anymore, the group is muted again.

## What it does

- Solo a track inside a muted group: the group's Mute turns off, and the track plays through the group's channel and its devices as usual. The group's other tracks stay silent, because they aren't soloed.
- Groups inside groups: every muted group around the soloed track is unmuted.
- A soloed group inside a muted group counts too: the outer group is unmuted.
- Unsolo (or solo something outside the group): the groups the mod unmuted are muted again.
- Works for solo clicks, Exclusive Solo, the Solo commands and shortcuts, a controller's solo button, and Solo for selected tracks.

## What it leaves alone

- A group you solo itself stays muted if it's muted, as in Bitwig.
- A track that is muted itself stays muted when you solo it, as in Bitwig.
- Groups you unmuted yourself are never muted by the mod.
- A group whose Mute is automated: the automation wins over the solo, so where the automation mutes the group, the soloed track inside stays silent. When the solo ends, the mod restores automation control on the group, so you don't need to press Restore Automation Control.

## Good to know

- You see the group's Mute button turn off while its track is soloed, because the group really is unmuted then.
- Saving while a group is unmuted this way: the saved file keeps the group muted. Nothing changes in the open project, so there's no gap in the sound, no undo step and no unsaved-changes mark.
- Bitwig keeps Solo out of undo history but records Mute, so the mod's unmute is an undo step: one Cmd+Z right after a solo mutes the group again, and Cmd+Shift+Z unmutes it.
- If you mute the group by hand while a track inside it is soloed, the mod leaves it muted until the next solo change.

Bitwig Studio 6.1.7, macOS.
