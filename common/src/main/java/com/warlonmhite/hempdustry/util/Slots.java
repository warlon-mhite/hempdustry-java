package com.warlonmhite.hempdustry.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** What the newer lines' {@code Slot} does for a bundle, and 1.16.5's does not: taking from and putting into a slot by its own rules. */
public final class Slots {

    private Slots() {
    }

    /** Whether {@code player} may both take from {@code slot} and put its stack back. */
    public static boolean allowModification(Slot slot, Player player) {
        return slot.mayPickup(player) && slot.mayPlace(slot.getItem());
    }

    /** Takes at most {@code max} of the slot's stack, or nothing where the slot gives only the whole of it. */
    public static ItemStack safeTake(Slot slot, int count, int max, Player player) {
        if (!slot.mayPickup(player) || !allowModification(slot, player) && max < slot.getItem().getCount()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = slot.remove(Math.min(count, max));
        if (taken.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (slot.getItem().isEmpty()) {
            slot.set(ItemStack.EMPTY);
        }
        slot.onTake(player, taken);
        return taken;
    }

    /** Puts as much of {@code stack} into {@code slot} as it takes; {@code stack} keeps the rest, and is answered. */
    public static ItemStack safeInsert(Slot slot, ItemStack stack) {
        if (stack.isEmpty() || !slot.mayPlace(stack)) {
            return stack;
        }
        ItemStack held = slot.getItem();
        int room = Math.min(stack.getCount(), Math.min(slot.getMaxStackSize(stack), stack.getMaxStackSize()) - held.getCount());
        if (held.isEmpty()) {
            slot.set(stack.split(room));
        } else if (room > 0 && Stacks.isSameItemSameTags(held, stack)) {
            stack.shrink(room);
            held.grow(room);
            slot.set(held);
        }
        return stack;
    }
}
