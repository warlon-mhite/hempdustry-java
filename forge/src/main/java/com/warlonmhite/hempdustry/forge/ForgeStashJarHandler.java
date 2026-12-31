package com.warlonmhite.hempdustry.forge;

import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.component.StashContents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import java.util.List;
import com.google.common.collect.ImmutableList;
import com.warlonmhite.hempdustry.util.Stacks;

/**
 * A placed Stash Jar to Forge's item handlers, and so to a hopper (Forge moves a hopper's items
 * through the capability when the block is no container) and to every pipe. In: only what
 * {@code #hempdustry:stash_jar_storable} takes, as many as the jar has room for, blended into its
 * strain. Out: newest strain first and its best buds first, the order an empty hand takes them.
 *
 * <p>The handler's slots are the stacks each strain would give back, newest strain first, plus one
 * empty slot past them: each stack's slot holds what it has and its kind's room left in the slots it fills (on
 * the kind's first stack), and the empty slot's limit is a new kind's room, its free slots of 64: a jar takes a
 * new kind only into a free slot, so one with every slot taken has no room for a third strain however few items it
 * holds. A jar with no room for anything lists no empty slot at all, so a hopper above sees it full, as it sees a full
 * chest. The limits add up to no more than the jar's. Each stack has one slot that takes it ({@link #home}), and the
 * jar puts it where it keeps it, in its own order: a caller that simulates a move slot by slot, as Forge's
 * {@code insertItemStacked} does, is told the jar's room once, the room the real move then finds. A simulated move runs on the contents, one
 * immutable value, and puts them back; a real one tells the world at once, as this version's handlers have no
 * transaction to wait for.
 */
final class ForgeStashJarHandler implements IItemHandler {
    private final StashJarBlockEntity jar;
    // The parts of the contents value last asked about. A pipe or a storage bus asks slot by slot,
    // and the value never changes, only gets replaced, so one layout serves the whole scan.
    private StashContents laidOut;
    private List<ItemStack> parts = ImmutableList.of();
    private List<Integer> rooms = ImmutableList.of();

    ForgeStashJarHandler(StashJarBlockEntity jar) {
        this.jar = jar;
    }

    private List<ItemStack> parts() {
        StashContents contents = jar.contents();
        if (contents != laidOut) {
            parts = contents.parts();
            rooms = contents.partRooms();
            laidOut = contents;
        }
        return parts;
    }

    @Override
    public int getSlots() {
        return parts().size() + (hasRoom() ? 1 : 0);
    }

    /** Whether anything at all still fits: a free slot, or a stack of a kind inside short of 64. */
    private boolean hasRoom() {
        StashContents contents = jar.contents();
        if (contents.freeSlots(jar.capacity()) > 0) {
            return true;
        }
        for (StashContents.Entry entry : contents.entries()) {
            if (entry.count() % StashContents.SLOT != 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * The one slot that takes {@code stack}: the slot of the stack the jar gives back that it is the same as, else the
     * empty slot, where a new kind, or another tier of one inside, blends in; -1 when neither is listed.
     * {@code insertItemStacked} tries the stacks it matches, then the empty slots, so it finds this slot and no other.
     */
    private int home(ItemStack stack) {
        List<ItemStack> parts = parts();
        for (int i = 0; i < parts.size(); i++) {
            if (Stacks.isSameItemSameTags(parts.get(i), stack)) {
                return i;
            }
        }
        return hasRoom() ? parts.size() : -1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        List<ItemStack> parts = parts();
        return slot >= 0 && slot < parts.size() ? parts.get(slot).copy() : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !StashContents.storable(stack) || slot != home(stack)) {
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
        int taken = jar.extractInTransaction(stack -> Stacks.isSameItemSameTags(stack, wanted),
                Math.min(amount, wanted.getMaxStackSize()), () -> moved[0] = true);
        finish(before, moved[0], simulate);
        return taken > 0 ? Stacks.copyWithCount(wanted, taken) : ItemStack.EMPTY;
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
        // A stack's slot holds what it has and the room its kind has left in its own slots; the last, empty one the
        // room a new kind has, in slots.
        List<ItemStack> parts = parts();
        return slot >= 0 && slot < parts.size() ? parts.get(slot).getCount() + rooms.get(slot)
                : jar.contents().freeSlots(jar.capacity()) * StashContents.SLOT;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return StashContents.storable(stack);
    }
}
