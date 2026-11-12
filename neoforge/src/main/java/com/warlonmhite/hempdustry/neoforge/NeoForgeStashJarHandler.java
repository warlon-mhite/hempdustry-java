package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.component.StashContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * A placed Stash Jar to NeoForge's item handlers, and so to a hopper (NeoForge moves a hopper's items
 * through the capability when the block is no container) and to every pipe. In: only what
 * {@code #hempdustry:stash_jar_storable} takes, as many as the jar has room for. Out: newest first, the
 * order an empty hand takes them.
 *
 * <p>The handler's slots are the jar's entries, newest first, plus one empty slot past them for a new
 * kind. An insert lands wherever the jar puts it, whatever slot it names: the jar keeps its own order.
 * A simulated move runs on the contents, one immutable value, and puts them back; a real one tells the
 * world at once, as this version's handlers have no transaction to wait for.
 */
final class NeoForgeStashJarHandler implements IItemHandler {
    private final StashJarBlockEntity jar;

    NeoForgeStashJarHandler(StashJarBlockEntity jar) {
        this.jar = jar;
    }

    private List<ItemStack> entries() {
        return jar.contents().items();
    }

    @Override
    public int getSlots() {
        return entries().size() + 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        List<ItemStack> entries = entries();
        return slot >= 0 && slot < entries.size() ? entries.get(slot).copy() : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !StashContents.storable(stack)) {
            return stack;
        }
        StashContents before = jar.contents();
        ItemStack rest = stack.copy();
        boolean[] moved = {false};
        jar.insertInTransaction(rest, () -> moved[0] = true);
        finish(before, moved[0], simulate);
        return rest;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack wanted = getStackInSlot(slot);
        if (wanted.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        StashContents before = jar.contents();
        boolean[] moved = {false};
        int taken = jar.extractInTransaction(stack -> ItemStack.isSameItemSameComponents(stack, wanted),
                Math.min(amount, wanted.getMaxStackSize()), () -> moved[0] = true);
        finish(before, moved[0], simulate);
        return taken > 0 ? wanted.copyWithCount(taken) : ItemStack.EMPTY;
    }

    /** A simulated move puts the contents back as they were; a real one tells the world. */
    private void finish(StashContents before, boolean moved, boolean simulate) {
        if (!moved) {
            return;
        }
        if (simulate) {
            jar.setContentsInTransaction(before);
        } else {
            jar.contentsChanged();
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return StashContents.storable(stack);
    }
}
