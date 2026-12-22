package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.InfuserBlock;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.InfusingRecipe;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.screen.custom.InfuserScreenHandler;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;

/**
 * Milk goes into the Infuser in the world, like water into a cauldron — by hand or by dispenser —
 * and the two slots it used to go through are gone.
 *
 * <p>Every failure here is quiet. A pour that eats the bucket looks like a pour. A full tub that
 * swallows the click instead of opening the screen looks like the tub being busy, and a player
 * holding milk could then never look inside it. A dispenser that drops the milk in front of a full
 * tub looks like a dispenser. And a beta world's parked bucket left in a slot nothing can reach any
 * more is simply gone, with nothing on screen to say it ever existed.
 */
public final class InfuserPourGameTest {

    private static final BlockPos TUB = new BlockPos(1, 1, 1);
    /** West of the tub, facing east into it. */
    private static final BlockPos DISPENSER = new BlockPos(0, 1, 1);
    /** Above the dispenser: a redstone block here is the pulse. */
    private static final BlockPos PULSE = new BlockPos(0, 2, 1);

    private static ServerPlayer survivalPlayer(GameTestHelper context) {
        return Players.survival(context);
    }

    /**
     * A real right-click through {@code ServerPlayerGameMode}. Anything more convenient is
     * more forgiving than a player's click — see SiftingBoxGameTest for the bug that taught this.
     */
    private static InteractionResult rightClick(GameTestHelper context, ServerPlayer player, ItemStack held) {
        return Players.click(context, player, TUB, held);
    }

    private static boolean screenOpen(ServerPlayer player) {
        return player.containerMenu instanceof InfuserScreenHandler;
    }

    private static boolean filled(GameTestHelper context) {
        return context.getBlockState(TUB).getValue(InfuserBlock.FILLED);
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void milkIsPouredInByHand(GameTestHelper context) {
        context.setBlock(TUB, ModBlocks.INFUSER);
        ServerPlayer player = survivalPlayer(context);

        // Anything that is not milk opens the screen, exactly as a right-click always has.
        rightClick(context, player, new ItemStack(Items.IRON_PICKAXE));
        context.assertTrue(screenOpen(player), "right-clicking with a pickaxe did not open the screen");
        context.assertValueEqual(player.containerMenu.slots.size(), 5 + 36,
                "the menu should hold the four hemp slots, the preview and the player's 36 — a milk or bucket slot is back");
        player.closeContainer();

        // Milk into an empty tub: poured, the empty handed back, and no screen.
        InteractionResult poured = rightClick(context, player, new ItemStack(Items.MILK_BUCKET));
        context.assertTrue(poured.consumesAction(), "pouring milk was not accepted: " + poured);
        context.assertTrue(filled(context), "pouring milk did not fill the tub");
        context.assertTrue(player.getMainHandItem().is(Items.BUCKET),
                "the empty did not come back: holding " + player.getMainHandItem());
        context.assertFalse(screenOpen(player), "pouring milk opened the screen as well");

        // Milk into a full tub: the bucket is kept and the click falls through to the screen — the
        // lectern's rule. Refusing with a plain PASS would swallow it, and a player holding milk
        // could never look inside a busy tub.
        rightClick(context, player, new ItemStack(Items.MILK_BUCKET));
        context.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET), "a full tub took a second milk");
        context.assertTrue(screenOpen(player),
                "milk on a full tub did not open the screen — the fall-through is swallowing the click");
        player.closeContainer();

        // Hemp milk is milk too, through #hempdustry:milk_buckets.
        context.setBlock(TUB, Blocks.AIR);
        context.setBlock(TUB, ModBlocks.INFUSER);
        rightClick(context, player, new ItemStack(ModItems.HEMP_MILK_BUCKET));
        context.assertTrue(filled(context), "hemp milk did not fill the tub");
        context.assertTrue(player.getMainHandItem().is(Items.BUCKET),
                "hemp milk's empty did not come back: holding " + player.getMainHandItem());

        context.succeed();
    }

    /**
     * A second conversion adds its milk to the tub and changes nothing else: what comes out stays the mod's own
     * recipe's, whatever order the game holds them in, or the first by id where a pack took the mod's away. And a
     * milk with no container, which only such a recipe names, hands back nothing: a bucket for it would be free iron.
     * The two extra recipes are the tests' own data.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public static void anotherRecipesMilkIsPouredWithNoBucketBack(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        Map<String, RecipeHolder<InfusingRecipe>> loaded = new TreeMap<>();
        world.getRecipeManager().getAllRecipesFor(ModRecipes.INFUSING_TYPE)
                .forEach(recipe -> loaded.put(recipe.id().toString(), recipe));
        RecipeHolder<InfusingRecipe> own = loaded.get("hempdustry:infusing");
        RecipeHolder<InfusingRecipe> first = loaded.get("hempdustry-gametest:infusing/a_snowball");
        RecipeHolder<InfusingRecipe> last = loaded.get("hempdustry-gametest:infusing/z_slime_ball");
        context.assertTrue(own != null && first != null && last != null, "the three conversions are not loaded: " + loaded.keySet());
        if (InfusingRecipe.of(world) != own.value()
                || InfusingRecipe.choose(List.of(last, first, own)) != own.value()
                || InfusingRecipe.choose(List.of(own, first, last)) != own.value()) {
            findings.put("the mod's own recipe", "another one took its place");
        }
        if (InfusingRecipe.choose(List.of(last, first)) != first.value()
                || InfusingRecipe.choose(List.of(first, last)) != first.value()) {
            findings.put("without the mod's own recipe", "the first by id does not run the tub");
        }
        if (InfusingRecipe.choose(List.of()) != null) {
            findings.put("no recipe at all", "the tub still runs one");
        }
        for (Item milk : List.of(Items.SNOWBALL, Items.SLIME_BALL, Items.MILK_BUCKET, ModItems.HEMP_MILK_BUCKET)) {
            if (!InfuserBlockEntity.isMilk(world, new ItemStack(milk))) {
                findings.put(milk + " as a milk", "is none, though a recipe loaded names it");
            }
        }
        for (Item milk : List.of(Items.SNOWBALL, Items.SLIME_BALL)) {
            if (!InfuserBlockEntity.emptiedContainer(new ItemStack(milk)).isEmpty()) {
                findings.put(milk + "'s empty", "is " + InfuserBlockEntity.emptiedContainer(new ItemStack(milk)));
            }
        }
        Sweep.report(context, "Another recipe's milk goes into the tub and changes nothing else", findings, Map.of());

        // And by a player's click: one of two taken and no bucket back, then the last one leaves an empty hand.
        context.setBlock(TUB, ModBlocks.INFUSER);
        ServerPlayer player = survivalPlayer(context);
        rightClick(context, player, new ItemStack(Items.SNOWBALL, 2));
        context.assertTrue(filled(context), "a milk with no container was not poured in");
        context.assertValueEqual(player.getMainHandItem().getCount(), 1, "the milks left after one pour of two");
        context.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 0, "the buckets a milk with none gave back");
        context.setBlock(TUB, Blocks.AIR);
        context.setBlock(TUB, ModBlocks.INFUSER);
        rightClick(context, player, new ItemStack(Items.SNOWBALL));
        context.assertTrue(filled(context) && player.getMainHandItem().isEmpty(),
                "the last milk poured left " + player.getMainHandItem());
        context.assertValueEqual(count(context, Items.BUCKET), 0, "the buckets dropped beside the tub");
        context.succeed();
    }

    /**
     * Pours, keeps the empty, refuses a full tub without spitting the milk out, and still drops milk
     * like vanilla when there is no tub in front. One item in the dispenser per pulse, because a
     * dispenser fires a random occupied slot.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void dispenserPoursMilkAndKeepsTheBucket(GameTestHelper context) {
        context.setBlock(TUB, ModBlocks.INFUSER);
        context.setBlock(DISPENSER, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        DispenserBlockEntity dispenser = (DispenserBlockEntity) context.getBlockEntity(DISPENSER);

        dispenser.setItem(0, new ItemStack(Items.MILK_BUCKET));
        context.pulseRedstone(PULSE, 1);

        context.runAtTickTime(10, () -> {
            context.assertTrue(filled(context), "the dispenser did not pour its milk into the tub");
            context.assertTrue(dispenser.getItem(0).is(Items.BUCKET),
                    "the dispenser did not keep the empty: slot 0 holds " + dispenser.getItem(0));

            dispenser.setItem(0, new ItemStack(Items.MILK_BUCKET));
            context.pulseRedstone(PULSE, 1);
        });

        context.runAtTickTime(20, () -> {
            context.assertTrue(dispenser.getItem(0).is(Items.MILK_BUCKET),
                    "a dispenser facing a full tub did not keep its milk: slot 0 holds " + dispenser.getItem(0));
            context.assertValueEqual(count(context, Items.MILK_BUCKET), 0, "milk was dropped in front of a full tub");

            context.setBlock(TUB, Blocks.AIR);
            context.pulseRedstone(PULSE, 1);
        });

        context.runAtTickTime(30, () -> {
            context.assertTrue(dispenser.getItem(0).isEmpty(),
                    "with no tub in front the milk was not dispensed at all: slot 0 holds " + dispenser.getItem(0));
            context.assertValueEqual(count(context, Items.MILK_BUCKET), 1,
                    "with no tub in front the milk was not dropped, as vanilla does");
            context.succeed();
        });
    }

    /**
     * What a 2.0.0-beta save can hold in the two slots that are gone — a milk bucket parked for the
     * next batch and some empties waiting to be collected — comes out of the top of the tub. Set with
     * setItem, which is exactly what reading an old save does to the same array.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void retiredSlotsHandBackTheirItems(GameTestHelper context) {
        context.setBlock(TUB, ModBlocks.INFUSER);
        InfuserBlockEntity infuser = (InfuserBlockEntity) context.getBlockEntity(TUB);
        infuser.setItem(InfuserBlockEntity.RETIRED_MILK_SLOT, new ItemStack(Items.MILK_BUCKET));
        infuser.setItem(InfuserBlockEntity.RETIRED_BUCKET_SLOT, new ItemStack(Items.BUCKET, 3));

        context.runAtTickTime(5, () -> {
            context.assertTrue(infuser.getItem(InfuserBlockEntity.RETIRED_MILK_SLOT).isEmpty(),
                    "the old milk slot still holds " + infuser.getItem(InfuserBlockEntity.RETIRED_MILK_SLOT));
            context.assertTrue(infuser.getItem(InfuserBlockEntity.RETIRED_BUCKET_SLOT).isEmpty(),
                    "the old bucket slot still holds " + infuser.getItem(InfuserBlockEntity.RETIRED_BUCKET_SLOT));
            context.assertValueEqual(count(context, Items.MILK_BUCKET), 1, "the parked milk bucket was not handed back");
            context.assertValueEqual(count(context, Items.BUCKET), 3, "the parked empties were not all handed back");
            context.assertFalse(filled(context), "the parked milk was poured in rather than handed back");
            context.succeed();
        });
    }

    private static int count(GameTestHelper context, Item item) {
        int total = 0;
        for (ItemEntity entity : context.getEntities(EntityType.ITEM)) {
            if (entity.getItem().is(item)) {
                total += entity.getItem().getCount();
            }
        }
        return total;
    }

    /**
     * A pipe pours milk into an empty tub, on either loader, all at once or a little at a time: the tub fills once a
     * whole bucket is in and refuses more, so one milk still buys one cannabutter. Water is no milk.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aPipePoursMilkIntoAnEmptyTub(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos at = context.absolutePos(TUB);
        context.setBlock(TUB, ModBlocks.INFUSER);
        TestPlatform pipe = TestPlatform.INSTANCE;
        context.assertTrue(pipe.insertFluid(world, at, Direction.UP, false, true, 1, false) == 0 && !filled(context),
                "a pipe of water filled the tub");
        int milk = pipe.insertFluid(world, at, Direction.WEST, true, true, 2, false);
        context.assertTrue(milk == 1 && filled(context), "two lookups offering a bucket of milk each took " + milk
                + " and left the tub filled: " + filled(context));
        context.assertTrue(pipe.insertFluid(world, at, Direction.UP, true, true, 1, false) == 0,
                "a full tub took a second milk");
        context.setBlock(TUB, Blocks.AIR);
        context.setBlock(TUB, ModBlocks.INFUSER);
        // A bottle is a third of a bucket on Fabric and a quarter on NeoForge.
        int bottles = pipe.loaderName().equals("fabric") ? 3 : 4;
        for (int bottle = 1; bottle <= bottles; bottle++) {
            int took = pipe.insertFluid(world, at, Direction.UP, true, false, 1, false);
            context.assertTrue(took == 1 && filled(context) == (bottle == bottles), "bottle " + bottle + " of " + bottles
                    + " of milk by a slow pipe: took " + took + ", the tub filled: " + filled(context));
        }
        context.assertTrue(pipe.insertFluid(world, at, Direction.UP, true, false, 1, false) == 0,
                "a tub a slow pipe filled took more milk");
        context.succeed();
    }
}
