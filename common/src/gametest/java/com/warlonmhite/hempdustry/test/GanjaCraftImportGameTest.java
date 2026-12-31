package com.warlonmhite.hempdustry.test;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.ganjacraft.GanjaCraftWorlds;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A GanjaCraft world opened with this mod, row by row of the table that converts it ({@code hempdustry/ganjacraft.json}).
 * The table names this mod's blocks, items and states by hand, and a name that is no longer there turns a
 * player's block into air without a word.
 */
public final class GanjaCraftImportGameTest {

    /**
     * Every block, item, block entity, entity and painting the table names is one the game has; every state it sets is
     * one the block takes; and every load it packs reads back as a load of strains that exist.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void everyRowOfTheTableLandsOnSomethingThatExists(GameTestHelper context) throws IOException {
        JsonObject table;
        try (InputStream in = GanjaCraftWorlds.class.getResourceAsStream("/hempdustry/ganjacraft.json");
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            table = new Gson().fromJson(reader, JsonObject.class);
        }
        int rows = 0;
        for (Map.Entry<String, JsonElement> row : table.getAsJsonObject("blocks").entrySet()) {
            JsonObject rule = row.getValue().getAsJsonObject();
            ResourceLocation to = new ResourceLocation(rule.get("to").getAsString());
            context.assertTrue(Registry.BLOCK.getOptional(to).isPresent(), row.getKey() + " becomes " + to + ", which is no block");
            CompoundTag saved = new CompoundTag();
            saved.putString("Name", row.getKey());
            BlockState becomes = GanjaCraftWorlds.block(saved);
            Line.equal(context, Registry.BLOCK.getKey(becomes.getBlock()), to, "what " + row.getKey() + " becomes");
            if (rule.has("set")) {
                for (Map.Entry<String, JsonElement> set : rule.getAsJsonObject("set").entrySet()) {
                    Property<?> property = becomes.getBlock().getStateDefinition().getProperty(set.getKey());
                    context.assertTrue(property != null, to + " has no " + set.getKey() + ", which " + row.getKey() + " sets");
                    Line.equal(context, valueOf(becomes, property), set.getValue().getAsString(),
                            "the " + set.getKey() + " " + row.getKey() + " sets");
                }
            }
            rows++;
        }
        for (Map.Entry<String, JsonElement> row : table.getAsJsonObject("items").entrySet()) {
            ResourceLocation to = new ResourceLocation(row.getValue().getAsJsonObject().get("to").getAsString());
            context.assertTrue(Registry.ITEM.getOptional(to).isPresent(), row.getKey() + " becomes " + to + ", which is no item");
            ItemStack stack = ItemStack.of(GanjaCraftWorlds.item(saved(row.getKey(), 1)));
            if (ModComponents.SMOKE_CONTENTS.has(stack)) {
                SmokeContents load = ModComponents.SMOKE_CONTENTS.get(stack);
                context.assertTrue(load != null && load.primaryStrain() != null,
                        row.getKey() + " is packed with a load nothing reads: " + stack.getTag());
            }
            rows++;
        }
        for (String id : keys(table, "block_entities")) {
            Optional<String> becomes = GanjaCraftWorlds.blockEntity(id);
            context.assertTrue(!becomes.isPresent() || Registry.BLOCK_ENTITY_TYPE.getOptional(new ResourceLocation(becomes.get())).isPresent(),
                    "the block entity " + id + " becomes " + becomes + ", which is none");
            rows++;
        }
        for (String id : keys(table, "entities")) {
            Optional<String> becomes = GanjaCraftWorlds.entity(id);
            context.assertTrue(!becomes.isPresent() || Registry.ENTITY_TYPE.getOptional(new ResourceLocation(becomes.get())).isPresent(),
                    "the entity " + id + " becomes " + becomes + ", which is none");
            rows++;
        }
        for (String id : keys(table, "paintings")) {
            String becomes = GanjaCraftWorlds.painting(id);
            context.assertTrue(Registry.MOTIVE.getOptional(new ResourceLocation(becomes)).isPresent(),
                    "the painting " + id + " becomes " + becomes + ", which is none");
            rows++;
        }
        context.assertTrue(rows > 100, "only " + rows + " rows were read off the table");
        context.succeed();
    }

    /**
     * A stack keeps its count and its place, inside a shulker box carried as an item too, and what the table does
     * not know is left out of the box without taking the rest with it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void aPackedBoxKeepsEachStackInItsPlace(GameTestHelper context) {
        ListTag inside = new ListTag();
        inside.add(inSlot(saved("ganjacraft:indicabud", 33), 4));
        inside.add(inSlot(saved("ganjacraft:a_thing_nobody_knows", 2), 5));
        inside.add(inSlot(saved("minecraft:stick", 7), 6));
        CompoundTag blockEntity = new CompoundTag();
        blockEntity.put("Items", inside);
        CompoundTag tag = new CompoundTag();
        tag.put("BlockEntityTag", blockEntity);
        CompoundTag box = saved("minecraft:shulker_box", 1);
        box.put("tag", tag);

        ItemStack read = ItemStack.of(box);
        context.assertTrue(read.getItem() == Items.SHULKER_BOX, "the box became " + read);
        ListTag kept = read.getTag().getCompound("BlockEntityTag").getList("Items", 10);
        Line.equal(context, kept.size(), 2, "stacks left in a box of two known and one unknown");
        CompoundTag buds = kept.getCompound(0);
        Line.equal(context, buds.getString("id") + " " + buds.getByte("Count") + " in " + buds.getByte("Slot"),
                "hempdustry:indica_buds 33 in 4", "a packed box's buds");
        CompoundTag sticks = kept.getCompound(1);
        Line.equal(context, sticks.getString("id") + " " + sticks.getByte("Count") + " in " + sticks.getByte("Slot"),
                "minecraft:stick 7 in 6", "a packed box's sticks");
        context.succeed();
    }

    private static Iterable<String> keys(JsonObject table, String section) {
        return table.getAsJsonObject(section).entrySet().stream().map(Map.Entry::getKey).collect(Collectors.toList());
    }

    private static CompoundTag saved(String id, int count) {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", id);
        stack.putByte("Count", (byte) count);
        return stack;
    }

    private static CompoundTag inSlot(CompoundTag stack, int slot) {
        stack.putByte("Slot", (byte) slot);
        return stack;
    }

    private static <T extends Comparable<T>> String valueOf(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
