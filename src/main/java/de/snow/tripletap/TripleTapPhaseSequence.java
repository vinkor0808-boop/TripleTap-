package de.snow.tripletap;
/** Pure, deterministic two-phase transaction sequencing; independent of Minecraft classes. */
public final class TripleTapPhaseSequence {
    public enum Decision { WAIT, START_PART2, FINISH }
    private TripleTapPhaseSequence() {}
    public static Decision evaluate(boolean part1, boolean attackResolved,
                                    boolean totemTracking, boolean skipPart2IfTotemMiss,
                                    boolean totemPopObserved, int resolvedTicks,
                                    double totemHitDelay, double airWait, double stepDelay) {
        if (!attackResolved) return Decision.WAIT;
        if (!part1) return Decision.FINISH;
        if (totemTracking && skipPart2IfTotemMiss && !totemPopObserved) {
            return resolvedTicks >= 12 ? Decision.FINISH : Decision.WAIT;
        }
        double delay = totemTracking && totemPopObserved ? totemHitDelay : airWait;
        if (!Double.isFinite(delay)) delay = 0.0;
        if (!Double.isFinite(stepDelay)) stepDelay = 0.0;
        int requiredTicks = Math.max(1, (int) Math.ceil(Math.max(delay, stepDelay)));
        return resolvedTicks >= requiredTicks ? Decision.START_PART2 : Decision.WAIT;
    }
}
