package com.warlonmhite.hempdustry.block.custom;

import com.github.bsideup.jabel.Desugar;

/**
 * How a loader counts fluid, and where the levels of a three-level tank fall in it: {@code bucket} units to a
 * bucket and {@code bottle} to a bottle (Forge 1,000 and 250 millibuckets, Fabric 81,000 and 27,000 droplets).
 * A Hydro Tray and a Dehumidifier hold three levels, the three of a water cauldron, a bucket for all three: level
 * {@code n} is reached at {@code n} thirds of a bucket, rounded down ({@link #levels}). On Fabric every level is a
 * bottle; on Forge they fall at 333, 666 and 1,000 mB, so the third is a millibucket larger and the three make
 * the whole bucket, never 999. A level drained from one is a level in the other, and a bucket's worth piped from a
 * full Dehumidifier fills an empty tray and leaves nothing behind.
 */
@Desugar
public record WaterUnits(long bucket, long bottle) {
    /** The levels of a Hydro Tray or a Dehumidifier. */
    public static final int LEVELS = 3;

    /** The water in {@code levels} whole levels: that many thirds of a bucket, rounded down. */
    public long levels(int levels) {
        return levels * bucket / LEVELS;
    }

    /** The whole levels {@code amount} fills, at most {@link #LEVELS}. */
    public int levelsIn(long amount) {
        int levels = 0;
        while (levels < LEVELS && levels(levels + 1) <= amount) {
            levels++;
        }
        return levels;
    }
}
