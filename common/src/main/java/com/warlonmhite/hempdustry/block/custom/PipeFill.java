package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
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
 * <p>Each block takes what it takes by hand, and the same whole measure: a reservoir a bucket, which fills it to the
 * top as a water bucket does; a pot a bottle; a tub a bucket of milk. A pipe offering less is refused, and so is one
 * offering to a block that would refuse the bucket or the bottle in a player's hand: a full reservoir, a tray in a
 * world where water boils away, an Infuser with milk in it. <b>A watered pot refuses too</b>, where a bottle by hand
 * would overwater it: a drip line left running must never rot the roots it feeds.
 */
public enum PipeFill {
    /** Water by the bucket, into a reservoir that is not full. */
    HYDRO_TRAY(Measure.BUCKET, false),
    /** Water by the bottle, into a dry pot. */
    GROW_POT(Measure.BOTTLE, false),
    /** Milk by the bucket, into an empty tub: one milk still buys one cannabutter. */
    INFUSER(Measure.BUCKET, true);

    /** The whole measure a block takes at a time; each loader says how much fluid that is. */
    public enum Measure { BUCKET, BOTTLE }

    private final Measure measure;
    private final boolean milk;

    PipeFill(Measure measure, boolean milk) {
        this.measure = measure;
        this.milk = milk;
    }

    public Measure measure() {
        return measure;
    }

    /** Whether this block takes {@code fluid} at all: water, or milk by {@code #c:milk}. */
    public boolean takes(Fluid fluid) {
        return milk ? fluid.is(ModTags.Conventional.MILK_FLUIDS) : Fluids.WATER.isSame(fluid);
    }

    /** Whether the block at {@code pos} would take one measure now. */
    public boolean accepts(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return switch (this) {
            case HYDRO_TRAY -> state.getBlock() instanceof HydroTrayBlock
                    && state.getValue(HydroTrayBlock.LEVEL) < HydroTrayBlock.MAX_LEVEL
                    && !HydroTrayBlock.boilsAway(level, pos);
            case GROW_POT -> GrowPotBlock.isPot(state) && !state.getValue(GrowPotBlock.WATERED);
            case INFUSER -> level.getBlockEntity(pos) instanceof InfuserBlockEntity tub && tub.takesMilk();
        };
    }

    /** Pours one measure into the block at {@code pos}, as a bucket or a bottle by hand would. Returns whether it went in. */
    public boolean pour(Level level, BlockPos pos) {
        if (!accepts(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return switch (this) {
            case HYDRO_TRAY -> HydroTrayBlock.fill(level, pos, state);
            case GROW_POT -> {
                GrowPotBlock.water(level, pos, state, level.getRandom());
                yield true;
            }
            case INFUSER -> level.getBlockEntity(pos) instanceof InfuserBlockEntity tub && tub.pourMilk(null);
        };
    }
}
