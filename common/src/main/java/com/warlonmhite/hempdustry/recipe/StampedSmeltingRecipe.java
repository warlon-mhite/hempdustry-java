package com.warlonmhite.hempdustry.recipe;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/**
 * Vanilla smelting whose result keeps the chemotype of what burned: a CBD leaf or bud chars into CBD
 * scorched hemp. A bud is its strain's chemotype, anything else its stamp ({@link Stamping#matter}).
 * Still a {@code minecraft:smelting} recipe to every furnace, only with its own serializer.
 */
public class StampedSmeltingRecipe extends SmeltingRecipe {

    public StampedSmeltingRecipe(ResourceLocation id, String group, CookingBookCategory category, Ingredient ingredient,
                                 ItemStack result, float experience, int cookingTime) {
        super(id, group, category, ingredient, result, experience, cookingTime);
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess access) {
        return Stamping.apply(super.assemble(input, access), Stamping.matter(input.getItem(0), access));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.STAMPED_SMELTING;
    }

    /**
     * Vanilla's smelting serializer, building this class: 200 ticks when the JSON names none. Vanilla's
     * own reads the file, since the factory {@code SimpleCookingSerializer} takes is not public here.
     */
    public static RecipeSerializer<StampedSmeltingRecipe> serializer() {
        return new RecipeSerializer<>() {
            @Override
            public StampedSmeltingRecipe fromJson(ResourceLocation id, JsonObject json) {
                return of(RecipeSerializer.SMELTING_RECIPE.fromJson(id, json));
            }

            @Override
            public StampedSmeltingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
                return of(RecipeSerializer.SMELTING_RECIPE.fromNetwork(id, buf));
            }

            @Override
            public void toNetwork(FriendlyByteBuf buf, StampedSmeltingRecipe recipe) {
                RecipeSerializer.SMELTING_RECIPE.toNetwork(buf, recipe);
            }
        };
    }

    private static StampedSmeltingRecipe of(SmeltingRecipe base) {
        return new StampedSmeltingRecipe(base.getId(), base.getGroup(), base.category(), base.getIngredients().get(0),
                base.getResultItem(null), base.getExperience(), base.getCookingTime());
    }
}
