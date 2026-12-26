package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.custom.BeldiaCropBlock;
import com.warlonmhite.hempdustry.block.custom.CrimsonWeedCropBlock;
import com.warlonmhite.hempdustry.block.custom.EchoOgCropBlock;
import com.warlonmhite.hempdustry.block.custom.MauiWowieCropBlock;
import com.warlonmhite.hempdustry.block.custom.RuderalisCropBlock;
import com.warlonmhite.hempdustry.block.custom.WarpedKushCropBlock;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.block.custom.GrowLight;
import com.warlonmhite.hempdustry.block.custom.Mildew;
import com.warlonmhite.hempdustry.block.custom.GrowPotBlock;
import com.warlonmhite.hempdustry.block.custom.HydroTrayBlock;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.IndustrialHempCropBlock;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.TriplePlantSegment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * What a plant keeps when another mod writes it raw.
 *
 * <p>Harvesters that replant, instant fertilisers and growth soils in other mods change any {@code CropBlock}
 * with {@code level.setBlock(pos, crop.getStateForAge(age))}. That state is the crop's default with a new age:
 * no trims, no rub, no light record, a root wherever it lands, and only the one block written. Each test writes
 * one of those patterns onto a whole plant exactly as such a mod does, and asks that the plant comes out as its
 * own growth step, or a fresh planting, would have left it.
 */
public final class RawWritesGameTest {
    private static final BlockPos SOIL = new BlockPos(1, 1, 1);
    private static final BlockPos CROP = SOIL.above();
    /** The tallest plant is five blocks; one more is checked to be empty. */
    private static final int COLUMN = 6;

    /** The field crops, which stand in farmland and in a Grow Pot. */
    private static final List<Block> CROPS = List.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP);
    /**
     * Every tall crop of the mod, each on the ground it grows in: the two- and three-tall bodies and five-tall Ender
     * Haze, standing or hanging (Crimson Weed), on land or under water (Maui Wowie). Only Ruderalis is left out: a
     * plain one-block crop, whose raw write is its own growth (see {@link #aRawReplantStartsANewRuderalis}).
     */
    private static final List<Block> TALL = ModCrops.ALL.stream().map(ModCrops.Crop::crop)
            .filter(crop -> crop instanceof IndicaCropBlock || crop instanceof SativaCropBlock
                    || crop instanceof EnderHazeCropBlock)
            .toList();
    /** Where a hanging plant's root hangs from: under the ceiling it holds on to, as high as the test's room allows. */
    private static final BlockPos HANGING_ROOT = new BlockPos(1, 6, 1);

    /** A random whose every roll misses, so no step of ours can stress the plant by chance. */
    private static final RandomSource MISS = new SingleThreadedRandomSource(0L) {
        @Override
        public float nextFloat() {
            return 0.99F;
        }
    };

    /** A growth soil or a bee from another mod: one stage up, raw, on a plant that has been worked. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aRawGrowthStepKeepsWhatThePlantWentThrough(GameTestHelper context) {
        Sweep.atLeast(context, "tall crops held to the raw writes", TALL.size(), 12);
        for (Block crop : TALL) {
            ground(context, crop, field(crop));
            place(context, crop, root(crop, 3, worked(crop), true, false, false));
            raw(context, crop, seg(crop, 0), 4);
            expect(context, crop, root(crop, 4, worked(crop), true, false, false),
                    "grown one stage raw from a trimmed, stressed age 3");
        }
        context.succeed();
    }

    /**
     * A ground that harvests what ripens on it (Just Dire Things' goo soil): it takes the plant inside the very
     * write that ripened it, and plants a seed in its place. What stands afterwards is that seedling alone,
     * never a ripe top over it, whether the plant ripened by a step of ours (bone meal) or by the soil's own
     * raw write, which is how the goo soil grows a crop.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aPlantTakenAsItRipensLeavesOnlyTheReplanting(GameTestHelper context) {
        BlockPos soil = context.absolutePos(SOIL);
        for (boolean ours : new boolean[]{true, false}) {
            String how = ours ? "by bone meal" : "by a raw write";
            for (Block crop : CROPS) {
                ground(context, wetFarmland());
                place(context, crop, root(crop, IndicaCropBlock.MAX_AGE - 1, GrowLight.NATURAL, false, false, false));
                HarvestingGround.watch(soil);
                try {
                    if (ours) {
                        ((BonemealableBlock) crop).performBonemeal(context.getLevel(), MISS,
                                context.absolutePos(CROP), context.getBlockState(CROP));
                    } else {
                        raw(context, crop, CROP, IndicaCropBlock.MAX_AGE);
                    }
                } finally {
                    HarvestingGround.forget(soil);
                }
                context.assertTrue(!HarvestingGround.taken().isEmpty(),
                        name(crop) + " ripened " + how + " on a harvesting ground and the ground took nothing");
                expect(context, crop, crop.defaultBlockState(), "ripened " + how + " and harvested by its ground");
            }
        }
        context.succeed();
    }

    /** An instant fertiliser: straight to ripe, raw, on a potted plant, and on one with no room to grow. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aRawRipeningGrowsTheWholePlantAndEatsFromItsPot(GameTestHelper context) {
        BlockState fedPot = ModBlocks.GROW_POT.defaultBlockState()
                .setValue(GrowPotBlock.FERTILITY, 3).setValue(GrowPotBlock.WATERED, true);
        for (Block crop : CROPS) {
            String name = name(crop);
            ground(context, fedPot);
            place(context, crop, root(crop, 3, worked(crop), true, false, false));
            raw(context, crop, CROP, IndicaCropBlock.MAX_AGE);
            expect(context, crop, root(crop, IndicaCropBlock.MAX_AGE, worked(crop), true, false, false),
                    "ripened raw from a trimmed, stressed age 3 in a Grow Pot");
            BlockState pot = context.getBlockState(SOIL);
            context.assertTrue(pot.getValue(GrowPotBlock.FERTILITY) == 2 && !pot.getValue(GrowPotBlock.WATERED),
                    name + " ripened raw in a fed, watered pot and left it " + pot + ": a plant that ripens eats once and drinks");

            // Boxed in: the same ceiling as bone meal and the random tick, one stage short of needing the block above.
            ground(context, wetFarmland());
            place(context, crop, root(crop, 1, GrowLight.NATURAL, false, false, false));
            context.setBlock(CROP.above(), Blocks.STONE);
            raw(context, crop, CROP, IndicaCropBlock.MAX_AGE);
            BlockState stalk = root(crop, 3, GrowLight.NATURAL, false, false, false);
            BlockState boxed = withMildewOf(context.getBlockState(CROP), stalk);
            context.assertTrue(boxed == stalk,
                    name + " ripened raw under a block of stone came out " + boxed + ", not an age-3 stalk");
            context.assertTrue(context.getBlockState(CROP.above()).is(Blocks.STONE), name + " grew through stone");
        }
        context.succeed();
    }

    /** A harvester that replants: the root goes back to a seedling, so the rest of the plant has to go with it. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aRawReplantStartsANewPlant(GameTestHelper context) {
        for (Block crop : TALL) {
            ground(context, crop, field(crop));
            place(context, crop, root(crop, IndicaCropBlock.MAX_AGE, GrowLight.GROW_LAMP, true, true, true));
            raw(context, crop, seg(crop, 0), 0);
            // A new plant: none of the old one's trims, rub or light, and nothing standing above it.
            expect(context, crop, ((CropBlock) crop).getStateForAge(0), "replanted raw from a worked, ripe plant");
        }
        context.succeed();
    }

    /** A harvester or a scythe that takes a ripe top for a crop of its own and replants it. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aRawWriteAboveTheRootLeavesThePlantWhole(GameTestHelper context) {
        for (Block crop : TALL) {
            BlockState ripe = root(crop, IndicaCropBlock.MAX_AGE, GrowLight.GROW_LAMP, true, true, false);
            int height = wholePlant(crop, ripe).size();
            for (int up = 1; up < height; up++) {
                ground(context, crop, field(crop));
                place(context, crop, ripe);
                raw(context, crop, seg(crop, up), 0);
                expect(context, crop, ripe, "replanted raw " + up + " block(s) above its root");
            }
        }
        context.succeed();
    }

    /**
     * A growth soil that ticks the plant on it several times from one read of it (Irregular Implements' Fertilized
     * Dirt: three random ticks of the block above, each handed the state it read before the first): once the first
     * tick has grown the plant, the next ones hand it the state it had a stage earlier. The plant ages from what
     * stands, so such a tick never takes it back a stage, whether it grew or just ripened.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aTickHandedAnOlderStateLeavesThePlantAsItStands(GameTestHelper context) {
        for (Block crop : TALL) {
            for (int age : new int[]{5, IndicaCropBlock.MAX_AGE}) {
                BlockState now = root(crop, age, worked(crop), true, false, false);
                ground(context, crop, field(crop));
                place(context, crop, now);
                root(crop, age - 1, worked(crop), true, false, false)
                        .randomTick(context.getLevel(), context.absolutePos(seg(crop, 0)), MISS);
                expect(context, crop, now, "at age " + age + ", ticked with its state from age " + (age - 1));
            }
        }
        context.succeed();
    }

    /**
     * The raw write above the root leaves no record behind it: the game makes a block entity from the root's state
     * it was handed, after the crop has put the block back, and the crop takes it away again. Only the root keeps
     * one. One crop after another, a few ticks apart, since the record goes on the server's next turn.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aRawWriteAboveTheRootLeavesNoRecordThere(GameTestHelper context) {
        checkNoStrayRecord(context, 0);
    }

    private static void checkNoStrayRecord(GameTestHelper context, int index) {
        if (index == TALL.size()) {
            context.succeed();
            return;
        }
        Block crop = TALL.get(index);
        BlockState ripe = root(crop, IndicaCropBlock.MAX_AGE, GrowLight.NATURAL, false, false, false);
        int height = wholePlant(crop, ripe).size();
        ground(context, crop, field(crop));
        place(context, crop, ripe);
        raw(context, crop, seg(crop, 1), 0);
        context.runAfterDelay(6, () -> {
            context.assertTrue(context.getLevel().getBlockEntity(context.absolutePos(seg(crop, 0))) != null,
                    name(crop) + "'s root lost its record: it is " + context.getBlockState(seg(crop, 0)));
            for (int up = 1; up < height; up++) {
                var stray = context.getLevel().getBlockEntity(context.absolutePos(seg(crop, up)));
                context.assertTrue(stray == null, name(crop) + ", written raw above its root, keeps a "
                        + stray + " " + up + " block(s) above it");
            }
            checkNoStrayRecord(context, index + 1);
        });
    }

    /**
     * The same click on the root: the harvest is taken and the age set back, every other property kept. What
     * stands is a new plant, and none of the old one's trims or rub, which a seedling could not have earned,
     * may move its harvest.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aReplantingAgeWrittenOnTheRootStartsANewPlant(GameTestHelper context) {
        for (Block crop : TALL) {
            ground(context, crop, field(crop));
            place(context, crop, root(crop, IndicaCropBlock.MAX_AGE, GrowLight.GROW_LAMP, true, true, true));
            BlockPos at = context.absolutePos(seg(crop, 0));
            ServerLevel world = context.getLevel();
            world.setBlockAndUpdate(at, world.getBlockState(at).setValue(BlockStateProperties.AGE_7, 0));
            expect(context, crop, root(crop, 0, GrowLight.GROW_LAMP, false, false, false),
                    "set back to age 0 on its root from a worked, ripe plant");
        }
        context.succeed();
    }

    /**
     * The same click on a mildewed or sulfured root: the seedling it leaves is a new plant, clean, as one broken
     * and planted again would be. Kept, a field under a click harvest would never be rid of mildew.
     */
    public static void aReplantingAgeWrittenOnTheRootLeavesNoMildew(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        int seen = 0;
        for (Block crop : TALL) {
            if (!crop.defaultBlockState().hasProperty(Mildew.PROPERTY)) {
                continue;
            }
            for (Mildew was : List.of(Mildew.MILDEWED, Mildew.SULFURED)) {
                seen++;
                ground(context, crop, field(crop));
                place(context, crop, root(crop, IndicaCropBlock.MAX_AGE, GrowLight.NATURAL, false, false, false)
                        .setValue(Mildew.PROPERTY, was));
                BlockPos at = context.absolutePos(seg(crop, 0));
                world.setBlockAndUpdate(at, world.getBlockState(at).setValue(BlockStateProperties.AGE_7, 0));
                Mildew now = context.getBlockState(seg(crop, 0)).getValue(Mildew.PROPERTY);
                context.assertTrue(now == Mildew.CLEAN, name(crop) + " " + was.getSerializedName()
                        + ", set back to age 0 on its root, is still " + now.getSerializedName());
            }
        }
        Sweep.atLeast(context, "mildewed replants", seen, 4);
        context.succeed();
    }

    /**
     * A right-click harvest that replants a ripe crop by setting its age back on the block clicked, keeping
     * every other property. On a block above the root that pays nothing, since the plant's loot is the root's,
     * and must not leave a seedling segment inside a ripe plant.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aReplantingAgeWrittenAboveTheRootLeavesThePlantWhole(GameTestHelper context) {
        for (Block crop : TALL) {
            BlockState ripe = root(crop, IndicaCropBlock.MAX_AGE, GrowLight.GROW_LAMP, true, true, false);
            int height = wholePlant(crop, ripe).size();
            for (int up = 1; up < height; up++) {
                ground(context, crop, field(crop));
                place(context, crop, ripe);
                BlockPos at = context.absolutePos(seg(crop, up));
                ServerLevel world = context.getLevel();
                world.setBlockAndUpdate(at, world.getBlockState(at).setValue(BlockStateProperties.AGE_7, 0));
                expect(context, crop, ripe, "set back to age 0 " + up + " block(s) above its root");
            }
        }
        context.succeed();
    }

    /**
     * An instant fertiliser clicked on a block above the root: Mystical Agriculture's writes
     * {@code getStateForAge(max)} on the block clicked, and another mod may set the age alone there. Either way the
     * plant ripens from its root, as one step of its own: whole, with its trims and its light record.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aRaisedAgeWrittenAboveTheRootGrowsThePlantFromItsRoot(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        for (Block crop : TALL) {
            for (int age : tallAges(crop)) {
                BlockState start = root(crop, age, worked(crop), true, false, false);
                int height = wholePlant(crop, start).size();
                for (int up = 1; up < height; up++) {
                    for (boolean raw : new boolean[]{true, false}) {
                        ground(context, crop, field(crop));
                        place(context, crop, start);
                        if (raw) {
                            raw(context, crop, seg(crop, up), IndicaCropBlock.MAX_AGE);
                        } else {
                            BlockPos at = context.absolutePos(seg(crop, up));
                            world.setBlockAndUpdate(at, world.getBlockState(at)
                                    .setValue(BlockStateProperties.AGE_7, IndicaCropBlock.MAX_AGE));
                        }
                        expect(context, crop, root(crop, IndicaCropBlock.MAX_AGE, worked(crop), true, false, false),
                                (raw ? "ripened raw " : "set to ripe ") + up + " block(s) above the root of a trimmed,"
                                        + " stressed age " + age);
                    }
                }
            }
        }
        context.succeed();
    }

    /**
     * Bone meal clicked on any block of a growing plant, as a player clicks it: one item spent per click, and the
     * plant grows one stage from its root, whole, or not at all when the crop's own roll fails (one in three).
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void boneMealOnAnyBlockGrowsThePlantFromItsRoot(GameTestHelper context) {
        ServerPlayer player = Players.survival(context);
        int seen = 0;
        // Beldía takes bone meal only with water in reach, which a bed of ours always counts as.
        BlockState wateredPot = ModBlocks.GROW_POT.defaultBlockState().setValue(GrowPotBlock.WATERED, true);
        for (Block crop : TALL) {
            boolean takes = true;
            for (int age : tallAges(crop)) {
                BlockState start = root(crop, age, GrowLight.NATURAL, false, false, false);
                int height = wholePlant(crop, start).size();
                for (int up = 1; up < height && takes; up++) {
                    ground(context, crop, crop instanceof BeldiaCropBlock ? wateredPot : field(crop));
                    place(context, crop, start);
                    expect(context, crop, start, "set down at age " + age + " for bone meal");
                    // The crops that take no bone meal at any age (the Nether's two, Echo OG) have nothing to grow by it.
                    takes = ((BonemealableBlock) crop).isValidBonemealTarget(context.getLevel(),
                            context.absolutePos(seg(crop, 0)), context.getBlockState(seg(crop, 0)));
                    if (!takes) {
                        break;
                    }
                    ItemStack meal = new ItemStack(Items.BONE_MEAL, 16);
                    int clicks = 0;
                    String where = name(crop) + " at age " + age + " clicked " + up + " block(s) above its root";
                    while (context.getBlockState(seg(crop, 0)).is(crop)
                            && context.getBlockState(seg(crop, 0)).getValue(BlockStateProperties.AGE_7) == age && clicks < 12) {
                        Players.clickLikeAClient(context, player, seg(crop, up), meal);
                        clicks++;
                        context.assertTrue(context.getBlockState(seg(crop, 0)).is(crop), where + ": the plant is gone after "
                                + clicks + " click(s), its root is " + context.getBlockState(seg(crop, 0)));
                        context.assertTrue(meal.getCount() == 16 - clicks, where + ": " + (16 - meal.getCount())
                                + " bone meal spent in " + clicks + " click(s)");
                        expect(context, crop, context.getBlockState(seg(crop, 0)), "with bone meal, " + where);
                    }
                    int grown = context.getBlockState(seg(crop, 0)).getValue(BlockStateProperties.AGE_7);
                    context.assertTrue(grown == age + 1, where + ": the plant is at age " + grown + " after "
                            + clicks + " click(s), not one stage up");
                }
            }
            seen += takes ? 1 : 0;
        }
        Sweep.atLeast(context, "tall crops that take bone meal", seen, 9);
        context.succeed();
    }

    /**
     * Ruderalis is a plain one-block crop, so a raw write of an age is its own growth step. A replanting one, age 0
     * on a ripe plant, is a new plant: its record starts afresh, as one planted by hand.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aRawReplantStartsANewRuderalis(GameTestHelper context) {
        Block crop = ModBlocks.RUDERALIS_CROP;
        ground(context, crop, field(crop));
        context.setBlock(seg(crop, 0), ((CropBlock) crop).getStateForAge(RuderalisCropBlock.MAX_AGE));
        PlantRecordBlockEntity record = (PlantRecordBlockEntity) context.getLevel().getBlockEntity(
                context.absolutePos(seg(crop, 0)));
        record.setWorkingTray(true);
        record.setSawNight(true);
        raw(context, crop, seg(crop, 0), 0);
        expect(context, crop, ((CropBlock) crop).getStateForAge(0), "replanted raw from a ripe plant");
        PlantRecordBlockEntity after = (PlantRecordBlockEntity) context.getLevel().getBlockEntity(
                context.absolutePos(seg(crop, 0)));
        context.assertTrue(after != null && !after.workingTray() && !after.sawNight(),
                "Ruderalis, replanted raw, kept the old plant's record");
        context.succeed();
    }

    /** The ages a crop is two tall and, for the sativa, three tall at: every shape a block above the root has. */
    private static int[] tallAges(Block crop) {
        if (crop instanceof EnderHazeCropBlock) {
            int[] ages = new int[EnderHazeCropBlock.HEIGHT - 1];
            for (int height = 2; height <= EnderHazeCropBlock.HEIGHT; height++) {
                int age = 0;
                while (EnderHazeCropBlock.heightFor(age) < height) {
                    age++;
                }
                ages[height - 2] = age;
            }
            return ages;
        }
        return crop instanceof SativaCropBlock
                ? new int[]{SativaCropBlock.TWO_TALL_AGE, SativaCropBlock.THREE_TALL_AGE}
                : new int[]{IndicaCropBlock.DOUBLE_BLOCK_AGE};
    }

    /**
     * Our own step writes a state that can look exactly like a raw write (an untrimmed plant with a natural
     * record), and must still count once: a potted plant that ripens under bone meal eats one charge, not two.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void ourOwnStepIsNotTakenForARawOne(GameTestHelper context) {
        BlockState fedPot = ModBlocks.GROW_POT.defaultBlockState()
                .setValue(GrowPotBlock.FERTILITY, 3).setValue(GrowPotBlock.WATERED, true);
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(CROP);
        for (Block crop : CROPS) {
            String name = name(crop);
            ground(context, fedPot);
            place(context, crop, root(crop, IndicaCropBlock.MAX_AGE - 1, GrowLight.NATURAL, false, false, false));
            ((CropBlock) crop).performBonemeal(world, MISS, pos, world.getBlockState(pos));
            BlockState ripe = root(crop, IndicaCropBlock.MAX_AGE, GrowLight.NATURAL, false, false, false);
            context.assertTrue(ripe == ((CropBlock) crop).getStateForAge(IndicaCropBlock.MAX_AGE),
                    "this probe needs our own step to write the very state a raw write would, and it does not");
            expect(context, crop, ripe, "ripened by bone meal");
            int fertility = context.getBlockState(SOIL).getValue(GrowPotBlock.FERTILITY);
            context.assertTrue(fertility == 2, name + " ripened by bone meal in a pot fed 3 left it at " + fertility
                    + ": its own step was counted again as a raw one");
        }
        context.succeed();
    }

    /**
     * The same, with the bone meal in a player's hand: a loader may hold a block's {@code onPlace} back until the item
     * has been used (NeoForge does, for its place events), and a step it tells the plant of only then is still one step.
     * Six plants of each body, since one that ripens stressed looks like no raw write and would prove nothing.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void ourOwnStepByHandIsNotTakenForARawOne(GameTestHelper context) {
        ServerPlayer player = Players.survival(context);
        for (Block crop : List.of(ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP, ModBlocks.ENDER_HAZE_CROP)) {
            boolean tray = crop instanceof EnderHazeCropBlock;
            IntegerProperty charges = tray ? HydroTrayBlock.LEVEL : GrowPotBlock.FERTILITY;
            BlockState bed = tray
                    ? ModBlocks.HYDRO_TRAY.defaultBlockState().setValue(charges, 3).setValue(HydroTrayBlock.FED, true)
                    : ModBlocks.GROW_POT.defaultBlockState().setValue(charges, 3).setValue(GrowPotBlock.WATERED, true);
            int natural = 0;
            for (int plant = 0; plant < 6; plant++) {
                ground(context, crop, bed);
                place(context, crop, root(crop, IndicaCropBlock.MAX_AGE - 1, GrowLight.NATURAL, false, false, false));
                ItemStack meal = new ItemStack(Items.BONE_MEAL, 64);
                while (context.getBlockState(CROP).getValue(BlockStateProperties.AGE_7) < IndicaCropBlock.MAX_AGE
                        && meal.getCount() > 1) {
                    Players.clickLikeAClient(context, player, CROP, meal);
                }
                BlockState ripe = context.getBlockState(CROP);
                context.assertTrue(ripe.getValue(BlockStateProperties.AGE_7) == IndicaCropBlock.MAX_AGE,
                        name(crop) + " did not ripen on 63 bone meal: " + ripe);
                expect(context, crop, ripe, "ripened by a player's bone meal");
                int left = context.getBlockState(SOIL).getValue(charges);
                context.assertTrue(left == 2, name(crop) + " ripened by a player's bone meal in a bed of 3 charges left it at "
                        + left + ": its own step was counted again as a raw one");
                natural += ripe.getValue(GrowLight.PROPERTY) == GrowLight.NATURAL ? 1 : 0;
            }
            context.assertTrue(natural > 0, name(crop) + ": all six plants ripened stressed, so nothing here was put to the test");
        }
        context.succeed();
    }

    // ----- helpers -----

    private static String name(Block crop) {
        return BuiltInRegistries.BLOCK.getKey(crop).getPath();
    }

    /**
     * The ground {@code crop} grows in, outside a bed of ours (a ceiling for a hanging one): end stone for Ender Haze,
     * sand for Beldía and Maui Wowie, warped nylium and nether wart block for the Nether's, sculk for Echo OG, podzol
     * for Ruderalis, wet farmland for the rest.
     */
    private static BlockState field(Block crop) {
        if (crop instanceof EnderHazeCropBlock) {
            return Blocks.END_STONE.defaultBlockState();
        }
        if (crop instanceof BeldiaCropBlock || crop instanceof MauiWowieCropBlock) {
            return Blocks.SAND.defaultBlockState();
        }
        if (crop instanceof WarpedKushCropBlock) {
            return Blocks.WARPED_NYLIUM.defaultBlockState();
        }
        if (crop instanceof CrimsonWeedCropBlock) {
            return Blocks.NETHER_WART_BLOCK.defaultBlockState();
        }
        if (crop instanceof EchoOgCropBlock) {
            return Blocks.SCULK.defaultBlockState();
        }
        if (crop instanceof RuderalisCropBlock) {
            return Blocks.PODZOL.defaultBlockState();
        }
        return wetFarmland();
    }

    /**
     * The light record a worked plant of {@code crop} keeps through a step with nothing overhead: stressed, which no
     * step takes back, or natural for Industrial Hemp, which is never stressed.
     */
    private static GrowLight worked(Block crop) {
        return crop instanceof IndustrialHempCropBlock ? GrowLight.NATURAL : GrowLight.STRESSED;
    }

    /** Whether {@code crop} hangs from its root down (Crimson Weed), rather than standing on it. */
    private static boolean hangs(Block crop) {
        return crop instanceof CrimsonWeedCropBlock;
    }

    /** The {@code i}th block of {@code crop}'s plant from its root: up for a standing plant, down for a hanging one. */
    private static BlockPos seg(Block crop, int i) {
        return hangs(crop) ? HANGING_ROOT.below(i) : CROP.above(i);
    }

    /** The block {@code crop}'s root holds on to: the soil under it, or the ceiling over a hanging one. */
    private static BlockPos anchor(Block crop) {
        return hangs(crop) ? HANGING_ROOT.above() : SOIL;
    }

    /** What stands where {@code crop}'s plant is not: open water round Maui Wowie, air round the rest. */
    private static BlockState emptyFor(Block crop) {
        return crop instanceof MauiWowieCropBlock ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    private static BlockState wetFarmland() {
        return Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
    }

    /**
     * Empties the column top-down, so no plant left from the last case pops or is written over, then lays the
     * ground. Glowstone beside the root keeps it lit whatever the hour, since a root updated by a neighbour
     * breaks in the dark; beside it, not over it, it is no light the plant's record counts.
     */
    private static void ground(GameTestHelper context, BlockState soil) {
        ground(context, ModBlocks.INDICA_CROP, soil);
    }

    /**
     * {@link #ground} for {@code crop}: its column emptied from the far end, its soil or ceiling laid. Maui Wowie's
     * column is open water inside a glass well, for it grows only into water; Echo OG gets no glowstone, since it
     * needs no light to stand and light is what stresses it.
     */
    private static void ground(GameTestHelper context, Block crop, BlockState soil) {
        for (int i = COLUMN - 1; i >= 0; i--) {
            context.setBlock(seg(crop, i), Blocks.AIR);
        }
        for (BlockPos side : List.of(CROP.east(), CROP.west(), CROP.north(), CROP.south())) {
            for (int up = 0; up < COLUMN; up++) {
                context.setBlock(side.above(up), Blocks.AIR);
            }
        }
        context.setBlock(anchor(crop), soil);
        // Under the soil, stone: sand (Beldía's, Maui Wowie's) left over air falls two ticks later, and the plant with it.
        if (!hangs(crop)) {
            context.setBlock(anchor(crop).below(), Blocks.STONE);
        }
        if (crop instanceof MauiWowieCropBlock) {
            for (int up = 0; up < COLUMN; up++) {
                for (BlockPos side : List.of(CROP.east(), CROP.west(), CROP.north(), CROP.south())) {
                    context.setBlock(side.above(up), Blocks.GLASS);
                }
                context.setBlock(seg(crop, up), Blocks.WATER);
            }
        } else if (!(crop instanceof EchoOgCropBlock)) {
            context.setBlock(seg(crop, 0).east(), Blocks.GLOWSTONE);
        }
    }

    private static BlockState root(Block crop, int age, GrowLight light, boolean early, boolean late, boolean rubbed) {
        return Defoliation.unworked(crop.defaultBlockState()).setValue(BlockStateProperties.AGE_7, age)
                .trySetValue(GrowLight.PROPERTY, light).setValue(Defoliation.TRIMMED_EARLY, early)
                .setValue(Defoliation.TRIMMED_LATE, late).setValue(Defoliation.RUBBED, rubbed);
    }

    /**
     * Every block of a settled plant whose root is {@code root}, bottom up: the segments its age calls for, each
     * at the root's age and with a copy of its light record, as the crop's own growth writes them.
     */
    private static List<BlockState> wholePlant(Block crop, BlockState root) {
        int age = root.getValue(BlockStateProperties.AGE_7);
        BlockState segment = crop.defaultBlockState().setValue(BlockStateProperties.AGE_7, age);
        if (root.hasProperty(GrowLight.PROPERTY)) {
            segment = segment.setValue(GrowLight.PROPERTY, root.getValue(GrowLight.PROPERTY));
        }
        List<BlockState> blocks = new ArrayList<>(List.of(root));
        if (crop instanceof EnderHazeCropBlock) {
            for (int up = 1; up < EnderHazeCropBlock.heightFor(age); up++) {
                blocks.add(segment.setValue(EnderHazeCropBlock.SEGMENT, up));
            }
        } else if (crop instanceof SativaCropBlock) {
            if (age >= SativaCropBlock.THREE_TALL_AGE) {
                blocks.add(segment.setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.MIDDLE));
            }
            if (age >= SativaCropBlock.TWO_TALL_AGE) {
                blocks.add(segment.setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.UPPER));
            }
        } else if (age >= IndicaCropBlock.DOUBLE_BLOCK_AGE) {
            blocks.add(segment.setValue(IndicaCropBlock.HALF, root.getValue(IndicaCropBlock.HALF) == DoubleBlockHalf.UPPER
                    ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        }
        return blocks;
    }

    private static void place(GameTestHelper context, Block crop, BlockState root) {
        List<BlockState> blocks = wholePlant(crop, root);
        for (int up = 0; up < blocks.size(); up++) {
            context.setBlock(seg(crop, up), blocks.get(up));
        }
    }

    /** Exactly what a harvester, a fertiliser or a soil in another mod does: the crop's state for an age, written with updates. */
    private static void raw(GameTestHelper context, Block crop, BlockPos at, int age) {
        context.getLevel().setBlockAndUpdate(context.absolutePos(at), ((CropBlock) crop).getStateForAge(age));
    }

    private static void expect(GameTestHelper context, Block crop, BlockState root, String what) {
        List<BlockState> blocks = wholePlant(crop, root);
        for (int up = 0; up < COLUMN; up++) {
            BlockState want = up < blocks.size() ? blocks.get(up) : emptyFor(crop);
            BlockState got = withMildewOf(context.getBlockState(seg(crop, up)), want);
            context.assertTrue(got == want, name(crop) + " " + what + ": block " + up + " from the root is " + got
                    + ", expected " + want);
        }
    }

    /**
     * {@code got} with {@code want}'s mildew value. A growth step of the plant's own may catch powdery mildew under
     * the test's barrier roof, as any roofed plant may; that roll is the mildew tests' to hold, not these.
     */
    private static BlockState withMildewOf(BlockState got, BlockState want) {
        return got.hasProperty(Mildew.PROPERTY) && want.hasProperty(Mildew.PROPERTY)
                ? got.setValue(Mildew.PROPERTY, want.getValue(Mildew.PROPERTY))
                : got;
    }
}
