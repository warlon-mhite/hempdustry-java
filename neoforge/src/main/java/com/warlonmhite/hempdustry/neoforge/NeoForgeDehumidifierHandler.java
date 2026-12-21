package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * A Dehumidifier's tank as NeoForge's transfer API sees it: water a pipe may take out, any amount of it, three
 * levels to the bucket as a water cauldron's, at 333, 666 and 1,000 mB ({@link NeoForgePipeFillHandler#UNITS}).
 * Most pipes ask for a little each tick (Pipez 50 mB with no upgrade, 100 with a basic one); a tank that paid only
 * whole levels gave them nothing, and a full tank stops drying. A level goes as soon as a pipe starts on it, and
 * what is left of it waits in the block entity for the next ask ({@link DehumidifierBlockEntity#water}). Nothing
 * goes in: its water comes from the plants it dries. One per tank, kept by the block entity. Outside a transaction
 * it reads the tank; inside one it keeps what the transaction has left, and writes it to the tank when the root
 * transaction commits.
 */
final class NeoForgeDehumidifierHandler extends SnapshotJournal<Integer> implements ResourceHandler<FluidResource> {
    private static final FluidResource WATER = FluidResource.of(Fluids.WATER);
    private static final int NONE = -1;

    private final DehumidifierBlockEntity tank;
    /** The millibuckets an open transaction has left, or {@link #NONE} when none is open: the tank's are the truth. */
    private int pending = NONE;

    NeoForgeDehumidifierHandler(DehumidifierBlockEntity tank) {
        this.tank = tank;
    }

    private int water() {
        return pending == NONE ? (int) tank.water(NeoForgePipeFillHandler.UNITS) : pending;
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public FluidResource getResource(int index) {
        return water() > 0 ? WATER : FluidResource.EMPTY;
    }

    @Override
    public long getAmountAsLong(int index) {
        return water();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return NeoForgePipeFillHandler.UNITS.bucket();
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return resource.equals(WATER);
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return 0;
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        if (index != 0 || !resource.equals(WATER)) {
            return 0;
        }
        int now = water();
        int taken = Math.min(now, amount);
        if (taken <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        pending = now - taken;
        return taken;
    }

    @Override
    protected Integer createSnapshot() {
        return pending;
    }

    @Override
    protected void revertToSnapshot(Integer snapshot) {
        pending = snapshot;
    }

    @Override
    protected void onRootCommit(Integer original) {
        if (pending != NONE) {
            int left = pending;
            pending = NONE;
            tank.setWater(left, NeoForgePipeFillHandler.UNITS);
        }
    }
}
