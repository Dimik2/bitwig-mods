package io.github.badwor7h.trackbackgroundcolors;

/** Which track's color a lane's background takes. No Bitwig code, so it can be tested on its own. */
final class Pick {
    /** Positions in the Settings dropdown, stored as they are: add new ones at the end. */
    static final int PARENT = 0, OWN = 1, TOP = 2, GROUPS_ONLY = 3, NONE = 4;

    /** What has to be known about a project's tracks. */
    interface Tracks<T> {
        /** The group a track is in, null for a track outside any group. */
        T group(T track);

        boolean isGroup(T track);
    }

    private Pick() {
    }

    /** The track whose color the lane takes, or null for a plain lane. */
    static <T> T source(int mode, boolean groupsToo, T track, Tracks<T> tracks) {
        T group = tracks.group(track);
        switch (mode) {
            case OWN:
                return track;
            case GROUPS_ONLY:
                return tracks.isGroup(track) ? track : null;
            case NONE:
                return null;
            case TOP:
                if (group == null) return groupsToo && tracks.isGroup(track) ? track : null;
                for (T next = tracks.group(group); next != null; next = tracks.group(next)) group = next;
                return group;
            default:
                return groupsToo && tracks.isGroup(track) ? track : group;
        }
    }
}
