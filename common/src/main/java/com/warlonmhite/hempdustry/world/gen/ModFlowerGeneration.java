package com.warlonmhite.hempdustry.world.gen;

import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.util.ModTags;
import com.warlonmhite.hempdustry.world.ModPlacedFeatures;
import net.minecraft.world.level.levelgen.GenerationStep;


public class ModFlowerGeneration {
    public static void generateFlowers() {
        // The decorated patches go into vanilla's built-in registry now, while the mod registers, so
        // they carry their ids into every world's registries.
        ModPlacedFeatures.registerPlacedFeatures();

        // Surface biomes (plains / jungles / swamps + modded equivalents). No cave tier: the newer
        // lines' grows in lush caves, which 1.16.5 does not have.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.INDICA_FLOWER_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.INDICA_PLACED
        );

        // Wild Lemon Haze — surface only, no cave tier: sativa is a sun plant. Three tiers thinning
        // out as the ground gets harsher. The biome selectors behind them are deliberately disjoint,
        // so a biome only ever matches one of these and can't be decorated twice.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.SATIVA_FLOWER_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.SATIVA_PLACED
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.SATIVA_FLOWER_GEN_SPARSE,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.SATIVA_SPARSE_PLACED
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.SATIVA_FLOWER_GEN_RARE,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.SATIVA_RARE_PLACED
        );

        // Wild Beldía, ripe, on desert riverbanks. Deserts only -- the selector holds no beach.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.BELDIA_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.BELDIA_PLACED
        );

        // Ditchweed, the feral fibre crop: temperate lowland — plains and their rivers, along the
        // water and on the open ground.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.DITCHWEED_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.DITCHWEED_PLACED
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.DITCHWEED_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.DITCHWEED_FIELD_PLACED
        );

        // Ruderalis, ripe and wild, in the two taigas: a few stands survive where the plant came
        // from, at a fraction of any other plant's rate, about twice as often in the snowy one.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.RUDERALIS_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.RUDERALIS_PLACED
        );
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.RUDERALIS_SNOWY_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.RUDERALIS_SNOWY_PLACED
        );

        // Warped Kush, ripe and wild, in warped forests.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.WARPED_KUSH_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.WARPED_KUSH_PLACED
        );

        // Crimson Weed, ripe and wild, hanging under the crimson forest's canopy.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.CRIMSON_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.CRIMSON_PLACED
        );

        // Cherry Wine, ripe and wild, in flower forests.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.CHERRY_WINE_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.CHERRY_WINE_PLACED
        );

        // Maui Wowie, wild, in the warm and lukewarm shallows.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.MAUI_WOWIE_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.MAUI_WOWIE_PLACED
        );

        // Ender Haze, ripe and wild, on the outer End islands -- never the dragon's.
        Services.REGISTRATION.addFeature(
                ModTags.Biomes.ENDER_HAZE_GEN,
                GenerationStep.Decoration.VEGETAL_DECORATION,
                () -> ModPlacedFeatures.ENDER_HAZE_PLACED
        );
    }
}
