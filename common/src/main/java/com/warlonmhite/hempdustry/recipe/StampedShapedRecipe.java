package com.warlonmhite.hempdustry.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * A shaped recipe over stamped hemp matter: it matches only when that matter shares one chemotype,
 * and its result carries it ({@link Stamping}). Nine CBD leaves make a CBD Block of Hemp Leaves, and a
 * spliff of CBD schwag smokes CBD. The JSON is vanilla's shaped recipe, field for field, with the
 * result's {@code "nbt"} read as {@link DataShapedRecipe} reads it.
 */
public class StampedShapedRecipe extends ShapedRecipe {

    public StampedShapedRecipe(ShapedRecipe base) {
        super(base.getId(), base.getGroup(), base.category(), base.getWidth(), base.getHeight(),
                base.getIngredients(), base.getResultItem(null), base.showNotification());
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
        return ModRecipes.STAMPED_SHAPED;
    }

    public static class Serializer implements RecipeSerializer<StampedShapedRecipe> {
        @Override
        public StampedShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new StampedShapedRecipe(RecipeJson.shaped(id, json));
        }

        @Override
        public StampedShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new StampedShapedRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, StampedShapedRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
        }
    }
}
