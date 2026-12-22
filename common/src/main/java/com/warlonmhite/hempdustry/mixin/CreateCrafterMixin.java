package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.warlonmhite.hempdustry.recipe.CrafterRecipes;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets Create's Mechanical Crafter make the crafts of the mod that {@code #create:automation_ignore} keeps off
 * its mixer and press ({@link CrafterRecipes}): Create asks that one tag for all three machines, and only the
 * crafter assembles the grid it holds. On Minecraft 26.3 Create is there as Create Fly.
 *
 * <p>Optional on both counts: {@link HempdustryMixinPlugin} adds it only when Create is there, and if a build of
 * it moves the method or the call, the injection is left out with no error (the crafter then refuses them as
 * before).
 */
@Pseudo
@Mixin(targets = "com.zurrtum.create.content.kinetics.crafter.RecipeGridHandler")
abstract class CreateCrafterMixin {

    @WrapOperation(method = "isRecipeAllowed", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/zurrtum/create/AllRecipeTypes;shouldIgnoreInAutomation(Lnet/minecraft/world/item/crafting/RecipeHolder;)Z"))
    private static boolean hempdustry$letOurCraftsThrough(RecipeHolder<?> recipe, Operation<Boolean> original) {
        return !CrafterRecipes.letThrough(recipe.value()) && original.call(recipe);
    }
}
