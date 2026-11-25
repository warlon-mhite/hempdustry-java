package com.warlonmhite.hempdustry.fabric.compat;

import dev.emi.trinkets.api.TrinketsApi;
import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Trinkets Updated: what a player wears in its accessory slots, a backpack on the back among them. Loaded only when
 * the mod is present ({@code FabricPlatform#wornAccessories}).
 */
public final class TrinketsSlots {
    private TrinketsSlots() {
    }

    /** Hands {@code out} every stack {@code player} wears in a Trinkets slot, cosmetic ones included. */
    public static void wornBy(Player player, Consumer<ItemStack> out) {
        TrinketsApi.getTrinketComponent(player).ifPresent(worn -> worn.forEach((slot, stack) -> out.accept(stack)));
    }
}
