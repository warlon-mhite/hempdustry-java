package com.warlonmhite.hempdustry.fabric.compat;

import com.tiviacz.travelersbackpack.attachment.AttachmentUtils;
import com.tiviacz.travelersbackpack.attachment.TravelersBackpackAttachment;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Traveler's Backpack's own back slot: a backpack worn there is kept on the player, outside the inventory. Only the
 * slot of its own: when the mod puts a worn backpack in an accessory slot instead, that slot is read on its own, so
 * asking the mod for "the backpack worn" here would count it twice. Loaded only when the mod is present.
 */
public final class TravelersBackSlot {
    private TravelersBackSlot() {
    }

    /** Hands {@code out} the backpack {@code player} wears in Traveler's Backpack's own slot, if any. */
    public static void wornBy(Player player, Consumer<ItemStack> out) {
        // By the class and never by the interface older builds hand it out as, which newer ones (10.11.12) no longer
        // have: a method reference or a lambda over it would name that interface in the compiled class and fail there.
        Optional<?> worn = AttachmentUtils.getAttachment(player);
        if (worn.orElse(null) instanceof TravelersBackpackAttachment own) {
            out.accept(own.getBackpack());
        }
    }
}
