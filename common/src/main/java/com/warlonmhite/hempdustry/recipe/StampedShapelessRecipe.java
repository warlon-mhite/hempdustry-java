package com.warlonmhite.hempdustry.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * A shapeless recipe over stamped hemp matter: one chemotype per craft, carried to the result
 * ({@link Stamping}). A moon rock of CBD hash is a CBD moon rock. The JSON is vanilla's shapeless
 * recipe, field for field, with the result's {@code "nbt"} read as {@link DataShapelessRecipe} reads it.
 */
public class StampedShapelessRecipe extends ShapelessRecipe {

    public StampedShapelessRecipe(ShapelessRecipe base) {
        super(base.getId(), base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return super.matches(input, level) && Stamping.agrees(input);
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess access) {
        return Stamping.carry(input, super.assemble(input, access), access);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.STAMPED_SHAPELESS;
    }

    public static class Serializer implements RecipeSerializer<StampedShapelessRecipe> {
        @Override
        public StampedShapelessRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new StampedShapelessRecipe(RecipeJson.shapeless(id, json));
        }

        @Override
        public StampedShapelessRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new StampedShapelessRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, StampedShapelessRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
        }
    }
}
