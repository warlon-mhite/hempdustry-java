package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.platform.ItemTransfer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * NeoForge's item handlers. All or nothing the way they allow it: the whole stack is offered as a
 * simulation first, and only a storage that would take all of it is given it -- both on the server
 * thread, with nothing in between. Vanilla's containers answer through it too; the mod's own machines
 * are added to it where the mod starts ({@code HempdustryNeoForge}).
 */
public final class NeoForgeItemTransfer implements ItemTransfer {
    @Override
    public List<ItemStack> contents(ItemStack container) {
        return container.isEmpty() ? List.of() : read(container.getCapability(Capabilities.ItemHandler.ITEM));
    }

    @Override
    public List<ItemStack> contents(Level level, BlockPos pos) {
        return read(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null));
    }

    private static List<ItemStack> read(IItemHandler handler) {
        if (handler == null) {
            return List.of();
        }
        List<ItemStack> inside = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                inside.add(stack.copy());
            }
        }
        return inside;
    }

    @Override
    public Result insertWhole(Level level, BlockPos pos, Direction side, ItemStack stack) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (handler == null) {
            return Result.NO_STORAGE;
        }
        if (!ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).isEmpty()) {
            return Result.FULL;
        }
        ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
        return Result.MOVED;
    }
}
