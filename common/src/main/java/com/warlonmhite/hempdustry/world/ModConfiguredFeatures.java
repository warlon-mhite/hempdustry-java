package com.warlonmhite.hempdustry.world;

import com.warlonmhite.hempdustry.util.ModTags;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockColumnConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.Fluids;
import java.util.ArrayList;
import java.util.List;

public class ModConfiguredFeatures {

    public static final ResourceKey<ConfiguredFeature<?, ?>> INDICA_KEY = registerKey("indica");
    public static final ResourceKey<ConfiguredFeature<?, ?>> INDICA_CAVE_KEY = registerKey("indica_cave");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_KEY = registerKey("sativa");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_SPARSE_KEY = registerKey("sativa_sparse");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_RARE_KEY = registerKey("sativa_rare");
    public static final ResourceKey<ConfiguredFeature<?, ?>> BELDIA_KEY = registerKey("beldia");

    /**
     * What a wild column asks of its room: nothing, since the filter of its patch has asked for air for every block of
     * it. Vanilla's column reads one block further than it is tall, and cuts itself short when that one is taken, so
     * asking for air here too left a lone root in a gap exactly as high as the plant.
     */
    private static final BlockPredicate COLUMN_ROOM = BlockPredicate.alwaysTrue();

    /** Vanilla sugar cane's patch shape: 20 tries within 4 blocks, all on the centre's level. */
    private static final int BELDIA_TRIES = 20;
    /** A wild Echo OG patch round one city floor: tries within 2 blocks, on its level. */
    private static final int ECHO_OG_TRIES = 3;
    /** Where a wild Echo OG may stand: air for both halves, sculk under the root. */
    static final BlockPredicate ECHO_OG_ROOM = BlockPredicate.allOf(
            BlockPredicate.ONLY_IN_AIR_PREDICATE,
            BlockPredicate.matchesBlocks(new Vec3i(0, 1, 0), Blocks.AIR),
            BlockPredicate.matchesTag(new Vec3i(0, -1, 0), ModTags.Blocks.ECHO_OG_SOIL));
    public static final ResourceKey<ConfiguredFeature<?, ?>> DITCHWEED_KEY = registerKey("ditchweed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> DITCHWEED_FIELD_KEY = registerKey("ditchweed_field");
    public static final ResourceKey<ConfiguredFeature<?, ?>> WARPED_KUSH_KEY = registerKey("warped_kush");
    public static final ResourceKey<ConfiguredFeature<?, ?>> RUDERALIS_KEY = registerKey("ruderalis");
    public static final ResourceKey<ConfiguredFeature<?, ?>> CRIMSON_KEY = registerKey("crimson");
    public static final ResourceKey<ConfiguredFeature<?, ?>> ENDER_HAZE_KEY = registerKey("ender_haze");
    public static final ResourceKey<ConfiguredFeature<?, ?>> ECHO_OG_KEY = registerKey("echo_og");
    public static final ResourceKey<ConfiguredFeature<?, ?>> CHERRY_WINE_KEY = registerKey("cherry_wine");
    public static final ResourceKey<ConfiguredFeature<?, ?>> WHITE_WIDOW_KEY = registerKey("white_widow");
    public static final ResourceKey<ConfiguredFeature<?, ?>> MAUI_WOWIE_KEY = registerKey("maui_wowie");

    /** A handful of plants on one stretch of an island: tries within three blocks, on the centre's level or one off. */
    private static final int ENDER_HAZE_TRIES = 8;

    /** A few plants under one cap of a huge fungus: tries within three blocks, most of them misses. */
    private static final int CRIMSON_TRIES = 12;

    /** A relict stand is a weed or two, never a field: a handful of tries within two blocks. */
    private static final int RUDERALIS_TRIES = 6;

    /** Vanilla sugar cane's patch shape: 20 tries within 4 blocks, all on the centre's level. */
    private static final int DITCHWEED_TRIES = 20;

    /**
     * A clump of Ditchweed on open ground: a few tries within three blocks, on the centre's level or one off,
     * as feral hemp stands in small knots along a field's edge. Most tries land on the plains' own grass.
     */
    static final int DITCHWEED_FIELD_TRIES = 10;
    private static final int DITCHWEED_FIELD_SPREAD = 3;

    /**
     * A wild patch is usually small and one in ten is a big one — vanilla's own 64-try flower
     * patch. Most tries land nothing: a try only counts where the offset's {@code dy} is 0 and the
     * spot is still air, and the grass vanilla has already placed takes most of the air. Measured
     * with {@code /place feature} in real terrain, a try lands about 0.1 plants in plains and less
     * in savanna, so 24 tries gives 1-4 plants in most patches and 64 gives the lucky 6-8.
     * A single fixed {@code tries} cannot give that shape: anything high enough for the lucky tail
     * makes it the norm on bare ground. Vanilla uses two features for the same job (a common and a
     * rare melon or berry patch); a selector does it inside one, so no id changes.
     */
    private static final int SMALL_TRIES = 24;
    private static final int BIG_TRIES = 64;
    private static final float BIG_CHANCE = 0.1F;

    public static ResourceKey<ConfiguredFeature<?, ?>> registerKey(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
    }

    public static void bootstrap(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        // Surface: a small patch on the ground, now and then a big one.
        register(context, INDICA_KEY, wildPatch(ModBlocks.INDICA_FLOWER));

        // Caves: a single flower; the cave placed feature scatters these across cave
        // floors, and SimpleBlockFeature's own canSurvive check keeps them on valid
        // ground (moss/dirt) rather than bare stone.
        register(context, INDICA_CAVE_KEY, Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(ModBlocks.INDICA_FLOWER)));

        // Wild Lemon Haze. Sativa is a sun plant — no cave counterpart, unlike indica. Three
        // surface tiers, thinning out as the ground gets harsher; each is paired with a rarity in
        // ModPlacedFeatures and a biome tag, and the three biome tags are kept strictly disjoint
        // so nothing ever generates twice.
        //
        //   sativa        savanna & warm open grassland — the strain's home range, and the only
        //                 sativa tier with a lucky big patch
        //   sativa_sparse wooded badlands & arid scrub  — it hangs on (1-3 plants)
        //   sativa_rare   badlands & eroded badlands    — a straggly plant, often none
        register(context, SATIVA_KEY, wildPatch(ModBlocks.SATIVA_FLOWER));
        register(context, SATIVA_SPARSE_KEY, patch(ModBlocks.SATIVA_FLOWER, 6));
        register(context, SATIVA_RARE_KEY, patch(ModBlocks.SATIVA_FLOWER, 3));

        // Wild Beldía is the crop itself, ripe, standing where sugar cane would: on sand with water
        // right beside it, so a desert riverbank. BLOCK_COLUMN puts the LOWER and the UPPER down
        // together, and the filter wants air for both, so a plant is never cut short to a lone half.
        //
        // The ground test is #hempdustry:beldia_soil -- the plant's own survival rule, so a modded
        // desert's sands work -- and it is asked directly rather than through wouldSurvive, because a
        // crop's canSurvive also reads light and worldgen has none yet. The water is vanilla's own four
        // offsets from nearWaterPredicate. InBeldiaBiome then checks each plant's own biome,
        // since the patch spreads past its centre's -- see that class. A desert shore grows it too.
        BlockState ripe = ModBlocks.BELDIA_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, BELDIA_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(BELDIA_TRIES, 4, 0,
                PlacementUtils.inlinePlaced(Feature.BLOCK_COLUMN,
                        new BlockColumnConfiguration(List.of(
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripe.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER))),
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripe.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER)))),
                                Direction.UP, COLUMN_ROOM, false),
                        BlockPredicateFilter.forPredicate(BlockPredicate.allOf(
                                BlockPredicate.ONLY_IN_AIR_PREDICATE,
                                BlockPredicate.matchesBlocks(new Vec3i(0, 1, 0), Blocks.AIR),
                                BlockPredicate.matchesTag(new Vec3i(0, -1, 0), ModTags.Blocks.BELDIA_SOIL),
                                BlockPredicate.anyOf(
                                        BlockPredicate.matchesFluids(new Vec3i(1, -1, 0), Fluids.WATER, Fluids.FLOWING_WATER),
                                        BlockPredicate.matchesFluids(new Vec3i(-1, -1, 0), Fluids.WATER, Fluids.FLOWING_WATER),
                                        BlockPredicate.matchesFluids(new Vec3i(0, -1, 1), Fluids.WATER, Fluids.FLOWING_WATER),
                                        BlockPredicate.matchesFluids(new Vec3i(0, -1, -1), Fluids.WATER, Fluids.FLOWING_WATER)))),
                        ModPlacementModifiers.InBeldiaBiomePlacementModifier.INSTANCE)));

        // Wild Cherry Wine: a flower of its own, as Wild Purple Kush is.
        register(context, CHERRY_WINE_KEY, wildPatch(ModBlocks.CHERRY_WINE_FLOWER));

        // Wild White Widow: a flower of its own, as Wild Purple Kush is. It generates closed and
        // opens at its first night's random tick, as a flower set down by day would.
        register(context, WHITE_WIDOW_KEY, wildPatch(ModBlocks.WHITE_WIDOW_FLOWER, 3));

        // Wild Maui Wowie: a flower of its own, set into the sea; the block holds the water it replaces.
        // Purple Kush's wild patch, but each plant stands in the shallows rather than in air.
        register(context, MAUI_WOWIE_KEY, wildPatch(ModBlocks.MAUI_WOWIE_FLOWER, ModPlacedFeatures.shallows()));

        // Ditchweed — feral Industrial Hemp — grows where escaped fibre crops do, along water. So it
        // is placed exactly as sugar cane is: each plant must stand on its ground with water beside
        // that ground, vanilla's own filter, which is why most tries of a patch land nothing.
        register(context, DITCHWEED_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(DITCHWEED_TRIES, 4, 0,
                PlacementUtils.inlinePlaced(Feature.SIMPLE_BLOCK,
                        new SimpleBlockConfiguration(BlockStateProvider.simple(ModBlocks.DITCHWEED)),
                        nearWaterPredicate(ModBlocks.DITCHWEED))));
        // ...and on open ground too, with no water near: the field margins, roadsides and fallow ground
        // where feral hemp of old fibre fields stands. The plant only has to stand there, both halves in air.
        register(context, DITCHWEED_FIELD_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(DITCHWEED_FIELD_TRIES,
                DITCHWEED_FIELD_SPREAD, 1,
                PlacementUtils.inlinePlaced(Feature.SIMPLE_BLOCK,
                        new SimpleBlockConfiguration(BlockStateProvider.simple(ModBlocks.DITCHWEED)),
                        BlockPredicateFilter.forPredicate(BlockPredicate.allOf(
                                BlockPredicate.ONLY_IN_AIR_PREDICATE,
                                BlockPredicate.wouldSurvive(ModBlocks.DITCHWEED.defaultBlockState(), BlockPos.ZERO))))));

        // Warped Kush grows wild as its own crop, RIPE: the Nether's wild plants are always ready.
        // SimpleBlockFeature only places both halves of a vanilla DoublePlantBlock, so a two-layer
        // BLOCK_COLUMN puts down the LOWER and the UPPER at age 7 together; the filter wants warped
        // nylium under it and air for both halves, so a column is never cut short to a lone half.
        BlockState ripeWarped = ModBlocks.WARPED_KUSH_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, WARPED_KUSH_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(8, 3, 1,
                PlacementUtils.inlinePlaced(Feature.BLOCK_COLUMN,
                        new BlockColumnConfiguration(List.of(
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripeWarped.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER))),
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripeWarped.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER)))),
                                Direction.UP, COLUMN_ROOM, false),
                        BlockPredicateFilter.forPredicate(BlockPredicate.allOf(
                                BlockPredicate.ONLY_IN_AIR_PREDICATE,
                                BlockPredicate.matchesBlocks(new Vec3i(0, 1, 0), Blocks.AIR),
                                BlockPredicate.matchesBlocks(new Vec3i(0, -1, 0), Blocks.WARPED_NYLIUM))))));

        // Ruderalis grows wild as its own crop, RIPE, so one find is a bud and the four seeds that
        // start a patch. One block tall, so a SIMPLE_BLOCK does it -- and the filter is vanilla's own
        // "would this survive here", which asks the block itself: the sniffer-diggable soils, and
        // nothing about light, since this plant stands in the dark rather than breaking (see
        // RuderalisCropBlock). RANDOM_PATCH, never Feature.FLOWER -- a FLOWER feature is a bone-meal
        // recipe for whatever biome it lands in, and the rarest seeds in the mod would fall out of a
        // stack of bone meal in every taiga.
        //
        // ONLY_IN_AIR_PREDICATE is in the filter by hand: naming any placement modifier here loses
        // the one onlyWhenEmpty(feature, config) would have added, and without it the patch writes
        // over the ferns, berry bushes and snow layers a taiga is full of.
        register(context, RUDERALIS_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(RUDERALIS_TRIES, 2, 1,
                PlacementUtils.inlinePlaced(Feature.SIMPLE_BLOCK,
                        new SimpleBlockConfiguration(BlockStateProvider.simple(
                                ModBlocks.RUDERALIS_CROP.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE))),
                        BlockPredicateFilter.forPredicate(BlockPredicate.allOf(
                                BlockPredicate.ONLY_IN_AIR_PREDICATE,
                                BlockPredicate.wouldSurvive(
                                        ModBlocks.RUDERALIS_CROP.defaultBlockState(), BlockPos.ZERO))))));

        // Crimson Weed grows wild as its own crop, RIPE, hanging from the crimson forest's canopy.
        // Warped Kush's two-layer BLOCK_COLUMN turned DOWN: the root (UPPER) at the patch's spot, the
        // tip (LOWER) under it. The filter wants a canopy block over the root and air for both halves,
        // so a column is never cut short to a lone half -- and never hangs under a warped wart block,
        // netherrack or anything else a live world would pop it off but chunk generation would not.
        BlockState ripeCrimson = ModBlocks.CRIMSON_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, CRIMSON_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(CRIMSON_TRIES, 3, 1,
                PlacementUtils.inlinePlaced(Feature.BLOCK_COLUMN,
                        new BlockColumnConfiguration(List.of(
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripeCrimson.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER))),
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripeCrimson.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER)))),
                                Direction.DOWN, COLUMN_ROOM, false),
                        BlockPredicateFilter.forPredicate(BlockPredicate.allOf(
                                BlockPredicate.ONLY_IN_AIR_PREDICATE,
                                BlockPredicate.matchesBlocks(new Vec3i(0, -1, 0), Blocks.AIR),
                                BlockPredicate.matchesTag(new Vec3i(0, 1, 0), ModTags.Blocks.CRIMSON_CANOPY))))));

        // Ender Haze grows wild as its own crop, RIPE, on the outer End islands: a BLOCK_COLUMN of all
        // five segments, root first. The filter wants its soil under the root and air for all five, so
        // a column is never cut short -- chunk generation runs no shape updates, so nothing would pop a
        // short or misplaced plant afterwards.
        BlockState ripeEnderHaze = ModBlocks.ENDER_HAZE_CROP.defaultBlockState().setValue(EnderHazeCropBlock.AGE, EnderHazeCropBlock.MAX_AGE);
        List<BlockColumnConfiguration.Layer> enderHazeLayers = new ArrayList<>();
        List<BlockPredicate> enderHazeRoom = new ArrayList<>(List.of(
                BlockPredicate.ONLY_IN_AIR_PREDICATE,
                BlockPredicate.matchesTag(new Vec3i(0, -1, 0), ModTags.Blocks.ENDER_HAZE_SOIL)));
        for (int segment = 0; segment < EnderHazeCropBlock.HEIGHT; segment++) {
            enderHazeLayers.add(BlockColumnConfiguration.layer(ConstantInt.of(1),
                    BlockStateProvider.simple(ripeEnderHaze.setValue(EnderHazeCropBlock.SEGMENT, segment))));
            if (segment > 0) {
                enderHazeRoom.add(BlockPredicate.matchesBlocks(new Vec3i(0, segment, 0), Blocks.AIR));
            }
        }
        register(context, ENDER_HAZE_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(ENDER_HAZE_TRIES, 3, 1,
                PlacementUtils.inlinePlaced(Feature.BLOCK_COLUMN,
                        new BlockColumnConfiguration(enderHazeLayers, Direction.UP, COLUMN_ROOM, false),
                        BlockPredicateFilter.forPredicate(BlockPredicate.allOf(enderHazeRoom)))));

        // Echo OG grows wild as its own crop, RIPE, on the Ancient Cities' sculk: Warped Kush's two-layer
        // block column, in a patch round the floor the placed feature finds -- a few tries within 2 blocks,
        // on its level. Each try wants sculk under the root and air for both halves, and stands inside a
        // piece of the city, so the sculk that spreads round a city in the open deep dark grows none.
        BlockState ripeEcho = ModBlocks.ECHO_OG_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, ECHO_OG_KEY, Feature.RANDOM_PATCH, new RandomPatchConfiguration(ECHO_OG_TRIES, 2, 0,
                PlacementUtils.inlinePlaced(Feature.BLOCK_COLUMN,
                        new BlockColumnConfiguration(List.of(
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripeEcho.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER))),
                                BlockColumnConfiguration.layer(ConstantInt.of(1),
                                        BlockStateProvider.simple(ripeEcho.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER)))),
                                Direction.UP, COLUMN_ROOM, false),
                        BlockPredicateFilter.forPredicate(ECHO_OG_ROOM),
                        ModPlacementModifiers.InStructurePlacementFilter.of(ModTags.Structures.ECHO_OG_STRUCTURES))));
    }

    /**
     * Sugar cane's own filter: the block in air, able to stand there, and water beside the ground
     * under it. Vanilla's 1.21.11 names it {@code VegetationFeatures.nearWaterPredicate}; 1.21.1
     * writes it out inside its sugar cane patch, so it is written out here the same way.
     */
    private static BlockPredicateFilter nearWaterPredicate(Block block) {
        return BlockPredicateFilter.forPredicate(BlockPredicate.allOf(
                BlockPredicate.ONLY_IN_AIR_PREDICATE,
                BlockPredicate.wouldSurvive(block.defaultBlockState(), BlockPos.ZERO),
                BlockPredicate.anyOf(
                        BlockPredicate.matchesFluids(new BlockPos(1, -1, 0), Fluids.WATER, Fluids.FLOWING_WATER),
                        BlockPredicate.matchesFluids(new BlockPos(-1, -1, 0), Fluids.WATER, Fluids.FLOWING_WATER),
                        BlockPredicate.matchesFluids(new BlockPos(0, -1, 1), Fluids.WATER, Fluids.FLOWING_WATER),
                        BlockPredicate.matchesFluids(new BlockPos(0, -1, -1), Fluids.WATER, Fluids.FLOWING_WATER))));
    }

    private static ConfiguredFeature<?, ?> wildPatch(Block flower) {
        return new ConfiguredFeature<>(Feature.RANDOM_SELECTOR, new RandomFeatureConfiguration(
                List.of(new WeightedPlacedFeature(inline(patch(flower, BIG_TRIES)), BIG_CHANCE)),
                inline(patch(flower, SMALL_TRIES))));
    }

    /**
     * A patch that attempts {@code tries} plants. {@code RANDOM_PATCH}, not {@code FLOWER}: the two
     * generate identically, but bone-mealed grass grows the first {@code FLOWER} feature of its
     * biome, and in mangrove swamp and all three badlands ours would be the only one — a free wild
     * plant, and so free seeds, from a stack of bone meal.
     */
    private static ConfiguredFeature<?, ?> patch(Block flower, int tries) {
        return patch(flower, tries, 2);
    }

    /**
     * {@link #wildPatch(Block)} scattered {@code ySpread} up or down instead of 2: a patch under a canopy, whose
     * ground rises and falls between the trunks (White Widow's, 3, as vanilla's eyeblossoms in the same
     * gardens).
     */
    private static ConfiguredFeature<?, ?> wildPatch(Block flower, int ySpread) {
        return new ConfiguredFeature<>(Feature.RANDOM_SELECTOR, new RandomFeatureConfiguration(
                List.of(new WeightedPlacedFeature(inline(patch(flower, BIG_TRIES, ySpread)), BIG_CHANCE)),
                inline(patch(flower, SMALL_TRIES, ySpread))));
    }

    private static ConfiguredFeature<?, ?> patch(Block flower, int tries, int ySpread) {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(tries, 6, ySpread,
                PlacementUtils.onlyWhenEmpty(Feature.SIMPLE_BLOCK,
                        new SimpleBlockConfiguration(BlockStateProvider.simple(flower)))));
    }

    /**
     * {@link #wildPatch(Block)}, but each plant stands only where {@code where} holds instead of in air: a wild
     * plant of the sea is set into water, which {@code onlyWhenEmpty} would refuse.
     */
    private static ConfiguredFeature<?, ?> wildPatch(Block flower, BlockPredicate where) {
        return new ConfiguredFeature<>(Feature.RANDOM_SELECTOR, new RandomFeatureConfiguration(
                List.of(new WeightedPlacedFeature(inline(patch(flower, BIG_TRIES, where)), BIG_CHANCE)),
                inline(patch(flower, SMALL_TRIES, where))));
    }

    private static ConfiguredFeature<?, ?> patch(Block flower, int tries, BlockPredicate where) {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(tries, 6, 2,
                PlacementUtils.inlinePlaced(Feature.SIMPLE_BLOCK,
                        new SimpleBlockConfiguration(BlockStateProvider.simple(flower)),
                        BlockPredicateFilter.forPredicate(where))));
    }

    /**
     * A selector entry with no placement of its own. Not {@code createEntry(Feature, config)}: that
     * adds an is-air filter, which here would test the patch's centre and drop the whole patch
     * whenever a tuft of grass stands on it.
     */
    private static Holder<PlacedFeature> inline(ConfiguredFeature<?, ?> feature) {
        return PlacementUtils.inlinePlaced(Holder.direct(feature));
    }

    private static void register(BootstrapContext<ConfiguredFeature<?, ?>> context,
                                 ResourceKey<ConfiguredFeature<?, ?>> key, ConfiguredFeature<?, ?> feature) {
        context.register(key, feature);
    }

    private static <FC extends FeatureConfiguration, F extends Feature<FC>> void register(BootstrapContext<ConfiguredFeature<?, ?>> context,
                                                                                   ResourceKey<ConfiguredFeature<?, ?>> key, F feature, FC configuration) {
        context.register(key, new ConfiguredFeature<>(feature, configuration));
    }
}
