package com.warlonmhite.hempdustry.world;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.BlockColumnFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import java.util.ArrayList;
import java.util.List;

/**
 * What a wild plant is: one block, or Beldía's two-block column.
 *
 * <p>Up to 1.21.11 each surface feature here was a whole patch — vanilla's {@code random_patch},
 * so many tries scattered around a centre — and the indica and home-range sativa ones a selector
 * between a small and a big patch. 26.1 removed the patch feature: a patch is now placement, a count
 * and a triangular offset after the placed feature's own placement, which is how vanilla writes its
 * flowers and sugar cane too. So this file says what grows, {@link ModPlacedFeatures} says how many
 * and where, and every id is the one 2.1.0 shipped.
 */
public class ModConfiguredFeatures {

    public static final ResourceKey<Feature> INDICA_KEY = registerKey("indica");
    public static final ResourceKey<Feature> INDICA_CAVE_KEY = registerKey("indica_cave");
    public static final ResourceKey<Feature> SATIVA_KEY = registerKey("sativa");
    public static final ResourceKey<Feature> SATIVA_SPARSE_KEY = registerKey("sativa_sparse");
    public static final ResourceKey<Feature> SATIVA_RARE_KEY = registerKey("sativa_rare");
    public static final ResourceKey<Feature> BELDIA_KEY = registerKey("beldia");

    public static final ResourceKey<Feature> DITCHWEED_KEY = registerKey("ditchweed");
    public static final ResourceKey<Feature> DITCHWEED_FIELD_KEY = registerKey("ditchweed_field");
    public static final ResourceKey<Feature> WARPED_KUSH_KEY = registerKey("warped_kush");
    public static final ResourceKey<Feature> RUDERALIS_KEY = registerKey("ruderalis");
    public static final ResourceKey<Feature> CRIMSON_KEY = registerKey("crimson");
    public static final ResourceKey<Feature> ENDER_HAZE_KEY = registerKey("ender_haze");
    public static final ResourceKey<Feature> ECHO_OG_KEY = registerKey("echo_og");
    public static final ResourceKey<Feature> CHERRY_WINE_KEY = registerKey("cherry_wine");
    public static final ResourceKey<Feature> WHITE_WIDOW_KEY = registerKey("white_widow");
    public static final ResourceKey<Feature> MAUI_WOWIE_KEY = registerKey("maui_wowie");

    /**
     * What a wild column asks of its room: nothing, since its placed feature has asked for air for every block of it.
     * Vanilla's column reads one block further than it is tall, and cuts itself short when that one is taken, so
     * asking for air here too left a lone root in a gap exactly as high as the plant.
     */
    private static final BlockPredicate COLUMN_ROOM = BlockPredicate.alwaysTrue();

    public static ResourceKey<Feature> registerKey(String name) {
        return ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
    }

    public static void bootstrap(BootstrapContext<Feature> context) {
        // Surface: a wild plant, scattered into a patch by its placed feature.
        register(context, INDICA_KEY, flower(ModBlocks.INDICA_FLOWER));

        // Caves: a single flower; the cave placed feature scatters these across cave
        // floors, and SimpleBlockFeature's own canSurvive check keeps them on valid
        // ground (moss/dirt) rather than bare stone.
        register(context, INDICA_CAVE_KEY, flower(ModBlocks.INDICA_FLOWER));

        // Wild Lemon Haze. Sativa is a sun plant — no cave counterpart, unlike indica. Three
        // surface tiers, thinning out as the ground gets harsher; each is paired with a patch size
        // and a rarity in ModPlacedFeatures and a biome tag, and the three biome tags are kept
        // strictly disjoint so nothing ever generates twice.
        //
        //   sativa        savanna & warm open grassland — the strain's home range, and the only
        //                 sativa tier with a lucky big patch
        //   sativa_sparse wooded badlands & arid scrub  — it hangs on (1-3 plants)
        //   sativa_rare   badlands & eroded badlands    — a straggly plant, often none
        register(context, SATIVA_KEY, flower(ModBlocks.SATIVA_FLOWER));
        register(context, SATIVA_SPARSE_KEY, flower(ModBlocks.SATIVA_FLOWER));
        register(context, SATIVA_RARE_KEY, flower(ModBlocks.SATIVA_FLOWER));

        // Wild Beldía is the crop itself, ripe, standing where sugar cane would: on sand with water
        // right beside it, so a desert riverbank. A block column puts the LOWER and the UPPER down
        // together, and the placed feature's filter wants air for both, so a plant is never cut
        // short to a lone half. Where it may stand is the placed feature's to say.
        BlockState ripe = ModBlocks.BELDIA_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, BELDIA_KEY, new BlockColumnFeature(List.of(
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripe.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER))),
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripe.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER)))),
                Direction.UP, COLUMN_ROOM, false));

        // Wild Cherry Wine: a flower of its own, as Wild Purple Kush is.
        register(context, CHERRY_WINE_KEY, flower(ModBlocks.CHERRY_WINE_FLOWER));

        // Wild White Widow: a flower of its own, as Wild Purple Kush is. It generates closed and
        // opens at its first night's random tick, as a flower set down by day would.
        register(context, WHITE_WIDOW_KEY, flower(ModBlocks.WHITE_WIDOW_FLOWER));

        // Wild Maui Wowie: a flower of its own, set into the sea; the block holds the water it replaces.
        register(context, MAUI_WOWIE_KEY, flower(ModBlocks.MAUI_WOWIE_FLOWER));

        // Ditchweed, feral Industrial Hemp: one plant. It grows where escaped fibre crops do, along
        // water, which is the placed feature's filter to say, as it is for vanilla's sugar cane.
        register(context, DITCHWEED_KEY, flower(ModBlocks.DITCHWEED));
        // ...and on open ground too, with no water near: the field margins, roadsides and fallow ground
        // where feral hemp of old fibre fields stands.
        register(context, DITCHWEED_FIELD_KEY, flower(ModBlocks.DITCHWEED));

        // Warped Kush grows wild as its own crop, RIPE: the Nether's wild plants are always ready.
        // A simple block only places both halves of a vanilla DoublePlantBlock, so a two-layer block
        // column puts down the LOWER and the UPPER at age 7 together, as Beldía's does. Where it may
        // stand — warped nylium, air for both halves — is the placed feature's to say.
        BlockState ripeWarped = ModBlocks.WARPED_KUSH_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, WARPED_KUSH_KEY, new BlockColumnFeature(List.of(
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripeWarped.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER))),
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripeWarped.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER)))),
                Direction.UP, COLUMN_ROOM, false));

        // Ruderalis grows wild as its own crop, RIPE, so one find is a bud and the four seeds that
        // start a patch. One block tall, so a simple block does it. Where it may stand — vanilla's own
        // "would this survive here", which asks the block itself: the sniffer-diggable soils, and
        // nothing about light, since this plant stands in the dark rather than breaking (see
        // RuderalisCropBlock) — is the placed feature's to say. Never in
        // #minecraft:can_spawn_from_bone_meal: the rarest seeds in the mod would fall out of a stack
        // of bone meal in every taiga.
        // Crimson Weed grows wild as its own crop, RIPE, hanging from the crimson forest's canopy:
        // Warped Kush's two-layer block column turned DOWN, the root (UPPER) at the spot and the tip
        // (LOWER) under it. The canopy over it is the placed feature's to find.
        BlockState ripeCrimson = ModBlocks.CRIMSON_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, CRIMSON_KEY, new BlockColumnFeature(List.of(
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripeCrimson.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER))),
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripeCrimson.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER)))),
                Direction.DOWN, COLUMN_ROOM, false));

        // Ender Haze grows wild as its own crop, RIPE, on the outer End islands: a block column of all
        // five segments, root first. Where it may stand is the placed feature's to say.
        BlockState ripeEnderHaze = ModBlocks.ENDER_HAZE_CROP.defaultBlockState().setValue(EnderHazeCropBlock.AGE, EnderHazeCropBlock.MAX_AGE);
        List<BlockColumnFeature.Layer> enderHazeLayers = new ArrayList<>();
        for (int segment = 0; segment < EnderHazeCropBlock.HEIGHT; segment++) {
            enderHazeLayers.add(BlockColumnFeature.layer(ConstantInt.of(1),
                    BlockStateProvider.of(ripeEnderHaze.setValue(EnderHazeCropBlock.SEGMENT, segment))));
        }
        register(context, ENDER_HAZE_KEY, new BlockColumnFeature(enderHazeLayers, Direction.UP, COLUMN_ROOM, false));

        // Echo OG grows wild as its own crop, RIPE, on the Ancient Cities' sculk: Warped Kush's two-layer
        // block column. Where it may stand -- sculk under it, air for both halves, inside a city -- is the
        // placed feature's to say.
        BlockState ripeEcho = ModBlocks.ECHO_OG_CROP.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
        register(context, ECHO_OG_KEY, new BlockColumnFeature(List.of(
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripeEcho.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER))),
                BlockColumnFeature.layer(ConstantInt.of(1),
                        BlockStateProvider.of(ripeEcho.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER)))),
                Direction.UP, COLUMN_ROOM, false));

        register(context, RUDERALIS_KEY, new SimpleBlockFeature(BlockStateProvider.of(
                ModBlocks.RUDERALIS_CROP.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE))));
    }

    /**
     * One wild flower. A plain block, never in {@code #minecraft:can_spawn_from_bone_meal}: bone meal
     * on grass grows only the features in that tag, so a wild plant — and so free seeds — never comes
     * out of a stack of bone meal.
     */
    private static Feature flower(Block flower) {
        return new SimpleBlockFeature(BlockStateProvider.of(flower));
    }

    private static void register(BootstrapContext<Feature> context,
                                 ResourceKey<Feature> key, Feature feature) {
        context.register(key, feature);
    }
}
