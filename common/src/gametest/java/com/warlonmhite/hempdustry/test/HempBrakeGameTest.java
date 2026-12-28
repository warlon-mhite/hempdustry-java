package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.HempBrakeBlock;
import com.warlonmhite.hempdustry.block.custom.HempBrakeBlock.Stage;
import com.warlonmhite.hempdustry.block.entity.custom.HempBrakeBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * The Hemp Brake by hand and by redstone. What it can get wrong without a word is a count: a batch over
 * its eight, a stroke on a single stalk because a clock ran beside the hopper, fibre lost or paid twice.
 */
public final class HempBrakeGameTest {

    private static final BlockPos BRAKE = new BlockPos(3, 2, 3);
    private static final int BATCH = HempBrakeBlockEntity.BATCH;
    private static final int STROKES = HempBrakeBlockEntity.STROKES;
    private static final int STROKE_TIME = HempBrakeBlockEntity.STROKE_TIME;

    private static HempBrakeBlockEntity place(GameTestHelper context) {
        context.setBlock(BRAKE, ModBlocks.HEMP_BRAKE);
        return (HempBrakeBlockEntity) context.getBlockEntity(BRAKE);
    }

    private static void stageIs(GameTestHelper context, Stage stage) {
        context.assertValueEqual(context.getBlockState(BRAKE).getValue(HempBrakeBlock.STAGE), stage, "what the brake shows");
    }

    private static int dropped(GameTestHelper context, Item item) {
        return context.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** One batch from a stack of retted stalks, with the clicks a held key makes: every four ticks. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void aHeldKeyBreaksABatch(GameTestHelper context) {
        HempBrakeBlockEntity brake = place(context);
        ServerPlayer player = Players.survival(context);
        ItemStack stalks = new ItemStack(ModItems.RETTED_HEMP_STEM, 20);

        Players.click(context, player, BRAKE, stalks);
        context.assertValueEqual(brake.batch().getCount(), BATCH, "the stalks one click lays on");
        stageIs(context, Stage.RETTED);
        GameTestSequence held = context.startSequence();
        // Two clicks a stroke; the second of each finds the jaw still down.
        for (int click = 1; click <= STROKES * 2 - 1; click++) {
            int struck = (click + 1) / 2;
            held.thenExecuteAfter(STROKE_TIME / 2, () -> {
                Players.click(context, player, BRAKE, stalks);
                context.assertValueEqual(brake.finished() ? STROKES : brake.strokes(), struck, "the strokes so far");
            });
        }
        held.thenExecute(() -> {
            stageIs(context, Stage.DONE);
            context.assertValueEqual(player.getInventory().countItem(ModItems.HEMP_FIBER), 0, "fibre taken before the jaw lifted");
        }).thenExecuteAfter(STROKE_TIME, () -> {
            Players.click(context, player, BRAKE, stalks);
            context.assertValueEqual(player.getInventory().countItem(ModItems.HEMP_FIBER), 80, "the fibre of eight retted stalks");
            context.assertValueEqual(player.getInventory().countItem(ModItems.HEMP_HURDS), 8, "the hurds of eight stalks");
            context.assertValueEqual(stalks.getCount(), 20 - BATCH, "the stalks left in hand");
            stageIs(context, Stage.EMPTY);
        }).thenSucceed();
    }

    /** By hand any number breaks, each stalk for itself, and the two kinds never lie on the blades together. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void aFewStalksBreakByHandAndKindsDoNotMix(GameTestHelper context) {
        HempBrakeBlockEntity brake = place(context);
        ServerPlayer player = Players.survival(context);
        ItemStack fresh = new ItemStack(ModItems.HEMP_STEM, 3);
        ItemStack retted = new ItemStack(ModItems.RETTED_HEMP_STEM, 5);
        Players.click(context, player, BRAKE, fresh);
        stageIs(context, Stage.RAW);

        GameTestSequence hand = context.startSequence();
        for (int stroke = 0; stroke < STROKES; stroke++) {
            hand.thenExecuteAfter(STROKE_TIME, () -> Players.click(context, player, BRAKE, retted));
        }
        hand.thenExecuteAfter(STROKE_TIME, () -> {
            context.assertValueEqual(retted.getCount(), 5, "retted stalks laid on beside fresh ones");
            Players.click(context, player, BRAKE, ItemStack.EMPTY);
            context.assertValueEqual(player.getInventory().countItem(ModItems.HEMP_FIBER), 18, "the fibre of three fresh stalks");
            context.assertValueEqual(player.getInventory().countItem(ModItems.HEMP_HURDS), 3, "the hurds of three stalks");
        }).thenSucceed();
    }

    /** Crouching with an empty hand takes the stalks back, but not once the jaw has fallen on them. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void crouchingTakesTheStalksBack(GameTestHelper context) {
        HempBrakeBlockEntity brake = place(context);
        ServerPlayer player = Players.survival(context);
        player.setShiftKeyDown(true);
        brake.load(new ItemStack(ModItems.HEMP_STEM, 5));
        Players.click(context, player, BRAKE, ItemStack.EMPTY);
        context.assertValueEqual(player.getInventory().countItem(ModItems.HEMP_STEM), 5, "the stalks given back");
        stageIs(context, Stage.EMPTY);

        brake.load(new ItemStack(ModItems.HEMP_STEM, 5));
        brake.strike(context.getLevel());
        player.getInventory().clearContent();
        Players.click(context, player, BRAKE, ItemStack.EMPTY);
        context.assertValueEqual(player.getInventory().countItem(ModItems.HEMP_STEM), 0, "stalks given back after a stroke");
        context.assertValueEqual(brake.batch().getCount(), 5, "the stalks still on the blades");
        context.succeed();
    }

    /**
     * A hopper lays on eight and no more, a pulse on fewer than eight strikes nothing, four pulses break the
     * batch, and a hopper below carries off all of it before the one above lays on the next.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 1200)
    public static void aHopperAndPulsesWorkIt(GameTestHelper context) {
        HempBrakeBlockEntity brake = place(context);
        BlockPos lever = BRAKE.north();
        brake.load(new ItemStack(ModItems.HEMP_STEM, BATCH - 1));
        context.setBlock(lever, Blocks.REDSTONE_BLOCK);
        context.assertValueEqual(brake.strokes(), 0, "strokes on seven stalks");
        context.setBlock(lever, Blocks.AIR);
        context.setBlock(BRAKE.above(), Blocks.HOPPER);
        HopperBlockEntity feed = (HopperBlockEntity) context.getBlockEntity(BRAKE.above());
        feed.setItem(0, new ItemStack(ModItems.HEMP_STEM, 12));

        GameTestSequence pulses = context.startSequence().thenExecuteAfter(40, () -> {
            context.assertValueEqual(brake.batch().getCount(), BATCH, "the stalks a hopper lays on");
            context.assertValueEqual(feed.countItem(ModItems.HEMP_STEM), 11, "the stalks left in the hopper");
        });
        for (int stroke = 1; stroke <= STROKES; stroke++) {
            int expected = stroke;
            pulses.thenExecuteAfter(STROKE_TIME, () -> {
                context.setBlock(lever, Blocks.REDSTONE_BLOCK);
                context.assertValueEqual(brake.finished() ? STROKES : brake.strokes(), expected, "the strokes after a pulse");
                context.setBlock(lever, Blocks.AIR);
            });
        }
        pulses.thenExecuteAfter(20, () -> {
            context.assertValueEqual(feed.countItem(ModItems.HEMP_STEM), 11, "stalks laid on over a finished batch");
            context.setBlock(BRAKE.below(), Blocks.HOPPER.defaultBlockState());
        }).thenWaitUntil(() -> {
            HopperBlockEntity out = (HopperBlockEntity) context.getBlockEntity(BRAKE.below());
            context.assertValueEqual(out.countItem(ModItems.HEMP_FIBER), 48, "the fibre of eight fresh stalks below");
            context.assertValueEqual(out.countItem(ModItems.HEMP_HURDS), 8, "the hurds below");
            context.assertValueEqual(out.countItem(ModItems.HEMP_STEM), 0, "stalks drawn off unbroken");
            context.assertValueEqual(brake.batch().getCount(), BATCH, "the next batch");
        }).thenSucceed();
    }

    /** A batch a pipe lays on shows on the blades at once, and the stalks past eight stay in the pipe. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void aPipeLaysStalksOn(GameTestHelper context) {
        HempBrakeBlockEntity brake = place(context);
        BlockPos at = context.absolutePos(BRAKE);
        int[] left = TestPlatform.INSTANCE.insertStacked(context.getLevel(), at, Direction.UP, new ItemStack(ModItems.HEMP_STEM, 12));
        context.assertValueEqual(left[0], 12 - BATCH, "the stalks a pipe was told would stay");
        context.assertValueEqual(left[1], 12 - BATCH, "the stalks left in the pipe");
        context.assertValueEqual(brake.batch().getCount(), BATCH, "the stalks a pipe lays on");
        stageIs(context, Stage.RAW);
        context.succeed();
    }

    /** Broken before the last stroke it gives the stalks back, after it the fibre and the hurds, each once. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void aBrokenBrakeLosesNothing(GameTestHelper context) {
        HempBrakeBlockEntity brake = place(context);
        brake.load(new ItemStack(ModItems.HEMP_STEM, BATCH));
        brake.strike(context.getLevel());
        context.assertValueEqual(brake.signal(), 9, "the comparator after one stroke");
        context.getLevel().destroyBlock(context.absolutePos(BRAKE), true);
        context.assertValueEqual(dropped(context, ModItems.HEMP_STEM), BATCH, "the stalks dropped");
        context.assertValueEqual(dropped(context, ModBlocks.HEMP_BRAKE.asItem()), 1, "the brake dropped");
        context.assertValueEqual(dropped(context, ModItems.HEMP_FIBER), 0, "fibre from an unfinished batch");
        context.assertBlockPresent(Blocks.AIR, BRAKE);

        context.getEntities(EntityType.ITEM).forEach(ItemEntity::discard);
        HempBrakeBlockEntity second = place(context);
        context.assertValueEqual(second.signal(), 0, "the comparator of an empty brake");
        second.load(new ItemStack(ModItems.HEMP_STEM, BATCH));
        context.assertValueEqual(second.signal(), BATCH, "the comparator of a full batch");
        GameTestSequence strokes = context.startSequence();
        for (int stroke = 0; stroke < STROKES; stroke++) {
            strokes.thenExecuteAfter(STROKE_TIME, () -> second.strike(context.getLevel()));
        }
        strokes.thenExecute(() -> {
            context.assertValueEqual(second.signal(), 15, "the comparator of a finished batch");
            context.getLevel().destroyBlock(context.absolutePos(BRAKE), true);
            context.assertValueEqual(dropped(context, ModItems.HEMP_FIBER), 48, "the fibre dropped");
            context.assertValueEqual(dropped(context, ModItems.HEMP_HURDS), BATCH, "the hurds dropped");
            context.assertValueEqual(dropped(context, ModItems.HEMP_STEM), 0, "stalks from a finished batch");
        }).thenSucceed();
    }

    private HempBrakeGameTest() {
    }
}
