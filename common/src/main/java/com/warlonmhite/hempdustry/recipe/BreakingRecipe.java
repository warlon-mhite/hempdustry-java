package com.warlonmhite.hempdustry.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * What the Hemp Brake makes of one stalk: its fibre, and the hurds the fibre is beaten free of.
 *
 * <p>The results are a list because breaking parts a thing in two. They are per stalk, whatever the
 * size of the batch on the blades. The first is the one a recipe viewer names the page by.
 */
public record BreakingRecipe(Ingredient ingredient, List<ItemStack> results)
        implements Recipe<SingleRecipeInput> {

    /** More results than this and a recipe viewer's page has no room to show them. */
    public static final int MAX_RESULTS = 3;

    private static final Codec<List<ItemStack>> RESULTS = ItemStack.STRICT_CODEC.listOf(1, MAX_RESULTS);

    /** The recipe the brake at {@code level} breaks {@code stack} by, if any names it. */
    public static Optional<BreakingRecipe> of(Level level, ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : level.getRecipeManager().getAllRecipesFor(ModRecipes.BREAKING_TYPE).stream()
                .map(RecipeHolder::value)
                .filter(recipe -> recipe.ingredient().test(stack))
                .findFirst();
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level world) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider lookup) {
        return results.getFirst().copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider lookup) {
        return results.getFirst();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<? extends BreakingRecipe> getSerializer() {
        return ModRecipes.BREAKING;
    }

    @Override
    public RecipeType<? extends BreakingRecipe> getType() {
        return ModRecipes.BREAKING_TYPE;
    }

    /** The recipe's JSON; {@link Serializer} is made of this and {@link #STREAM_CODEC}. */
    public static final MapCodec<BreakingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(BreakingRecipe::ingredient),
            RESULTS.fieldOf("results").forGetter(BreakingRecipe::results)
    ).apply(instance, BreakingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BreakingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, BreakingRecipe::ingredient,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_RESULTS)), BreakingRecipe::results,
            BreakingRecipe::new);

    public static final class Serializer implements RecipeSerializer<BreakingRecipe> {
        @Override
        public MapCodec<BreakingRecipe> codec() {
            return MAP_CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BreakingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
