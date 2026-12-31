package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Stash Jar never goes inside a shulker box, as a shulker box never goes in one: a stash of stashes would carry
 * thousands of buds in one slot and one packet. By hand here, by hopper in {@code ShulkerBoxBlockEntityMixin}: on
 * 1.16.5 the box refuses only its own kind, and asks no item.
 */
@Mixin(ShulkerBoxSlot.class)
public abstract class ShulkerBoxSlotMixin {
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void hempdustry$noStashOfStashes(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof StashJarItem) {
            cir.setReturnValue(false);
        }
    }
}
