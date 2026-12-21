package com.warlonmhite.hempdustry.fabric;

import com.warlonmhite.hempdustry.block.custom.WaterUnits;
import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ExtractionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.level.material.Fluids;

/**
 * A Dehumidifier's tank as Fabric's transfer API sees it: water a pipe may take out, any amount of it, a bottle a
 * level as Fabric reads a water cauldron ({@link #UNITS}). A level goes as soon as a pipe
 * starts on it, and what is left of it waits in the block entity for the next ask
 * ({@link DehumidifierBlockEntity#water}). Nothing goes in: its water comes from the plants it dries. One per tank,
 * kept by the block entity. Outside a transaction it reads the tank; inside one it keeps what the transaction has
 * left, and writes it to the tank when the outermost transaction commits.
 */
final class FabricDehumidifierStorage extends SnapshotParticipant<Long>
        implements ExtractionOnlyStorage<FluidVariant>, SingleSlotStorage<FluidVariant> {
    /** Fabric's droplets: 81,000 to the bucket, a bottle a third of it. */
    static final WaterUnits UNITS = new WaterUnits(FluidConstants.BUCKET, FluidConstants.BOTTLE);

    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);
    private static final long NONE = -1;

    private final DehumidifierBlockEntity tank;
    /** The droplets an open transaction has left, or {@link #NONE} when none is open: the tank's are the truth. */
    private long pending = NONE;

    FabricDehumidifierStorage(DehumidifierBlockEntity tank) {
        this.tank = tank;
    }

    private long water() {
        return pending == NONE ? tank.water(UNITS) : pending;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        long now = water();
        long taken = resource.equals(WATER) ? Math.min(now, maxAmount) : 0;
        if (taken <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        pending = now - taken;
        return taken;
    }

    @Override
    public boolean isResourceBlank() {
        return water() == 0;
    }

    @Override
    public FluidVariant getResource() {
        return water() == 0 ? FluidVariant.blank() : WATER;
    }

    @Override
    public long getAmount() {
        return water();
    }

    @Override
    public long getCapacity() {
        return UNITS.bucket();
    }

    @Override
    protected Long createSnapshot() {
        return pending;
    }

    @Override
    protected void readSnapshot(Long snapshot) {
        pending = snapshot;
    }

    @Override
    protected void onFinalCommit() {
        if (pending != NONE) {
            tank.setWater(pending, UNITS);
            pending = NONE;
        }
    }
}
