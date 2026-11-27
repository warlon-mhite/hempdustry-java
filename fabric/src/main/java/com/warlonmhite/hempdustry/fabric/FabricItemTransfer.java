package com.warlonmhite.hempdustry.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import com.warlonmhite.hempdustry.platform.ItemTransfer;
import com.warlonmhite.hempdustry.platform.ModReader;
import com.warlonmhite.hempdustry.fabric.compat.TravelersBackpackContents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Fabric's Transfer API, which also wraps every ordinary {@code Container} on its own. A partial
 * insert is simply never committed: closing the transaction without committing rolls it back.
 */
public final class FabricItemTransfer implements ItemTransfer {
    // Compiled against one build of the mod: another build that lacks what it calls is left off (ModReader).
    private static final ModReader TRAVELERS = new ModReader("Traveler's Backpack");

    @Override
    public List<ItemStack> contents(ItemStack container) {
        if (container.isEmpty()) {
            return List.of();
        }
        // This version's Transfer API has no storage of an item stack (its item lookup only reaches fluids), so what a
        // carried container holds is read from the game's own container component, which a shulker box and the
        // backpacks that keep their items in it carry, and from the backpacks of their own format the mod knows
        // (Traveler's Backpack). Any other backpack that keeps them in an API of its own is not seen.
        ItemContainerContents held = container.get(DataComponents.CONTAINER);
        List<ItemStack> inside = new ArrayList<>();
        if (held != null) {
            for (ItemStack stack : held.nonEmptyItems()) {
                inside.add(stack.copy());
            }
        } else if (FabricLoader.getInstance().isModLoaded("travelersbackpack")) {
            TRAVELERS.read(() -> TravelersBackpackContents.of(container, inside::add));
        }
        return inside;
    }

    @Override
    public List<ItemStack> contents(Level level, BlockPos pos) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, null);
        List<ItemStack> inside = new ArrayList<>();
        if (storage != null) {
            for (StorageView<ItemVariant> view : storage) {
                if (!view.isResourceBlank() && view.getAmount() > 0) {
                    inside.add(view.getResource().toStack((int) Math.min(view.getAmount(), Integer.MAX_VALUE)));
                }
            }
        }
        return inside;
    }

    @Override
    public Result insertWhole(Level level, BlockPos pos, Direction side, ItemStack stack) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        if (storage == null) {
            return Result.NO_STORAGE;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            if (storage.insert(ItemVariant.of(stack), stack.getCount(), transaction) < stack.getCount()) {
                return Result.FULL;
            }
            transaction.commit();
            return Result.MOVED;
        }
    }
}
