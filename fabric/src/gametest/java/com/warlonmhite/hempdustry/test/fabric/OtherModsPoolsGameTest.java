package com.warlonmhite.hempdustry.test.fabric;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.test.HempdustryGameTests;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;

/**
 * Another mod's entry put into every pool of a vanilla chest stays out of the pools the mod adds.
 *
 * <p>Mods add their crops to every pool of the dungeon and village chests from Fabric's default loot phase. The mod
 * used to add its pools from that phase too, before them, so a seed stash took their entries and gave its seeds a
 * tenth of the time. The test mod does what they do, to the dungeon's table, with a stick that weighs nothing (so no
 * roll anywhere changes), and the test reads where the stick went.
 */
public final class OtherModsPoolsGameTest {
    private static final String MARKER = "minecraft:stick";

    /** What a mod that adds to every pool does, registered from the test mod's entry point, after the mod's own. */
    static void standInForAnotherMod() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (key.equals(BuiltInLootTables.SIMPLE_DUNGEON)) {
                table.modifyPools(pool -> pool.add(LootItem.lootTableItem(Items.STICK).setWeight(0)));
            }
        });
    }

    @GameTest(template = HempdustryGameTests.EMPTY)
    public void anotherModsEveryPoolEntryStaysOutOfOurPools(GameTestHelper context) {
        LootTable table = context.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
        JsonElement json = LootTable.DIRECT_CODEC.encodeStart(
                context.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), table).getOrThrow();
        int ours = 0;
        int marked = 0;
        for (JsonElement pool : json.getAsJsonObject().getAsJsonArray("pools")) {
            String text = pool.toString();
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
