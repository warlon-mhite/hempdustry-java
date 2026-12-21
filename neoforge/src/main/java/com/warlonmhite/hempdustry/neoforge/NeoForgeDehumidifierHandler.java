package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Dehumidifier's tank as NeoForge's fluid handlers see it: water a pipe may take out, any amount of it, three
 * levels to the bucket as a water cauldron's, at 333, 666 and 1,000 mB ({@link NeoForgePipeFillHandler#UNITS}).
 * Most pipes ask for a little each tick (Pipez 50 mB with no upgrade, 100 with a basic one); a tank that paid only
 * whole levels gave them nothing, and a full tank stops drying. A level goes as soon as a pipe starts on it, and
 * what is left of it waits in the block entity for the next ask ({@link DehumidifierBlockEntity#water}). Nothing
 * goes in: its water comes from the plants it dries. One per tank, kept by the block entity. A drain writes the
 * tank at once (this version's handlers have no transaction to wait for); a simulated one only answers.
 */
final class NeoForgeDehumidifierHandler implements IFluidHandler {
    private final DehumidifierBlockEntity tank;

    NeoForgeDehumidifierHandler(DehumidifierBlockEntity tank) {
        this.tank = tank;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int index) {
        long water = tank.water(NeoForgePipeFillHandler.UNITS);
        return index == 0 && water > 0 ? new FluidStack(Fluids.WATER, (int) water) : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int index) {
        return (int) NeoForgePipeFillHandler.UNITS.bucket();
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
        long water = tank.water(NeoForgePipeFillHandler.UNITS);
        int taken = (int) Math.min(Math.max(0, maxDrain), water);
        if (taken <= 0) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            tank.setWater(water - taken, NeoForgePipeFillHandler.UNITS);
        }
        return new FluidStack(Fluids.WATER, taken);
    }
}
