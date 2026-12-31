package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.world.ModPlacedFeatures;
import com.warlonmhite.hempdustry.platform.Registration;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.biome.Biome;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import net.minecraft.tags.Tag;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.Direction;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.item.custom.StampedItem;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.recipe.RecipeJson;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.compat.ReplacedRecipes;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.TallHemp;
import com.warlonmhite.hempdustry.block.custom.TriplePlantSegment;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.util.ModTags;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.ResinStep;
import net.minecraft.core.BlockPos;
import com.warlonmhite.hempdustry.registry.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableMap;
import java.util.Random;
import java.util.stream.Collectors;
import com.github.bsideup.jabel.Desugar;
import com.warlonmhite.hempdustry.util.BlockFlags;
import com.warlonmhite.hempdustry.util.Stacks;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.world.level.storage.loot.LootContext;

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
    /** A random that misses every roll, so a random tick ages no plant and only puts its shape right. */
    private static final Random MISS = new Random(0L) {
        @Override
        public float nextFloat() {
            return 0.99F;
        }
    };

    private static final BlockPos SOIL = new BlockPos(1, 1, 1);
    private static final BlockPos CROP = SOIL.above();

    /** A random that lands every roll, so one random tick certainly grows the plant. */
    private static final Random HIT = new Random(0L) {
        @Override
        public float nextFloat() {
            return 0.0F;
        }
    };

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockOfAPlantTellsItsTrueAge(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : Registry.BLOCK) {
            if (!(block instanceof CropBlock crop) || !Sweep.ours(Registry.BLOCK.getKey(block))) {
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
        Sweep.report(context, "every block of a crop of ours answers isMaxAge with its own age", findings, ImmutableMap.of());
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
        for (Block block : Registry.BLOCK) {
            BlockState plain = block.defaultBlockState();
            if (!(block instanceof CropBlock crop) || !Sweep.ours(Registry.BLOCK.getKey(block))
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
            for (Block soil : ImmutableList.of(ModBlocks.GROW_POT, Blocks.FARMLAND, Blocks.SAND)) {
                context.setBlock(SOIL, soil);
                if (plain.canSurvive(world, context.absolutePos(CROP))) {
                    break;
                }
            }
            context.setBlock(CROP, plain);
            for (int age = 0; ; age++) {
                BlockState root = context.getBlockState(CROP);
                if (!root.is(block) || root.getValue(BlockStateProperties.AGE_7) != age) {
                    findings.put(Registry.BLOCK.getKey(block) + " at age " + age,
                            "bone meal on the root left " + root);
                    break;
                }
                if (age == 0 && !crop.isValidBonemealTarget(world, context.absolutePos(CROP), root, false)) {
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
                    boolean takes = crop.isValidBonemealTarget(world, context.absolutePos(CROP.above(up)), state, false);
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
        Sweep.report(context, "every block of a plant answers bone meal as its root", findings, ImmutableMap.of());
        context.succeed();
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void onlyTheRootIsTheRoot(GameTestHelper context) {
        // The root is the block on the ground the plant grows from: the LOWER of a standing plant, the UPPER of
        // Crimson Weed, which hangs, and the first of Ender Haze's five.
        for (Block block : ImmutableList.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP, ModBlocks.BELDIA_CROP,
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

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void growingAsksTheLoaderAndTellsIt(GameTestHelper context) {
        TestPlatform.CropGrowthProbe probe = TestPlatform.INSTANCE.cropGrowthProbe();
        if (probe == null) {
            context.succeed(); // no crop-growth events on this loader
            return;
        }
        context.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        context.setBlock(CROP.east(), Blocks.GLOWSTONE);
        context.setBlock(CROP, Defoliation.unworked(ModBlocks.INDICA_CROP.defaultBlockState()));
        // Lit next tick, once the light engine has run.
        context.runAfterDelay(5, () -> {
            ServerLevel world = context.getLevel();
            BlockPos pos = context.absolutePos(CROP);
            try {
                for (Block block : ImmutableList.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP)) {
                    String name = Registry.BLOCK.getKey(block).getPath();
                    world.setBlock(pos, Defoliation.unworked(block.defaultBlockState()), BlockFlags.UPDATE_ALL);

                    probe.watch(pos, true);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int held = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> heldHeard = probe.take();
                    context.assertTrue(held == 0, name + " grew to " + held + " although the loader's listener said not to");
                    context.assertTrue(heldHeard.equals(ImmutableList.of("PRE")), name + " held back, heard " + heldHeard
                            + ", expected [PRE]");

                    probe.watch(pos, false);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int grown = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> grownHeard = probe.take();
                    context.assertTrue(grown == 1, name + " did not grow on a landed roll: age " + grown);
                    context.assertTrue(grownHeard.equals(ImmutableList.of("PRE", "POST")), name + " grew, heard " + grownHeard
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
        context.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        context.setBlock(CROP.east(), Blocks.GLOWSTONE);
        // The last age that fits in one block: the next one needs the block above.
        Map<Block, Integer> lastLone = ImmutableMap.of(
                ModBlocks.INDICA_CROP, IndicaCropBlock.DOUBLE_BLOCK_AGE - 1,
                ModBlocks.SATIVA_CROP, SativaCropBlock.TWO_TALL_AGE - 1);
        context.runAfterDelay(5, () -> {
            ServerLevel world = context.getLevel();
            BlockPos pos = context.absolutePos(CROP);
            try {
                for (Block block : ImmutableList.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP)) {
                    String name = Registry.BLOCK.getKey(block).getPath();
                    int age = lastLone.get(block);
                    world.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), BlockFlags.UPDATE_ALL);
                    world.setBlock(pos, Blocks.AIR.defaultBlockState(), BlockFlags.UPDATE_ALL);
                    world.setBlock(pos.above(), Blocks.STONE.defaultBlockState(), BlockFlags.UPDATE_ALL);
                    world.setBlock(pos, Defoliation.unworked(block.defaultBlockState())
                            .setValue(BlockStateProperties.AGE_7, age), BlockFlags.UPDATE_ALL);

                    probe.watch(pos, false);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int held = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> heldHeard = probe.take();
                    context.assertTrue(held == age, name + " grew to " + held + " under a roof");
                    context.assertTrue(heldHeard.equals(ImmutableList.of("PRE")), name + " roofed at age " + age + ", heard "
                            + heldHeard + ", expected [PRE]");

                    world.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), BlockFlags.UPDATE_ALL);
                    probe.watch(pos, false);
                    world.getBlockState(pos).randomTick(world, pos, HIT);
                    int grown = world.getBlockState(pos).getValue(BlockStateProperties.AGE_7);
                    List<String> grownHeard = probe.take();
                    context.assertTrue(grown == age + 1, name + " did not grow once the roof was gone: age " + grown);
                    context.assertTrue(grownHeard.equals(ImmutableList.of("PRE", "POST")), name + " grew, heard " + grownHeard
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
     * crops do on Forge ({@code CropGrowEvent.Pre} and {@code .Post}): a season mod's veto holds it back and a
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
        List<BlockState> soils = ImmutableList.of(
                Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7),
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
                for (Block block : Registry.BLOCK) {
                    if (!(block instanceof CropBlock) || !Sweep.ours(Registry.BLOCK.getKey(block))) {
                        continue;
                    }
                    crops++;
                    String name = Registry.BLOCK.getKey(block).getPath();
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
                        if (!grownHeard.equals(ImmutableList.of("PRE", "POST"))) {
                            findings.put(name, "grew to " + grown + " and the loader heard " + grownHeard
                                    + ", not [PRE, POST]");
                        } else if (!heldHeard.equals(ImmutableList.of("PRE"))) {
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
            Sweep.report(context, "Every crop asks the loader before it grows", findings, ImmutableMap.of());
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
            if (!crop.buds().isPresent()) {
                continue;
            }
            BlockState root = ripeRoot(crop.crop());
            String id = Registry.BLOCK.getKey(crop.crop()).toString();
            if (root == null) {
                findings.put(id, "no ripe root state");
                continue;
            }
            seen++;
            Map<String, java.util.function.Supplier<List<ItemStack>>> asks = new java.util.LinkedHashMap<>();
            asks.put("no block entity, as Actually Additions' Farmer asks", () -> root.getDrops(
                    new net.minecraft.world.level.storage.loot.LootContext.Builder(world)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                                    net.minecraft.world.phys.Vec3.atCenterOf(pos))
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL,
                                    ItemStack.EMPTY)));
            asks.put("the machine's own block entity, as Ender IO's Farming Station asks", () -> Block.getDrops(root, world,
                    pos, new net.minecraft.world.level.block.entity.FurnaceBlockEntity()));
            asks.put("vanilla's dropResources without a block entity", () -> Block.getDrops(root, world, pos, null));
            for (Map.Entry<String, java.util.function.Supplier<List<ItemStack>>> ask : asks.entrySet()) {
                int buds = 0;
                for (int harvest = 0; harvest < 6 && buds == 0; harvest++) {
                    world.setBlock(pos, Blocks.AIR.defaultBlockState(), BlockFlags.UPDATE_CLIENTS);
                    world.setBlock(pos, root, BlockFlags.UPDATE_CLIENTS);
                    if (!(world.getBlockEntity(pos) instanceof com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity record)) {
                        findings.put(id, "its ripe root keeps no plant record");
                        break;
                    }
                    record.setBand(PotencyBand.EXTRA_HIGH);
                    record.setResin(ResinStep.VERY_RICH);
                    for (ItemStack stack : ask.getValue().get()) {
                        if (stack.getItem() != crop.buds().get()) {
                            continue;
                        }
                        buds++;
                        if (PotencyBand.of(stack) != PotencyBand.EXTRA_HIGH || ResinStep.of(stack) != ResinStep.VERY_RICH) {
                            findings.put(id + " (" + ask.getKey() + ")", "an extra-high, very rich plant's buds came out "
                                    + PotencyBand.of(stack) + ", " + ResinStep.of(stack) + ": " + stack.getTag());
                        }
                    }
                }
                if (buds == 0 && !findings.containsKey(id)) {
                    findings.put(id + " (" + ask.getKey() + ")", "no buds in six harvests of a ripe root");
                }
            }
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), BlockFlags.UPDATE_CLIENTS);
        }
        Sweep.atLeast(context, "crops of ours that grow buds", seen, 10);
        Sweep.report(context, "a harvester's drops keep the plant's genetics", findings, ImmutableMap.of());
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
            world.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), BlockFlags.UPDATE_ALL);
        }
        world.setBlock(soil, ground, BlockFlags.UPDATE_ALL);
        world.setBlock(pos, seedling, BlockFlags.UPDATE_ALL);
    }

    /**
     * Every seed of ours a farmer villager sows ({@code ModCrops#sownOnFarmland}: 1.16.5 names a farmer's seeds in
     * code, so ours are the mod's to name) stands on farmland. The farmer plants the block's default state on
     * farmland without asking whether it survives there, so a seed that cannot (Beldía, a sand plant) would pop
     * off at the next update and be planted again, for ever. And the other way: every crop of ours that stands on
     * farmland is one a farmer sows.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everySeedAVillagerPlantsStandsOnFarmland(GameTestHelper context) {
        context.setBlock(SOIL, Blocks.FARMLAND);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Item item : Registry.ITEM) {
            ResourceLocation id = Registry.ITEM.getKey(item);
            if (!ModCrops.sownOnFarmland(item)) {
                continue;
            }
            if (!Sweep.ours(id) || !(item instanceof BlockItem seed)) {
                findings.put(id.toString(), "no block item of ours, and a farmer plants only those");
                continue;
            }
            seen++;
            BlockState planted = seed.getBlock().defaultBlockState();
            if (!planted.canSurvive(context.getLevel(), context.absolutePos(CROP))) {
                findings.put(id.toString(), "a villager plants it on farmland, where " + planted + " cannot stand");
            }
        }
        Sweep.atLeast(context, "seeds of ours that villagers plant", seen, 6);
        for (ModCrops.Crop crop : ModCrops.ALL) {
            if (crop.crop().defaultBlockState().canSurvive(context.getLevel(), context.absolutePos(CROP))
                    && !ModCrops.sownOnFarmland(crop.seeds())) {
                findings.put(Registry.ITEM.getKey(crop.seeds()).toString(),
                        "its crop stands on farmland, but a farmer villager never plants it");
            }
        }
        Sweep.report(context, "every seed a villager plants stands on farmland, and every farmland seed is planted",
                findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * Our seeds and fibre carry the common tags other mods' machines and pack scripts read on 1.16.5, in both
     * namespaces a pack there may use: every hemp seed in {@code forge:seeds} and {@code c:seeds} (the seed-oil
     * presses compact any seed in {@code #forge:seeds}), hemp fibre in {@code forge:fiber_hemp} and
     * {@code c:fiber_hemp} (Immersive Engineering's name for it). And none of ours in Immersive Engineering's
     * {@code seeds/hemp} (its own industrial hemp seed, which a pack or a unifier asking for it means) or
     * {@code fabric_hemp} (its fabric takes eight fibre and a stick; our canvas takes four and turns back into
     * them, so in that tag it would halve the cost of everything made from the fabric).
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void ourSeedsAndFibreCarryTheCommonTags(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        List<Item> seeds = new ArrayList<>();
        seeds.addAll(ModTags.Items.HEMP_SEEDS.getValues());
        Sweep.atLeast(context, "hemp seeds of ours", seeds.size(), 3);
        for (String ns : ImmutableList.of("forge", "c")) {
            for (Item seed : seeds) {
                expectIn(context, findings, seed, tag(ns, "seeds"), true);
                expectIn(context, findings, seed, tag(ns, "seeds/hemp"), false);
            }
            expectIn(context, findings, ModItems.HEMP_FIBER, tag(ns, "fiber_hemp"), true);
            expectIn(context, findings, ModItems.HEMP_CANVAS, tag(ns, "fabric_hemp"), false);
        }
        Sweep.report(context, "our seeds and fibre carry the common tags, and only those", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * The recipe manager itself drops another mod's runtime recipe that one of ours replaces, before any
     * recipe is read, and only that one: fed a stand-in at Create's id beside ours and an unrelated recipe,
     * it loads ours and the unrelated one, and not Create's. Without ours among the files, Create's stays.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void theRecipeManagerDropsWhatOursReplace(GameTestHelper context) {
        Map.Entry<ResourceLocation, ResourceLocation> replaced = ReplacedRecipes.REPLACED.entrySet().iterator().next();
        ResourceLocation theirs = replaced.getKey();
        ResourceLocation ours = replaced.getValue();
        ResourceLocation unrelated = new ResourceLocation("create", "cutting/stand_in_unrelated");
        String stem = Registry.ITEM.getKey(ModItems.HEMP_STEM).toString();
        JsonElement planks = standIn(stem, Registry.ITEM.getKey(ModBlocks.HEMP_PLANKS.asItem()).toString(), 6);
        JsonElement fibre = standIn(stem, Registry.ITEM.getKey(ModItems.HEMP_FIBER).toString(), 4);

        Map<ResourceLocation, JsonElement> both = new HashMap<>();
        both.put(theirs, planks);
        both.put(ours, fibre);
        both.put(unrelated, standIn("minecraft:oak_log", "minecraft:oak_planks", 6));
        RecipeProbe loaded = RecipeProbe.load(both);
        context.assertFalse(loaded.byKey(theirs).isPresent(),
                theirs + " loaded beside " + ours + ", which replaces it: the saw would still make planks");
        context.assertTrue(loaded.byKey(ours).isPresent(), ours + " did not load");
        context.assertTrue(loaded.byKey(unrelated).isPresent(), "an unrelated recipe was dropped too");

        Map<ResourceLocation, JsonElement> alone = new HashMap<>();
        alone.put(theirs, planks);
        context.assertTrue(RecipeProbe.load(alone).byKey(theirs).isPresent(),
                theirs + " was dropped with nothing of ours to replace it");
        context.succeed();
    }

    /** A shapeless crafting recipe standing in for another mod's: one item in, a count of another out. */
    private static JsonElement standIn(String in, String out, int count) {
        return new JsonParser().parse("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\""
                + in + "\"}],\"result\":{\"item\":\"" + out + "\",\"count\":" + count + "}}");
    }

    /** A recipe manager of its own, loaded from the given files the way a server start or a reload loads one. */
    private static final class RecipeProbe extends RecipeManager {
        static RecipeProbe load(Map<ResourceLocation, JsonElement> files) {
            RecipeProbe probe = new RecipeProbe();
            probe.apply(files, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
            return probe;
        }
    }

    private static ResourceLocation tag(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    /** Asked of the tags as the server loaded them: a tag no file defines holds nothing. */
    private static void expectIn(GameTestHelper context, Map<String, String> findings, Item item, ResourceLocation tag, boolean wanted) {
        if (context.getLevel().getServer().getTags().getItems().getTagOrEmpty(tag).contains(item) != wanted) {
            findings.put(Registry.ITEM.getKey(item) + " in #" + tag,
                    wanted ? "missing from the tag" : "in the tag, and should not be");
        }
    }

    /**
     * The other mods' burners, heaters and hot blocks in our tags: each optional, so a pack without the mod still
     * loads the tag whole, and lava stays in. And hemp flour is under the flour tags other mods read.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockOfAnotherModInOurTagsIsOptional(GameTestHelper context) {
        Map<String, Path> files = Sweep.modFiles();
        Map<String, String> findings = new TreeMap<>();
        for (String tag : new String[] {"heat_sources", "not_grow_lights"}) {
            int others = 0;
            boolean lava = false;
            for (JsonElement entry : Sweep.json(files.get("data/hempdustry/tags/blocks/" + tag + ".json")).getAsJsonObject()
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
                findings.put(tag, "holds " + others + " other mods' blocks, fewer than the 30 read off the packs");
            }
        }
        for (String flour : ImmutableList.of("flour", "flours", "flours/hemp")) {
            expectIn(context, findings, ModItems.HEMP_FLOUR, tag("forge", flour), true);
        }
        Sweep.report(context, "every block of another mod in our tags is optional", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * Every wild strain's patch is in exactly the biomes its selector takes, asked of each biome as the loader
     * decorated it. 1.16.5 has no biome tags: vanilla's biomes are picked by name, and another mod's by the category
     * it declares, so a jungle we have never seen still grows Purple Kush, and a biome of the Nether or the End, whose category
     * tells no forest from a waste, grows nothing of ours. No biome takes two tiers of one strain.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aBiomeGrowsAWildStrainExactlyWhenItIsItsHome(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        Map<ResourceKey<ConfiguredFeature<?, ?>>, Registration.BiomeSelector> homes = new java.util.LinkedHashMap<>();
        homes.put(ModPlacedFeatures.INDICA_PLACED_KEY, ModTags.Biomes.INDICA_FLOWER_GEN);
        homes.put(ModPlacedFeatures.SATIVA_PLACED_KEY, ModTags.Biomes.SATIVA_FLOWER_GEN);
        homes.put(ModPlacedFeatures.SATIVA_SPARSE_PLACED_KEY, ModTags.Biomes.SATIVA_FLOWER_GEN_SPARSE);
        homes.put(ModPlacedFeatures.SATIVA_RARE_PLACED_KEY, ModTags.Biomes.SATIVA_FLOWER_GEN_RARE);
        homes.put(ModPlacedFeatures.BELDIA_PLACED_KEY, ModTags.Biomes.BELDIA_GEN);
        homes.put(ModPlacedFeatures.DITCHWEED_PLACED_KEY, ModTags.Biomes.DITCHWEED_GEN);
        homes.put(ModPlacedFeatures.DITCHWEED_FIELD_PLACED_KEY, ModTags.Biomes.DITCHWEED_GEN);
        homes.put(ModPlacedFeatures.RUDERALIS_PLACED_KEY, ModTags.Biomes.RUDERALIS_GEN);
        homes.put(ModPlacedFeatures.RUDERALIS_SNOWY_PLACED_KEY, ModTags.Biomes.RUDERALIS_SNOWY_GEN);
        homes.put(ModPlacedFeatures.WARPED_KUSH_PLACED_KEY, ModTags.Biomes.WARPED_KUSH_GEN);
        homes.put(ModPlacedFeatures.CRIMSON_PLACED_KEY, ModTags.Biomes.CRIMSON_GEN);
        homes.put(ModPlacedFeatures.ENDER_HAZE_PLACED_KEY, ModTags.Biomes.ENDER_HAZE_GEN);
        homes.put(ModPlacedFeatures.CHERRY_WINE_PLACED_KEY, ModTags.Biomes.CHERRY_WINE_GEN);
        homes.put(ModPlacedFeatures.MAUI_WOWIE_PLACED_KEY, ModTags.Biomes.MAUI_WOWIE_GEN);

        Map<String, String> findings = new TreeMap<>();
        for (ResourceLocation id : level.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY).keySet()) {
            if (Sweep.ours(id) && id.getPath().endsWith("_placed")
                    && homes.keySet().stream().noneMatch(placed -> placed.location().equals(id))) {
                findings.put(id.toString(), "a placement of ours this test names no home for");
            }
        }
        int decorated = 0;
        for (Map.Entry<ResourceKey<Biome>, Biome> biome : level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).entrySet()) {
            Set<ResourceLocation> carried = Wild.decorations(level, biome.getKey());
            for (Map.Entry<ResourceKey<ConfiguredFeature<?, ?>>, Registration.BiomeSelector> home : homes.entrySet()) {
                boolean wanted = Wild.grows(level, home.getValue(), biome.getKey());
                boolean has = carried.contains(home.getKey().location());
                if (has != wanted) {
                    findings.put(biome.getKey().location() + " " + home.getKey().location(),
                            wanted ? "is a home of it and does not carry it" : "is no home of it and carries it");
                }
                decorated += has ? 1 : 0;
            }
            for (List<Registration.BiomeSelector> tiers : ImmutableList.of(ImmutableList.of(ModTags.Biomes.SATIVA_FLOWER_GEN,
                    ModTags.Biomes.SATIVA_FLOWER_GEN_SPARSE, ModTags.Biomes.SATIVA_FLOWER_GEN_RARE),
                    ImmutableList.of(ModTags.Biomes.RUDERALIS_GEN, ModTags.Biomes.RUDERALIS_SNOWY_GEN))) {
                if (tiers.stream().filter(tier -> Wild.grows(level, tier, biome.getKey())).count() > 1) {
                    findings.put(biome.getKey().location().toString(), "takes two tiers of one strain");
                }
            }
        }
        Sweep.atLeast(context, "home biomes carrying a strain", decorated, 40);

        // Another mod's biome, by its category alone.
        Map<Biome.BiomeCategory, List<Registration.BiomeSelector>> byCategory = new java.util.EnumMap<>(Biome.BiomeCategory.class);
        byCategory.put(Biome.BiomeCategory.JUNGLE, ImmutableList.of(ModTags.Biomes.INDICA_FLOWER_GEN));
        byCategory.put(Biome.BiomeCategory.SWAMP, ImmutableList.of(ModTags.Biomes.INDICA_FLOWER_GEN));
        byCategory.put(Biome.BiomeCategory.SAVANNA, ImmutableList.of(ModTags.Biomes.SATIVA_FLOWER_GEN));
        byCategory.put(Biome.BiomeCategory.MESA, ImmutableList.of(ModTags.Biomes.SATIVA_FLOWER_GEN_SPARSE));
        byCategory.put(Biome.BiomeCategory.DESERT, ImmutableList.of(ModTags.Biomes.BELDIA_GEN));
        byCategory.put(Biome.BiomeCategory.PLAINS, ImmutableList.of(ModTags.Biomes.DITCHWEED_GEN));
        byCategory.put(Biome.BiomeCategory.RIVER, ImmutableList.of(ModTags.Biomes.DITCHWEED_GEN));
        byCategory.put(Biome.BiomeCategory.TAIGA, ImmutableList.of(ModTags.Biomes.RUDERALIS_GEN));
        ResourceLocation theirs = new ResourceLocation("hempdustry-gametest", "a_biome");
        for (Biome.BiomeCategory category : Biome.BiomeCategory.values()) {
            for (Registration.BiomeSelector home : homes.values()) {
                if (home.test(theirs, category) != byCategory.getOrDefault(category, ImmutableList.of()).contains(home)) {
                    findings.put("another mod's " + category.getName() + " biome", "takes the wrong wild strains");
                }
            }
        }
        Sweep.report(context, "a biome carries a wild strain exactly when it is a home of it", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * Mods that scatter "every flower in the game" find one as a {@code FlowerBlock} or in
     * {@code #minecraft:small_flowers}: Random Bone Meal Flowers swaps each flower bone meal grows on grass for one of
     * them, set down with no survival check. Of ours only Wild Purple Kush and Wild Cherry Wine may be found that way, a
     * lucky meadow find; White Widow keeps to a grower's bed and Maui Wowie to the sea floor. The two kept out are
     * still shaped and offset as a vanilla flower. (1.16.5 stews nothing but a {@code FlowerBlock}, so they have no
     * stew effect to keep.)
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void onlyPurpleKushAndCherryWineAreFlowersToOtherMods(GameTestHelper context) {
        Set<Block> scattered = ImmutableSet.of(ModBlocks.INDICA_FLOWER, ModBlocks.CHERRY_WINE_FLOWER);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : Registry.BLOCK) {
            ResourceLocation id = Registry.BLOCK.getKey(block);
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
        for (Block block : ImmutableList.of(ModBlocks.WHITE_WIDOW_FLOWER, ModBlocks.MAUI_WOWIE_FLOWER)) {
            String id = Registry.BLOCK.getKey(block).toString();
            if (!block.defaultBlockState().getShape(context.getLevel(), at).bounds().equals(allium.bounds())) {
                findings.put(id, "is not shaped and offset as a vanilla flower");
            }
        }
        Sweep.report(context, "only Wild Purple Kush and Wild Cherry Wine are flowers to other mods, and the rest of"
                + " our small wild flowers are still shaped as one", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * A machine of another mod that draws a plant of ours (a botany pot, a garden cloche) asks {@link TallHemp#standing}
     * how it stands, block by block; with no plant of ours in it, nothing else tells it. So it is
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
        for (Block block : Registry.BLOCK) {
            if (!(block instanceof CropBlock crop) || !Sweep.ours(Registry.BLOCK.getKey(block))) {
                continue;
            }
            crops++;
            String id = Registry.BLOCK.getKey(block).toString();
            Direction growth = TallHemp.growth(block);
            // A standing plant grows up from y 2; a hanging one down from y 6, under its ceiling.
            BlockPos root = growth == Direction.UP ? new BlockPos(1, 2, 1) : new BlockPos(1, 6, 1);
            BlockPos anchor = root.relative(growth.getOpposite());
            boolean sea = !block.defaultBlockState().getFluidState().isEmpty();
            BlockState plain = block.defaultBlockState();
            boolean placed = false;
            for (Block soil : ImmutableList.of(ModBlocks.GROW_POT, Blocks.FARMLAND, Blocks.SAND, Blocks.DIRT, Blocks.END_STONE,
                    Blocks.WARPED_NYLIUM, Blocks.NETHER_WART_BLOCK)) {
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
        Sweep.atLeast(context, "crops", crops, 12);
        Sweep.atLeast(context, "crops taller than a block", tall, 10);
        Sweep.atLeast(context, "plants grown at an age", seen, 96);
        Sweep.report(context, "a pot draws a plant as it stands", findings, ImmutableMap.of());
        context.succeed();
    }

    /** What a block of a plant looks like: its block, its age and where it stands in the plant, not its records. */
    private static String shape(BlockState state) {
        StringBuilder shape = new StringBuilder(Registry.BLOCK.getKey(state.getBlock()).toString());
        for (Property<?> property : ImmutableList.<Property<?>>of(BlockStateProperties.AGE_7, SativaCropBlock.SEGMENT,
                BlockStateProperties.DOUBLE_BLOCK_HALF, EnderHazeCropBlock.SEGMENT)) {
            if (state.hasProperty(property)) {
                shape.append(' ').append(property.getName()).append('=').append(state.getValue(property));
            }
        }
        return shape.toString();
    }

    /**
     * In a game with Serene Seasons every hemp crop grows in spring, summer and autumn and rests in winter, as
     * hemp sown after the last frost does, except the four that grow all year: Ruderalis (it flowers by age, not by
     * the length of the day) and Warped Kush, Crimson Weed and Ender Haze (no seasons where they come from). Those
     * are in all four seasons' tags, since its 1.16.5 version has no year-round one. Every crop is also one its
     * "break out of season" setting spares, so a plant there waits instead of going whole, ripe or not.
     *
     * <p>Warped Kush and Crimson Weed are listed by their seeds alone, and are in no {@code #minecraft:crops}: Serene
     * Seasons holds a crop it knows to a biome's fertility, and a pack may call the Nether barren.
     *
     * <p>Every entry is optional, so a pack without the mod loads the same tags in peace.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyCropAndSeedKeepsItsSeasons(GameTestHelper context) {
        Set<String> yearRound = ImmutableSet.of("ruderalis_crop", "warped_kush_crop", "crimson_crop", "ender_haze_crop");
        Set<String> barrenHome = ImmutableSet.of("warped_kush_crop", "crimson_crop");
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : Registry.BLOCK) {
            ResourceLocation id = Registry.BLOCK.getKey(block);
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
            for (String season : ImmutableList.of("spring_crops", "summer_crops", "autumn_crops", "winter_crops")) {
                boolean grows = allYear || !season.equals("winter_crops");
                ResourceLocation tag = new ResourceLocation("sereneseasons", season);
                if (BlockTags.getAllTags().getTagOrEmpty(tag).contains(block) != (grows && !seedAlone)) wrong.add("#" + tag);
                if (ItemTags.getAllTags().getTagOrEmpty(tag).contains(seed) != grows) wrong.add("item #" + tag);
            }
            ResourceLocation unbreakable = new ResourceLocation("sereneseasons", "unbreakable_infertile_crops");
            if (!BlockTags.getAllTags().getTagOrEmpty(unbreakable).contains(block)) wrong.add("not in #" + unbreakable);
            if (seedAlone && block.is(BlockTags.CROPS)) wrong.add("#" + BlockTags.CROPS.getName());
            if (!wrong.isEmpty()) {
                findings.put(id.toString(), (seedAlone ? "listed by its seed alone" : allYear ? "grows all year" : "rests in winter") + ", wrong in " + wrong);
            }
        }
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
        Sweep.atLeast(context, "hemp crops", seen, 12);
        Sweep.atLeast(context, "entries in Serene Seasons' tags", entries, 40);
        Sweep.report(context, "every hemp crop and seed keeps the seasons of its kind", findings, ImmutableMap.of());
        context.succeed();
    }
}
