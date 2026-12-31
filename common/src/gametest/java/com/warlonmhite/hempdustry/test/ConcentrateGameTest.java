package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.registry.DataRegistries;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.DeviceType;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.recipe.PackingRecipe;
import com.warlonmhite.hempdustry.util.Stacks;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import com.warlonmhite.hempdustry.util.Stacks;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * The two loads that are not "one bud, one dose", asserted against the <b>real</b>
 * {@link PackingRecipe} rather than against the numbers it is supposed to read.
 *
 * <p>That distinction is the whole point. {@code dosePerItem} and {@code maxDose} are constants, and
 * a recipe that quietly ignored either would agree with every constant in the mod and still hand out
 * the wrong thing. Both failures here are silent and both are generous: a rosin that packs as dose 1
 * is a concentrate that does nothing, and a moon rock a pipe accepts is level III out of a device
 * priced for II.
 */
public final class ConcentrateGameTest {

    /**
     * One rosin fills a bong, and fits nothing else.
     *
     * <p><b>Bong-only is not a rule anywhere in the code</b> — it is arithmetic: rosin's
     * {@code dosePerItem} is 3, the cap is on the largest entry, and only the bong's
     * {@code maxDose} is 3. That is exactly the kind of emergent gate that breaks the day somebody
     * "simplifies" the cap back to a total, so it is asserted here rather than assumed.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void oneRosinFillsABong(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        PackingRecipe recipe = new PackingRecipe(new ResourceLocation("hempdustry", "packing"));
        ItemStack rosin = new ItemStack(ModItems.ROSIN);

        CraftingInput one = grid(new ItemStack(ModItems.BONG), rosin);
        context.assertTrue(recipe.matches(one, world),
                "a bong and one rosin is not a packing recipe at all");

        ItemStack packed = recipe.assemble(one);
        SmokeContents load = ModComponents.SMOKE_CONTENTS.getOrDefault(packed, SmokeContents.EMPTY);
        Line.equal(context, 3, load.dose(),
                "one rosin did not pack as dose 3 — dose_per_item is not being read");
        Line.equal(context, 3, load.primaryCount(),
                "the load's level is not III, so the item's name would lie about what it does");
        Line.equal(context, DeviceType.BONG.builtInBowl().hits(),
                ModComponents.CHARGES.getOrDefault(packed, 0), "packing did not load a full bowl");

        // Two rosin is dose 6, over the bong's cap. A dab is THE dose, not a step on a ladder.
        context.assertTrue(!recipe.matches(grid(new ItemStack(ModItems.BONG), rosin, rosin), world),
                "the bong accepted two rosin — that is dose 6, over its own maxDose");

        // A pipe is maxDose 2 and a vaporizer 1. A rolled paper and a wooden bowl have no hot
        // surface to vaporise a concentrate off, and this is what says so.
        context.assertTrue(!recipe.matches(grid(new ItemStack(ModItems.WOODEN_PIPE), rosin), world),
                "a pipe accepted rosin — dose 3 against maxDose 2");
        context.assertTrue(!recipe.matches(grid(new ItemStack(ModItems.VAPORIZER), rosin), world),
                "a vaporizer accepted rosin — dose 3 against maxDose 1");

        // The control: the same devices still pack normally, so the refusals above cannot be a
        // packing recipe that is simply broken.
        context.assertTrue(recipe.matches(
                        grid(new ItemStack(ModItems.WOODEN_PIPE), new ItemStack(buds(world, ModStrains.INDICA))), world),
                "the pipe refused a plain bud, so the refusals above prove nothing");
        context.succeed();
    }

    /**
     * A moon rock is one bowl, and it is the only load in the mod with two entries in it.
     *
     * <p>Four separate ways this goes quiet:
     * <ul>
     *   <li><b>The load not carrying across</b> — a moon rock resolved as a plain bud would pack as
     *       dose 1 and lose the hash entirely.</li>
     *   <li><b>A pipe accepting it</b> — level III out of a device priced for two buds.</li>
     *   <li><b>Sharing the grid with a loose bud</b> — one moon rock <em>is</em> the bowl, so a
     *       moon rock plus a bud is two loads and must be refused. This is the case the
     *       bowl-filling branch exists to get right, and the one a naive "just add the counts"
     *       reading would let through.</li>
     *   <li><b>Two moon rocks</b> — same thing, twice as loudly.</li>
     * </ul>
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void moonRockPacksAsATwoEntryBowl(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        PackingRecipe recipe = new PackingRecipe(new ResourceLocation("hempdustry", "packing"));
        Holder<Strain> indica = strain(world, ModStrains.INDICA);
        Holder<Strain> hashish = strain(world, ModStrains.HASHISH);
        ItemStack moonRock = ModItems.moonRock(indica, hashish);

        CraftingInput one = grid(new ItemStack(ModItems.BONG), moonRock);
        context.assertTrue(recipe.matches(one, world),
                "a bong and one moon rock is not a packing recipe at all");

        ItemStack packed = recipe.assemble(one);
        SmokeContents load = ModComponents.SMOKE_CONTENTS.getOrDefault(packed, SmokeContents.EMPTY);
        Line.equal(context, 2, load.entries().size(),
                "the moon rock's two-entry load did not carry onto the bong");
        Line.equal(context, ModItems.MOON_ROCK_DOSE, load.primaryCount(),
                "the plant is not the primary entry at level III");
        Line.equal(context, ModItems.MOON_ROCK_DOSE + ModItems.MOON_ROCK_HASH_DOSE, load.dose(),
                "the hashish coat did not come along");
        context.assertTrue(load.hashAdditive().isPresent(),
                "the load has no hash additive, so the tooltip would not name the coat");
        context.assertTrue(load.primaryStrain() == indica,
                "the moon rock packed as something other than its own plant strain");
        Line.equal(context, DeviceType.BONG.builtInBowl().hits(),
                ModComponents.CHARGES.getOrDefault(packed, 0), "packing did not load a full bowl");

        // A pipe is maxDose 2 against the plant entry's 3. No rule was written for this; the cap
        // being on the largest entry rather than the total is what does it.
        context.assertTrue(!recipe.matches(grid(new ItemStack(ModItems.WOODEN_PIPE), moonRock), world),
                "a pipe accepted a moon rock — dose 3 against maxDose 2");

        // One moon rock IS the bowl. It may not share the grid with anything else loadable.
        ItemStack bud = new ItemStack(buds(world, ModStrains.INDICA));
        context.assertTrue(!recipe.matches(grid(new ItemStack(ModItems.BONG), moonRock, bud), world),
                "a moon rock and a loose bud packed together — that is two bowls in one");
        context.assertTrue(!recipe.matches(
                        grid(new ItemStack(ModItems.BONG), moonRock, moonRock.copy()), world),
                "two moon rocks packed together");
        // A stack of them packs one, as a stack of buds does: crafting takes one item from a slot,
        // whatever the stack, so the second stays in the grid (2.0.3's rule).
        context.assertTrue(recipe.matches(
                        grid(new ItemStack(ModItems.BONG), Stacks.copyWithCount(moonRock, 2)), world),
                "a stack of two moon rocks refused, though crafting takes only one of them");
        context.succeed();
    }

    /**
     * One rosin coats three: three buds, a rosin and three pinches of coat make three moon rocks, each
     * the load one always was. A rock cannot say which bud went into it, so every rock takes the three
     * buds' band and tier averaged, rounded down. One bud over a whole rosin is no recipe any more, nor
     * are two.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void moonRocksComeThreeToARosin(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Holder<Strain> indica = strain(world, ModStrains.INDICA);
        Holder<Strain> hashish = strain(world, ModStrains.HASHISH);
        ItemStack rosin = new ItemStack(ModItems.ROSIN);
        ItemStack hash = new ItemStack(ModItems.HASHISH);
        ItemStack kief = new ItemStack(ModItems.KIEF);
        // Loose and pressed coats mix in one craft: kief is hashish not pressed yet.
        ItemStack strong = bud(world, BudTier.EPIC, PotencyBand.EXTRA_HIGH);
        ItemStack weak = bud(world, BudTier.MIDS, PotencyBand.LOW);

        ItemStack rocks = craft(world, grid(strong, weak, strong.copy(), rosin, hash, kief, hash.copy()));
        context.assertTrue(rocks.getItem() == ModItems.MOON_ROCK, "three buds, a rosin and three coats made " + rocks);
        Line.equal(context, rocks.getCount(), ModItems.MOON_ROCK_BATCH, "moon rocks from one rosin");
        SmokeContents load = ModComponents.SMOKE_CONTENTS.getOrDefault(rocks, SmokeContents.EMPTY);
        Line.equal(context, load.entries().size(), 2, "a rock's entries: " + load);
        context.assertTrue(load.primaryStrain() == indica, "the rocks carry another strain: " + load);
        Line.equal(context, load.primaryCount(), ModItems.MOON_ROCK_DOSE, "a rock's plant entry");
        Line.equal(context, load.dose(), ModItems.MOON_ROCK_DOSE + ModItems.MOON_ROCK_HASH_DOSE,
                "a rock's coat is one pinch, as it always was");
        context.assertTrue(load.entries().get(1).strain() == hashish, "the coat entry: " + load);
        SmokeContents.Entry plant = load.entries().get(0);
        Line.equal(context, plant.potency(), PotencyBand.HIGH.offset(),
                "each rock's band, Extra-High, Extra-High and Low averaged down (High)");
        Line.equal(context, plant.tier(), BudTier.TOP_SHELF,
                "each rock's tier, Epic, Epic and Mids averaged down (Top Shelf)");

        // The old 1 + 1 + 1, and 2 + 1 + 2, make nothing: the rosin is a batch of three.
        ItemStack bud = new ItemStack(buds(world, ModStrains.INDICA));
        context.assertTrue(craft(world, grid(bud, rosin, hash)).isEmpty(), "one bud took a whole rosin");
        context.assertTrue(craft(world, grid(bud, bud.copy(), rosin, hash, hash.copy())).isEmpty(),
                "two buds took a whole rosin");
        // Three buds want three coats: two leave a rock bare.
        context.assertTrue(craft(world, grid(bud, bud.copy(), bud.copy(), rosin, hash, hash.copy())).isEmpty(),
                "three buds over one rosin with two coats made something");
        context.succeed();
    }

    /**
     * Each moon rock of a craft takes its three buds' tier and band averaged and rounded down, and its coat
     * the three coats' tier the same way, never above the rosin they share; charas counts as Dank. Rounding
     * down never makes a step the buds did not have (Dank, Top Shelf, Top Shelf is Dank, not Top Shelf), and the
     * order the pieces lie in changes nothing.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void moonRocksAverageTheirBudsAndCoats(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        ItemStack dankRosin = new ItemStack(ModItems.ROSIN);
        ItemStack epicRosin = Tiers.stamp(new ItemStack(ModItems.ROSIN), BudTier.EPIC);
        ItemStack[] plainCoats = {new ItemStack(ModItems.HASHISH), new ItemStack(ModItems.HASHISH), new ItemStack(ModItems.HASHISH)};
        Object[][] tierRows = {
                {BudTier.EPIC, BudTier.EPIC, BudTier.MIDS, BudTier.TOP_SHELF},
                {BudTier.MIDS, BudTier.EPIC, BudTier.EPIC, BudTier.TOP_SHELF},
                {BudTier.EPIC, BudTier.MIDS, BudTier.MIDS, BudTier.DANK},
                {BudTier.TOP_SHELF, BudTier.DANK, BudTier.DANK, BudTier.DANK},
                {BudTier.DANK, BudTier.TOP_SHELF, BudTier.TOP_SHELF, BudTier.DANK},
        };
        for (Object[] row : tierRows) {
            SmokeContents load = moonRocks(context, world, dankRosin, plainCoats,
                    bud(world, (BudTier) row[0], PotencyBand.MID), bud(world, (BudTier) row[1], PotencyBand.MID),
                    bud(world, (BudTier) row[2], PotencyBand.MID));
            Line.equal(context, load.entries().get(0).tier(), (BudTier) row[3],
                    "a rock's tier from " + row[0] + ", " + row[1] + ", " + row[2]);
        }
        Object[][] bandRows = {
                {PotencyBand.EXTRA_HIGH, PotencyBand.EXTRA_HIGH, PotencyBand.LOW, PotencyBand.HIGH},
                {PotencyBand.LOW, PotencyBand.MID, PotencyBand.MID, PotencyBand.LOW},
                {PotencyBand.HIGH, PotencyBand.MID, PotencyBand.MID, PotencyBand.MID},
                {PotencyBand.MID, PotencyBand.HIGH, PotencyBand.HIGH, PotencyBand.MID},
        };
        for (Object[] row : bandRows) {
            SmokeContents load = moonRocks(context, world, dankRosin, plainCoats,
                    bud(world, BudTier.DANK, (PotencyBand) row[0]), bud(world, BudTier.DANK, (PotencyBand) row[1]),
                    bud(world, BudTier.DANK, (PotencyBand) row[2]));
            Line.equal(context, load.entries().get(0).potency(), ((PotencyBand) row[3]).offset(),
                    "a rock's band from " + row[0] + ", " + row[1] + ", " + row[2]);
        }

        ItemStack[] epicEpicMids = {Tiers.stamp(new ItemStack(ModItems.HASHISH), BudTier.EPIC),
                Tiers.stamp(new ItemStack(ModItems.KIEF), BudTier.MIDS), Tiers.stamp(new ItemStack(ModItems.HASHISH), BudTier.EPIC)};
        ItemStack plain = new ItemStack(buds(world, ModStrains.INDICA));
        Line.equal(context, moonRocks(context, world, epicRosin, epicEpicMids, plain, plain.copy(), plain.copy())
                .entries().get(1).tier(), BudTier.TOP_SHELF, "coats Epic, Mids, Epic under an Epic rosin");
        Line.equal(context, moonRocks(context, world, dankRosin, epicEpicMids, plain, plain.copy(), plain.copy())
                .entries().get(1).tier(), BudTier.DANK, "coats Epic, Mids, Epic under a Dank rosin");
        ItemStack[] charas = {new ItemStack(ModItems.CHARAS), new ItemStack(ModItems.CHARAS), new ItemStack(ModItems.CHARAS)};
        Line.equal(context, moonRocks(context, world, epicRosin, charas, plain, plain.copy(), plain.copy())
                .entries().get(1).tier(), BudTier.DANK, "charas under an Epic rosin counts as Dank");
        context.succeed();
    }

    /** The load of the moon rocks three {@code buds}, {@code rosin} and three {@code coats} make, asserting three are made. */
    private static SmokeContents moonRocks(GameTestHelper context, ServerLevel world, ItemStack rosin, ItemStack[] coats,
                                           ItemStack... buds) {
        List<ItemStack> slots = new ArrayList<>(Arrays.asList(buds));
        slots.add(rosin.copy());
        for (ItemStack coat : coats) {
            slots.add(coat.copy());
        }
        ItemStack rocks = craft(world, grid(slots.toArray(new ItemStack[0])));
        context.assertTrue(rocks.getItem() == ModItems.MOON_ROCK && rocks.getCount() == ModItems.MOON_ROCK_BATCH,
                "three buds, a rosin and three coats made " + rocks + " from " + slots);
        return ModComponents.SMOKE_CONTENTS.getOrDefault(rocks, SmokeContents.EMPTY);
    }

    private static ItemStack bud(ServerLevel world, BudTier tier, PotencyBand band) {
        return Tiers.stamp(Bands.stamp(new ItemStack(buds(world, ModStrains.INDICA)), band), tier);
    }

    private static ItemStack craft(ServerLevel world, CraftingInput input) {
        return world.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, world)
                .map(recipe -> recipe.assemble(input))
                .orElse(ItemStack.EMPTY);
    }

    private static Holder<Strain> strain(ServerLevel world,
                                                net.minecraft.resources.ResourceKey<Strain> key) {
        return DataRegistries.of(world).lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(key);
    }

    private static net.minecraft.world.item.Item buds(ServerLevel world,
                                                net.minecraft.resources.ResourceKey<Strain> key) {
        return strain(world, key).value().buds();
    }

    /** A 3x3 grid holding these stacks, as the crafting table would present them. */
    private static CraftingInput grid(ItemStack... stacks) {
        List<ItemStack> slots = new ArrayList<>(Arrays.asList(stacks));
        while (slots.size() < 9) {
            slots.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, slots);
    }
}
