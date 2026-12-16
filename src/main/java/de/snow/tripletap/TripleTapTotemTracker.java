package de.snow.tripletap;
/** Pure gate for Totem events: only the captured target's Part-1 window can affect sequencing. */
public final class TripleTapTotemTracker {
    private TripleTapTotemTracker() {}
    public static boolean accepts(boolean enabled, boolean part1Active, boolean sameTarget) {
        return enabled && part1Active && sameTarget;
    }
}
