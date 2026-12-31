package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A hopper puts no Stash Jar in a shulker box either; see {@code ShulkerBoxSlotMixin}. */
@Mixin(ShulkerBoxBlockEntity.class)
public abstract class ShulkerBoxBlockEntityMixin {
    @Inject(method = "canPlaceItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void hempdustry$noStashOfStashes(int slot, ItemStack stack, @Nullable Direction side,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof StashJarItem) {
            cir.setReturnValue(false);
        }
    }
}
