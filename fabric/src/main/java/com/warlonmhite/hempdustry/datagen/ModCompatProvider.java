package com.warlonmhite.hempdustry.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.custom.TallHemp;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.SharedConstants;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Recipes for other mods' machines, each loaded only when that mod is: Create, Mekanism and MoreMachine,
 * Farmer's Delight, Botany Pots and Immersive Engineering; hemp as a Silent Gear material; other mods'
 * rope and sacks made from hemp fibre on the crafting table; a first seed from FTB Stuff's crook and FTB
 * Unearthed's brush; seed oil in Hearth and Harvest, fibre in Ender IO's and Actually Additions' grinders, a bait
 * for Starcatcher; and Create's list of recipe serializers its machines leave alone.
 *
 * <p>Every file carries both loaders' conditions, {@code neoforge:conditions} and {@code fabric:load_conditions};
 * each loader reads its own key and passes over the other's, so one file serves both jars, and without the
 * other mod the recipe is never parsed at all (its recipe type would not exist). Where the partner writes its
 * own ingredient differently per loader, as Farmer's Delight writes the knife, one file cannot carry both: each
 * loader gets a twin of its own, and the other loader's condition turns it off.
 *
 * <p>The numbers follow three rules. A machine route is a trade, never better on every count than our own
 * chain: Create's mixer doubles the hand rate, exactly as its own andesite alloy does, and nothing here beats
 * the Hemp Press. A pot or a cloche gives what a field cannot be spared for -- stems, buds, now and then a
 * seed -- and never the leaves, so the trim, the kief and everything after them still need real plants. Its
 * buds are the buds of a harvest with no plant record, Mids, since a pot grows no plant of ours to roll one
 * on, and so never better than an untended field. And nothing here activates anything: heat does that, in
 * the Decarboxylator.
 */
public class ModCompatProvider implements DataProvider {
    private static final String CREATE = "create";
    private static final String MEKANISM = "mekanism";
    private static final String FARMERS_DELIGHT = "farmersdelight";
    private static final String BOTANY_POTS = "botanypots";
    private static final String IMMERSIVE_ENGINEERING = "immersiveengineering";
    private static final String MORE_MACHINE = "mekmm";
    private static final String SILENT_GEAR = "silentgear";
    private static final String SUPPLEMENTARIES = "supplementaries";
    private static final String FTB_STUFF = "ftbstuff";
    private static final String FTB_UNEARTHED = "ftbunearthed";
    private static final String HEARTH_AND_HARVEST = "hearthandharvest";
    private static final String ENDER_IO = "enderio";
    private static final String ACTUALLY_ADDITIONS = "actuallyadditions";
    private static final String STARCATCHER = "starcatcher";
    /** The built-in pack, under {@code resourcepacks/}, that NeoForge adds only when Starcatcher is loaded. */
    private static final String STARCATCHER_PACK = "starcatcher_bait";

    /** A pot's and a cloche's harvest: a bud at two in three, two stems, a seed at one in four. */
    private static final float POT_BUD_CHANCE = 0.667F;
    private static final float POT_SEED_CHANCE = 0.25F;
    /** Twice Botany Pots' default for a crop (1200 ticks): the plant stands three blocks tall. */
    private static final int POT_GROW_TICKS = 2400;
    /** Twice Immersive Engineering's own hemp (800 ticks), for the same reason. */
    private static final int CLOCHE_TICKS = 1600;
    /** How wide and how high a Botany Pot draws a block of its plant (its default scale). */
    private static final float POT_BLOCK = 0.625F;
    /** How high a Botany Pot's own plants of two blocks stand: two of its blocks. */
    private static final float POT_PLANT_HEIGHT = 2 * POT_BLOCK;
    /** The cloche render a plant three blocks or taller is drawn by (neoforge's compat/ClocheStanding). */
    private static final String CLOCHE_STANDING = Hempdustry.MOD_ID + ":standing";
    /**
     * A seed of each strain the tall grass hides, per short grass broken with FTB Stuff's crook: a little more than
     * the grass's own 1 in 100 for all of them, since the crook is a tool to make, and still a find.
     */
    public static final float CROOK_SEED_CHANCE = 0.025F;
    /** The same seeds from brushing rooted dirt: lower, since a villager in an Unearther brushes all day. */
    public static final float BRUSH_SEED_CHANCE = 0.01F;
    /** How long a brush works a block of rooted dirt, in ticks: the pack's own dirt takes 400. */
    private static final int BRUSH_TICKS = 400;
    /**
     * Cooking oil from hemp seeds in Hearth and Harvest's stomping basin, a bucket for {@link #SEED_COOKING_OIL_SEEDS}.
     * Its generic seed recipe pays 125 mB for eight seeds of anything, which hemp already gets through {@code c:seeds};
     * hemp seed is about a third oil by weight, a real oil seed, so it pays four times that, still half of what its
     * peanuts give (500 mB for four).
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
    /** Plant oil from a hemp seed, as Immersive Engineering pays its own (wheat seeds give 80). */
    private static final int SEED_OIL_MB = 120;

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
        mekanism();
        farmersDelight();
        botanyPots();
        immersiveEngineering();
        moreMachine();
        silentGear();
        supplementaries();
        firstSeed();
        hearthAndHarvest();
        grinders();
        starcatcher();
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Compat recipes";
    }

    // ----- Create -----

    private void create() {
        // Create's runtime generator reads hemp_stem beside hemp_planks as a log and its planks, and saws one
        // stem into six planks; ours take twelve stems a plank. A recipe of ours at Create's own id loads
        // after Create's generated pack and replaces it: the saw strips the stalk into its fibre, as many as
        // by hand, and leaves the hurds.
        JsonObject saw = recipe(CREATE, "create:cutting",
                ingredients(item(ModItems.HEMP_STEM)),
                results(result(ModItems.HEMP_FIBER, 4), result(ModItems.HEMP_HURDS, 1)));
        saw.addProperty("processing_time", 50);
        write(CREATE, "cutting/runtime_generated/compat/create/tag_runtime_generated/compat/hempdustry/hemp_to_hemp_planks", saw);

        // Hempcrete is hemp hurd, a lime binder and water, mixed cold. The hand recipe leaves the binder out;
        // the mixer adds it (limestone standing in for lime, which Create has none of), so the same stems go
        // twice as far -- the step Create's own andesite alloy takes from grid to mixer.
        JsonArray mix = ingredients(item(ModItems.HEMP_STEM), item(ModItems.HEMP_STEM), item("create:limestone"));
        JsonObject water = new JsonObject();
        water.addProperty("type", "neoforge:single");
        water.addProperty("amount", 250);
        water.addProperty("fluid", "minecraft:water");
        mix.add(water);
        write(CREATE, "mixing/hempcrete", recipe(CREATE, "create:mixing", mix,
                results(result(ModItems.HEMPCRETE, 2))));

        // Create's limestone burns to lime as calcite does. On either loader: the furnace is vanilla's.
        JsonObject burn = conditioned(CREATE, "minecraft:smelting");
        burn.addProperty("category", "misc");
        burn.add("ingredient", item("create:limestone"));
        burn.add("result", result(ModItems.QUICKLIME, 1));
        burn.addProperty("experience", 0.1F);
        burn.addProperty("cookingtime", 200);
        write(CREATE, "smelting/quicklime", burn);

        // Water retting, by the fan: what a cauldron does, one stalk for one.
        write(CREATE, "splashing/retted_hemp_stem", recipe(CREATE, "create:splashing",
                ingredients(item(ModItems.HEMP_STEM)), results(result(ModItems.RETTED_HEMP_STEM, 1))));
        // The wash between the Decarboxylator and the Infuser, by the fan, as the cauldron does it. The fan
        // gives the result as the file writes it, so one recipe could only give one chemotype: a CBD batch
        // came out THC. One recipe per chemotype instead, each taking only its own and writing its own, as
        // the furnace recipes do. THC-dominant keeps the old id, so a datapack that replaced it still does.
        for (Chemotype chemotype : Chemotype.values()) {
            String name = chemotype == Chemotype.THC_DOMINANT ? "" : "_" + chemotype.getSerializedName();
            write(CREATE, "splashing/washed_decarboxylated_hemp" + name, recipe(CREATE, "create:splashing",
                    ingredients(ofChemotype(ModItems.DECARBOXYLATED_HEMP, chemotype)),
                    results(stamped(result(ModItems.WASHED_DECARBOXYLATED_HEMP, 1), chemotype))));
        }

        // Breaking and scutching a retted stalk: six fibre as by hand, a half chance of a seventh, and the hurds;
        // the Hemp Brake's ten stay the best there is.
        JsonObject crush = recipe(CREATE, "create:crushing", ingredients(item(ModItems.RETTED_HEMP_STEM)),
                results(result(ModItems.HEMP_FIBER, 6), chance(result(ModItems.HEMP_FIBER, 1), 0.5F),
                        result(ModItems.HEMP_HURDS, 1)));
        crush.addProperty("processing_time", 100);
        write(CREATE, "crushing/hemp_fiber", crush);

        // Seed to flour, a quarter more than by hand, as Create's millstone does for wheat.
        JsonObject mill = recipe(CREATE, "create:milling", ingredients(tag(ModTags.Items.HEMP_SEEDS.location().toString())),
                results(result(ModItems.HEMP_FLOUR, 1), chance(result(ModItems.HEMP_FLOUR, 1), 0.25F)));
        mill.addProperty("processing_time", 100);
        write(CREATE, "milling/hemp_flour", mill);

        leftAloneByCreate();
    }

    // ----- Mekanism -----

    private void mekanism() {
        // Plant matter into bio fuel, at Mekanism's own rate for a crop and a stalk. The seeds already go
        // through c:seeds. Bio fuel is all it ever makes: no crusher of another mod makes kief.
        write(MEKANISM, "crushing/bio_fuel_from_hemp", mekanismCrushing(tag("c:crops/hemp"), 2));
        write(MEKANISM, "crushing/bio_fuel_from_hemp_stem", mekanismCrushing(item(ModItems.HEMP_STEM), 2));
    }

    private JsonObject mekanismCrushing(JsonObject input, int fuel) {
        input.addProperty("count", 1);
        JsonObject out = new JsonObject();
        out.addProperty("count", fuel);
        out.addProperty("id", "mekanism:bio_fuel");
        JsonObject recipe = conditioned(MEKANISM, "mekanism:crushing");
        recipe.add("input", input);
        recipe.add("output", out);
        return recipe;
    }

    /**
     * Create's mixer and press turn grid recipes into recipes of their own (a shapeless recipe into a
     * mix, a block of nine into a compacting) and give the result as the recipe file writes it, never
     * assembled. A stamped craft's result is made from what goes in: a CBD leaf's block, a moon rock's
     * averaged tier, a spliff's stamps; and so is an edible's or bhang's strength and chemotype, from its
     * butter or hemp. Written once, it can only be one of those, so Create is told to leave these
     * serializers alone ({@code #create:automation_ignore}). Its Mechanical Crafter reads the same tag,
     * so it leaves them too; a vanilla Crafter assembles them and stays right.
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
        // Stripping a stalk on the cutting board: its fibre, as by hand, and the woody core that is left.
        cutting("hemp_fiber", ModItems.HEMP_STEM, 4);
        // A retted stalk on the board is scutching by hand: its 6 fibre, as from the grid, and the hurds.
        cutting("hemp_fiber_from_retted_hemp_stem", ModItems.RETTED_HEMP_STEM, 6);

        // Rope is what hemp was grown for. Farmer's Delight twists two straw in a column into four rope; two
        // hemp fibre give the same, so its rope fence, safety net and climbing rope can be all hemp.
        write(FARMERS_DELIGHT, "rope", shaped(FARMERS_DELIGHT, new String[]{"#", "#"}, fiber(),
                "farmersdelight:rope", 4));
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
        sack.getAsJsonObject("key").add("S", tag("c:strings"));
        write(SUPPLEMENTARIES, "sack", sack);
    }

    /** Hemp fibre, ours or Immersive Engineering's, as the mod's own cloth recipes take it. */
    private static JsonObject fiber() {
        return tag(ModTags.Conventional.FIBER_HEMP.location().toString());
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
     * A stalk on Farmer's Delight's cutting board, cut with a knife into {@code fiber} fibre and one
     * piece of hurds. One file per loader, because the two Farmer's Delights read the knife differently: NeoForge's
     * takes a list of ingredients, the Fabric one (Refabricated) a single ingredient, and neither reads the
     * other's form. The NeoForge file keeps the recipe's id; the Fabric twin sits under {@code fabric/}.
     */
    private void cutting(String name, ItemLike stalk, int fiber) {
        for (boolean fabric : new boolean[]{false, true}) {
            JsonObject recipe = conditionedFor(fabric, FARMERS_DELIGHT, "farmersdelight:cutting");
            recipe.add("ingredients", ingredients(item(stalk)));
            JsonArray result = new JsonArray();
            result.add(farmersDelightResult(ModItems.HEMP_FIBER, fiber, 1.0F));
            result.add(farmersDelightResult(ModItems.HEMP_HURDS, 1, 1.0F));
            recipe.add("result", result);
            recipe.add("tool", fabric ? knifeFabric() : knife());
            write(FARMERS_DELIGHT, (fabric ? "fabric/" : "") + "cutting/" + name, recipe);
        }
    }

    /** A knife as NeoForge's Farmer's Delight writes it: anything that can knife-dig, or a {@code c:} knife. */
    private static JsonArray knife() {
        JsonArray tool = new JsonArray();
        JsonObject ability = new JsonObject();
        ability.addProperty("type", "farmersdelight:item_ability");
        ability.addProperty("action", "knife_dig");
        tool.add(ability);
        tool.add(tag("c:tools/knife"));
        return tool;
    }

    /**
     * A knife on Fabric: a {@code c:} knife. Farmer's Delight Refabricated has a knife-dig ingredient only from
     * 3.3 on, and 3.2 refuses the whole recipe over it, so the Fabric file asks for the tag alone, which every
     * version reads and every knife it makes carries.
     */
    private static JsonObject knifeFabric() {
        return tag("c:tools/knife");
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

    // ----- Botany Pots -----

    /**
     * A strain an off-world grower takes: a Botany Pot, the Garden Cloche, MoreMachine's Planting Station. Each
     * of them grows the seed with none of our block code -- no light record, stress, mildew, trims, or roll of a
     * gene, band or resin step -- so a pot pays less than a field. A strain whose identity is a rule only a block
     * in the world can read gets no recipe at all: White Widow (the light leak and its timer), Crimson Weed (it
     * hangs under nether wart), Echo OG (it feeds on experience in the dark), Maui Wowie (it lives under water)
     * and Ruderalis (the one plant nothing accelerates, where a pot is the fastest grower there is). A strain
     * bound to its ground is potted on that ground only.
     *
     * @param buds   its buds, at two in three; {@code null} for Industrial Hemp, which flowers to schwag
     * @param stems  stems a harvest gives: two, a little under half a field's, as for the buds; three for the
     *               fibre strain, whose field gives over six
     * @param potSoil   the soil the pot asks for, as an ingredient on the soil's item
     * @param clocheSoil the block the cloche holds
     * @param tall   three blocks or more: Immersive Engineering's own renders go no taller than two, so the cloche
     *               draws it with ours ({@link #CLOCHE_STANDING})
     */
    private record Potted(String name, ItemLike seeds, Block crop, ItemLike buds, int stems, JsonObject potSoil,
                          String clocheSoil, boolean tall) {
    }

    private static List<Potted> potted() {
        JsonObject dirt = tag("botanypots:soil/dirt");
        return List.of(
                new Potted("indica", ModItems.INDICA_SEEDS, ModBlocks.INDICA_CROP, ModItems.INDICA_BUDS, 2, dirt,
                        "minecraft:dirt", false),
                new Potted("sativa", ModItems.SATIVA_SEEDS, ModBlocks.SATIVA_CROP, ModItems.SATIVA_BUDS, 2, dirt,
                        "minecraft:dirt", true),
                // Beldía is the desert's: sand, as in the field.
                new Potted("beldia", ModItems.BELDIA_SEEDS, ModBlocks.BELDIA_CROP, ModItems.BELDIA_BUDS, 2,
                        tag("botanypots:soil/sand"), "minecraft:sand", false),
                // Fibre stems are what a pot is for; the schwag and the Dud Weed sport stay in the field.
                new Potted("industrial_hemp", ModItems.INDUSTRIAL_HEMP_SEEDS, ModBlocks.INDUSTRIAL_HEMP_CROP, null, 3,
                        dirt, "minecraft:dirt", true),
                new Potted("cherry_wine", ModItems.CHERRY_WINE_SEEDS, ModBlocks.CHERRY_WINE_CROP,
                        ModItems.CHERRY_WINE_BUDS, 2, dirt, "minecraft:dirt", false),
                new Potted("dud_weed", ModItems.DUD_WEED_SEEDS, ModBlocks.DUD_WEED_CROP, ModItems.DUD_WEED_BUDS, 2,
                        dirt, "minecraft:dirt", false),
                // Warped Kush stands on warped nylium alone, in a pot as in the Nether.
                new Potted("warped_kush", ModItems.WARPED_KUSH_SEEDS, ModBlocks.WARPED_KUSH_CROP,
                        ModItems.WARPED_KUSH_BUDS, 2, item("minecraft:warped_nylium"), "minecraft:warped_nylium",
                        false),
                // Ender Haze on the End's ground, which Botany Pots keeps in one tag.
                new Potted("ender_haze", ModItems.ENDER_HAZE_SEEDS, ModBlocks.ENDER_HAZE_CROP,
                        ModItems.ENDER_HAZE_BUDS, 2, tag("botanypots:soil/end"), "minecraft:end_stone", true));
    }

    private void botanyPots() {
        for (Potted strain : potted()) {
            pot(strain);
        }
    }

    private void pot(Potted strain) {
        JsonObject recipe = conditioned(BOTANY_POTS, "botanypots:crop");
        recipe.add("input", item(strain.seeds()));
        recipe.add("soil", strain.potSoil());
        recipe.addProperty("grow_time", POT_GROW_TICKS);
        recipe.add("display", standingInAPot(strain.crop()));
        JsonArray items = new JsonArray();
        if (strain.buds() != null) {
            items.add(potDrop(bud(strain.buds(), 1), POT_BUD_CHANCE));
        }
        items.add(potDrop(result(ModItems.HEMP_STEM, strain.stems()), 1.0F));
        items.add(potDrop(result(strain.seeds(), 1), POT_SEED_CHANCE));
        JsonObject drops = new JsonObject();
        drops.addProperty("type", "botanypots:items");
        drops.add("items", items);
        recipe.add("drops", drops);
        write(BOTANY_POTS, "crop/" + strain.name(), recipe);
    }

    /**
     * The plant in a pot, block by block as it stands in the field ({@link TallHemp#standing}). Botany Pots draws a
     * crop's displays one above the other, so there is one for each block of the grown plant; each shows, at each
     * age, the block that stands at that height then, or nothing while the plant is shorter (a phase is
     * {@code floor(growth x phases)}, so eight phases follow ages 0 to 7). {@code botanypots:aging} would draw the
     * root alone -- a bare stalk, or the foot of a plant two blocks tall. A pot draws a block 0.625 wide and high,
     * so its own two-block plants (a sunflower) stand 1.25 blocks; a plant of ours is pressed down to that height,
     * never wider or narrower, and one of two blocks keeps the pot's own proportions.
     */
    private static JsonArray standingInAPot(Block crop) {
        int maxAge = ((CropBlock) crop).getMaxAge();
        int tallest = TallHemp.standing(crop, maxAge).size();
        float height = Math.min(POT_BLOCK, POT_PLANT_HEIGHT / tallest);
        JsonArray displays = new JsonArray();
        for (int block = 0; block < tallest; block++) {
            JsonArray phases = new JsonArray();
            for (int age = 0; age <= maxAge; age++) {
                List<BlockState> standing = TallHemp.standing(crop, age);
                JsonObject phase = new JsonObject();
                phase.addProperty("type", "botanypots:simple");
                phase.add("block_state", blockState(block < standing.size() ? standing.get(block)
                        : Blocks.AIR.defaultBlockState()));
                JsonObject options = new JsonObject();
                JsonArray scale = new JsonArray();
                scale.add(POT_BLOCK);
                scale.add(height);
                scale.add(POT_BLOCK);
                options.add("scale", scale);
                phase.add("options", options);
                phases.add(phase);
            }
            JsonObject display = new JsonObject();
            display.addProperty("type", "botanypots:transitional");
            display.add("phases", phases);
            displays.add(display);
        }
        return displays;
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

    private static JsonObject potDrop(JsonObject result, float chance) {
        JsonObject entry = new JsonObject();
        if (chance < 1.0F) {
            entry.addProperty("chance", chance);
        }
        entry.add("result", result);
        return entry;
    }

    // ----- Immersive Engineering -----

    private void immersiveEngineering() {
        // The Garden Cloche: the pot's harvest, in twice the time IE gives its own hemp.
        for (Potted strain : potted()) {
            cloche(strain);
        }

        // The Squeezer: hemp seed oil, as much as IE pays its own hemp seed. A hemp kernel is about half fat,
        // which is why it beats wheat's 80; every strain's seed is a hemp seed, so every one gives it.
        for (ItemLike seeds : List.of(ModItems.INDICA_SEEDS, ModItems.SATIVA_SEEDS, ModItems.BELDIA_SEEDS,
                ModItems.INDUSTRIAL_HEMP_SEEDS, ModItems.WARPED_KUSH_SEEDS, ModItems.RUDERALIS_SEEDS,
                ModItems.CRIMSON_SEEDS, ModItems.ENDER_HAZE_SEEDS, ModItems.CHERRY_WINE_SEEDS,
                ModItems.WHITE_WIDOW_SEEDS, ModItems.DUD_WEED_SEEDS, ModItems.ECHO_OG_SEEDS,
                ModItems.MAUI_WOWIE_SEEDS)) {
            squeezer(seeds);
        }

        // The Crusher breaks and scutches a retted stalk as Create's crushing wheels do: 6 fibre, a half
        // chance of a seventh and the hurds, short of the Hemp Brake's 10. So a pack with IE and no Create has its fibre line.
        JsonObject crusher = conditioned(IMMERSIVE_ENGINEERING, "immersiveengineering:crusher");
        crusher.addProperty("energy", 1600);
        crusher.add("input", item(ModItems.RETTED_HEMP_STEM));
        JsonObject base = new JsonObject();
        base.add("basePredicate", item(ModItems.HEMP_FIBER));
        base.addProperty("count", 6);
        crusher.add("result", base);
        JsonArray secondaries = new JsonArray();
        JsonObject extra = new JsonObject();
        extra.addProperty("chance", 0.5F);
        extra.add("conditions", new JsonArray());
        extra.add("output", item(ModItems.HEMP_FIBER));
        secondaries.add(extra);
        JsonObject hurds = new JsonObject();
        hurds.addProperty("chance", 1.0F);
        hurds.add("conditions", new JsonArray());
        hurds.add("output", item(ModItems.HEMP_HURDS));
        secondaries.add(hurds);
        crusher.add("secondaries", secondaries);
        write(IMMERSIVE_ENGINEERING, "crusher/hemp_fiber", crusher);
    }

    // ----- MoreMachine (Mekanism) -----

    private void moreMachine() {
        // The Planting Station spends its seed every run and gives one output and one chance at a
        // second. A bud, and the seed back four times in five, as it pays wheat: a little more bud than a
        // pot for its power and nutrient solution, and seeds to keep topping up. Never a leaf.
        // Industrial Hemp gives its pot's stems instead. The station has no soil slot; the strains bound to
        // their ground are planted as Beldía always was, the station standing for the ground.
        for (Potted strain : potted()) {
            planting(strain);
        }
    }

    private void planting(Potted strain) {
        JsonObject recipe = conditioned(MORE_MACHINE, "mekmm:planting");
        JsonObject input = item(strain.seeds());
        input.addProperty("count", 1);
        recipe.add("item_input", input);
        JsonObject solution = new JsonObject();
        solution.addProperty("amount", 1);
        solution.addProperty("chemical", "mekmm:nutrient_solution");
        recipe.add("chemical_input", solution);
        JsonObject main = strain.buds() != null ? bud(strain.buds(), 1) : result(ModItems.HEMP_STEM, strain.stems());
        main.addProperty("count", strain.buds() != null ? 1 : strain.stems());
        recipe.add("main_output", main);
        JsonObject seed = result(strain.seeds(), 1);
        seed.addProperty("count", 1);
        recipe.add("secondary_output", seed);
        recipe.addProperty("secondary_chance", 0.8F);
        recipe.addProperty("per_tick_usage", true);
        write(MORE_MACHINE, "planting/" + strain.name(), recipe);
    }

    // ----- Silent Gear -----

    private void silentGear() {
        // Hemp fibre as a gear material, beside Silent Gear's flax, string and sinew. Hemp cord is strong,
        // stretches little and wears well: as a cord it adds a little power and no draw speed (flax draws
        // faster and hits softer, sinew hits harder); as a binding it adds durability with less give than
        // flax. A sidegrade among them, not their better.
        JsonObject material = new JsonObject();
        material.addProperty("type", "silentgear:simple");
        material.addProperty("parent", "silentgear:empty");
        JsonObject crafting = new JsonObject();
        crafting.addProperty("can_salvage", true);
        JsonArray categories = new JsonArray();
        categories.add("organic");
        categories.add("fiber");
        categories.add("basic");
        crafting.add("categories", categories);
        crafting.add("gear_type_blacklist", new JsonArray());
        crafting.add("ingredient", item(ModItems.HEMP_FIBER));
        crafting.add("part_substitutes", new JsonObject());
        material.add("crafting", crafting);
        JsonObject display = new JsonObject();
        display.addProperty("color", "#FF988F77");
        display.addProperty("main_texture_type", "LOW_CONTRAST");
        JsonObject name = new JsonObject();
        name.addProperty("translate", "material.hempdustry.hemp");
        display.add("name", name);
        display.addProperty("name_prefix", "");
        material.add("display", display);
        JsonObject binding = new JsonObject();
        binding.add("armor_durability", silentGearModifier(0.1F));
        binding.add("traits", flexible(2));
        JsonObject cord = new JsonObject();
        cord.add("ranged_damage", silentGearModifier(0.1F));
        JsonObject properties = new JsonObject();
        properties.add("silentgear:binding", binding);
        properties.add("silentgear:cord", cord);
        material.add("properties", properties);
        Path file = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(Hempdustry.MOD_ID)
                .resolve("silentgear_materials").resolve("hemp.json");
        writes.add(DataProvider.saveStable(cache, material, file));
    }

    private static JsonObject silentGearModifier(float value) {
        JsonObject modifier = new JsonObject();
        modifier.addProperty("operation", "MULTIPLY_BASE");
        modifier.addProperty("value", value);
        return modifier;
    }

    private static JsonArray flexible(int level) {
        JsonObject trait = new JsonObject();
        trait.add("conditions", new JsonArray());
        trait.addProperty("level", level);
        trait.addProperty("trait", "silentgear:flexible");
        JsonArray traits = new JsonArray();
        traits.add(trait);
        return traits;
    }

    private void cloche(Potted strain) {
        JsonObject recipe = conditioned(IMMERSIVE_ENGINEERING, "immersiveengineering:cloche");
        recipe.add("input", item(strain.seeds()));
        recipe.add("render", strain.tall() ? standingInACloche(strain.crop()) : doubleCrop(strain.crop()));
        JsonArray results = new JsonArray();
        results.add(result(ModItems.HEMP_STEM, strain.stems()));
        if (strain.buds() != null) {
            results.add(clocheChance(bud(strain.buds(), 1), POT_BUD_CHANCE));
        }
        results.add(clocheChance(result(strain.seeds(), 1), POT_SEED_CHANCE));
        recipe.add("results", results);
        recipe.add("soil", item(strain.clocheSoil()));
        recipe.addProperty("time", CLOCHE_TICKS);
        write(IMMERSIVE_ENGINEERING, "cloche/" + strain.name(), recipe);
    }

    private static JsonObject clocheChance(JsonObject output, float chance) {
        JsonObject entry = new JsonObject();
        entry.addProperty("chance", chance);
        entry.add("output", output);
        return entry;
    }

    private static JsonObject doubleCrop(Block block) {
        JsonObject render = new JsonObject();
        render.addProperty("type", "immersiveengineering:doublecrop");
        render.addProperty("block", id(block));
        // The age the plant first stands two blocks tall.
        render.addProperty("doublingAge", 4);
        return render;
    }

    /** The whole plant, block by block, by the cloche render the NeoForge jar adds beside Immersive Engineering's. */
    private static JsonObject standingInACloche(Block block) {
        JsonObject render = new JsonObject();
        render.addProperty("type", CLOCHE_STANDING);
        render.addProperty("block", id(block));
        return render;
    }

    private void squeezer(ItemLike seeds) {
        JsonObject recipe = conditioned(IMMERSIVE_ENGINEERING, "immersiveengineering:squeezer");
        recipe.addProperty("energy", 6400);
        JsonObject fluid = new JsonObject();
        fluid.addProperty("amount", SEED_OIL_MB);
        fluid.addProperty("id", "immersiveengineering:plantoil");
        recipe.add("fluid", fluid);
        recipe.add("input", item(seeds));
        write(IMMERSIVE_ENGINEERING, "squeezer/" + BuiltInRegistries.ITEM.getKey(seeds.asItem()).getPath(), recipe);
    }

    // ----- a first seed with no surface: FTB Stuff's crook and FTB Unearthed's brush -----

    /**
     * Where a world has no surface (a stone-block pack), none of our plants grows wild and the tall grass is far to
     * seek. The pack's first tools give its saplings and seeds, so they give ours too: breaking short grass with a
     * crook, on top of the grass's own drops, and brushing rooted dirt, by hand or by a farmer in an Unearther. The
     * seeds are the tall grass's own, the strains found everywhere; the others keep the places their story puts them.
     */
    private void firstSeed() {
        JsonObject crook = conditioned(FTB_STUFF, "ftbstuff:crook");
        crook.add("input", item(Items.SHORT_GRASS));
        crook.addProperty("max", 1);
        crook.addProperty("replace_drops", false);
        crook.add("results", grassSeeds(CROOK_SEED_CHANCE));
        write(FTB_STUFF, "crook/short_grass", crook);

        JsonObject brush = conditioned(FTB_UNEARTHED, "ftbunearthed:unearther");
        brush.addProperty("input_block", id(Blocks.ROOTED_DIRT));
        brush.add("output_items", grassSeeds(BRUSH_SEED_CHANCE));
        brush.addProperty("processing_time", BRUSH_TICKS);
        brush.add("tool_item", tag("c:tools/brush"));
        JsonObject worker = new JsonObject();
        worker.addProperty("profession", "minecraft:farmer");
        brush.add("worker", worker);
        write(FTB_UNEARTHED, "unearther/rooted_dirt", brush);
    }

    /** One seed of each strain the tall grass hides, each at {@code chance}: the shape both FTB mods read. */
    private static JsonArray grassSeeds(float chance) {
        JsonArray results = new JsonArray();
        for (ModCrops.Crop crop : ModCrops.ALL) {
            if (crop.home() == ModCrops.Home.SHARED) {
                JsonObject result = new JsonObject();
                result.addProperty("chance", chance);
                JsonObject seeds = new JsonObject();
                seeds.addProperty("count", 1);
                seeds.addProperty("id", id(crop.seeds()));
                result.add("item", seeds);
                results.add(result);
            }
        }
        return results;
    }

    // ----- Hearth and Harvest, Ender IO, Actually Additions, Starcatcher -----

    /** Hemp seed pressed for Hearth and Harvest's cooking oil, at an oil seed's rate. */
    private void hearthAndHarvest() {
        JsonObject recipe = conditioned(HEARTH_AND_HARVEST, "hearthandharvest:stomping");
        JsonArray seeds = new JsonArray();
        for (int i = 0; i < SEED_COOKING_OIL_SEEDS; i++) {
            seeds.add(tag("hempdustry:hemp_seeds"));
        }
        recipe.add("ingredients", seeds);
        JsonObject oil = new JsonObject();
        oil.addProperty("amount", SEED_COOKING_OIL_MB);
        oil.addProperty("id", "hearthandharvest:cooking_oil");
        recipe.add("result_fluid", oil);
        write(HEARTH_AND_HARVEST, "stomping/cooking_oil_from_hemp_seeds", recipe);
    }

    /**
     * A retted stalk broken and scutched into fibre in Ender IO's SAG Mill and Actually Additions' Crusher, the early
     * grinders of a tech pack, at the yield Immersive Engineering's crusher and Create's wheels give: six fibre and a
     * half, and the hurds. A grinding ball's bonus touches only the half, as the SAG Mill does for wool, so the mill is never better
     * than the wheels. The Crusher gives two things at most, so it goes without the half.
     */
    private void grinders() {
        JsonObject sag = conditioned(ENDER_IO, "enderio:sag_milling");
        sag.addProperty("bonus", "chance_only");
        sag.addProperty("energy", 2400);
        sag.add("input", item(ModItems.RETTED_HEMP_STEM));
        JsonArray outputs = new JsonArray();
        outputs.add(chancedStack("item", ModItems.HEMP_FIBER, 6, 1.0F));
        outputs.add(chancedStack("item", ModItems.HEMP_FIBER, 1, 0.5F));
        outputs.add(chancedStack("item", ModItems.HEMP_HURDS, 1, 1.0F));
        sag.add("outputs", outputs);
        write(ENDER_IO, "sag_milling/hemp_fiber", sag);

        // This crusher has two outputs and refuses a recipe with more: the hurds, always, in place of the half chance.
        JsonObject crusher = conditioned(ACTUALLY_ADDITIONS, "actuallyadditions:crushing");
        crusher.add("ingredient", item(ModItems.RETTED_HEMP_STEM));
        JsonArray results = new JsonArray();
        results.add(chancedStack("result", ModItems.HEMP_FIBER, 6, 1.0F));
        results.add(chancedStack("result", ModItems.HEMP_HURDS, 1, 1.0F));
        crusher.add("result", results);
        write(ACTUALLY_ADDITIONS, "crushing/hemp_fiber", crusher);
    }

    /** {@code {"chance": c, key: {"count": n, "id": item}}}, the chance left out when it is certain. */
    private static JsonObject chancedStack(String key, Object item, int count, float chance) {
        JsonObject entry = new JsonObject();
        if (chance < 1.0F) {
            entry.addProperty("chance", chance);
        }
        JsonObject stack = new JsonObject();
        stack.addProperty("count", count);
        stack.addProperty("id", id(item));
        entry.add(key, stack);
        return entry;
    }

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
        JsonObject meta = new JsonObject();
        meta.addProperty("description", "Hempdustry's toasted hemp seed as a Starcatcher bait");
        meta.addProperty("pack_format", SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA));
        JsonObject mcmeta = new JsonObject();
        mcmeta.add("pack", meta);
        writes.add(DataProvider.saveStable(cache, mcmeta, pack.resolve("pack.mcmeta")));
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

    /**
     * A recipe of {@code type} for one loader only, Fabric's or NeoForge's, loaded there only with {@code modId}.
     * The other loader is turned off with a condition type of its own: each loader reads only its own key, and
     * a condition type it does not know would fail the file instead of skipping it.
     */
    private static JsonObject conditionedFor(boolean fabric, String modId, String type) {
        JsonObject recipe = new JsonObject();
        JsonArray neoOff = new JsonArray();
        JsonObject neoFalse = new JsonObject();
        neoFalse.addProperty("type", "neoforge:false");
        neoOff.add(neoFalse);
        JsonArray fabricOff = new JsonArray();
        JsonObject not = new JsonObject();
        not.addProperty("condition", "fabric:not");
        JsonObject fabricTrue = new JsonObject();
        fabricTrue.addProperty("condition", "fabric:true");
        not.add("value", fabricTrue);
        fabricOff.add(not);
        recipe.add("neoforge:conditions", fabric ? neoOff : neoForgeWaitsFor(modId));
        recipe.add("fabric:load_conditions", fabric ? fabricWaitsFor(modId) : fabricOff);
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

    private static JsonObject recipe(String modId, String type, JsonArray ingredients, JsonArray results) {
        JsonObject recipe = conditioned(modId, type);
        recipe.add("ingredients", ingredients);
        recipe.add("results", results);
        return recipe;
    }

    private static JsonArray ingredients(JsonObject... entries) {
        JsonArray array = new JsonArray();
        for (JsonObject entry : entries) {
            array.add(entry);
        }
        return array;
    }

    private static JsonArray results(JsonObject... entries) {
        return ingredients(entries);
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

    private static JsonObject result(Object item, int count) {
        JsonObject entry = new JsonObject();
        if (count != 1) {
            entry.addProperty("count", count);
        }
        entry.addProperty("id", id(item));
        return entry;
    }

    /**
     * Buds as a harvest with no plant record gives them ({@code hempdustry:set_tier} with no record): Mids, written,
     * since a bud with no tier on it reads Dank. The band and the resin step stay unwritten, as such a harvest leaves
     * them, so these buds stack with its buds. Botany Pots, the Garden Cloche and the Planting Station all read a
     * result with the game's own item stack codec, components included.
     */
    private static JsonObject bud(ItemLike buds, int count) {
        JsonObject entry = result(buds, count);
        JsonObject components = new JsonObject();
        components.addProperty(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(ModComponents.BUD_TIER).toString(),
                BudTier.MIDS.getSerializedName());
        entry.add("components", components);
        return entry;
    }

    /**
     * {@code item}, taken only of {@code chemotype} ({@link ChemotypeIngredient}),
     * written with both loaders' keys: NeoForge dispatches a custom ingredient on {@code type}, Fabric API on
     * {@code fabric:type}, and each passes over the other's.
     */
    private static JsonObject ofChemotype(ItemLike item, Chemotype chemotype) {
        JsonObject entry = new JsonObject();
        String type = ChemotypeIngredient.ID.toString();
        entry.addProperty("type", type);
        entry.addProperty("fabric:type", type);
        JsonArray items = new JsonArray();
        items.add(id(item));
        entry.add("items", items);
        entry.addProperty("chemotype", chemotype.getSerializedName());
        return entry;
    }

    /** {@code result} stamped with {@code chemotype}; THC-dominant writes nothing, as {@link Chemotypes#stamp} does. */
    private static JsonObject stamped(JsonObject result, Chemotype chemotype) {
        if (chemotype != Chemotype.THC_DOMINANT) {
            JsonObject components = result.has("components") ? result.getAsJsonObject("components") : new JsonObject();
            components.addProperty(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(ModComponents.CHEMOTYPE).toString(),
                    chemotype.getSerializedName());
            result.add("components", components);
        }
        return result;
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

    /**
     * Writes {@code recipe} as {@code hempdustry:compat/<mod>/<path>}, except Create's saw, which must sit at
     * Create's own id to replace the recipe Create generates.
     */
    private void write(String modId, String path, JsonElement recipe) {
        Path root = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        Path file = path.startsWith("cutting/runtime_generated/")
                ? root.resolve(modId).resolve("recipe").resolve(path + ".json")
                : root.resolve(Hempdustry.MOD_ID).resolve("recipe").resolve("compat").resolve(modId).resolve(path + ".json");
        writes.add(DataProvider.saveStable(cache, recipe, file));
    }
}
