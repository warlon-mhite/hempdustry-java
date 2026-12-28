package com.warlonmhite.hempdustry.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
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
 * What the Mortar Trough makes of a full batch of one thing in water, and what it makes of the same batch with lime
 * in it. Lime is a bonus and never asked for: the binder is part of what hempcrete is, so with it the same hemp
 * goes further.
 */
public record MixingRecipe(Ingredient ingredient, ItemStack result, ItemStack limedResult)
        implements Recipe<SingleRecipeInput> {

    /** The recipe the trough at {@code level} mixes {@code stack} by, if any names it. */
    public static Optional<MixingRecipe> of(Level level, ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : level.getRecipeManager().getAllRecipesFor(ModRecipes.MIXING_TYPE).stream()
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
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider lookup) {
        return result;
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
    public RecipeSerializer<? extends MixingRecipe> getSerializer() {
        return ModRecipes.MIXING;
    }

    @Override
    public RecipeType<? extends MixingRecipe> getType() {
        return ModRecipes.MIXING_TYPE;
    }

    /** The recipe's JSON; {@link Serializer} is made of this and {@link #STREAM_CODEC}. */
    public static final MapCodec<MixingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(MixingRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MixingRecipe::result),
            ItemStack.STRICT_CODEC.fieldOf("limed_result").forGetter(MixingRecipe::limedResult)
    ).apply(instance, MixingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MixingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, MixingRecipe::ingredient,
            ItemStack.STREAM_CODEC, MixingRecipe::result,
            ItemStack.STREAM_CODEC, MixingRecipe::limedResult,
            MixingRecipe::new);

    public static final class Serializer implements RecipeSerializer<MixingRecipe> {
        @Override
        public MapCodec<MixingRecipe> codec() {
            return MAP_CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MixingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
