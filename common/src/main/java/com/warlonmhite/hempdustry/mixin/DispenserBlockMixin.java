package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.warlonmhite.hempdustry.block.ModDispenserBehaviors;
import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Puts the mod's behaviours for a stack in front of the list a dispenser is about to try ({@link ModDispenserBehaviors}
 * says why not in the item's component). A dropper has its own list and never asks this one.
 */
@Mixin(DispenserBlock.class)
abstract class DispenserBlockMixin {

    @ModifyReturnValue(method = "getDispenseMethods", at = @At("RETURN"))
    private List<DispenseBehavior> hempdustry$tryOursFirst(List<DispenseBehavior> own, ServerLevel level, ItemStack stack) {
        return ModDispenserBehaviors.before(stack, own);
    }
}
