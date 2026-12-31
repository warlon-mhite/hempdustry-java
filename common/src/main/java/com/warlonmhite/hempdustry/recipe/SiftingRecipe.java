package com.warlonmhite.hempdustry.recipe;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock.Content;
import com.warlonmhite.hempdustry.strain.ResinStep;
import com.warlonmhite.hempdustry.strain.ResinTexture;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.internal.FileFields;
import com.warlonmhite.hempdustry.strain.internal.Resins;
import com.warlonmhite.hempdustry.util.Codecs;
import com.google.gson.JsonParseException;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import com.github.bsideup.jabel.Desugar;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * What one piece of something is worth on the Sifting Box's screen: which screen it goes on, and how far it
 * moves it.
 *
 * <pre>{@code
 * {
 *   "type": "hempdustry:sifting",
 *   "ingredient": {"tag": "hempdustry:siftable/flower"},
 *   "screen": "plant",
 *   "levels": 1.0,
 *   "resin_levels": 1.0
 * }
 * }</pre>
 *
 * <ul>
 *   <li>{@code ingredient}: what the box takes.</li>
 *   <li>{@code screen} ({@code plant} or {@code kief}, default {@code plant}): which pass it belongs to. Plant
 *       matter and powder never share a screen, and only a plant screen can be washed.</li>
 *   <li>{@code levels} (0 to {@value SiftingBoxBlock#FULL_LEVEL}): how far one piece moves the screen, the whole
 *       part for certain and the fraction as a roll. A screen is full at {@value SiftingBoxBlock#FULL_LEVEL}, so
 *       a piece at 1 fills a batch in seven and one at 0.15 in about 47. A wash multiplies it by its jacket.</li>
 *   <li>{@code resin_levels} (optional, same range): a bud that carries its plant's resin step moves this
 *       many levels times the step's sieve factor ({@code genetics}' {@code resin.sieve}, for its strain's
 *       texture) instead. A strain's bud with no step written on it carries the one its stamp leaves unwritten:
 *       very rich in {@code #hempdustry:siftable/resinous} (a 2.1 Beldía bud sieves as a very rich dry one, two
 *       levels, as it always has), average in any other tag. Anything that is no strain's bud carries no step and
 *       moves {@code levels}. Left out, a step changes nothing.</li>
 * </ul>
 *
 * <p><b>The recipe names an input, never an output.</b> What a batch becomes is the box's process: a dry plant
 * screen gives kief, a washed one bubble hash, a kief screen filtered kief, {@value SiftingBoxBlock#YIELD} at a
 * time ({@link SiftingBoxBlock#yieldOf}). A batch mixes whatever shares its screen, so an output per input would
 * leave a mixed batch with no answer, and a ready box broken drops its batch by the same rule from its loot
 * table. {@link #assemble} answers the dry yield so a reader of the recipe sees what the screen makes.
 *
 * <p><b>A piece two recipes name takes the one it would sieve fastest by</b> ({@link #levelsFor}: a bud's step
 * read where the recipe reads one, else {@code levels}), then the lowest id. That keeps what the box did before its
 * rates were data — a Beldía bud in both the resinous and the flower tags sieved by the resinous rate — and a pack's
 * recipe at a flat rate never hides what a richer bud's step is worth under the mod's own.
 *
 * <p><b>With no recipe naming it, the box takes nothing</b>: a pack that removes every sifting recipe has a box
 * that sifts nothing, as removing every infusing recipe leaves an Infuser that takes nothing. A batch already in
 * a box can still be taken out, since collecting asks no recipe.
 */
@Desugar
public record SiftingRecipe(ResourceLocation id, Ingredient ingredient, Content screen, float levels, Optional<Float> resinLevels)
        implements Recipe<Container> {

    private static final Codec<Float> LEVELS = Codec.floatRange(0.0F, SiftingBoxBlock.FULL_LEVEL);
    private static final Codec<Content> SCREEN = Codecs.fromEnum(Content::values);

    /**
     * The most levels one piece of {@code stack} moves a screen at full rate, or 0 for none: its resin step's
     * when it carries one ({@link #stepOf}) and this recipe reads it, else {@link #levels}.
     */
    public float levelsFor(ItemStack stack, HolderLookup.Provider registries) {
        if (resinLevels.isPresent()) {
            Optional<ResinStep> step = stepOf(stack, registries);
            if (step.isPresent()) {
                return resinLevels.get() * Resins.sieveFactor(Genetics.of(registries), step.get(), textureOf(stack, registries));
            }
        }
        return levels;
    }

    /**
     * The resin step a piece sieves by: the one written on it, else for a strain's bud the step its stamp leaves
     * unwritten ({@link Resins#legacy}: very rich in {@code #hempdustry:siftable/resinous}, average in any other tag,
     * so such a bud stacks with the ones harvested before resin), else none. Every bud of a strain carries a step,
     * so every one is read by the same rule at a recipe with {@code resin_levels}.
     */
    public static Optional<ResinStep> stepOf(ItemStack stack, HolderLookup.Provider registries) {
        Optional<ResinStep> written = Resins.written(stack);
        if (written.isPresent()) {
            return written;
        }
        return Strain.fromBuds(registries, stack.getItem()).isPresent()
                ? Optional.of(Resins.legacy(stack)) : Optional.empty();
    }

    /** The resin texture of the strain whose buds {@code stack} is, even for anything else. */
    private static ResinTexture textureOf(ItemStack stack, HolderLookup.Provider registries) {
        return Strain.fromBuds(registries, stack.getItem())
                .map(Holder::value)
                .map(strain -> strain.traits().resin().texture())
                .orElse(ResinTexture.EVEN);
    }

    /** The recipe the box at {@code level} sifts {@code stack} by, if any names it. */
    public static Optional<SiftingRecipe> of(Level level, ItemStack stack) {
        return pick(level.getRecipeManager().getAllRecipesFor(ModRecipes.SIFTING_TYPE), stack, DataRegistries.of(level));
    }

    /**
     * Of {@code recipes}, the one {@code stack} sifts by: the most levels it would actually move ({@link #levelsFor}),
     * then the lowest id.
     */
    public static Optional<SiftingRecipe> pick(Collection<SiftingRecipe> recipes, ItemStack stack,
                                               HolderLookup.Provider registries) {
        return recipes.stream()
                .filter(recipe -> recipe.ingredient().test(stack))
                .max(Comparator.<SiftingRecipe>comparingDouble(recipe -> recipe.levelsFor(stack, registries))
                        .thenComparing(SiftingRecipe::id, Comparator.reverseOrder()));
    }

    @Override
    public boolean matches(Container input, Level world) {
        return ingredient.test(input.getItem(0));
    }

    @Override
    public ItemStack assemble(Container input) {
        return new ItemStack(SiftingBoxBlock.yieldOf(screen, false), SiftingBoxBlock.YIELD);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem() {
        return new ItemStack(SiftingBoxBlock.yieldOf(screen, false), SiftingBoxBlock.YIELD);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.withSize(1, Ingredient.EMPTY);
        list.set(0, ingredient);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    /** Never shown in the book -- {@code Recipe} demands one, so this is the harmless answer. */
    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ModBlocks.SIFTING_BOX);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SIFTING;
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.SIFTING_TYPE;
    }

    /** Everything but the ingredient, which vanilla's own reader takes. Strict, as every key of a data file. */
    @Desugar
    private record Rates(Content screen, float levels, Optional<Float> resinLevels) {
        static final MapCodec<Rates> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                FileFields.written(SCREEN, "screen", Content.PLANT).forGetter(Rates::screen),
                LEVELS.fieldOf("levels").forGetter(Rates::levels),
                Codecs.optionalField(LEVELS, "resin_levels").forGetter(Rates::resinLevels)
        ).apply(instance, Rates::new));
    }

    /** Its serializer: the JSON above, and the same fields on the wire. */
    public static final class Serializer extends ModRecipeSerializer<SiftingRecipe> {
        @Override
        public SiftingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Rates rates = Rates.MAP_CODEC.codec().parse(JsonOps.INSTANCE, json)
                    .getOrThrow(false, error -> { throw new JsonParseException(id + ": " + error); });
            return new SiftingRecipe(id, RecipeJson.ingredient(json, "ingredient"), rates.screen(), rates.levels(),
                    rates.resinLevels());
        }

        @Override
        public SiftingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new SiftingRecipe(id, Ingredient.fromNetwork(buf), buf.readEnum(Content.class), buf.readFloat(),
                    buf.readBoolean() ? Optional.of(buf.readFloat()) : Optional.empty());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, SiftingRecipe recipe) {
            recipe.ingredient().toNetwork(buf);
            buf.writeEnum(recipe.screen());
            buf.writeFloat(recipe.levels());
            buf.writeBoolean(recipe.resinLevels().isPresent());
            recipe.resinLevels().ifPresent(buf::writeFloat);
        }
    }
}
