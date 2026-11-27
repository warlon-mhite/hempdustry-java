package com.warlonmhite.hempdustry.fabric.compat;

import com.tiviacz.travelersbackpack.components.BackpackContainerContents;
import com.tiviacz.travelersbackpack.init.ModDataComponents;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;

/**
 * What a Traveler's Backpack keeps in its storage, read off the stack: the mod keeps it in a component of its own type
 * ({@code travelersbackpack:backpack_container}), not the game's container component, and this version's Fabric API
 * has no item storage of a stack to ask instead. Only the storage: its tool slots hold tools. Loaded only when the mod
 * is present ({@code FabricItemTransfer#contents}).
 */
public final class TravelersBackpackContents {
    private TravelersBackpackContents() {
    }

    /** Hands {@code out} a copy of every stack {@code backpack}'s storage holds. */
    public static void of(ItemStack backpack, Consumer<ItemStack> out) {
        BackpackContainerContents storage = backpack.get(ModDataComponents.BACKPACK_CONTAINER);
        if (storage == null) {
            return;
        }
        for (ItemStack stack : storage.getItems()) {
            if (!stack.isEmpty()) {
                out.accept(stack.copy());
            }
        }
    }
}
