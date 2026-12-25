package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.item.ModItems;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.ResinStep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.Property;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.TallHemp;
import com.warlonmhite.hempdustry.block.custom.TriplePlantSegment;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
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
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.item.custom.StampedItem;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.strain.Chemotype;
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

    /** Partners whose recipes only Fabric can read: Create is there on Minecraft 26.3 as Create Fly alone. */
    private static final Set<String> ON_FABRIC_ONLY = Set.of("create");

    /** A random that lands every roll, so one random tick certainly grows the plant. */
    private static final RandomSource HIT = new SingleThreadedRandomSource(0L) {
        @Override
        public float nextFloat() {
            return 0.0F;
        }
    };

    public static void everyBlockOfAPlantTellsItsTrueAge(GameTestHelper context) {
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
    public static void everyBlockOfAPlantAnswersBoneMealAsItsRoot(GameTestHelper context) {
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
                if (age == 0 && !crop.isValidBonemealTarget(world, context.absolutePos(CROP), root,
                        BonemealSource.INTERACTION)) {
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
                    boolean takes = crop.isValidBonemealTarget(world, context.absolutePos(CROP.above(up)), state,
                            BonemealSource.INTERACTION);
                    if (takes != age < crop.getMaxAge()) {
                        findings.put(state.toString(), "block " + up + " of the plant "
                                + (takes ? "takes" : "refuses") + " bone meal at age " + age);
                    }
                    seen++;
                }
                if (age >= crop.getMaxAge()) {
                    break;
                }
                crop.performBonemeal(world, HIT, context.absolutePos(CROP), root, BonemealSource.INTERACTION);
            }
        }
        Sweep.atLeast(context, "tall crops", crops, 3);
        Sweep.atLeast(context, "tall crops that grow by bone meal", crops - refusers, 3);
        Sweep.atLeast(context, "blocks of growing and ripe plants", seen, 30);
        Sweep.report(context, "every block of a plant answers bone meal as its root", findings, Map.of());
        context.succeed();
    }

    public static void onlyTheRootIsTheRoot(GameTestHelper context) {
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
     * ({@code neoforge:never}, or Fabric's {@code not} of {@code true}) when the partner writes it differently there, as Farmer's
     * Delight writes its knife; then the other loader must wait for the mod, and a twin with the same type,
     * ingredients and results must load on the loader this one is off for, so no recipe exists on one loader
     * only by accident. A file both loaders turn off is dead data. A partner with a build on Fabric alone
     * ({@link #ON_FABRIC_ONLY}) needs no twin.
     */
    public static void everyRecipeForAnotherModWaitsForIt(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        // What a loader-only file needs a twin of: the recipe without its conditions and its loader's own form.
        Map<String, Set<String>> loadedOnNeoForgeOnly = new TreeMap<>();
        Map<String, Set<String>> loadedOnFabricOnly = new TreeMap<>();
        Set<String> fabricPartner = new TreeSet<>();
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
                if (ON_FABRIC_ONLY.contains(mod)) {
                    fabricPartner.add(path);
                }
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
                fabricOnly.getValue().stream().filter(path -> !fabricPartner.contains(path)).forEach(path -> findings.put(path, "loads on Fabric only, and no file "
                        + "loading on NeoForge only has its type, ingredients and results"));
            }
        }
        // On Minecraft 26.3 the partners with recipes are Farmer's Delight (Refabricated), which writes its knife the
        // same way on every loader it has, and Create Fly, so no file here is written once per loader.
        Sweep.atLeast(context, "recipes for other mods' machines", seen, 13);
        Sweep.report(context, "every recipe for another mod's machine loads only with that mod", findings, Map.of());
        context.succeed();
    }

    /**
     * Each small hook into another mod holds what it is for, read from the tags as the game loaded them and from the
     * files we ship: hemp flour under the plural flour tag the newer mods read; every hemp seed in the foods of other
     * mods' birds and in Rustic Delight's cooking oil; toasted seed as Starcatcher's bait, with a worm's bite; the hemp bale guarded in a Thief village;
     * the other mods' burners and hot blocks in the tags that ask what is hot, each of them optional.
     */
    public static void everySmallHookForAnotherModHoldsOurs(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        if (!ModItems.HEMP_FLOUR.builtInRegistryHolder().is(ModTags.Conventional.FLOURS_PLURAL)) {
            findings.put("c:flours", "has no hemp flour");
        }
        if (!ModItems.TOASTED_HEMP_SEEDS.builtInRegistryHolder().is(ModTags.OtherMods.STARCATCHER_BAITS)) {
            findings.put("starcatcher:baits", "has no toasted hemp seeds");
        }
        if (!ModItems.RETTED_HEMP_STEM.builtInRegistryHolder().is(ModTags.OtherMods.CREATE_PULPIFIABLE)) {
            findings.put("create:pulpifiable", "has no retted hemp stem");
        }
        if (!ModBlocks.HEMP_BALE.defaultBlockState().is(ModTags.OtherMods.THIEF_PROTECTED)) {
            findings.put("thief:break_protected/light", "has no hemp bale");
        }
        List<TagKey<net.minecraft.world.item.Item>> seedTags = new ArrayList<>(ModTags.OtherMods.BIRD_FOODS);
        seedTags.add(ModTags.OtherMods.COOKING_OIL_INGREDIENTS);
        for (TagKey<net.minecraft.world.item.Item> seedTag : seedTags) {
            for (ModCrops.Crop crop : ModCrops.ALL) {
                if (!crop.seeds().builtInRegistryHolder().is(seedTag)) {
                    findings.put(seedTag.location().toString(), "has no " + crop.seeds());
                }
            }
        }

        Map<String, Path> files = Sweep.modFiles();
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
            int named = tag.equals("heat_sources") ? 111 : 34;
            if (others < named) {
                findings.put(tag, "holds " + others + " other mods' blocks, fewer than the " + named + " named");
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
            if (type.equals("neoforge:never")) {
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

    public static void growingAsksTheLoaderAndTellsIt(GameTestHelper context) {
        TestPlatform.CropGrowthProbe probe = TestPlatform.INSTANCE.cropGrowthProbe();
        if (probe == null) {
            context.succeed(); // no crop-growth events on this loader
            return;
        }
        context.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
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
    public static void aPlantWithNoRoomToGrowTellsNobodyItGrew(GameTestHelper context) {
        TestPlatform.CropGrowthProbe probe = TestPlatform.INSTANCE.cropGrowthProbe();
        if (probe == null) {
            context.succeed(); // no crop-growth events on this loader
            return;
        }
        context.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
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
    public static void everyCropAsksTheLoaderBeforeItGrows(GameTestHelper context) {
        TestPlatform.CropGrowthProbe probe = TestPlatform.INSTANCE.cropGrowthProbe();
        if (probe == null) {
            context.succeed(); // no crop-growth events on this loader
            return;
        }
        List<BlockState> soils = List.of(
                Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE),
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
                    pos, new net.minecraft.world.level.block.entity.FurnaceBlockEntity(pos.east(), Blocks.FURNACE.defaultBlockState()), null, ItemStack.EMPTY));
            asks.put("vanilla's dropResources without a block entity", () -> Block.getDrops(root, world, pos, null, null, ItemStack.EMPTY));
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
    public static void everySeedAVillagerPlantsStandsOnFarmland(GameTestHelper context) {
        context.setBlock(SOIL, Blocks.FARMLAND);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.VILLAGER_PLANTABLE_SEEDS)) {
            Identifier id = BuiltInRegistries.ITEM.getKey(holder.value());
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
    public static void carryOnNeverLiftsAPlant(GameTestHelper context) {
        TagKey<Block> blacklist = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("carryon", "block_blacklist"));
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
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
    public static void everyCropAndSeedKeepsItsSeasons(GameTestHelper context) {
        Set<String> yearRound = Set.of("ruderalis_crop", "warped_kush_crop", "crimson_crop", "ender_haze_crop");
        Set<String> barrenHome = Set.of("warped_kush_crop", "crimson_crop", "echo_og_crop");
        Identifier winterId = Identifier.fromNamespaceAndPath("sereneseasons", "winter_crops");
        TagKey<Block> winter = TagKey.create(Registries.BLOCK, winterId);
        TagKey<Item> winterSeeds = TagKey.create(Registries.ITEM, winterId);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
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
     * Mods that scatter "every flower in the game" find one as a {@code FlowerBlock} or in
     * {@code #minecraft:small_flowers}: Random Bone Meal Flowers swaps each flower bone meal grows on grass for one of
     * them, set down with no survival check. Of ours only Wild Purple Kush and Wild Cherry Wine may be found that way, a
     * lucky meadow find; White Widow keeps to the pale garden and Maui Wowie to the sea floor. The two kept out are
     * still shaped, offset and stewed as a vanilla flower, so nothing else about them changed.
     */
    public static void onlyPurpleKushAndCherryWineAreFlowersToOtherMods(GameTestHelper context) {
        Set<Block> scattered = Set.of(ModBlocks.INDICA_FLOWER, ModBlocks.CHERRY_WINE_FLOWER);
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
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
    public static void aBiomeLeftOutOfAWildHomeGrowsNoneOfThatStrain(GameTestHelper context) {
        var biomes = context.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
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
        for (var biome : biomes.listElements().toList()) {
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
                        findings.put(biome.key().identifier() + " " + key.identifier(), wanted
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
                    key.identifier() + " does not carry wild Ender Haze");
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

    /**
     * Every recipe of ours for another mod's machine that makes stamped matter (decarboxylated, washed or
     * scorched hemp, schwag, charas, a leaf) takes its stamped input of one chemotype only and writes that one
     * on what it makes. Another mod's machine gives the result as the file writes it, never assembled, so a
     * recipe taking every chemotype could only give one: Create's fan washed a CBD batch into THC.
     */
    public static void everyRecipeForAnotherModKeepsTheChemotype(GameTestHelper context) {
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
                Identifier id = Identifier.tryParse(written.get("id").getAsString());
                if (id != null && BuiltInRegistries.ITEM.getValue(id) instanceof StampedItem) {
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
                    names = BuiltInRegistries.ITEM.getValue(Identifier.parse(ingredient.get("item").getAsString()))
                            instanceof StampedItem;
                } else if (ingredient.has("items")) {
                    JsonElement items = ingredient.get("items");
                    for (JsonElement item : items.isJsonArray() ? items.getAsJsonArray().asList() : List.of(items)) {
                        names |= BuiltInRegistries.ITEM.getValue(Identifier.parse(item.getAsString())) instanceof StampedItem;
                    }
                }
                if (!names) {
                    continue;
                }
                String kind = ingredient.has("fabric:type") ? ingredient.get("fabric:type").getAsString()
                        : ingredient.has("type") ? ingredient.get("type").getAsString() : "";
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

    /**
     * Mekanism's crusher makes two bio fuel of a hemp bud, a leaf or a stem, as it does of its own crops, in the shape
     * its builds for this version read: a count beside a plain ingredient. Its seeds already go through {@code c:seeds}.
     */
    public static void aCrusherMakesBioFuelOfHemp(GameTestHelper context) {
        String folder = "data/hempdustry/recipe/compat/mekanism/crushing/";
        Set<String> crushed = new TreeSet<>();
        for (Map.Entry<String, Path> file : Sweep.modFiles().entrySet()) {
            if (!file.getKey().startsWith(folder)) {
                continue;
            }
            JsonObject recipe = Sweep.json(file.getValue()).getAsJsonObject();
            JsonObject input = recipe.getAsJsonObject("input");
            JsonObject output = recipe.getAsJsonObject("output");
            context.assertTrue(recipe.get("type").getAsString().equals("mekanism:crushing") && input.get("count").getAsInt() == 1
                            && output.get("id").getAsString().equals("mekanism:bio_fuel") && output.get("count").getAsInt() == 2,
                    file.getKey() + " is not one hemp into two bio fuel: " + recipe);
            crushed.add(input.get("ingredient").getAsString());
        }
        context.assertTrue(crushed.equals(Set.of("#c:crops/hemp", "hempdustry:hemp_stem")), "the crusher takes " + crushed);
        TagKey<Item> crops = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "crops/hemp"));
        context.assertTrue(ModItems.INDICA_BUDS.builtInRegistryHolder().is(crops) && ModItems.HEMP_LEAF.builtInRegistryHolder().is(crops),
                "#c:crops/hemp has lost the buds or the leaf");
        context.succeed();
    }

    /**
     * Hemp fibre is a Silent Gear material of its own: a binding and a cord, in the shape its builds for this version
     * read (the ingredient a plain item id, armour worn by its {@code equippable}). Silent Gear alone reads the file and
     * a game without it says nothing, so a wrong shape would only show as hemp missing from its blueprints.
     */
    public static void hempFibreIsAGearMaterialOfItsOwn(GameTestHelper context) {
        String folder = "data/hempdustry/silentgear_materials/";
        List<String> ours = Sweep.modFiles().keySet().stream().filter(name -> name.startsWith(folder)).toList();
        context.assertTrue(ours.size() == 1, "one gear material of ours, not " + ours);
        JsonObject material = Sweep.json(Sweep.modFiles().get(ours.getFirst())).getAsJsonObject();
        JsonElement ingredient = material.getAsJsonObject("crafting").get("ingredient");
        context.assertTrue(material.get("type").getAsString().equals("silentgear:simple") && ingredient.isJsonPrimitive()
                        && ingredient.getAsString().equals(BuiltInRegistries.ITEM.getKey(ModItems.HEMP_FIBER).toString()),
                "the gear material is not made of hemp fibre in this version's shape: " + material);
        context.assertTrue(material.getAsJsonObject("properties").keySet().equals(Set.of("silentgear:binding", "silentgear:cord")),
                "hemp makes gear parts other than a binding and a cord: " + material.getAsJsonObject("properties").keySet());
        context.assertTrue(material.getAsJsonObject("display").has("equippable"), "hemp on armour has no layer to draw: " + material);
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
        } else if (json.isJsonPrimitive() && !json.getAsString().startsWith("#")) {
            JsonObject plain = new JsonObject();
            plain.add("item", json);
            into.add(plain);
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
}
