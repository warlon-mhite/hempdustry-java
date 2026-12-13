package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.warlonmhite.hempdustry.recipe.PatternInputs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a Refined Storage crafting pattern in fuzzy mode to the components a recipe of the mod reads
 * ({@link PatternInputs}). Refined Storage resolves a fuzzy slot to every item of the recipe's ingredient,
 * plain; for a slot of ours recorded with a stack that carries components, this hands it back that stack
 * alone, which Refined Storage then takes as an exact input.
 *
 * <p>Optional on both counts: {@link HempdustryMixinPlugin} adds it only when Refined Storage is there, and if a
 * build of it moves the method or the call, the injection is left out with no error (the pattern is then as
 * fuzzy as before).
 */
@Pseudo
@Mixin(targets = "com.refinedmods.refinedstorage.common.autocrafting.PatternResolver", remap = false)
abstract class RefinedStoragePatternMixin {

    @WrapOperation(method = "getFuzzyInput", require = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/item/crafting/Ingredient;getItems()[Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack[] hempdustry$keepTheRecordedStack(Ingredient ingredient, Operation<ItemStack[]> original,
                                                       @Local(argsOnly = true) CraftingRecipe recipe,
                                                       @Local(argsOnly = true) ItemStack recorded) {
        return PatternInputs.keepsTheRecordedStack(recipe, recorded)
                ? new ItemStack[]{recorded.copyWithCount(1)} : original.call(ingredient);
    }
}
