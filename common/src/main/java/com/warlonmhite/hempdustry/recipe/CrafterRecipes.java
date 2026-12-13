package com.warlonmhite.hempdustry.recipe;

import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Which recipes a crafting machine that assembles the real grid may make, though Create is told to leave them
 * alone.
 *
 * <p>The stamped, infused and container-carried crafts make what their inputs carry, so their serializers
 * are in {@code #create:automation_ignore}: Create's mixer and press copy a recipe's written result, which
 * would be the wrong chemotype. But Create asks the same tag for its Mechanical Crafter, and the crafter
 * assembles the recipe with the very grid it holds, as a crafting table does. So every crafting recipe of the
 * mod is let through to the crafter; the mixer and the press still leave them alone.
 */
public final class CrafterRecipes {

    private CrafterRecipes() {
    }

    /** Whether a crafter that assembles the grid it holds may make {@code recipe}. */
    public static boolean letThrough(Recipe<?> recipe) {
        if (!(recipe instanceof CraftingRecipe)) {
            return false;
        }
        ResourceLocation serializer = BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer());
        return serializer != null && Hempdustry.MOD_ID.equals(serializer.getNamespace());
    }
}
