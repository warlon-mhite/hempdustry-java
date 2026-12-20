package com.warlonmhite.hempdustry.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Recipes for other mods' machines, each loaded only when that mod is: Farmer's Delight's cutting board and
 * its rope from hemp fibre; a bait for Starcatcher; and Create's list of recipe serializers its machines leave
 * alone.
 *
 * <p>On Minecraft 26.3 Farmer's Delight is there as Refabricated, on Fabric, and Starcatcher on NeoForge. Create's mixer and saw on
 * NeoForge, Mekanism's crusher, MoreMachine, Botany Pots, Immersive Engineering and Silent Gear have no build
 * for this Minecraft, so their recipes stay on the 1.21.1 line, where
 * those mods are. Every file is written in this Minecraft's recipe format (ingredients as plain ids and tags),
 * the one the partner's own 26.3 jar uses.
 *
 * <p>Every file carries both loaders' conditions, {@code neoforge:conditions} and {@code fabric:load_conditions};
 * each loader reads its own key and passes over the other's, so one file serves both jars, and without the
 * other mod the recipe is never parsed at all (its recipe type would not exist).
 *
 * <p>A machine route is a trade, never better on every count than our own chain, and nothing here activates
 * anything: heat does that, in the Decarboxylator.
 */
public class ModCompatProvider implements DataProvider {
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final String STARCATCHER = "starcatcher";
    /** The built-in pack, under {@code resourcepacks/}, that NeoForge adds only when Starcatcher is loaded. */
    private static final String STARCATCHER_PACK = "starcatcher_bait";

    private final PackOutput output;
    private final List<CompletableFuture<?>> writes = new ArrayList<>();
    private CachedOutput cache;

    public ModCompatProvider(FabricPackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        this.cache = cache;
        this.writes.clear();
        farmersDelight();
        create();
        starcatcher();
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Compat recipes";
    }

    // ----- Create -----

    /**
     * Create's mixer and press turn grid recipes into recipes of their own (a shapeless recipe into a
     * mix, a block of nine into a compacting) and give the result as the recipe file writes it, never
     * assembled. A stamped craft's result is made from what goes in: a CBD leaf's block, a moon rock's
     * averaged tier, a spliff's stamps; and so is an edible's or bhang's strength and chemotype, from its
     * butter or hemp. Written once, it can only be one of those, so Create is told to leave these
     * serializers alone ({@code #create:automation_ignore}). Its Mechanical Crafter reads the same tag,
     * so it leaves them too; a vanilla Crafter assembles them and stays right.
     * The furnace route needs none of this: its recipes are written once per chemotype.
     */
    private void create() {
        JsonArray values = new JsonArray();
        for (RecipeSerializer<?> serializer : List.of(ModRecipes.STAMPED_SHAPED, ModRecipes.STAMPED_SHAPELESS,
                ModRecipes.INFUSED_SHAPED, ModRecipes.INFUSED_SHAPELESS, ModRecipes.CONTAINER_CARRIED)) {
            values.add(BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer).toString());
        }
        JsonObject tag = new JsonObject();
        tag.add("values", values);
        writes.add(DataProvider.saveStable(cache, tag, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("create").resolve("tags").resolve("recipe_serializer").resolve("automation_ignore.json")));
    }

    // ----- Starcatcher -----

    /**
     * Toasted hemp seed on Starcatcher's hook (its item tag {@code starcatcher:baits}) bites as its worms do: the same
     * shorter wait, nothing more. The bait's effect is an entry in Starcatcher's own data map, which a file of ours
     * adds to; it is read only by Starcatcher, and only on NeoForge, where data maps are, so it sits in a pack of
     * its own that NeoForge adds beside Starcatcher alone.
     */
    private void starcatcher() {
        JsonObject lure = new JsonObject();
        lure.addProperty("type", "starcatcher:adjust_lure_time");
        lure.addProperty("chance_every_tick_multiplier", 1.3F);
        lure.addProperty("max_ticks_multiplier", 0.8F);
        lure.addProperty("min_ticks_multiplier", 0.7F);
        JsonArray modifiers = new JsonArray();
        modifiers.add(lure);
        JsonObject values = new JsonObject();
        values.add(id(ModItems.TOASTED_HEMP_SEEDS), modifiers);
        JsonObject map = new JsonObject();
        map.add("values", values);
        // Its own pack, which NeoForge adds only beside Starcatcher: a data map file whose type is not registered is
        // warned of on every start, whatever conditions it carries.
        Path pack = output.getOutputFolder().resolve("resourcepacks").resolve(STARCATCHER_PACK);
        writes.add(DataProvider.saveStable(cache, map,
                pack.resolve("data").resolve(STARCATCHER).resolve("data_maps").resolve("item").resolve("modifiers.json")));
        PackMetadataSection about = new PackMetadataSection(
                Component.literal("Hempdustry's toasted hemp seed as a Starcatcher bait"),
                new InclusiveRange<>(SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA)));
        JsonObject mcmeta = new JsonObject();
        mcmeta.add("pack", PackMetadataSection.SERVER_TYPE.codec().encodeStart(JsonOps.INSTANCE, about).getOrThrow());
        writes.add(DataProvider.saveStable(cache, mcmeta, pack.resolve("pack.mcmeta")));
    }

    // ----- Farmer's Delight -----

    private void farmersDelight() {
        // Stripping a stalk on the cutting board: its fibre, as by hand, and now and then the woody core
        // that is left, as a stick.
        cutting("hemp_fiber", ModItems.HEMP_STEM, 4);
        // A retted stalk on the board is scutching by hand: its 6 fibre, as from the grid, and the
        // shives -- the woody core the fibre is beaten free of -- now and then as a stick.
        cutting("hemp_fiber_from_retted_hemp_stem", ModItems.RETTED_HEMP_STEM, 6);

        // Rope is what hemp was grown for. Farmer's Delight twists two straw in a column into four rope; two
        // hemp fibre give the same, so its rope fence, safety net and climbing rope can be all hemp.
        JsonObject rope = conditioned(FARMERS_DELIGHT, "minecraft:crafting_shaped");
        rope.addProperty("category", "misc");
        JsonObject key = new JsonObject();
        key.addProperty("#", "#" + ModTags.Conventional.FIBER_HEMP.location());
        rope.add("key", key);
        JsonArray rows = new JsonArray();
        rows.add("#");
        rows.add("#");
        rope.add("pattern", rows);
        JsonObject result = new JsonObject();
        result.addProperty("count", 4);
        result.addProperty("id", "farmersdelight:rope");
        rope.add("result", result);
        write(FARMERS_DELIGHT, "rope", rope);
    }

    /**
     * A stalk on Farmer's Delight's cutting board, cut with a knife into {@code fiber} fibre and, at one in four,
     * a stick. The knife is the {@code c:} knife tag, as Farmer's Delight writes its own cutting recipes for this
     * Minecraft.
     */
    private void cutting(String name, ItemLike stalk, int fiber) {
        JsonObject recipe = conditioned(FARMERS_DELIGHT, "farmersdelight:cutting");
        JsonArray ingredients = new JsonArray();
        ingredients.add(id(stalk));
        recipe.add("ingredients", ingredients);
        JsonArray result = new JsonArray();
        result.add(farmersDelightResult(ModItems.HEMP_FIBER, fiber, 1.0F));
        result.add(farmersDelightResult("minecraft:stick", 1, 0.25F));
        recipe.add("result", result);
        recipe.addProperty("tool", "#c:tools/knife");
        write(FARMERS_DELIGHT, "cutting/" + name, recipe);
    }

    private static JsonObject farmersDelightResult(Object item, int count, float chance) {
        JsonObject stack = new JsonObject();
        stack.addProperty("count", count);
        stack.addProperty("id", id(item));
        JsonObject entry = new JsonObject();
        entry.add("item", stack);
        if (chance < 1.0F) {
            entry.addProperty("chance", chance);
        }
        return entry;
    }

    // ----- the JSON -----

    /** A recipe of {@code type}, loaded only with {@code modId}, on either loader. */
    private static JsonObject conditioned(String modId, String type) {
        JsonObject recipe = new JsonObject();
        recipe.add("neoforge:conditions", neoForgeWaitsFor(modId));
        recipe.add("fabric:load_conditions", fabricWaitsFor(modId));
        recipe.addProperty("type", type);
        return recipe;
    }

    private static JsonArray neoForgeWaitsFor(String modId) {
        JsonArray neo = new JsonArray();
        JsonObject neoLoaded = new JsonObject();
        neoLoaded.addProperty("type", "neoforge:mod_loaded");
        neoLoaded.addProperty("modid", modId);
        neo.add(neoLoaded);
        return neo;
    }

    private static JsonArray fabricWaitsFor(String modId) {
        JsonArray fabric = new JsonArray();
        JsonObject fabricLoaded = new JsonObject();
        fabricLoaded.addProperty("condition", "fabric:all_mods_loaded");
        JsonArray values = new JsonArray();
        values.add(modId);
        fabricLoaded.add("values", values);
        fabric.add(fabricLoaded);
        return fabric;
    }

    private static String id(Object item) {
        if (item instanceof String id) {
            return id;
        }
        return BuiltInRegistries.ITEM.getKey(((ItemLike) item).asItem()).toString();
    }

    /** Writes {@code recipe} as {@code hempdustry:compat/<mod>/<path>}. */
    private void write(String modId, String path, JsonElement recipe) {
        Path file = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(Hempdustry.MOD_ID)
                .resolve("recipe").resolve("compat").resolve(modId).resolve(path + ".json");
        writes.add(DataProvider.saveStable(cache, recipe, file));
    }
}
