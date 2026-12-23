package com.warlonmhite.hempdustry.world;


import net.minecraft.tags.BlockTags;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountOnEveryLayerPlacement;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.material.Fluids;
import java.util.List;

public class ModPlacedFeatures {

    public static final ResourceKey<PlacedFeature> INDICA_PLACED_KEY = registerKey("indica_placed");
    public static final ResourceKey<PlacedFeature> INDICA_CAVE_PLACED_KEY = registerKey("indica_cave_placed");
    public static final ResourceKey<PlacedFeature> SATIVA_PLACED_KEY = registerKey("sativa_placed");
    public static final ResourceKey<PlacedFeature> SATIVA_SPARSE_PLACED_KEY = registerKey("sativa_sparse_placed");
    public static final ResourceKey<PlacedFeature> SATIVA_RARE_PLACED_KEY = registerKey("sativa_rare_placed");
    public static final ResourceKey<PlacedFeature> BELDIA_PLACED_KEY = registerKey("beldia_placed");

    /** One attempt per this many desert chunks. Most land nowhere near water, which is the real rarity. */
    private static final int BELDIA_RARITY = 8;
    public static final ResourceKey<PlacedFeature> DITCHWEED_PLACED_KEY = registerKey("ditchweed_placed");
    public static final ResourceKey<PlacedFeature> DITCHWEED_FIELD_PLACED_KEY = registerKey("ditchweed_field_placed");
    public static final ResourceKey<PlacedFeature> DITCHWEED_WIDE_RIVER_PLACED_KEY = registerKey("ditchweed_wide_river_placed");
    public static final ResourceKey<PlacedFeature> DITCHWEED_WIDE_RIVER_FIELD_PLACED_KEY = registerKey("ditchweed_wide_river_field_placed");

    /** One open-ground Ditchweed clump per this many chunks of its biomes: the commonest wild strain. */
    static final int DITCHWEED_FIELD_RARITY = 4;
    public static final ResourceKey<PlacedFeature> WARPED_KUSH_PLACED_KEY = registerKey("warped_kush_placed");

    /** One chunk in this many tries for a wild Warped Kush patch, on every floor of the Nether there. */
    private static final int WARPED_KUSH_RARITY = 8;
    public static final ResourceKey<PlacedFeature> RUDERALIS_PLACED_KEY = registerKey("ruderalis_placed");
    public static final ResourceKey<PlacedFeature> RUDERALIS_SNOWY_PLACED_KEY = registerKey("ruderalis_snowy_placed");
    public static final ResourceKey<PlacedFeature> CRIMSON_PLACED_KEY = registerKey("crimson_placed");
    public static final ResourceKey<PlacedFeature> ENDER_HAZE_PLACED_KEY = registerKey("ender_haze_placed");
    public static final ResourceKey<PlacedFeature> CHERRY_WINE_PLACED_KEY = registerKey("cherry_wine_placed");
    public static final ResourceKey<PlacedFeature> WHITE_WIDOW_PLACED_KEY = registerKey("white_widow_placed");
    public static final ResourceKey<PlacedFeature> MAUI_WOWIE_PLACED_KEY = registerKey("maui_wowie_placed");
    public static final ResourceKey<PlacedFeature> ECHO_OG_PLACED_KEY = registerKey("echo_og_placed");

    /**
     * One attempt per this many deep-dark chunks for a wild Echo OG patch; only an attempt that lands on a
     * sculk floor inside an Ancient City places anything. Measured in 21 generated cities: sixteen on Fabric over
     * four worlds at rarities 4, 6 and 8 give, taken to a rarity of 4, 8.3 plants a city, from 0 to 23 as the
     * sculk on a city's floors falls, so about 4.7 at 7, inside the sheet's 3 to 6; five on NeoForge at 7 gave
     * 6.0. A single city can still have none.
     */
    static final int ECHO_OG_RARITY = 7;
    /** Scans for a city floor from a random height in each chosen chunk. */
    private static final int ECHO_OG_SCANS = 4;
    /** The heights a city's floors stand at: its start piece is at y −27, its lowest halls near −51. */
    private static final int ECHO_OG_BOTTOM = -56;
    private static final int ECHO_OG_TOP = -10;

    /**
     * One attempt per this many outer-island chunks for a wild Ender Haze patch, on the island's top.
     * Rarer than the Nether's wild plants on purpose: the islands are enormous and a player flies
     * over all of them, and a five-tall purple column is a landmark seen from far off. Measured in
     * real terrain (the test server's End, 2304 force-generated chunks in four squares on the outer
     * islands, 1203 of them centred in an outer-island biome), this places <b>one plant per 25 island
     * chunks</b>, in patches of two or three, every one whole — against the Nether plants' one per 15
     * or 16. At 24 it was one per 8.
     */
    private static final int ENDER_HAZE_RARITY = 64;

    /**
     * One chunk in this many tries for wild Crimson Weed, under the crimson forest's canopy — every
     * chunk, since <b>a scan is not a plant</b>: most start in netherrack, lava or open air, and the
     * weeping vines already hang under many caps. Measured in real terrain (the test server's Nether,
     * 1536 force-generated chunks round six located crimson forests, 740 of them forest), these numbers
     * place <b>one plant per 16 forest chunks</b>, level with Warped Kush's measured one per 15. At
     * rarity 4 and 8 scans it was one per 126.
     */
    private static final int CRIMSON_RARITY = 1;
    /** Attempts in such a chunk to find a canopy overhead, scanning up from a random point. */
    private static final int CRIMSON_SCANS = 6;

    /**
     * One attempt per this many taiga chunks, and <b>an attempt is not a plant</b>: measured in real
     * terrain (a snowy taiga, seed 20260922, 256 force-loaded chunks of which 101 were taiga-centred)
     * this patch lands <b>0.47 plants per attempt</b>, since most of its tries meet fern, grass or
     * sloping ground. So this number is about <b>one wild plant per 820 taiga chunks</b> — rarer than
     * anything else in the mod (Lemon Haze's badlands tier is 1 patch per 256 chunks) and rarer in
     * practice than vanilla's own 384 for a rare berry patch, which lands far more per attempt.
     *
     * <p>That is the intent: Ruderalis is meant to be <b>dug up</b>. Trail ruins and sniffers are the
     * sources a player can work towards; a wild stand is luck, worth about one find to a player who
     * crosses five or six taigas looking at the ground.
     */
    private static final int RUDERALIS_RARITY = 384;
    /**
     * The same in a snowy taiga, where the plant's cold roots are best placed: about one wild plant per 430
     * snowy-taiga chunks at the measured 0.47 plants an attempt, still the rarest wild plant of the mod.
     */
    private static final int RUDERALIS_SNOWY_RARITY = 200;

    public static ResourceKey<PlacedFeature> registerKey(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation(Hempdustry.MOD_ID, name));
    }

    public static void bootstrap(BootstapContext<PlacedFeature> context) {
        var configured = context.lookup(Registries.CONFIGURED_FEATURE);

        // Surface: 1 patch per 48 chunks in valid biomes. The wild plant is the main seed source,
        // so this is what decides how soon a player can start a farm: one find, not one per hill.
        // On the ground under the trees, never on their canopy: a jungle's or a swamp's leaves close
        // over most of it, and a patch started on top of them reaches no ground at all.
        register(context, INDICA_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.INDICA_KEY), surfacePatchUnderCanopy(48));

        // Caves: scatter single flowers on cave floors. Mirrors vanilla lush-caves
        // vegetation placement (scan down to a solid floor through air, then sit one
        // block above it). The Y range is the whole column (BOTTOM_TO_120_RANGE is a
        // yarn misnomer for bottom..256), and the 12-step floor scan only succeeds
        // when the attempt lands in cave air near a moss floor, so almost every attempt
        // misses: measured at count 256, 23 plants across 69 lush-cave chunks, about one
        // per 770 attempts. Attempts are independent, so 64 gives about one plant per 12
        // lush-cave chunks -- close to the surface tier's density, and well under the 125
        // vanilla moss uses. (It was 24 for its first life, placed nothing, and nobody knew.)
        //
        // The scan walks down through carpet and short grass as well as air: vanilla's moss patch
        // covers most of the moss it lays with them, and a scan that stopped on the first carpet
        // found almost no bare floor. The plant takes that tuft's place. Deliberately a list and
        // not "replaceable" -- water is replaceable (a flower in the pool), and so is tall grass,
        // whose top half would be left floating.
        register(context, INDICA_CAVE_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.INDICA_CAVE_KEY),
                CountPlacement.of(64),
                InSquarePlacement.spread(),
                PlacementUtils.RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, BlockPredicate.solid(),
                        BlockPredicate.matchesBlocks(Blocks.AIR, Blocks.MOSS_CARPET, Blocks.GRASS), 12),
                RandomOffsetPlacement.vertical(ConstantInt.of(1)),
                BiomeFilter.biome());

        // Wild Lemon Haze, surface only, in three tiers that get rarer as the ground gets harsher
        // (see ModConfiguredFeatures for the patch densities and the biome mapping). All three are
        // rarer than indica's 1-in-48 to begin with: Lemon Haze is the better of the two strains, so
        // finding it wild should take more walking.
        //
        //   home range     1 patch /  64 chunks, 1-4 plants, 1 patch in 10 is big
        //   arid scrub     1 patch / 128 chunks, 1-3 plants
        //   badlands       1 patch / 256 chunks, a plant or none
        //
        // The home range starts on the ground under the savanna's acacias, never on their crowns, as Purple Kush
        // does under its trees; the scrub and badlands tiers have no canopy to speak of.
        register(context, SATIVA_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.SATIVA_KEY), surfacePatchUnderCanopy(64));
        register(context, SATIVA_SPARSE_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.SATIVA_SPARSE_KEY), surfacePatch(128));
        register(context, SATIVA_RARE_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.SATIVA_RARE_KEY), surfacePatch(256));

        // Wild Cherry Wine: Purple Kush's surface patch, in cherry groves -- one per 48 chunks,
        // small, one in ten big. The flower keeps to its own ground, as every wild flower does, and
        // starts on it under the cherry trees, never on their blossom.
        register(context, CHERRY_WINE_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.CHERRY_WINE_KEY), surfacePatchUnderCanopy(48));

        // Wild White Widow: Purple Kush's patch, in pale gardens -- but one per 16 chunks, not 48, since a
        // pale garden is small and rare and a 48 would leave most of them bare -- and on the ground under
        // the pale oaks, where vanilla's eyeblossoms grow, never on their canopy.
        register(context, WHITE_WIDOW_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.WHITE_WIDOW_KEY), surfacePatchUnderCanopy(16));

        // Wild Maui Wowie: Purple Kush's patch, tried far more often, on the sea floor of warm seas, each plant only
        // where the water over it is 3 to 6 blocks deep (the patch's own filter, shallows()) -- shelves by the
        // coast and the tops of underwater hills, as the ocean floor itself lies some 18 blocks down. The depth
        // is read off the water column's shape, never a fixed Y and never the light, which worldgen has not
        // computed yet.
        register(context, MAUI_WOWIE_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.MAUI_WOWIE_KEY),
                RarityFilter.onAverageOnceEvery(MAUI_WOWIE_RARITY),
                InSquarePlacement.spread(),
                PlacementUtils.HEIGHTMAP_TOP_SOLID,
                BiomeFilter.biome());

        // Wild Beldía: an attempt every few desert chunks, but the attempt only grows where sand meets
        // water, so in practice a riverbank find. The seeds' real home is the desert temple.
        register(context, BELDIA_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.BELDIA_KEY), surfacePatch(BELDIA_RARITY));
        // Ditchweed, twice. Along water: one attempt per 12 chunks, growing only where there is water
        // beside dirt, as vanilla's sugar cane does (it tries every 6 chunks with the same filter). And on
        // open ground: a small clump every few chunks with no water needed, which makes Ditchweed the
        // commonest wild strain, as the weed it is. It is a fibre plant with no buds, so being common
        // costs nothing; a smoking strain stays a find.
        register(context, DITCHWEED_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.DITCHWEED_KEY), surfacePatch(12));
        register(context, DITCHWEED_FIELD_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.DITCHWEED_FIELD_KEY), surfacePatch(DITCHWEED_FIELD_RARITY));
        // The same two patches along a river whose biome covers only the middle of the channel (Climate Rivers'):
        // the same odds, started in the river's biome, then taken to the nearest bank of dirt within twelve blocks.
        // Vanilla's river biome takes in its banks, so there both patches start on them as they are.
        register(context, DITCHWEED_WIDE_RIVER_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.DITCHWEED_KEY), toTheBank(12));
        register(context, DITCHWEED_WIDE_RIVER_FIELD_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.DITCHWEED_FIELD_KEY), toTheBank(DITCHWEED_FIELD_RARITY));

        // Warped Kush: a heightmap in the Nether only finds the bedrock roof, so this is placed the
        // way vanilla's own Nether vegetation is -- CountOnEveryLayer, one attempt on each floor of the
        // column -- after a rarity roll on the chunk.
        register(context, WARPED_KUSH_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.WARPED_KUSH_KEY),
                RarityFilter.onAverageOnceEvery(WARPED_KUSH_RARITY),
                CountOnEveryLayerPlacement.of(1),
                BiomeFilter.biome());

        // Crimson Weed: the canopy is overhead, not a heightmap surface, so this is placed the way
        // vanilla places its cave vines -- a random point in the column, a scan up through air to the
        // first canopy block, then one block down, under it. A scan that meets anything else first
        // (netherrack, a stem, roots) finds nothing.
        register(context, CRIMSON_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.CRIMSON_KEY),
                RarityFilter.onAverageOnceEvery(CRIMSON_RARITY),
                CountPlacement.of(CRIMSON_SCANS),
                InSquarePlacement.spread(),
                PlacementUtils.RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                EnvironmentScanPlacement.scanningFor(Direction.UP, BlockPredicate.matchesTag(ModTags.Blocks.CRIMSON_CANOPY),
                        BlockPredicate.ONLY_IN_AIR_PREDICATE, 12),
                RandomOffsetPlacement.vertical(ConstantInt.of(-1)),
                BiomeFilter.biome());

        // Ender Haze: the islands' top is an ordinary surface, so an ordinary surface patch.
        register(context, ENDER_HAZE_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.ENDER_HAZE_KEY), surfacePatch(ENDER_HAZE_RARITY));

        // Echo OG: the Ancient City's floors are inside the deep dark, under everything, so no heightmap
        // reaches them. A few scans per chosen chunk drop from a random height inside the city's range to
        // the first sculk floor with air on it, the way vanilla's cave plants find a floor; then the
        // patch (the configured feature), each try wanting sculk under the root and air for both halves.
        // Every point is held to the inside of an Ancient City's pieces, twice -- once here for the scan,
        // once in the patch for each try -- so the sculk that spreads round a city in the open deep dark
        // grows none.
        register(context, ECHO_OG_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.ECHO_OG_KEY),
                RarityFilter.onAverageOnceEvery(ECHO_OG_RARITY),
                CountPlacement.of(ECHO_OG_SCANS),
                InSquarePlacement.spread(),
                HeightRangePlacement.uniform(VerticalAnchor.absolute(ECHO_OG_BOTTOM), VerticalAnchor.absolute(ECHO_OG_TOP)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, ModConfiguredFeatures.ECHO_OG_ROOM, 16),
                BiomeFilter.biome(),
                ModPlacementModifiers.InStructurePlacementFilter.of(ModTags.Structures.ECHO_OG_STRUCTURES));

        // Ruderalis: a relict stand in the cold north, where the plant is actually from and where
        // vanilla already puts the trail ruins that hold its seeds.
        register(context, RUDERALIS_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.RUDERALIS_KEY), surfacePatch(RUDERALIS_RARITY));
        register(context, RUDERALIS_SNOWY_PLACED_KEY,
                configured.getOrThrow(ModConfiguredFeatures.RUDERALIS_KEY), surfacePatch(RUDERALIS_SNOWY_RARITY));
    }

    /**
     * One attempt per this many chunks of a warm sea for a wild Maui Wowie patch; few land, as most of the floor lies
     * too deep. Measured round warm oceans in two generated worlds: about one plant per 5 chunks at a rarity of 1, so
     * about one per 30 at 6, often two or three together. At Purple Kush's 48 it was one in hundreds.
     */
    static final int MAUI_WOWIE_RARITY = 6;
    /** The water over a wild Maui Wowie: at least this deep, so its crop has room for its three blocks... */
    static final int MAUI_WOWIE_MIN_DEPTH = 3;
    /** ...and at most this deep, the deepest its crop grows under open sky (light 9). */
    static final int MAUI_WOWIE_MAX_DEPTH = 6;

    /**
     * Where a wild Maui Wowie may stand: in plain still water on its soil, with water to
     * {@link #MAUI_WOWIE_MIN_DEPTH} blocks over the soil and something that is not water within
     * {@link #MAUI_WOWIE_MAX_DEPTH} + 1 -- the sea's surface, read off the column's shape.
     */
    static BlockPredicate shallows() {
        BlockPredicate[] surface = new BlockPredicate[MAUI_WOWIE_MAX_DEPTH - MAUI_WOWIE_MIN_DEPTH + 1];
        for (int depth = MAUI_WOWIE_MIN_DEPTH; depth <= MAUI_WOWIE_MAX_DEPTH; depth++) {
            surface[depth - MAUI_WOWIE_MIN_DEPTH] = BlockPredicate.not(BlockPredicate.matchesFluids(new Vec3i(0, depth, 0), List.of(Fluids.WATER)));
        }
        BlockPredicate[] column = new BlockPredicate[MAUI_WOWIE_MIN_DEPTH + 3];
        column[0] = BlockPredicate.matchesTag(new Vec3i(0, -1, 0), ModTags.Blocks.MAUI_WOWIE_SOIL);
        column[1] = BlockPredicate.matchesBlocks(Blocks.WATER);
        for (int height = 0; height < MAUI_WOWIE_MIN_DEPTH; height++) {
            column[height + 2] = BlockPredicate.matchesFluids(new Vec3i(0, height, 0), List.of(Fluids.WATER));
        }
        column[MAUI_WOWIE_MIN_DEPTH + 2] = BlockPredicate.anyOf(surface);
        return BlockPredicate.allOf(column);
    }


    /**
     * {@link #surfacePatch} on the ground under a canopy: the patch starts on the terrain below the leaves, as
     * vanilla's eyeblossoms do in the pale gardens ({@code pale_garden_flowers}: {@code
     * MOTION_BLOCKING_NO_LEAVES}). {@link #surfacePatch}'s heightmap counts leaves, so under a canopy (a jungle, a
     * swamp's oaks, a cherry grove, a pale garden, a savanna's acacias) its patch starts on the leaves' top and
     * reaches only leaves and air. How far up or down its plants scatter is the configured patch's: 2 for Purple
     * Kush, Cherry Wine and Lemon Haze (measured in jungles, swamps and cherry groves, a spread of 3 lands a fifth
     * fewer plants under the trees as on open ground), 3 for White Widow.
     */
    private static PlacementModifier[] surfacePatchUnderCanopy(int rarity) {
        return new PlacementModifier[]{
                RarityFilter.onAverageOnceEvery(rarity),
                InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES),
                BiomeFilter.biome()};
    }

    /** Standard surface-vegetation placement: one attempt per {@code rarity} chunks, on the terrain top. */
    private static PlacementModifier[] surfacePatch(int rarity) {
        return new PlacementModifier[]{
                RarityFilter.onAverageOnceEvery(rarity),
                InSquarePlacement.spread(),
                PlacementUtils.HEIGHTMAP,
                BiomeFilter.biome()};
    }

    /**
     * {@link #surfacePatch} for a river whose biome covers only the middle of the channel: the same odds, then the
     * start taken to the nearest bank of dirt within twelve blocks at the water's height.
     */
    private static PlacementModifier[] toTheBank(int rarity) {
        return new PlacementModifier[]{
                RarityFilter.onAverageOnceEvery(rarity),
                InSquarePlacement.spread(),
                PlacementUtils.HEIGHTMAP,
                BiomeFilter.biome(),
                ModPlacementModifiers.ToBankPlacement.of(12, BlockPredicate.matchesTag(BlockTags.DIRT))};
    }



    private static void register(BootstapContext<PlacedFeature> context, ResourceKey<PlacedFeature> key, Holder<ConfiguredFeature<?, ?>> configuration,
                                 List<PlacementModifier> modifiers) {
        context.register(key, new PlacedFeature(configuration, List.copyOf(modifiers)));
    }

    private static <FC extends FeatureConfiguration, F extends Feature<FC>> void register(BootstapContext<PlacedFeature> context, ResourceKey<PlacedFeature> key,
                                                                                   Holder<ConfiguredFeature<?, ?>> configuration,
                                                                                   PlacementModifier... modifiers) {
        register(context, key, configuration, List.of(modifiers));
    }
}
