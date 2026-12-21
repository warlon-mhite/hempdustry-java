package com.warlonmhite.hempdustry.fabric;

import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.custom.WaterUnits;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A Hydro Tray, Grow Pot or Infuser as Fabric's transfer API sees it: a pipe may put in and take nothing out, counted
 * in droplets — a bucket, a bottle, and for one of a tray's levels a bottle too, a third of a bucket exactly
 * ({@link WaterUnits}). A tray takes any amount toward its next level; a pot or a tub a whole measure or nothing. The
 * rules are {@link PipeFill}'s; this only counts in droplets and keeps the transaction.
 *
 * <p>The blocks keep their water in their state, with no block entity to hold a storage, so one is kept per position
 * <b>while a transaction is open</b>, as Fabric keeps its cauldrons': a second lookup in the same transaction must see
 * the first one's pour, or a pipe would pay twice for one fill. It goes when the outer transaction closes, and the
 * block is written only when that commits.
 */
final class FabricPipeFillStorage extends SnapshotParticipant<Long> implements InsertionOnlyStorage<FluidVariant> {
    /** Fabric's droplets: 81,000 to the bucket, a bottle a third of it. */
    static final WaterUnits UNITS = new WaterUnits(FluidConstants.BUCKET, FluidConstants.BOTTLE);

    private record Where(Level level, BlockPos pos) {
    }

    private static final Map<Where, FabricPipeFillStorage> OPEN = new ConcurrentHashMap<>();

    private final Where where;
    private final PipeFill target;
    /** What an open transaction has poured into this block, in droplets. */
    private long poured;
    private boolean closing;

    private FabricPipeFillStorage(Where where, PipeFill target) {
        this.where = where;
        this.target = target;
    }

    /** The storage a pipe at {@code pos} finds: the one an open transaction already uses, or a fresh one. */
    static FabricPipeFillStorage at(Level level, BlockPos pos, PipeFill target) {
        Where where = new Where(level, pos.immutable());
        FabricPipeFillStorage open = OPEN.get(where);
        return open != null && open.target == target ? open : new FabricPipeFillStorage(where, target);
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        if (!target.takes(resource.getFluid())) {
            return 0;
        }
        long measure = target.capacity(UNITS);
        long space = target.space(where.level(), where.pos(), UNITS) - poured;
        long taken = target.takesParts() ? Math.min(maxAmount, space)
                : maxAmount >= measure && space >= measure ? measure : 0;
        if (taken <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        poured += taken;
        if (!closing) {
            closing = true;
            OPEN.put(where, this);
            transaction.addOuterCloseCallback(result -> {
                OPEN.remove(where, this);
                closing = false;
            });
        }
        return taken;
    }

    @Override
    protected Long createSnapshot() {
        return poured;
    }

    @Override
    protected void readSnapshot(Long snapshot) {
        poured = snapshot;
    }

    @Override
    protected void onFinalCommit() {
        if (poured > 0) {
            long amount = poured;
            poured = 0;
            target.take(where.level(), where.pos(), amount, UNITS);
        }
    }
}
