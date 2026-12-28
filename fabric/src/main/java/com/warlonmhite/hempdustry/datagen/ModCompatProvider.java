package com.warlonmhite.hempdustry.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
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
 * Recipes for other mods' machines, each loaded only when that mod is: Create's machines, and its list of recipe
 * serializers they leave alone; Farmer's Delight's cutting board and its rope from hemp fibre; and a bait for
 * Starcatcher.
 *
 * <p>On Minecraft 26.3 Create is there as Create Fly and Farmer's Delight as Refabricated, both on Fabric, and
 * Starcatcher on NeoForge. Mekanism's crusher, MoreMachine, Botany Pots, Immersive Engineering and Silent Gear have
 * no build for this Minecraft, so their recipes stay on the 1.21.1 line, where those mods are. Every file is written in this Minecraft's recipe format (ingredients as plain ids and tags),
 * the one the partner's own 26.3 jar uses.
 *
 * <p>Every file carries both loaders' conditions, {@code neoforge:conditions} and {@code fabric:load_conditions};
 * each loader reads its own key and passes over the other's, so one file serves both jars, and without the
 * other mod the recipe is never parsed at all (its recipe type would not exist). Create's are for Fabric alone:
 * Create Fly writes its recipes its own way (one {@code ingredient}, fluids apart and in droplets), which a Create
 * for NeoForge could not read.
 *
 * <p>A machine route is a trade, never better on every count than our own chain, and nothing here activates
 * anything: heat does that, in the Decarboxylator.
 */
public class ModCompatProvider implements DataProvider {
    private static final String CREATE = "create";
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

    /** A quarter of a bucket in Fabric's droplets, the measure Create Fly's recipes use. */
    private static final int QUARTER_BUCKET = 20250;

    private void create() {
        // The saw strips the stalk into its fibre, as many as by hand, and leaves the hurds. Create would take the stem for a log and
        // saw it into planks; CreateSawMixin keeps it from that.
        JsonObject saw = createRecipe("cutting", id(ModItems.HEMP_STEM), result(ModItems.HEMP_FIBER, 4),
                result(ModItems.HEMP_HURDS, 1));
        saw.addProperty("processing_time", 50);
        write(CREATE, "cutting/hemp_fiber", saw);

        // Hempcrete is hemp hurd, a lime binder and water, mixed cold. The hand recipe leaves the binder out;
        // the mixer adds it (limestone standing in for lime, which Create has none of), so the same stems go
        // twice as far -- the step Create's own andesite alloy takes from grid to mixer.
        JsonObject mix = onFabric(CREATE, "create:mixing");
        JsonArray stems = new JsonArray();
        stems.add(id(ModItems.HEMP_STEM));
        stems.add(id(ModItems.HEMP_STEM));
        stems.add("create:limestone");
        mix.add("ingredients", stems);
        JsonObject water = new JsonObject();
        water.addProperty("type", "fluid_stack");
        water.addProperty("amount", QUARTER_BUCKET);
        water.addProperty("fluid", "minecraft:water");
        JsonArray fluids = new JsonArray();
        fluids.add(water);
        mix.add("fluid_ingredients", fluids);
        mix.add("results", results(result(ModItems.HEMPCRETE, 2)));
        write(CREATE, "mixing/hempcrete", mix);

        // Create's limestone burns to lime as calcite does. On either loader: the furnace is vanilla's.
        JsonObject burn = conditioned(CREATE, "minecraft:smelting");
        burn.addProperty("category", "misc");
        burn.addProperty("ingredient", "create:limestone");
        burn.add("result", result(ModItems.QUICKLIME, 1));
        burn.addProperty("experience", 0.1F);
        burn.addProperty("cookingtime", 200);
        write(CREATE, "smelting/quicklime", burn);

        // Water retting, by the fan: what a cauldron does, one stalk for one.
        write(CREATE, "splashing/retted_hemp_stem",
                createRecipe("splashing", id(ModItems.HEMP_STEM), result(ModItems.RETTED_HEMP_STEM, 1)));
        // The wash between the Decarboxylator and the Infuser, by the fan, as the cauldron does it. The fan
        // gives the result as the file writes it, so one recipe could only give one chemotype: a CBD batch
        // would come out THC. One recipe per chemotype instead, each taking only its own and writing its own, as
        // the furnace recipes do. THC-dominant has the plain id.
        for (Chemotype chemotype : Chemotype.values()) {
            String name = chemotype == Chemotype.THC_DOMINANT ? "" : "_" + chemotype.getSerializedName();
            JsonObject wash = onFabric(CREATE, "create:splashing");
            wash.add("ingredient", ofChemotype(ModItems.DECARBOXYLATED_HEMP, chemotype));
            wash.add("results", results(stamped(result(ModItems.WASHED_DECARBOXYLATED_HEMP, 1), chemotype)));
            write(CREATE, "splashing/washed_decarboxylated_hemp" + name, wash);
        }

        // Breaking and scutching a retted stalk: six fibre as by hand, a half chance of a seventh, and the hurds;
        // the Hemp Brake's ten stay the best there is.
        JsonObject crush = createRecipe("crushing", id(ModItems.RETTED_HEMP_STEM),
                result(ModItems.HEMP_FIBER, 6), chance(result(ModItems.HEMP_FIBER, 1), 0.5F),
                result(ModItems.HEMP_HURDS, 1));
        crush.addProperty("processing_time", 100);
        write(CREATE, "crushing/hemp_fiber", crush);

        // Seed to flour, a quarter more than by hand, as Create's millstone does for wheat.
        JsonObject mill = createRecipe("milling", "#" + ModTags.Items.HEMP_SEEDS.location(),
                result(ModItems.HEMP_FLOUR, 1), chance(result(ModItems.HEMP_FLOUR, 1), 0.25F));
        mill.addProperty("processing_time", 100);
        write(CREATE, "milling/hemp_flour", mill);

        leftAloneByCreate();
    }

    /** A recipe of Create Fly's that takes one ingredient, an id or a {@code #tag}. */
    private static JsonObject createRecipe(String type, String ingredient, JsonObject... results) {
        JsonObject recipe = onFabric(CREATE, "create:" + type);
        recipe.addProperty("ingredient", ingredient);
        recipe.add("results", results(results));
        return recipe;
    }

    /**
     * {@code item}, taken only of {@code chemotype} ({@link ChemotypeIngredient}), written as Fabric API reads a
     * custom ingredient.
     */
    private static JsonObject ofChemotype(ItemLike item, Chemotype chemotype) {
        JsonObject entry = new JsonObject();
        entry.addProperty("fabric:type", ChemotypeIngredient.ID.toString());
        entry.addProperty("items", id(item));
        entry.addProperty("chemotype", chemotype.getSerializedName());
        return entry;
    }

    /** {@code result} stamped with {@code chemotype}; THC-dominant writes nothing, as {@link Chemotypes#stamp} does. */
    private static JsonObject stamped(JsonObject result, Chemotype chemotype) {
        if (chemotype != Chemotype.THC_DOMINANT) {
            JsonObject components = new JsonObject();
            components.addProperty(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(ModComponents.CHEMOTYPE).toString(),
                    chemotype.getSerializedName());
            result.add("components", components);
        }
        return result;
    }

    private static JsonObject result(ItemLike item, int count) {
        JsonObject result = new JsonObject();
        if (count > 1) {
            result.addProperty("count", count);
        }
        result.addProperty("id", id(item));
        return result;
    }

    private static JsonObject chance(JsonObject result, float chance) {
        result.addProperty("chance", chance);
        return result;
    }

    private static JsonArray results(JsonObject... results) {
        JsonArray array = new JsonArray();
        for (JsonObject result : results) {
            array.add(result);
        }
        return array;
    }

    /**
     * Create's mixer and press turn grid recipes into recipes of their own (a shapeless recipe into a
     * mix, a block of nine into a compacting) and give the result as the recipe file writes it, never
     * assembled. A stamped craft's result is made from what goes in: a CBD leaf's block, a moon rock's
     * averaged tier, a spliff's stamps; and so is an edible's or bhang's strength and chemotype, from its
     * butter or hemp. Written once, it can only be one of those, so Create is told to leave these
     * serializers alone ({@code #create:automation_ignore}). Its Mechanical Crafter reads the same tag,
     * and is let through to them ({@link com.warlonmhite.hempdustry.recipe.CrafterRecipes}), as it assembles its grid.
     * The furnace route needs none of this: its recipes are written once per chemotype.
     *
     * <p>A tag cannot wait for Create as a recipe does; with no Create it is a tag nothing reads.
     */
    private void leftAloneByCreate() {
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
        // Stripping a stalk on the cutting board: its fibre, as by hand, and the woody core that is left.
        cutting("hemp_fiber", ModItems.HEMP_STEM, 4);
        // A retted stalk on the board is scutching by hand: its 6 fibre, as from the grid, and the hurds.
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
     * A stalk on Farmer's Delight's cutting board, cut with a knife into {@code fiber} fibre and one
     * piece of hurds. The knife is the {@code c:} knife tag, as Farmer's Delight writes its own cutting recipes for this
     * Minecraft.
     */
    private void cutting(String name, ItemLike stalk, int fiber) {
        JsonObject recipe = conditioned(FARMERS_DELIGHT, "farmersdelight:cutting");
        JsonArray ingredients = new JsonArray();
        ingredients.add(id(stalk));
        recipe.add("ingredients", ingredients);
        JsonArray result = new JsonArray();
        result.add(farmersDelightResult(ModItems.HEMP_FIBER, fiber, 1.0F));
        result.add(farmersDelightResult(ModItems.HEMP_HURDS, 1, 1.0F));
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

    /** A recipe of {@code type}, loaded only with {@code modId}, on Fabric alone. */
    private static JsonObject onFabric(String modId, String type) {
        JsonObject never = new JsonObject();
        never.addProperty("type", "neoforge:never");
        JsonArray neo = new JsonArray();
        neo.add(never);
        JsonObject recipe = conditioned(modId, type);
        recipe.add("neoforge:conditions", neo);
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
