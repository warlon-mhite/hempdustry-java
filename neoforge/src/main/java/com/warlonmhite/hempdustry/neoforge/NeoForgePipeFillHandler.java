package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.block.custom.PipeFill;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Hydro Tray, Grow Pot or Infuser as NeoForge's fluid handlers see it: a tank a pipe may fill one whole measure at a
 * time, 1,000 mB for a bucket and 250 mB for a bottle, and never drain. The rules are {@link PipeFill}'s; this only
 * counts in millibuckets. It holds nothing between calls (the block's state is the tank), so one is made per lookup,
 * and a fill writes the block at once: this version's handlers have no transaction to wait for.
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
        return target.measure() == PipeFill.Measure.BUCKET ? 1000 : 250;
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
        return measure();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return target.takes(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        int measure = measure();
        if (resource.isEmpty() || resource.getAmount() < measure || !target.takes(resource.getFluid())
                || !target.accepts(level, pos)) {
            return 0;
        }
        if (action.execute() && !target.pour(level, pos)) {
            return 0;
        }
        return measure;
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
