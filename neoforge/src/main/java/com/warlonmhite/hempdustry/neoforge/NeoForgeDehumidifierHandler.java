package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.block.custom.DehumidifierBlock;
import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Dehumidifier's tank as NeoForge's fluid handlers see it: water a pipe may take out a level at a time, three levels
 * to the bucket as a water cauldron's, so 333 mB a level and the whole bucket for all three. A pipe that asked for a
 * full bucket only could never empty a tank whose pull is smaller, and a full tank stops drying; Fabric's side takes
 * a bottle a level the same way. Nothing goes in: its water comes from the plants it dries. One per tank, kept by the
 * block entity. A drain writes the levels at once (this version's handlers have no transaction to wait for); a
 * simulated one only answers.
 */
final class NeoForgeDehumidifierHandler implements IFluidHandler {
    private static final int BUCKET = 1000;

    private final DehumidifierBlockEntity tank;

    NeoForgeDehumidifierHandler(DehumidifierBlockEntity tank) {
        this.tank = tank;
    }

    /** The water in {@code levels} levels: 333 mB each, the whole bucket for a full tank. */
    private static int amountOf(int levels) {
        return levels * BUCKET / DehumidifierBlock.MAX_LEVEL;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int index) {
        int levels = tank.levels();
        return index == 0 && levels > 0 ? new FluidStack(Fluids.WATER, amountOf(levels)) : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int index) {
        return BUCKET;
    }

    @Override
    public boolean isFluidValid(int index, FluidStack stack) {
        return stack.getFluid() == Fluids.WATER;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return resource.getFluid() == Fluids.WATER ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int now = tank.levels();
        int taken = now;
        while (taken > 0 && amountOf(taken) > maxDrain) {
            taken--;
        }
        if (taken == 0) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            tank.setLevels(now - taken);
        }
        return new FluidStack(Fluids.WATER, amountOf(taken));
    }
}
