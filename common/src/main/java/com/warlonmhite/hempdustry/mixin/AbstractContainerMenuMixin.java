package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.warlonmhite.hempdustry.entity.ai.StashSmell;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A click that takes buds out of a placed block's slots lets that block's smell out ({@link StashSmell}): every click
 * a client sends comes through {@code clicked}, whatever kind it is, and this version's {@code clicked} is its one
 * call to {@code doClick} inside a crash report's catch, so the buds in the block's slots are read around that call.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @WrapOperation(method = "clicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;doClick(IILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;)V"))
    private void hempdustry$smellWhatATakeOutLetsOut(AbstractContainerMenu menu, int slotIndex, int button,
                                                     ClickType input, Player player, Operation<Void> original) {
        ItemStack[] before = StashSmell.budsInBlockSlots(menu, player);
        original.call(menu, slotIndex, button, input, player);
        StashSmell.afterClick(menu, player, before);
    }
}
