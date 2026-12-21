package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What a pipe may pour into the grow room, the same on both loaders: each loader's fluid handler asks here and only
 * turns the answer into its own units. <b>Fill only</b>: nothing of ours gives water or milk back to a pipe but the
 * Dehumidifier, so a pump can water a room and never drain it.
 *
 * <p>A pot takes a bottle at a time and a tub a bucket of milk, whole, as by hand: a pipe offering less is refused.
 * <b>A reservoir takes any amount</b>, and rises a level for each third of a bucket, the share of a water bucket each
 * of its three levels holds ({@link WaterUnits#levels}: the three make the whole bucket on either loader): most pipes
 * hand over a little each tick (Pipez 50 mB with no upgrade, 100 with a basic one), less than a third of a bucket,
 * and a tray that waited for a whole measure would never fill from them. What a pipe has paid past the tray's level
 * is kept for it ({@link #held}) until the next level is whole. It is kept while the world runs, not saved: a
 * restart loses less than a level of water, which no pipe can take back out.
 *
 * <p>A block refuses what it would refuse in a player's hand: a full reservoir, a tray in a world where water boils
 * away, an Infuser with milk in it. <b>A watered pot refuses too</b>, where a bottle by hand would overwater it: a
 * drip line left running must never rot the roots it feeds.
 */
public enum PipeFill {
    /** Water by the level, a third of a bucket each, into a reservoir that is not full; any amount toward one. */
    HYDRO_TRAY(false),
    /** Water by the bottle, into a dry pot. */
    GROW_POT(false),
    /** Milk by the bucket, into an empty tub: one milk still buys one cannabutter. */
    INFUSER(true);

    /** What pipes have paid past a tray's level, per world and position, in the running loader's units. */
    private static final Map<Level, Map<BlockPos, Long>> HELD = Collections.synchronizedMap(new WeakHashMap<>());

    private final boolean milk;

    PipeFill(boolean milk) {
        this.milk = milk;
    }

    /**
     * What this block holds when full, in {@code units}: a pot's bottle; a tub's bucket; a tray's three levels, a
     * bucket. A pot or a tub takes all of it at once.
     */
    public long capacity(WaterUnits units) {
        return this == GROW_POT ? units.bottle() : units.bucket();
    }

    /** Whether a pipe may pay part of a measure: only the reservoir, where the part waits for the rest. */
    public boolean takesParts() {
        return this == HYDRO_TRAY;
    }

    /** Whether this block takes {@code fluid} at all: water, or milk by {@code #c:milk}. */
    public boolean takes(Fluid fluid) {
        return milk ? fluid.is(ModTags.Conventional.MILK_FLUIDS) : Fluids.WATER.isSame(fluid);
    }

    /** How many whole measures the block at {@code pos} would take now: a tray's empty levels, else one or none. */
    public int room(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return switch (this) {
            case HYDRO_TRAY -> state.getBlock() instanceof HydroTrayBlock && !HydroTrayBlock.boilsAway(level, pos)
                    ? HydroTrayBlock.MAX_LEVEL - state.getValue(HydroTrayBlock.LEVEL) : 0;
            case GROW_POT -> GrowPotBlock.isPot(state) && !state.getValue(GrowPotBlock.WATERED) ? 1 : 0;
            case INFUSER -> level.getBlockEntity(pos) instanceof InfuserBlockEntity tub && tub.takesMilk() ? 1 : 0;
        };
    }

    /** Whether the block at {@code pos} would take one measure now. */
    public boolean accepts(Level level, BlockPos pos) {
        return room(level, pos) > 0;
    }

    /**
     * How much the block at {@code pos} takes from a pipe now, counted in {@code units}: a reservoir what its levels
     * and the part already paid past them leave of a bucket, any of it; a pot or a tub its whole measure, or nothing.
     */
    public long space(Level level, BlockPos pos, WaterUnits units) {
        int room = room(level, pos);
        if (room <= 0) {
            return 0;
        }
        if (!takesParts()) {
            return capacity(units);
        }
        return Math.max(0, units.bucket() - units.levels(HydroTrayBlock.MAX_LEVEL - room) - held(level, pos));
    }

    /**
     * Pours {@code amount} that a pipe has handed over, counted in {@code units}: every whole level or measure goes in
     * at once, and on a reservoir the rest waits for the next pipe. {@code amount} must be within {@link #space}; a pot
     * or a tub takes whole measures only. Returns how much it took: all of it on a reservoir, the measures that went in
     * on a pot or a tub.
     */
    public long take(Level level, BlockPos pos, long amount, WaterUnits units) {
        if (!takesParts()) {
            long measure = capacity(units);
            return pour(level, pos, (int) (amount / measure)) * measure;
        }
        int before = HydroTrayBlock.MAX_LEVEL - room(level, pos);
        long total = units.levels(before) + held(level, pos) + amount;
        int now = before + pour(level, pos, units.levelsIn(total) - before);
        hold(level, pos, now >= HydroTrayBlock.MAX_LEVEL ? 0 : total - units.levels(now));
        return amount;
    }

    /**
     * Pours up to {@code measures} into the block at {@code pos}, as a bucket or a bottle by hand would, a tray a level
     * each. Returns how many went in.
     */
    public int pour(Level level, BlockPos pos, int measures) {
        int whole = Math.min(measures, room(level, pos));
        if (whole <= 0) {
            return 0;
        }
        BlockState state = level.getBlockState(pos);
        return switch (this) {
            case HYDRO_TRAY -> HydroTrayBlock.fill(level, pos, state, whole) ? whole : 0;
            case GROW_POT -> {
                GrowPotBlock.water(level, pos, state, level.getRandom());
                yield 1;
            }
            case INFUSER -> level.getBlockEntity(pos) instanceof InfuserBlockEntity tub && tub.pourMilk(null) ? 1 : 0;
        };
    }

    /** What pipes have paid past the level of the tray at {@code pos}, toward the next one, in the loader's units. */
    public static long held(Level level, BlockPos pos) {
        Map<BlockPos, Long> here = HELD.get(level);
        return here == null ? 0 : here.getOrDefault(pos, 0L);
    }

    private static void hold(Level level, BlockPos pos, long amount) {
        if (amount <= 0) {
            forget(level, pos);
        } else {
            HELD.computeIfAbsent(level, l -> new HashMap<>()).put(pos.immutable(), amount);
        }
    }

    /** Drops what was paid toward the tray at {@code pos}: it is gone, and so is the water. */
    public static void forget(Level level, BlockPos pos) {
        Map<BlockPos, Long> here = HELD.get(level);
        if (here != null) {
            here.remove(pos);
        }
    }
}
