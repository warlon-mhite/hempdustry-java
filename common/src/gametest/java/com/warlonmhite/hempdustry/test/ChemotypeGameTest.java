package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.strain.internal.Dosing;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.warlonmhite.hempdustry.balance.EdibleBundle;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.ChemotypeBlocks;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.block.custom.TriplePlantSegment;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.SiftingBoxBlockEntity;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.EdibleEffects;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.warlonmhite.hempdustry.registry.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.util.Stacks;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.world.level.storage.loot.LootContext;

/**
 * Chemotype travels with the matter: no route may turn CBD matter into THC matter, nothing 2.1 made
 * changes, and the THC in a bowl or a butter is weighed by what it is. 2.2 ships no CBD-dominant
 * strain yet, so CBD matter is stamped by hand here, as a datapack strain or a future one would drop it;
 * Beldía is the balanced plant, Industrial Hemp the CBD-dominant one.
 */
public final class ChemotypeGameTest {

    private static final BlockPos BOX = new BlockPos(1, 1, 1);
    private static final BlockPos TUB = new BlockPos(3, 1, 1);

    private static ItemStack stamped(Item item, int count, Chemotype chemotype) {
        return Chemotypes.stamp(new ItemStack(item, count), chemotype);
    }

    /** The furnace, the oven, the press and the cauldron each keep what went in. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyRouteKeepsTheChemotype(GameTestHelper context) {
        ServerLevel world = context.getLevel();

        ItemStack scorchedLeaf = smelt(world, stamped(ModItems.HEMP_LEAF, 1, Chemotype.CBD_DOMINANT));
        context.assertTrue(scorchedLeaf.getItem() == ModItems.SCORCHED_HEMP && Chemotype.of(scorchedLeaf) == Chemotype.CBD_DOMINANT,
                "a CBD leaf charred into " + scorchedLeaf + ", not CBD scorched hemp");
        ItemStack scorchedBud = smelt(world, new ItemStack(ModItems.BELDIA_BUDS));
        context.assertTrue(Chemotype.of(scorchedBud) == Chemotype.BALANCED,
                "a Beldía bud charred into " + Chemotype.of(scorchedBud) + " scorched hemp, not balanced");
        ItemStack scorchedKush = smelt(world, new ItemStack(ModItems.INDICA_BUDS));
        context.assertTrue(!scorchedKush.hasTag(),
                "a Purple Kush bud charred into stamped scorched hemp, which no longer stacks with 2.1's");

        ItemStack baked = DecarboxylatorBlockEntity.resultFor(world, new ItemStack(ModItems.BELDIA_BUDS));
        context.assertTrue(baked.getItem() == ModItems.DECARBOXYLATED_HEMP && Chemotype.of(baked) == Chemotype.BALANCED
                        && baked.getCount() == DecarboxylatorBlockEntity.BUDS_OUTPUT,
                "a Beldía bud baked into " + baked + ", not four balanced decarboxylated hemp");
        ItemStack bakedLeaf = DecarboxylatorBlockEntity.resultFor(world, stamped(ModItems.HEMP_LEAF, 1, Chemotype.CBD_DOMINANT));
        context.assertTrue(Chemotype.of(bakedLeaf) == Chemotype.CBD_DOMINANT,
                "a CBD leaf baked into " + bakedLeaf);
        for (Chemotype neither : new Chemotype[]{Chemotype.CBG_DOMINANT, Chemotype.CANNABINOID_FREE}) {
            context.assertTrue(DecarboxylatorBlockEntity.resultFor(world, stamped(ModItems.HEMP_LEAF, 1, neither)).isEmpty(),
                    "the oven took a " + neither + " leaf, which would make butter that does nothing");
            context.assertTrue(!InfuserBlockEntity.isHemp(world, stamped(ModItems.SCORCHED_HEMP, 1, neither)),
                    "the Infuser took " + neither + " scorched hemp, the second door into an edible");
        }

        ItemStack pressed = HempPressBlockEntity.resultFor(world, stamped(ModItems.KIEF, 1, Chemotype.CBD_DOMINANT));
        context.assertTrue(pressed.getItem() == ModItems.HASHISH && Chemotype.of(pressed) == Chemotype.CBD_DOMINANT,
                "CBD kief pressed into " + pressed);

        BlockPos cauldron = context.absolutePos(BOX);
        world.setBlockAndUpdate(cauldron, net.minecraft.world.level.block.Blocks.CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.CauldronBlock.LEVEL, 3));
        Player player = Players.survival(context);
        ItemStack hemp = stamped(ModItems.DECARBOXYLATED_HEMP, 4, Chemotype.CBD_DOMINANT);
        player.setItemInHand(InteractionHand.MAIN_HAND, hemp);
        Line.useItemOn(world.getBlockState(cauldron), hemp, world, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(cauldron), Direction.UP, cauldron, false));
        ItemStack washed = find(player, ModItems.WASHED_DECARBOXYLATED_HEMP);
        context.assertTrue(washed.getCount() == 4 && Chemotype.of(washed) == Chemotype.CBD_DOMINANT,
                "washing CBD decarboxylated hemp gave " + washed);
        context.succeed();
    }

    /** Nine of one kind make a block of it and come back out as they went in; nine of two kinds make nothing. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void nineLeavesMakeABlockOfTheirKind(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        List<ItemStack> nine = new ArrayList<>(Collections.nCopies(9, stamped(ModItems.HEMP_LEAF, 1, Chemotype.CBD_DOMINANT)));
        ItemStack block = craft(world, CraftingInput.of(3, 3, nine));
        context.assertTrue(block.getItem() == ModBlocks.HEMP_LEAVES.asItem()
                        && ChemotypeBlocks.ofBlockItem(block) == Chemotype.CBD_DOMINANT,
                "nine CBD leaves made " + block + ", not a CBD Block of Hemp Leaves");

        nine.set(4, new ItemStack(ModItems.HEMP_LEAF));
        context.assertTrue(craft(world, CraftingInput.of(3, 3, nine)).isEmpty(),
                "eight CBD leaves and a THC one made a block: the CBD would come back out THC");

        ItemStack leaves = craft(world, CraftingInput.of(1, 1, ImmutableList.of(block)));
        context.assertTrue(leaves.getItem() == ModItems.HEMP_LEAF && leaves.getCount() == 9
                        && Chemotype.of(leaves) == Chemotype.CBD_DOMINANT,
                "a CBD block unpacked into " + leaves);

        // Placed and broken, the block keeps it too.
        BlockPos pos = context.absolutePos(BOX);
        world.setBlockAndUpdate(pos, ModBlocks.HEMP_LEAVES.defaultBlockState()
                .setValue(ChemotypeBlocks.CHEMOTYPE, Chemotype.CBD_DOMINANT));
        List<ItemStack> drops = Block.getDrops(world.getBlockState(pos), world, pos, null);
        context.assertTrue(drops.size() == 1 && ChemotypeBlocks.ofBlockItem(drops.get(0)) == Chemotype.CBD_DOMINANT,
                "a placed CBD block broke into " + drops);
        // THC-dominant is never written, so the block item 2.1 made and the one made now are one stack.
        List<ItemStack> thc = new ArrayList<>(Collections.nCopies(9, new ItemStack(ModItems.HEMP_LEAF)));
        ItemStack plain = craft(world, CraftingInput.of(3, 3, thc));
        context.assertTrue(Stacks.isSameItemSameTags(plain, new ItemStack(ModBlocks.HEMP_LEAVES)),
                "nine THC leaves made a stamped block, which no longer stacks with 2.1's: " + plain);
        context.succeed();
    }

    /** A crop's leaves and schwag drop stamped with its plant's chemotype; a bud never is. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void cropsDropTheirChemotype(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Vec3 origin = Vec3.atCenterOf(context.absolutePos(BOX));
        Random seeds = new Random(20261109L);
        boolean sawBalancedLeaf = false;
        boolean sawCbdLeaf = false;
        for (int roll = 0; roll < 20; roll++) {
            long seed = seeds.nextLong();
            for (ItemStack stack : drops(world, origin, ripe(ModBlocks.BELDIA_CROP), seed)) {
                if (stack.getItem() == ModItems.HEMP_LEAF || stack.getItem() == ModItems.SCHWAG) {
                    context.assertTrue(Chemotype.of(stack) == Chemotype.BALANCED, "a ripe Beldía dropped " + stack
                            + " stamped " + Chemotype.of(stack) + ", not balanced");
                    sawBalancedLeaf |= stack.getItem() == ModItems.HEMP_LEAF;
                }
                context.assertTrue(stack.getItem() != ModItems.BELDIA_BUDS || !ModComponents.CHEMOTYPE.has(stack),
                        "a Beldía bud dropped with a stamp: a bud is its strain");
            }
            for (ItemStack stack : drops(world, origin, ripe(ModBlocks.INDICA_CROP), seed)) {
                // A harvest with no plant record rolls no tier and gives Mids: the tier is the one thing a
                // bud may carry beyond 2.1's, and taken off, the bud is 2.1's again.
                context.assertTrue(!Tiers.stamp(stack.copy(), BudTier.DANK).hasTag(),
                        "a ripe Purple Kush dropped stamped " + stack + ", which no longer stacks with 2.1's");
            }
            BlockState hemp = ModBlocks.INDUSTRIAL_HEMP_CROP.defaultBlockState()
                    .setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.LOWER)
                    .setValue(SativaCropBlock.AGE, SativaCropBlock.MAX_AGE);
            for (ItemStack stack : drops(world, origin, hemp, seed)) {
                if (stack.getItem() == ModItems.HEMP_LEAF || stack.getItem() == ModItems.SCHWAG) {
                    context.assertTrue(Chemotype.of(stack) == Chemotype.CBD_DOMINANT,
                            "Industrial Hemp dropped " + stack + " stamped " + Chemotype.of(stack));
                    sawCbdLeaf |= stack.getItem() == ModItems.HEMP_LEAF;
                }
            }
        }
        context.assertTrue(sawBalancedLeaf && sawCbdLeaf, "twenty harvests never dropped a leaf to check");
        context.succeed();
    }

    /** A bowl's THC is its units weighed by chemotype: a balanced bong of three is a THC dose of one. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aBowlsThcIsWeighedByChemotype(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Holder<Strain> beldia = strain(world, ModStrains.BELDIA);
        Holder<Strain> kush = strain(world, ModStrains.INDICA);
        Holder<Strain> schwag = strain(world, ModStrains.SCHWAG);

        Line.equal(context, Dosing.thcDose(SmokeContents.of(kush, 3)), 3, "a Purple Kush bong of three's THC dose");
        Line.equal(context, Dosing.thcDose(SmokeContents.of(beldia, 1)), 1,
                "a single balanced bud's THC dose, which never drops below one");
        Line.equal(context, Dosing.thcDose(SmokeContents.of(beldia, 3)), 1, "a balanced bong of three's THC dose");
        // A 2.1 load naming Beldía carries no stamp, and still reads balanced: a bud is its strain.
        Line.equal(context, Dosing.thcDose(Dosing.load(beldia, 2, Chemotype.THC_DOMINANT)), 1,
                "a Beldía load read its stamp instead of its strain");

        SmokeContents cbdSchwag = Dosing.load(schwag, 2, Chemotype.CBD_DOMINANT);
        Line.equal(context, Dosing.thcDose(cbdSchwag), 0, "CBD schwag's THC dose");
        List<net.minecraft.world.effect.MobEffect> effects = new ArrayList<>();
        for (MobEffectInstance effect : cbdSchwag.effects(700, false, Line.lowest())) {
            effects.add(effect.getEffect());
        }
        context.assertTrue(effects.contains(MobEffects.POISON) && !effects.contains(MobEffects.HUNGER),
                "CBD schwag gave " + effects + ": the smoke's Poison and none of the THC's Hunger");
        context.succeed();
    }

    /** CBD butter has no strength and gives only what answers to CBD; a mixed sieve takes the dosage. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void cbdButterAndAMixedSieve(GameTestHelper context) {
        ServerLevel world = context.getLevel();

        context.setBlock(TUB, ModBlocks.INFUSER);
        InfuserBlockEntity infuser = ((InfuserBlockEntity) context.getBlockEntity(TUB));
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("Progress", InfuserBlockEntity.fullTime());
        nbt.putBoolean("HaveMilk", true);
        nbt.putInt("BatchUnwashed", 8);
        CompoundTag cbdCounts = new CompoundTag();
        cbdCounts.putInt("cbd_dominant", 8);
        nbt.put("BatchUnwashedChemotypes", cbdCounts);
        Line.load(infuser, nbt);
        Line.equal(context, infuser.strength(), 0, "eight CBD hemp's THC sum");
        Line.equal(context, infuser.cbdStrength(), 8, "eight CBD hemp's CBD sum");
        context.assertTrue(infuser.chemotype() == Chemotype.CBD_DOMINANT, "eight CBD hemp made " + infuser.chemotype() + " butter");

        List<net.minecraft.world.effect.MobEffect> cbd = new ArrayList<>();
        for (EdibleEffects.Dose dose : EdibleEffects.bundle(EdibleBundle.BUILT_IN, 0, 2, Quality.STANDARD, 0)) {
            cbd.add(dose.effect().getEffect());
            Line.equal(context, dose.effect().getAmplifier(), 0, "a CBD edible's " + dose.effect() + " level");
        }
        Line.equal(context, cbd, ImmutableList.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.REGENERATION),
                "a CBD edible's effects, which are Slowness and Regeneration and no high");
        // A THC edible is what it was.
        Line.equal(context, EdibleEffects.bundle(EdibleBundle.BUILT_IN, 3, 0, Quality.CLEAN, 0).size(),
                EdibleEffects.bundle(EdibleBundle.BUILT_IN, 3, Quality.CLEAN, 0).size(), "a THC edible's bundle");

        // Three levels of CBD plant, then four Purple Kush buds to fill it: about half each, balanced.
        context.setBlock(BOX, ModBlocks.SIFTING_BOX.defaultBlockState().setValue(SiftingBoxBlock.LEVEL, 3));
        BlockPos box = context.absolutePos(BOX);
        SiftingBoxBlockEntity.of(world, box).add(Chemotype.CBD_DOMINANT, BudTier.DANK, 3);
        Player player = Line.mockPlayer(context, GameType.SURVIVAL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(box), Direction.UP, box, false);
        ItemStack buds = new ItemStack(ModItems.INDICA_BUDS, 4);
        for (int i = 0; i < 4; i++) {
            Line.useItemOn(world.getBlockState(box), buds, world, player, InteractionHand.MAIN_HAND, hit);
        }
        context.assertTrue(buds.isEmpty(), "the screen refused Purple Kush on a CBD batch: " + buds);
        context.assertTrue(SiftingBoxBlock.chemotypeOf(world, box, world.getBlockState(box)) == Chemotype.BALANCED,
                "half CBD and half THC sifted " + SiftingBoxBlock.chemotypeOf(world, box, world.getBlockState(box)) + ", not balanced");
        context.runAtTickTime(40, () -> {
            Line.equal(context, world.getBlockState(box).getValue(SiftingBoxBlock.LEVEL), SiftingBoxBlock.READY_LEVEL,
                    "the full screen did not settle");
            world.getBlockState(box).use(world, player, InteractionHand.MAIN_HAND, hit);
            List<ItemEntity> kief = world.getEntitiesOfClass(ItemEntity.class, new AABB(box).inflate(2));
            context.assertTrue(kief.size() == 1 && Chemotype.of(kief.get(0).getItem()) == Chemotype.BALANCED,
                    "the balanced batch yielded " + kief.stream().map(ItemEntity::getItem).collect(Collectors.toList()));
            context.succeed();
        });
    }

    private static Holder<Strain> strain(ServerLevel world, net.minecraft.resources.ResourceKey<Strain> key) {
        return DataRegistries.of(world).lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(key);
    }

    private static ItemStack smelt(ServerLevel world, ItemStack input) {
        SimpleContainer recipeInput = new SimpleContainer(input);
        return world.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInput, world)
                .map(recipe -> recipe.assemble(recipeInput))
                .orElse(ItemStack.EMPTY);
    }

    private static ItemStack craft(ServerLevel world, CraftingInput input) {
        return world.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, world)
                .map(recipe -> recipe.assemble(input))
                .orElse(ItemStack.EMPTY);
    }

    private static ItemStack find(Player player, Item item) {
        for (ItemStack stack : player.inventory.items) {
            if (stack.getItem() == item) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static BlockState ripe(Block crop) {
        return Defoliation.unworked(crop.defaultBlockState())
                .setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE);
    }

    private static List<ItemStack> drops(ServerLevel world, Vec3 origin, BlockState state, long seed) {
        LootTable table = world.getServer().getLootTables().get(state.getBlock().getLootTable());
        LootContext.Builder params = new LootContext.Builder(world)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY);
        return Line.roll(table, params, LootContextParamSets.BLOCK, seed);
    }
}
