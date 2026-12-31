package com.warlonmhite.hempdustry.forge;

import com.warlonmhite.hempdustry.block.custom.HydroTrayBlock;
import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * A Hydro Tray, Grow Pot or Infuser as Forge's fluid handlers see it: a tank a pipe may fill and never drain,
 * counted in millibuckets — 1,000 for a bucket, 250 for a bottle, and a tray's levels at 333, 666 and 1,000, the
 * Dehumidifier's, so a level drained from one is a level in a tray ({@link com.warlonmhite.hempdustry.block.custom.WaterUnits}).
 * Each takes any amount toward its next measure. The rules are {@link PipeFill}'s. It holds nothing between calls (the
 * block's state is the tank, and its block entity keeps what is paid toward a measure), and a fill writes at once: this
 * version's handlers have no transaction to wait for.
 */
final class ForgePipeFillHandler implements IFluidHandler {
    private final BlockEntity block;
    private final PipeFill target;

    ForgePipeFillHandler(BlockEntity block) {
        this.block = block;
        this.target = block instanceof InfuserBlockEntity ? PipeFill.INFUSER
                : block.getBlockState().getBlock() instanceof HydroTrayBlock ? PipeFill.HYDRO_TRAY : PipeFill.GROW_POT;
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
        return (int) target.capacity(ForgeDehumidifierHandler.UNITS);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return target.takes(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        // A pipe may still hold the handler of a block taken away.
        if (resource.isEmpty() || !target.takes(resource.getFluid()) || block.getLevel() == null || block.isRemoved()) {
            return 0;
        }
        int taken = (int) Math.min(resource.getAmount(),
                target.space(block.getLevel(), block.getBlockPos(), ForgeDehumidifierHandler.UNITS));
        if (taken > 0 && action.execute()) {
            target.take(block.getLevel(), block.getBlockPos(), taken, ForgeDehumidifierHandler.UNITS);
        }
        return Math.max(0, taken);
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
