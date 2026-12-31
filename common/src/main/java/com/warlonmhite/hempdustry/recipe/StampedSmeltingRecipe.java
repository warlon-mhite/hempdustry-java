package com.warlonmhite.hempdustry.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import com.warlonmhite.hempdustry.component.StackRegistries;
import com.warlonmhite.hempdustry.util.Codecs;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.core.Registry;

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

    public StampedSmeltingRecipe(ResourceLocation id, String group, Ingredient ingredient,
                                 ItemStack result, float experience, int cookingTime) {
        super(id, group, ingredient, result, experience, cookingTime);
    }

    /** The one chemotype this recipe takes, or empty when it takes its items of any. */
    public Optional<Chemotype> chemotype() {
        return ChemotypeIngredient.in(this.ingredient).map(ChemotypeIngredient::chemotype);
    }

    /**
     * The result as the recipe file writes it, before {@link #assemble} stamps it: what a machine of
     * another mod gets when it copies the result rather than assembling it.
     */
    public ItemStack template() {
        return this.result.copy();
    }

    @Override
    public ItemStack assemble(Container input) {
        return Stamping.apply(super.assemble(input), Stamping.matter(input.getItem(0), StackRegistries.current()));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.STAMPED_SMELTING;
    }

    /**
     * Vanilla's smelting serializer, building this class: 200 ticks when the JSON names none. Vanilla's
     * own reads the file, since the factory {@code SimpleCookingSerializer} takes is not public here.
     *
     * <p>Vanilla reads {@code result} as an item id alone. A result that already carries a chemotype
     * (one bud's recipe) is an object, {@code {"item": …, "nbt": …}} as {@link RecipeJson} reads it:
     * vanilla is handed its item id, and the stack replaces vanilla's result.
     *
     * <p>A {@code chemotype} beside vanilla's fields narrows the ingredient to that chemotype: the file keeps its plain
     * ingredient list, which every loader reads, rather than a loader's own custom-ingredient key. On the wire the
     * narrowed ingredient travels as itself.
     */
    public static RecipeSerializer<StampedSmeltingRecipe> serializer() {
        return new ModRecipeSerializer<StampedSmeltingRecipe>() {
            @Override
            public StampedSmeltingRecipe fromJson(ResourceLocation id, JsonObject json) {
                ItemStack result = null;
                JsonObject plain = json;
                if (json.has("result") && json.get("result").isJsonObject()) {
                    result = RecipeJson.result(json, "result");
                    plain = Codecs.copy(json);
                    plain.addProperty("result", Registry.ITEM.getKey(result.getItem()).toString());
                }
                SmeltingRecipe base = RecipeSerializer.SMELTING_RECIPE.fromJson(id, plain);
                Ingredient ingredient = base.getIngredients().get(0);
                if (json.has("chemotype")) {
                    ingredient = ChemotypeIngredient.of(ingredient, ChemotypeIngredient.chemotype(json));
                }
                return new StampedSmeltingRecipe(base.getId(), base.getGroup(), ingredient,
                        result != null ? result : base.getResultItem(), base.getExperience(), base.getCookingTime());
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
        return new StampedSmeltingRecipe(base.getId(), base.getGroup(), base.getIngredients().get(0),
                base.getResultItem(), base.getExperience(), base.getCookingTime());
    }
}
