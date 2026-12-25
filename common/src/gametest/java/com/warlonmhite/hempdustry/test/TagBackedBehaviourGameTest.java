package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.custom.Heat;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.ArrayList;
import java.util.List;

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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void lavaHeatsTheInfuser(GameTestHelper context) {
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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aFluidIsHotByItsTemperature(GameTestHelper context) {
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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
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
        InfuserBlockEntity tub = context.getBlockEntity(underTub.above());
        HempPressBlockEntity press = context.getBlockEntity(underPress.above());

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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void storageBlocksCompost(GameTestHelper context) {
        assertComposts(context, ModBlocks.HEMP_BALE, 0.85F, "hay's rate");
        assertComposts(context, ModBlocks.HEMP_LEAVES, 0.5F, "the dried kelp block's rate");
        context.succeed();
    }

    private static void assertComposts(GameTestHelper context, Block block, float expected, String why) {
        float actual = TestPlatform.INSTANCE.compostChance(block.asItem());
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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void shearsMineHempLeavesFast(GameTestHelper context) {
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
     * A tamed llama takes the hemp carpet, it belongs in the body slot, and a horse does not take it.
     *
     * <p>Two separate things on this line, both silent when missing. A llama's own check is
     * {@code #minecraft:wool_carpets} ({@code Llama#isBodyArmorItem}); but {@code /item replace} and
     * everything else that asks {@code Equipable.get} want the carpet to <em>be</em> body
     * equipment, which a plain carpet is not — {@code HempCarpetBlock} makes it one, as
     * {@code WoolCarpetBlock} does for vanilla's. A dispenser asks neither: see the next test.
     * <b>Drawing it is the client's job and is not tested here</b> —
     * {@code LlamaDecorFeatureRendererMixin} does that, and it was checked in a real client.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aLlamaWearsHempCarpet(GameTestHelper context) {
        ItemStack carpet = new ItemStack(ModBlocks.HEMP_CARPET);
        Llama llama = context.spawn(EntityType.LLAMA, new BlockPos(1, 1, 1));
        llama.setTamed(true);
        context.assertTrue(llama.isBodyArmorItem(carpet), "a tamed llama will not wear hemp carpet");
        context.assertTrue(llama.getEquipmentSlotForItem(carpet) == EquipmentSlot.BODY,
                "hemp carpet is not body equipment, so /item replace cannot put it on a llama");
        Horse horse = context.spawn(EntityType.HORSE, new BlockPos(4, 1, 1));
        horse.setTamed(true);
        context.assertFalse(horse.isBodyArmorItem(carpet), "a horse will wear hemp carpet");
        context.succeed();
    }

    /**
     * A dispenser puts the hemp carpet on a tamed llama in front of it, as it does any vanilla carpet.
     *
     * <p>On this line a dispenser looks its behaviour up by item, and vanilla hands its "equip a horse
     * or a llama" behaviour to its sixteen carpets by name — neither the carpet tag nor
     * {@code Equipable} has a say — so a carpet without that entry is thrown out in front of the
     * llama instead. This also proves vanilla's behaviours are registered before ours borrows one.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aDispenserPutsHempCarpetOnALlama(GameTestHelper context) {
        BlockPos dispenserPos = new BlockPos(0, 1, 1);
        context.setBlock(dispenserPos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        Llama llama = context.spawn(EntityType.LLAMA, new BlockPos(1, 1, 1));
        llama.setTamed(true);
        llama.setNoAi(true);
        DispenserBlockEntity dispenser = (DispenserBlockEntity) context.getBlockEntity(dispenserPos);
        dispenser.setItem(0, new ItemStack(ModBlocks.HEMP_CARPET));
        // Above the dispenser, as in InfuserPourGameTest. Beside it at (0, 1, 0) the redstone block
        // powers the test's own structure block, which reloads the empty structure over the dispenser.
        context.pulseRedstone(new BlockPos(0, 2, 1), 1);

        context.runAtTickTime(10, () -> {
            context.assertTrue(llama.getBodyArmorItem().is(ModBlocks.HEMP_CARPET.asItem()),
                    "the dispenser did not put the hemp carpet on the llama, which wears " + llama.getBodyArmorItem());
            context.assertTrue(dispenser.getItem(0).isEmpty(), "the dispenser kept the carpet: " + dispenser.getItem(0));
            context.succeed();
        });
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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockHasALootTable(GameTestHelper context) {
        var loot = context.getLevel().getServer().reloadableRegistries();
        List<String> missing = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Hempdustry.MOD_ID)) {
                continue;
            }
            if (loot.getLootTable(block.getLootTable()) == LootTable.EMPTY) {
                missing.add(BuiltInRegistries.BLOCK.getKey(block).getPath());
            }
        }
        context.assertTrue(missing.isEmpty(), "these blocks have no loot table and drop nothing: " + missing);
        context.succeed();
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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void pottedPlantsAndCropsHaveNoItem(GameTestHelper context) {
        List<String> items = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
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
     * <p>On this version the repair material is the armour material's Ingredient; the 1.21.11 build
     * names a tag instead, and until 2.0.3 no file filled it, so the anvil there refused everything
     * and nothing said why. The same rule, held on both.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void hempFiberRepairsTheOutfit(GameTestHelper context) {
        ItemStack fiber = new ItemStack(ModItems.HEMP_FIBER);
        for (Item piece : List.of(ModItems.HEMP_BEANIE, ModItems.HEMP_SHIRT, ModItems.HEMP_HAREM_PANTS,
                ModItems.FLIP_FLOPS)) {
            context.assertTrue(piece.isValidRepairItem(new ItemStack(piece), fiber),
                    "hemp fibre does not repair " + piece + " — the material's repair ingredient lost it");
            context.assertFalse(piece.isValidRepairItem(new ItemStack(piece), new ItemStack(Items.STRING)),
                    "string repairs " + piece + ", so the repair ingredient has grown past hemp fibre");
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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void onlyTheGarmentsTakeATrim(GameTestHelper context) {
        HolderLookup.RegistryLookup<Enchantment> enchantments = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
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
                        piece + " refuses " + key.location() + " on an anvil");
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
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyDeviceTakesUnbreaking(GameTestHelper context) {
        HolderLookup.RegistryLookup<Enchantment> enchantments = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<Item> devices = new ArrayList<>(ModItems.devices().values());
        devices.addAll(ModItems.COLORED_BONGS);
        for (Item device : devices) {
            for (ResourceKey<Enchantment> key : List.of(Enchantments.UNBREAKING, Enchantments.MENDING)) {
                context.assertTrue(enchantments.getOrThrow(key).value().canEnchant(new ItemStack(device)),
                        device + " refuses " + key.location() + " — it is missing from #minecraft:enchantable/durability");
            }
        }
        context.succeed();
    }

    /**
     * A farmer picks the seed of every crop of ours that stands on farmland up off the ground, as it does wheat
     * seeds, so it can plant that strain again after reaping it: the farmer plants only seed of
     * {@code #minecraft:villager_plantable_seeds} it holds. Vanilla 1.21.1 asks a fixed list instead of the tag, so
     * the pickup is ours on Fabric and NeoForge's own patch on NeoForge; the test holds both to the same answer.
     * The negative half keeps it a farmer's habit: a librarian, whose work is not farmland, leaves hemp seed where
     * it lies, as it does wheat seeds.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aFarmerPicksHempSeedUp(GameTestHelper context) {
        BlockPos at = new BlockPos(3, 1, 3);
        Villager librarian = context.spawn(EntityType.VILLAGER, at);
        librarian.setVillagerData(librarian.getVillagerData().setProfession(VillagerProfession.LIBRARIAN).setLevel(2));
        List<Item> seeds = ModCrops.ALL.stream().filter(ModCrops.Crop::farmland).map(ModCrops.Crop::seeds).toList();
        for (Item seed : seeds) {
            if (librarian.wantsToPickUp(new ItemStack(seed))) {
                context.fail("a librarian wants " + BuiltInRegistries.ITEM.getKey(seed) + ", a farmer's seed");
                return;
            }
        }
        librarian.discard();

        // Level 2, so the farmer keeps its trade without a composter (vanilla resets a level-1 villager with none).
        Villager farmer = context.spawn(EntityType.VILLAGER, at);
        farmer.setVillagerData(farmer.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));
        for (Item seed : seeds) {
            context.spawnItem(seed, at);
        }
        context.succeedWhen(() -> {
            for (Item seed : seeds) {
                if (farmer.getInventory().countItem(seed) != 1) {
                    context.fail("the farmer never took " + BuiltInRegistries.ITEM.getKey(seed)
                            + " off the ground (holds " + farmer.getInventory().getItems() + ")");
                }
            }
        });
    }
}
