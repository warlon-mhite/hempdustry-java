package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.warlonmhite.hempdustry.recipe.CrafterRecipes;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets Create's Mechanical Crafter make the crafts of the mod that {@code #create:automation_ignore} keeps off
 * its mixer and press ({@link CrafterRecipes}): Create asks that one tag for all three machines, and only the
 * crafter assembles the grid it holds.
 *
 * <p>Optional on both counts: {@link HempdustryMixinPlugin} adds it only when Create is there, and if a build of
 * it moves the method or the call, the injection is left out with no error (the crafter then refuses them as
 * before). The call is named without its descriptor, which holds a game class that goes by another name in a
 * player's Fabric game; Create has one method of that name.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.crafter.RecipeGridHandler", remap = false)
abstract class CreateCrafterMixin {

    @WrapOperation(method = "isRecipeAllowed", require = 0, remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/simibubi/create/AllRecipeTypes;shouldIgnoreInAutomation"))
    private static boolean hempdustry$letOurCraftsThrough(Recipe<?> recipe, Operation<Boolean> original) {
        return !CrafterRecipes.letThrough(recipe) && original.call(recipe);
    }
}
