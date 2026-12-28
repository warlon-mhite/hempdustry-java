package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.MortarTroughBlockEntity;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * What a pipe may pour into the grow room, the same on both loaders: each loader's fluid handler asks here and only
 * turns the answer into its own units. <b>Fill only</b>: nothing of ours gives water or milk back to a pipe but the
 * Dehumidifier, so a pump can water a room and never drain it.
 *
 * <p><b>Each block takes any amount</b>: most pipes hand over a little each tick (Pipez 50 mB with no upgrade, 100 with
 * a basic one, Create's pumps less than a bottle at any speed), and a block that waited for a whole measure at once
 * would never fill from them. A reservoir rises a level for each third of a bucket, the share of a water bucket each
 * of its three levels holds ({@link WaterUnits#levels}: the three make the whole bucket on either loader); a pot is
 * watered once a bottle is in, and a tub filled once a bucket of milk is, the measures they take by hand. What a pipe
 * has paid toward the next measure waits in the block entity ({@link Held}), saved with the world.
 *
 * <p>A block refuses what it would refuse in a player's hand: a full reservoir, a tray in a world where water boils
 * away, an Infuser with milk in it. <b>A watered pot refuses too</b>, where a bottle by hand would overwater it: a
 * drip line left running must never rot the roots it feeds.
 */
public enum PipeFill {
    /** Water by the level, a third of a bucket each, into a reservoir that is not full. */
    HYDRO_TRAY(false),
    /** Water by the bottle, into a dry pot. */
    GROW_POT(false),
    /** Water by the batch, a quarter of a bucket each, into a trough that is not full. */
    MORTAR_TROUGH(false),
    /** Milk by the bucket, into an empty tub: one milk still buys one cannabutter. */
    INFUSER(true);

    /** Where a block keeps what pipes have paid toward its next measure: its block entity. */
    public interface Held {
        /** The part paid, counted in {@code units}. */
        long held(WaterUnits units);

        /** Keeps {@code amount}, counted in {@code units}, for the next pipe. */
        void hold(long amount, WaterUnits units);
    }

    private final boolean milk;

    PipeFill(boolean milk) {
        this.milk = milk;
    }

    /** What this block holds when full, in {@code units}: a pot's bottle; a tub's bucket; a tray's three levels or
     * a trough's four, a bucket. */
    public long capacity(WaterUnits units) {
        return this == GROW_POT ? units.bottle() : units.bucket();
    }

    /** Whether this block takes {@code fluid} at all: water, or milk by {@code #c:milk}. */
    public boolean takes(Fluid fluid) {
        return milk ? fluid.is(ModTags.Conventional.MILK_FLUIDS) : Fluids.WATER.isSame(fluid);
    }

    /** How many whole measures the block at {@code pos} would take now: a tray's or a trough's empty levels, else
     * one or none. */
    public int room(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return switch (this) {
            case HYDRO_TRAY -> state.getBlock() instanceof HydroTrayBlock && !HydroTrayBlock.boilsAway(level, pos)
                    ? HydroTrayBlock.MAX_LEVEL - state.getValue(HydroTrayBlock.LEVEL) : 0;
            case MORTAR_TROUGH -> level.getBlockEntity(pos) instanceof MortarTroughBlockEntity trough ? trough.waterRoom() : 0;
            case GROW_POT -> GrowPotBlock.isPot(state) && !state.getValue(GrowPotBlock.WATERED) ? 1 : 0;
            case INFUSER -> level.getBlockEntity(pos) instanceof InfuserBlockEntity tub && tub.takesMilk() ? 1 : 0;
        };
    }

    /** The levels a full one shows: a tray's three, a trough's four. Nothing for a block that is only empty or full. */
    private int levels() {
        return switch (this) {
            case HYDRO_TRAY -> HydroTrayBlock.MAX_LEVEL;
            case MORTAR_TROUGH -> MortarTroughBlockEntity.STORE;
            case GROW_POT, INFUSER -> 0;
        };
    }

    /** The water in {@code level} levels, counted in {@code units}. */
    private long upTo(int level, WaterUnits units) {
        return this == HYDRO_TRAY ? units.levels(level) : level * units.bucket() / levels();
    }

    /** The whole levels {@code amount} fills. */
    private int levelsIn(long amount, WaterUnits units) {
        int level = 0;
        while (level < levels() && upTo(level + 1, units) <= amount) {
            level++;
        }
        return level;
    }

    /** What a block with {@code room} left has in whole measures, counted in {@code units}: its levels, else nothing. */
    private long whole(int room, WaterUnits units) {
        return levels() > 0 ? upTo(levels() - room, units) : 0;
    }

    /**
     * How much the block at {@code pos} takes from a pipe now, counted in {@code units}: what its whole measures and
     * the part already paid leave of its {@link #capacity}, any of it. Nothing where it has no room for a measure.
     */
    public long space(Level level, BlockPos pos, WaterUnits units) {
        int room = room(level, pos);
        if (room <= 0 || !(level.getBlockEntity(pos) instanceof Held part)) {
            return 0;
        }
        return Math.max(0, capacity(units) - whole(room, units) - part.held(units));
    }

    /**
     * Pours {@code amount} that a pipe has handed over, counted in {@code units} and within {@link #space}: every whole
     * measure it makes goes in at once, and the rest waits for the next pipe.
     */
    public void take(Level level, BlockPos pos, long amount, WaterUnits units) {
        if (!(level.getBlockEntity(pos) instanceof Held part)) {
            return;
        }
        int room = room(level, pos);
        long total = whole(room, units) + part.held(units) + amount;
        int before = levels() > 0 ? levels() - room : 0;
        int measures = levels() > 0 ? levelsIn(total, units) - before : total >= capacity(units) ? 1 : 0;
        int poured = pour(level, pos, measures);
        long left = levels() > 0 ? total - upTo(before + poured, units) : total - poured * capacity(units);
        part.hold(left, units);
    }

    /**
     * Pours up to {@code measures} into the block at {@code pos}, as a bucket or a bottle by hand would, a tray or a trough a
     * level each. Returns how many went in.
     */
    private int pour(Level level, BlockPos pos, int measures) {
        int whole = Math.min(measures, room(level, pos));
        if (whole <= 0) {
            return 0;
        }
        BlockState state = level.getBlockState(pos);
        return switch (this) {
            case HYDRO_TRAY -> HydroTrayBlock.fill(level, pos, state, whole) ? whole : 0;
            case MORTAR_TROUGH -> level.getBlockEntity(pos) instanceof MortarTroughBlockEntity trough ? trough.fill(whole) : 0;
            case GROW_POT -> {
                GrowPotBlock.water(level, pos, state, level.getRandom());
                yield 1;
            }
            case INFUSER -> level.getBlockEntity(pos) instanceof InfuserBlockEntity tub && tub.pourMilk(null) ? 1 : 0;
        };
    }
}
