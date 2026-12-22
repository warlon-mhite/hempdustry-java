package com.warlonmhite.hempdustry.test;

import com.google.gson.JsonElement;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;

/**
 * Another mod's entry put into every pool of a vanilla chest stays out of the pools the mod adds.
 *
 * <p>Mods add their crops to every pool of the dungeon and village chests from the loot event's default phase or
 * priority. The mod used to add its pools from there too, before them, so a seed stash took their entries and gave its
 * seeds a tenth of the time. Each loader's test mod does what they do, to the dungeon's table, with a stick that weighs
 * nothing (so no roll anywhere changes), and the test reads where the stick went.
 */
public final class OtherModsPoolsGameTest {
    private static final String MARKER = "minecraft:stick";
    /** The table the stand-in adds to. */
    public static final ResourceLocation MARKED = BuiltInLootTables.SIMPLE_DUNGEON;

    private OtherModsPoolsGameTest() {
    }

    /** What the stand-in adds to every pool of {@link #MARKED}. */
    public static LootPoolEntryContainer.Builder<?> marker() {
        return LootItem.lootTableItem(Items.STICK).setWeight(0);
    }

    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void anotherModsEveryPoolEntryStaysOutOfOurPools(GameTestHelper context) {
        JsonElement json = LootDataType.TABLE.parser()
                .toJsonTree(context.getLevel().getServer().getLootData().getLootTable(MARKED));
        int ours = 0;
        int marked = 0;
        for (JsonElement pool : json.getAsJsonObject().getAsJsonArray("pools")) {
            String text = pool.toString();
            // On Forge a pool of ours is named, on Fabric only its entries tell it.
            boolean isOurs = text.contains("\"hempdustry:");
            boolean hasMarker = text.contains("\"" + MARKER + "\"");
            if (isOurs) {
                ours++;
            }
            if (hasMarker) {
                marked++;
            }
            if (isOurs && hasMarker) {
                context.fail("a pool the mod adds to the dungeon took another mod's every-pool entry: " + text);
            }
        }
        if (ours == 0) {
            context.fail("the dungeon has no pool of the mod's: nothing was tested");
        }
        if (marked == 0) {
            context.fail("the stand-in mod's entry is in no pool of the dungeon: nothing was tested");
        }
        context.succeed();
    }
}
