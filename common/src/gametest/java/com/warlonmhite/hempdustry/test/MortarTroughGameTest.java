package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.MortarTroughBlock;
import com.warlonmhite.hempdustry.block.custom.MortarTroughBlock.Stage;
import com.warlonmhite.hempdustry.block.entity.custom.HandWorkedBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.MortarTroughBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * The Mortar Trough: what a batch costs and what it comes to, with lime and without, and how water, lime and hemp
 * get in. A wrong count here is hempcrete out of nothing, or a player's lime gone for no more of it.
 */
public final class MortarTroughGameTest {

    private static final BlockPos TROUGH = new BlockPos(3, 2, 3);
    private static final int BATCH = HandWorkedBlockEntity.BATCH;
    private static final int STROKES = HandWorkedBlockEntity.STROKES;
    private static final int STROKE_TIME = HandWorkedBlockEntity.STROKE_TIME;
    private static final int STORE = MortarTroughBlockEntity.STORE;

    private static MortarTroughBlockEntity place(GameTestHelper context, BlockPos pos) {
        context.setBlock(pos, ModBlocks.MORTAR_TROUGH);
        return (MortarTroughBlockEntity) context.getBlockEntity(pos);
    }

    private static int lime(MortarTroughBlockEntity trough) {
        return trough.countItem(ModItems.QUICKLIME);
    }

    /** One bucket, four lime and thirty-two stems chain on a held key into thirty-two hempcrete, and all of it is used up. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 300)
    public static void aBucketAndFourLimeMixFourBatches(GameTestHelper context) {
        MortarTroughBlockEntity trough = place(context, TROUGH);
        ServerPlayer player = Players.survival(context);
        Players.click(context, player, TROUGH, new ItemStack(Items.WATER_BUCKET));
        context.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket came back as " + player.getMainHandItem());
        context.assertValueEqual(trough.water(), STORE, "the batches one bucket does");
        ItemStack lime = new ItemStack(ModItems.QUICKLIME, 6);
        Players.click(context, player, TROUGH, lime);
        context.assertValueEqual(lime.getCount(), 2, "the lime left in hand");
        context.assertTrue(context.getBlockState(TROUGH).getValue(MortarTroughBlock.LIMED), "the water stayed clear with lime in it");
        player.getInventory().clearContent();

        ItemStack stems = new ItemStack(ModItems.HEMP_STEM, 32);
        GameTestSequence held = context.startSequence();
        for (int click = 0; click < 4 * (STROKES + 1) * 2; click++) {
            held.thenExecuteAfter(STROKE_TIME / 2, () -> Players.click(context, player, TROUGH, stems));
        }
        held.thenExecute(() -> {
            context.assertValueEqual(player.getInventory().countItem(ModItems.HEMPCRETE), 32, "the hempcrete of 32 stems with lime");
            context.assertValueEqual(trough.water(), 0, "the water left");
            context.assertValueEqual(lime(trough), 0, "the lime left");
        }).thenSucceed();
    }

    private static void batch(GameTestHelper context, GameTestSequence steps, BlockPos at, Item hemp, boolean lime, int comesTo) {
        MortarTroughBlockEntity trough = place(context, at);
        trough.fill(1);
        if (lime) {
            trough.load(new ItemStack(ModItems.QUICKLIME));
        }
        trough.load(new ItemStack(hemp, BATCH));
        for (int stroke = 0; stroke < STROKES; stroke++) {
            boolean first = stroke == 0;
            steps.thenExecuteAfter(STROKE_TIME, () -> {
                trough.strike(context.getLevel());
                if (first && !lime) {
                    // Too late for this batch: it waits for the next.
                    trough.load(new ItemStack(ModItems.QUICKLIME));
                }
            });
        }
        steps.thenExecute(() -> {
            context.assertValueEqual(trough.countItem(ModItems.HEMPCRETE), comesTo, "the hempcrete of eight " + hemp + (lime ? " with" : " without") + " lime");
            context.assertValueEqual(lime(trough), lime ? 0 : 1, "the lime left after it");
            context.assertValueEqual(context.getBlockState(at).getValue(MortarTroughBlock.STAGE), Stage.DONE, "what the trough shows");
        });
    }

    /** Stems 6 and 8, hurds 3 and 4: each batch at the lime it had when it was first struck. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 300)
    public static void limeMakesABatchGoFurther(GameTestHelper context) {
        GameTestSequence steps = context.startSequence();
        batch(context, steps, new BlockPos(1, 2, 1), ModItems.HEMP_STEM, false, 6);
        batch(context, steps, new BlockPos(3, 2, 1), ModItems.HEMP_STEM, true, 8);
        batch(context, steps, new BlockPos(5, 2, 1), ModItems.HEMP_HURDS, false, 3);
        batch(context, steps, new BlockPos(7, 2, 1), ModItems.HEMP_HURDS, true, 4);
        steps.thenSucceed();
    }

    /** No stroke without water or on fewer than eight, no retted stalks, and a refused bucket stays in the hand. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void theTroughRefusesHalfABatchAndADryOne(GameTestHelper context) {
        MortarTroughBlockEntity trough = place(context, TROUGH);
        ServerLevel world = context.getLevel();
        ServerPlayer player = Players.survival(context);
        ItemStack retted = new ItemStack(ModItems.RETTED_HEMP_STEM, 8);
        Players.click(context, player, TROUGH, retted);
        context.assertValueEqual(retted.getCount(), 8, "retted stalks taken");
        trough.load(new ItemStack(ModItems.HEMP_STEM, BATCH));
        context.assertFalse(trough.strike(world), "a dry batch was struck");
        context.assertTrue(trough.refusal() != null, "nothing said about the missing water");
        context.assertValueEqual(trough.takeBatch().getCount(), BATCH, "the stems given back");
        trough.fill(STORE);
        trough.load(new ItemStack(ModItems.HEMP_STEM, BATCH - 1));
        context.assertFalse(trough.strike(world), "seven stems were struck");
        context.assertTrue(trough.refusal() != null, "nothing said about the short batch");
        context.assertValueEqual(trough.water(), STORE, "the water after two refusals");

        // With no batch in it nothing else answers the click, and a click no block accepts pours the bucket.
        trough.takeBatch();
        context.assertTrue(Players.click(context, player, TROUGH, new ItemStack(Items.WATER_BUCKET)).consumesAction(),
                "a full trough did not answer the bucket, so it would pour into the world");
        context.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "a full trough emptied the bucket");
        context.succeed();
    }

    /**
     * A dispenser pours the water, a hopper brings lime and stems (four and eight, no more), pulses mix, and a hopper
     * below takes the hempcrete and leaves the lime.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 1200)
    public static void aDispenserAHopperAndPulsesWorkIt(GameTestHelper context) {
        MortarTroughBlockEntity trough = place(context, TROUGH);
        BlockPos dispenser = TROUGH.east();
        context.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.WEST));
        DispenserBlockEntity water = (DispenserBlockEntity) context.getBlockEntity(dispenser);
        water.setItem(0, new ItemStack(Items.WATER_BUCKET));
        context.setBlock(dispenser.east(), Blocks.REDSTONE_BLOCK);
        context.setBlock(TROUGH.above(), Blocks.HOPPER);
        HopperBlockEntity feed = (HopperBlockEntity) context.getBlockEntity(TROUGH.above());
        feed.setItem(0, new ItemStack(ModItems.QUICKLIME, 6));
        feed.setItem(1, new ItemStack(ModItems.HEMP_STEM, 10));

        GameTestSequence steps = context.startSequence().thenExecuteAfter(120, () -> {
            context.assertValueEqual(trough.water(), STORE, "the water a dispenser poured");
            context.assertTrue(water.getItem(0).is(Items.BUCKET), "the dispenser kept " + water.getItem(0));
            context.assertValueEqual(lime(trough), STORE, "the lime a hopper brought");
            context.assertValueEqual(trough.batch().getCount(), BATCH, "the stems a hopper brought");
        });
        for (int stroke = 0; stroke < STROKES; stroke++) {
            steps.thenExecuteAfter(STROKE_TIME, () -> {
                context.setBlock(TROUGH.north(), Blocks.REDSTONE_BLOCK);
                context.setBlock(TROUGH.north(), Blocks.AIR);
            });
        }
        steps.thenExecute(() -> {
            context.assertTrue(trough.finished(), "four pulses did not finish the batch");
            context.setBlock(TROUGH.below(), Blocks.HOPPER);
        }).thenWaitUntil(() -> context.assertValueEqual(
                ((HopperBlockEntity) context.getBlockEntity(TROUGH.below())).countItem(ModItems.HEMPCRETE), 8, "the hempcrete below")
        ).thenExecuteAfter(20, () -> {
            HopperBlockEntity out = (HopperBlockEntity) context.getBlockEntity(TROUGH.below());
            context.assertValueEqual(out.countItem(ModItems.QUICKLIME) + out.countItem(ModItems.HEMP_STEM), 0, "what else it drew off");
            context.assertTrue(lime(trough) >= STORE - 1, "the lime left is " + lime(trough));
        }).thenSucceed();
    }

    /** A pipe fills it a quarter of a bucket to a batch, from any amount a tick, and never past the top. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void aPipeFillsATrough(GameTestHelper context) {
        MortarTroughBlockEntity trough = place(context, TROUGH);
        ServerLevel world = context.getLevel();
        BlockPos at = context.absolutePos(TROUGH);
        TestPlatform pipe = TestPlatform.INSTANCE;
        context.assertTrue(pipe.offerWater(world, at, Direction.UP, 1.0, 1, true) > 0.99 && trough.water() == 0,
                "a rolled-back bucket left the trough at " + trough.water());
        for (int tick = 1; tick <= 20; tick++) {
            double took = pipe.offerWater(world, at, Direction.NORTH, 0.05, 1, false);
            context.assertTrue(took > 0 && trough.water() == STORE * tick / 20,
                    "after " + tick + " twentieths of a bucket (took " + took + ") the trough is at " + trough.water());
        }
        context.assertTrue(pipe.offerWater(world, at, Direction.UP, 0.05, 1, false) == 0, "a full trough took more water");
        context.assertTrue(pipe.extractWater(world, at, Direction.UP, 3, 1, false) == 0, "a pipe took water back out");
        context.succeed();
    }

    private MortarTroughGameTest() {
    }
}
