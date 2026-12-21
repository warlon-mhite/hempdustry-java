package com.warlonmhite.hempdustry.block.entity.custom;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.block.custom.DehumidifierBlock;
import com.warlonmhite.hempdustry.block.custom.WaterUnits;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Function;

/**
 * What a {@link DehumidifierBlock Dehumidifier} has gathered short of a level: the growth steps of the plants it
 * dried since its last one ({@link #collect}). The climate's {@code dehumidifier.steps_per_level} make a level;
 * the levels themselves are the block's, where the sight tube can show them.
 *
 * <p>It also keeps what is left of a level a pipe has started on ({@link #water}): a pipe may take any amount, and the
 * level goes as soon as the first of it leaves, so the sight tube, a comparator, a bottle, a bucket and a drip, which
 * all count whole levels, never see water a pipe has already taken. The rest of that level waits here for the next
 * pipe, and is saved with the world.
 */
public class DehumidifierBlockEntity extends BlockEntity {
    private static final String STEPS_KEY = "steps";
    private static final String PART_KEY = "part";
    private static final String PART_BUCKET_KEY = "part_bucket";

    private int steps;
    // What is left of the level a pipe started on, on top of the block's whole levels, counted in units of which a
    // bucket is partBucket: the loader that wrote it, so a world opened on the other loader reads it in its own units.
    private long part;
    private long partBucket;
    // The loader's fluid handler over this tank, made on the first lookup and kept for the block's life, so a
    // pipe that looks it up twice in one transaction holds one snapshot of the tank, never two.
    private Object transferHandler;

    public DehumidifierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEHUMIDIFIER, pos, state);
    }

    /** One growth step of a plant this Dehumidifier dried: a level of condensate once enough have gathered. */
    public void collect(Level level) {
        collect(level, 1);
    }

    /** {@code count} growth steps of a plant this Dehumidifier dried, each counted as {@link #collect(Level)} counts one. */
    public void collect(Level level, int count) {
        int perLevel = GrowClimate.of(level.registryAccess()).dehumidifier().stepsPerLevel();
        for (int step = 0; step < count; step++) {
            steps++;
            if (steps >= perLevel) {
                steps = 0;
                DehumidifierBlock.condense(level, getBlockPos());
            }
        }
        setChanged();
    }

    /** This tank's one fluid handler on the running loader, made by {@code make} the first time it is asked for. */
    @SuppressWarnings("unchecked")
    public <T> T transferHandler(Function<DehumidifierBlockEntity, T> make) {
        if (transferHandler == null) {
            transferHandler = make.apply(this);
        }
        return (T) transferHandler;
    }

    /** The levels in the tank now, as the block shows them. */
    public int levels() {
        BlockState state = getBlockState();
        return level != null && level.getBlockState(getBlockPos()).getBlock() instanceof DehumidifierBlock
                ? level.getBlockState(getBlockPos()).getValue(DehumidifierBlock.LEVEL)
                : state.getValue(DehumidifierBlock.LEVEL);
    }

    /** Writes {@code levels} into the block, and tells the comparators. */
    private void setLevels(int levels) {
        if (level == null) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.getBlock() instanceof DehumidifierBlock && state.getValue(DehumidifierBlock.LEVEL) != levels) {
            level.setBlock(getBlockPos(), state.setValue(DehumidifierBlock.LEVEL, levels), Block.UPDATE_ALL);
        }
    }

    /**
     * The water in the tank, counted in {@code units}: its whole levels, and what is left of the level a pipe started
     * on. A full tank is the bucket. Nothing once the block is gone: a pipe still holding this tank's handler takes
     * nothing from it, nor from a new Dehumidifier set where it stood.
     */
    public long water(WaterUnits units) {
        if (level == null || isRemoved()) {
            return 0;
        }
        int levels = levels();
        long rest = levels < DehumidifierBlock.MAX_LEVEL ? part(units) : 0;
        return Math.min(units.bucket(), units.levels(levels) + rest);
    }

    /**
     * Leaves {@code water} in the tank, counted in {@code units}, as a pipe that took the rest commits it: the whole
     * levels it fills go to the block, the comparators told, and what is left of the next level is kept here. Nothing
     * once the block is gone.
     */
    public void setWater(long water, WaterUnits units) {
        if (level == null || isRemoved()) {
            return;
        }
        long kept = Math.max(0, Math.min(units.bucket(), water));
        int levels = units.levelsIn(kept);
        setPart(levels < DehumidifierBlock.MAX_LEVEL ? kept - units.levels(levels) : 0, units.bucket());
        setLevels(levels);
    }

    /**
     * Forgets what was left of a level a pipe started on, when the tank fills to the top (a new level tops the started
     * one up, and what would not fit is not made) or a bucket takes a full tank.
     */
    public void forgetPart() {
        setPart(0, 0);
    }

    private void setPart(long part, long bucket) {
        if (part != this.part || (part > 0 && bucket != partBucket)) {
            this.part = part;
            this.partBucket = part > 0 ? bucket : 0;
            setChanged();
        }
    }

    /**
     * What is left of the level a pipe started on, in {@code units}: as kept, or, written by the other loader, scaled
     * to these units and rounded down. Never as much as a level, whatever a save says.
     */
    private long part(WaterUnits units) {
        if (part <= 0 || partBucket <= 0) {
            return 0;
        }
        long scaled = partBucket == units.bucket() ? part : part * units.bucket() / partBucket;
        long largestLevel = units.bucket() - units.levels(DehumidifierBlock.MAX_LEVEL - 1);
        return Math.min(scaled, largestLevel - 1);
    }

    /** The steps gathered towards the next level. */
    public int steps() {
        return steps;
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        steps = nbt.getInt(STEPS_KEY);
        // A tank saved before pipes could take part of a level has none.
        part = Math.max(0, nbt.getLong(PART_KEY));
        partBucket = Math.max(0, nbt.getLong(PART_BUCKET_KEY));
    }

    @Override
    protected void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        if (steps > 0) {
            nbt.putInt(STEPS_KEY, steps);
        }
        if (part > 0) {
            nbt.putLong(PART_KEY, part);
            nbt.putLong(PART_BUCKET_KEY, partBucket);
        }
    }
}
