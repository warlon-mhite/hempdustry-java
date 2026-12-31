package com.warlonmhite.hempdustry.world;

import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.data.worldgen.Features;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.DecoratorConfiguration;
import net.minecraft.world.level.levelgen.placement.FeatureDecorator;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * Where each wild patch goes. Minecraft 1.16.5 has no placed features: a placement is a configured
 * feature decorated with vanilla's decorators, registered as a configured feature of its own. It keeps
 * the newer lines' placed-feature id ({@code hempdustry:indica_placed}), in the configured-feature
 * registry, and the same steps in the same order: a rarity, a spread across the chunk, the terrain's top.
 *
 * <p>The newer lines end every placement with a biome filter on the patch's centre. 1.16.5 has none:
 * a chunk is decorated with the features of the one biome found near its middle, so a patch whose
 * centre lands across a border, in that chunk, still grows — as every vanilla 1.16.5 flower does. The
 * odds per chunk are the same, so a biome holds the same number of patches.
 */
public class ModPlacedFeatures {

    public static final ResourceKey<ConfiguredFeature<?, ?>> INDICA_PLACED_KEY = registerKey("indica_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_PLACED_KEY = registerKey("sativa_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_SPARSE_PLACED_KEY = registerKey("sativa_sparse_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SATIVA_RARE_PLACED_KEY = registerKey("sativa_rare_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> BELDIA_PLACED_KEY = registerKey("beldia_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> DITCHWEED_PLACED_KEY = registerKey("ditchweed_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> DITCHWEED_FIELD_PLACED_KEY = registerKey("ditchweed_field_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> WARPED_KUSH_PLACED_KEY = registerKey("warped_kush_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> RUDERALIS_PLACED_KEY = registerKey("ruderalis_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> RUDERALIS_SNOWY_PLACED_KEY = registerKey("ruderalis_snowy_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> CRIMSON_PLACED_KEY = registerKey("crimson_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> ENDER_HAZE_PLACED_KEY = registerKey("ender_haze_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> CHERRY_WINE_PLACED_KEY = registerKey("cherry_wine_placed");
    public static final ResourceKey<ConfiguredFeature<?, ?>> MAUI_WOWIE_PLACED_KEY = registerKey("maui_wowie_placed");

    // The rates aim at the newer lines' plants per chunk, measured in generated terrain on both: about one Crimson
    // Weed or Warped Kush per 16 chunks of their forests, one Ender Haze per 25 of the outer islands, one Maui Wowie
    // per 30 of the warm and lukewarm seas, and a Ditchweed every 3 or 4 of the plains and rivers. Where 1.16.5's own
    // ground cover is thinner and more tries land, the rarity here is higher for the same plants.

    /** One open-ground Ditchweed clump per this many chunks of its biomes: the commonest wild strain. */
    private static final int DITCHWEED_FIELD_RARITY = 8;
    /** One chunk in this many tries for a wild Warped Kush patch, on every floor of the Nether there. */
    private static final int WARPED_KUSH_RARITY = 18;
    /** Attempts in every crimson-forest chunk to find a canopy overhead: most scans start in netherrack, lava or open air. */
    private static final int CRIMSON_SCANS = 6;
    /** One attempt per this many outer-island chunks: a five-tall purple column is a landmark seen from far off. */
    private static final int ENDER_HAZE_RARITY = 64;
    /**
     * One attempt per this many taiga chunks, and an attempt is not a plant: about half of them land one. A wild
     * stand is luck; the seeds a player can look for are in an igloo's cellar, and hardly more common.
     */
    private static final int RUDERALIS_RARITY = 384;
    /** The same in a snowy taiga, where the plant's cold roots are best placed. */
    private static final int RUDERALIS_SNOWY_RARITY = 200;
    /** One attempt per this many chunks of a warm sea for a wild Maui Wowie patch; few land, most of the floor lies too deep. */
    private static final int MAUI_WOWIE_RARITY = 6;

    /** One attempt per this many desert chunks. Most land nowhere near water, which is the real rarity. */
    private static final int BELDIA_RARITY = 8;

    // Surface: 1 patch per 48 chunks in valid biomes. The wild plant is the main seed source, so this
    // is what decides how soon a player can start a farm: one find, not one per hill.
    // On the ground under the trees, never on their canopy: a jungle's or a swamp's leaves close
    // over most of it, and a patch started on top of them reaches no ground at all.
    public static final ConfiguredFeature<?, ?> INDICA_PLACED = register(INDICA_PLACED_KEY,
            surfacePatchUnderCanopy(ModConfiguredFeatures.INDICA, 48));

    // Wild Lemon Haze, surface only, in three tiers that get rarer as the ground gets harsher (see
    // ModConfiguredFeatures for the patch densities and the biome mapping). All three are rarer than
    // indica's 1-in-48 to begin with: Lemon Haze is the better of the two strains, so finding it wild
    // should take more walking.
    //
    //   home range     1 patch /  64 chunks, 1-4 plants, 1 patch in 10 is big
    //   arid scrub     1 patch / 128 chunks, 1-3 plants
    //   badlands       1 patch / 256 chunks, a plant or none
    //
    // The home range starts on the ground under the savanna's acacias, never on their crowns, as Purple Kush
    // does under its trees; the scrub and badlands tiers have no canopy to speak of.
    public static final ConfiguredFeature<?, ?> SATIVA_PLACED = register(SATIVA_PLACED_KEY,
            surfacePatchUnderCanopy(ModConfiguredFeatures.SATIVA, 64));
    public static final ConfiguredFeature<?, ?> SATIVA_SPARSE_PLACED = register(SATIVA_SPARSE_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.SATIVA_SPARSE, 128));
    public static final ConfiguredFeature<?, ?> SATIVA_RARE_PLACED = register(SATIVA_RARE_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.SATIVA_RARE, 256));

    // Wild Beldía: an attempt every few desert chunks, but the attempt only grows where sand meets
    // water, so in practice a riverbank find. The seeds' real home is the desert temple.
    public static final ConfiguredFeature<?, ?> BELDIA_PLACED = register(BELDIA_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.BELDIA, BELDIA_RARITY));

    // Ditchweed, twice. Along water: one attempt per 12 chunks, growing only where there is water
    // beside dirt, as vanilla's sugar cane does. And on open ground: a small clump every few chunks with no
    // water needed, which makes Ditchweed the commonest wild strain, as the weed it is. It is a fibre plant
    // with no buds, so being common costs nothing; a smoking strain stays a find.
    public static final ConfiguredFeature<?, ?> DITCHWEED_PLACED = register(DITCHWEED_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.DITCHWEED, 12));
    public static final ConfiguredFeature<?, ?> DITCHWEED_FIELD_PLACED = register(DITCHWEED_FIELD_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.DITCHWEED_FIELD, DITCHWEED_FIELD_RARITY));

    // Ruderalis: a relict stand in the cold north, where the plant is actually from.
    public static final ConfiguredFeature<?, ?> RUDERALIS_PLACED = register(RUDERALIS_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.RUDERALIS, RUDERALIS_RARITY));
    public static final ConfiguredFeature<?, ?> RUDERALIS_SNOWY_PLACED = register(RUDERALIS_SNOWY_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.RUDERALIS, RUDERALIS_SNOWY_RARITY));

    // Warped Kush: a heightmap in the Nether only finds the bedrock roof, so this is placed the way
    // vanilla's own Nether vegetation is -- one attempt on each floor of the column -- after a rarity roll
    // on the chunk.
    public static final ConfiguredFeature<?, ?> WARPED_KUSH_PLACED = register(WARPED_KUSH_PLACED_KEY,
            ModConfiguredFeatures.WARPED_KUSH.decorated(FeatureDecorator.COUNT_MULTILAYER.configured(new CountConfiguration(1)))
                    .chance(WARPED_KUSH_RARITY));

    // Crimson Weed: the canopy is overhead, not a heightmap surface, so a few scans per chunk look up for
    // one, and the patch hangs from it.
    public static final ConfiguredFeature<?, ?> CRIMSON_PLACED = register(CRIMSON_PLACED_KEY,
            ModConfiguredFeatures.CRIMSON.decorated(ModPlacementModifiers.UNDER_CRIMSON_CANOPY
                    .configured(new CountConfiguration(CRIMSON_SCANS))));

    // Ender Haze: the islands' top is an ordinary surface, so an ordinary surface patch.
    public static final ConfiguredFeature<?, ?> ENDER_HAZE_PLACED = register(ENDER_HAZE_PLACED_KEY,
            surfacePatch(ModConfiguredFeatures.ENDER_HAZE, ENDER_HAZE_RARITY));

    // Wild Cherry Wine: Purple Kush's surface patch, in flower forests -- one per 48 chunks, small, one in
    // ten big -- on the ground under the trees. (The newer lines' home, the cherry grove, came with 1.20.)
    public static final ConfiguredFeature<?, ?> CHERRY_WINE_PLACED = register(CHERRY_WINE_PLACED_KEY,
            surfacePatchUnderCanopy(ModConfiguredFeatures.CHERRY_WINE, 48));

    // Wild Maui Wowie: Purple Kush's patch, tried far more often, on the sea floor of warm seas, each plant only
    // where the water over it is 3 to 6 blocks deep (WildPlants.MAUI_WOWIE) -- shelves by the coast and the
    // tops of underwater hills. The depth is read off the water column's shape, never a fixed Y and never the
    // light, which worldgen has not computed yet.
    public static final ConfiguredFeature<?, ?> MAUI_WOWIE_PLACED = register(MAUI_WOWIE_PLACED_KEY,
            ModConfiguredFeatures.MAUI_WOWIE.decorated(Features.Decorators.TOP_SOLID_HEIGHTMAP_SQUARE)
                    .chance(MAUI_WOWIE_RARITY));

    public static ResourceKey<ConfiguredFeature<?, ?>> registerKey(String name) {
        return ResourceKey.create(Registry.CONFIGURED_FEATURE_REGISTRY, new ResourceLocation(Hempdustry.MOD_ID, name));
    }

    /** Forces the registrations above, the patches' first. */
    public static void registerPlacedFeatures() {
        ModConfiguredFeatures.registerConfiguredFeatures();
        Hempdustry.LOGGER.info("Registering Placed Features for " + Hempdustry.MOD_ID);
    }

    /**
     * {@link #surfacePatch} on the ground under a canopy: the patch starts on the terrain below the leaves.
     * {@link #surfacePatch}'s heightmap counts leaves, so under a canopy (a jungle, a swamp's oaks, a flower
     * forest, a savanna's acacias) its patch starts on the leaves' top and reaches only leaves and air.
     */
    private static ConfiguredFeature<?, ?> surfacePatchUnderCanopy(ConfiguredFeature<?, ?> patch, int rarity) {
        return patch.decorated(ModPlacementModifiers.UNDER_CANOPY.configured(DecoratorConfiguration.NONE)).squared()
                .chance(rarity);
    }

    /**
     * Standard surface-vegetation placement: one attempt per {@code rarity} chunks, anywhere in the
     * chunk, on the terrain top (the motion-blocking heightmap, as the newer lines' {@code HEIGHTMAP}).
     * The outermost decorator runs first, so this reads bottom-up: chance, then square, then heightmap.
     */
    private static ConfiguredFeature<?, ?> surfacePatch(ConfiguredFeature<?, ?> patch, int rarity) {
        return patch.decorated(Features.Decorators.HEIGHTMAP_SQUARE).chance(rarity);
    }

    private static ConfiguredFeature<?, ?> register(ResourceKey<ConfiguredFeature<?, ?>> key, ConfiguredFeature<?, ?> feature) {
        return BuiltinRegistries.register(BuiltinRegistries.CONFIGURED_FEATURE, key.location(), feature);
    }
}
