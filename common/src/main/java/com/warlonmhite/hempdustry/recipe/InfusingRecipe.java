package com.warlonmhite.hempdustry.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.Hempdustry;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * What the Infuser turns into what: the three things it accepts, and the one thing it yields.
 *
 * <p>It is <b>one recipe describing a whole machine</b>, not one recipe per craft, because the
 * machine's two axes cannot be written down as recipes. Strength is how much hemp dissolved in and
 * Quality is a score over the simmer and the washed ratio — both live in the block entity and always
 * will. What was hardcoded and did not need to be is <em>which items</em> play each part, and that is
 * everything here: a pack can point the tub at another mod's milk substitute, accept another mod's
 * decarboxylated hemp, or change what a batch produces, and a recipe viewer can finally show the
 * conversion at all.
 *
 * <p>The hemp ingredients are separate because the machine treats them differently — washed hemp
 * is what makes {@code Clean} and {@code Perfect} reachable, scorched hemp counts a quarter and
 * pulls the grade down, and absorption spends the cheapest first. A single ingredient with a flag
 * would not survive that.
 *
 * <p><b>{@code scorched_hemp} is optional, and has to be.</b> It was added after the recipe shipped,
 * so a pack that overrides {@code infusing.json} with the three fields it knew about must keep
 * loading — a required field would take the whole tub down with a parse error. Absent means the tub
 * simply does not take scorched hemp, which is what that pack was written against.
 *
 * <p><b>Removing every infusing recipe disables the machine</b> rather than crashing it: with no
 * recipe the tub accepts nothing and produces nothing, which is a legitimate thing for a pack to want
 * and the only sane reading of "there is no conversion".
 */
public record InfusingRecipe(Ingredient container, Ingredient hemp, Ingredient washedHemp,
                             Optional<Ingredient> scorchedHemp, ItemStack result)
        implements Recipe<SingleRecipeInput> {

    /** The mod's own conversion, the one a pack overrides. */
    private static final ResourceLocation OWN = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "infusing");

    /**
     * The conversion this world is running: which hemps play each part, and what comes out.
     *
     * <p>One for the whole tub, since the milk that would choose between two is spent long before the batch is
     * collected. With more than one loaded it is the mod's own, else the first by id, never the order the game
     * happens to hold them in; the others add their milk ({@link #takesMilk}) and nothing else.
     */
    public static InfusingRecipe of(Level world) {
        return choose(world.getRecipeManager().getAllRecipesFor(ModRecipes.INFUSING_TYPE));
    }

    /** The one of {@code loaded} that runs the tub, or null when there is none: see {@link #of}. */
    public static InfusingRecipe choose(Collection<RecipeHolder<InfusingRecipe>> loaded) {
        RecipeHolder<InfusingRecipe> chosen = null;
        for (RecipeHolder<InfusingRecipe> recipe : loaded) {
            ResourceLocation id = recipe.id();
            if (id.equals(OWN)) {
                return recipe.value();
            }
            if (chosen == null || id.compareTo(chosen.id()) < 0) {
                chosen = recipe;
            }
        }
        return chosen == null ? null : chosen.value();
    }

    /** Whether any conversion loaded takes {@code stack} as its milk. */
    public static boolean takesMilk(Level world, ItemStack stack) {
        for (RecipeHolder<InfusingRecipe> recipe : world.getRecipeManager().getAllRecipesFor(ModRecipes.INFUSING_TYPE)) {
            if (recipe.value().container.test(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level world) {
        ItemStack stack = input.item();
        return container.test(stack) || hemp.test(stack) || washedHemp.test(stack) || isScorched(stack);
    }

    /** Whether {@code stack} plays the scorched part — never, for a recipe that does not name one. */
    public boolean isScorched(ItemStack stack) {
        return scorchedHemp.isPresent() && scorchedHemp.get().test(stack);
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
        NonNullList<Ingredient> list = NonNullList.withSize(scorchedHemp.isPresent() ? 4 : 3, Ingredient.EMPTY);
        list.set(0, container);
        list.set(1, hemp);
        list.set(2, washedHemp);
        scorchedHemp.ifPresent(scorched -> list.set(3, scorched));
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ModBlocks.INFUSER);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.INFUSING;
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.INFUSING_TYPE;
    }

    /**
     * A representative stack for an ingredient, used when the machine has to hand items <em>back</em>
     * — spilling a broken tub's banked hemp. The batch counts items, not stacks, so once absorbed
     * there is nothing left recording which of an ingredient's matches went in; the first match is
     * the only answer available and is the right one for every single-item ingredient, which both of
     * the shipped ones are.
     */
    public static ItemStack representative(Ingredient ingredient) {
        ItemStack[] matches = ingredient.getItems();
        return matches.length == 0 ? ItemStack.EMPTY : matches[0];
    }

    public static class Serializer implements RecipeSerializer<InfusingRecipe> {
        private static final MapCodec<InfusingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("container").forGetter(InfusingRecipe::container),
                Ingredient.CODEC_NONEMPTY.fieldOf("hemp").forGetter(InfusingRecipe::hemp),
                Ingredient.CODEC_NONEMPTY.fieldOf("washed_hemp").forGetter(InfusingRecipe::washedHemp),
                // Optional: see the class notes. Every infusing.json written before it existed
                // still parses, and means "this tub takes no scorched hemp".
                Ingredient.CODEC_NONEMPTY.optionalFieldOf("scorched_hemp").forGetter(InfusingRecipe::scorchedHemp),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(InfusingRecipe::result)
        ).apply(instance, InfusingRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, InfusingRecipe> PACKET_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, InfusingRecipe::container,
                Ingredient.CONTENTS_STREAM_CODEC, InfusingRecipe::hemp,
                Ingredient.CONTENTS_STREAM_CODEC, InfusingRecipe::washedHemp,
                ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), InfusingRecipe::scorchedHemp,
                ItemStack.STREAM_CODEC, InfusingRecipe::result,
                InfusingRecipe::new);

        @Override
        public MapCodec<InfusingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, InfusingRecipe> streamCodec() {
            return PACKET_CODEC;
        }
    }
}
