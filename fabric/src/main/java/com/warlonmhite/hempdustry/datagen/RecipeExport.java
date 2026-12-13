package com.warlonmhite.hempdustry.datagen;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.crafting.CookingBookCategory;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.recipe.RecipeJson;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.RequirementsStrategy;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;

/**
 * Recipes the vanilla builders cannot write, written as JSON for 1.20.1: a recipe serializer there
 * reads a file but cannot write one, so each shape the mod needs is spelled out here, in the very
 * fields its serializer reads ({@code RecipeJson}).
 */
final class RecipeExport {

    private RecipeExport() {
    }

    /** A shaped grid: each row a string of key characters, a space for an empty slot. */
    record Pattern(Map<Character, Ingredient> key, List<String> rows) {
        static Pattern of(Map<Character, Ingredient> key, String... rows) {
            return new Pattern(new LinkedHashMap<>(key), List.of(rows));
        }

        int width() {
            return rows.get(0).length();
        }

        int height() {
            return rows.size();
        }

        /** The grid's ingredients row by row, as vanilla's {@code ShapedRecipe} holds them. */
        NonNullList<Ingredient> ingredients() {
            NonNullList<Ingredient> out = NonNullList.withSize(width() * height(), Ingredient.EMPTY);
            for (int y = 0; y < height(); y++) {
                for (int x = 0; x < width(); x++) {
                    char c = rows.get(y).charAt(x);
                    out.set(y * width() + x, c == ' ' ? Ingredient.EMPTY : key.get(c));
                }
            }
            return out;
        }

        void write(JsonObject json) {
            JsonArray pattern = new JsonArray();
            rows.forEach(pattern::add);
            json.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            key.forEach((c, ingredient) -> keys.add(String.valueOf(c), ingredient.toJson()));
            json.add("key", keys);
        }
    }

    /**
     * The unlock advancement every crafting recipe of the mod carries, as vanilla's builders make it:
     * the recipe is given on {@code criterion}, or on already knowing it.
     */
    static Advancement.Builder unlock(ResourceLocation recipeId, String criterionName, CriterionTriggerInstance criterion) {
        return Advancement.Builder.advancement()
                .parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT)
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(criterionName, criterion)
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(RequirementsStrategy.OR);
    }

    /**
     * The unlock advancement vanilla's own recipe builders write: the item criteria first, then the
     * recipe's own, and no telemetry event. A recipe that moves from a vanilla builder to a type of
     * ours keeps the advancement file it had.
     */
    static Advancement.Builder vanillaUnlock(ResourceLocation recipeId, Map<String, CriterionTriggerInstance> criteria) {
        Advancement.Builder builder = Advancement.Builder.recipeAdvancement().parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT);
        criteria.forEach(builder::addCriterion);
        return builder.addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(RequirementsStrategy.OR);
    }

    static void shaped(Consumer<FinishedRecipe> exporter, RecipeSerializer<?> type, ResourceLocation id,
                       String group, Pattern pattern, ItemStack result,
                       Advancement.Builder advancement, String folder, Consumer<JsonObject> extra) {
        exporter.accept(new Finished(id, type, json -> {
            crafting(json, group);
            pattern.write(json);
            json.add("result", RecipeJson.toJson(result));
            extra.accept(json);
        }, advancement, id.withPrefix("recipes/" + folder + "/")));
    }

    static void shapeless(Consumer<FinishedRecipe> exporter, RecipeSerializer<?> type, ResourceLocation id,
                          String group, List<Ingredient> ingredients, ItemStack result,
                          Advancement.Builder advancement, String folder, Consumer<JsonObject> extra) {
        exporter.accept(new Finished(id, type, json -> {
            crafting(json, group);
            JsonArray array = new JsonArray();
            ingredients.forEach(ingredient -> array.add(ingredient.toJson()));
            json.add("ingredients", array);
            json.add("result", RecipeJson.toJson(result));
            extra.accept(json);
        }, advancement, id.withPrefix("recipes/" + folder + "/")));
    }

    /**
     * A furnace recipe under a serializer of ours: vanilla's cooking fields, its result a bare item id
     * as vanilla 1.20.1 reads it. {@code SimpleCookingRecipeBuilder} writes only vanilla's four types.
     */
    static void cooking(Consumer<FinishedRecipe> exporter, RecipeSerializer<?> type, ResourceLocation id,
                        Ingredient ingredient, ItemLike result, float experience, int cookingTime,
                        Advancement.Builder advancement, String folder) {
        cooking(exporter, type, id, ingredient, Optional.empty(), new ItemStack(result), experience, cookingTime, advancement, folder);
    }

    /**
     * The same with a result stack: a bare item id when the stack is one plain item, otherwise
     * {@code {"item": …, "nbt": …}}, which only a serializer of ours reads ({@code StampedSmeltingRecipe}).
     */
    static void cooking(Consumer<FinishedRecipe> exporter, RecipeSerializer<?> type, ResourceLocation id,
                        Ingredient ingredient, ItemStack result, float experience, int cookingTime,
                        Advancement.Builder advancement, String folder) {
        cooking(exporter, type, id, ingredient, Optional.empty(), result, experience, cookingTime, advancement, folder);
    }

    /**
     * The same, taking its items only of {@code chemotype} when there is one: a field {@code chemotype}, which only a
     * serializer of ours reads.
     */
    static void cooking(Consumer<FinishedRecipe> exporter, RecipeSerializer<?> type, ResourceLocation id,
                        Ingredient ingredient, Optional<Chemotype> chemotype, ItemStack result, float experience,
                        int cookingTime, Advancement.Builder advancement, String folder) {
        exporter.accept(new Finished(id, type, json -> {
            json.addProperty("category", CookingBookCategory.MISC.getSerializedName());
            json.add("ingredient", ingredient.toJson());
            chemotype.ifPresent(only -> json.addProperty("chemotype", only.getSerializedName()));
            if (result.hasTag() || result.getCount() != 1) {
                json.add("result", RecipeJson.toJson(result));
            } else {
                json.addProperty("result", BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
            }
            json.addProperty("experience", experience);
            json.addProperty("cookingtime", cookingTime);
        }, advancement, id.withPrefix("recipes/" + folder + "/")));
    }

    /** A machine recipe: not in the recipe book, so no advancement could reveal it. */
    static void machine(Consumer<FinishedRecipe> exporter, RecipeSerializer<?> type, ResourceLocation id,
                        Consumer<JsonObject> body) {
        exporter.accept(new Finished(id, type, body, null, null));
    }

    /**
     * The same recipes, loaded only beside the mod {@code mod}: the condition of each loader, under the key only
     * that loader reads, on the recipe and on the advancement that unlocks it.
     */
    static Consumer<FinishedRecipe> onlyWith(String mod, Consumer<FinishedRecipe> exporter) {
        return recipe -> exporter.accept(new Conditional(recipe, mod));
    }

    private record Conditional(FinishedRecipe recipe, String mod) implements FinishedRecipe {
        private void conditions(JsonObject json) {
            JsonObject forge = new JsonObject();
            forge.addProperty("type", "forge:mod_loaded");
            forge.addProperty("modid", mod);
            JsonArray onForge = new JsonArray();
            onForge.add(forge);
            json.add("conditions", onForge);
            JsonArray mods = new JsonArray();
            mods.add(mod);
            JsonObject fabric = new JsonObject();
            fabric.addProperty("condition", "fabric:all_mods_loaded");
            fabric.add("values", mods);
            JsonArray onFabric = new JsonArray();
            onFabric.add(fabric);
            json.add("fabric:load_conditions", onFabric);
        }

        @Override
        public void serializeRecipeData(JsonObject json) {
            conditions(json);
            recipe.serializeRecipeData(json);
        }

        @Override
        public ResourceLocation getId() {
            return recipe.getId();
        }

        @Override
        public RecipeSerializer<?> getType() {
            return recipe.getType();
        }

        @Override
        public @Nullable JsonObject serializeAdvancement() {
            JsonObject advancement = recipe.serializeAdvancement();
            if (advancement == null) {
                return null;
            }
            JsonObject json = new JsonObject();
            conditions(json);
            advancement.entrySet().forEach(entry -> json.add(entry.getKey(), entry.getValue()));
            return json;
        }

        @Override
        public @Nullable ResourceLocation getAdvancementId() {
            return recipe.getAdvancementId();
        }
    }

    static JsonObject ingredient(Ingredient ingredient) {
        return ingredient.toJson().getAsJsonObject();
    }

    private static void crafting(JsonObject json, String group) {
        if (!group.isEmpty()) {
            json.addProperty("group", group);
        }
        json.addProperty("category", CraftingBookCategory.MISC.getSerializedName());
    }

    private record Finished(ResourceLocation id, RecipeSerializer<?> type, Consumer<JsonObject> body,
                            @Nullable Advancement.Builder advancement,
                            @Nullable ResourceLocation advancementId) implements FinishedRecipe {
        @Override
        public void serializeRecipeData(JsonObject json) {
            body.accept(json);
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public RecipeSerializer<?> getType() {
            return type;
        }

        @Override
        public @Nullable JsonObject serializeAdvancement() {
            return advancement == null ? null : advancement.serializeToJson();
        }

        @Override
        public @Nullable ResourceLocation getAdvancementId() {
            return advancementId;
        }
    }

    /** The ingredients of a shapeless recipe, in order. */
    static List<Ingredient> list(Ingredient... ingredients) {
        return new ArrayList<>(List.of(ingredients));
    }

    static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
