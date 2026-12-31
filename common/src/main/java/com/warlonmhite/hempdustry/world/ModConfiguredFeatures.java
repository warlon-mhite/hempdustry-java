package com.warlonmhite.hempdustry.world;

import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.levelgen.feature.blockplacers.DoublePlantPlacer;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.world.gen.BeldiaPatchFeature;
import com.warlonmhite.hempdustry.world.gen.WildPatchFeature;
import com.warlonmhite.hempdustry.world.gen.WildPlants;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.blockplacers.SimpleBlockPlacer;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;
import com.google.common.collect.ImmutableList;

/**
 * The wild plants' patches. Minecraft 1.16.5 registers worldgen in code: each patch is a configured
 * feature in vanilla's built-in registry, under the id the newer lines' data file has, and
 * {@link ModPlacedFeatures} decorates it.
 */
public class ModConfiguredFeatures {

    public static final ResourceKey<ConfiguredFeature<?, ?>> INDICA_KEY = registerKey("indica");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_KEY = registerKey("sativa");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_SPARSE_KEY = registerKey("sativa_sparse");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_RARE_KEY = registerKey("sativa_rare");
    public static final ResourceKey<ConfiguredFeature<?, ?>> BELDIA_KEY = registerKey("beldia");
    public static final ResourceKey<ConfiguredFeature<?, ?>> DITCHWEED_KEY = registerKey("ditchweed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> DITCHWEED_FIELD_KEY = registerKey("ditchweed_field");
    public static final ResourceKey<ConfiguredFeature<?, ?>> WARPED_KUSH_KEY = registerKey("warped_kush");
    public static final ResourceKey<ConfiguredFeature<?, ?>> RUDERALIS_KEY = registerKey("ruderalis");
    public static final ResourceKey<ConfiguredFeature<?, ?>> CRIMSON_KEY = registerKey("crimson");
    public static final ResourceKey<ConfiguredFeature<?, ?>> ENDER_HAZE_KEY = registerKey("ender_haze");
    public static final ResourceKey<ConfiguredFeature<?, ?>> CHERRY_WINE_KEY = registerKey("cherry_wine");
    public static final ResourceKey<ConfiguredFeature<?, ?>> MAUI_WOWIE_KEY = registerKey("maui_wowie");
    // No indica_cave (lush caves came with 1.17), no white_widow (pale gardens came with 1.21.4; its seeds
    // are in woodland mansions) and no echo_og (Ancient Cities came with 1.19; the strain is not here).

    /**
     * Wild Beldía's own patch. The newer lines build it from vanilla's random patch, a block column
     * and a filter; 1.16.5 has neither the column nor a filter per plant, so the patch is a feature of
     * its own that asks the same questions in the same order.
     */
    public static final Feature<NoneFeatureConfiguration> BELDIA_PATCH = Registry.register(Registry.FEATURE,
            new ResourceLocation(Hempdustry.MOD_ID, "beldia_patch"), new BeldiaPatchFeature(NoneFeatureConfiguration.CODEC));

    // The wild plants of several blocks, and the one that stands in water: WildPatchFeature says why each
    // needs a feature of its own here.
    public static final Feature<CountConfiguration> WARPED_KUSH_PATCH = wildPlant("warped_kush_patch", 3, 1, WildPlants.WARPED_KUSH);
    public static final Feature<CountConfiguration> CRIMSON_PATCH = wildPlant("crimson_patch", 3, 1, WildPlants.CRIMSON);
    public static final Feature<CountConfiguration> ENDER_HAZE_PATCH = wildPlant("ender_haze_patch", 3, 1, WildPlants.ENDER_HAZE);
    public static final Feature<CountConfiguration> MAUI_WOWIE_PATCH = wildPlant("maui_wowie_patch", 6, 2, WildPlants.MAUI_WOWIE);

    /** Tries for a Warped Kush patch: a few plants on one floor of the forest. */
    private static final int WARPED_KUSH_TRIES = 8;
    /** A few plants under one cap of a huge fungus: tries within three blocks, most of them misses. */
    private static final int CRIMSON_TRIES = 12;
    /** A handful of plants on one stretch of an island: tries within three blocks, on the centre's level or one off. */
    private static final int ENDER_HAZE_TRIES = 8;
    /** A relict stand is a weed or two, never a field: a handful of tries within two blocks. */
    private static final int RUDERALIS_TRIES = 6;
    /** Vanilla sugar cane's patch shape: 20 tries within 4 blocks, all on the centre's level. */
    private static final int DITCHWEED_TRIES = 20;
    /**
     * A clump of Ditchweed on open ground: a few tries within three blocks, on the centre's level or one off,
     * as feral hemp stands in small knots along a field's edge. Most tries land on the plains' own grass.
     */
    private static final int DITCHWEED_FIELD_TRIES = 10;

    /**
     * A wild patch is usually small and one in ten is a big one — vanilla's own 64-try flower
     * patch. Most tries land nothing: a try only counts where the offset's {@code dy} is 0 and the
     * spot is still air, and the grass vanilla has already placed takes most of the air. Measured
     * with {@code /place feature} in real terrain on the newer lines, a try lands about 0.1 plants in
     * plains and less in savanna, so 24 tries gives 1-4 plants in most patches and 64 gives the lucky
     * 6-8. A single fixed {@code tries} cannot give that shape: anything high enough for the lucky tail
     * makes it the norm on bare ground. Vanilla uses two features for the same job (a common and a
     * rare melon or berry patch); a selector does it inside one, so no id changes.
     */
    private static final int SMALL_TRIES = 24;
    private static final int BIG_TRIES = 64;
    private static final float BIG_CHANCE = 0.1F;

    // Surface: a small patch on the terrain heightmap, now and then a big one.
    public static final ConfiguredFeature<?, ?> INDICA = register(INDICA_KEY, wildPatch(ModBlocks.INDICA_FLOWER));

    // Wild Lemon Haze. Sativa is a sun plant — no cave counterpart. Three surface tiers, thinning out
    // as the ground gets harsher; each is paired with a rarity in ModPlacedFeatures and a biome
    // selector, and the three selectors are kept strictly disjoint so nothing ever generates twice.
    //
    //   sativa        savanna & warm open grassland — the strain's home range, and the only
    //                 sativa tier with a lucky big patch
    //   sativa_sparse wooded badlands & arid scrub  — it hangs on (1-3 plants)
    //   sativa_rare   badlands & eroded badlands    — a straggly plant, often none
    public static final ConfiguredFeature<?, ?> SATIVA = register(SATIVA_KEY, wildPatch(ModBlocks.SATIVA_FLOWER));
    public static final ConfiguredFeature<?, ?> SATIVA_SPARSE = register(SATIVA_SPARSE_KEY, patch(ModBlocks.SATIVA_FLOWER, 6));
    public static final ConfiguredFeature<?, ?> SATIVA_RARE = register(SATIVA_RARE_KEY, patch(ModBlocks.SATIVA_FLOWER, 3));

    // Wild Beldía is the crop itself, ripe, standing where sugar cane would: on sand with water right
    // beside it, so a desert riverbank. See BeldiaPatchFeature.
    public static final ConfiguredFeature<?, ?> BELDIA = register(BELDIA_KEY,
            BELDIA_PATCH.configured(NoneFeatureConfiguration.INSTANCE));

    // Ditchweed, twice: along water, with vanilla sugar cane's own test (needWater), and on open ground.
    public static final ConfiguredFeature<?, ?> DITCHWEED = register(DITCHWEED_KEY,
            Feature.RANDOM_PATCH.configured(patchOf(ModBlocks.DITCHWEED.defaultBlockState(), DITCHWEED_TRIES, 4, 0)
                    .needWater().build()));
    public static final ConfiguredFeature<?, ?> DITCHWEED_FIELD = register(DITCHWEED_FIELD_KEY,
            Feature.RANDOM_PATCH.configured(patchOf(ModBlocks.DITCHWEED.defaultBlockState(), DITCHWEED_FIELD_TRIES, 3, 1)
                    .build()));

    // Wild Ruderalis is the crop itself, ripe: one block, so vanilla's patch sets it down.
    public static final ConfiguredFeature<?, ?> RUDERALIS = register(RUDERALIS_KEY,
            Feature.RANDOM_PATCH.configured(patchOf(ModBlocks.RUDERALIS_CROP.defaultBlockState()
                    .setValue(CropBlock.AGE, 7), RUDERALIS_TRIES, 2, 1).build()));

    // The Nether's two and the End's: the crops themselves, ripe and whole.
    public static final ConfiguredFeature<?, ?> WARPED_KUSH = register(WARPED_KUSH_KEY,
            WARPED_KUSH_PATCH.configured(new CountConfiguration(WARPED_KUSH_TRIES)));
    public static final ConfiguredFeature<?, ?> CRIMSON = register(CRIMSON_KEY,
            CRIMSON_PATCH.configured(new CountConfiguration(CRIMSON_TRIES)));
    public static final ConfiguredFeature<?, ?> ENDER_HAZE = register(ENDER_HAZE_KEY,
            ENDER_HAZE_PATCH.configured(new CountConfiguration(ENDER_HAZE_TRIES)));

    // Cherry Wine's flower, Purple Kush's patch.
    public static final ConfiguredFeature<?, ?> CHERRY_WINE = register(CHERRY_WINE_KEY, wildPatch(ModBlocks.CHERRY_WINE_FLOWER));

    // Maui Wowie's flower, the same patch set into water instead of air.
    public static final ConfiguredFeature<?, ?> MAUI_WOWIE = register(MAUI_WOWIE_KEY,
            Feature.RANDOM_SELECTOR.configured(new RandomFeatureConfiguration(
                    ImmutableList.of(MAUI_WOWIE_PATCH.configured(new CountConfiguration(BIG_TRIES)).weighted(BIG_CHANCE)),
                    MAUI_WOWIE_PATCH.configured(new CountConfiguration(SMALL_TRIES)))));

    public static ResourceKey<ConfiguredFeature<?, ?>> registerKey(String name) {
        return ResourceKey.create(Registry.CONFIGURED_FEATURE_REGISTRY, new ResourceLocation(Hempdustry.MOD_ID, name));
    }

    /** Forces the registrations above; {@link ModPlacedFeatures} reads them. */
    public static void registerConfiguredFeatures() {
        Hempdustry.LOGGER.info("Registering Configured Features for " + Hempdustry.MOD_ID);
    }

    private static ConfiguredFeature<?, ?> wildPatch(Block flower) {
        return Feature.RANDOM_SELECTOR.configured(new RandomFeatureConfiguration(
                ImmutableList.of(patch(flower, BIG_TRIES).weighted(BIG_CHANCE)),
                patch(flower, SMALL_TRIES)));
    }

    /**
     * A patch that attempts {@code tries} plants within 6 blocks across and 2 up or down of its centre,
     * each only where the spot is air and the plant can stand — the newer lines' random patch of a
     * simple block placed only when empty, in 1.16.5's terms. The centre is where the placement put it
     * ({@code noProjection}): the decorator has already found the terrain's top.
     *
     * <p>{@code RANDOM_PATCH}, not {@code FLOWER}: the two generate identically, but bone-mealed grass
     * grows the first {@code FLOWER} feature of its biome, and in all three badlands ours would be
     * the only one — a free wild plant, and so free seeds, from a stack of bone meal.
     */
    private static ConfiguredFeature<?, ?> patch(Block flower, int tries) {
        return Feature.RANDOM_PATCH.configured(patchOf(flower.defaultBlockState(), tries, 6, 2).build());
    }

    private static RandomPatchConfiguration.GrassConfigurationBuilder patchOf(BlockState plant, int tries, int spread,
                                                                              int ySpread) {
        return new RandomPatchConfiguration.GrassConfigurationBuilder(
                new SimpleStateProvider(plant),
                plant.getBlock() instanceof DoublePlantBlock ? DoublePlantPlacer.INSTANCE : SimpleBlockPlacer.INSTANCE)
                .tries(tries).xspread(spread).yspread(ySpread).zspread(spread).noProjection();
    }

    private static Feature<CountConfiguration> wildPlant(String name, int spread, int ySpread, WildPatchFeature.Plant plant) {
        return Registry.register(Registry.FEATURE, new ResourceLocation(Hempdustry.MOD_ID, name),
                new WildPatchFeature(CountConfiguration.CODEC, spread, ySpread, plant));
    }

    private static ConfiguredFeature<?, ?> register(ResourceKey<ConfiguredFeature<?, ?>> key, ConfiguredFeature<?, ?> feature) {
        return BuiltinRegistries.register(BuiltinRegistries.CONFIGURED_FEATURE, key.location(), feature);
    }
}
