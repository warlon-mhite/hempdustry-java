package com.warlonmhite.hempdustry.entity.ai;

import com.warlonmhite.hempdustry.platform.Services;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a player wears outside the inventory, in the slots other mods add: a backpack on the back is carried as
 * surely as one in the hotbar. Vanilla's own equipment slots are the inventory's already
 * ({@code Inventory#getContainerSize} walks them), and so is a slot a mod adds to the inventory itself.
 *
 * <p>The mods are the loader's to ask ({@code Platform#wornAccessories}), because their APIs are not the same on
 * the two loaders on this line: Trinkets Updated and Traveler's Backpack on Fabric, Curios and Traveler's Backpack
 * on NeoForge. Each is asked only when its mod is loaded, so a player with none of them never loads a line of their
 * code.
 */
public final class WornSlots {
    private WornSlots() {
    }

    /** Every stack {@code player} wears in another mod's slot; empty stacks are left out. */
    public static List<ItemStack> of(Player player) {
        List<ItemStack> worn = new ArrayList<>();
        Services.PLATFORM.wornAccessories(player, stack -> {
            if (!stack.isEmpty()) {
                worn.add(stack);
            }
        });
        return worn;
    }
}
