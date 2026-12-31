package com.warlonmhite.hempdustry.forge;

import com.warlonmhite.hempdustry.platform.ItemTransfer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import java.util.ArrayList;
import java.util.List;
import com.google.common.collect.ImmutableList;

/**
 * Forge's item handlers. All or nothing the way they allow it: the whole stack is offered as a
 * simulation first, and only a storage that would take all of it is given it -- both on the server
 * thread, with nothing in between. Vanilla's containers answer through it too; the mod's own machines
 * are added to it where the mod starts ({@code HempdustryForge}).
 */
public final class ForgeItemTransfer implements ItemTransfer {
    @Override
    public List<ItemStack> contents(ItemStack container) {
        if (container.isEmpty()) {
            return ImmutableList.of();
        }
        // A backpack, and on Forge 47 a shulker box, answers through the stack's item handler; another block item
        // with none is read from its saved block entity, as on Fabric.
        IItemHandler handler = container.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).resolve().orElse(null);
        return handler == null ? ItemTransfer.savedItems(container) : read(handler);
    }

    @Override
    public List<ItemStack> contents(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = blockEntity == null ? null
                : blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).resolve().orElse(null);
        return handler == null ? ImmutableList.of() : read(handler);
    }

    private static List<ItemStack> read(IItemHandler handler) {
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
        BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = blockEntity == null ? null
                : blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).orElse(null);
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
