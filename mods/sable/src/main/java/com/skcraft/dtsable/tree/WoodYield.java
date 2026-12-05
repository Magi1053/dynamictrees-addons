package com.skcraft.dtsable.tree;

/**
 * Volume accounting for log-sized wood. Twigs pay sticks outside this budget.
 *
 * A body carries one unpaid volume per branch-block type, normalised to the tree's base
 * radius (see {@link #volumeForRadius(int, int)}). Wood that leaves the body
 * becomes credit; whole logs are paid from credit as soon as it holds one.
 * Sub-log volume stays unpaid; it never becomes sticks or consumes a future log.
 */
public final class WoodYield {
    public static final int FULL_LOG_VOLUME = 4_096;

    private WoodYield() {}

    /** Whole logs paid now and the volume still owed to the body afterwards. */
    public record Payment(int logs, int remainingUnpaid) {
        public int paidVolume() {
            return logs * FULL_LOG_VOLUME;
        }
    }

    public static boolean isTwig(int radius) {
        return radius > 0 && radius < WoodThickness.THRESHOLD;
    }

    /** Twigs yield sticks directly, so their wood never accumulates into log credit. */
    public static int logVolumeForRadius(int radius, int baseRadius) {
        return isTwig(radius) ? 0 : volumeForRadius(radius, baseRadius);
    }

    /** Thinnest base radius that still counts as a grown trunk for normalisation. */
    public static final int MIN_UNIT_RADIUS = WoodThickness.THRESHOLD;

    /**
     * Volume of one grown block, normalised to the tree it came from.
     *
     * {@code unit} is the tree's base radius clamped to 4..8: the thickest block of any grown
     * species is one log. Every block pays by cross-section relative to that unit,
     * {@code (radius / unit)²}, which is DT's own area rule rescaled per tree. A thin species'
     * trunk pays about one log per block while its twigs still pay almost nothing; a mega core
     * above radius 8 pays several logs. Linear-in-radius was tried and paid half a birch's yield
     * from radius 1-3 canopy twigs.
     */
    public static int volumeForRadius(int radius, int baseRadius) {
        if (radius <= 0) return 0;
        int unit = Math.clamp(baseRadius, MIN_UNIT_RADIUS, WoodThickness.PRIMARY);
        return (int) Math.round(FULL_LOG_VOLUME * (double) (radius * radius) / (unit * unit));
    }

    /** Dynamic Trees' own volume for a radius-8 trunk: cross-section area only. */
    public static int volumeForRadius(int radius) {
        return volumeForRadius(radius, WoodThickness.PRIMARY);
    }

    /** Applies the species loot scale the same way DT does once per felled tree. */
    public static int scaledVolume(int rawVolume, double scale) {
        if (rawVolume <= 0 || scale <= 0.0) return 0;
        return (int) Math.round(rawVolume * scale);
    }

    /**
     * @param unpaid          volume still owed for this branch type before the break
     * @param remainingVolume scaled volume of this branch type still standing in the body after the break
     */
    public static Payment pay(int unpaid, int remainingVolume) {
        int owed = Math.max(0, unpaid);
        int credit = Math.max(0, owed - Math.max(0, remainingVolume));
        int logs = credit / FULL_LOG_VOLUME;
        return new Payment(logs, owed - logs * FULL_LOG_VOLUME);
    }

    /** Whole-log entitlement that follows wood to a split body, without losing a log to independent rounding. */
    public static int splitShare(int unpaid, int movedVolume, int totalRemainingVolume) {
        if (unpaid <= 0 || movedVolume <= 0) return 0;
        if (movedVolume >= totalRemainingVolume) return unpaid;
        // Splitting fractional debts independently would round down a log in each body.
        // Move whole-log entitlements; leave the fractional credit with the source.
        return (int) ((long) (unpaid / FULL_LOG_VOLUME) * movedVolume / totalRemainingVolume)
                * FULL_LOG_VOLUME;
    }
}
