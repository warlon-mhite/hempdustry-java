package com.warlonmhite.hempdustry.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.recipe.RecipeJson;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Recipes for other mods' machines, each loaded only when that mod is: Create's saw, mixer, fan, wheels and
 * millstone; stalks on Farmer's Delight's cutting board, and its rope made from hemp fibre on the crafting table; bio
 * fuel from Mekanism's crusher; Supplementaries' rope and sack; seed oil in Hearth and Harvest; fibre from Ender IO's
 * SAG Mill. And Create's list of recipe serializers its machines leave alone.
 *
 * <p>Every file carries both loaders' conditions, Forge's {@code conditions} and Fabric's
 * {@code fabric:load_conditions}; each loader reads its own key and passes over the other's, so one file serves both
 * jars, and without the other mod the recipe is never parsed at all (its recipe type would not exist). Where the
 * partner writes its own ingredient differently per loader, as Farmer's Delight tags its knives and Create counts its fluids, one file cannot
 * carry both: each loader gets a twin of its own, and the other loader's condition turns it off. A Forge pack that
 * runs Fabric's API beside Forge reads Fabric's key there too, so a twin for one loader asks in that key which
 * loader it is on.
 *
 * <p>The numbers follow two rules. A machine route is a trade, never better on every count than our own chain: Create's
 * mixer doubles the hand rate, exactly as its own andesite alloy does, and nothing here beats the Hemp Press. And nothing here activates anything: heat does that, in the Decarboxylator.
 */
public class ModCompatProvider implements DataProvider {
    private static final String CREATE = "create";
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final String MEKANISM = "mekanism";
    private static final String SUPPLEMENTARIES = "supplementaries";
    private static final String HEARTH_AND_HARVEST = "hearthandharvest";
    private static final String ENDER_IO = "enderio";

    /**
     * Cooking oil from hemp seeds in Hearth and Harvest's stomping basin, a bucket for {@link #SEED_COOKING_OIL_SEEDS}.
     * Its generic seed recipe pays 125 mB for eight seeds of anything, which hemp already gets through
     * {@code forge:seeds}; hemp seed is about a third oil by weight, a real oil seed, so it pays four times that, still
     * half of what its peanuts give (500 mB for four).
     */
    public static final int SEED_COOKING_OIL_MB = 1000;
    /**
     * How many hemp seeds the basin takes for {@link #SEED_COOKING_OIL_MB}: more than the generic recipe's eight. The
     * basin tries the recipes that take the most items first and accepts extra items, so a smaller hemp recipe never
     * ran once eight seeds were in; and between two of the same size the order is the recipe manager's, a hash order
     * that moves with every recipe a pack adds, so an eight-seed recipe would win in one pack and lose in the next.
     * Sixteen wins wherever there are sixteen, and a stack goes in four stomps.
     */
    public static final int SEED_COOKING_OIL_SEEDS = 16;

    private final PackOutput output;
    private final List<CompletableFuture<?>> writes = new ArrayList<>();
    private CachedOutput cache;

    public ModCompatProvider(FabricDataOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        this.cache = cache;
        this.writes.clear();
        create();
        farmersDelight();
        mekanism();
        supplementaries();
        hearthAndHarvest();
        enderIo();
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Compat recipes";
    }

    // ----- Create -----

    private void create() {
        // Create's runtime generator reads hemp_stem beside hemp_planks as a log and its planks, and saws one
        // stem into six planks; ours take twelve stems a plank. This one strips the stalk into its fibre, as many as
        // by hand, and Create's is dropped while the recipes load (compat/ReplacedRecipes): its pack is above ours, so
        // a file of ours at its id would lose to it.
        write(CREATE, "cutting/hemp_fiber", timed(50, recipe("create:cutting",
                entries(item(ModItems.HEMP_STEM)),
                entries(result(ModItems.HEMP_FIBER, 4)))));

        // Hempcrete is hemp hurd, a lime binder and water, mixed cold. The hand recipe leaves the binder out;
        // the mixer adds it (limestone standing in for lime, which Create has none of), so the same stems go
        // twice as far -- the step Create's own andesite alloy takes from grid to mixer. A quarter bucket of water, which
        // Create counts in millibuckets on Forge and in droplets on Fabric: a file per loader.
        for (boolean fabric : new boolean[]{false, true}) {
            JsonObject water = new JsonObject();
            water.addProperty("amount", (fabric ? 81000 : 1000) / 4);
            water.addProperty("fluid", "minecraft:water");
            JsonObject mix = conditionedFor(fabric, CREATE, "create:mixing");
            mix.add("ingredients", entries(item(ModItems.HEMP_STEM), item(ModItems.HEMP_STEM), item("create:limestone"), water));
            mix.add("results", entries(result(ModItems.HEMPCRETE, 2)));
            write(CREATE, (fabric ? "fabric/" : "") + "mixing/hempcrete", mix);
        }

        // Water retting, by the fan: what a cauldron does, one stalk for one.
        write(CREATE, "splashing/retted_hemp_stem", recipe("create:splashing",
                entries(item(ModItems.HEMP_STEM)), entries(result(ModItems.RETTED_HEMP_STEM, 1))));
        // The wash between the Decarboxylator and the Infuser, by the fan, as the cauldron does it. The fan
        // gives the result as the file writes it, so one recipe could only give one chemotype: a CBD batch
        // would come out THC. One recipe per chemotype instead, each taking only its own and writing its own, as
        // the furnace recipes do.
        for (Chemotype chemotype : Chemotype.values()) {
            String name = chemotype == Chemotype.THC_DOMINANT ? "" : "_" + chemotype.getSerializedName();
            write(CREATE, "splashing/washed_decarboxylated_hemp" + name, recipe("create:splashing",
                    entries(ofChemotype(ModItems.DECARBOXYLATED_HEMP, chemotype)),
                    entries(RecipeJson.toJson(Chemotypes.stamp(new ItemStack(ModItems.WASHED_DECARBOXYLATED_HEMP), chemotype)))));
        }

        // Breaking and scutching a retted stalk: six fibre as by hand, and a half chance of a seventh; the
        // Hemp Press's eight stay the best there is.
        write(CREATE, "crushing/hemp_fiber", timed(100, recipe("create:crushing", entries(item(ModItems.RETTED_HEMP_STEM)),
                entries(result(ModItems.HEMP_FIBER, 6), chance(result(ModItems.HEMP_FIBER, 1), 0.5F)))));

        // Seed to flour, a quarter more than by hand, as Create's millstone does for wheat.
        write(CREATE, "milling/hemp_flour", timed(100, recipe("create:milling",
                entries(tag(ModTags.Items.HEMP_SEEDS.location().toString())),
                entries(result(ModItems.HEMP_FLOUR, 1), chance(result(ModItems.HEMP_FLOUR, 1), 0.25F)))));

        leftAloneByCreate();
    }

    /** A recipe of Create's processing shape, for both loaders. */
    private static JsonObject recipe(String type, JsonArray ingredients, JsonArray results) {
        JsonObject recipe = conditioned(CREATE, type);
        recipe.add("ingredients", ingredients);
        recipe.add("results", results);
        return recipe;
    }

    private static JsonObject timed(int ticks, JsonObject recipe) {
        recipe.addProperty("processingTime", ticks);
        return recipe;
    }

    /**
     * {@code item}, taken only of {@code chemotype} ({@link ChemotypeIngredient}),
     * written with both loaders' keys: Forge dispatches a custom ingredient on {@code type}, Fabric API on
     * {@code fabric:type}, and each passes over the other's. Fabric's API on Forge reads its own key and looks the name
     * up among Forge's ingredients, where it is the same one.
     */
    private static JsonObject ofChemotype(ItemLike item, Chemotype chemotype) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", ChemotypeIngredient.ID.toString());
        entry.addProperty("fabric:type", ChemotypeIngredient.ID.toString());
        new ChemotypeIngredient(List.of(item.asItem()), chemotype).write(entry);
        return entry;
    }

    /**
     * Create's mixer and press turn grid recipes into recipes of their own (a shapeless recipe into a
     * mix, a block of nine into a compacting) and give the result as the recipe file writes it, never
     * assembled. A stamped craft's result is made from what goes in: a CBD leaf's block, a moon rock's
     * averaged tier, a spliff's stamps; and so is an edible's or bhang's strength and chemotype, from its
     * butter or hemp. Written once, it can only be one of those, so Create is told to leave these
     * serializers alone ({@code #create:automation_ignore}). Its Mechanical Crafter reads the same tag,
     * so it leaves them too.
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
        write(FARMERS_DELIGHT, "rope", shaped(FARMERS_DELIGHT, new String[]{"#", "#"}, fiber(),
                "farmersdelight:rope", 4));
    }

    /** Hemp fibre, ours or Immersive Engineering's, as the mod's own cloth recipes take it; our data fills it on Fabric. */
    private static JsonObject fiber() {
        return tag("forge:fiber_hemp");
    }

    /** A crafting-table recipe for another mod's item: every {@code #} in {@code pattern} is {@code ingredient}. */
    private static JsonObject shaped(String modId, String[] pattern, JsonObject ingredient, String result, int count) {
        JsonObject recipe = conditioned(modId, "minecraft:crafting_shaped");
        recipe.addProperty("category", "misc");
        JsonObject key = new JsonObject();
        key.add("#", ingredient);
        recipe.add("key", key);
        JsonArray rows = new JsonArray();
        for (String row : pattern) {
            rows.add(row);
        }
        recipe.add("pattern", rows);
        recipe.add("result", result(result, count));
        return recipe;
    }

    /**
     * A stalk on Farmer's Delight's cutting board, cut with a knife into {@code fiber} fibre and, at one in four,
     * a stick. One file per loader, because the two Farmer's Delights tag their knives differently. Each asks for the
     * tag alone: only the newest versions read a list there, and 1.2, still in many packs, refuses the recipe over
     * one; every knife is in the tag. The Forge file keeps the recipe's id; the Fabric twin sits under
     * {@code fabric/}.
     */
    private void cutting(String name, ItemLike stalk, int fiber) {
        for (boolean fabric : new boolean[]{false, true}) {
            JsonObject recipe = conditionedFor(fabric, FARMERS_DELIGHT, "farmersdelight:cutting");
            recipe.add("ingredients", entries(item(stalk)));
            recipe.add("result", entries(result(ModItems.HEMP_FIBER, fiber), chance(result("minecraft:stick", 1), 0.25F)));
            recipe.add("tool", tag(fabric ? "c:tools/knives" : "forge:tools/knives"));
            write(FARMERS_DELIGHT, (fabric ? "fabric/" : "") + "cutting/" + name, recipe);
        }
    }

    // ----- Mekanism -----

    private void mekanism() {
        // Plant matter into bio fuel, at Mekanism's own rates on this version: 5 for a crop, 4 for a stalk (its sugar
        // cane), 2 for a seed. It names every seed one by one here, so ours have a recipe too. Bio fuel is all it ever
        // makes: no crusher of another mod makes kief.
        write(MEKANISM, "crushing/bio_fuel_from_hemp", mekanismCrushing(tag("forge:crops/hemp"), 5));
        write(MEKANISM, "crushing/bio_fuel_from_hemp_stem", mekanismCrushing(item(ModItems.HEMP_STEM), 4));
        write(MEKANISM, "crushing/bio_fuel_from_hemp_seeds",
                mekanismCrushing(tag(ModTags.Items.HEMP_SEEDS.location().toString()), 2));
    }

    private static JsonObject mekanismCrushing(JsonObject ingredient, int fuel) {
        JsonObject input = new JsonObject();
        input.add("ingredient", ingredient);
        JsonObject recipe = conditioned(MEKANISM, "mekanism:crushing");
        recipe.add("input", input);
        recipe.add("output", result("mekanism:bio_fuel", fuel));
        return recipe;
    }

    // ----- Supplementaries -----

    private void supplementaries() {
        // Supplementaries twists three flax in a column into three rope, the rope its pulleys, rope arrows
        // and climbing take; hemp fibre makes it at the same rate. Its own feature flags are not asked: their
        // condition type exists only with Supplementaries loaded, and the loaders parse every condition of a
        // file before testing any, so naming one would fail the file in every pack without it.
        write(SUPPLEMENTARIES, "rope", shaped(SUPPLEMENTARIES, new String[]{"#", "#", "#"}, fiber(),
                "supplementaries:rope", 3));
        // Its sack, from seven fibre and a string tie, as from flax. Hemp sacking is the old thing: jute's
        // burlap took its place only in the nineteenth century.
        JsonObject sack = shaped(SUPPLEMENTARIES, new String[]{"#S#", "# #", "###"}, fiber(),
                "supplementaries:sack", 1);
        // Vanilla's string by name, since no Fabric mod need fill forge:string, and any string where it is filled.
        sack.getAsJsonObject("key").add("S", entries(item("minecraft:string"), tag("forge:string")));
        write(SUPPLEMENTARIES, "sack", sack);
    }

    // ----- Hearth and Harvest -----

    /** Hemp seed pressed for Hearth and Harvest's cooking oil, at an oil seed's rate. */
    private void hearthAndHarvest() {
        JsonObject recipe = conditioned(HEARTH_AND_HARVEST, "hearthandharvest:stomping");
        JsonArray seeds = new JsonArray();
        for (int i = 0; i < SEED_COOKING_OIL_SEEDS; i++) {
            seeds.add(tag(ModTags.Items.HEMP_SEEDS.location().toString()));
        }
        recipe.add("ingredients", seeds);
        JsonObject oil = new JsonObject();
        oil.addProperty("amount", SEED_COOKING_OIL_MB);
        oil.addProperty("id", "hearthandharvest:cooking_oil");
        recipe.add("result_fluid", oil);
        write(HEARTH_AND_HARVEST, "stomping/cooking_oil_from_hemp_seeds", recipe);
    }

    // ----- Ender IO -----

    /**
     * A retted stalk broken and scutched into fibre in Ender IO's SAG Mill, the early grinder of a tech pack: six fibre
     * and a half, short of the Hemp Press's eight. A grinding ball's bonus touches only the half, as the mill does for
     * wool, so it never catches the press up.
     */
    private void enderIo() {
        JsonObject sag = conditioned(ENDER_IO, "enderio:sag_milling");
        sag.addProperty("bonus", "chance_only");
        sag.addProperty("energy", 2400);
        sag.add("input", item(ModItems.RETTED_HEMP_STEM));
        sag.add("outputs", entries(sagOutput(6, 1.0F), sagOutput(1, 0.5F)));
        write(ENDER_IO, "sag_milling/hemp_fiber", sag);
    }

    private static JsonObject sagOutput(int fiber, float chance) {
        JsonObject output = new JsonObject();
        output.addProperty("chance", chance);
        output.add("item", result(ModItems.HEMP_FIBER, fiber));
        output.addProperty("optional", false);
        return output;
    }

    // ----- the JSON -----

    /** A recipe of {@code type}, loaded only with {@code modId}, on either loader. */
    private static JsonObject conditioned(String modId, String type) {
        JsonObject recipe = new JsonObject();
        recipe.add("conditions", entries(forgeLoaded(modId)));
        recipe.add("fabric:load_conditions", entries(fabricLoaded(modId)));
        recipe.addProperty("type", type);
        return recipe;
    }

    /**
     * A recipe of {@code type} for one loader only, Fabric's or Forge's, loaded there only with {@code modId}. Forge
     * turns Fabric's file off outright; Fabric's key asks for a mod {@code forge} (or none), which is right on Fabric
     * and on a Forge that runs Fabric's API and reads that key instead of its own.
     */
    private static JsonObject conditionedFor(boolean fabric, String modId, String type) {
        JsonObject recipe = new JsonObject();
        if (fabric) {
            JsonObject off = new JsonObject();
            off.addProperty("type", "forge:false");
            JsonObject notForge = new JsonObject();
            notForge.addProperty("condition", "fabric:not");
            notForge.add("value", fabricLoaded("forge"));
            recipe.add("conditions", entries(off));
            recipe.add("fabric:load_conditions", entries(fabricLoaded(modId), notForge));
        } else {
            recipe.add("conditions", entries(forgeLoaded(modId)));
            recipe.add("fabric:load_conditions", entries(fabricLoaded(modId), fabricLoaded("forge")));
        }
        recipe.addProperty("type", type);
        return recipe;
    }

    private static JsonObject forgeLoaded(String modId) {
        JsonObject loaded = new JsonObject();
        loaded.addProperty("type", "forge:mod_loaded");
        loaded.addProperty("modid", modId);
        return loaded;
    }

    private static JsonObject fabricLoaded(String modId) {
        JsonObject loaded = new JsonObject();
        loaded.addProperty("condition", "fabric:all_mods_loaded");
        JsonArray values = new JsonArray();
        values.add(modId);
        loaded.add("values", values);
        return loaded;
    }

    private static JsonArray entries(JsonObject... entries) {
        JsonArray array = new JsonArray();
        for (JsonObject entry : entries) {
            array.add(entry);
        }
        return array;
    }

    private static JsonObject item(Object item) {
        JsonObject entry = new JsonObject();
        entry.addProperty("item", id(item));
        return entry;
    }

    private static JsonObject tag(String tag) {
        JsonObject entry = new JsonObject();
        entry.addProperty("tag", tag);
        return entry;
    }

    /** An item stack as this version's recipes write one: the item, and its count when it is more than one. */
    private static JsonObject result(Object item, int count) {
        JsonObject entry = new JsonObject();
        if (count != 1) {
            entry.addProperty("count", count);
        }
        entry.addProperty("item", id(item));
        return entry;
    }

    private static JsonObject chance(JsonObject result, float chance) {
        result.addProperty("chance", chance);
        return result;
    }

    private static String id(Object item) {
        if (item instanceof String id) {
            return id;
        }
        if (item instanceof Block block) {
            return BuiltInRegistries.BLOCK.getKey(block).toString();
        }
        return BuiltInRegistries.ITEM.getKey(((ItemLike) item).asItem()).toString();
    }

    /** Writes {@code recipe} as {@code hempdustry:compat/<mod>/<path>}. */
    private void write(String modId, String path, JsonElement recipe) {
        Path file = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(Hempdustry.MOD_ID).resolve("recipes")
                .resolve("compat").resolve(modId).resolve(path + ".json");
        writes.add(DataProvider.saveStable(cache, recipe, file));
    }
}
