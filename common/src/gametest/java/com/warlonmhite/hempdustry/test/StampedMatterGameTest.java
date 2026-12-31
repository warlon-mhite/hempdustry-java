package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.Unpooled;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.warlonmhite.hempdustry.balance.EdibleBundle;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.ChemotypeBlocks;
import com.warlonmhite.hempdustry.block.custom.HempLeavesBlock;
import com.warlonmhite.hempdustry.block.custom.SpaceCakeBlock;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.config.EffectPolicy;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.EdibleEffects;
import com.warlonmhite.hempdustry.item.custom.EdibleScheduler;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.recipe.StampedSmeltingRecipe;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.util.BlockFlags;
import com.warlonmhite.hempdustry.util.Stacks;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;

/**
 * Stamped matter in the corners: a default named explicitly stacks with a plain item, a stamped block
 * picks as it is, bhang turns away what the oven does, every bud scorches by a recipe whose own result
 * is right, a Space Cake carries both tiers its butter gave, and the oven's comparator reads what a 2.1
 * oven would.
 */
public final class StampedMatterGameTest {

    private static final BlockPos FLOOR = new BlockPos(1, 1, 1);
    private static final BlockPos SPOT = FLOOR.above();

    /**
     * A stack naming the default chemotype or band ({@code /give}, a datapack's {@code set_nbt}, another
     * mod's copy) reads as the plain one, and every way the mod writes the default writes nothing. With no
     * item prototypes here such a stack keeps its tag, so it reads the same but stacks only with its like.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aDefaultNeverCostsASlot(GameTestHelper context) {
        HolderLookup.Provider registries = DataRegistries.of(context.getLevel());
        // From the saved form, as /give and every save read a stack.
        for (Item item : ImmutableList.of(ModItems.HEMP_LEAF, ModItems.SCHWAG, ModItems.DECARBOXYLATED_HEMP, ModItems.SCORCHED_HEMP,
                ModItems.HASHISH, ModItems.ROSIN, ModItems.CANNABUTTER, ModItems.SPACE_COOKIE)) {
            ItemStack named = stack("{id: \"" + net.minecraft.core.Registry.ITEM.getKey(item)
                    + "\", Count: 1b, tag: {\"hempdustry:chemotype\": \"thc_dominant\"}}");
            context.assertTrue(Chemotype.of(named) == Chemotype.THC_DOMINANT,
                    "a " + item + " naming THC-dominant reads " + named.getTag());
        }
        for (Item item : ImmutableList.of(ModItems.HEMP_LEAF, ModItems.INDICA_BUDS, ModItems.ENDER_HAZE_BUDS)) {
            ItemStack named = stack("{id: \"" + net.minecraft.core.Registry.ITEM.getKey(item)
                    + "\", Count: 1b, tag: {\"hempdustry:potency_band\": \"mid\"}}");
            context.assertTrue(PotencyBand.of(named) == PotencyBand.MID,
                    "a " + item + " naming mid reads " + named.getTag());
        }
        // The default stamped on a plain stack. (A raw component set writes the tag here: with no
        // prototype there is nothing to fold the default into, so the mod writes through stamp.)
        ItemStack set = Chemotypes.stamp(new ItemStack(ModItems.KIEF), Chemotype.THC_DOMINANT);
        context.assertTrue(!set.hasTag(), "kief set to THC-dominant carries " + set.getTag());

        // Stamped one way and back: nothing left behind, not even an empty tag.
        ItemStack leaf = Bands.stamp(Chemotypes.stamp(new ItemStack(ModItems.HEMP_LEAF), Chemotype.CBD_DOMINANT), PotencyBand.HIGH);
        Chemotypes.stamp(leaf, Chemotype.THC_DOMINANT);
        Bands.stamp(leaf, PotencyBand.MID);
        context.assertTrue(!leaf.hasTag(), "a leaf stamped and unstamped carries " + leaf.getTag());
        ItemStack bud = Bands.stamp(Bands.stamp(new ItemStack(ModItems.INDICA_BUDS), PotencyBand.HIGH), PotencyBand.MID);
        context.assertTrue(!bud.hasTag(), "a bud banded and unbanded carries " + bud.getTag());
        // An item that never carries a band still writes nothing for mid.
        ItemStack decarb = Bands.stamp(new ItemStack(ModItems.DECARBOXYLATED_HEMP), PotencyBand.MID);
        context.assertTrue(!decarb.hasTag(), "mid on decarboxylated hemp wrote " + decarb.getTag());
        // A bud and a seed never carry a chemotype: their strain is their chemotype.
        context.assertTrue(!ModComponents.CHEMOTYPE.has(new ItemStack(ModItems.BELDIA_BUDS))
                        && !ModComponents.CHEMOTYPE.has(new ItemStack(ModItems.BELDIA_SEEDS)),
                "a Beldía bud or seed carries a chemotype of its own");
        context.assertTrue(Chemotype.ofMatter(new ItemStack(ModItems.BELDIA_BUDS), registries) == Chemotype.BALANCED,
                "a Beldía bud no longer reads its strain");

        // A packet carries the stack's tag here, so a bad value is a bad tag entry: it reads the
        // default rather than throwing.
        ItemStack bad = stack(
                "{id: \"hempdustry:hemp_leaf\", Count: 1b, tag: {\"hempdustry:chemotype\": \"nope\", \"hempdustry:potency_band\": 99}}");
        context.assertTrue(Chemotype.of(bad) == Chemotype.THC_DOMINANT, "an unknown chemotype read " + Chemotype.of(bad));
        context.assertTrue(PotencyBand.of(bad) == PotencyBand.MID, "an unknown band read " + PotencyBand.of(bad));
        context.succeed();
    }

    /** A creative pick-block hands back the block of the chemotype and mark it is. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aStampedBlockPicksAsItIs(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(SPOT);
        pick(context, ModBlocks.HEMP_LEAVES.defaultBlockState().setValue(ChemotypeBlocks.CHEMOTYPE, Chemotype.CBD_DOMINANT)
                .setValue(HempLeavesBlock.HIGH_POTENCY, true), Chemotype.CBD_DOMINANT, PotencyBand.HIGH);
        pick(context, ModBlocks.HASHISH_BAR.defaultBlockState().setValue(ChemotypeBlocks.CHEMOTYPE, Chemotype.BALANCED),
                Chemotype.BALANCED, PotencyBand.MID);
        pick(context, ModBlocks.CHARAS_BALL.defaultBlockState().setValue(ChemotypeBlocks.CHEMOTYPE, Chemotype.CBD_DOMINANT),
                Chemotype.CBD_DOMINANT, PotencyBand.MID);
        // A plain block picks the stack 2.1 picked.
        world.setBlock(pos, ModBlocks.HEMP_LEAVES.defaultBlockState(), BlockFlags.UPDATE_CLIENTS);
        ItemStack plain = world.getBlockState(pos).getBlock().getCloneItemStack(world, pos, world.getBlockState(pos));
        context.assertTrue(Stacks.isSameItemSameTags(plain, new ItemStack(ModBlocks.HEMP_LEAVES)),
                "a plain Block of Hemp Leaves picked " + plain.getTag());
        context.succeed();
    }

    private static void pick(GameTestHelper context, BlockState state, Chemotype chemotype, PotencyBand mark) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(SPOT);
        world.setBlock(pos, state, BlockFlags.UPDATE_CLIENTS);
        ItemStack picked = world.getBlockState(pos).getBlock().getCloneItemStack(world, pos, world.getBlockState(pos));
        context.assertTrue(picked.getItem() == state.getBlock().asItem() && ChemotypeBlocks.ofBlockItem(picked) == chemotype
                        && HempLeavesBlock.markOfBlockItem(picked) == mark,
                state + " picked " + picked + " " + picked.getTag());
    }

    /** Bhang, the third door into an edible, turns away the two chemotypes the oven and the Infuser do. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void bhangRefusesHempWithoutThcOrCbd(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        for (Chemotype chemotype : Chemotype.values()) {
            ItemStack hemp = Chemotypes.stamp(new ItemStack(ModItems.DECARBOXYLATED_HEMP), chemotype);
            CraftingInput grid = CraftingInput.of(2, 2, ImmutableList.of(hemp, hemp.copy(), new ItemStack(Items.MILK_BUCKET),
                    new ItemStack(Items.SUGAR)));
            ItemStack bhang = world.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, world)
                    .map(recipe -> recipe.assemble(grid)).orElse(ItemStack.EMPTY);
            context.assertTrue((bhang.getItem() == ModItems.BHANG_BUCKET) == Chemotypes.infusable(chemotype),
                    "two " + chemotype + " decarboxylated hemp and milk made " + bhang);
        }
        context.succeed();
    }

    /**
     * Every bud chars by a recipe of its own whose written result already carries its strain's
     * chemotype, so a machine that copies the result instead of assembling it makes the same thing.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyBudScorchesByItsOwnRecipe(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        int seen = 0;
        for (var strain : Strain.all(DataRegistries.of(world))) {
            if (!strain.value().wildFlower().isPresent()) {
                continue;
            }
            ItemStack bud = new ItemStack(strain.value().buds());
            SimpleContainer input = new SimpleContainer(bud);
            SmeltingRecipe recipe = world.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, world).orElse(null);
            context.assertTrue(recipe instanceof StampedSmeltingRecipe,
                    "no stamped smelting recipe for " + bud + ": " + recipe);
            StampedSmeltingRecipe smelting = (StampedSmeltingRecipe) recipe;
            context.assertTrue(smelting.getIngredients().get(0).getItems().length == 1,
                    recipe.getId() + " takes more than its own bud, so its result cannot say its chemotype");
            ItemStack copied = smelting.template();
            context.assertTrue(copied.getItem() == ModItems.SCORCHED_HEMP && Chemotype.of(copied) == strain.value().traits().chemotype(),
                    recipe.getId() + "'s own result is " + Chemotype.of(copied) + " scorched hemp, the bud is "
                            + strain.value().traits().chemotype());
            context.assertTrue(Stacks.isSameItemSameTags(copied, smelting.assemble(input)),
                    recipe.getId() + "'s assembled result differs from its own");
            seen++;
        }
        context.assertTrue(seen >= 7, "saw only " + seen + " bud strains");
        context.succeed();
    }

    /**
     * A leaf and a schwag of every chemotype char by the one furnace recipe of their chemotype, whose
     * written result already carries it, so a machine of another mod that copies a recipe's result instead
     * of assembling it (Mekanism's smelter, Create's fan) makes CBD scorched hemp of a CBD leaf. The
     * THC-dominant one keeps 2.1's id. A client and a recipe viewer get the recipe off the wire and still
     * take its own chemotype alone; and the ingredient a file writes the loader's way is the same rule.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyLeafScorchesByItsChemotypesRecipe(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        for (Item matter : new Item[]{ModItems.HEMP_LEAF, ModItems.SCHWAG}) {
            for (Chemotype chemotype : Chemotype.values()) {
                SimpleContainer input = new SimpleContainer(Chemotypes.stamp(new ItemStack(matter), chemotype));
                List<SmeltingRecipe> taking = new ArrayList<>();
                for (Recipe<?> recipe : world.getServer().getRecipeManager().getRecipes()) {
                    if (recipe instanceof SmeltingRecipe cooking && cooking.matches(input, world)) {
                        taking.add(cooking);
                    }
                }
                context.assertTrue(taking.size() == 1, "a " + chemotype + " " + matter + " smelts by " + taking.size()
                        + " recipes: " + taking.stream().map(SmeltingRecipe::getId).collect(Collectors.toList()));
                context.assertTrue(taking.get(0) instanceof StampedSmeltingRecipe,
                        taking.get(0).getId() + " is no stamped smelting recipe");
                StampedSmeltingRecipe smelting = (StampedSmeltingRecipe) taking.get(0);
                String id = smelting.getId().getPath();
                Line.equal(context, id, chemotype == Chemotype.THC_DOMINANT ? "scorched_hemp"
                        : "scorched_hemp_" + chemotype.getSerializedName(), "the recipe a " + chemotype + " " + matter + " smelts by");
                ItemStack copied = smelting.template();
                context.assertTrue(copied.getItem() == ModItems.SCORCHED_HEMP && Chemotype.of(copied) == chemotype,
                        id + "'s own result is " + Chemotype.of(copied) + " scorched hemp, for a " + chemotype + " " + matter);
                context.assertTrue(ItemStack.matches(copied, smelting.assemble(input)),
                        id + "'s assembled result differs from its own");

                // Off the wire, and written as an ingredient with both loaders' keys, it takes its own and no other.
                FriendlyByteBuf wire = new FriendlyByteBuf(Unpooled.buffer());
                ModRecipes.STAMPED_SMELTING.toNetwork(wire, smelting);
                StampedSmeltingRecipe sent = ModRecipes.STAMPED_SMELTING.fromNetwork(smelting.getId(), wire);
                Line.equal(context, sent.chemotype(), Optional.of(chemotype), id + "'s chemotype, sent to a client");
                context.assertTrue(ItemStack.matches(sent.template(), copied), id + " lost its result's stamp on the wire");
                JsonObject json = new JsonObject();
                json.addProperty("type", ChemotypeIngredient.ID.toString());
                json.addProperty("fabric:type", ChemotypeIngredient.ID.toString());
                new ChemotypeIngredient(ImmutableList.of(matter), chemotype).write(json);
                Ingredient written = Ingredient.fromJson(json);
                for (Ingredient ingredient : ImmutableList.of(sent.getIngredients().get(0), written, Ingredient.fromJson(written.toJson()))) {
                    for (Chemotype other : Chemotype.values()) {
                        context.assertTrue(ingredient.test(Chemotypes.stamp(new ItemStack(matter), other)) == (other == chemotype),
                                id + (ingredient == written ? ", as a file writes its ingredient, " : ", sent or written back, ")
                                        + (other == chemotype ? "refuses" : "takes") + " a " + other + " " + matter);
                    }
                }
            }
        }
        context.succeed();
    }

    /**
     * One butter, one answer: a cake keeps both tiers its butter gave, and a bite queues what a cookie
     * of the same butter does.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theSpaceCakeCarriesBothTiers(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        context.setBlock(FLOOR, net.minecraft.world.level.block.Blocks.STONE);
        int[][] tiers = {{2, 0}, {1, 3}, {0, 2}, {3, 3}};
        for (int[] pair : tiers) {
            ServerPlayer player = Players.survival(context);
            ItemStack cake = new ItemStack(ModBlocks.SPACE_CAKE);
            if (pair[0] > 0) {
                ModComponents.POTENCY.set(cake, pair[0]);
            }
            if (pair[1] > 0) {
                ModComponents.CBD_POTENCY.set(cake, pair[1]);
            }
            ModComponents.QUALITY.set(cake, Quality.CLEAN);
            BlockPos floor = context.absolutePos(FLOOR);
            BlockPos pos = floor.above();
            world.removeBlock(pos, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, cake);
            cake.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
            BlockState placed = world.getBlockState(pos);
            context.assertTrue(placed.is(ModBlocks.SPACE_CAKE) && placed.getValue(SpaceCakeBlock.POTENCY) == pair[0]
                            && placed.getValue(SpaceCakeBlock.CBD_POTENCY) == pair[1],
                    "a cake of THC " + pair[0] + " and CBD " + pair[1] + " placed as " + placed);
            player.getFoodData().setFoodLevel(10);
            placed.use(world, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            List<MobEffectInstance> bitten = new ArrayList<>();
            for (EdibleScheduler.Pending pending : EdibleScheduler.pending(player)) {
                bitten.add(pending.effect());
            }
            List<MobEffectInstance> cookie = new ArrayList<>();
            for (EdibleEffects.Dose dose : EdibleEffects.bundle(EdibleBundle.of(DataRegistries.of(world)), pair[0], pair[1], Quality.CLEAN, 0)) {
                cookie.add(dose.effect());
            }
            // Through the policy every edible's doses pass on their way to the queue (the buff cap).
            cookie = EffectPolicy.filterKeepingDuration(cookie);
            Line.equal(context, describe(bitten), describe(cookie),
                    "a bite of a cake of THC " + pair[0] + " and CBD " + pair[1] + " against a cookie of the same butter");
        }
        context.succeed();
    }

    /** A stack read from its saved form, as {@code /give}, a save or another mod's copy hands one over. */
    private static ItemStack stack(String snbt) {
        try {
            return ItemStack.of(TagParser.parseTag(snbt));
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<String> describe(List<MobEffectInstance> effects) {
        List<String> out = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            out.add(net.minecraft.core.Registry.MOB_EFFECT.getKey(effect.getEffect()) + " " + effect.getAmplifier() + " " + effect.getDuration());
        }
        out.sort(String::compareTo);
        return out;
    }

    /**
     * The oven's comparator reads a 2.1-shaped oven: the fuel, three trays and the three outputs pooled
     * as one slot, through vanilla's formula, so every load a 2.1 oven held gives 2.1's signal.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theOvensComparatorReadsA21Oven(GameTestHelper context) {
        context.setBlock(SPOT, ModBlocks.DECARBOXYLATOR);
        DecarboxylatorBlockEntity oven = ((DecarboxylatorBlockEntity) context.getBlockEntity(SPOT));
        int[][] loads = {
                // fuel, tray 1, tray 2, tray 3, output 1, output 2, output 3
                {0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 32, 0, 0},
                {0, 0, 0, 0, 64, 0, 0},
                {0, 0, 0, 0, 0, 0, 1},
                {16, 8, 8, 8, 20, 20, 20},
                {0, 0, 0, 0, 64, 64, 64},
                {64, 64, 64, 64, 64, 64, 64},
        };
        int[] expected = {0, 2, 3, 1, -1, 3, 15};
        for (int i = 0; i < loads.length; i++) {
            int[] load = loads[i];
            oven.setItem(DecarboxylatorBlockEntity.FUEL_SLOT, count(Items.COAL, load[0]));
            for (int tray = 0; tray < DecarboxylatorBlockEntity.TRAY_COUNT; tray++) {
                oven.setItem(DecarboxylatorBlockEntity.FIRST_TRAY_SLOT + tray, count(ModItems.HEMP_LEAF, load[1 + tray]));
                oven.setItem(DecarboxylatorBlockEntity.OUTPUT_SLOTS[tray], count(ModItems.DECARBOXYLATED_HEMP, load[4 + tray]));
            }
            // What a 2.1 oven would hold: the same fuel and trays, the outputs in its one output slot.
            Container old = new SimpleContainer(5);
            old.setItem(0, count(Items.COAL, load[0]));
            for (int tray = 0; tray < 3; tray++) {
                old.setItem(1 + tray, count(ModItems.HEMP_LEAF, load[1 + tray]));
            }
            old.setItem(4, count(ModItems.DECARBOXYLATED_HEMP, Math.min(64, load[4] + load[5] + load[6])));
            int signal = context.getLevel().getBlockState(context.absolutePos(SPOT))
                    .getAnalogOutputSignal(context.getLevel(), context.absolutePos(SPOT));
            Line.equal(context, signal, AbstractContainerMenu.getRedstoneSignalFromContainer(old),
                    "the comparator on load " + i + " against a 2.1 oven holding it");
            if (expected[i] >= 0) {
                Line.equal(context, signal, expected[i], "the comparator on load " + i);
            }
        }
        context.succeed();
    }

    private static ItemStack count(Item item, int count) {
        return count <= 0 ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    private StampedMatterGameTest() {
    }
}
