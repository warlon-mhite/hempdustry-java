package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.HashishBarBlock;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;

import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * The hashish bar: the cut, what breaking a part-cut bar gives back, and whether the blade tag
 * resolves at all.
 *
 * <p>All three failures are quiet ones. <b>A cut that yields the wrong count</b> is a balance bug
 * nobody counts their way to. <b>A loot table that drops nine pieces off a half-cut bar</b> is a
 * duplication bug that presents as good luck. And <b>an unresolvable entry in
 * {@code #hempdustry:hash_cutters} drops the whole tag</b> — swords included — leaving the bar
 * uncuttable with nothing but a server-log line to say why, which is exactly how {@code #c:is_lush}
 * stopped wild indica generating in caves.
 */
public final class HashishBarGameTest {

    private static final BlockPos BAR = new BlockPos(1, 1, 1);

    /**
     * A real right-click, through {@code ServerPlayerGameMode}, and the result it gives.
     *
     * <p><b>Not {@code GameTestHelper#useBlock}.</b> The bug this shape exists to catch — a refusal
     * returning {@code InteractionResult.PASS} instead of {@code PASS_TO_DEFAULT_BLOCK_INTERACTION}, which
     * swallows the click so {@code useWithoutItem} never runs — is invisible to {@code useBlock}, which falls
     * through on <em>any</em> non-accepted result. That is how it shipped in the Dry Sifter and was
     * found by a player rather than by a test.
     */
    private static InteractionResult rightClick(GameTestHelper context, ItemStack held) {
        return Players.click(context, Players.survival(context), BAR, held);
    }

    /** Five cuts give 2 + 2 + 2 + 2 + 1 = nine pieces, and the fifth takes the block with it. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void barCutsIntoNinePieces(GameTestHelper context) {
        context.setBlock(BAR, ModBlocks.HASHISH_BAR.defaultBlockState());

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        int expected = 0;
        for (int cut = 0; cut < 5; cut++) {
            expected += cut < 4 ? 2 : 1;
            InteractionResult result = rightClick(context, sword);
            // Asserted on the returned value, not just on the world: a block that mutates state and
            // then hands back PASS still swallows the click for everything that comes after it.
            context.assertTrue(result.consumesAction(),
                    "cut " + (cut + 1) + " was not accepted by the interaction manager");
            if (cut < 4) {
                Line.equal(context, cut + 1, context.getBlockState(BAR).getValue(HashishBarBlock.CUTS),
                        "the cut count did not advance");
            }
        }
        Line.equal(context, 9, expected, "the yield table no longer sums to nine");
        context.assertTrue(context.getBlockState(BAR).isAir(),
                "the fifth cut left the bar standing instead of removing it");
        context.assertTrue(sword.getDamageValue() == 5,
                "the blade should have taken one damage per cut, took " + sword.getDamageValue());

        context.runAfterDelay(2, () -> {
            context.assertItemEntityCountIs(ModItems.HASHISH, BAR, 3.0, 9);
            context.succeed();
        });
    }

    /**
     * Breaking a bar hands back what is left in it, not what a whole one holds.
     *
     * <p>At {@code cuts = 2} four pieces have already been cut off, so five remain. Nine here would
     * be the loot table ignoring the state — a dupe, and one in the generous direction.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void brokenBarDropsWhatIsLeft(GameTestHelper context) {
        context.setBlock(BAR, ModBlocks.HASHISH_BAR.defaultBlockState()
                .setValue(HashishBarBlock.CUTS, 2));
        ServerPlayer player = Players.survival(context);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        context.getLevel().destroyBlock(context.absolutePos(BAR), true, player);

        context.runAfterDelay(2, () -> {
            context.assertItemEntityCountIs(ModItems.HASHISH, BAR, 3.0, 5);
            context.succeed();
        });
    }

    /**
     * The blade tag resolves, and holds a sword.
     *
     * <p>{@code #hempdustry:hash_cutters} names {@code #c:tools/knife}, which no vanilla item joins
     * and which therefore does not exist on a client with no cooking mod installed. <b>One
     * unresolvable <em>required</em> entry drops the entire tag</b>, taking the swords with it (1.16.5
     * has no {@code #minecraft:swords}, so they are listed one by one) — so this test runs in exactly
     * the configuration that breaks it (no cooking mod on the
     * gametest runtime) and asserts the tag still has a sword in it. The failure mode it guards
     * against is a bar nobody can cut and nothing on screen to say why.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void hashCuttersTagResolves(GameTestHelper context) {
        context.assertTrue(Items.DIAMOND_SWORD.is(ModTags.Items.HASH_CUTTERS),
                "#hempdustry:hash_cutters does not contain a diamond sword — an unresolvable "
                        + "required entry has almost certainly dropped the whole tag");
        // Shears deliberately stay out of it: they mean "trim a plant" in this mod and nothing else.
        context.assertFalse(Items.SHEARS.is(ModTags.Items.HASH_CUTTERS),
                "shears joined the hash cutters — they already mean 'trim a plant'");
        context.succeed();
    }
}
