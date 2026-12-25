package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import com.warlonmhite.hempdustry.block.custom.Heat;
import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Features whose whole behaviour is one entry in a tag file or one call into a registry, and which
 * therefore fail <em>silently</em> — the block simply does the old thing, with nothing in any log.
 *
 * <p>The rule they all share: <b>one unresolvable {@code required} entry drops a whole tag</b> and
 * takes its valid entries with it, and a tag that has quietly gone empty is indistinguishable from a
 * feature nobody built. A composting chance that never registered reads the same way — the composter
 * just refuses the item. Hence the negative assertions here: a test that only proves the tag matches
 * what it should would still pass against a tag that had become "everything".
 */
public final class TagBackedBehaviourGameTest {

    /**
     * Lava heats the Infuser — the fluid and a lava cauldron alike.
     *
     * <p>Asserted through {@link InfuserBlockEntity#isHeatedFrom} rather than by standing a tub over
     * lava and waiting, because that method <em>is</em> the feature: it is the one place the tag is
     * read. Flowing lava is checked too, since {@code Blocks.LAVA} is both, and the LIT clause in
     * {@code isHeatedFrom} must not swallow a block that has no LIT property at all.
     *
     * <p>The two negatives at the end are what stop this passing against a tag that has accidentally
     * become "every block".
     */
    public static void lavaHeatsTheInfuser(GameTestHelper context) {
        context.assertTrue(InfuserBlockEntity.isHeatedFrom(Blocks.LAVA.defaultBlockState()),
                "a lava source does not heat the Infuser — minecraft:lava has left #hempdustry:heat_sources");
        context.assertTrue(
                InfuserBlockEntity.isHeatedFrom(Blocks.LAVA.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL, 3)),
                "flowing lava does not heat the Infuser, though it is the same block as the source");
        context.assertTrue(InfuserBlockEntity.isHeatedFrom(Blocks.LAVA_CAULDRON.defaultBlockState()),
                "a lava cauldron does not heat the Infuser — minecraft:lava_cauldron has left the tag");

        context.assertFalse(InfuserBlockEntity.isHeatedFrom(Blocks.WATER_CAULDRON.defaultBlockState()),
                "a WATER cauldron heats the Infuser, so the tag is matching more than it should");
        context.assertFalse(InfuserBlockEntity.isHeatedFrom(Blocks.STONE.defaultBlockState()),
                "plain stone heats the Infuser, so the tag is matching more than it should");

        context.succeed();
    }

    /**
     * A fluid is hot by the temperature the loader keeps for it, the rule that makes every mod's molten metal heat the
     * Infuser and stop counting as a light over a plant without naming one: lava, source or flowing, is hotter than
     * boiling water on both loaders, water is not. And a heat source burns only while its own state says so.
     */
    public static void aFluidIsHotByItsTemperature(GameTestHelper context) {
        int lava = Services.PLATFORM.fluidTemperature(Fluids.LAVA.defaultFluidState());
        int water = Services.PLATFORM.fluidTemperature(Fluids.WATER.defaultFluidState());
        context.assertTrue(lava > Heat.BOILING, "the loader says lava is " + lava + " K, no hotter than boiling water");
        context.assertTrue(water <= Heat.BOILING, "the loader says water is " + water + " K, hotter than boiling");
        context.assertTrue(Heat.hotFluid(Blocks.LAVA.defaultBlockState().setValue(BlockStateProperties.LEVEL, 3)),
                "flowing lava is not a hot fluid");
        context.assertFalse(Heat.hotFluid(Blocks.WATER.defaultBlockState()), "water is a hot fluid");
        context.assertFalse(Heat.hotFluid(Blocks.AIR.defaultBlockState()), "air is a hot fluid");
        context.assertFalse(Heat.hotFluid(Blocks.MAGMA_BLOCK.defaultBlockState()), "a magma block holds a hot fluid");

        context.assertTrue(InfuserBlockEntity.isHeatedFrom(Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true)),
                "a lit furnace does not heat the Infuser");
        context.assertFalse(InfuserBlockEntity.isHeatedFrom(Blocks.FURNACE.defaultBlockState()),
                "a cold furnace heats the Infuser");
        context.assertFalse(InfuserBlockEntity.isHeatedFrom(Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false)),
                "a put-out campfire heats the Infuser");
        context.succeed();
    }

    /** A burner whose block state always says it is out, and which answers {@code isBurning} itself: an oven of another mod. */
    public static final class SilentBurner extends FurnaceBlockEntity {
        private boolean burning;

        public SilentBurner(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        public boolean isBurning() {
            return burning;
        }
    }

    /**
     * A heat source whose block state never changes while it burns heats all the same, once its block entity says it
     * burns, and stops when it says it is out: Cooking for Blockheads' ovens keep {@code active=false} for good.
     */
    public static void aBurnerIsAskedWhetherItBurns(GameTestHelper context) {
        BlockPos underTub = new BlockPos(2, 1, 2);
        BlockPos underPress = new BlockPos(5, 1, 5);
        List<SilentBurner> burners = new ArrayList<>();
        for (BlockPos pos : List.of(underTub, underPress)) {
            context.setBlock(pos, Blocks.FURNACE);
            SilentBurner burner = new SilentBurner(context.absolutePos(pos), context.getBlockState(pos));
            context.getLevel().setBlockEntity(burner);
            burners.add(burner);
        }
        context.setBlock(underTub.above(), ModBlocks.INFUSER);
        context.setBlock(underPress.above(), ModBlocks.HEMP_PRESS);
        InfuserBlockEntity tub = context.getBlockEntity(underTub.above(), InfuserBlockEntity.class);
        HempPressBlockEntity press = context.getBlockEntity(underPress.above(), HempPressBlockEntity.class);

        context.runAfterDelay(3, () -> {
            context.assertFalse(tub.isHeated() || press.isHeated(), "a burner that is out heats: Infuser " + tub.isHeated()
                    + ", Hemp Press " + press.isHeated());
            burners.forEach(burner -> burner.burning = true);
        });
        context.runAfterDelay(6, () -> {
            context.assertTrue(tub.isHeated() && press.isHeated(), "a burner that says it burns does not heat: Infuser "
                    + tub.isHeated() + ", Hemp Press " + press.isHeated());
            burners.forEach(burner -> burner.burning = false);
        });
        context.runAfterDelay(9, () -> {
            context.assertFalse(tub.isHeated() || press.isHeated(), "a burner that went out still heats: Infuser "
                    + tub.isHeated() + ", Hemp Press " + press.isHeated());
            context.succeed();
        });
    }

    /**
     * Both storage blocks compost, at their vanilla counterpart's rate.
     *
     * <p>Read straight out of {@code ComposterBlock.ITEM_TO_LEVEL_INCREASE_CHANCE}, which is the map
     * the composter itself consults — so this fails if the Fabric registry call stops landing, and it
     * fails if the numbers drift. A composting chance that never registered is invisible: the
     * composter simply refuses the item, exactly as it does for something never meant to go in.
     *
     * <p>The two rates are deliberately different — vanilla puts hay at 0.85 and the dried kelp block,
     * its other compacted plant, at 0.5 — so asserting them separately is the point, not duplication.
     */
    public static void storageBlocksCompost(GameTestHelper context) {
        assertComposts(context, ModBlocks.HEMP_BALE, 0.85F, "hay's rate");
        assertComposts(context, ModBlocks.HEMP_LEAVES, 0.5F, "the dried kelp block's rate");
        context.succeed();
    }

    private static void assertComposts(GameTestHelper context, Block block, float expected, String why) {
        float actual = FuelAndCompost.compostChance(context, block.asItem());
        context.assertTrue(actual > 0.0F,
                block.asItem() + " has no composting chance at all — a composter will refuse it");
        context.assertTrue(Math.abs(actual - expected) < 0.0001F,
                block.asItem() + " composts at " + actual + " rather than " + expected + " (" + why + ")");
    }

    /**
     * Shears mine the Block of Hemp Leaves at the leaf rate.
     *
     * <p>Checked as a mining-speed number, not as tag membership, because the tag is only the means:
     * shears' 15× rule names {@code #minecraft:leaves} inside their {@code tool} component
     * ({@code ShearsItem#createToolComponent}), so this fails if either half moves — the block
     * leaving the tag, or a future vanilla version rewriting how shears declare their rules.
     */
    public static void shearsMineHempLeavesFast(GameTestHelper context) {
        var leaves = ModBlocks.HEMP_LEAVES.defaultBlockState();

        context.assertTrue(leaves.is(BlockTags.LEAVES),
                "hemp_leaves is not in #minecraft:leaves, so shears, hoes and swords all treat it as stone");

        float shears = new ItemStack(Items.SHEARS).getDestroySpeed(leaves);
        context.assertTrue(shears > 1.0F,
                "shears mine hemp_leaves at " + shears + "x — no faster than a bare hand");

        float pickaxe = new ItemStack(Items.DIAMOND_PICKAXE).getDestroySpeed(leaves);
        context.assertTrue(shears > pickaxe,
                "a diamond pickaxe (" + pickaxe + "x) matches or beats shears (" + shears
                        + "x) on hemp_leaves, which is not how any leaf block behaves");

        context.succeed();
    }

    /**
     * A tamed llama wears the hemp carpet, and so does a trader's; a horse does not.
     *
     * <p>On 1.21.11 a llama asks the carpet's own equip data whether it may wear it — the
     * {@code #minecraft:wool_carpets} tag the carpet is in no longer decides anything there — so
     * a carpet without that data is simply refused, with nothing in any log. That is how the hemp
     * carpet shipped in 2.0.1-beta. The horse is the negative, so this cannot pass against equip data
     * that lets anything wear it.
     */
    public static void aLlamaWearsHempCarpet(GameTestHelper context) {
        ItemStack carpet = new ItemStack(ModBlocks.HEMP_CARPET);
        Llama llama = context.spawn(EntityTypes.LLAMA, new BlockPos(1, 1, 1));
        llama.setTamed(true);
        context.assertTrue(llama.isEquippableInSlot(carpet, EquipmentSlot.BODY), "a tamed llama will not wear hemp carpet");
        TraderLlama trader = context.spawn(EntityTypes.TRADER_LLAMA, new BlockPos(3, 1, 1));
        trader.setTamed(true);
        context.assertTrue(trader.isEquippableInSlot(carpet, EquipmentSlot.BODY), "a trader llama will not wear hemp carpet");
        Horse horse = context.spawn(EntityTypes.HORSE, new BlockPos(5, 1, 1));
        horse.setTamed(true);
        context.assertFalse(horse.isEquippableInSlot(carpet, EquipmentSlot.BODY),
                "a horse will wear hemp carpet, so its equip data lets in more than llamas");
        context.succeed();
    }

    /**
     * Every block of ours drops by a loot table that exists.
     *
     * <p>A block with no table of its own drops nothing, with nothing in any log: the game looks the
     * table up under the block's id, finds none and uses the empty one. That is how the hemp trapdoor
     * and both potted hemp flowers shipped in 2.0.1 — breaking one gave back nothing. Copying a vanilla
     * block's settings does not help, because the table is looked up under the copy's own id. Wall
     * signs pass because they point at their standing sign's table on purpose.
     */
    public static void everyBlockHasALootTable(GameTestHelper context) {
        var loot = context.getLevel().getServer().reloadableRegistries();
        List<String> missing = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Hempdustry.MOD_ID)) {
                continue;
            }
            if (block.getLootTable().map(loot::getLootTable).orElse(LootTable.EMPTY) == LootTable.EMPTY) {
                missing.add(BuiltInRegistries.BLOCK.getKey(block).getPath());
            }
        }
        context.assertTrue(missing.isEmpty(), "these blocks have no loot table and drop nothing: " + missing);
        context.succeed();
    }

    /**
     * Every block-state condition in our blocks' loot tables names a property its block has, with a value
     * the property takes.
     *
     * <p>Such a condition on a property the block lacks never holds, and this Minecraft loads the table
     * anyway, with nothing in any log: the branch is dead weight that reads as a rule. Ender Haze, which
     * keeps no mildew record, carried the mildew and sulfur branches of the bud chain that way.
     */
    public static void everyStateConditionNamesItsBlocksProperties(GameTestHelper context) {
        var loot = context.getLevel().getServer().reloadableRegistries();
        var ops = context.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        Map<String, String> findings = new TreeMap<>();
        int[] seen = {0};
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(Hempdustry.MOD_ID) || block.getLootTable().isEmpty()) {
                continue;
            }
            LootTable table = loot.getLootTable(block.getLootTable().get());
            if (table == LootTable.EMPTY) {
                continue;
            }
            JsonElement json = LootTable.DIRECT_CODEC.encodeStart(ops, table).getOrThrow();
            stateConditions(json, condition -> {
                seen[0]++;
                List<Block> named = namedBlocks(condition.get("blocks"));
                if (!condition.has("state")) {
                    return;
                }
                for (var property : condition.getAsJsonObject("state").entrySet()) {
                    List<Property<?>> known = named.stream()
                            .<Property<?>>map(each -> each.getStateDefinition().getProperty(property.getKey()))
                            .filter(java.util.Objects::nonNull).toList();
                    if (known.isEmpty()) {
                        findings.merge(id.getPath(), "no " + property.getKey() + " on " + condition.get("blocks"),
                                (a, b) -> a.contains(b) ? a : a + "; " + b);
                        continue;
                    }
                    List<String> values = new ArrayList<>();
                    JsonElement value = property.getValue();
                    if (value.isJsonPrimitive()) {
                        values.add(value.getAsString());
                    } else {
                        for (String bound : List.of("min", "max")) {
                            if (value.getAsJsonObject().has(bound)) values.add(value.getAsJsonObject().get(bound).getAsString());
                        }
                    }
                    for (String one : values) {
                        if (known.stream().allMatch(p -> p.getValue(one).isEmpty())) {
                            findings.merge(id.getPath(), property.getKey() + " cannot be " + one, (a, b) -> a.contains(b) ? a : a + "; " + b);
                        }
                    }
                }
            });
        }
        Sweep.report(context, "every block-state match in our loot tables names a property its block has", findings, Map.of());
        Sweep.atLeast(context, "block-state matches", seen[0], 400);
        context.succeed();
    }

    /** The blocks a {@code match_block} condition names: one id, a list of ids, or a tag. */
    private static List<Block> namedBlocks(JsonElement blocks) {
        List<Block> named = new ArrayList<>();
        List<JsonElement> entries = new ArrayList<>();
        if (blocks.isJsonArray()) blocks.getAsJsonArray().forEach(entries::add); else entries.add(blocks);
        for (JsonElement entry : entries) {
            String name = entry.getAsString();
            if (name.startsWith("#")) {
                BuiltInRegistries.BLOCK.getTagOrEmpty(TagKey.create(Registries.BLOCK, Identifier.parse(name.substring(1))))
                        .forEach(holder -> named.add(holder.value()));
            } else {
                named.add(BuiltInRegistries.BLOCK.getValue(Identifier.parse(name)));
            }
        }
        return named;
    }

    private static void stateConditions(JsonElement json, Consumer<JsonObject> action) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(element -> stateConditions(element, action));
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (object.has("type") && object.get("type").isJsonPrimitive()
                    && object.get("type").getAsString().equals("minecraft:match_block")) {
                action.accept(object);
            }
            object.entrySet().forEach(entry -> stateConditions(entry.getValue(), action));
        }
    }

    /**
     * No potted plant or crop of ours is an item, as none of vanilla's is.
     *
     * <p>Vanilla's potted plants and crops are blocks only: the flower, the sapling or the seeds are
     * the item, and pick-block on a potted plant hands back the plant. A block registered with a
     * {@code BlockItem} anyway gets one silently, named and modelled, in every recipe viewer's list
     * — the crops had one until 2.0.1-beta and the potted flowers until 2.0.2 — and an item id cannot
     * be taken back once a stable release has shipped it.
     */
    public static void pottedPlantsAndCropsHaveNoItem(GameTestHelper context) {
        List<String> items = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (id.getNamespace().equals(Hempdustry.MOD_ID)
                    && (block instanceof FlowerPotBlock || block instanceof CropBlock)
                    && BuiltInRegistries.ITEM.containsKey(id)) {
                items.add(id.getPath());
            }
        }
        context.assertTrue(items.isEmpty(), "these potted plants or crops have an item, which vanilla's never do: " + items);
        context.succeed();
    }

    /**
     * Hemp fibre repairs every piece of the hemp set on an anvil, and string does not.
     *
     * <p>Since 1.21.4 an armour material names its repair material as a tag. The set named
     * {@code #hempdustry:hemp_armor_repair} from the 1.21.11 port onwards, but no file ever filled it,
     * so the anvil refused everything and nothing said why.
     */
    public static void hempFiberRepairsTheOutfit(GameTestHelper context) {
        ItemStack fiber = new ItemStack(ModItems.HEMP_FIBER);
        for (Item piece : List.of(ModItems.HEMP_BEANIE, ModItems.HEMP_SHIRT, ModItems.HEMP_HAREM_PANTS,
                ModItems.FLIP_FLOPS)) {
            context.assertTrue(new ItemStack(piece).isValidRepairItem(fiber),
                    "hemp fibre does not repair " + piece + " — #hempdustry:hemp_armor_repair is empty or gone");
            context.assertFalse(new ItemStack(piece).isValidRepairItem(new ItemStack(Items.STRING)),
                    "string repairs " + piece + ", so the repair tag has grown past hemp fibre");
        }
        context.succeed();
    }

    /**
     * Only the shirt and the harem pants take a trim, and all four pieces still take armour's
     * enchantments, on an anvil and at the table.
     *
     * <p>The beanie and the flip-flops are drawn by models of their own, so a trim on either would
     * never show. Vanilla builds {@code #trimmable_armor} from {@code #head_armor} and
     * {@code #foot_armor}, which is why those two reach the enchantable tags one by one instead of
     * through the base tags; putting them back there would put them back on the smithing table.
     */
    public static void onlyTheGarmentsTakeATrim(GameTestHelper context) {
        Registry<Enchantment> enchantments = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Enchantment protection = enchantments.getOrThrow(Enchantments.PROTECTION).value();
        for (Item piece : List.of(ModItems.HEMP_BEANIE, ModItems.HEMP_SHIRT, ModItems.HEMP_HAREM_PANTS,
                ModItems.FLIP_FLOPS)) {
            ItemStack stack = new ItemStack(piece);
            boolean garment = piece == ModItems.HEMP_SHIRT || piece == ModItems.HEMP_HAREM_PANTS;
            context.assertTrue(stack.is(ItemTags.TRIMMABLE_ARMOR) == garment, garment
                    ? piece + " is no longer in #minecraft:trimmable_armor"
                    : piece + " takes a trim at the smithing table, which its own model never draws");
            for (ResourceKey<Enchantment> key : List.of(Enchantments.PROTECTION, Enchantments.UNBREAKING,
                    Enchantments.MENDING, Enchantments.BINDING_CURSE, Enchantments.VANISHING_CURSE)) {
                context.assertTrue(enchantments.getOrThrow(key).value().canEnchant(stack),
                        piece + " refuses " + key.identifier() + " on an anvil");
            }
            context.assertTrue(protection.isPrimaryItem(stack), piece + " is offered no Protection at the enchanting table");
        }
        context.assertTrue(enchantments.getOrThrow(Enchantments.RESPIRATION).value()
                .canEnchant(new ItemStack(ModItems.HEMP_BEANIE)), "the beanie refuses Respiration");
        context.assertTrue(enchantments.getOrThrow(Enchantments.FEATHER_FALLING).value()
                .canEnchant(new ItemStack(ModItems.FLIP_FLOPS)), "the flip-flops refuse Feather Falling");
        context.succeed();
    }

    /**
     * Every damageable smokeable takes Unbreaking and Mending: each device and each coloured bong.
     * The tag was once listed by hand, and the vaporizer, added later, was never in it.
     */
    public static void everyDeviceTakesUnbreaking(GameTestHelper context) {
        Registry<Enchantment> enchantments = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<Item> devices = new ArrayList<>(ModItems.devices().values());
        devices.addAll(ModItems.COLORED_BONGS);
        for (Item device : devices) {
            for (ResourceKey<Enchantment> key : List.of(Enchantments.UNBREAKING, Enchantments.MENDING)) {
                context.assertTrue(enchantments.getOrThrow(key).value().canEnchant(new ItemStack(device)),
                        device + " refuses " + key.identifier() + " — it is missing from #minecraft:enchantable/durability");
            }
        }
        context.succeed();
    }
}
