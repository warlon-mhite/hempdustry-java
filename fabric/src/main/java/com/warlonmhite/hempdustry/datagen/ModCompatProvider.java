package com.warlonmhite.hempdustry.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.custom.TallHemp;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.recipe.RecipeJson;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Recipes for other mods' machines, each loaded only when that mod is: Create's saw, mixer, fan, wheels and
 * millstone; stalks on Farmer's Delight's cutting board, and its rope made from hemp fibre on the crafting table; bio
 * fuel from Mekanism's crusher; Supplementaries' rope and sack; seed oil in Hearth and Harvest; fibre from Ender IO's
 * SAG Mill; plants, seed oil and fibre in Botany Pots, Immersive Engineering and MoreMachine; hemp as a Silent Gear
 * material. And Create's list of recipe serializers its machines leave alone.
 *
 * <p>Every file carries both loaders' conditions, Forge's {@code conditions} and Fabric's
 * {@code fabric:load_conditions}; each loader reads its own key and passes over the other's, so one file serves both
 * jars, and without the other mod the recipe is never parsed at all (its recipe type would not exist). Where the
 * partner writes its own ingredient differently per loader, as Farmer's Delight tags its knives and Create counts its fluids, one file cannot
 * carry both: each loader gets a twin of its own, and the other loader's condition turns it off. A Forge pack that
 * runs Fabric's API beside Forge reads Fabric's key there too, so a twin for one loader asks in that key which
 * loader it is on.
 *
 * <p>The numbers follow three rules. A machine route is a trade, never better on every count than our own chain: Create's
 * mixer doubles the hand rate, exactly as its own andesite alloy does, and nothing here beats the Hemp Press.
 * A pot, a cloche or a planter gives what a field cannot be spared for -- stems, buds, now and then a seed -- and never
 * the leaves, so the trim, the kief and everything after them still need real plants; its buds are those of a harvest
 * with no plant record, Mids, since it grows no plant of ours to roll one on. And nothing here activates anything: heat does that, in the Decarboxylator.
 */
public class ModCompatProvider implements DataProvider {
    private static final String CREATE = "create";
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final String MEKANISM = "mekanism";
    private static final String SUPPLEMENTARIES = "supplementaries";
    private static final String HEARTH_AND_HARVEST = "hearthandharvest";
    private static final String ENDER_IO = "enderio";
    private static final String BOTANY_POTS = "botanypots";
    private static final String IMMERSIVE_ENGINEERING = "immersiveengineering";
    private static final String MORE_MACHINE = "mekmm";

    /** A pot's harvest: a bud at two in three, two stems, a seed at one in four. */
    private static final float POT_BUD_CHANCE = 0.667F;
    private static final float POT_SEED_CHANCE = 0.25F;
    /** Twice Botany Pots' default for a crop (1200 ticks): the plant stands three blocks tall. */
    private static final int POT_GROW_TICKS = 2400;
    /** How many blocks high a Botany Pot's own tallest plants stand (a sunflower, a pitcher plant). */
    private static final float POT_PLANT_HEIGHT = 2.0F;
    /**
     * The Garden Cloche gives every result of a recipe every time on this version, with no chance on any. So a harvest is
     * one bud and three stems in half as long again as the 1600 ticks (twice Immersive Engineering's own hemp) that would
     * give two buds in three and two stems: the same buds and stems an hour. The seed it was sown with stays in it, and
     * it gives no other.
     */
    private static final int CLOCHE_TICKS = 2400;
    private static final int CLOCHE_STEMS = 3;
    /** Industrial Hemp's three stems, with no bud to wait for. */
    private static final int CLOCHE_FIBER_TICKS = 1600;
    /** The cloche render a plant of ours is drawn by (forge's compat/ClocheStanding). */
    private static final String CLOCHE_STANDING = Hempdustry.MOD_ID + ":standing";
    /** Plant oil from a hemp seed, as Immersive Engineering pays its own (wheat seeds give 80). */
    private static final int SEED_OIL_MB = 120;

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
        for (Potted strain : potted()) {
            pot(strain);
            cloche(strain);
            planting(strain);
        }
        immersiveEngineering();
        silentGear();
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

    // ----- Botany Pots, the Garden Cloche, MoreMachine's Planting Station -----

    /**
     * A strain an off-world grower takes: a Botany Pot, the Garden Cloche, MoreMachine's Planting Station. Each
     * of them grows the seed with none of our block code -- no light record, stress, mildew, trims, or roll of a
     * gene, band or resin step -- so a pot pays less than a field. A strain whose identity is a rule only a block
     * in the world can read gets no recipe at all: White Widow (the light leak and its timer), Crimson Weed (it
     * hangs under nether wart), Echo OG (it feeds on experience in the dark), Maui Wowie (it lives under water)
     * and Ruderalis (the one plant nothing accelerates, where a pot is the fastest grower there is). A strain
     * bound to its ground is potted on that ground only.
     *
     * @param buds   its buds; {@code null} for Industrial Hemp, which flowers to schwag
     * @param stems  stems a harvest gives: two, a little under half a field's, as for the buds; three for the
     *               fibre strain, whose field gives over six
     * @param potSoil the soil category the pot asks for
     * @param clocheSoil the block the cloche holds
     */
    private record Potted(String name, ItemLike seeds, Block crop, ItemLike buds, int stems, String potSoil,
                          String clocheSoil) {
    }

    private static List<Potted> potted() {
        return List.of(
                new Potted("indica", ModItems.INDICA_SEEDS, ModBlocks.INDICA_CROP, ModItems.INDICA_BUDS, 2, "dirt",
                        "minecraft:dirt"),
                new Potted("sativa", ModItems.SATIVA_SEEDS, ModBlocks.SATIVA_CROP, ModItems.SATIVA_BUDS, 2, "dirt",
                        "minecraft:dirt"),
                // Beldía is the desert's: sand, as in the field.
                new Potted("beldia", ModItems.BELDIA_SEEDS, ModBlocks.BELDIA_CROP, ModItems.BELDIA_BUDS, 2, "sand",
                        "minecraft:sand"),
                // Fibre stems are what a pot is for; the schwag and the Dud Weed sport stay in the field.
                new Potted("industrial_hemp", ModItems.INDUSTRIAL_HEMP_SEEDS, ModBlocks.INDUSTRIAL_HEMP_CROP, null, 3,
                        "dirt", "minecraft:dirt"),
                new Potted("cherry_wine", ModItems.CHERRY_WINE_SEEDS, ModBlocks.CHERRY_WINE_CROP,
                        ModItems.CHERRY_WINE_BUDS, 2, "dirt", "minecraft:dirt"),
                new Potted("dud_weed", ModItems.DUD_WEED_SEEDS, ModBlocks.DUD_WEED_CROP, ModItems.DUD_WEED_BUDS, 2,
                        "dirt", "minecraft:dirt"),
                // Warped Kush stands on warped nylium alone, in a pot as in the Nether.
                new Potted("warped_kush", ModItems.WARPED_KUSH_SEEDS, ModBlocks.WARPED_KUSH_CROP,
                        ModItems.WARPED_KUSH_BUDS, 2, "warped_nylium", "minecraft:warped_nylium"),
                // Ender Haze on the End's ground, which Botany Pots keeps in one category.
                new Potted("ender_haze", ModItems.ENDER_HAZE_SEEDS, ModBlocks.ENDER_HAZE_CROP,
                        ModItems.ENDER_HAZE_BUDS, 2, "end", "minecraft:end_stone"));
    }

    /** Botany Pots' own crop fields, under a type of ours it takes for one of its crops (compat/botanypots/PottedCrop). */
    private void pot(Potted strain) {
        JsonObject recipe = conditioned(BOTANY_POTS, Hempdustry.MOD_ID + ":potted_crop");
        recipe.add("seed", item(strain.seeds()));
        JsonArray categories = new JsonArray();
        categories.add(strain.potSoil());
        recipe.add("categories", categories);
        recipe.addProperty("growthTicks", POT_GROW_TICKS);
        recipe.add("display", standingInAPot(strain.crop()));
        JsonArray drops = new JsonArray();
        if (strain.buds() != null) {
            drops.add(potDrop(bud(strain.buds()), POT_BUD_CHANCE));
        }
        drops.add(potDrop(result(ModItems.HEMP_STEM, strain.stems()), 1.0F));
        drops.add(potDrop(result(strain.seeds(), 1), POT_SEED_CHANCE));
        recipe.add("drops", drops);
        write(BOTANY_POTS, "crop/" + strain.name(), recipe);
    }

    private static JsonObject potDrop(JsonObject output, float chance) {
        JsonObject entry = new JsonObject();
        entry.addProperty("chance", chance);
        entry.add("output", output);
        return entry;
    }

    /**
     * The plant in a pot, block by block as it stands in the field ({@link TallHemp#standing}). Botany Pots draws a
     * crop's displays one above the other, so there is one for each block of the grown plant; each shows, at each
     * age, the block that stands at that height then, or nothing while the plant is shorter (a phase is
     * {@code floor(growth x phases)}, so eight phases follow ages 0 to 7). {@code botanypots:aging} would draw the
     * root alone -- a bare stalk, or the foot of a plant two blocks tall. The pot's own plants stand two blocks at most; a
     * taller one of ours is pressed down to that height, never wider or narrower. The pot sets each display a whole block
     * above the last whatever its scale, so a pressed block is let down onto the one below it.
     */
    private static JsonArray standingInAPot(Block crop) {
        int maxAge = ((CropBlock) crop).getMaxAge();
        int tallest = TallHemp.standing(crop, maxAge).size();
        float height = Math.min(1.0F, POT_PLANT_HEIGHT / tallest);
        JsonArray displays = new JsonArray();
        for (int block = 0; block < tallest; block++) {
            JsonArray phases = new JsonArray();
            for (int age = 0; age <= maxAge; age++) {
                List<BlockState> standing = TallHemp.standing(crop, age);
                JsonObject phase = blockState(block < standing.size() ? standing.get(block)
                        : Blocks.AIR.defaultBlockState());
                phase.addProperty("type", "botanypots:simple");
                if (height < 1.0F) {
                    phase.add("scale", vector(1.0F, height));
                    // Read after the scale, so in pressed blocks: down by what the blocks below it lost.
                    phase.add("offset", vector(0.0F, block == 0 ? 0.0F : -block * (1.0F - height) / height));
                }
                phases.add(phase);
            }
            JsonObject display = new JsonObject();
            display.addProperty("type", "botanypots:transitional");
            display.add("phases", phases);
            displays.add(display);
        }
        return displays;
    }

    private static JsonObject vector(float side, float y) {
        JsonObject vector = new JsonObject();
        vector.addProperty("x", side);
        vector.addProperty("y", y);
        vector.addProperty("z", side);
        return vector;
    }

    /** A block state as Botany Pots reads one: the block, and each property that differs from its default. */
    private static JsonObject blockState(BlockState state) {
        JsonObject json = new JsonObject();
        json.addProperty("block", id(state.getBlock()));
        JsonObject properties = new JsonObject();
        BlockState plain = state.getBlock().defaultBlockState();
        for (Property<?> property : state.getProperties()) {
            if (!state.getValue(property).equals(plain.getValue(property))) {
                properties.addProperty(property.getName(), valueName(state, property));
            }
        }
        json.add("properties", properties);
        return json;
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private void cloche(Potted strain) {
        JsonObject recipe = conditioned(IMMERSIVE_ENGINEERING, "immersiveengineering:cloche");
        recipe.add("input", item(strain.seeds()));
        JsonObject render = new JsonObject();
        render.addProperty("type", CLOCHE_STANDING);
        render.addProperty("block", id(strain.crop()));
        recipe.add("render", render);
        recipe.add("results", strain.buds() == null ? entries(result(ModItems.HEMP_STEM, strain.stems()))
                : entries(result(ModItems.HEMP_STEM, CLOCHE_STEMS), bud(strain.buds())));
        recipe.add("soil", item(strain.clocheSoil()));
        recipe.addProperty("time", strain.buds() == null ? CLOCHE_FIBER_TICKS : CLOCHE_TICKS);
        write(IMMERSIVE_ENGINEERING, "cloche/" + strain.name(), recipe);
    }

    /**
     * The Planting Station gives one output and one chance at a second, and on this version it keeps its seed. So
     * a run is a pot's harvest without the seed: its stems, and a bud at two in three. (Newer versions spend the seed
     * every run; there it gives a bud, and the seed back four times in five.) Never a leaf. The station has no
     * soil slot; the strains bound to their ground are planted as Beldía is, the station standing for the ground.
     */
    private void planting(Potted strain) {
        JsonObject recipe = conditioned(MORE_MACHINE, "mekmm:planting");
        JsonObject input = new JsonObject();
        input.add("ingredient", item(strain.seeds()));
        recipe.add("itemInput", input);
        JsonObject solution = new JsonObject();
        solution.addProperty("amount", 1);
        solution.addProperty("gas", "mekmm:nutrient_solution");
        recipe.add("gasInput", solution);
        recipe.add("mainOutput", result(ModItems.HEMP_STEM, strain.stems()));
        if (strain.buds() != null) {
            recipe.add("secondaryOutput", bud(strain.buds()));
            recipe.addProperty("secondaryChance", POT_BUD_CHANCE);
        }
        write(MORE_MACHINE, "planting/" + strain.name(), recipe);
    }

    /**
     * A bud as a harvest with no plant record gives it ({@code hempdustry:set_tier} with no record): Mids, written,
     * since a bud with no tier on it reads Dank. The band and the resin step stay unwritten, as such a harvest leaves
     * them, so these buds stack with its buds. Botany Pots, the Garden Cloche and the Planting Station all read a
     * result's {@code nbt}.
     */
    private static JsonObject bud(ItemLike buds) {
        return RecipeJson.toJson(Tiers.stamp(new ItemStack(buds), BudTier.MIDS));
    }

    // ----- Immersive Engineering -----

    private void immersiveEngineering() {
        // The Squeezer: hemp seed oil, as much as IE pays its own hemp seed. A hemp kernel is about half fat,
        // which is why it beats wheat's 80; every strain's seed is a hemp seed, so every one gives it.
        for (ModCrops.Crop crop : ModCrops.ALL) {
            JsonObject recipe = conditioned(IMMERSIVE_ENGINEERING, "immersiveengineering:squeezer");
            recipe.addProperty("energy", 6400);
            JsonObject fluid = new JsonObject();
            fluid.addProperty("amount", SEED_OIL_MB);
            fluid.addProperty("fluid", "immersiveengineering:plantoil");
            recipe.add("fluid", fluid);
            recipe.add("input", item(crop.seeds()));
            write(IMMERSIVE_ENGINEERING, "squeezer/" + BuiltInRegistries.ITEM.getKey(crop.seeds()).getPath(), recipe);
        }

        // The Crusher breaks and scutches a retted stalk as Create's crushing wheels do: 6 fibre and a half
        // chance of a seventh, short of the Hemp Press's 8. So a pack with IE and no Create has its fibre line.
        JsonObject crusher = conditioned(IMMERSIVE_ENGINEERING, "immersiveengineering:crusher");
        crusher.addProperty("energy", 1600);
        crusher.add("input", item(ModItems.RETTED_HEMP_STEM));
        crusher.add("result", result(ModItems.HEMP_FIBER, 6));
        JsonObject extra = new JsonObject();
        extra.addProperty("chance", 0.5F);
        extra.add("output", item(ModItems.HEMP_FIBER));
        crusher.add("secondaries", entries(extra));
        write(IMMERSIVE_ENGINEERING, "crusher/hemp_fiber", crusher);
    }

    // ----- Silent Gear -----

    private void silentGear() {
        // Hemp fibre as a gear material, beside Silent Gear's flax, string and sinew. Hemp cord is strong,
        // stretches little and wears well: as a cord it adds a little power and no draw speed (flax draws
        // faster and hits softer, sinew hits harder); as a binding it adds durability with less give than
        // flax. A sidegrade among them, not their better.
        JsonObject material = new JsonObject();
        material.addProperty("type", "silentgear:standard");
        material.addProperty("simple", true);
        JsonObject availability = new JsonObject();
        availability.addProperty("tier", 1);
        JsonArray categories = new JsonArray();
        categories.add("organic");
        categories.add("fiber");
        availability.add("categories", categories);
        availability.addProperty("visible", true);
        availability.add("gear_blacklist", new JsonArray());
        availability.addProperty("can_salvage", true);
        material.add("availability", availability);
        JsonObject crafting = new JsonObject();
        crafting.add("main", item(ModItems.HEMP_FIBER));
        material.add("crafting_items", crafting);
        JsonObject name = new JsonObject();
        name.addProperty("translate", "material.hempdustry.hemp");
        material.add("name", name);
        JsonObject binding = new JsonObject();
        binding.add("armor_durability", times(0.1F));
        JsonObject cord = new JsonObject();
        cord.add("ranged_damage", times(0.1F));
        JsonObject stats = new JsonObject();
        stats.add("binding", binding);
        stats.add("cord", cord);
        material.add("stats", stats);
        JsonObject flexible = new JsonObject();
        flexible.addProperty("name", "silentgear:flexible");
        flexible.addProperty("level", 2);
        JsonObject traits = new JsonObject();
        traits.add("binding", entries(flexible));
        material.add("traits", traits);
        JsonObject model = new JsonObject();
        model.add("binding/all", entries(layer("binding_generic", true)));
        model.add("binding/part", entries(layer("binding", true)));
        model.add("cord/all", entries(layer("bowstring_string", true), layer("arrow", false)));
        model.add("cord/part", entries(layer("bowstring", true)));
        model.add("main/fragment", entries(layer("cloth", true)));
        material.add("model", model);
        // The file's name matters. Silent Gear gives an item to the first material that takes it, in the order of
        // their paths, and its own string takes everything in #forge:string, hemp fibre included: "hemp" comes before
        // "string". The folder is one only Silent Gear reads, so the file needs no condition.
        Path file = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(Hempdustry.MOD_ID)
                .resolve("silentgear_materials").resolve("hemp.json");
        writes.add(DataProvider.saveStable(cache, material, file));
    }

    /** A Silent Gear stat raised by {@code share} of the gear's own. */
    private static JsonObject times(float share) {
        JsonObject modifier = new JsonObject();
        modifier.addProperty("mul1", share);
        return modifier;
    }

    /** One layer of a Silent Gear part's picture, in hemp's colour or as it is drawn. */
    private static JsonObject layer(String texture, boolean hemp) {
        JsonObject layer = new JsonObject();
        layer.addProperty("texture", "silentgear:" + texture);
        if (hemp) {
            layer.addProperty("color", "#988F77");
        }
        return layer;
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
