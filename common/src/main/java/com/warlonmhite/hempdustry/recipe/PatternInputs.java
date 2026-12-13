package com.warlonmhite.hempdustry.recipe;

import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

/**
 * What a storage network's crafting pattern may take in place of the stack it was recorded with.
 *
 * <p>A pattern in a "fuzzy" mode takes, for each slot, any item the recipe's ingredient lists, with no
 * components: for most recipes that only lets a pattern recorded with oak planks take birch planks. But
 * several crafts of the mod make what their inputs carry (nine CBD leaves make a CBD Block of Hemp
 * Leaves), and such a pattern writes its result once, when it is recorded. Fuzzy, it took the plain leaf,
 * which is THC, and still gave CBD leaves: every stamped craft laundered a chemotype.
 *
 * <p>So in a recipe of the mod, a slot recorded with a stack that carries components is kept to that very
 * stack, components and all; every other slot stays as fuzzy as the network makes it. A pattern recorded
 * with plain THC leaves keeps working fuzzy, since a plain leaf carries nothing.
 */
public final class PatternInputs {

    private PatternInputs() {
    }

    /** Whether a fuzzy pattern of {@code recipe} must take only {@code recorded} in the slot it was recorded in. */
    public static boolean keepsTheRecordedStack(Recipe<?> recipe, ItemStack recorded) {
        if (recorded.isEmpty() || recorded.getComponentsPatch().isEmpty()) {
            return false;
        }
        ResourceLocation serializer = BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer());
        return serializer != null && Hempdustry.MOD_ID.equals(serializer.getNamespace());
    }
}
