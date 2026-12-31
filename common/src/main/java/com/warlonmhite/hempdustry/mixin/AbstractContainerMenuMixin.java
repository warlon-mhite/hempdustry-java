package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.entity.ai.StashSmell;
import com.warlonmhite.hempdustry.item.ClickAction;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Two things a click does. A Stash Jar carried onto a slot, or clicked in one, answers the click itself
 * ({@link StashJarItem}), as a bundle does on the versions that have one: vanilla asks both stacks there before it
 * swaps them, and 1.16.5 asks neither. And a click that takes buds out of a placed block's slots lets that block's
 * smell out ({@link StashSmell}): every click a client sends comes through {@code clicked}, whatever kind it is, so
 * the buds in the block's slots are read before and after it.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Shadow
    @Final
    public List<Slot> slots;
    @Shadow
    private int quickcraftStatus;

    @Unique
    private ItemStack[] hempdustry$budsBefore;

    @Inject(method = "clicked", at = @At("HEAD"))
    private void hempdustry$countTheBuds(int slotIndex, int button, ClickType input, Player player,
                                         CallbackInfoReturnable<ItemStack> cir) {
        hempdustry$budsBefore = StashSmell.budsInBlockSlots((AbstractContainerMenu) (Object) this, player);
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void hempdustry$smellWhatATakeOutLetsOut(int slotIndex, int button, ClickType input, Player player,
                                                     CallbackInfoReturnable<ItemStack> cir) {
        ItemStack[] before = hempdustry$budsBefore;
        hempdustry$budsBefore = null;
        StashSmell.afterClick((AbstractContainerMenu) (Object) this, player, before);
    }

    /**
     * A plain click with a jar in it, where a drag is not under way. The answer is the slot's stack as it was, which
     * is vanilla's for any plain click: the client sends its own with the click, and a server that comes to another
     * sends every slot again.
     */
    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void hempdustry$askTheJar(int slotIndex, int button, ClickType input, Player player,
                                      CallbackInfoReturnable<ItemStack> cir) {
        if (input != ClickType.PICKUP || button != 0 && button != 1 || slotIndex < 0 || slotIndex >= slots.size()
                || quickcraftStatus != 0) {
            return;
        }
        Slot slot = slots.get(slotIndex);
        ItemStack carried = player.inventory.getCarried();
        ItemStack held = slot.getItem();
        if (!(carried.getItem() instanceof StashJarItem) && !(held.getItem() instanceof StashJarItem)) {
            return;
        }
        ItemStack before = held.copy();
        ClickAction action = button == 0 ? ClickAction.PRIMARY : ClickAction.SECONDARY;
        if (carried.getItem() instanceof StashJarItem
                && ((StashJarItem) carried.getItem()).overrideStackedOnOther(carried, slot, action, player)
                || held.getItem() instanceof StashJarItem
                && ((StashJarItem) held.getItem()).overrideOtherStackedOnMe(held, carried, slot, action, player,
                        player.inventory::setCarried)) {
            slot.setChanged();
            cir.setReturnValue(before);
        }
    }
}
