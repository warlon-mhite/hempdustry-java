package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Strain;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;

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
    private static final RandomSource MISS = new SingleThreadedRandomSource(0L) {
        @Override
        public float nextFloat() {
            return 0.99F;
        }
    };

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
        Sweep.report(context, "every block of a plant answers bone meal as its root", findings, Map.of());
        context.succeed();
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
                                    + PotencyBand.of(stack) + ", " + ResinStep.of(stack) + ": " + stack.getTag());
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
     * Our seeds and fibre carry the common tags other mods' machines and pack scripts read on 1.20.1, in both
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
        BuiltInRegistries.ITEM.getTagOrEmpty(ModTags.Items.HEMP_SEEDS).forEach(holder -> seeds.add(holder.value()));
        Sweep.atLeast(context, "hemp seeds of ours", seeds.size(), 3);
        for (String ns : List.of("forge", "c")) {
            for (Item seed : seeds) {
                expectIn(findings, seed, tag(ns, "seeds"), true);
                expectIn(findings, seed, tag(ns, "seeds/hemp"), false);
            }
            expectIn(findings, ModItems.HEMP_FIBER, tag(ns, "fiber_hemp"), true);
            expectIn(findings, ModItems.HEMP_CANVAS, tag(ns, "fabric_hemp"), false);
        }
        Sweep.report(context, "our seeds and fibre carry the common tags, and only those", findings, Map.of());
        context.succeed();
    }

    /**
     * How Create 6 finds a log at runtime: an id ending in {@code _log}, {@code _wood}, {@code _stem},
     * {@code _hyphae} or {@code _block}, not stripped. Beside a {@code <name>_planks} of the same mod it makes
     * itself a saw recipe turning one into six planks, at
     * {@code create:cutting/runtime_generated/compat/create/tag_runtime_generated/compat/<mod>/<name>_to_<name>_planks},
     * in a pack of its own that a new world stacks above every mod's data.
     */
    private static final Pattern CREATE_LOG = Pattern.compile(
            "^(?!stripped_)([a-z_]+)(_log|_wood|_stem|_hyphae|(?<!bioshroom)_block)(([a-z_]+)(?<!_stripped))?$");

    /**
     * Create's saw would turn a hemp stem into six planks: a plank costs twelve stems our way, and a stem is
     * fibre, not wood. A file of ours at Create's id loses to Create's pack, so every item of ours that Create
     * takes for a log beside our planks has Create's runtime id in {@link ReplacedRecipes#REPLACED}, and the
     * recipe of ours it names is a saw recipe that strips the stalk into fibre and never makes planks.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void createsSawLeavesOurStemsAsFibre(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        Map<String, Path> files = Sweep.modFiles();
        int seen = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            Matcher log = CREATE_LOG.matcher(id.getPath());
            if (!Sweep.ours(id) || !log.matches()) {
                continue;
            }
            String planks = log.group(1) + "_planks";
            if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation(id.getNamespace(), planks))) {
                continue;
            }
            seen++;
            ResourceLocation creates = new ResourceLocation("create",
                    "cutting/runtime_generated/compat/create/tag_runtime_generated/compat/"
                            + id.getNamespace() + "/" + log.group(1) + "_to_" + planks);
            ResourceLocation ours = ReplacedRecipes.REPLACED.get(creates);
            if (ours == null) {
                findings.put(id.toString(), "Create saws it into planks at " + creates + ", which nothing drops");
                continue;
            }
            String path = "data/" + ours.getNamespace() + "/recipes/" + ours.getPath() + ".json";
            Path file = files.get(path);
            if (!Sweep.ours(ours) || file == null) {
                findings.put(id.toString(), creates + " is dropped for " + ours + ", which we do not ship at " + path);
                continue;
            }
            JsonObject recipe = Sweep.json(file).getAsJsonObject();
            String results = String.valueOf(recipe.get("results"));
            String ingredients = String.valueOf(recipe.get("ingredients"));
            if (!"create:cutting".equals(recipe.has("type") ? recipe.get("type").getAsString() : null)) {
                findings.put(path, "not a create:cutting recipe, so the saw does nothing with it: " + recipe.get("type"));
            } else if (!ingredients.contains("\"" + id + "\"")) {
                findings.put(path, "does not take " + id + ": " + ingredients);
            } else if (results.contains("_planks\"")
                    || !results.contains("\"" + BuiltInRegistries.ITEM.getKey(ModItems.HEMP_FIBER) + "\"")) {
                findings.put(path, "does not strip the stalk into fibre: " + results);
            }
        }
        Sweep.atLeast(context, "items of ours Create takes for a log beside our planks", seen, 1);
        Sweep.report(context, "Create's saw strips our stems into fibre, never planks", findings, Map.of());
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
        String stem = BuiltInRegistries.ITEM.getKey(ModItems.HEMP_STEM).toString();
        JsonElement planks = standIn(stem, BuiltInRegistries.ITEM.getKey(ModBlocks.HEMP_PLANKS.asItem()).toString(), 6);
        JsonElement fibre = standIn(stem, BuiltInRegistries.ITEM.getKey(ModItems.HEMP_FIBER).toString(), 4);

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
        return JsonParser.parseString("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\""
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

    /**
     * Every recipe we ship for another mod's machine (or that makes another mod's item) names that mod in each
     * loader's conditions -- Forge's {@code conditions} and Fabric's {@code fabric:load_conditions} -- so without
     * it the file is never parsed (its recipe type would not exist, and the log gate would fail on the error),
     * and a loader never loads it on the other's key alone. A file may instead be for one loader when the partner
     * writes it differently there, as Farmer's Delight tags its knives; then the other loader turns it off, and a
     * twin with the same type, ingredients and results must load on the loader this one is off for, so no recipe
     * exists on one loader only by accident. A file both loaders turn off is dead data.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyRecipeForAnotherModWaitsForIt(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        // What a loader-only file needs a twin of: the recipe without its conditions and its loader's own form.
        Map<String, Set<String>> loadedOnForgeOnly = new TreeMap<>();
        Map<String, Set<String>> loadedOnFabricOnly = new TreeMap<>();
        int seen = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            String path = file.getKey();
            if (!path.startsWith("data/") || !path.contains("/recipes/") || path.contains("/advancements/")
                    || !path.endsWith(".json")) {
                continue;
            }
            JsonObject recipe = Sweep.json(file.getValue()).getAsJsonObject();
            String type = recipe.has("type") ? recipe.get("type").getAsString() : "";
            String mod = type.contains(":") ? type.substring(0, type.indexOf(':')) : "minecraft";
            // A crafting-table recipe for another mod's item (its rope, its sack) waits for that mod too: without
            // it the result names an item that does not exist.
            if (mod.equals("minecraft") && recipe.has("result") && recipe.get("result").isJsonObject()
                    && recipe.getAsJsonObject("result").has("item")) {
                String result = recipe.getAsJsonObject("result").get("item").getAsString();
                mod = result.contains(":") ? result.substring(0, result.indexOf(':')) : "minecraft";
            }
            // A type of ours that is another mod's crop, and any recipe of ours for a mod or a pack, says whose in its path.
            if (path.startsWith("data/hempdustry/recipes/compat/")) {
                String folder = path.substring("data/hempdustry/recipes/compat/".length());
                mod = folder.substring(0, folder.indexOf('/'));
            }
            if (mod.equals("minecraft") || mod.equals(Hempdustry.MOD_ID)) {
                continue;
            }
            seen++;
            Gate forge = forgeGate(recipe.get("conditions"), mod);
            Gate fabric = fabricGate(recipe.get("fabric:load_conditions"), mod);
            if (forge == Gate.OTHER) {
                findings.put(path, "conditions neither wait for " + mod + " nor turn the file off: "
                        + recipe.get("conditions"));
            } else if (fabric == Gate.OTHER) {
                findings.put(path, "fabric:load_conditions neither wait for " + mod + " nor turn the file off: "
                        + recipe.get("fabric:load_conditions"));
            } else if (forge == Gate.OFF && fabric == Gate.OFF) {
                findings.put(path, "both loaders turn it off: dead data");
            } else if (forge == Gate.OFF) {
                loadedOnFabricOnly.computeIfAbsent(twinKey(recipe), k -> new TreeSet<>()).add(path);
            } else if (fabric == Gate.OFF) {
                loadedOnForgeOnly.computeIfAbsent(twinKey(recipe), k -> new TreeSet<>()).add(path);
            }
        }
        int twins = 0;
        for (Map.Entry<String, Set<String>> forgeOnly : loadedOnForgeOnly.entrySet()) {
            if (loadedOnFabricOnly.containsKey(forgeOnly.getKey())) {
                twins++;
            } else {
                forgeOnly.getValue().forEach(path -> findings.put(path, "loads on Forge only, and no file "
                        + "loading on Fabric only has its type, ingredients and results"));
            }
        }
        for (Map.Entry<String, Set<String>> fabricOnly : loadedOnFabricOnly.entrySet()) {
            if (!loadedOnForgeOnly.containsKey(fabricOnly.getKey())) {
                fabricOnly.getValue().forEach(path -> findings.put(path, "loads on Fabric only, and no file "
                        + "loading on Forge only has its type, ingredients and results"));
            }
        }
        Sweep.atLeast(context, "recipes for other mods' machines", seen, 60);
        Sweep.report(context, "every recipe for another mod's machine loads only with that mod", findings, Map.of());
        Sweep.atLeast(context, "recipes for another mod written once per loader", twins, 2);
        context.succeed();
    }

    /**
     * The Society modpack takes the milk bucket away and deletes the recipes that name one, and its own milk is in
     * no tag of ours. Cannabutter, Space Cake and bhang each have a second recipe for that milk: read only beside the
     * mod {@code society} on both loaders, its unlock with it, making what the usual recipe makes, and with no
     * ingredient a milk bucket matches, or the pack would delete it too. Bhang's asks for the empty bucket the
     * pack's milk does not bring. The usual three still take every milk bucket.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void theSocietyPacksMilkHasRecipesOfItsOwn(GameTestHelper context) {
        Map<String, Path> files = Sweep.modFiles();
        RecipeManager loaded = context.getLevel().getRecipeManager();
        Map<String, String> findings = new TreeMap<>();
        for (String name : List.of("infusing", "space_cake", "bhang_bucket")) {
            Recipe<?> usual = loaded.byKey(new ResourceLocation(Hempdustry.MOD_ID, name)).orElseThrow();
            for (Item milk : List.of(Items.MILK_BUCKET, ModItems.HEMP_MILK_BUCKET)) {
                if (!takes(usual, milk)) {
                    findings.put(name, "the usual recipe no longer takes " + milk);
                }
            }
            ResourceLocation id = new ResourceLocation(Hempdustry.MOD_ID, "compat/society/" + name);
            JsonObject json = Sweep.json(files.get("data/hempdustry/recipes/" + id.getPath() + ".json")).getAsJsonObject();
            Recipe<?> recipe = RecipeManager.fromJson(id, json);
            for (Item item : BuiltInRegistries.ITEM) {
                boolean milk = item == Items.MILK_BUCKET || item.builtInRegistryHolder().is(ModTags.Items.MILK_BUCKETS);
                if (milk && item != ModItems.HEMP_MILK_BUCKET && takes(recipe, item)) {
                    findings.put(id + " " + item, "takes a milk bucket, so the pack deletes it");
                }
            }
            if (!json.toString().contains("{\"tag\":\"society:large_milk\"}")) {
                findings.put(id + " milk", "does not take the pack's own milk");
            }
            if (takes(recipe, Items.BUCKET) != name.equals("bhang_bucket")) {
                findings.put(id + " bucket", "only bhang keeps a bucket, and the pack's milk brings none");
            }
            if (name.equals("bhang_bucket") && takes(recipe, ModItems.HEMP_MILK_BUCKET)) {
                findings.put(id + " hemp milk", "would take hemp milk's bucket and an empty one for a single bucket back");
            }
            if (!ItemStack.matches(usual.getResultItem(context.getLevel().registryAccess()),
                    recipe.getResultItem(context.getLevel().registryAccess()))) {
                findings.put(id + " result", "does not make what the usual recipe makes");
            }
        }
        int seen = 0;
        for (Map.Entry<String, Path> file : files.entrySet()) {
            if (!file.getKey().startsWith("data/hempdustry/") || !file.getKey().contains("/compat/society/")) {
                continue;
            }
            seen++;
            JsonObject json = Sweep.json(file.getValue()).getAsJsonObject();
            if (!waitsOnForge(json.get("conditions"), "society")
                    || !waitsOnFabric(json.get("fabric:load_conditions"), "society")) {
                findings.put(file.getKey(), "does not wait for society on both loaders");
            }
        }
        loaded.getRecipeIds().filter(id -> id.getPath().startsWith("compat/society/"))
                .forEach(id -> findings.put(id + " loaded", "read without the mod society"));
        Sweep.atLeast(context, "files for the Society pack", seen, 5);
        Sweep.report(context, "the Society pack's milk has recipes of its own", findings, Map.of());
        context.succeed();
    }

    private static boolean takes(Recipe<?> recipe, Item item) {
        return recipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(new ItemStack(item)));
    }

    /**
     * Carry On lifts any block that keeps a block entity, with an empty sneaking hand, unless the block is in its
     * {@code carryon:block_blacklist} tag; it refuses only a block with a door's half. A three- or five-tall plant
     * keeps its record on the root, so its root came away from under its other blocks, genetics and all. Every
     * crop of ours is in the tag, which loads as nothing where Carry On is not installed.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void carryOnNeverLiftsAPlant(GameTestHelper context) {
        TagKey<Block> blacklist = TagKey.create(Registries.BLOCK, new ResourceLocation("carryon", "block_blacklist"));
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
     * Dew Drop Farmland cancels the random tick of every crop in {@code #minecraft:crops} and gives a stage each
     * watered morning instead, on its own farmland alone, so a hemp plant in a Grow Pot never grew. Its
     * {@code not_daily} tag leaves a block out of both. The tag holds every crop of ours and nothing else of ours,
     * each entry optional.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyCropKeepsItsOwnGrowthOnDailyFarmland(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            boolean crop = Sweep.ours(id) && block instanceof CropBlock;
            if (crop) {
                seen++;
            }
            if (block.defaultBlockState().is(ModTags.DewDrop.NOT_DAILY) != crop) {
                findings.put(id.toString(), crop ? "a crop, and not in the tag" : "in the tag, and no crop of ours");
            }
        }
        JsonObject file = Sweep.json(Sweep.modFiles().get("data/dew_drop_farmland_growth/tags/blocks/not_daily.json")).getAsJsonObject();
        for (JsonElement entry : file.getAsJsonArray("values")) {
            if (!entry.isJsonObject() || entry.getAsJsonObject().get("required").getAsBoolean()) {
                findings.put(entry.toString(), "a required entry in another mod's tag");
            }
        }
        Sweep.atLeast(context, "crops of ours", seen, 13);
        Sweep.report(context, "every hemp crop, and nothing else, grows by its own rules on daily farmland", findings, Map.of());
        context.succeed();
    }

    /** What one loader's conditions do with a file: wait for the mod, turn it off, or something else. */
    private enum Gate { WAITS, OFF, OTHER }

    private static Gate forgeGate(JsonElement conditions, String mod) {
        if (conditions != null && conditions.isJsonArray()) {
            for (JsonElement condition : conditions.getAsJsonArray()) {
                JsonObject c = condition.getAsJsonObject();
                if (c.has("type") && c.get("type").getAsString().equals("forge:false")) {
                    return Gate.OFF;
                }
            }
        }
        return waitsOnForge(conditions, mod) ? Gate.WAITS : Gate.OTHER;
    }

    /** Fabric's key: a file for Forge alone asks it for a mod {@code forge}, which no Fabric game has. */
    private static Gate fabricGate(JsonElement conditions, String mod) {
        if (!waitsOnFabric(conditions, mod)) {
            return Gate.OTHER;
        }
        return waitsOnFabric(conditions, "forge") ? Gate.OFF : Gate.WAITS;
    }

    /** A recipe's type, ingredients and results: what a file written once per loader must share with its twin. */
    private static String twinKey(JsonObject recipe) {
        StringBuilder key = new StringBuilder();
        for (String field : List.of("type", "ingredients", "ingredient", "result", "results")) {
            key.append(field).append('=').append(recipe.get(field)).append(';');
        }
        // A quarter bucket is 250 millibuckets on Forge and 20,250 droplets on Fabric.
        return key.toString().replace("\"amount\":20250,", "\"amount\":250,");
    }

    private static boolean waitsOnForge(JsonElement conditions, String mod) {
        if (conditions == null || !conditions.isJsonArray()) {
            return false;
        }
        for (JsonElement condition : conditions.getAsJsonArray()) {
            JsonObject c = condition.getAsJsonObject();
            if (c.has("type") && c.get("type").getAsString().equals("forge:mod_loaded")
                    && c.has("modid") && c.get("modid").getAsString().equals(mod)) {
                return true;
            }
        }
        return false;
    }

    private static boolean waitsOnFabric(JsonElement conditions, String mod) {
        if (conditions == null || !conditions.isJsonArray()) {
            return false;
        }
        for (JsonElement condition : conditions.getAsJsonArray()) {
            JsonObject c = condition.getAsJsonObject();
            if (c.has("condition") && c.get("condition").getAsString().equals("fabric:all_mods_loaded")
                    && c.has("values") && c.getAsJsonArray("values").toString().contains("\"" + mod + "\"")) {
                return true;
            }
        }
        return false;
    }

    private static TagKey<Item> tag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(namespace, path));
    }

    private static void expectIn(Map<String, String> findings, Item item, TagKey<Item> tag, boolean wanted) {
        if (item.builtInRegistryHolder().is(tag) != wanted) {
            findings.put(BuiltInRegistries.ITEM.getKey(item) + " in #" + tag.location(),
                    wanted ? "missing from the tag" : "in the tag, and should not be");
        }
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
     * <p>Warped Kush, Crimson Weed and Echo OG are listed by their seeds alone: Serene Seasons lets no crop it knows
     * grow in a biome of its {@code infertile_biomes}, and a pack that puts the Nether and the Deep Dark there left
     * the three with nowhere to grow. Their blocks are in none of its season tags, nor in {@code #minecraft:crops},
     * which other mods read as the crops they may hold to rules of their own.
     *
     * <p>Run without Serene Seasons, so its own {@code year_round_crops} is not yet inside every season's tag.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyCropAndSeedKeepsItsSeasons(GameTestHelper context) {
        Set<String> yearRound = Set.of("ruderalis_crop", "warped_kush_crop", "crimson_crop", "ender_haze_crop");
        Set<String> barrenHome = Set.of("warped_kush_crop", "crimson_crop", "echo_og_crop");
        ResourceLocation winterId = new ResourceLocation("sereneseasons", "winter_crops");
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
                findings.put(id.toString(), (seedAlone ? "listed by its seed alone" : allYear ? "grows all year" : "rests in winter") + ", wrong in " + wrong);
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
     * Hemp fibre is a Silent Gear material of its own: a binding and a cord, in the shape its builds for this version
     * read. Silent Gear hands an item to the first material that takes it, in the order of the files' paths, and its own
     * string takes all of {@code #forge:string}; so while the fibre is in that tag, our file must sort before
     * {@code string}, or hemp is only string again.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public void hempFibreIsAGearMaterialOfItsOwn(GameTestHelper context) {
        String folder = "data/hempdustry/silentgear_materials/";
        List<String> ours = Sweep.modFiles().keySet().stream().filter(name -> name.startsWith(folder)).toList();
        context.assertTrue(ours.size() == 1, "one gear material of ours, not " + ours);
        JsonObject material = Sweep.json(Sweep.modFiles().get(ours.get(0))).getAsJsonObject();
        String fibre = BuiltInRegistries.ITEM.getKey(ModItems.HEMP_FIBER).toString();
        context.assertTrue(material.get("type").getAsString().equals("silentgear:standard")
                && material.getAsJsonObject("crafting_items").getAsJsonObject("main").get("item").getAsString().equals(fibre),
                "the gear material is not made of hemp fibre in this version's shape: " + material);
        context.assertTrue(material.getAsJsonObject("stats").keySet().equals(Set.of("binding", "cord")),
                "hemp makes gear parts other than a binding and a cord: " + material.getAsJsonObject("stats").keySet());
        context.assertTrue(ModItems.HEMP_FIBER.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "string"))),
                "hemp fibre is no longer in #forge:string: this test and the file's name can be simpler");
        context.assertTrue(ours.get(0).substring(folder.length()).compareTo("string.json") < 0,
                ours.get(0) + " sorts after Silent Gear's string, which takes hemp fibre first");
        context.succeed();
    }

    /**
     * The other mods' burners, heaters and hot blocks in our tags: each optional, so a pack without the mod still
     * loads the tag whole, and lava stays in. And ours in theirs, read from the tags as the game loaded them and from the
     * files we ship: hemp flour under both flour tags Forge's mods read, every hemp seed for the birds and kept from doubling on
     * magical farmland, toasted seed as
     * Starcatcher's bait with a worm's bite, the hemp bale guarded in a Thief village, and sixteen hemp seeds pressed for
     * oil at better than any seed and worse than a peanut, and a retted stalk ground to the same fibre in every other
     * mod's grinder, more than by hand and less than in the Hemp Press.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everySmallHookForAnotherModHoldsOurs(GameTestHelper context) {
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

        for (String flour : List.of("flour", "flours", "flours/hemp")) {
            if (!ModItems.HEMP_FLOUR.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, new ResourceLocation("forge", flour)))) {
                findings.put("forge:" + flour, "has no hemp flour");
            }
        }
        for (ModCrops.Crop crop : ModCrops.ALL) {
            if (!crop.seeds().builtInRegistryHolder().is(ModTags.OtherMods.MAGICAL_FARMLAND_BLACKLISTED)) {
                findings.put("forbidden_arcanus:magical_farmland_blacklisted", "has no " + BuiltInRegistries.ITEM.getKey(crop.seeds())
                        + ", which magical farmland then doubles, as it does no seed of vanilla's");
            }
            for (TagKey<Item> food : ModTags.OtherMods.BIRD_FOODS) {
                if (!crop.seeds().builtInRegistryHolder().is(food)) {
                    findings.put(food.location().toString(), "has no " + BuiltInRegistries.ITEM.getKey(crop.seeds()));
                }
            }
        }
        if (!ModItems.TOASTED_HEMP_SEEDS.builtInRegistryHolder().is(ModTags.OtherMods.STARCATCHER_BAITS)) {
            findings.put("starcatcher:baits", "has no toasted hemp seeds");
        }
        if (!ModItems.RETTED_HEMP_STEM.builtInRegistryHolder().is(ModTags.OtherMods.CREATE_PULPIFIABLE)
                || ModItems.HEMP_STEM.builtInRegistryHolder().is(ModTags.OtherMods.CREATE_PULPIFIABLE)) {
            findings.put("create:pulpifiable", "wants the retted hemp stem, and not the raw one the mixer makes hempcrete of");
        }
        if (!ModItems.HEMP_STEM.builtInRegistryHolder().is(ModTags.OtherMods.SUPPLEMENTARIES_STRAW)) {
            findings.put("supplementaries:straw", "has no hemp stem");
        }
        if (!ModBlocks.HEMP_BALE.defaultBlockState().is(ModTags.OtherMods.THIEF_PROTECTED)) {
            findings.put("thief:break_protected/light", "has no hemp bale");
        }

        JsonObject oil = Sweep.json(files.get(
                "data/hempdustry/recipes/compat/hearthandharvest/stomping/cooking_oil_from_hemp_seeds.json")).getAsJsonObject();
        int seeds = oil.getAsJsonArray("ingredients").size();
        float perSeed = oil.getAsJsonObject("result_fluid").get("amount").getAsFloat() / seeds;
        // Hearth and Harvest's own: any eight seeds give 125 mB, four peanuts 500; the recipe with more items is tried first.
        if (perSeed <= 125.0F / 8 || perSeed >= 500.0F / 4 || seeds <= 8) {
            findings.put("hearthandharvest stomping", perSeed + " mB a seed for " + seeds
                    + " seeds, where any eight give 15.6 each and a peanut 125");
        }

        // A hand scutches a retted stalk into 6 fibre, the Hemp Press into 8; every other mod's grinder gives 6 and a half.
        Map<String, String[]> grinders = Map.of("enderio/sag_milling", new String[] {"outputs", "item"},
                "immersiveengineering/crusher", new String[] {"secondaries", "output"}, "create/crushing", new String[] {"results", ""});
        for (Map.Entry<String, String[]> grinder : grinders.entrySet()) {
            JsonObject recipe = Sweep.json(files.get("data/hempdustry/recipes/compat/" + grinder.getKey() + "/hemp_fiber.json"))
                    .getAsJsonObject();
            // Immersive Engineering writes its certain result apart from the chanced ones.
            float fibre = recipe.has("result") ? recipe.getAsJsonObject("result").get("count").getAsFloat() : 0;
            for (JsonElement output : recipe.getAsJsonArray(grinder.getValue()[0])) {
                JsonObject entry = output.getAsJsonObject();
                JsonObject stack = grinder.getValue()[1].isEmpty() ? entry : entry.getAsJsonObject(grinder.getValue()[1]);
                fibre += (entry.has("chance") ? entry.get("chance").getAsFloat() : 1.0F)
                        * (stack.has("count") ? stack.get("count").getAsFloat() : 1.0F);
            }
            if (fibre != 6.5F) {
                findings.put(grinder.getKey(), fibre + " fibre from a retted stalk, not 6 and a half");
            }
        }
        if (!Sweep.json(files.get("data/hempdustry/recipes/compat/enderio/sag_milling/hemp_fiber.json")).getAsJsonObject()
                .get("bonus").getAsString().equals("chance_only")) {
            findings.put("enderio sag_milling", "a grinding ball's bonus touches more than the half");
        }

        // Starcatcher is a Forge mod on this version, and only the Forge jar holds its pack.
        if (TestPlatform.INSTANCE.loaderName().equals("forge")) {
            JsonObject bait = Sweep.json(files.get(
                    "resourcepacks/starcatcher_bait/data/starcatcher/data_maps/item/modifiers.json")).getAsJsonObject()
                    .getAsJsonObject("values");
            if (!bait.has("hempdustry:toasted_hemp_seeds") || !bait.getAsJsonArray("hempdustry:toasted_hemp_seeds").get(0)
                    .getAsJsonObject().get("type").getAsString().equals("starcatcher:adjust_lure_time")) {
                findings.put("starcatcher data map", "toasted hemp seed has no lure time: " + bait);
            }
        }
        // Another mod's data map is read by type, and its loader warns of a file whose type nobody registered before
        // reading any condition in it: such a file goes in a pack added only beside its mod, never in the mod's data.
        for (String path : files.keySet()) {
            if (path.startsWith("data/") && path.contains("/data_maps/")) {
                findings.put(path, "a data map of another mod in our own data: warned of wherever that mod is missing");
            }
        }
        Sweep.report(context, "every hook into another mod holds what it is for", findings, Map.of());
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
                    key + " does not carry wild Ender Haze");
            while (steps.size() <= plants) {
                steps.add(net.minecraft.core.HolderSet.direct());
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

    /**
     * Mods that scatter "every flower in the game" find one as a {@code FlowerBlock} or in
     * {@code #minecraft:small_flowers}: Random Bone Meal Flowers swaps each flower bone meal grows on grass for one of
     * them, set down with no survival check. Of ours only Wild Purple Kush and Wild Cherry Wine may be found that way, a
     * lucky meadow find; White Widow keeps to the pale garden and Maui Wowie to the sea floor. The two kept out are
     * still shaped, offset and stewed as a vanilla flower, so nothing else about them changed.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void onlyPurpleKushAndCherryWineAreFlowersToOtherMods(GameTestHelper context) {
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
            if (stew == null || stew.getEffectDuration() != 20) {
                findings.put(id, "lost the stew effect of a second a vanilla flower would carry");
            }
        }
        Sweep.report(context, "only Wild Purple Kush and Wild Cherry Wine are flowers to other mods, and the rest of"
                + " our small wild flowers are still shaped and stewed as one", findings, Map.of());
        context.succeed();
    }

    /**
     * Packing Tape boxes a block with its block entity and sets it down elsewhere, one block at a time. Every block
     * entity of ours that stands for more than its own block is on the tape's list of those it leaves alone: the root of
     * a plant two or three blocks tall, and the Hemp Bed.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void packingTapeLeavesPlantsAndBedsWhole(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(Hempdustry.MOD_ID)) {
                continue;
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                boolean several = state.hasProperty(BlockStateProperties.BED_PART) || block instanceof CropBlock;
                if (!several || !state.hasBlockEntity()) {
                    continue;
                }
                var entity = ((net.minecraft.world.level.block.EntityBlock) block).newBlockEntity(BlockPos.ZERO, state);
                if (entity == null) {
                    // The blocks above a plant's root keep no record, so the tape does not touch them.
                    continue;
                }
                seen++;
                if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.wrapAsHolder(entity.getType()).is(ModTags.OtherMods.PACKING_TAPE_BLACKLIST)) {
                    findings.put(id.toString(), "a tape lifts one block of it and leaves the rest");
                    break;
                }
            }
        }
        Sweep.atLeast(context, "states of plants and beds with a block entity", seen, 20);
        Sweep.report(context, "Packing Tape leaves every plant and bed of ours whole", findings, Map.of());
        context.succeed();
    }

    /** Every living plant of ours, sown or wild, breaks where Ad Astra breaks vanilla's crops and flowers for want of air. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyPlantDiesWithoutAir(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(Hempdustry.MOD_ID)) {
                continue;
            }
            boolean plant = block instanceof net.minecraft.world.level.block.BushBlock;
            seen += plant ? 1 : 0;
            if (plant != block.defaultBlockState().is(ModTags.OtherMods.DESTROYED_IN_SPACE)) {
                findings.put(id.toString(), plant ? "stands in a vacuum where wheat breaks" : "is no plant, and is destroyed in space");
            }
        }
        Sweep.atLeast(context, "plants of ours", seen, 15);
        Sweep.report(context, "every plant of ours dies without air", findings, Map.of());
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
        String chemotypeType = ChemotypeIngredient.ID.toString();
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            String path = file.getKey();
            if (!path.startsWith("data/") || !path.contains("/recipes/") || !path.endsWith(".json")) {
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
                ResourceLocation id = ResourceLocation.tryParse(written.get("item").getAsString());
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
                            new ResourceLocation(ingredient.get("item").getAsString())));
                } else if (ingredient.has("items")) {
                    for (JsonElement item : ingredient.getAsJsonArray("items")) {
                        names |= StampedItem.isStamped(BuiltInRegistries.ITEM.get(new ResourceLocation(item.getAsString())));
                    }
                }
                if (!names) {
                    continue;
                }
                String kind = ingredient.has("type") ? ingredient.get("type").getAsString() : "";
                if (kind.equals(chemotypeType) && ingredient.has("chemotype")) {
                    taken.add(Chemotype.CODEC.parse(JsonOps.INSTANCE, ingredient.get("chemotype")).result().orElseThrow());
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
                ItemStack made = RecipeJson.stack(written);
                if (Chemotype.of(made) != only) {
                    findings.put(path, "takes " + only.getSerializedName() + " and makes "
                            + Chemotype.of(made).getSerializedName() + " " + written.get("item").getAsString());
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
            } else if (object.has("ingredient")) {
                ingredientObjects(object.get("ingredient"), into);
            }
        }
    }

    /** Every object in {@code json} that names an item by {@code item}: how a recipe writes an item stack. */
    private static void stacksIn(JsonElement json, List<JsonObject> into) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(element -> stacksIn(element, into));
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (object.has("item") && object.get("item").isJsonPrimitive()) {
                into.add(object);
            }
            object.entrySet().forEach(entry -> stacksIn(entry.getValue(), into));
        }
    }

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

    /**
     * Every bud a recipe of ours for another mod's machine makes (a Botany Pot, the Garden Cloche, the Planting
     * Station) is the bud a harvest with no plant record gives: Mids, the Mid band, and the resin step its strain
     * sieves at with none written. Those machines grow no plant of ours, so there is no record to roll; and a bud
     * with nothing written on it reads Dank, which made a pot better than an untended field.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBudARecipeForAnotherModMakesIsARecordlessHarvests(GameTestHelper context) {
        HolderLookup.Provider registries = context.getLevel().registryAccess();
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            String path = file.getKey();
            if (!path.startsWith("data/") || !path.contains("/recipes/") || !path.endsWith(".json")) {
                continue;
            }
            JsonObject recipe = Sweep.json(file.getValue()).getAsJsonObject();
            if (!path.startsWith("data/hempdustry/recipes/compat/")) {
                continue;
            }
            List<JsonObject> stacks = new ArrayList<>();
            stacksIn(recipe, stacks);
            for (JsonObject written : stacks) {
                ResourceLocation id = ResourceLocation.tryParse(written.get("item").getAsString());
                Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                boolean bud = Strain.fromBuds(registries, item)
                        .filter(strain -> strain.value().wildFlower().isPresent())
                        .isPresent();
                if (!bud) {
                    continue;
                }
                seen++;
                String where = path + " -> " + id;
                ItemStack stack = RecipeJson.stack(written);
                ItemStack harvest = Tiers.stamp(new ItemStack(item, stack.getCount()), BudTier.MIDS);
                if (!ItemStack.isSameItemSameTags(stack, harvest)) {
                    findings.put(where, "makes a " + BudTier.of(stack) + " bud of band " + PotencyBand.of(stack)
                            + ", resin " + ResinStep.of(stack) + " (" + stack.getTag() + "), where a harvest"
                            + " with no record gives " + BudTier.of(harvest) + ", " + PotencyBand.of(harvest) + ", "
                            + ResinStep.of(harvest) + " (" + harvest.getTag() + ")");
                }
            }
        }
        Sweep.atLeast(context, "buds made by recipes for other mods' machines", seen, 21);
        Sweep.report(context, "every bud a recipe for another mod makes is a harvest with no record", findings, Map.of());
        context.succeed();
    }
}
