package com.warlonmhite.hempdustry.world.gen;

import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.util.ModTags;
import com.warlonmhite.hempdustry.world.ModPlacedFeatures;
import net.minecraft.world.level.levelgen.GenerationStep;


public class ModFlowerGeneration {
    public static void generateFlowers() {
        // Surface biomes (plains / jungles / swamps + modded equivalents), less the frozen marshes other mods file
        // under the swamps.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.INDICA_FLOWER_GEN,
                ModTags.Biomes.NOT_INDICA_FLOWER_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.INDICA_PLACED_KEY
        );

        // Cave biomes (lush caves + modded underground jungles): on the cave floor. VEGETAL, not
        // UNDERGROUND_DECORATION: lush-cave moss is itself vegetation, so a step earlier the floor is
        // still stone and clay, indica finds no dirt, and the tier placed nothing at all. Added
        // features run after vanilla's in the same step, so the moss is down by the time this runs.
        // Less the surface biomes other mods file as lush (#c:is_lush, #forge:is_lush): this placement reaches the surface too, at a
        // cave's rate.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.INDICA_FLOWER_GEN_CAVE,
                ModTags.Biomes.NOT_INDICA_FLOWER_GEN_CAVE,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.INDICA_CAVE_PLACED_KEY
        );

        // Wild Lemon Haze — surface only, no cave tier: sativa is a sun plant. Three tiers thinning
        // out as the ground gets harsher. The biome tags behind them are deliberately disjoint, so
        // a biome only ever matches one of these and can't be decorated twice.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.SATIVA_FLOWER_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.SATIVA_PLACED_KEY
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.SATIVA_FLOWER_GEN_SPARSE,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.SATIVA_SPARSE_PLACED_KEY
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.SATIVA_FLOWER_GEN_RARE,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.SATIVA_RARE_PLACED_KEY
        );

        // Wild Beldía, ripe, on desert riverbanks. Deserts only -- #c:is_desert holds no beach.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.BELDIA_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.BELDIA_PLACED_KEY
        );

        // Ditchweed, the feral fibre crop: temperate lowland — plains and their rivers, along the
        // water and on the open ground. Not on the dry and alpine grasslands other mods file under the plains.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.DITCHWEED_GEN,
                ModTags.Biomes.NOT_DITCHWEED_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.DITCHWEED_PLACED_KEY
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.DITCHWEED_GEN,
                ModTags.Biomes.NOT_DITCHWEED_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.DITCHWEED_FIELD_PLACED_KEY
        );
        // Along rivers whose banks lie outside their biome (Climate Rivers'): both patches go to the bank.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.DITCHWEED_WIDE_RIVER_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.DITCHWEED_WIDE_RIVER_PLACED_KEY
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.DITCHWEED_WIDE_RIVER_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.DITCHWEED_WIDE_RIVER_FIELD_PLACED_KEY
        );

        // Ruderalis, ripe and wild, in the two taigas: a few stands survive where the plant came
        // from, at a fraction of any other plant's rate, about twice as often in the snowy one. Digging
        // it up is the route that works.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.RUDERALIS_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.RUDERALIS_PLACED_KEY
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.RUDERALIS_SNOWY_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.RUDERALIS_SNOWY_PLACED_KEY
        );

        // Warped Kush, ripe and wild, in warped forests.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.WARPED_KUSH_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.WARPED_KUSH_PLACED_KEY
        );

        // Crimson Weed, ripe and wild, hanging under the crimson forest's canopy.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.CRIMSON_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.CRIMSON_PLACED_KEY
        );

        // Cherry Wine, ripe and wild, in cherry groves.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.CHERRY_WINE_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.CHERRY_WINE_PLACED_KEY
        );

        // White Widow, wild, in pale gardens.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.WHITE_WIDOW_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.WHITE_WIDOW_PLACED_KEY
        );

        // Maui Wowie, wild, in the warm and lukewarm shallows.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.MAUI_WOWIE_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.MAUI_WOWIE_PLACED_KEY
        );

        // Echo OG, ripe and wild, on the sculk floors of Ancient Cities -- never the open deep dark.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.ECHO_OG_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ModPlacedFeatures.ECHO_OG_PLACED_KEY
        );

        // Ender Haze, ripe and wild, on the outer End islands -- never the dragon's. A step after the plants: the
        // game wants one order of a step's features across every biome of the End and stops generating it on a
        // contradiction, and other mods add their plants to vanilla's End biomes after ours, but before ours in
        // biomes of their own.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.ENDER_HAZE_GEN,
                GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
                ModPlacedFeatures.ENDER_HAZE_PLACED_KEY
        );
    }
}