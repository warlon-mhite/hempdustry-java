package com.warlonmhite.hempdustry.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/**
 * Vanilla smelting whose result keeps the chemotype of what burned: a CBD leaf or bud chars into CBD
 * scorched hemp. A bud is its strain's chemotype, anything else its stamp ({@link Stamping#matter}).
 * Still a {@code minecraft:smelting} recipe to every furnace, only with its own serializer.
 *
 * <h2>One recipe per chemotype</h2>
 *
 * The assemble stamps, but a machine of another mod may copy the written result instead. So a recipe
 * whose input carries its chemotype per stack (the leaf and schwag) is written once per chemotype, with a
 * {@code chemotype} field: its ingredient then takes only that chemotype ({@link ChemotypeIngredient}),
 * and its written result carries the same one. A bud needs none, since its strain fixes its chemotype:
 * each bud has a recipe of its own whose written result already carries it.
 */
public class StampedSmeltingRecipe extends SmeltingRecipe {

    /** The ingredient as the file writes it, before the chemotype narrows it. */
    private final Ingredient written;
    private final Optional<Chemotype> chemotype;

    public StampedSmeltingRecipe(String group, CookingBookCategory category, Ingredient ingredient,
                                 ItemStack result, float experience, int cookingTime) {
        this(group, category, ingredient, result, experience, cookingTime, Optional.empty());
    }

    public StampedSmeltingRecipe(String group, CookingBookCategory category, Ingredient ingredient,
                                 ItemStack result, float experience, int cookingTime, Optional<Chemotype> chemotype) {
        super(group, category, chemotype.map(only -> ChemotypeIngredient.of(ingredient, only)).orElse(ingredient),
                result, experience, cookingTime);
        this.written = ingredient;
        this.chemotype = chemotype;
    }

    /** The one chemotype this recipe takes, or empty when it takes its items of any. */
    public Optional<Chemotype> chemotype() {
        return chemotype;
    }

    /**
     * The result as the recipe file writes it, before {@link #assemble} stamps it: what a machine of
     * another mod gets when it copies the result rather than assembling it.
     */
    public ItemStack template() {
        return result().copy();
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider lookup) {
        return Stamping.apply(super.assemble(input, lookup), Stamping.matter(input.item(), lookup));
    }

    // SmeltingRecipe declares RecipeSerializer<SmeltingRecipe> — invariant; this serializer only
    // ever builds a StampedSmeltingRecipe, so the cast is sound.
    @SuppressWarnings("unchecked")
    @Override
    public RecipeSerializer<SmeltingRecipe> getSerializer() {
        return (RecipeSerializer<SmeltingRecipe>) (RecipeSerializer<?>) ModRecipes.STAMPED_SMELTING;
    }

    /** This recipe without its chemotype: what vanilla's cooking codecs read and write. */
    private StampedSmeltingRecipe unnarrowed() {
        return chemotype.isEmpty() ? this
                : new StampedSmeltingRecipe(group(), category(), written, result(), experience(), cookingTime());
    }

    private StampedSmeltingRecipe narrowedTo(Optional<Chemotype> only) {
        return only.isEmpty() ? this
                : new StampedSmeltingRecipe(group(), category(), written, result(), experience(), cookingTime(), only);
    }

    /**
     * Vanilla's smelting fields (200 ticks when the file names none), then the chemotype beside them: the
     * file keeps its plain ingredient list, which every loader reads, rather than a loader's own
     * custom-ingredient key.
     */
    public static RecipeSerializer<StampedSmeltingRecipe> serializer() {
        RecipeSerializer<StampedSmeltingRecipe> cooking = new AbstractCookingRecipe.Serializer<>(StampedSmeltingRecipe::new, 200);
        MapCodec<StampedSmeltingRecipe> codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                cooking.codec().forGetter(StampedSmeltingRecipe::unnarrowed),
                Chemotype.CODEC.optionalFieldOf("chemotype").forGetter(StampedSmeltingRecipe::chemotype)
        ).apply(instance, StampedSmeltingRecipe::narrowedTo));
        StreamCodec<RegistryFriendlyByteBuf, StampedSmeltingRecipe> streamCodec = StreamCodec.composite(
                cooking.streamCodec(), StampedSmeltingRecipe::unnarrowed,
                ByteBufCodecs.optional(Chemotype.PACKET_CODEC), StampedSmeltingRecipe::chemotype,
                StampedSmeltingRecipe::narrowedTo);
        return new RecipeSerializer<>() {
            @Override
            public MapCodec<StampedSmeltingRecipe> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, StampedSmeltingRecipe> streamCodec() {
                return streamCodec;
            }
        };
    }
}
