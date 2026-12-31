package com.warlonmhite.hempdustry.test;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import com.google.common.collect.ImmutableList;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.HempCarpetBlock;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.custom.Heat;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.Registry;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.level.block.CauldronBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.ArrayList;
import java.util.List;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import net.minecraft.core.Registry;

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
     * Lava heats the Infuser, and a cauldron of water does not.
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
        // 1.16.5 has no lava cauldron (1.17), so the newer lines' third positive is not here; its one
        // cauldron holds water at a level, and a full one is the negative.
        context.assertFalse(InfuserBlockEntity.isHeatedFrom(Blocks.CAULDRON.defaultBlockState().setValue(CauldronBlock.LEVEL, 3)),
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
     * shears' 15× rule names {@code #minecraft:leaves} ({@code ShearsItem#getDestroySpeed} on this
     * version, their {@code tool} component from 1.20.5 on), so this fails if either half moves — the block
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
     * A tamed llama takes the hemp carpet, wears it where its clients can see it, and a horse does not
     * take it.
     *
     * <p>Two separate things on this line, both silent when missing. A llama's own check is
     * {@code #minecraft:carpets} on 1.16.5 ({@code Llama#isArmor}); but the carpet stays in the llama's
     * inventory on the server, and all its clients learn is the synced swag colour, which vanilla
     * takes from a {@code WoolCarpetBlock}'s dye. So a llama in ours syncs a value of its own
     * ({@code LlamaMixin}, {@code HempCarpetBlock#isWornBy}). A dispenser asks the tag too: see the
     * next test. <b>Drawing it is the client's job and is not tested here</b> —
     * {@code LlamaDecorFeatureRendererMixin} does that.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aLlamaWearsHempCarpet(GameTestHelper context) {
        ItemStack carpet = new ItemStack(ModBlocks.HEMP_CARPET);
        Llama llama = context.spawn(EntityType.LLAMA, new BlockPos(1, 1, 1));
        llama.setTamed(true);
        context.assertTrue(llama.isArmor(carpet), "a tamed llama will not wear hemp carpet");
        // Slot 401 is a llama's carpet, which /replaceitem and a player's click both fill.
        context.assertTrue(llama.setSlot(401, carpet.copy()) && HempCarpetBlock.isWornBy(llama),
                "a llama in hemp carpet does not tell its clients it wears one, so they draw it bare");
        Horse horse = context.spawn(EntityType.HORSE, new BlockPos(4, 1, 1));
        horse.setTamed(true);
        context.assertFalse(horse.isArmor(carpet), "a horse will wear hemp carpet");
        context.succeed();
    }

    /**
     * A dispenser puts the hemp carpet on a tamed llama in front of it, as it does any vanilla carpet.
     *
     * <p>On this line a dispenser looks its behaviour up by item, and vanilla hands its "equip a horse
     * or a llama" behaviour to its sixteen carpets by name — the carpet tag has no say there — so a
     * carpet without that entry is thrown out in front of the llama instead. This also proves vanilla's behaviours are registered before ours borrows one.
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
            ItemStack worn = decor(llama);
            context.assertTrue(worn.getItem() == ModBlocks.HEMP_CARPET.asItem(),
                    "the dispenser did not put the hemp carpet on the llama, which wears " + worn);
            context.assertTrue(dispenser.getItem(0).isEmpty(), "the dispenser kept the carpet: " + dispenser.getItem(0));
            context.succeed();
        });
    }

    /**
     * What a llama wears, as its save holds it: 1.16.5 has no slot access to read slot 401 back, and
     * its inventory is the horse's own.
     */
    private static ItemStack decor(Llama llama) {
        return ItemStack.of(llama.saveWithoutId(new CompoundTag()).getCompound("DecorItem"));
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
        var loot = context.getLevel().getServer().getLootTables();
        List<String> missing = new ArrayList<>();
        for (Block block : Registry.BLOCK) {
            if (!Registry.BLOCK.getKey(block).getNamespace().equals(Hempdustry.MOD_ID)) {
                continue;
            }
            if (loot.get(block.getLootTable()) == LootTable.EMPTY) {
                missing.add(Registry.BLOCK.getKey(block).getPath());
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
        for (Block block : Registry.BLOCK) {
            ResourceLocation id = Registry.BLOCK.getKey(block);
            if (id.getNamespace().equals(Hempdustry.MOD_ID)
                    && (block instanceof FlowerPotBlock || block instanceof CropBlock)
                    && Registry.ITEM.keySet().contains(id)) {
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
        for (Item piece : ImmutableList.of(ModItems.HEMP_BEANIE, ModItems.HEMP_SHIRT, ModItems.HEMP_HAREM_PANTS,
                ModItems.FLIP_FLOPS)) {
            context.assertTrue(piece.isValidRepairItem(new ItemStack(piece), fiber),
                    "hemp fibre does not repair " + piece + " — the material's repair ingredient lost it");
            context.assertFalse(piece.isValidRepairItem(new ItemStack(piece), new ItemStack(Items.STRING)),
                    "string repairs " + piece + ", so the repair ingredient has grown past hemp fibre");
        }
        context.succeed();
    }

    /**
     * All four pieces take armour's enchantments, on an anvil and at the table.
     *
     * <p>On the newer lines only the shirt and the harem pants take a trim (the beanie and the
     * flip-flops are drawn by models of their own); 1.16.5 has no trims (1.20), so that half is not
     * here. An armour piece takes its slot's enchantments by its class, and the enchanting table
     * opens to it by the material's enchantability.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void onlyTheGarmentsTakeATrim(GameTestHelper context) {
        Enchantment protection = Enchantments.ALL_DAMAGE_PROTECTION;
        for (Item piece : ImmutableList.of(ModItems.HEMP_BEANIE, ModItems.HEMP_SHIRT, ModItems.HEMP_HAREM_PANTS,
                ModItems.FLIP_FLOPS)) {
            ItemStack stack = new ItemStack(piece);
            for (Enchantment enchantment : ImmutableList.of(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.UNBREAKING,
                    Enchantments.MENDING, Enchantments.BINDING_CURSE, Enchantments.VANISHING_CURSE)) {
                context.assertTrue(enchantment.canEnchant(stack),
                        piece + " refuses " + Registry.ENCHANTMENT.getKey(enchantment) + " on an anvil");
            }
            context.assertTrue(stack.isEnchantable() && protection.category.canEnchant(piece),
                    piece + " is offered no Protection at the enchanting table");
        }
        context.assertTrue(Enchantments.RESPIRATION.canEnchant(new ItemStack(ModItems.HEMP_BEANIE)),
                "the beanie refuses Respiration");
        context.assertTrue(Enchantments.FALL_PROTECTION.canEnchant(new ItemStack(ModItems.FLIP_FLOPS)),
                "the flip-flops refuse Feather Falling");
        context.succeed();
    }

    /**
     * Every damageable smokeable takes Unbreaking and Mending: each device and each coloured bong.
     * The tag was once listed by hand, and the vaporizer, added later, was never in it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyDeviceTakesUnbreaking(GameTestHelper context) {
        List<Item> devices = new ArrayList<>(ModItems.devices().values());
        devices.addAll(ModItems.COLORED_BONGS);
        for (Item device : devices) {
            for (Enchantment enchantment : ImmutableList.of(Enchantments.UNBREAKING, Enchantments.MENDING)) {
                context.assertTrue(enchantment.canEnchant(new ItemStack(device)),
                        device + " refuses " + Registry.ENCHANTMENT.getKey(enchantment) + " — it is not damageable");
            }
        }
        context.succeed();
    }

    /**
     * A farmer picks the seed of every crop of ours that stands on farmland up off the ground, as it does wheat
     * seeds, so it can plant that strain again after reaping it ({@link #aFarmerSowsHemp}). Vanilla 1.16.5 names the
     * items a villager wants in code, so the pickup is ours. The negative half keeps it a farmer's habit: a
     * librarian, whose work is not farmland, leaves hemp seed where it lies, as it does wheat seeds.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aFarmerPicksHempSeedUp(GameTestHelper context) {
        BlockPos at = new BlockPos(3, 1, 3);
        // A kept test world still holds the villagers earlier runs spawned on this spot (a villager
        // never despawns), and one of those takes the seeds before this farmer can.
        Line.entities(context, EntityType.VILLAGER).forEach(Line::discard);
        Villager librarian = context.spawn(EntityType.VILLAGER, at);
        librarian.setVillagerData(librarian.getVillagerData().setProfession(VillagerProfession.LIBRARIAN).setLevel(2));
        List<Item> seeds = ModCrops.ALL.stream().filter(ModCrops.Crop::farmland).map(ModCrops.Crop::seeds).collect(Collectors.toList());
        for (Item seed : seeds) {
            if (librarian.wantsToPickUp(new ItemStack(seed))) {
                context.fail("a librarian wants " + Registry.ITEM.getKey(seed) + ", a farmer's seed");
                return;
            }
        }
        Line.discard(librarian);

        // Level 2, so the farmer keeps its trade without a composter (vanilla resets a level-1 villager with none).
        Villager farmer = context.spawn(EntityType.VILLAGER, at);
        farmer.setVillagerData(farmer.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));
        for (Item seed : seeds) {
            context.spawnItem(seed, at);
        }
        context.succeedWhen(() -> {
            for (Item seed : seeds) {
                if (farmer.getInventory().countItem(seed) != 1) {
                    context.fail("the farmer never took " + Registry.ITEM.getKey(seed)
                            + " off the ground (holds " + farmer.getInventory() + ")");
                }
            }
        });
    }

    /**
     * A farmer sows the seed of every crop of ours that stands on farmland, as it does wheat seeds: vanilla 1.16.5
     * names in code the four seeds a farmer plants, so the sowing is ours. The farmer's own work on farmland is run
     * by hand on one empty bed: the bed holds the seed's crop, just sown, and the farmer one seed fewer. The controls:
     * a seed vanilla sows, ahead of ours in the farmer's inventory, is still the one it sows, and Beldía's, which no
     * farmland takes, stays in the inventory.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aFarmerSowsHemp(GameTestHelper context) {
        BlockPos bed = new BlockPos(3, 1, 3);
        context.setBlock(bed, Blocks.FARMLAND);
        Villager farmer = context.spawn(EntityType.VILLAGER, bed.above());
        farmer.setNoAi(true);
        farmer.setVillagerData(farmer.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));

        List<ModCrops.Crop> crops = ModCrops.ALL.stream().filter(ModCrops.Crop::farmland).collect(Collectors.toList());
        context.assertTrue(crops.size() >= 5, "only " + crops.size() + " crops of ours stand on farmland");
        for (ModCrops.Crop crop : crops) {
            BlockState sown = sow(context, farmer, bed, new ItemStack(crop.seeds(), 2));
            String seed = Registry.ITEM.getKey(crop.seeds()).toString();
            context.assertTrue(sown == ((BlockItem) crop.seeds()).getBlock().defaultBlockState(),
                    "a farmer holding " + seed + " left its bed as " + sown);
            context.assertTrue(farmer.getInventory().countItem(crop.seeds()) == 1,
                    "a farmer that sowed one of two " + seed + " holds " + farmer.getInventory());
        }

        BlockState wheat = sow(context, farmer, bed, new ItemStack(Items.WHEAT_SEEDS), new ItemStack(ModItems.INDICA_SEEDS));
        context.assertTrue(wheat.is(Blocks.WHEAT) && farmer.getInventory().countItem(ModItems.INDICA_SEEDS) == 1,
                "a farmer holding wheat seeds, then hemp's, sowed " + wheat);
        BlockState none = sow(context, farmer, bed, new ItemStack(ModItems.BELDIA_SEEDS));
        context.assertTrue(none.isAir() && farmer.getInventory().countItem(ModItems.BELDIA_SEEDS) == 1,
                "a farmer sowed Beldía, a sand plant, on farmland: " + none);
        context.succeed();
    }

    /** What stands over {@code bed} once {@code farmer}, holding {@code held}, has worked it empty for a tick. */
    private static BlockState sow(GameTestHelper context, Villager farmer, BlockPos bed, ItemStack... held) {
        ServerLevel level = context.getLevel();
        context.setBlock(bed.above(), Blocks.AIR);
        farmer.getInventory().clearContent();
        for (ItemStack stack : held) {
            farmer.getInventory().addItem(stack);
        }
        Line.setPos(farmer, Vec3.atBottomCenterOf(context.absolutePos(bed.above())));
        // What a farmer's work asks for: farmland among its secondary job sites, and nowhere else to look or walk to.
        farmer.getBrain().setMemory(MemoryModuleType.SECONDARY_JOB_SITE,
                ImmutableList.of(GlobalPos.of(level.dimension(), context.absolutePos(bed))));
        farmer.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        farmer.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        HarvestFarmland work = new HarvestFarmland();
        context.assertTrue(work.tryStart(level, farmer, level.getGameTime()), "test setup: the farmer finds no farmland to work");
        work.tickOrStop(level, farmer, level.getGameTime());
        return context.getBlockState(bed.above());
    }
}
