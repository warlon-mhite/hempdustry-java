package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.strain.ModStrains;
import net.minecraft.resources.ResourceKey;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.block.ModCrops;
import net.minecraft.world.level.block.state.BlockState;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.block.custom.IndustrialHempCropBlock;
import com.warlonmhite.hempdustry.item.custom.StrainPlantItem;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.registry.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import com.google.common.collect.ImmutableMap;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;

/**
 * The crop list every other list of the mod is drawn from ({@link ModCrops}) holds every crop, once, and
 * agrees with the strains: a crop left out of it would get no plant record, no compost, no tint, no tag
 * and no seed loot, each failing somewhere else or nowhere at all.
 */
public final class ModCropsGameTest {
    private ModCropsGameTest() {
    }

    /**
     * The wild plant of every crop that burns burns as vanilla's own flowers do, at the poppy's odds; the rest (the
     * Nether's, the End's, the sea's) do not burn at all. The 2.1 flowers burnt at a third of the rate, so a burning
     * meadow took its poppies and left Wild Purple Kush standing.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 20)
    public static void aWildPlantBurnsAsAFlower(GameTestHelper context) {
        TestPlatform.Flammability poppy = TestPlatform.INSTANCE.flammability(Blocks.POPPY);
        context.assertTrue(poppy.igniteOdds() > 0 && poppy.burnOdds() > 0,
                "a poppy does not burn here, so the check below proves nothing: " + poppy);
        Map<String, String> findings = new TreeMap<>();
        int burning = 0;
        for (ModCrops.Crop crop : ModCrops.ALL) {
            if (!crop.wild().isPresent()) {
                continue;
            }
            Block flower = crop.wild().get().flower();
            TestPlatform.Flammability odds = TestPlatform.INSTANCE.flammability(flower);
            TestPlatform.Flammability expected = crop.burns() ? poppy : new TestPlatform.Flammability(0, 0);
            burning += crop.burns() ? 1 : 0;
            if (!odds.equals(expected)) {
                findings.put(Registry.BLOCK.getKey(flower).toString(), odds + ", expected " + expected);
            }
        }
        context.assertTrue(burning >= 2, "only " + burning + " wild plants burn: the sweep saw too little");
        context.assertTrue(findings.isEmpty(), "wild plants that do not burn as a flower: " + findings);
        context.succeed();
    }

    /** Every crop block and seed item of the mod is in the list, once, and each entry agrees with its strain. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 20)
    public static void everyCropIsListedOnce(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int crops = 0;
        for (Block block : Registry.BLOCK) {
            ResourceLocation id = Registry.BLOCK.getKey(block);
            if (!Sweep.ours(id) || !(block instanceof CropBlock)) {
                continue;
            }
            crops++;
            long listed = ModCrops.ALL.stream().filter(crop -> crop.crop() == block).count();
            if (listed != 1) {
                findings.put(id.toString(), "listed " + listed + " times in the crop list");
            }
        }
        Sweep.atLeast(context, "crop blocks", crops, 12);

        int seeds = 0;
        for (Item item : Registry.ITEM) {
            ResourceLocation id = Registry.ITEM.getKey(item);
            if (!Sweep.ours(id) || !(item instanceof StrainPlantItem.Seeds planting)) {
                continue;
            }
            seeds++;
            // A wild plant picked whole plants itself again (Ditchweed): it must be a listed wild plant.
            if (ModCrops.wilds().anyMatch(wild -> wild.flower() == planting.getBlock())) {
                continue;
            }
            Optional<ModCrops.Crop> crop = ModCrops.of(planting.getBlock());
            if (!crop.isPresent() || crop.get().seeds() != item) {
                findings.put(id.toString(), "plants " + Registry.BLOCK.getKey(planting.getBlock())
                        + ", which the crop list does not give these seeds");
            }
        }
        Sweep.atLeast(context, "seed items", seeds, 13);

        for (ModCrops.Crop crop : ModCrops.ALL) {
            String id = Registry.BLOCK.getKey(crop.crop()).toString();
            if (!(crop.seeds() instanceof BlockItem planting) || planting.getBlock() != crop.crop()) {
                findings.put(id, "its listed seeds plant something else");
            }
            crop.buds().filter(buds -> !(buds instanceof StrainPlantItem.Buds))
                    .ifPresent(buds -> findings.put(id, Registry.ITEM.getKey(buds) + " is listed as its buds"));
        }

        // A strain of ours grown from a listed crop names the same buds and the same wild plant.
        int strains = 0;
        for (Holder.Reference<Strain> strain : Strain.all(DataRegistries.of(context.getLevel()))) {
            if (!Sweep.ours(strain.key().location())) {
                continue;
            }
            Optional<ModCrops.Crop> crop = strain.value().seedItem()
                    .flatMap(seed -> seed instanceof BlockItem planting ? ModCrops.of(planting.getBlock()) : Optional.empty());
            if (!crop.isPresent()) {
                continue;
            }
            strains++;
            String id = strain.key().location().toString();
            if (!crop.get().buds().filter(buds -> buds == strain.value().buds()).isPresent()) {
                findings.put(id, "its buds are not its crop's in the crop list");
            }
            // A strain with no wild plant of its own grows wild as its crop, and names that.
            Optional<Block> listedWild = Optional.of(crop.get().wild().map(ModCrops.Wild::flower).orElse(crop.get().crop()));
            if (!listedWild.equals(strain.value().wildFlower())) {
                findings.put(id, "its wild plant " + strain.value().wildFlower() + " is not the crop list's " + listedWild);
            }
        }
        Sweep.atLeast(context, "strains grown from a listed crop", strains, 11);

        Sweep.report(context, "every crop is in the crop list once", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * Each strain with art of its own wears one number and keeps it, on every version: the number is written into
     * the strain's file and picks its art on a packed device. Maui Wowie is the 16th, and nothing wears 15: it is the
     * number of a strain of the newer lines whose home this Minecraft does not have, and an item brought from here
     * to there would wear that strain's art.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 20)
    public static void everyStrainKeepsItsArtNumber(GameTestHelper context) {
        Line.equal(context, ModStrains.modelIndex(ModStrains.MAUI_WOWIE), 16, "Maui Wowie's art number");
        Line.equal(context, ModStrains.modelIndex(ModStrains.DUD_WEED), 14, "Dud Weed's art number");
        Map<Integer, String> worn = new TreeMap<>();
        Map<String, String> findings = new TreeMap<>();
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            String id = key.location().toString();
            int index = ModStrains.modelIndex(key);
            String other = worn.put(index, id);
            if (other != null) {
                findings.put(id, "wears " + index + ", as " + other + " does");
            }
            int loaded = DataRegistries.of(context.getLevel()).lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(key).value().modelIndex();
            if (loaded != index) {
                findings.put(id, "wears " + index + " in code and " + loaded + " in its file");
            }
        }
        for (Holder.Reference<Strain> strain : Strain.all(DataRegistries.of(context.getLevel()))) {
            if (strain.value().modelIndex() == 15) {
                findings.put(strain.key().location().toString(), "wears 15, the number left empty here");
            }
        }
        context.assertTrue(!worn.containsKey(15) && !worn.containsKey(0), "a built-in strain wears 15 or no number: " + worn);
        Sweep.report(context, "every strain keeps its art number", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * A planted plant rolls from its own strain's sheets: the record finds every listed crop's strain, so none of
     * them falls back on the defaults (Purple Kush's numbers), which every roll test would pass with. Industrial
     * Hemp, no strain, rolls from sheets of its own.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 20)
    public static void everyCropRollsFromItsOwnSheets(GameTestHelper context) {
        var level = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        int seen = 0;
        for (ModCrops.Crop crop : ModCrops.ALL) {
            BlockState root = crop.crop().defaultBlockState();
            String id = Registry.BLOCK.getKey(crop.crop()).toString();
            if (crop.crop() instanceof IndustrialHempCropBlock) {
                if (!PlantRecordBlockEntity.resistancesOf(level, root).equals(IndustrialHempCropBlock.RESISTANCES)
                        || !PlantRecordBlockEntity.resinOf(level, root).equals(IndustrialHempCropBlock.RESIN)) {
                    findings.put(id, "does not roll Industrial Hemp's own sheets");
                }
                seen++;
                continue;
            }
            Optional<Strain> strain = Strain.all(DataRegistries.of(level)).stream().map(Holder::value)
                    .filter(value -> value.seedItem().filter(seeds -> seeds == crop.seeds()).isPresent()).findFirst();
            if (!strain.isPresent()) {
                findings.put(id, "no strain is grown from its seeds");
                continue;
            }
            seen++;
            Strain own = strain.get();
            if (!PlantRecordBlockEntity.potencyOf(level, root).equals(own.traits().potency())) {
                findings.put(id, "rolls a potency band from " + PlantRecordBlockEntity.potencyOf(level, root) + ", not " + own.traits().potency());
            } else if (!PlantRecordBlockEntity.qualityOf(level, root).equals(own.traits().quality())) {
                findings.put(id, "rolls a quality gene from " + PlantRecordBlockEntity.qualityOf(level, root) + ", not " + own.traits().quality());
            } else if (!PlantRecordBlockEntity.resistancesOf(level, root).equals(own.traits().resistances())) {
                findings.put(id, "rolls resistances from another sheet than its strain's");
            } else if (!PlantRecordBlockEntity.resinOf(level, root).equals(own.traits().resin())) {
                findings.put(id, "rolls resin from " + PlantRecordBlockEntity.resinOf(level, root) + ", not " + own.traits().resin());
            }
        }
        Sweep.atLeast(context, "crops", seen, 12);
        Sweep.report(context, "every crop rolls from its own sheets", findings, ImmutableMap.of());
        context.succeed();
    }
}
