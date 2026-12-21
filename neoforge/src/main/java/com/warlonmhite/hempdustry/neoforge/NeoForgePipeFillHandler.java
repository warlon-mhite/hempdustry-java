package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.block.custom.PipeFill;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Hydro Tray, Grow Pot or Infuser as NeoForge's fluid handlers see it: a tank a pipe may fill and never drain,
 * counted in millibuckets — 1,000 for a bucket, 250 for a bottle, and 333 for one of a tray's levels, a third of a
 * bucket as the Dehumidifier gives one, so a level drained from it is a level in a tray. A tray takes any amount
 * toward its next level; a pot or a tub a whole measure or nothing. The rules are {@link PipeFill}'s. It holds nothing
 * between calls (the block's state is the tank, and what is paid toward a level is kept by {@link PipeFill}), so one is
 * made per lookup, and a fill writes at once: this version's handlers have no transaction to wait for.
 */
final class NeoForgePipeFillHandler implements IFluidHandler {
    private final Level level;
    private final BlockPos pos;
    private final PipeFill target;

    NeoForgePipeFillHandler(Level level, BlockPos pos, PipeFill target) {
        this.level = level;
        this.pos = pos.immutable();
        this.target = target;
    }

    private int measure() {
        return switch (target.measure()) {
            case BUCKET -> 1000;
            case BOTTLE -> 250;
            case LEVEL -> 1000 / 3;
        };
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
        return measure() * target.most();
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
        int measure = measure();
        long space = target.space(level, pos, measure);
        long taken = target.takesParts() ? Math.min(resource.getAmount(), space)
                : resource.getAmount() >= measure ? Math.min(measure, space) : 0;
        if (taken <= 0) {
            return 0;
        }
        return (int) (action.execute() ? target.take(level, pos, taken, measure) : taken);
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
