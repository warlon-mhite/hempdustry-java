package com.warlonmhite.hempdustry.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.warlonmhite.hempdustry.client.StashJarMouseActions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ItemSlotMouseAction;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gives a slot holding a Stash Jar the bundle's scroll menu, through the jar's own {@link StashJarMouseActions}.
 *
 * <p>Since 26.4 each slot on a screen is a widget with one mouse action of its own, always the bundle's. It is asked for
 * in three places, a scroll, a click and the mouse leaving, and each gets the jar's instead while the slot holds a jar;
 * a slot holding anything else keeps the one it has.
 */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
    @Shadow
    @Final
    private Slot slot;

    @Unique
    private final StashJarMouseActions hempdustry$stashJar = new StashJarMouseActions(Minecraft.getInstance());

    @ModifyExpressionValue(method = {"mouseScrolled", "clickSlot", "onStopHovering"}, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;itemSlotMouseAction:Lnet/minecraft/client/gui/ItemSlotMouseAction;"))
    private ItemSlotMouseAction hempdustry$stashJarMenu(ItemSlotMouseAction own) {
        return hempdustry$stashJar.matches(slot) ? hempdustry$stashJar : own;
    }
}
