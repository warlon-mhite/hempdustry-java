package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.custom.WaterUnits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Hydro Tray, Grow Pot or Infuser as NeoForge's fluid handlers see it: a tank a pipe may fill and never drain,
 * counted in millibuckets — 1,000 for a bucket, 250 for a bottle, and a tray's levels at 333, 666 and 1,000, the
 * Dehumidifier's, so a level drained from one is a level in a tray ({@link WaterUnits}). Each takes any amount
 * toward its next measure. The rules are {@link PipeFill}'s. It holds nothing between calls (the block's state is the
 * tank, and what is paid toward a measure is in its block entity), so one is made per lookup, and a fill writes at once:
 * this version's handlers have no transaction to wait for.
 */
final class NeoForgePipeFillHandler implements IFluidHandler {
    /** NeoForge's millibuckets: a thousand to the bucket, a bottle a quarter of it. */
    static final WaterUnits UNITS = new WaterUnits(1000, 250);

    private final Level level;
    private final BlockPos pos;
    private final PipeFill target;

    NeoForgePipeFillHandler(Level level, BlockPos pos, PipeFill target) {
        this.level = level;
        this.pos = pos.immutable();
        this.target = target;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return (int) target.capacity(UNITS);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return target.takes(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !target.takes(resource.getFluid())) {
            return 0;
        }
        int taken = (int) Math.min(resource.getAmount(), target.space(level, pos, UNITS));
        if (taken <= 0) {
            return 0;
        }
        if (action.execute()) {
            target.take(level, pos, taken, UNITS);
        }
        return taken;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return FluidStack.EMPTY;
    }
}
