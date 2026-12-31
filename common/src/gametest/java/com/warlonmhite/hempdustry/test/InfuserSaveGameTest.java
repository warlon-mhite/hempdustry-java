package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import net.minecraft.core.Registry;

/**
 * An Infuser read from a save holds no more hemp in its batch than a tub can: 24, the three types together,
 * as the absorber stops at it. A save naming more (an editor's, a command's) spilled it all as stacks when
 * the tub broke, 100,000 hemp as about 5,800 of them. A negative count of one chemotype is refused by the
 * save's codec, so it never adds to the THC-dominant rest. A batch any build wrote reads as it was, without a
 * word in the log.
 */
public final class InfuserSaveGameTest {

    private static final BlockPos TUB = new BlockPos(3, 1, 3);

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void anInfuserReadFromASaveHoldsNoMoreThanItsBatch(GameTestHelper context) {
        List<String> warned = LogLines.warnings(() -> Line.equal(context, 
                spill(context, "{HaveMilk:1b,BatchUnwashed:100000}"),
                ImmutableMap.of("decarboxylated_hemp thc_dominant", 24),
                "what a tub saved with 100,000 unwashed hemp in its batch spilled"));
        context.assertTrue(warned.stream().anyMatch(line -> line.startsWith("An Infuser was read with more hemp")
                && line.contains("kept 24")), "the warning for the tub read past its batch, in " + warned);

        Line.equal(context, spill(context, "{HaveMilk:1b,BatchUnwashed:5,BatchUnwashedChemotypes:{cbd_dominant:-3}}"),
                ImmutableMap.of("decarboxylated_hemp thc_dominant", 5),
                "what a tub of 5 unwashed hemp, with a CBD count of -3 beside it, spilled");

        Line.equal(context, LogLines.warnings(() -> Line.equal(context, 
                        spill(context, "{HaveMilk:1b,BatchUnwashed:10,BatchWashed:6}"),
                        ImmutableMap.of("decarboxylated_hemp thc_dominant", 10, "washed_decarboxylated_hemp thc_dominant", 6),
                        "what a tub saved by 2.1 with 10 unwashed and 6 washed hemp spilled")),
                ImmutableList.of(), "the warnings for a batch 2.1 could have written");

        // Past the cap, scorched hemp goes first, then washed, then unwashed; within one, the last chemotype first.
        Line.equal(context, spill(context, "{HaveMilk:1b,BatchScorched:20,BatchScorchedChemotypes:{cbd_dominant:4},"
                        + "BatchWashed:10,BatchUnwashed:10}"),
                ImmutableMap.of("scorched_hemp thc_dominant", 4, "washed_decarboxylated_hemp thc_dominant", 10,
                        "decarboxylated_hemp thc_dominant", 10),
                "what a tub saved with 20 scorched (4 of them CBD), 10 washed and 10 unwashed hemp spilled");

        // The most a save can name, which a tub without the cap would spill as 33 million stacks, and a sum would wrap.
        Line.equal(context, spill(context, "{HaveMilk:1b,BatchUnwashed:2147483647,BatchUnwashedChemotypes:{balanced:2147483647}}"),
                ImmutableMap.of("decarboxylated_hemp balanced", 24),
                "what a tub saved with 2,147,483,647 balanced unwashed hemp spilled");
        context.succeed();
    }

    /** Places a tub read from {@code snbt}, breaks it, and counts what it let out by item and chemotype. */
    private static Map<String, Integer> spill(GameTestHelper context, String snbt) {
        InfuserBreakGameTest.place(context, TUB, snbt);
        context.getLevel().destroyBlock(context.absolutePos(TUB), false);
        Map<String, Integer> spilled = new TreeMap<>();
        for (ItemEntity entity : Line.entities(context, EntityType.ITEM)) {
            ItemStack stack = entity.getItem();
            spilled.merge(Registry.ITEM.getKey(stack.getItem()).getPath() + " " + Chemotype.of(stack),
                    stack.getCount(), Integer::sum);
            Line.discard(entity);
        }
        return spilled;
    }
}
