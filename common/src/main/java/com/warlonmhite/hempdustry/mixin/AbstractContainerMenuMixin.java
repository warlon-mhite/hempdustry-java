package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.warlonmhite.hempdustry.entity.ai.StashSmell;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A click that takes buds out of a placed block's slots lets that block's smell out ({@link StashSmell}): every click
 * a client sends comes through {@code clicked}, whatever kind it is, so the buds in the block's slots are read before
 * and after it. (This version's menus have no bundle selection, so nothing else is done here.)
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @WrapMethod(method = "clicked")
    private void hempdustry$smellWhatATakeOutLetsOut(int slotIndex, int button, ClickType input, Player player,
                                                     Operation<Void> original) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        ItemStack[] before = StashSmell.budsInBlockSlots(menu, player);
        original.call(slotIndex, button, input, player);
        StashSmell.afterClick(menu, player, before);
    }
}
