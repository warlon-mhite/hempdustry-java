package com.warlonmhite.hempdustry.test;

import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.nbt.CompoundTag;
import com.warlonmhite.hempdustry.config.ModGameRules;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.block.custom.GrowLight;
import com.warlonmhite.hempdustry.block.custom.GrowPotBlock;
import com.warlonmhite.hempdustry.block.custom.HydroTrayBlock;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.PlantStress;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.StressCause;
import com.warlonmhite.hempdustry.strain.Resistance;
import com.warlonmhite.hempdustry.strain.ResistanceGenes;
import com.warlonmhite.hempdustry.strain.StressPhenomenon;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import java.util.Random;
import net.minecraft.world.InteractionHand;
import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.google.common.collect.ImmutableList;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.world.level.storage.loot.LootContext;

/**
 * Stress beyond the light, and the Grow Pot's water. Both fail silently in play: a roll that never
 * fires looks exactly like a player who was lucky, and a pot that never dries looks like one that
 * was watered.
 *
 * <p>The odds are asserted as numbers, never measured — a measured rate would be measuring the RNG.
 * The wiring is driven with a random that decides every roll: {@link #HIT} lands under any odds above
 * zero and {@link #MISS} under none, so each step either certainly stresses or certainly does not.
 */
public final class PlantStressGameTest {
    private static final BlockPos SOIL = new BlockPos(1, 1, 1);
    private static final BlockPos CROP = SOIL.above();
    /** Where a light over a Purple Kush hangs: two above its LOWER. */
    private static final BlockPos LIGHT = CROP.above(2);

    private static final Random HIT = decided(0.0F);
    private static final Random MISS = decided(0.999F);

    // ----- the causes -----

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void stressHasMoreCausesThanLight(GameTestHelper context) {
        // The agreed numbers.
        context.assertTrue(PlantStress.OVERFED == 1.0F / 9 && PlantStress.OVERWATERED == 1.0F / 4
                        && PlantStress.DRY_BED == 1.0F / 3 && PlantStress.STAGNANT == 1.0F / 6
                        && PlantStress.DRY_FIELD == 1.0F / 20,
                "the stress odds are not 1 in 9 overfed, 1 in 4 overwatered, 1 in 3 dry bed, 1 in 6 stagnant, 1 in 20 dry field");

        BlockState dryField = Blocks.FARMLAND.defaultBlockState();
        BlockState pot = ModBlocks.GROW_POT.defaultBlockState();
        BlockState tray = ModBlocks.HYDRO_TRAY.defaultBlockState();
        odds(context, dryField, StressCause.dryGround(PlantStress.DRY_FIELD), "bone-dry farmland");
        odds(context, moist(), StressCause.NONE, "moist farmland");
        odds(context, dryField.setValue(FarmBlock.MOISTURE, 1), StressCause.NONE, "farmland drying out but not yet dry");
        odds(context, Blocks.SAND.defaultBlockState(), StressCause.NONE, "sand");
        odds(context, pot, StressCause.dryGround(PlantStress.DRY_BED), "a dry Grow Pot");
        odds(context, pot.setValue(GrowPotBlock.WATERED, true), StressCause.NONE, "a watered Grow Pot");
        odds(context, tray.setValue(HydroTrayBlock.POWERED, true), StressCause.dryGround(PlantStress.DRY_BED), "a dry tray, pump running");
        odds(context, tray.setValue(HydroTrayBlock.LEVEL, 3), StressCause.overwatering(PlantStress.STAGNANT), "a watered tray with its pump off");
        odds(context, tray.setValue(HydroTrayBlock.LEVEL, 3).setValue(HydroTrayBlock.FED, true), StressCause.overwatering(PlantStress.STAGNANT),
                "a fed tray with its pump off");
        odds(context, tray.setValue(HydroTrayBlock.LEVEL, 3).setValue(HydroTrayBlock.POWERED, true), StressCause.NONE,
                "a watered tray with its pump running");

        // A field plant can be stressed now — but only flowering, only bone dry, and only on a hit.
        Block indica = ModBlocks.INDICA_CROP;
        expect(context, step(context, indica, dryField, 3, GrowLight.NATURAL, HIT), GrowLight.STRESSED,
                "a plain field plant stepping into flowering on bone-dry farmland");
        context.assertTrue(context.getBlockState(CROP.above()).getValue(GrowLight.PROPERTY) == GrowLight.STRESSED,
                "a plant stressed by its ground is drawn healthy at the top — the upper half reads "
                        + context.getBlockState(CROP.above()).getValue(GrowLight.PROPERTY));
        expect(context, step(context, indica, dryField, 2, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                "a young plant stepping on bone-dry farmland");
        expect(context, step(context, indica, moist(), 3, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                "a flowering plant on moist farmland");
        expect(context, step(context, indica, dryField, 3, GrowLight.NATURAL, MISS), GrowLight.NATURAL,
                "a missed roll on bone-dry farmland");

        // The beds.
        BlockState wetPot = pot.setValue(GrowPotBlock.WATERED, true);
        BlockState pumped = tray.setValue(HydroTrayBlock.LEVEL, 3).setValue(HydroTrayBlock.POWERED, true);
        expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, HIT), GrowLight.STRESSED,
                "a flowering plant in a dry Grow Pot");
        expect(context, step(context, indica, wetPot, 4, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                "a flowering plant in a watered Grow Pot");
        expect(context, step(context, indica, tray.setValue(HydroTrayBlock.LEVEL, 3), 4, GrowLight.NATURAL, HIT),
                GrowLight.STRESSED, "a flowering plant over still water, pump off");
        expect(context, step(context, indica, pumped, 4, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                "a flowering plant over a running pump");

        // Overfeeding: bone meal on a plant already flowering, in a bed that already has food in it.
        BlockState fedPot = wetPot.setValue(GrowPotBlock.FERTILITY, 3);
        expect(context, step(context, indica, fedPot, 4, GrowLight.NATURAL, HIT), GrowLight.STRESSED,
                "bone meal on a flowering plant in a fed pot");
        expect(context, step(context, indica, fedPot, 4, GrowLight.NATURAL, MISS), GrowLight.NATURAL,
                "a missed overfeeding roll");
        expect(context, step(context, indica, fedPot, 3, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                "bone meal on a plant not yet flowering, in a fed pot");
        expect(context, step(context, indica, pumped.setValue(HydroTrayBlock.FED, true), 4, GrowLight.NATURAL, HIT),
                GrowLight.STRESSED, "bone meal on a flowering plant in a fed tray");

        // Stress takes the light's record with it: a Grow Lamp plant burnt by its bed harvests as stressed.
        context.setBlock(LIGHT, ModBlocks.GROW_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        context.setBlock(LIGHT.above(), Blocks.REDSTONE_BLOCK);
        expect(context, step(context, indica, pot, 4, GrowLight.GROW_LAMP, MISS), GrowLight.GROW_LAMP,
                "a Grow Lamp plant in a dry pot, on a missed roll");
        expect(context, step(context, indica, pot, 4, GrowLight.GROW_LAMP, HIT), GrowLight.STRESSED,
                "a Grow Lamp plant in a dry pot, on a hit");
        context.setBlock(LIGHT, Blocks.AIR);
        context.setBlock(LIGHT.above(), Blocks.AIR);

        // Lemon Haze takes the same step, and every segment carries the record.
        expect(context, step(context, ModBlocks.SATIVA_CROP, pot, 5, GrowLight.NATURAL, HIT), GrowLight.STRESSED,
                "a flowering Lemon Haze in a dry pot");
        for (int y = 1; y <= 2; y++) {
            BlockState segment = context.getBlockState(CROP.above(y));
            context.assertTrue(segment.is(ModBlocks.SATIVA_CROP) && segment.getValue(GrowLight.PROPERTY) == GrowLight.STRESSED,
                    "a stressed Lemon Haze reads " + segment + " " + y + " up");
        }

        // Beldía is a strain like any other in a bed.
        expect(context, step(context, ModBlocks.BELDIA_CROP, pot, 4, GrowLight.NATURAL, HIT), GrowLight.STRESSED,
                "a flowering Beldía in a dry pot");
        context.succeed();
    }

    /**
     * A plant's resistances scale every cause by its own phenomenon: a dry bed by its dry-ground step, a dead
     * pump, overfeeding and a bottle by its overwatering step, and with two causes the worse after each is scaled.
     * A lost light stresses a weak plant a stage early and a resistant one only now and then.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aPlantsResistanceScalesItsStress(GameTestHelper context) {
        Block indica = ModBlocks.INDICA_CROP;
        BlockState pot = ModBlocks.GROW_POT.defaultBlockState();
        ResistanceGenes neutral = ResistanceGenes.NEUTRAL;

        // A dry pot, 1 in 3 at neutral: very weak 2 in 3, very resistant 1 in 12.
        ResistanceGenes dryWeak = neutral.with(StressPhenomenon.DRY_GROUND, Resistance.VERY_WEAK);
        ResistanceGenes dryHardy = neutral.with(StressPhenomenon.DRY_GROUND, Resistance.VERY_RESISTANT);
        expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, decided(0.6F), dryWeak), GrowLight.STRESSED,
                "a plant very weak to dry ground in a dry pot, at 0.6");
        expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, decided(0.6F), neutral), GrowLight.NATURAL,
                "a neutral plant in a dry pot, at 0.6");
        expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, decided(0.08F), dryHardy), GrowLight.STRESSED,
                "a plant very resistant to dry ground in a dry pot, at 0.08");
        expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, decided(0.09F), dryHardy), GrowLight.NATURAL,
                "a plant very resistant to dry ground in a dry pot, at 0.09");
        // A dry pot is dry ground, not wet roots.
        expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, decided(0.6F),
                        neutral.with(StressPhenomenon.OVERWATERING, Resistance.VERY_WEAK)), GrowLight.NATURAL,
                "a plant very weak to wet roots in a dry pot, at 0.6");
        // Still water with the pump off, 1 in 6: wet roots, so its overwatering step, not its dry-ground one.
        BlockState stagnant = ModBlocks.HYDRO_TRAY.defaultBlockState().setValue(HydroTrayBlock.LEVEL, 3);
        expect(context, step(context, indica, stagnant, 4, GrowLight.NATURAL, decided(0.3F),
                        neutral.with(StressPhenomenon.OVERWATERING, Resistance.VERY_WEAK)), GrowLight.STRESSED,
                "a plant very weak to wet roots over still water, at 0.3");
        expect(context, step(context, indica, stagnant, 4, GrowLight.NATURAL, decided(0.3F), dryWeak), GrowLight.NATURAL,
                "a plant very weak to dry ground over still water, at 0.3");
        // Two causes, each scaled by its own step: a dry fed pot and bone meal, dry 1 in 3 and overfed 1 in 9.
        // Very resistant to dry ground (1 in 12) and very weak to overfeeding (2 in 9): the worse is 2 in 9.
        BlockState dryFed = pot.setValue(GrowPotBlock.FERTILITY, 3);
        expect(context, step(context, indica, dryFed, 4, GrowLight.NATURAL, decided(0.2F),
                        dryHardy.with(StressPhenomenon.OVERWATERING, Resistance.VERY_WEAK)), GrowLight.STRESSED,
                "bone meal on a plant hardy to dry ground but very weak to overfeeding, in a dry fed pot, at 0.2");
        expect(context, step(context, indica, dryFed, 4, GrowLight.NATURAL, decided(0.2F),
                        dryHardy.with(StressPhenomenon.OVERWATERING, Resistance.VERY_RESISTANT)), GrowLight.NATURAL,
                "bone meal on a plant very resistant to both, in a dry fed pot, at 0.2");

        // A bottle into a wet pot, 1 in 4: very resistant 1 in 16, very weak 1 in 2; a roll of 0.3 stresses only the weak.
        ServerLevel world = context.getLevel();
        BlockPos soil = context.absolutePos(SOIL);
        BlockState wet = pot.setValue(GrowPotBlock.WATERED, true);
        for (Resistance step : new Resistance[]{Resistance.VERY_RESISTANT, Resistance.NEUTRAL, Resistance.VERY_WEAK}) {
            plant(context, indica, wet, 4, GrowLight.NATURAL);
            Genes.set(context, CROP, neutral.with(StressPhenomenon.OVERWATERING, step));
            GrowPotBlock.water(world, soil, world.getBlockState(soil), decided(0.3F));
            GrowLight expected = step == Resistance.VERY_WEAK ? GrowLight.STRESSED : GrowLight.NATURAL;
            expect(context, context.getBlockState(CROP).getValue(GrowLight.PROPERTY), expected,
                    "a bottle into a wet pot on a plant " + step + " to wet roots, at 0.3");
        }
        plant(context, indica, wet, 4, GrowLight.NATURAL);
        Genes.set(context, CROP, neutral.with(StressPhenomenon.OVERWATERING, Resistance.VERY_RESISTANT));
        GrowPotBlock.water(world, soil, world.getBlockState(soil), decided(0.06F));
        expect(context, context.getBlockState(CROP).getValue(GrowLight.PROPERTY), GrowLight.STRESSED, "a bottle into a wet pot on a very resistant plant, at 0.06");

        // A lost light: no lamp hangs over these plants, so a record of one is a lamp taken away.
        BlockState moist = moist();
        for (Resistance step : Resistance.values()) {
            GrowLight young = step(context, indica, moist, 2, GrowLight.GROW_LAMP, MISS,
                    neutral.with(StressPhenomenon.LIGHT, step));
            GrowLight expected = step.compareTo(Resistance.NEUTRAL) < 0 ? GrowLight.STRESSED : GrowLight.NATURAL;
            expect(context, young, expected, "a plant " + step + " to light losing its lamp stepping from age 2 to 3");
        }
        float[][] ignores = {{0.49F, 0.51F}, {0.74F, 0.76F}};
        Resistance[] hardy = {Resistance.RESISTANT, Resistance.VERY_RESISTANT};
        for (int i = 0; i < 2; i++) {
            ResistanceGenes genes = neutral.with(StressPhenomenon.LIGHT, hardy[i]);
            expect(context, step(context, indica, moist, 4, GrowLight.GROW_LAMP, decided(ignores[i][0]), genes),
                    GrowLight.NATURAL, "a plant " + hardy[i] + " to light losing its lamp while flowering, at " + ignores[i][0]);
            expect(context, step(context, indica, moist, 4, GrowLight.GROW_LAMP, decided(ignores[i][1]), genes),
                    GrowLight.STRESSED, "a plant " + hardy[i] + " to light losing its lamp while flowering, at " + ignores[i][1]);
        }
        expect(context, step(context, indica, moist, 4, GrowLight.GROW_LAMP, HIT, neutral), GrowLight.STRESSED,
                "a neutral plant losing its lamp while flowering, on any roll");
        // A bee's step reads the same genes.
        plant(context, indica, moist, 4, GrowLight.GROW_LAMP);
        Genes.set(context, CROP, neutral.with(StressPhenomenon.LIGHT, Resistance.VERY_RESISTANT));
        BlockPos crop = context.absolutePos(CROP);
        BlockState current = world.getBlockState(crop);
        BlockState bee = PlantStress.beeStep(world, crop, current, ((CropBlock) indica).getStateForAge(5), decided(0.7F));
        expect(context, bee.getValue(GrowLight.PROPERTY), GrowLight.NATURAL,
                "a bee's step on a plant very resistant to light, losing its lamp, at 0.7");
        context.succeed();
    }

    /**
     * A bee's step is a growth step: it reads the light and rolls like any other. Before, the bee
     * mixin only carried the record across, so a bee could see a plant through a dry flowering.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aBeeStepIsAGrowthStep(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(CROP);
        CropBlock indica = (CropBlock) ModBlocks.INDICA_CROP;

        plant(context, ModBlocks.INDICA_CROP, Blocks.FARMLAND.defaultBlockState(), 4, GrowLight.NATURAL);
        BlockState current = world.getBlockState(pos);
        BlockState hit = PlantStress.beeStep(world, pos, current, indica.getStateForAge(5), HIT);
        context.assertTrue(hit.getValue(GrowLight.PROPERTY) == GrowLight.STRESSED,
                "a bee growing a flowering plant on bone-dry farmland could not stress it: " + hit.getValue(GrowLight.PROPERTY));
        BlockState miss = PlantStress.beeStep(world, pos, current, indica.getStateForAge(5), MISS);
        context.assertTrue(miss.getValue(GrowLight.PROPERTY) == GrowLight.NATURAL,
                "a bee's missed roll stressed the plant anyway");

        // The light is read on a bee's step too: a lamp plant a bee grows with no lamp over it is stressed.
        plant(context, ModBlocks.INDICA_CROP, moist(), 4, GrowLight.LAMP);
        BlockState lamp = PlantStress.beeStep(world, pos, world.getBlockState(pos), indica.getStateForAge(5), MISS);
        context.assertTrue(lamp.getValue(GrowLight.PROPERTY) == GrowLight.STRESSED,
                "a bee grew a lamp plant with no lamp over it and it kept " + lamp.getValue(GrowLight.PROPERTY));

        // Anything that is not one of ours comes back exactly as the bee wrote it.
        BlockState wheat = Blocks.WHEAT.defaultBlockState();
        context.assertTrue(PlantStress.beeStep(world, pos, wheat, ((CropBlock) Blocks.WHEAT).getStateForAge(1), HIT)
                        == ((CropBlock) Blocks.WHEAT).getStateForAge(1), "a bee's step on wheat was changed");
        context.succeed();
    }

    // ----- the odds as data -----

    /**
     * The stress odds and the share of bone meal that fails are the grow climate's: the built-in numbers are the
     * agreed ones, the shipped file holds them, and a changed number changes what the game does. Rolls come from
     * seeds drawn off a seeded {@link java.util.Random}, so the counts are the same every run.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theStressAndBoneMealOddsAreData(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        GrowClimate.Stress built = GrowClimate.Stress.DEFAULT;
        context.assertTrue(built.equals(new GrowClimate.Stress(9, 4, 3, 6, 20)) && GrowClimate.BUILT_IN.stress().equals(built),
                "the built-in stress odds are not 1 in 9 overfed, 4 overwatered, 3 dry bed, 6 stagnant, 20 dry field: " + built);
        context.assertTrue(built.overfed() == PlantStress.OVERFED && built.overwatered() == PlantStress.OVERWATERED
                        && built.dryBed() == PlantStress.DRY_BED && built.stagnant() == PlantStress.STAGNANT
                        && built.dryField() == PlantStress.DRY_FIELD && PlantStress.DRY_FIELD == 1.0F / 20,
                "the grow climate's stress odds are not PlantStress's");
        context.assertTrue(GrowClimate.BUILT_IN.boneMealFailsOneIn() == 3 && IndicaCropBlock.BONEMEAL_FAILURE_CHANCE == 3
                        && SativaCropBlock.BONEMEAL_FAILURE_CHANCE == 3 && EnderHazeCropBlock.BONEMEAL_FAILURE_CHANCE == 3,
                "bone meal does not fail 1 in 3 on every hemp crop");
        GrowClimate shipped = GrowClimate.of(DataRegistries.of(world));
        context.assertTrue(shipped.stress().equals(built) && shipped.boneMealFailsOneIn() == 3,
                "the shipped grow_climate/default.json does not hold the built-in stress and bone meal odds: " + shipped);

        // Every bed's cause reads the odds it is handed.
        GrowClimate.Stress changed = new GrowClimate.Stress(5, 7, 10, 12, 2);
        BlockState dryField = Blocks.FARMLAND.defaultBlockState();
        BlockState tray = ModBlocks.HYDRO_TRAY.defaultBlockState();
        context.assertTrue(PlantStress.ofGround(dryField, changed).equals(StressCause.dryGround(1.0F / 2))
                        && PlantStress.ofGround(ModBlocks.GROW_POT.defaultBlockState(), changed).equals(StressCause.dryGround(1.0F / 10))
                        && PlantStress.ofGround(tray, changed).equals(StressCause.dryGround(1.0F / 10))
                        && PlantStress.ofGround(tray.setValue(HydroTrayBlock.LEVEL, 3), changed)
                        .equals(StressCause.overwatering(1.0F / 12)),
                "a bed does not stress at the odds it is handed");

        // A neutral flowering plant on bone-dry farmland, stepped on the same seeds at three odds.
        plant(context, ModBlocks.INDICA_CROP, dryField, 3, GrowLight.NATURAL);
        Genes.set(context, CROP, ResistanceGenes.NEUTRAL);
        BlockPos lower = context.absolutePos(CROP);
        Random seeds = new Random(4207L);
        int steps = 400;
        int atDefault = 0;
        int atChanged = 0;
        for (int i = 0; i < steps; i++) {
            long seed = seeds.nextLong();
            boolean inWorld = PlantStress.afterStep(world, lower, GrowLight.NATURAL, 3, 4, 2, StressCause.NONE,
                    new Random(seed), true, false) == GrowLight.STRESSED;
            boolean atBuilt = dryFieldStep(world, lower, seed, built);
            boolean atTwo = dryFieldStep(world, lower, seed, changed);
            context.assertTrue(inWorld == atBuilt, "a step on seed " + seed + " read other odds than the world's");
            context.assertTrue(!atBuilt || atTwo, "a step stressed at 1 in 20 was not at 1 in 2, on seed " + seed);
            atDefault += atBuilt ? 1 : 0;
            atChanged += atTwo ? 1 : 0;
        }
        context.assertTrue(atDefault >= 8 && atDefault <= 35,
                atDefault + " of " + steps + " steps on bone-dry farmland stressed at 1 in 20");
        context.assertTrue(atChanged >= 160 && atChanged <= 240,
                atChanged + " of " + steps + " steps on bone-dry farmland stressed at 1 in 2");

        // Bone meal: each crop rolls as the world's climate does, and the climate's number decides it.
        BlockPos pos = context.absolutePos(CROP);
        for (Block crop : ImmutableList.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP, ModBlocks.ENDER_HAZE_CROP)) {
            BlockState state = crop.defaultBlockState();
            Random cropSeeds = new Random(420L);
            for (int i = 0; i < 300; i++) {
                long seed = cropSeeds.nextLong();
                context.assertTrue(((CropBlock) crop).isBonemealSuccess(world, new Random(seed), pos, state)
                                == GrowClimate.BUILT_IN.boneMealTakes(new Random(seed)),
                        Registry.BLOCK.getKey(crop) + "'s bone meal on seed " + seed + " read other odds than the world's");
            }
        }
        context.assertTrue(takes(GrowClimate.BUILT_IN, 300) >= 170 && takes(GrowClimate.BUILT_IN, 300) <= 230,
                takes(GrowClimate.BUILT_IN, 300) + " of 300 bone meal took at 1 in 3 failing");
        context.assertTrue(takes(boneMealFailing(1), 300) == 0, "bone meal failing 1 in 1 still took");
        context.assertTrue(takes(boneMealFailing(1_000_000), 300) == 300,
                "bone meal failing 1 in a million failed " + (300 - takes(boneMealFailing(1_000_000), 300)) + " of 300 times");
        context.succeed();
    }

    /**
     * {@code world.plantStress} off: no cause stresses a plant on a roll that would, a lost lamp leaves it the sun's
     * record, and a plant stressed already is healthy again on its next random tick, every block of it. On again, the
     * same roll stresses as before.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void plantStressCanBeSwitchedOff(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Block indica = ModBlocks.INDICA_CROP;
        BlockState pot = ModBlocks.GROW_POT.defaultBlockState();
        BlockState wetPot = pot.setValue(GrowPotBlock.WATERED, true);
        BlockState stagnant = ModBlocks.HYDRO_TRAY.defaultBlockState().setValue(HydroTrayBlock.LEVEL, 3);
        // Stressed with the switch on, so the random tick that sets the plant up keeps it stressed.
        plant(context, ModBlocks.SATIVA_CROP, moist(), 7, GrowLight.STRESSED);
        ConfigGameTest.withConfig("{ \"world\": { \"plantStress\": false } }", () -> {
            context.assertFalse(PlantStress.switchedOn(world), "world.plantStress=false did not switch stress off");
            BlockPos lower = context.absolutePos(CROP);
            world.getBlockState(lower).randomTick(world, lower, MISS);
            for (int y = 0; y <= 2; y++) {
                BlockState segment = context.getBlockState(CROP.above(y));
                context.assertTrue(segment.is(ModBlocks.SATIVA_CROP) && segment.getValue(GrowLight.PROPERTY) == GrowLight.NATURAL,
                        "a stressed ripe Lemon Haze's random tick with world.plantStress=false left " + segment + " " + y + " up");
            }

            expect(context, step(context, indica, Blocks.FARMLAND.defaultBlockState(), 3, GrowLight.NATURAL, HIT),
                    GrowLight.NATURAL, "a step on bone-dry farmland with world.plantStress=false");
            expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                    "a step in a dry Grow Pot with world.plantStress=false");
            expect(context, step(context, indica, stagnant, 4, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                    "a step over still water, pump off, with world.plantStress=false");
            expect(context, step(context, indica, wetPot.setValue(GrowPotBlock.FERTILITY, 3), 4, GrowLight.NATURAL, HIT),
                    GrowLight.NATURAL, "bone meal in a fed pot with world.plantStress=false");
            expect(context, step(context, indica, wetPot, 4, GrowLight.GROW_LAMP, HIT), GrowLight.NATURAL,
                    "a flowering Grow Lamp plant that lost its lamp, with world.plantStress=false");

            plant(context, indica, wetPot, 5, GrowLight.NATURAL);
            PlantStress.roll(world, lower, StressCause.overwatering(1.0F), HIT);
            expect(context, context.getBlockState(CROP).getValue(GrowLight.PROPERTY), GrowLight.NATURAL,
                    "a bottle into a wet pot with world.plantStress=false");

            // Planted stressed; the one random tick plant() gives it is the tick that heals it.
            plant(context, indica, moist(), 6, GrowLight.STRESSED);
            for (int y = 0; y <= 1; y++) {
                expect(context, context.getBlockState(CROP.above(y)).getValue(GrowLight.PROPERTY), GrowLight.NATURAL,
                        "a stressed Purple Kush's random tick with world.plantStress=false, " + y + " up,");
            }
        });
        // The same off by the world's game rule, the file leaving it on.
        GameRuleGameTest.withRule(context, ModGameRules.PLANT_STRESS, false, () -> {
            context.assertFalse(PlantStress.switchedOn(world), "the plant_stress game rule off did not switch stress off");
            expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, HIT), GrowLight.NATURAL,
                    "a step in a dry Grow Pot with the plant_stress game rule off");
            expect(context, step(context, indica, wetPot, 4, GrowLight.GROW_LAMP, HIT), GrowLight.NATURAL,
                    "a flowering Grow Lamp plant that lost its lamp, with the plant_stress game rule off");
            plant(context, indica, wetPot, 5, GrowLight.NATURAL);
            PlantStress.roll(world, context.absolutePos(CROP), StressCause.overwatering(1.0F), HIT);
            expect(context, context.getBlockState(CROP).getValue(GrowLight.PROPERTY), GrowLight.NATURAL,
                    "a bottle into a wet pot with the plant_stress game rule off");
            plant(context, indica, moist(), 6, GrowLight.STRESSED);
            expect(context, context.getBlockState(CROP).getValue(GrowLight.PROPERTY), GrowLight.NATURAL,
                    "a stressed Purple Kush's random tick with the plant_stress game rule off");
        });
        context.assertTrue(PlantStress.switchedOn(world), "plant stress is not on at the default");
        expect(context, step(context, indica, pot, 4, GrowLight.NATURAL, HIT), GrowLight.STRESSED,
                "a step in a dry Grow Pot with the switch back on");
        expect(context, step(context, indica, wetPot, 4, GrowLight.GROW_LAMP, HIT), GrowLight.STRESSED,
                "a flowering Grow Lamp plant that lost its lamp, with the switch back on");
        context.succeed();
    }

    private static boolean dryFieldStep(ServerLevel world, BlockPos lower, long seed, GrowClimate.Stress odds) {
        return PlantStress.afterStep(world, lower, GrowLight.NATURAL, 3, 4, 2, StressCause.NONE, new Random(seed),
                true, false, odds) == GrowLight.STRESSED;
    }

    /** How many of {@code uses} bone meal grow a plant under {@code climate}, on seeds from one seeded random. */
    private static int takes(GrowClimate climate, int uses) {
        Random seeds = new Random(4200L);
        int took = 0;
        for (int i = 0; i < uses; i++) {
            took += climate.boneMealTakes(new Random(seeds.nextLong())) ? 1 : 0;
        }
        return took;
    }

    private static GrowClimate boneMealFailing(int oneIn) {
        GrowClimate c = GrowClimate.BUILT_IN;
        return new GrowClimate(c.onsetOneIn(), c.spreadOneIn(), c.air(), c.humidity(), c.biome(), c.wetReach(),
                c.trimmed(), c.fan(), c.dehumidifier(), c.uvcLamp(), c.stress(), oneIn);
    }

    // ----- the pot's water -----

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aPotTakesOneBottle(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos soil = context.absolutePos(SOIL);
        GrowPotBlock pot = (GrowPotBlock) ModBlocks.GROW_POT;
        ServerPlayer player = Players.survival(context);
        player.setGameMode(GameType.SURVIVAL);
        BlockHitResult onPot = new BlockHitResult(Vec3.atCenterOf(soil), Direction.UP, soil, false);

        // Water decides the moisture; food only works in water.
        BlockState fresh = pot.defaultBlockState();
        context.assertTrue(!fresh.getValue(GrowPotBlock.WATERED) && fresh.getValue(GrowPotBlock.FERTILITY) == 0,
                "a fresh Grow Pot is not dry and empty");
        BlockState fedDry = fresh.setValue(GrowPotBlock.FERTILITY, 3);
        context.assertTrue(pot.moisture(fedDry) == GrowPotBlock.DRY_MOISTURE && pot.speed(fedDry) == 1.0F,
                "a fed but dry pot grows like soil with water in it");
        BlockState fedWet = fedDry.setValue(GrowPotBlock.WATERED, true);
        context.assertTrue(pot.moisture(fedWet) == GrowPotBlock.WET_MOISTURE && pot.speed(fedWet) == GrowPotBlock.FERTILE_SPEED,
                "a fed, watered pot is not the best soil there is");
        BlockState plainWet = fresh.setValue(GrowPotBlock.WATERED, true);
        context.assertTrue(pot.moisture(plainWet) == GrowPotBlock.WET_MOISTURE && pot.speed(plainWet) == 1.0F,
                "a watered pot with no food is not an ordinary wet field");

        // A bottle from the hand waters it and hands back the glass.
        context.setBlock(SOIL, fresh);
        ItemStack bottle = waterBottle();
        player.setItemInHand(InteractionHand.MAIN_HAND, bottle);
        context.assertTrue(Line.useItemOn(world.getBlockState(soil),bottle, world, player, InteractionHand.MAIN_HAND, onPot).consumesAction(),
                "a Grow Pot refused a water bottle");
        context.assertTrue(context.getBlockState(SOIL).getValue(GrowPotBlock.WATERED), "a bottle did not water the pot");
        context.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).getItem() == Items.GLASS_BOTTLE,
                "watering a pot did not hand back the glass bottle");

        // A bucket is refused by accepting the click and doing nothing. Only an accepted result stops
        // the client going on to the bucket's own use, which pours a water block into the plant's
        // space: a PASS does not, and neither does a FAIL (it was FAIL first, and a real client poured).
        context.setBlock(SOIL, fresh);
        ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
        player.setItemInHand(InteractionHand.MAIN_HAND, bucket);
        ItemInteractionResult refused = Line.useItemOn(world.getBlockState(soil),bucket, world, player, InteractionHand.MAIN_HAND, onPot);
        context.assertTrue(refused.consumesAction(), "a Grow Pot answered a water bucket with " + refused
                + " — not accepted, so the client goes on to pour it");
        context.assertTrue(bucket.getItem() == Items.WATER_BUCKET && !context.getBlockState(SOIL).getValue(GrowPotBlock.WATERED),
                "a refused bucket was used anyway");

        // A second bottle into a wet pot is overwatering: a flowering plant may be stressed, and is
        // drawn so at once; a young one never is; and the water is poured either way.
        BlockState wet = fresh.setValue(GrowPotBlock.WATERED, true);
        plant(context, ModBlocks.INDICA_CROP, wet, 5, GrowLight.NATURAL);
        GrowPotBlock.water(world, soil, world.getBlockState(soil), HIT);
        context.assertTrue(context.getBlockState(CROP).getValue(GrowLight.PROPERTY) == GrowLight.STRESSED
                        && context.getBlockState(CROP.above()).getValue(GrowLight.PROPERTY) == GrowLight.STRESSED,
                "overwatering a flowering plant did not stress both its halves");
        plant(context, ModBlocks.INDICA_CROP, wet, 5, GrowLight.NATURAL);
        GrowPotBlock.water(world, soil, world.getBlockState(soil), MISS);
        context.assertTrue(context.getBlockState(CROP).getValue(GrowLight.PROPERTY) == GrowLight.NATURAL,
                "a missed overwatering roll stressed the plant");
        plant(context, ModBlocks.INDICA_CROP, wet, 3, GrowLight.NATURAL);
        GrowPotBlock.water(world, soil, world.getBlockState(soil), HIT);
        context.assertTrue(context.getBlockState(CROP).getValue(GrowLight.PROPERTY) == GrowLight.NATURAL,
                "overwatering stressed a plant that was not yet flowering");
        plant(context, ModBlocks.INDICA_CROP, wet, 7, GrowLight.NATURAL);
        GrowPotBlock.water(world, soil, world.getBlockState(soil), HIT);
        context.assertTrue(context.getBlockState(CROP).getValue(GrowLight.PROPERTY) == GrowLight.NATURAL,
                "overwatering stressed a ripe plant, which has finished growing");
        plant(context, ModBlocks.INDICA_CROP, fresh, 5, GrowLight.NATURAL);
        GrowPotBlock.water(world, soil, world.getBlockState(soil), HIT);
        context.assertTrue(context.getBlockState(SOIL).getValue(GrowPotBlock.WATERED)
                        && context.getBlockState(CROP).getValue(GrowLight.PROPERTY) == GrowLight.NATURAL,
                "watering a dry pot was treated as overwatering");

        // A bottle used on the plant waters its pot — Lemon Haze clicked at the very top.
        plant(context, ModBlocks.SATIVA_CROP, fresh, 6, GrowLight.NATURAL);
        BlockPos top = context.absolutePos(CROP.above(2));
        context.assertTrue(world.getBlockState(top).is(ModBlocks.SATIVA_CROP),
                "Lemon Haze did not stand three tall, so this probe proves nothing");
        ItemStack onPlant = waterBottle();
        player.setItemInHand(InteractionHand.MAIN_HAND, onPlant);
        BlockHitResult atTop = new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false);
        context.assertTrue(Line.useItemOn(world.getBlockState(top),onPlant, world, player, InteractionHand.MAIN_HAND, atTop).consumesAction()
                        && context.getBlockState(SOIL).getValue(GrowPotBlock.WATERED),
                "a bottle used on the top of a potted plant did not water its pot");

        // The plant drinks when it ripens, and eats with it.
        plant(context, ModBlocks.INDICA_CROP, fedWet, 6, GrowLight.NATURAL);
        BlockPos crop = context.absolutePos(CROP);
        ((CropBlock) ModBlocks.INDICA_CROP).performBonemeal(world, MISS, crop, world.getBlockState(crop));
        BlockState after = context.getBlockState(SOIL);
        context.assertTrue(!after.getValue(GrowPotBlock.WATERED) && after.getValue(GrowPotBlock.FERTILITY) == 2,
                "a plant ripening in a pot left it " + after + " — it drinks the water and eats one charge");

        // Picked up, a pot keeps its food and not its water.
        ItemStack dropped = potDrop(world, soil, fedWet);
        CompoundTag kept = dropped.getTagElement("BlockStateTag");
        context.assertTrue(kept != null && "3".equals(kept.getString("fertility"))
                        && !kept.contains("watered"),
                "a watered pot at fertility 3 dropped as " + dropped + " with " + kept);

        // No evaporation for a bottle: the newer lines' vanilla makes mud with one in the Nether, so a pot
        // there waters.
        ServerLevel nether = world.getServer().getLevel(Level.NETHER);
        context.assertTrue(nether != null, "this server has no Nether, so this proves nothing");
        BlockPos netherPos = new BlockPos(0, 64, 0);
        nether.setBlockAndUpdate(netherPos, pot.defaultBlockState());
        GrowPotBlock.water(nether, netherPos, nether.getBlockState(netherPos), MISS);
        boolean netherWatered = nether.getBlockState(netherPos).getValue(GrowPotBlock.WATERED);
        nether.setBlockAndUpdate(netherPos, Blocks.AIR.defaultBlockState());
        context.assertTrue(netherWatered, "a bottle did not water a pot in the Nether");
        context.succeed();
    }

    private static final BlockPos DISPENSER = new BlockPos(0, 1, 1);
    private static final BlockPos PULSE = new BlockPos(0, 2, 1);

    /**
     * A dispenser's water bottle waters a pot and keeps the glass; anything else still gets vanilla's
     * behaviour. 1.16.5 has no mud (1.19) and gives a plain potion no dispenser behaviour of its own, so
     * vanilla's there is the default one: the bottle is shot out whole, and the dirt stays dirt.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aDispenserWatersAPot(GameTestHelper context) {
        context.setBlock(SOIL, ModBlocks.GROW_POT);
        context.setBlock(DISPENSER, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        DispenserBlockEntity dispenser = ((DispenserBlockEntity) context.getBlockEntity(DISPENSER));
        dispenser.setItem(0, waterBottle());
        context.pulseRedstone(PULSE, 1);

        context.runAtTickTime(10, () -> {
            context.assertTrue(context.getBlockState(SOIL).getValue(GrowPotBlock.WATERED), "the dispenser did not water the pot");
            context.assertTrue(dispenser.getItem(0).getItem() == Items.GLASS_BOTTLE,
                    "the dispenser did not keep the glass bottle: slot 0 holds " + dispenser.getItem(0));
            context.setBlock(SOIL, Blocks.DIRT);
            dispenser.setItem(0, waterBottle());
            context.pulseRedstone(PULSE, 1);
        });

        context.runAtTickTime(20, () -> {
            boolean shotOut = context.getEntities(net.minecraft.world.entity.EntityType.ITEM, SOIL, 4.0).stream()
                    .anyMatch(item -> item.getItem().getItem() == Items.POTION);
            context.assertTrue(context.getBlockState(SOIL).is(Blocks.DIRT) && dispenser.getItem(0).isEmpty() && shotOut,
                    "a dispensed water bottle no longer flies out over dirt — vanilla's behaviour was replaced, not wrapped");
            context.succeed();
        });
    }

    // ----- helpers -----

    /** A random whose every float is {@code value}, so a roll's outcome is decided in advance. */
    private static Random decided(float value) {
        return new Random(0L) {
            @Override
            public float nextFloat() {
                return value;
            }
        };
    }

    private static BlockState moist() {
        // 7 is farmland's wettest; 1.16.5 names no MAX_MOISTURE for it.
        return Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
    }

    private static ItemStack waterBottle() {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
    }

    private static void odds(GameTestHelper context, BlockState floor, StressCause expected, String what) {
        StressCause actual = PlantStress.ofGround(floor, PlantStress.odds(context.getLevel()));
        context.assertTrue(actual.equals(expected), what + " stresses with " + actual + " a step, expected " + expected);
    }

    private static void expect(GameTestHelper context, GrowLight actual, GrowLight expected, String what) {
        context.assertTrue(actual == expected, what + " left the plant " + actual + ", expected " + expected);
    }

    /** A plant of {@code crop} at {@code age} on {@code soil}, with its segments grown in by a same-age reconcile. */
    private static void plant(GameTestHelper context, Block crop, BlockState soil, int age, GrowLight record) {
        // Only the old plant's segments: a light hung above the plant stays where it is.
        for (int y = 2; y >= 1; y--) {
            if (context.getBlockState(CROP.above(y)).getBlock() instanceof CropBlock) {
                context.setBlock(CROP.above(y), Blocks.AIR);
            }
        }
        // A tray's pump follows real redstone, so a running one needs a signal beside it.
        boolean pumped = soil.getBlock() instanceof HydroTrayBlock && soil.getValue(HydroTrayBlock.POWERED);
        context.setBlock(SOIL.north(), pumped ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
        context.setBlock(SOIL, soil);
        context.setBlock(CROP, Defoliation.unworked(crop.defaultBlockState())
                .setValue(BlockStateProperties.AGE_7, age).setValue(GrowLight.PROPERTY, record));
        Genes.neutral(context, CROP);
        // A random tick reconciles the missing segments; MISS keeps it from growing the plant too.
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(CROP);
        world.getBlockState(pos).randomTick(world, pos, MISS);
    }

    /** One bone meal step on a fresh neutral plant, with its roll decided, and the record it leaves. */
    private static GrowLight step(GameTestHelper context, Block crop, BlockState soil, int age, GrowLight record,
                                  Random roll) {
        return step(context, crop, soil, age, record, roll, ResistanceGenes.NEUTRAL);
    }

    /** One bone meal step on a fresh plant with {@code genes}, with its roll decided, and the record it leaves. */
    private static GrowLight step(GameTestHelper context, Block crop, BlockState soil, int age, GrowLight record,
                                  Random roll, ResistanceGenes genes) {
        plant(context, crop, soil, age, record);
        Genes.set(context, CROP, genes);
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(CROP);
        ((CropBlock) crop).performBonemeal(world, roll, pos, world.getBlockState(pos));
        context.assertTrue(context.getBlockState(CROP).getValue(BlockStateProperties.AGE_7) == age + 1,
                "the step did not grow the plant, so this probe proves nothing");
        return context.getBlockState(CROP).getValue(GrowLight.PROPERTY);
    }

    private static ItemStack potDrop(ServerLevel world, BlockPos pos, BlockState state) {
        LootTable table = world.getServer().getLootTables().get(ModBlocks.GROW_POT.getLootTable());
        // 1.16.5's loot context carries its own random, so the seed goes into the context.
        LootContext loot = new LootContext.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .create(LootContextParamSets.BLOCK);
        List<ItemStack> drops = table.getRandomItems(loot);
        return drops.isEmpty() ? ItemStack.EMPTY : drops.get(0);
    }
}
