package com.warlonmhite.hempdustry.block.entity.custom;

import com.warlonmhite.hempdustry.block.entity.ImplementedInventory;
import com.warlonmhite.hempdustry.block.entity.NamedMachineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What is on a block worked by hand, the Hemp Brake or the Mortar Trough: a batch, the strokes it has had, and
 * what it came to. It never ticks; a hand or a pulse of redstone works it.
 *
 * <p><b>Every slot has the one limit, {@link #getMaxStackSize}, the results too</b>, which is why there are so
 * many of them. A hopper, a pipe and another mod's arm all read a container's one limit, so the batch keeps its
 * size without a rule of ours in each of them.
 */
public abstract class HandWorkedBlockEntity extends NamedMachineBlockEntity implements ImplementedInventory {

    /** The pieces in a full batch. */
    public static final int BATCH = 8;
    /** The strokes a batch takes. */
    public static final int STROKES = 4;
    /**
     * Ticks from one stroke to the next, by hand or by redstone. A held use key repeats every 4, which would run
     * the tool faster than it can be seen to move.
     */
    public static final int STROKE_TIME = 8;

    private final NonNullList<ItemStack> inventory;
    private final int[] inputs;
    private final int[] results;
    private int strokes;
    /** When the last stroke fell. Not saved: a stroke is over long before a world is closed and opened again. */
    private long struckAt = Long.MIN_VALUE;

    protected HandWorkedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int inputs, int results) {
        super(type, pos, state);
        this.inventory = NonNullList.withSize(inputs + results, ItemStack.EMPTY);
        this.inputs = IntStream.range(0, inputs).toArray();
        this.results = IntStream.range(inputs, inputs + results).toArray();
    }

    // ----- what a block says of itself -----

    /** The batch being worked, as one stack: a copy, empty when there is none. */
    public abstract ItemStack batch();

    /** Takes the batch out of its slots. */
    protected abstract void clearBatch();

    /** Puts in as much of {@code stack} as there is room for, and returns how much went. The stack is left as it was. */
    public abstract int load(ItemStack stack);

    /** Whether a stroke would do anything to the batch as it stands. */
    protected abstract boolean ready();

    /** The first stroke falls. */
    protected void begin() {
    }

    /** What {@code batch} comes to, in stacks of any size, or nothing if its recipe is gone. */
    protected abstract List<ItemStack> finish(ServerLevel world, ItemStack batch);

    /** {@code state} as it looks with what is in the block now. */
    protected abstract BlockState show(BlockState state);

    /** Why a stroke does nothing, for the player, or null if there is nothing to say. */
    @Nullable
    public Component refusal() {
        return null;
    }

    // ----- working it -----

    public int strokes() {
        return strokes;
    }

    public boolean finished() {
        for (int slot : results) {
            if (!inventory.get(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Whether the tool is back up after the last stroke. */
    public boolean toolIsUp() {
        return level == null || struckAt == Long.MIN_VALUE || level.getGameTime() - struckAt >= STROKE_TIME;
    }

    /** Whether the batch may still grow: nothing struck yet, and nothing left to take. */
    protected boolean open() {
        return strokes == 0 && !finished();
    }

    /** One stroke. The last one leaves the results in place of the batch. */
    public boolean strike(ServerLevel world) {
        if (finished() || !toolIsUp() || !ready()) {
            return false;
        }
        struckAt = world.getGameTime();
        if (strokes == 0) {
            begin();
        }
        strokes++;
        if (strokes >= STROKES) {
            strokes = 0;
            List<ItemStack> made = finish(world, batch());
            if (!made.isEmpty()) { // else its recipe is gone since it went in: the batch stays, to be taken back
                clearBatch();
                store(world, made);
            }
        }
        setChanged();
        return true;
    }

    private void store(ServerLevel world, List<ItemStack> made) {
        int next = 0;
        for (ItemStack all : made) {
            int left = all.getCount();
            while (left > 0) {
                ItemStack part = all.copyWithCount(Math.min(left, getMaxStackSize(all)));
                left -= part.getCount();
                if (next < results.length) {
                    inventory.set(results[next++], part);
                } else {
                    // Only a datapack's recipe can pay more than the block holds.
                    Containers.dropItemStack(world, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), part);
                }
            }
        }
    }

    /** Takes everything the batch came to, in whole stacks. */
    public List<ItemStack> takeResults() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : results) {
            ItemStack part = inventory.get(slot);
            inventory.set(slot, ItemStack.EMPTY);
            for (ItemStack stack : taken) {
                if (ItemStack.isSameItemSameComponents(stack, part)) {
                    int moved = Math.min(part.getCount(), stack.getMaxStackSize() - stack.getCount());
                    stack.grow(moved);
                    part.shrink(moved);
                }
            }
            if (!part.isEmpty()) {
                taken.add(part);
            }
        }
        setChanged();
        return taken;
    }

    /** Takes the batch back out, if no stroke has touched it. */
    public ItemStack takeBatch() {
        if (strokes > 0) {
            return ItemStack.EMPTY;
        }
        ItemStack batch = batch();
        clearBatch();
        setChanged();
        return batch;
    }

    /** 0 empty, 1 to 8 the pieces in, 9 to 11 the strokes they have had, 15 finished. */
    public int signal() {
        if (finished()) {
            return 15;
        }
        return strokes > 0 ? BATCH + strokes : batch().getCount();
    }

    /**
     * Shows what is in the block now. Hung on the save mark rather than on each change of a slot, because a pipe
     * tries a move before it makes it, and only the move it makes ends in this.
     */
    @Override
    public void setChanged() {
        if (batch().isEmpty()) {
            strokes = 0;
        }
        if (level instanceof ServerLevel world && !isRemoved()) {
            BlockState state = world.getBlockState(worldPosition);
            if (state.is(getBlockState().getBlock())) {
                BlockState shown = show(state);
                if (shown != state) {
                    world.setBlock(worldPosition, shown, Block.UPDATE_ALL);
                }
            }
        }
        super.setChanged();
    }

    // ----- inventory: in from the top and the sides, out below -----

    @Override
    public NonNullList<ItemStack> getItems() {
        return inventory;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? results : inputs;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= inputs.length;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    // ----- persistence -----

    @Override
    protected void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        ContainerHelper.saveAllItems(nbt, inventory, registries);
        nbt.putInt("Strokes", strokes);
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        inventory.clear();
        ContainerHelper.loadAllItems(nbt, inventory, registries);
        strokes = Math.clamp(nbt.getInt("Strokes"), 0, STROKES - 1);
    }
}
