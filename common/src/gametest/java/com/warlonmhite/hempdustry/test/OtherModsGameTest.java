package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModCrops;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.TallHemp;
import com.warlonmhite.hempdustry.block.custom.TriplePlantSegment;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.crafting.RecipeSerializer;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.custom.StampedItem;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.ResinStep;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * What other mods read off our plants, held to what they expect of any crop.
 *
 * <p>Harvesters in other mods (Industrial Foregoing's plant gatherer, Create's mechanical harvester) take any
 * {@code CropBlock} whose {@code isMaxAge} holds, one block at a time; when the blocks above a tall plant's
 * root claimed to be ripe, they cut a growing plant down to its root for no drops. And mods that react to
 * growth hear it through the loader's crop-growth events, which a crop with its own growth step has to fire
 * itself.
 */
public final class OtherModsGameTest {
    private static final BlockPos SOIL = new BlockPos(1, 1, 1);
    private static final BlockPos CROP = SOIL.above();

    /** A random that lands every roll, so one random tick certainly grows the plant. */
    private static final RandomSource HIT = new SingleThreadedRandomSource(0L) {
        @Override
        public float nextFloat() {
            return 0.0F;
        }
    };

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockOfAPlantTellsItsTrueAge(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof CropBlock crop) || !Sweep.ours(BuiltInRegistries.BLOCK.getKey(block))) {
                continue;
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                if (!state.hasProperty(BlockStateProperties.AGE_7)) {
                    findings.put(state.toString(), "a crop of ours without the age property this sweep reads");
                    continue;
                }
                boolean ripe = state.getValue(BlockStateProperties.AGE_7) >= crop.getMaxAge();
                if (crop.isMaxAge(state) != ripe) {
                    findings.put(state.toString(), "isMaxAge says " + crop.isMaxAge(state) + " at age "
                            + state.getValue(BlockStateProperties.AGE_7));
                }
                seen++;
            }
        }
        Sweep.atLeast(context, "crop block states", seen, 100);
        Sweep.report(context, "every block of a crop of ours answers isMaxAge with its own age", findings, Map.of());
        context.succeed();
    }

    /**
     * A farm's harvester built on Productive Lib calls a {@code CropBlock} ripe when it refuses bone meal, and cuts
     * it; any harvester asking the same question would. So every block of a growing plant answers bone meal as its
     * root does, as vanilla's pitcher crop answers from its lower half, and no block of a ripe plant takes it. The
     * plant is grown by bone meal on its root, stage by stage, and every block it stands on is asked at each stage.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockOfAPlantAnswersBoneMealAsItsRoot(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        int crops = 0;
        int refusers = 0;
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState plain = block.defaultBlockState();
            if (!(block instanceof CropBlock crop) || !Sweep.ours(BuiltInRegistries.BLOCK.getKey(block))
                    || !(plain.hasProperty(SativaCropBlock.SEGMENT)
                    || plain.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF))) {
                continue;
            }
            crops++;
            // A plant that holds its own water (Maui Wowie) stands in the sea and grows only into it.
            boolean sea = !plain.getFluidState().isEmpty();
            for (int up = 3; up >= 0; up--) {
                context.setBlock(CROP.above(up), sea ? Blocks.WATER : Blocks.AIR);
            }
            // A pot of ours, which holds most tall crops (Beldía's water rule included), farmland for one
            // that grows in the field only (Industrial Hemp), or sand for one of the sea floor: a plant on a soil
            // it refuses breaks off at the first update that reaches it.
            context.setBlock(CROP.east(), Blocks.GLOWSTONE);
            for (Block soil : List.of(ModBlocks.GROW_POT, Blocks.FARMLAND, Blocks.SAND)) {
                context.setBlock(SOIL, soil);
                if (plain.canSurvive(world, context.absolutePos(CROP))) {
                    break;
                }
            }
            context.setBlock(CROP, plain);
            for (int age = 0; ; age++) {
                BlockState root = context.getBlockState(CROP);
                if (!root.is(block) || root.getValue(BlockStateProperties.AGE_7) != age) {
                    findings.put(BuiltInRegistries.BLOCK.getKey(block) + " at age " + age,
                            "bone meal on the root left " + root);
                    break;
                }
                if (age == 0 && !crop.isValidBonemealTarget(world, context.absolutePos(CROP), root)) {
                    // A plant that takes no bone meal at all, as nether wart takes none (the Nether's
                    // strains): its seedling is all of it, and refuses it as the plant does.
                    refusers++;
                    break;
                }
                for (int up = 0; up < 3; up++) {
                    BlockState state = context.getBlockState(CROP.above(up));
                    if (!state.is(block)) {
                        break;
                    }
                    boolean takes = crop.isValidBonemealTarget(world, context.absolutePos(CROP.above(up)), state);
                    if (takes != age < crop.getMaxAge()) {
                        findings.put(state.toString(), "block " + up + " of the plant "
                                + (takes ? "takes" : "refuses") + " bone meal at age " + age);
                    }
                    seen++;
                }
                if (age >= crop.getMaxAge()) {
                    break;
                }
                crop.performBonemeal(world, HIT, context.absolutePos(CROP), root);
            }
        }
        Sweep.atLeast(context, "tall crops", crops, 3);
        Sweep.atLeast(context, "tall crops that grow by bone meal", crops - refusers, 3);
        Sweep.atLeast(context, "blocks of growing and ripe plants", seen, 30);
        Sweep.report(context, "every block of a plant answers bone meal as its root", findings, Map.of());
        context.succeed();
    }

    /** A random that misses every roll, so a random tick ages no plant and only puts its shape right. */
    private static final RandomSource MISS = new SingleThreadedRandomSource(0L) {
        @Override
        public float nextFloat() {
            return 0.99F;
        }
    };

    /**
     * A Botany Pot and the Garden Cloche draw a plant of ours as {@link TallHemp#standing} says it stands, block by
     * block, and their recipes are written from it; with no plant of ours in them, nothing else tells them. So it is
     * held to the plant in the world: at every age, a root set down alone is given one random tick that ages nothing
     * and builds the blocks above it, as the plant's own growth writes them, and the column is read from the root
     * along the way it grows. Before, the pots drew the root alone: a bare stalk of Industrial Hemp, the foot of
     * Warped Kush.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aPotDrawsAPlantAsItStands(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        int crops = 0;
        int tall = 0;
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof CropBlock crop) || !Sweep.ours(BuiltInRegistries.BLOCK.getKey(block))) {
                continue;
            }
            crops++;
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            Direction growth = TallHemp.growth(block);
            // A standing plant grows up from y 2; a hanging one down from y 6, under its ceiling.
            BlockPos root = growth == Direction.UP ? new BlockPos(1, 2, 1) : new BlockPos(1, 6, 1);
            BlockPos anchor = root.relative(growth.getOpposite());
            boolean sea = !block.defaultBlockState().getFluidState().isEmpty();
            BlockState plain = block.defaultBlockState();
            boolean placed = false;
            for (Block soil : List.of(ModBlocks.GROW_POT, Blocks.FARMLAND, Blocks.SAND, Blocks.DIRT, Blocks.END_STONE,
                    Blocks.WARPED_NYLIUM, Blocks.SCULK, Blocks.NETHER_WART_BLOCK)) {
                context.setBlock(anchor, soil);
                if (plain.canSurvive(world, context.absolutePos(root))) {
                    placed = true;
                    break;
                }
            }
            if (!placed) {
                findings.put(id, "no ground in this test's list holds it");
                continue;
            }
            context.setBlock(root.east(), Blocks.GLOWSTONE);
            int maxAge = crop.getMaxAge();
            tall += TallHemp.standing(block, maxAge).size() > 1 ? 1 : 0;
            for (int age = 0; age <= maxAge; age++) {
                for (int along = 0; along <= EnderHazeCropBlock.HEIGHT; along++) {
                    context.setBlock(root.relative(growth, along), sea ? Blocks.WATER : Blocks.AIR);
                }
                context.setBlock(root, crop.getStateForAge(age));
                context.getBlockState(root).randomTick(world, context.absolutePos(root), MISS);
                BlockState rootNow = context.getBlockState(root);
                if (!rootNow.is(block)) {
                    findings.put(id + " at age " + age, "the root did not stay: " + rootNow);
                    continue;
                }
                List<BlockState> expected = TallHemp.standing(block, crop.getAge(rootNow));
                for (int along = 0; along <= expected.size(); along++) {
                    BlockState found = context.getBlockState(root.relative(growth, along));
                    if (along == expected.size()) {
                        if (found.is(block)) {
                            findings.put(id + " at age " + crop.getAge(rootNow), "the plant stands taller than "
                                    + expected.size() + ": " + found);
                        }
                    } else if (!shape(found).equals(shape(expected.get(along)))) {
                        findings.put(id + " at age " + crop.getAge(rootNow) + ", block " + along,
                                "stands as " + shape(found) + ", drawn as " + shape(expected.get(along)));
                    }
                }
                seen++;
            }
        }
        Sweep.atLeast(context, "crops", crops, 13);
        Sweep.atLeast(context, "crops taller than a block", tall, 10);
        Sweep.atLeast(context, "plants grown at an age", seen, 100);
        Sweep.report(context, "a pot draws a plant as it stands", findings, Map.of());
        context.succeed();
    }

    /** What a block of a plant looks like: its block, its age and where it stands in the plant, not its records. */
    private static String shape(BlockState state) {
        StringBuilder shape = new StringBuilder(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        for (Property<?> property : List.<Property<?>>of(BlockStateProperties.AGE_7, SativaCropBlock.SEGMENT,
                BlockStateProperties.DOUBLE_BLOCK_HALF, EnderHazeCropBlock.SEGMENT)) {
            if (state.hasProperty(property)) {
                shape.append(' ').append(property.getName()).append('=').append(state.getValue(property));
            }
        }
        return shape.toString();
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void onlyTheRootIsTheRoot(GameTestHelper context) {
        // The root is the block on the ground the plant grows from: the LOWER of a standing plant, the UPPER of
        // Crimson Weed, which hangs, and the first of Ender Haze's five.
        for (Block block : List.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP, ModBlocks.BELDIA_CROP,
                ModBlocks.CRIMSON_CROP, ModBlocks.ENDER_HAZE_CROP)) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                boolean root;
                if (state.hasProperty(SativaCropBlock.SEGMENT)) {
                    root = state.getValue(SativaCropBlock.SEGMENT) == TriplePlantSegment.LOWER;
                } else if (state.hasProperty(EnderHazeCropBlock.SEGMENT)) {
                    root = state.getValue(EnderHazeCropBlock.SEGMENT) == 0;
                } else {
                    root = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
                            == (block == ModBlocks.CRIMSON_CROP ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
                }
                context.assertTrue(TallHemp.isRoot(state) == root, "TallHemp.isRoot is " + TallHemp.isRoot(state)
                        + " for " + state);
            }
        }
        context.assertTrue(TallHemp.isRoot(Blocks.WHEAT.defaultBlockState()), "wheat is not its own root");
        context.succeed();
    }

    /**
     * Every recipe we ship for another mod's machine names that mod in each loader's conditions, so without it
     * the file is never parsed (its recipe type would not exist, and the log gate would fail on the error) --
     * and so a loader never loads it on the other's key alone. A file may instead be turned off for one loader
     * ({@code neoforge:false}, or Fabric's {@code not} of {@code true}) when the partner writes it differently there, as Farmer's
     * Delight writes its knife; then the other loader must wait for the mod, and a twin with the same type,
     * ingredients and results must load on the loader this one is off for, so no recipe exists on one loader
     * only by accident. A file both loaders turn off is dead data.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyRecipeForAnotherModWaitsForIt(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        // What a loader-only file needs a twin of: the recipe without its conditions and its loader's own form.
        Map<String, Set<String>> loadedOnNeoForgeOnly = new TreeMap<>();
        Map<String, Set<String>> loadedOnFabricOnly = new TreeMap<>();
        int seen = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            String path = file.getKey();
            if (!path.startsWith("data/") || !path.contains("/recipe/") || !path.endsWith(".json")) {
                continue;
            }
            JsonObject recipe = Sweep.json(file.getValue()).getAsJsonObject();
            String type = recipe.has("type") ? recipe.get("type").getAsString() : "";
            String mod = type.contains(":") ? type.substring(0, type.indexOf(':')) : "minecraft";
            // A crafting-table recipe for another mod's item (its rope, its sack) waits for that mod too: without
            // it the result names an item that does not exist.
            if (mod.equals("minecraft") && recipe.has("result") && recipe.get("result").isJsonObject()
                    && recipe.getAsJsonObject("result").has("id")) {
                String result = recipe.getAsJsonObject("result").get("id").getAsString();
                mod = result.contains(":") ? result.substring(0, result.indexOf(':')) : "minecraft";
            }
            if (mod.equals("minecraft") || mod.equals(Hempdustry.MOD_ID)) {
                continue;
            }
            seen++;
            Gate neo = neoForgeGate(recipe.get("neoforge:conditions"), mod);
            Gate fabric = fabricGate(recipe.get("fabric:load_conditions"), mod);
            if (neo == Gate.OTHER) {
                findings.put(path, "neoforge:conditions neither wait for " + mod + " nor turn the file off: "
                        + recipe.get("neoforge:conditions"));
            } else if (fabric == Gate.OTHER) {
                findings.put(path, "fabric:load_conditions neither wait for " + mod + " nor turn the file off: "
                        + recipe.get("fabric:load_conditions"));
            } else if (neo == Gate.OFF && fabric == Gate.OFF) {
                findings.put(path, "both loaders turn it off: dead data");
            } else if (neo == Gate.OFF) {
                loadedOnFabricOnly.computeIfAbsent(twinKey(recipe), k -> new TreeSet<>()).add(path);
            } else if (fabric == Gate.OFF) {
                loadedOnNeoForgeOnly.computeIfAbsent(twinKey(recipe), k -> new TreeSet<>()).add(path);
            }
        }
        int twins = 0;
        for (Map.Entry<String, Set<String>> neoOnly : loadedOnNeoForgeOnly.entrySet()) {
            if (loadedOnFabricOnly.containsKey(neoOnly.getKey())) {
                twins++;
            } else {
                neoOnly.getValue().forEach(path -> findings.put(path, "loads on NeoForge only, and no file "
                        + "loading on Fabric only has its type, ingredients and results"));
            }
        }
        for (Map.Entry<String, Set<String>> fabricOnly : loadedOnFabricOnly.entrySet()) {
            if (!loadedOnNeoForgeOnly.containsKey(fabricOnly.getKey())) {
                fabricOnly.getValue().forEach(path -> findings.put(path, "loads on Fabric only, and no file "
                        + "loading on NeoForge only has its type, ingredients and results"));
            }
        }
        Sweep.atLeast(context, "recipes for other mods' machines", seen, 20);
        Sweep.report(context, "every recipe for another mod's machine loads only with that mod", findings, Map.of());
        Sweep.atLeast(context, "recipes for another mod written once per loader", twins, 2);
        context.succeed();
    }

    /**
     * In a world with no surface the first seed comes from the pack's first tools: FTB Stuff's crook on short grass,
     * on top of the grass's own drops, and FTB Unearthed's brush on rooted dirt, a farmer's work in an Unearther. Both
     * give the seeds the tall grass hides, and only those; the crook a little more often than the grass (2 to 3 in
     * 100 a strain), the brush, which a villager can run all day, less often than the crook.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aFirstSeedComesFromTheCrookAndTheBrush(GameTestHelper context) {
        Set<String> grass = new TreeSet<>();
        for (ModCrops.Crop crop : ModCrops.ALL) {
            if (crop.home() == ModCrops.Home.SHARED) {
                grass.add(BuiltInRegistries.ITEM.getKey(crop.seeds()).toString());
            }
        }
        Map<String, Path> files = Sweep.modFiles();
        Path crookFile = files.get("data/hempdustry/recipe/compat/ftbstuff/crook/short_grass.json");
        Path brushFile = files.get("data/hempdustry/recipe/compat/ftbunearthed/unearther/rooted_dirt.json");
        context.assertTrue(crookFile != null && brushFile != null, "no first seed: the crook's recipe is "
                + crookFile + " and the brush's " + brushFile);
        JsonObject crook = Sweep.json(crookFile).getAsJsonObject();
        JsonObject brush = Sweep.json(brushFile).getAsJsonObject();
        context.assertTrue(crook.get("type").getAsString().equals("ftbstuff:crook")
                        && crook.getAsJsonObject("input").get("item").getAsString().equals("minecraft:short_grass")
                        && !crook.get("replace_drops").getAsBoolean() && crook.get("max").getAsInt() == 1,
                "the crook's recipe is not one seed at most from short grass, on top of its own drops: " + crook);
        context.assertTrue(brush.get("type").getAsString().equals("ftbunearthed:unearther")
                        && brush.get("input_block").getAsString().equals("minecraft:rooted_dirt")
                        && brush.getAsJsonObject("worker").get("profession").getAsString().equals("minecraft:farmer"),
                "the brush's recipe is not a farmer brushing rooted dirt: " + brush);
        Map<String, Float> byCrook = new java.util.TreeMap<>();
        for (var result : crook.getAsJsonArray("results")) {
            byCrook.put(result.getAsJsonObject().getAsJsonObject("item").get("id").getAsString(),
                    result.getAsJsonObject().get("chance").getAsFloat());
        }
        Map<String, Float> byBrush = new java.util.TreeMap<>();
        for (var result : brush.getAsJsonArray("output_items")) {
            byBrush.put(result.getAsJsonObject().getAsJsonObject("item").get("id").getAsString(),
                    result.getAsJsonObject().get("chance").getAsFloat());
        }
        context.assertTrue(byCrook.keySet().equals(grass) && byBrush.keySet().equals(grass), "the crook gives "
                + byCrook.keySet() + " and the brush " + byBrush.keySet() + ", where the tall grass hides " + grass);
        for (String seeds : grass) {
            float hand = byCrook.get(seeds);
            float brushed = byBrush.get(seeds);
            context.assertTrue(hand >= 0.02F && hand <= 0.03F && brushed > 0.0F && brushed < hand,
                    seeds + " comes from the crook at " + hand + " and the brush at " + brushed
                            + ": the crook should give 2 to 3 in 100, the brush less");
        }
        context.succeed();
    }

    /**
     * Each small hook into another mod holds what it is for, read from the tags as the game loaded them and from the
     * files we ship: hemp flour under the plural flour tag the newer mods read; every hemp seed for Deep Aether's quail;
     * toasted seed as Starcatcher's bait, with a worm's bite; only the field-only strains kept out of Industrial
     * Foregoing's simulated bed; the hemp bale guarded in a Thief village; the thirteen Iron Furnaces furnaces as
     * heat, none required; four hemp seeds pressed for oil at better than any seed and worse than a peanut; and a
     * retted stalk ground in Immersive Engineering's crusher and the SAG Mill to six fibre and a half, in Actually
     * Additions' Crusher, which gives two things at most, to six, and in each of them to one piece of hurds.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everySmallHookForAnotherModHoldsOurs(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        if (!ModItems.HEMP_FLOUR.builtInRegistryHolder().is(ModTags.Conventional.FLOURS_PLURAL)) {
            findings.put("c:flours", "has no hemp flour");
        }
        var quail = ModTags.OtherMods.BIRD_FOODS.stream()
                .filter(tag -> tag.location().getNamespace().equals("deep_aether")).findFirst().orElseThrow();
        Set<net.minecraft.world.item.Item> fieldOnly = Set.of(ModItems.WHITE_WIDOW_SEEDS, ModItems.MAUI_WOWIE_SEEDS);
        for (ModCrops.Crop crop : ModCrops.ALL) {
            var seeds = crop.seeds().builtInRegistryHolder();
            if (!seeds.is(quail)) {
                findings.put("deep_aether:quail_food", "has no " + seeds.getRegisteredName());
            }
            if (seeds.is(ModTags.OtherMods.HYDROPONIC_SIMULATION_BLACKLIST) != fieldOnly.contains(crop.seeds())) {
                findings.put("industrialforegoing:hydroponic_simulation_blacklist " + seeds.getRegisteredName(),
                        fieldOnly.contains(crop.seeds()) ? "a field-only strain is missing" : "a strain pots grow is in");
            }
        }
        if (!ModItems.TOASTED_HEMP_SEEDS.builtInRegistryHolder().is(ModTags.OtherMods.STARCATCHER_BAITS)) {
            findings.put("starcatcher:baits", "has no toasted hemp seeds");
        }
        if (!ModBlocks.HEMP_BALE.defaultBlockState().is(ModTags.OtherMods.THIEF_PROTECTED)) {
            findings.put("thief:break_protected/light", "has no hemp bale");
        }

        Map<String, Path> files = Sweep.modFiles();
        Set<String> furnaces = new TreeSet<>();
        for (JsonElement entry : Sweep.json(files.get("data/hempdustry/tags/block/heat_sources.json")).getAsJsonObject()
                .getAsJsonArray("values")) {
            if (entry.isJsonObject() && entry.getAsJsonObject().get("id").getAsString().startsWith("ironfurnaces:")) {
                if (entry.getAsJsonObject().get("required").getAsBoolean()) {
                    findings.put("heat_sources " + entry, "an Iron Furnaces block is required");
                }
                furnaces.add(entry.getAsJsonObject().get("id").getAsString());
            }
        }
        if (furnaces.size() != 13) {
            findings.put("heat_sources", "holds " + furnaces.size() + " Iron Furnaces furnaces, not 13: " + furnaces);
        }
        // The other mods' burners, heaters and hot blocks: each optional, so a pack without the mod still loads the tag
        // whole, and lava and fire stay in.
        for (String tag : new String[] {"heat_sources", "not_grow_lights"}) {
            int others = 0;
            boolean lava = false;
            for (JsonElement entry : Sweep.json(files.get("data/hempdustry/tags/block/" + tag + ".json")).getAsJsonObject()
                    .getAsJsonArray("values")) {
                String id = entry.isJsonObject() ? entry.getAsJsonObject().get("id").getAsString() : entry.getAsString();
                lava |= id.equals("minecraft:lava");
                String namespace = id.substring(id.startsWith("#") ? 1 : 0, id.indexOf(':'));
                if (namespace.equals("minecraft") || namespace.equals(Hempdustry.MOD_ID)) {
                    continue;
                }
                others++;
                if (!entry.isJsonObject() || entry.getAsJsonObject().get("required").getAsBoolean()) {
                    findings.put(tag + " " + id, "another mod's block is required: a pack without the mod drops the tag");
                }
            }
            if (!lava) {
                findings.put(tag, "has lost minecraft:lava");
            }
            if (others < 30) {
                findings.put(tag, "holds " + others + " other mods' blocks, fewer than the 30 read off ATM10");
            }
        }

        JsonObject oil = Sweep.json(files.get(
                "data/hempdustry/recipe/compat/hearthandharvest/stomping/cooking_oil_from_hemp_seeds.json")).getAsJsonObject();
        float perSeed = oil.getAsJsonObject("result_fluid").get("amount").getAsFloat()
                / oil.getAsJsonArray("ingredients").size();
        // Hearth and Harvest's own: any eight seeds give 125 mB, four peanuts 500.
        if (perSeed <= 125.0F / 8 || perSeed >= 500.0F / 4) {
            findings.put("hearthandharvest stomping", perSeed + " mB a seed, where any seed gives 15.6 and a peanut 125");
        }
        // Its basin tries the recipe taking the most items first and takes extra items; of two the same size, the
        // recipe manager's hash order picks. Ours must take more than its eight any-seeds, or that one runs instead.
        int seeds = oil.getAsJsonArray("ingredients").size();
        if (seeds <= 8) {
            findings.put("hearthandharvest stomping size", seeds + " hemp seeds, which the basin's own 8 any-seed recipe"
                    + " beats or ties once 8 are in");
        }

        JsonObject ie = Sweep.json(files.get("data/hempdustry/recipe/compat/immersiveengineering/crusher/hemp_fiber.json"))
                .getAsJsonObject();
        float crushed = ie.getAsJsonObject("result").get("count").getAsFloat();
        float crushedHurds = 0;
        for (JsonElement secondary : ie.getAsJsonArray("secondaries")) {
            float chance = secondary.getAsJsonObject().get("chance").getAsFloat();
            if (secondary.getAsJsonObject().getAsJsonObject("output").get("item").getAsString().equals("hempdustry:hemp_hurds")) {
                crushedHurds += chance;
            } else {
                crushed += chance;
            }
        }
        if (crushed != 6.5F || crushedHurds != 1) {
            findings.put("immersiveengineering crusher", "gives " + crushed + " fibre and " + crushedHurds + " hurds, not 6.5 and 1");
        }
        Map<String, String[]> grinders = Map.of(
                "data/hempdustry/recipe/compat/enderio/sag_milling/hemp_fiber.json", new String[] {"input", "outputs", "item"},
                "data/hempdustry/recipe/compat/actuallyadditions/crushing/hemp_fiber.json",
                new String[] {"ingredient", "result", "result"});
        for (Map.Entry<String, String[]> grinder : grinders.entrySet()) {
            JsonObject recipe = Sweep.json(files.get(grinder.getKey())).getAsJsonObject();
            String[] keys = grinder.getValue();
            float fibre = 0;
            float hurds = 0;
            for (JsonElement output : recipe.getAsJsonArray(keys[1])) {
                JsonObject stack = output.getAsJsonObject().getAsJsonObject(keys[2]);
                float chance = output.getAsJsonObject().has("chance")
                        ? output.getAsJsonObject().get("chance").getAsFloat() : 1.0F;
                if (stack.get("id").getAsString().equals("hempdustry:hemp_fiber")) {
                    fibre += chance * stack.get("count").getAsFloat();
                } else if (stack.get("id").getAsString().equals("hempdustry:hemp_hurds")) {
                    hurds += chance * stack.get("count").getAsFloat();
                }
            }
            boolean twoAtMost = grinder.getKey().contains("actuallyadditions");
            if (twoAtMost && recipe.getAsJsonArray(keys[1]).size() > 2) {
                findings.put(grinder.getKey() + " results", "more than two: the Crusher refuses the whole recipe");
            }
            float wanted = twoAtMost ? 6 : crushed;
            if (!recipe.getAsJsonObject(keys[0]).get("item").getAsString().equals("hempdustry:retted_hemp_stem")
                    || fibre != wanted || hurds != 1) {
                findings.put(grinder.getKey(), "grinds " + recipe.getAsJsonObject(keys[0]) + " to " + fibre
                        + " fibre and " + hurds + " hurds, not a retted stem to " + wanted + " and 1");
            }
        }

        JsonObject bait = Sweep.json(files.get(
                "resourcepacks/starcatcher_bait/data/starcatcher/data_maps/item/modifiers.json")).getAsJsonObject()
                .getAsJsonObject("values");
        if (!bait.has("hempdustry:toasted_hemp_seeds") || !bait.getAsJsonArray("hempdustry:toasted_hemp_seeds").get(0)
                .getAsJsonObject().get("type").getAsString().equals("starcatcher:adjust_lure_time")) {
            findings.put("starcatcher data map", "toasted hemp seed has no lure time: " + bait);
        }
        // Another mod's data map is read by type, and NeoForge warns of a file whose type nobody registered before
        // reading any condition in it: such a file goes in a pack added only beside its mod, never in the mod's data.
        for (String path : files.keySet()) {
            if (path.startsWith("data/") && path.contains("/data_maps/") && !path.startsWith("data/hempdustry/")
                    && !path.startsWith("data/neoforge/") && !path.startsWith("data/minecraft/")) {
                findings.put(path, "a data map of another mod in our own data: warned of wherever that mod is missing");
            }
        }
        context.assertTrue(findings.isEmpty(), "a hook into another mod does not hold: " + findings);
        context.succeed();
    }

    /** What one loader's conditions do with a file: wait for the mod, turn it off, or something else. */
    private enum Gate { WAITS, OFF, OTHER }

    private static Gate neoForgeGate(JsonElement conditions, String mod) {
        if (conditions == null || !conditions.isJsonArray()) {
            return Gate.OTHER;
        }
        for (JsonElement condition : conditions.getAsJsonArray()) {
            JsonObject c = condition.getAsJsonObject();
            String type = c.has("type") ? c.get("type").getAsString() : "";
            if (type.equals("neoforge:mod_loaded") && c.has("modid") && c.get("modid").getAsString().equals(mod)) {
                return Gate.WAITS;
            }
            if (type.equals("neoforge:false")) {
                return Gate.OFF;
            }
        }
        return Gate.OTHER;
    }

    private static Gate fabricGate(JsonElement conditions, String mod) {
        if (conditions == null || !conditions.isJsonArray()) {
            return Gate.OTHER;
        }
        for (JsonElement condition : conditions.getAsJsonArray()) {
            JsonObject c = condition.getAsJsonObject();
            String type = c.has("condition") ? c.get("condition").getAsString() : "";
            if (type.equals("fabric:all_mods_loaded") && c.has("values")
                    && c.getAsJsonArray("values").toString().contains("\"" + mod + "\"")) {
                return Gate.WAITS;
            }
            JsonObject inner = c.has("value") && c.get("value").isJsonObject() ? c.getAsJsonObject("value") : null;
            if (type.equals("fabric:not") && inner != null && inner.has("condition")
                    && inner.get("condition").getAsString().equals("fabric:true")) {
                return Gate.OFF;
            }
        }
        return Gate.OTHER;
    }

    /** A recipe's type, ingredients and results: what a file written once per loader must share with its twin. */
    private static String twinKey(JsonObject recipe) {
        StringBuilder key = new StringBuilder();
        for (String field : List.of("type", "ingredients", "ingredient", "result", "results")) {
            key.append(field).append('=').append(recipe.get(field)).append(';');
        }
        return key.toString();
    }

    /** The fields KubeJS 2101.7's schema loader reads at the top of a schema; it passes over any other without a word. */
    private static final Set<String> KUBEJS_SCHEMA_FIELDS = Set.of("parent", "override_type", "recipe_factory", "keys",
            "constructors", "functions", "override_keys", "hidden", "mappings", "unique", "post_processors", "merge");
    /** ...and in each key: a misspelt one ({@code alwaysWrite} for {@code always_write}) is passed over the same way. */
    private static final Set<String> KUBEJS_KEY_FIELDS = Set.of("name", "role", "type", "optional", "default_optional",
            "alternative_names", "excluded", "function_names", "always_write");
    private static final Set<String> KUBEJS_ROLES = Set.of("input", "output", "other");
    /** The component types KubeJS 2101.7 registers; a schema naming another fails to load. */
    private static final Set<String> KUBEJS_COMPONENTS = Set.of("biome_tag", "block", "block_state", "block_state_string",
            "block_tag", "boolean", "character", "cooking_book_category", "crafting_book_category", "custom_object",
            "dimension_resource_key", "double", "either", "entity_type_tag", "enum", "filtered_item_stack",
            "flat_sized_fluid_ingredient", "flat_sized_ingredient", "float", "fluid_ingredient", "fluid_stack", "fluid_tag",
            "hashed_biome_tag", "hashed_block_tag", "hashed_entity_type_tag", "hashed_fluid_tag", "hashed_item_tag", "hours",
            "id", "ignore", "ingredient", "int", "item_stack", "item_tag", "list", "long", "loot_table_resource_key", "map",
            "minutes", "nested_recipe", "nested_sized_fluid_ingredient", "non_negative_double", "non_negative_float",
            "non_negative_int", "non_negative_long", "optional_block", "optional_block_state", "optional_block_state_string",
            "optional_flat_sized_fluid_ingredient", "optional_flat_sized_ingredient", "optional_fluid_ingredient",
            "optional_fluid_stack", "optional_ingredient", "optional_item_stack", "optional_nested_sized_fluid_ingredient",
            "optional_sized_ingredient", "optional_string", "pattern", "positive_double", "positive_float", "positive_int",
            "positive_long", "registry_element", "resource_key", "seconds", "sized_ingredient", "string", "tag", "ticks");

    /**
     * Every recipe type of ours with fields has a KubeJS schema, and the schema names exactly the fields its
     * recipes are written with: without one a pack's scripts cannot rewrite our recipes, and a schema that
     * misses a field the format later gains would drop it from every recipe a script touches. A schema made
     * from vanilla's grid schemas names its parent instead.
     *
     * <p>The schema is also held to what KubeJS does with it, read through each of our recipes' own codec. KubeJS
     * reads a key left out of a script's recipe as its {@code optional} value and leaves it out of the JSON it
     * writes; so that value has to make the same recipe as leaving the key out, and a key whose absence means
     * something of its own (a Sifting Box rate with no resin step) is {@code default_optional}, which holds no
     * value. A key a recipe can do without is optional in the schema, or a script cannot make that recipe (KubeJS
     * has no constructor without it). And every field is one the loader reads, every component one it knows, every
     * enum one it can find, and the names it writes are the ones our codec reads.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyRecipeTypeOfOursHasAKubeJsSchema(GameTestHelper context) {
        Map<String, Set<String>> fields = new TreeMap<>();
        Map<String, List<JsonObject>> recipes = new TreeMap<>();
        Map<String, JsonObject> schemas = new TreeMap<>();
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            String path = file.getKey();
            if (path.startsWith("data/" + Hempdustry.MOD_ID + "/kubejs/recipe_schema/") && path.endsWith(".json")) {
                String type = path.substring(path.lastIndexOf('/') + 1, path.length() - ".json".length());
                schemas.put(Hempdustry.MOD_ID + ":" + type, Sweep.json(file.getValue()).getAsJsonObject());
            } else if (path.startsWith("data/") && path.contains("/recipe/") && path.endsWith(".json")) {
                JsonObject recipe = Sweep.json(file.getValue()).getAsJsonObject();
                String type = recipe.has("type") ? recipe.get("type").getAsString() : "";
                if (type.startsWith(Hempdustry.MOD_ID + ":")) {
                    Set<String> keys = fields.computeIfAbsent(type, t -> new TreeSet<>());
                    recipe.keySet().stream().filter(k -> !k.equals("type") && !k.contains("conditions")).forEach(keys::add);
                    recipes.computeIfAbsent(type, t -> new ArrayList<>()).add(recipe);
                }
            }
        }
        Map<String, String> findings = new TreeMap<>();
        for (Map.Entry<String, Set<String>> type : fields.entrySet()) {
            if (type.getValue().isEmpty() || type.getValue().equals(Set.of("category"))) {
                continue; // a special recipe with nothing to rewrite (packing)
            }
            JsonObject schema = schemas.get(type.getKey());
            if (schema == null) {
                findings.put(type.getKey(), "no kubejs/recipe_schema file, though its recipes have " + type.getValue());
                continue;
            }
            if (!schema.has("keys")) {
                String parent = schema.has("parent") ? schema.get("parent").getAsString() : "";
                if (!parent.equals("minecraft:shaped") && !parent.equals("minecraft:shapeless")) {
                    findings.put(type.getKey(), "a schema with neither keys nor a vanilla grid parent: " + schema);
                }
                continue;
            }
            Set<String> named = new TreeSet<>();
            schema.getAsJsonArray("keys").forEach(k -> named.add(k.getAsJsonObject().get("name").getAsString()));
            named.removeIf(k -> k.startsWith("kubejs:") || k.equals("show_notification"));
            if (!named.containsAll(type.getValue())) {
                Set<String> missing = new TreeSet<>(type.getValue());
                missing.removeAll(named);
                findings.put(type.getKey(), "the schema does not name " + missing);
            }
        }
        Sweep.atLeast(context, "recipe types of ours", fields.size(), 7);
        Sweep.report(context, "every recipe type of ours has a KubeJS schema naming its fields", findings, Map.of());

        Map<String, String> unread = new TreeMap<>();
        Map<String, String> wrong = new TreeMap<>();
        RegistryOps<JsonElement> ops = context.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        int keysRead = 0;
        int recipesRead = 0;
        for (Map.Entry<String, JsonObject> entry : schemas.entrySet()) {
            String type = entry.getKey();
            JsonObject schema = entry.getValue();
            for (String field : schema.keySet()) {
                if (!KUBEJS_SCHEMA_FIELDS.contains(field)) {
                    unread.put(type + " " + field, "a field the schema loader does not read");
                }
            }
            if (!schema.has("keys")) {
                continue;
            }
            List<JsonObject> keys = new ArrayList<>();
            schema.getAsJsonArray("keys").forEach(k -> keys.add(k.getAsJsonObject()));
            for (JsonObject key : keys) {
                String name = type + " " + key.get("name").getAsString();
                keysRead++;
                for (String field : key.keySet()) {
                    if (!KUBEJS_KEY_FIELDS.contains(field)) {
                        unread.put(name + " " + field, "a key field the schema loader does not read");
                    }
                }
                if (key.has("role") && !KUBEJS_ROLES.contains(key.get("role").getAsString())) {
                    wrong.put(name, "role " + key.get("role") + " is none of " + KUBEJS_ROLES);
                }
                if (key.has("optional") && key.has("default_optional")) {
                    wrong.put(name, "both optional and default_optional: the loader takes default_optional and drops the value");
                }
                checkComponent(key.get("type"), name, wrong);
            }
            RecipeSerializer<?> serializer = BuiltInRegistries.RECIPE_SERIALIZER.get(ResourceLocation.parse(type));
            if (serializer == null) {
                wrong.put(type, "a schema for a recipe type nobody registers");
                continue;
            }
            for (JsonObject recipe : recipes.getOrDefault(type, List.of())) {
                Optional<JsonElement> whole = roundTrip(serializer, ops, recipe);
                if (whole.isEmpty()) {
                    continue; // names another mod's item, not here
                }
                recipesRead++;
                for (JsonObject key : keys) {
                    String field = key.get("name").getAsString();
                    if (field.startsWith("kubejs:")) {
                        continue;
                    }
                    String name = type + " " + field;
                    JsonObject without = recipe.deepCopy();
                    without.remove(field);
                    Optional<JsonElement> leftOut = roundTrip(serializer, ops, without);
                    boolean optional = key.has("optional") || key.has("default_optional");
                    if (optional && leftOut.isEmpty()) {
                        wrong.put(name, "optional in the schema, but a recipe without it does not load");
                    } else if (!optional && recipe.has(field) && leftOut.isPresent()) {
                        wrong.put(name, "a recipe loads without it, but the schema makes a script give it"
                                + " (default_optional, if leaving it out means something of its own)");
                    } else if (key.has("optional") && leftOut.isPresent()) {
                        JsonObject withDefault = without.deepCopy();
                        withDefault.add(field, key.get("optional"));
                        Optional<JsonElement> asDefault = roundTrip(serializer, ops, withDefault);
                        if (!asDefault.equals(leftOut)) {
                            wrong.put(name, "KubeJS reads it left out as " + key.get("optional") + ", but that makes "
                                    + asDefault.map(JsonElement::toString).orElse("no recipe") + " where leaving it out makes "
                                    + leftOut.get() + " (default_optional holds no value)");
                        }
                    }
                }
            }
        }
        Sweep.atLeast(context, "schema keys", keysRead, 30);
        Sweep.atLeast(context, "recipes of ours read through their codec", recipesRead, 35);
        // Both grid schemas were copied from KubeJS's own minecraft:shaped and minecraft:shapeless, which carry
        // the same "factory": the loader reads "recipe_factory", so it is inert in theirs as in ours, and a recipe
        // made by a script loads without it.
        Map<String, String> held = new TreeMap<>(unread);
        held.putAll(wrong);
        Sweep.report(context, "every KubeJS schema of ours is read by its loader as our codecs read the recipe", held, Map.of(
                "hempdustry:infused_shaped factory", "inert, as in KubeJS's own minecraft:shaped schema",
                "hempdustry:infused_shapeless factory", "inert, as in KubeJS's own minecraft:shapeless schema"));
        context.succeed();
    }

    /** {@code json} read through {@code serializer}'s codec and written back, or empty if it does not read. */
    private static <T extends net.minecraft.world.item.crafting.Recipe<?>> Optional<JsonElement> roundTrip(
            RecipeSerializer<T> serializer, RegistryOps<JsonElement> ops, JsonObject json) {
        return serializer.codec().codec().parse(ops, json).result()
                .flatMap(recipe -> serializer.codec().codec().encodeStart(ops, recipe).result());
    }

    /**
     * A schema key's component type: one KubeJS registers, the same for the components it is made of, and an
     * {@code enum} one names a class KubeJS can find whose constants it can write. KubeJS matches an enum value to
     * a constant's name, ignoring case, and writes it lowercase; our codecs read the serialized name, so the two
     * must be the same word.
     */
    private static void checkComponent(JsonElement type, String name, Map<String, String> wrong) {
        if (type == null) {
            wrong.put(name, "no type");
            return;
        }
        String id = type.isJsonObject() ? type.getAsJsonObject().get("type").getAsString() : type.getAsString();
        String path = id.startsWith("kubejs:") ? id.substring("kubejs:".length()) : id;
        if (!KUBEJS_COMPONENTS.contains(path)) {
            wrong.put(name, "component " + id + " is not one KubeJS registers");
            return;
        }
        if (!type.isJsonObject()) {
            return;
        }
        JsonObject object = type.getAsJsonObject();
        for (String part : List.of("component", "key", "spread")) {
            if (object.has(part)) {
                checkComponent(object.get(part), name, wrong);
            }
        }
        if (path.equals("enum")) {
            String className = object.has("enum") ? object.get("enum").getAsString() : "";
            try {
                Class<?> enumClass = Class.forName(className);
                if (!enumClass.isEnum() || !StringRepresentable.class.isAssignableFrom(enumClass)) {
                    wrong.put(name, className + " is not an enum our codecs can read by name");
                    return;
                }
                for (Object constant : enumClass.getEnumConstants()) {
                    String serialized = ((StringRepresentable) constant).getSerializedName();
                    if (!((Enum<?>) constant).name().toLowerCase(java.util.Locale.ROOT).equals(serialized)) {
                        wrong.put(name, className + "." + constant + " is written \"" + serialized
                                + "\", which KubeJS would not write for it");
                    }
                }
            } catch (ClassNotFoundException e) {
                wrong.put(name, "names enum " + className + ", which is no class here");
            }
        }
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void growingAsksTheLoaderAndTellsIt(GameTestHelper context) {
        TestPlatform.CropGrowthProbe probe = TestPlatform.INSTANCE.cropGrowthProbe();
        if (probe == null) {
            context.succeed(); // no crop-growth events on this loader
            return;
        }
        context.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        context.setBlock(CROP.east(), Blocks.GLOWSTONE);
        context.setBlock(CROP, Defoliation.unworked(ModBlocks.INDICA_CROP.defaultBlockState()));
        // Lit next tick, once the light engine has run.
        context.runAfterDelay(5, () -> {
            ServerLevel world = context.getLevel();
            BlockPos pos = context.absolutePos(CROP);
            try {
                for (Block block : List.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP)) {
                    String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
                    world.setBlock(pos, Defoliation.unworked(block.defaultBlockState()), Block.UPDATE_ALL);

                    probe.watch(pos, true);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int held = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> heldHeard = probe.take();
                    context.assertTrue(held == 0, name + " grew to " + held + " although the loader's listener said not to");
                    context.assertTrue(heldHeard.equals(List.of("PRE")), name + " held back, heard " + heldHeard
                            + ", expected [PRE]");

                    probe.watch(pos, false);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int grown = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> grownHeard = probe.take();
                    context.assertTrue(grown == 1, name + " did not grow on a landed roll: age " + grown);
                    context.assertTrue(grownHeard.equals(List.of("PRE", "POST")), name + " grew, heard " + grownHeard
                            + ", expected [PRE, POST]");
                }
            } finally {
                probe.stop();
            }
            context.succeed();
        });
    }

    /**
     * A plant held back by its headroom still rolls, and the loader is asked each time, as vanilla's crops ask
     * it; but it is told the plant grew only when the age really moved. A listener paid per growth (Ars
     * Nouveau's Agronomic Sourcelink) was paid for every roll of a roofed seedling that never grew.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aPlantWithNoRoomToGrowTellsNobodyItGrew(GameTestHelper context) {
        TestPlatform.CropGrowthProbe probe = TestPlatform.INSTANCE.cropGrowthProbe();
        if (probe == null) {
            context.succeed(); // no crop-growth events on this loader
            return;
        }
        context.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        context.setBlock(CROP.east(), Blocks.GLOWSTONE);
        // The last age that fits in one block: the next one needs the block above.
        Map<Block, Integer> lastLone = Map.of(
                ModBlocks.INDICA_CROP, IndicaCropBlock.DOUBLE_BLOCK_AGE - 1,
                ModBlocks.SATIVA_CROP, SativaCropBlock.TWO_TALL_AGE - 1);
        context.runAfterDelay(5, () -> {
            ServerLevel world = context.getLevel();
            BlockPos pos = context.absolutePos(CROP);
            try {
                for (Block block : List.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP)) {
                    String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
                    int age = lastLone.get(block);
                    world.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    world.setBlock(pos.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                    world.setBlock(pos, Defoliation.unworked(block.defaultBlockState())
                            .setValue(BlockStateProperties.AGE_7, age), Block.UPDATE_ALL);

                    probe.watch(pos, false);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int held = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> heldHeard = probe.take();
                    context.assertTrue(held == age, name + " grew to " + held + " under a roof");
                    context.assertTrue(heldHeard.equals(List.of("PRE")), name + " roofed at age " + age + ", heard "
                            + heldHeard + ", expected [PRE]");

                    world.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    probe.watch(pos, false);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int grown = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> grownHeard = probe.take();
                    context.assertTrue(grown == age + 1, name + " did not grow once the roof was gone: age " + grown);
                    context.assertTrue(grownHeard.equals(List.of("PRE", "POST")), name + " grew, heard " + grownHeard
                            + ", expected [PRE, POST]");
                }
            } finally {
                probe.stop();
            }
            context.succeed();
        });
    }

    /**
     * Every crop of ours asks the loader before a random tick grows it and tells it once it has, as vanilla's
     * crops do on NeoForge ({@code CropGrowEvent.Pre} and {@code .Post}): a season mod's veto holds it back and a
     * growth accelerator or a Source link hears it grow. Ruderalis grew by a roll of its own and asked nobody.
     * Each crop is planted on the first soil it stands on, lit, and ticked with every roll landing, once while
     * the listener says no and once while it says yes; a crop that cannot grow in a test room (a Nether or a
     * canopy plant) is not seen, and the sweep says how many it saw.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyCropAsksTheLoaderBeforeItGrows(GameTestHelper context) {
        TestPlatform.CropGrowthProbe probe = TestPlatform.INSTANCE.cropGrowthProbe();
        if (probe == null) {
            context.succeed(); // no crop-growth events on this loader
            return;
        }
        List<BlockState> soils = List.of(
                Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE),
                Blocks.DIRT.defaultBlockState(), Blocks.SAND.defaultBlockState(), Blocks.END_STONE.defaultBlockState(),
                Blocks.SOUL_SOIL.defaultBlockState(), Blocks.NETHERRACK.defaultBlockState(),
                Blocks.WARPED_NYLIUM.defaultBlockState(), Blocks.CRIMSON_NYLIUM.defaultBlockState());
        context.setBlock(CROP.east(), Blocks.GLOWSTONE);
        // Lit once the light engine has run.
        context.runAfterDelay(5, () -> {
            ServerLevel world = context.getLevel();
            BlockPos soil = context.absolutePos(SOIL);
            BlockPos pos = context.absolutePos(CROP);
            Map<String, String> findings = new TreeMap<>();
            int crops = 0;
            int seen = 0;
            try {
                for (Block block : BuiltInRegistries.BLOCK) {
                    if (!(block instanceof CropBlock) || !Sweep.ours(BuiltInRegistries.BLOCK.getKey(block))) {
                        continue;
                    }
                    crops++;
                    String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
                    BlockState seedling = block.defaultBlockState();
                    if (seedling.hasProperty(Defoliation.TRIMMED_EARLY)) {
                        seedling = Defoliation.unworked(seedling);
                    }
                    BlockState stood = null;
                    for (BlockState ground : soils) {
                        plant(world, soil, pos, ground, seedling);
                        if (world.getBlockState(pos).is(block) && seedling.canSurvive(world, pos)) {
                            stood = ground;
                            break;
                        }
                    }
                    if (stood == null) {
                        continue; // stands on none of the soils here
                    }

                    probe.watch(pos, true);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int held = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> heldHeard = probe.take();
                    if (held != 0) {
                        findings.put(name, "grew to " + held + " although the loader's listener said not to (heard "
                                + heldHeard + ")");
                        continue;
                    }

                    plant(world, soil, pos, stood, seedling);
                    probe.watch(pos, false);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int grown = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> grownHeard = probe.take();
                    if (grown != 0) {
                        seen++;
                        if (!grownHeard.equals(List.of("PRE", "POST"))) {
                            findings.put(name, "grew to " + grown + " and the loader heard " + grownHeard
                                    + ", not [PRE, POST]");
                        } else if (!heldHeard.equals(List.of("PRE"))) {
                            findings.put(name, "held back, the loader heard " + heldHeard + ", not [PRE]");
                        }
                    } else if (grownHeard.contains("POST")) {
                        findings.put(name, "did not grow, yet the loader heard " + grownHeard);
                    }
                }
            } finally {
                probe.stop();
            }
            Sweep.atLeast(context, "crops of ours", crops, 10);
            Sweep.atLeast(context, "crops grown in a test room", seen, 6);
            Sweep.report(context, "Every crop asks the loader before it grows", findings, Map.of());
            context.succeed();
        });
    }

    /**
     * Other mods' harvesters ask a ripe root for its drops and then take it away, and not all of them hand the
     * loot its block entity: Actually Additions' Farmer asks with none (as vanilla's {@code Block.dropResources(state,
     * level, pos)} does), Ender IO's Farming Station passes its own. The plant's record is still on the root when
     * they ask, so every bud of such a harvest carries the plant's band and resin, as a player's harvest does,
     * for every crop of ours that grows buds.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aHarvesterThatAsksForDropsKeepsThePlantsGenetics(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(CROP);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (ModCrops.Crop crop : ModCrops.ALL) {
            if (crop.buds().isEmpty()) {
                continue;
            }
            BlockState root = ripeRoot(crop.crop());
            String id = BuiltInRegistries.BLOCK.getKey(crop.crop()).toString();
            if (root == null) {
                findings.put(id, "no ripe root state");
                continue;
            }
            seen++;
            Map<String, java.util.function.Supplier<List<ItemStack>>> asks = new java.util.LinkedHashMap<>();
            asks.put("no block entity, as Actually Additions' Farmer asks", () -> root.getDrops(
                    new net.minecraft.world.level.storage.loot.LootParams.Builder(world)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                                    net.minecraft.world.phys.Vec3.atCenterOf(pos))
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL,
                                    ItemStack.EMPTY)));
            asks.put("the machine's own block entity, as Ender IO's Farming Station asks", () -> Block.getDrops(root, world,
                    pos, new net.minecraft.world.level.block.entity.FurnaceBlockEntity(pos.east(), Blocks.FURNACE.defaultBlockState())));
            asks.put("vanilla's dropResources without a block entity", () -> Block.getDrops(root, world, pos, null));
            for (Map.Entry<String, java.util.function.Supplier<List<ItemStack>>> ask : asks.entrySet()) {
                int buds = 0;
                for (int harvest = 0; harvest < 6 && buds == 0; harvest++) {
                    world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    world.setBlock(pos, root, Block.UPDATE_CLIENTS);
                    if (!(world.getBlockEntity(pos) instanceof com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity record)) {
                        findings.put(id, "its ripe root keeps no plant record");
                        break;
                    }
                    record.setBand(PotencyBand.EXTRA_HIGH);
                    record.setResin(ResinStep.VERY_RICH);
                    for (ItemStack stack : ask.getValue().get()) {
                        if (!stack.is(crop.buds().get())) {
                            continue;
                        }
                        buds++;
                        if (PotencyBand.of(stack) != PotencyBand.EXTRA_HIGH || ResinStep.of(stack) != ResinStep.VERY_RICH) {
                            findings.put(id + " (" + ask.getKey() + ")", "an extra-high, very rich plant's buds came out "
                                    + PotencyBand.of(stack) + ", " + ResinStep.of(stack) + ": " + stack.getComponentsPatch());
                        }
                    }
                }
                if (buds == 0 && !findings.containsKey(id)) {
                    findings.put(id + " (" + ask.getKey() + ")", "no buds in six harvests of a ripe root");
                }
            }
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        Sweep.atLeast(context, "crops of ours that grow buds", seen, 10);
        Sweep.report(context, "a harvester's drops keep the plant's genetics", findings, Map.of());
        context.succeed();
    }

    /** {@code crop}'s root at its last age, with nothing worked on it, or {@code null}. */
    private static BlockState ripeRoot(Block crop) {
        BlockState plain = crop.defaultBlockState().hasProperty(Defoliation.TRIMMED_EARLY)
                ? Defoliation.unworked(crop.defaultBlockState()) : crop.defaultBlockState();
        BlockState best = null;
        int bestDiff = Integer.MAX_VALUE;
        for (BlockState state : crop.getStateDefinition().getPossibleStates()) {
            if (!(crop instanceof CropBlock grown) || !grown.isMaxAge(state) || !TallHemp.isRoot(state)) {
                continue;
            }
            int diff = 0;
            for (Property<?> property : state.getProperties()) {
                if (!state.getValue(property).equals(plain.getValue(property))) {
                    diff++;
                }
            }
            if (diff < bestDiff) {
                best = state;
                bestDiff = diff;
            }
        }
        return best;
    }

    /** Clears the column and plants {@code seedling} on {@code ground}. */
    private static void plant(ServerLevel world, BlockPos soil, BlockPos pos, BlockState ground, BlockState seedling) {
        for (int up = 4; up >= 0; up--) {
            world.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        world.setBlock(soil, ground, Block.UPDATE_ALL);
        world.setBlock(pos, seedling, Block.UPDATE_ALL);
    }

    /**
     * Every seed of ours in vanilla's {@code #villager_plantable_seeds} stands on farmland. A farmer villager
     * plants the block's default state on farmland without asking whether it survives there, so a seed that
     * cannot (Beldía, a sand plant) would pop off at the next update and be planted again, for ever.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everySeedAVillagerPlantsStandsOnFarmland(GameTestHelper context) {
        context.setBlock(SOIL, Blocks.FARMLAND);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.VILLAGER_PLANTABLE_SEEDS)) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(holder.value());
            if (!Sweep.ours(id)) {
                continue;
            }
            seen++;
            if (!(holder.value() instanceof BlockItem seed)) {
                findings.put(id.toString(), "not a block item, and a villager plants only those");
                continue;
            }
            BlockState planted = seed.getBlock().defaultBlockState();
            if (!planted.canSurvive(context.getLevel(), context.absolutePos(CROP))) {
                findings.put(id.toString(), "a villager plants it on farmland, where " + planted + " cannot stand");
            }
        }
        Sweep.atLeast(context, "seeds of ours that villagers plant", seen, 6);
        // And the other way: every crop of ours that stands on farmland is one a farmer plants.
        for (ModCrops.Crop crop : ModCrops.ALL) {
            if (crop.farmland() && !crop.seeds().builtInRegistryHolder().is(ItemTags.VILLAGER_PLANTABLE_SEEDS)) {
                findings.put(BuiltInRegistries.ITEM.getKey(crop.seeds()).toString(),
                        "its crop stands on farmland, but a farmer villager never plants it");
            }
        }
        Sweep.report(context, "every seed a villager plants stands on farmland, and every farmland seed is planted",
                findings, Map.of());
        context.succeed();
    }

    /**
     * Carry On lifts any block that keeps a block entity, with an empty sneaking hand, unless the block is in its
     * {@code carryon:block_blacklist} tag; it refuses only a block with a door's half. A three- or five-tall plant
     * keeps its record on the root, so its root came away from under its other blocks, genetics and all. Every
     * crop of ours is in the tag, which loads as nothing where Carry On is not installed.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void carryOnNeverLiftsAPlant(GameTestHelper context) {
        TagKey<Block> blacklist = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("carryon", "block_blacklist"));
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Sweep.ours(id) || !(block instanceof CropBlock)) {
                continue;
            }
            seen++;
            if (!block.defaultBlockState().is(blacklist)) {
                findings.put(id.toString(), "a crop, and not in #carryon:block_blacklist");
            }
        }
        Sweep.atLeast(context, "crops of ours", seen, 13);
        Sweep.report(context, "Carry On never lifts a plant of ours", findings, Map.of());
        context.succeed();
    }
    /**
     * In a game with Serene Seasons every hemp crop grows in spring, summer and autumn and rests in winter, as
     * hemp sown after the last frost does, except the four that grow all year: Ruderalis (it flowers by age, not by
     * the length of the day) and Warped Kush, Crimson Weed and Ender Haze (no seasons where they come from). Each
     * crop and its seed is under exactly one of the two rules, so a strain added and forgotten fails here; the
     * year-round four are named, so a crop moved between the rules by mistake fails too. Every crop is also one its
     * "break out of season" setting spares, so a plant there waits as in its "never grow" setting instead of going
     * whole, ripe or not. Every entry is optional.
     *
     * <p>Warped Kush, Crimson Weed and Echo OG are listed by their seeds alone: Serene Seasons holds every crop it
     * knows back in a biome of its {@code infertile_biomes}, or stops it in its stricter settings, and a pack that puts
     * the Nether and the Deep Dark there left the three with nowhere to grow well. Their blocks are in none of its season tags, nor in {@code #minecraft:crops},
     * which other mods read as the crops they may hold to rules of their own.
     *
     * <p>Run without Serene Seasons, so its own {@code year_round_crops} is not yet inside every season's tag.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyCropAndSeedKeepsItsSeasons(GameTestHelper context) {
        Set<String> yearRound = Set.of("ruderalis_crop", "warped_kush_crop", "crimson_crop", "ender_haze_crop");
        Set<String> barrenHome = Set.of("warped_kush_crop", "crimson_crop", "echo_og_crop");
        ResourceLocation winterId = ResourceLocation.fromNamespaceAndPath("sereneseasons", "winter_crops");
        TagKey<Block> winter = TagKey.create(Registries.BLOCK, winterId);
        TagKey<Item> winterSeeds = TagKey.create(Registries.ITEM, winterId);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!block.defaultBlockState().is(ModTags.Blocks.HEMP_CROPS)) {
                continue;
            }
            seen++;
            Item seed = block.asItem();
            if (seed == Items.AIR) {
                findings.put(id.toString(), "a hemp crop with no seed item");
                continue;
            }
            boolean allYear = yearRound.contains(id.getPath()) && Sweep.ours(id);
            boolean seedAlone = barrenHome.contains(id.getPath()) && Sweep.ours(id);
            List<String> wrong = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                TagKey<Block> season = ModTags.SereneSeasons.GROWING_SEASON.get(i);
                if (block.defaultBlockState().is(season) != (!allYear && !seedAlone)) wrong.add("#" + season.location());
                TagKey<Item> seeds = ModTags.SereneSeasons.GROWING_SEASON_SEEDS.get(i);
                if (seed.builtInRegistryHolder().is(seeds) == allYear) wrong.add("item #" + seeds.location());
            }
            if (block.defaultBlockState().is(ModTags.SereneSeasons.YEAR_ROUND) != (allYear && !seedAlone)) {
                wrong.add("#" + ModTags.SereneSeasons.YEAR_ROUND.location());
            }
            if (seed.builtInRegistryHolder().is(ModTags.SereneSeasons.YEAR_ROUND_SEEDS) != allYear) {
                wrong.add("item #" + ModTags.SereneSeasons.YEAR_ROUND_SEEDS.location());
            }
            if (!block.defaultBlockState().is(ModTags.SereneSeasons.UNBREAKABLE)) {
                wrong.add("not in #" + ModTags.SereneSeasons.UNBREAKABLE.location());
            }
            if (seedAlone && block.defaultBlockState().is(BlockTags.CROPS)) {
                wrong.add("#" + BlockTags.CROPS.location());
            }
            if (block.defaultBlockState().is(winter)) wrong.add("#" + winterId);
            if (seed.builtInRegistryHolder().is(winterSeeds)) wrong.add("item #" + winterId);
            if (!wrong.isEmpty()) {
                findings.put(id.toString(), (seedAlone ? "listed by its seed alone" : allYear ? "grows all year" : "rests in winter")
                        + ", wrong in " + wrong);
            }
        }
        // Every entry a pack loads without: Serene Seasons' tags in our jar are written as optional, one by one.
        int entries = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            if (!file.getKey().startsWith("data/sereneseasons/tags/") || !file.getKey().endsWith(".json")) {
                continue;
            }
            for (JsonElement entry : Sweep.json(file.getValue()).getAsJsonObject().getAsJsonArray("values")) {
                entries++;
                if (!entry.isJsonObject() || entry.getAsJsonObject().get("required").getAsBoolean()) {
                    findings.put(file.getKey() + " " + entry, "a required entry in another mod's tag");
                }
            }
        }
        Sweep.atLeast(context, "hemp crops", seen, 13);
        Sweep.atLeast(context, "entries in Serene Seasons' tags", entries, 40);
        Sweep.report(context, "every hemp crop and seed keeps the seasons of its kind", findings, Map.of());
        context.succeed();
    }

    /**
     * Every bud a recipe of ours for another mod's machine makes (a Botany Pot, the Garden Cloche, the Planting
     * Station) is the bud a harvest with no plant record gives: Mids, the Mid band, and the resin step its strain
     * sieves at with none written. Those machines grow no plant of ours, so there is no record to roll; and a bud
     * with nothing written on it reads Dank, which made a pot better than an untended field.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBudARecipeForAnotherModMakesIsARecordlessHarvests(GameTestHelper context) {
        HolderLookup.Provider registries = context.getLevel().registryAccess();
        RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            String path = file.getKey();
            if (!path.startsWith("data/") || !path.contains("/recipe/") || !path.endsWith(".json")) {
                continue;
            }
            JsonObject recipe = Sweep.json(file.getValue()).getAsJsonObject();
            String type = recipe.has("type") ? recipe.get("type").getAsString() : "";
            String mod = type.contains(":") ? type.substring(0, type.indexOf(':')) : "minecraft";
            if (mod.equals("minecraft") || mod.equals(Hempdustry.MOD_ID)) {
                continue;
            }
            List<JsonObject> stacks = new ArrayList<>();
            stacksIn(recipe, stacks);
            for (JsonObject written : stacks) {
                ResourceLocation id = ResourceLocation.tryParse(written.get("id").getAsString());
                Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                boolean bud = Strain.fromBuds(registries, item)
                        .filter(strain -> strain.value().wildFlower().isPresent())
                        .isPresent();
                if (!bud) {
                    continue;
                }
                seen++;
                String where = path + " -> " + id;
                Optional<ItemStack> made = ItemStack.CODEC.parse(ops, written).result();
                if (made.isEmpty()) {
                    findings.put(where, "the result does not read as an item stack: " + written);
                    continue;
                }
                ItemStack stack = made.get();
                ItemStack harvest = Tiers.stamp(new ItemStack(item, stack.getCount()), BudTier.MIDS);
                if (!ItemStack.isSameItemSameComponents(stack, harvest)) {
                    findings.put(where, "makes a " + BudTier.of(stack) + " bud of band " + PotencyBand.of(stack)
                            + ", resin " + ResinStep.of(stack) + " (" + stack.getComponentsPatch() + "), where a harvest"
                            + " with no record gives " + BudTier.of(harvest) + ", " + PotencyBand.of(harvest) + ", "
                            + ResinStep.of(harvest) + " (" + harvest.getComponentsPatch() + ")");
                }
            }
        }
        Sweep.atLeast(context, "buds made by recipes for other mods' machines", seen, 21);
        Sweep.report(context, "every bud a recipe for another mod makes is a harvest with no record", findings, Map.of());
        context.succeed();
    }

    /**
     * Every recipe of ours for another mod's machine that makes stamped matter (decarboxylated, washed or
     * scorched hemp, schwag, charas, a leaf) takes its stamped input of one chemotype only and writes that one
     * on what it makes. Another mod's machine gives the result as the file writes it, never assembled, so a
     * recipe taking every chemotype could only give one: Create's fan washed a CBD batch into THC.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyRecipeForAnotherModKeepsTheChemotype(GameTestHelper context) {
        HolderLookup.Provider registries = context.getLevel().registryAccess();
        RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
        String chemotypeType = ChemotypeIngredient.ID.toString();
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            String path = file.getKey();
            if (!path.startsWith("data/") || !path.contains("/recipe/") || !path.endsWith(".json")) {
                continue;
            }
            JsonObject recipe = Sweep.json(file.getValue()).getAsJsonObject();
            String type = recipe.has("type") ? recipe.get("type").getAsString() : "";
            String mod = type.contains(":") ? type.substring(0, type.indexOf(':')) : "minecraft";
            if (mod.equals("minecraft") || mod.equals(Hempdustry.MOD_ID)) {
                continue;
            }
            List<JsonObject> stamped = new ArrayList<>();
            for (JsonObject written : stacksOf(recipe)) {
                ResourceLocation id = ResourceLocation.tryParse(written.get("id").getAsString());
                if (id != null && StampedItem.isStamped(BuiltInRegistries.ITEM.get(id))) {
                    stamped.add(written);
                }
            }
            if (stamped.isEmpty()) {
                continue;
            }
            seen++;
            Set<Chemotype> taken = new TreeSet<>();
            boolean takesAny = false;
            for (JsonObject ingredient : ingredientsIn(recipe)) {
                boolean names = false;
                if (ingredient.has("item")) {
                    names = StampedItem.isStamped(BuiltInRegistries.ITEM.get(
                            ResourceLocation.parse(ingredient.get("item").getAsString())));
                } else if (ingredient.has("items")) {
                    for (JsonElement item : ingredient.getAsJsonArray("items")) {
                        names |= StampedItem.isStamped(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item.getAsString())));
                    }
                }
                if (!names) {
                    continue;
                }
                String kind = ingredient.has("type") ? ingredient.get("type").getAsString() : "";
                if (kind.equals(chemotypeType) && ingredient.has("chemotype")) {
                    taken.add(Chemotype.CODEC.parse(JsonOps.INSTANCE, ingredient.get("chemotype")).getOrThrow());
                } else {
                    takesAny = true;
                }
            }
            if (takesAny || taken.size() != 1) {
                findings.put(path, takesAny ? "takes stamped matter of every chemotype, so it can give only one"
                        : "takes no stamped matter of one chemotype, yet makes some: " + taken);
                continue;
            }
            Chemotype only = taken.iterator().next();
            for (JsonObject written : stamped) {
                Optional<ItemStack> made = ItemStack.CODEC.parse(ops, written).result();
                if (made.isEmpty()) {
                    findings.put(path, "the result does not read as an item stack: " + written);
                } else if (Chemotype.of(made.get()) != only) {
                    findings.put(path, "takes " + only.getSerializedName() + " and makes "
                            + Chemotype.of(made.get()).getSerializedName() + " " + written.get("id").getAsString());
                }
            }
        }
        Sweep.atLeast(context, "recipes for other mods' machines making stamped matter", seen, 5);
        Sweep.report(context, "every recipe for another mod keeps the chemotype", findings, Map.of());
        context.succeed();
    }

    /** The results a recipe writes: every item stack in it but its ingredients. */
    private static List<JsonObject> stacksOf(JsonObject recipe) {
        List<JsonObject> stacks = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : recipe.entrySet()) {
            if (!entry.getKey().contains("ingredient") && !entry.getKey().contains("input")) {
                stacksIn(entry.getValue(), stacks);
            }
        }
        return stacks;
    }

    /** Every ingredient object a recipe takes, under any key naming an ingredient or an input. */
    private static List<JsonObject> ingredientsIn(JsonObject recipe) {
        List<JsonObject> found = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : recipe.entrySet()) {
            if (entry.getKey().contains("ingredient") || entry.getKey().contains("input")) {
                ingredientObjects(entry.getValue(), found);
            }
        }
        return found;
    }

    private static void ingredientObjects(JsonElement json, List<JsonObject> into) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(element -> ingredientObjects(element, into));
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (object.has("item") || object.has("items")) {
                into.add(object);
            }
        }
    }

    /** Every object in {@code json} that names an item by {@code id}: how a recipe writes an item stack. */
    private static void stacksIn(JsonElement json, List<JsonObject> into) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(element -> stacksIn(element, into));
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (object.has("id") && object.get("id").isJsonPrimitive()) {
                into.add(object);
            }
            object.entrySet().forEach(entry -> stacksIn(entry.getValue(), into));
        }
    }

    /** Functional Storage's tag of the items none of its drawers takes. */
    private static final TagKey<Item> DRAWER_STORAGE_DENYLIST = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("functionalstorage", "drawer_storage_denylist"));

    /**
     * A compacting drawer (Functional Storage) works out the tiers it converts between from crafting recipes, by
     * item alone: set up with a block packed from stamped matter, it hands back plain pieces, so one CBD Epic
     * hashish bar came out as nine THC Dank hashish, and nine THC hashish went in for the CBD Epic bar. So every
     * item a crafting recipe packs from four or nine of one item carrying a plant's genetics (or unpacks into
     * them) is in the drawers' denylist; set up from the loose pieces instead, a drawer makes the block through
     * our own recipe, which stamps it, and still takes no block back in.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockPackedFromStampedMatterStaysOutOfCompactingDrawers(GameTestHelper context) {
        HolderLookup.Provider registries = context.getLevel().registryAccess();
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (RecipeHolder<CraftingRecipe> holder : context.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            ItemStack result = recipe.getResultItem(registries);
            List<Ingredient> ingredients = recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
            if (result.isEmpty() || ingredients.isEmpty()) {
                continue;
            }
            Set<ResourceLocation> pieces = new TreeSet<>();
            for (Ingredient ingredient : ingredients) {
                for (ItemStack option : ingredient.getItems()) {
                    pieces.add(BuiltInRegistries.ITEM.getKey(option.getItem()));
                }
            }
            if (pieces.size() != 1) {
                continue;
            }
            Item piece = BuiltInRegistries.ITEM.get(pieces.iterator().next());
            Item lower;
            Item upper;
            if ((ingredients.size() == 4 || ingredients.size() == 9) && result.getCount() == 1) {
                lower = piece;
                upper = result.getItem();
            } else if (ingredients.size() == 1 && (result.getCount() == 4 || result.getCount() == 9)) {
                lower = result.getItem();
                upper = piece;
            } else {
                continue;
            }
            if (lower == upper || !(carriesGenetics(lower) || carriesGenetics(upper))) {
                continue;
            }
            seen++;
            if (!new ItemStack(upper).is(DRAWER_STORAGE_DENYLIST)) {
                findings.put(BuiltInRegistries.ITEM.getKey(upper).toString(), holder.id() + " packs it from "
                        + BuiltInRegistries.ITEM.getKey(lower) + " (or back), and a compacting drawer would convert"
                        + " the two by item alone, losing chemotype and tier");
            }
        }
        Sweep.atLeast(context, "crafting recipes packing stamped matter into a block or back", seen, 5);
        Sweep.report(context, "every block packed from stamped matter stays out of compacting drawers", findings, Map.of());
        context.succeed();
    }

    /** Whether a stack of {@code item} carries a plant's genetics: a chemotype, a tier, a band or a resin step. */
    private static boolean carriesGenetics(Item item) {
        return StampedItem.isStamped(item) || item.components().has(ModComponents.CHEMOTYPE)
                || item.components().has(ModComponents.BUD_TIER) || item.components().has(ModComponents.POTENCY_BAND)
                || item.components().has(ModComponents.RESIN_STEP);
    }

    /**
     * Mods that scatter "every flower in the game" find one as a {@code FlowerBlock} or in
     * {@code #minecraft:small_flowers}: Random Bone Meal Flowers swaps each flower bone meal grows on grass for one of
     * them, set down with no survival check. Of ours only Wild Purple Kush and Wild Cherry Wine may be found that way, a
     * lucky meadow find; White Widow keeps to the pale garden and Maui Wowie to the sea floor. The two kept out are
     * still shaped, offset and stewed as a vanilla flower, so nothing else about them changed.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void onlyPurpleKushAndCherryWineAreFlowersToOtherMods(GameTestHelper context) {
        Set<Block> scattered = Set.of(ModBlocks.INDICA_FLOWER, ModBlocks.CHERRY_WINE_FLOWER);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(Hempdustry.MOD_ID)) {
                continue;
            }
            seen++;
            boolean flower = block instanceof net.minecraft.world.level.block.FlowerBlock
                    || block.defaultBlockState().is(net.minecraft.tags.BlockTags.SMALL_FLOWERS);
            if (flower != scattered.contains(block)) {
                findings.put(id.toString(), flower ? "another mod would take it for a common flower"
                        : "another mod would no longer take it for a flower");
            }
        }
        Sweep.atLeast(context, "blocks of ours", seen, 80);
        BlockPos at = context.absolutePos(new BlockPos(2, 2, 2));
        VoxelShape allium = Blocks.ALLIUM.defaultBlockState().getShape(context.getLevel(), at);
        for (Block block : List.of(ModBlocks.WHITE_WIDOW_FLOWER, ModBlocks.MAUI_WOWIE_FLOWER)) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (!block.defaultBlockState().getShape(context.getLevel(), at).bounds().equals(allium.bounds())) {
                findings.put(id, "is not shaped and offset as a vanilla flower");
            }
            net.minecraft.world.level.block.SuspiciousEffectHolder stew =
                    net.minecraft.world.level.block.SuspiciousEffectHolder.tryGet(block.asItem());
            if (stew == null || stew.getSuspiciousEffects().effects().isEmpty()) {
                findings.put(id, "lost the stew effect a vanilla flower carries");
            }
        }
        Sweep.report(context, "only Wild Purple Kush and Wild Cherry Wine are flowers to other mods, and the rest of"
                + " our small wild flowers are still shaped and stewed as one", findings, Map.of());
        context.succeed();
    }

    /**
     * A biome in a wild strain's home tag and in its exclusion grows none of that strain, on either loader. The home
     * tags read convention tags ({@code #c:is_swamp}, {@code #c:is_lush}, {@code #c:is_plains}) so that other mods'
     * biomes we have never seen still take the strain, and the exclusions take out the members that are no home
     * (Terralith's frozen marsh, its dry and alpine highlands, the surface biomes Biomes O' Plenty calls lush).
     * Vanilla has no such biome, so the test pack files the ice spikes under all three convention tags, as another
     * mod would its biome, and in every exclusion: what is asked is the biome each loader actually decorates, after
     * its own biome selection.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aBiomeLeftOutOfAWildHomeGrowsNoneOfThatStrain(GameTestHelper context) {
        var biomes = context.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        record Home(TagKey<net.minecraft.world.level.biome.Biome> home, TagKey<net.minecraft.world.level.biome.Biome> not,
                    List<net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature>> features) {
        }
        List<Home> homes = List.of(
                new Home(ModTags.Biomes.INDICA_FLOWER_GEN, ModTags.Biomes.NOT_INDICA_FLOWER_GEN,
                        List.of(com.warlonmhite.hempdustry.world.ModPlacedFeatures.INDICA_PLACED_KEY)),
                new Home(ModTags.Biomes.INDICA_FLOWER_GEN_CAVE, ModTags.Biomes.NOT_INDICA_FLOWER_GEN_CAVE,
                        List.of(com.warlonmhite.hempdustry.world.ModPlacedFeatures.INDICA_CAVE_PLACED_KEY)),
                new Home(ModTags.Biomes.DITCHWEED_GEN, ModTags.Biomes.NOT_DITCHWEED_GEN,
                        List.of(com.warlonmhite.hempdustry.world.ModPlacedFeatures.DITCHWEED_PLACED_KEY,
                                com.warlonmhite.hempdustry.world.ModPlacedFeatures.DITCHWEED_FIELD_PLACED_KEY)));
        Map<String, String> findings = new java.util.TreeMap<>();
        int decorated = 0, leftOut = 0;
        for (var biome : biomes.holders().toList()) {
            java.util.Set<net.minecraft.resources.ResourceKey<?>> carried = new java.util.HashSet<>();
            for (var step : biome.value().getGenerationSettings().features()) {
                for (var feature : step) {
                    feature.unwrapKey().ifPresent(carried::add);
                }
            }
            for (Home h : homes) {
                boolean wanted = biome.is(h.home()) && !biome.is(h.not());
                for (var key : h.features()) {
                    boolean has = carried.contains(key);
                    if (has != wanted) {
                        findings.put(biome.key().location() + " " + key.location(), wanted
                                ? "is in " + h.home().location() + " and not left out, but does not carry it"
                                : (biome.is(h.not()) ? "is left out by " + h.not().location() : "is not in "
                                + h.home().location()) + ", but carries it");
                    }
                    if (has) {
                        decorated++;
                    }
                    if (biome.is(h.home()) && biome.is(h.not())) {
                        leftOut++;
                    }
                }
            }
        }
        Sweep.atLeast(context, "home biomes carrying the strain", decorated, 7);
        Sweep.atLeast(context, "biomes in a home tag and in its exclusion (the ice spikes)", leftOut, 4);
        Sweep.report(context, "a biome carries a wild strain exactly when it is in the home tag and not left out",
                findings, Map.of());
        context.succeed();
    }

    /**
     * Wild Ender Haze leaves other mods free to plant the End in the order they like. The game sorts every feature of a
     * dimension into one order and stops generating it when two biomes disagree. Another mod may add its plants to
     * vanilla's End biomes after ours (Enderscape does, through a library that runs later than the loader), and own a
     * biome with the same plants in which ours comes last: both are built here from the biomes as the loader decorated
     * them, with one more plant put after ours in the first and before it in the second.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void wildEnderHazeLeavesOtherModsTheirOrder(GameTestHelper context) {
        var registries = context.getLevel().registryAccess();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var ours = com.warlonmhite.hempdustry.world.ModPlacedFeatures.ENDER_HAZE_PLACED_KEY;
        Holder<net.minecraft.world.level.levelgen.placement.PlacedFeature> theirs = registries
                .lookupOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(net.minecraft.data.worldgen.placement.VegetationPlacements.PATCH_PUMPKIN);
        int plants = net.minecraft.world.level.levelgen.GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
        List<List<net.minecraft.core.HolderSet<net.minecraft.world.level.levelgen.placement.PlacedFeature>>> decorated =
                new ArrayList<>();
        for (var key : List.of(net.minecraft.world.level.biome.Biomes.END_HIGHLANDS,
                net.minecraft.world.level.biome.Biomes.END_MIDLANDS)) {
            var steps = new ArrayList<>(biomes.getOrThrow(key).value().getGenerationSettings().features());
            context.assertTrue(steps.stream().flatMap(step -> step.stream()).anyMatch(feature -> feature.is(ours)),
                    key.location() + " does not carry wild Ender Haze");
            while (steps.size() <= plants) {
                steps.add(net.minecraft.core.HolderSet.empty());
            }
            var list = new ArrayList<>(steps.get(plants).stream().toList());
            list.add(decorated.isEmpty() ? list.size() : 0, theirs);
            steps.set(plants, net.minecraft.core.HolderSet.direct(list));
            decorated.add(steps);
        }
        try {
            net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(decorated, steps -> steps, true);
        } catch (IllegalStateException cycle) {
            context.fail("another mod's End plants, after wild Ender Haze in one biome and before it in another, stop the"
                    + " End from generating: " + cycle.getMessage().split(":")[0]);
        }
        context.succeed();
    }
}
