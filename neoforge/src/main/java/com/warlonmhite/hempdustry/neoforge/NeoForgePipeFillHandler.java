package com.warlonmhite.hempdustry.neoforge;

import com.google.common.collect.MapMaker;
import com.warlonmhite.hempdustry.block.custom.PipeFill;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A Hydro Tray, Grow Pot or Infuser as NeoForge's transfer API sees it: a pipe may put in one whole measure at a
 * time, 1,000 mB for a bucket and 250 mB for a bottle, and take nothing out. The rules are {@link PipeFill}'s; this
 * only counts in millibuckets and keeps the transaction.
 *
 * <p>The blocks keep their water in their state, with no block entity to hold a handler, so one is kept per position
 * for as long as a pipe holds it, as NeoForge keeps its cauldrons': a second lookup in the same transaction must see
 * the first one's pour, or a pipe would pay twice for one fill. The block is written only when the root transaction
 * commits.
 */
final class NeoForgePipeFillHandler extends SnapshotJournal<Integer> implements ResourceHandler<FluidResource> {
    /** The handlers pipes hold now, per world and position; a handler nobody holds goes on its own. */
    private static final Map<Level, Map<BlockPos, NeoForgePipeFillHandler>> HANDLERS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private final Level level;
    private final BlockPos pos;
    private final PipeFill target;
    /** What an open transaction has poured into this block, in millibuckets. */
    private int poured;

    private NeoForgePipeFillHandler(Level level, BlockPos pos, PipeFill target) {
        this.level = level;
        this.pos = pos;
        this.target = target;
    }

    /** The one handler over the block at {@code pos}, made again when another kind of block stands there. */
    static NeoForgePipeFillHandler at(Level level, BlockPos pos, PipeFill target) {
        return HANDLERS.computeIfAbsent(level, l -> new MapMaker().weakValues().makeMap())
                .compute(pos.immutable(), (at, known) ->
                        known != null && known.target == target ? known : new NeoForgePipeFillHandler(level, at, target));
    }

    private int measure() {
        return target.measure() == PipeFill.Measure.BUCKET ? 1000 : 250;
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public FluidResource getResource(int index) {
        return FluidResource.EMPTY;
    }

    @Override
    public long getAmountAsLong(int index) {
        return 0;
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return measure();
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return target.takes(resource.getFluid());
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        int measure = measure();
        if (index != 0 || poured > 0 || amount < measure || !target.takes(resource.getFluid())
                || !target.accepts(level, pos)) {
            return 0;
        }
        updateSnapshots(transaction);
        poured = measure;
        return measure;
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return 0;
    }

    @Override
    protected Integer createSnapshot() {
        return poured;
    }

    @Override
    protected void revertToSnapshot(Integer snapshot) {
        poured = snapshot;
    }

    @Override
    protected void onRootCommit(Integer original) {
        if (poured > 0) {
            poured = 0;
            target.pour(level, pos);
        }
    }
}
