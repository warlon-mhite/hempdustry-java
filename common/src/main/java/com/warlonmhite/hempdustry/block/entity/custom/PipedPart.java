package com.warlonmhite.hempdustry.block.entity.custom;

import com.warlonmhite.hempdustry.block.custom.WaterUnits;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Fluid short of a whole measure: what a slow pipe has paid toward a tray's next level, a pot's bottle or a tub's
 * bucket, or left of a tank's level. Kept in the units of the loader that wrote it, with the bucket they were counted
 * in, so a world opened on the other loader reads it in its own, rounded down.
 */
final class PipedPart {
    private static final String PART_KEY = "part";
    private static final String PART_BUCKET_KEY = "part_bucket";

    private long amount;
    private long bucket;

    /** The part in {@code units}: as kept, or, written by the other loader, scaled to these and rounded down. */
    long in(WaterUnits units) {
        if (amount <= 0 || bucket <= 0) {
            return 0;
        }
        return bucket == units.bucket() ? amount : amount * units.bucket() / bucket;
    }

    /** Keeps {@code amount}, counted in {@code units}; returns whether anything changed, so the block entity is saved. */
    boolean set(long amount, WaterUnits units) {
        long kept = Math.max(0, amount);
        if (kept == this.amount && (kept == 0 || units.bucket() == bucket)) {
            return false;
        }
        this.amount = kept;
        this.bucket = kept > 0 ? units.bucket() : 0;
        return true;
    }

    /** Forgets the part; returns whether there was one. */
    boolean clear() {
        boolean had = amount > 0;
        amount = 0;
        bucket = 0;
        return had;
    }

    /** A block saved before pipes could pay part of a measure has none. */
    void load(ValueInput view) {
        amount = Math.max(0, view.getLongOr(PART_KEY, 0));
        bucket = Math.max(0, view.getLongOr(PART_BUCKET_KEY, 0));
    }

    void save(ValueOutput view) {
        if (amount > 0) {
            view.putLong(PART_KEY, amount);
            view.putLong(PART_BUCKET_KEY, bucket);
        }
    }
}
