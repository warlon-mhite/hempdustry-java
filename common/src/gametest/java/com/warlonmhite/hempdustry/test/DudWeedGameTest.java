package com.warlonmhite.hempdustry.test;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.storage.loot.LootTables;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import net.minecraft.world.level.GameType;
import com.warlonmhite.hempdustry.strain.internal.Dosing;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.item.ItemEntity;
import java.util.ArrayList;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.GrowLight;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.custom.Mildew;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.TriplePlantSegment;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.DeviceType;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.strain.Terpene;
import com.warlonmhite.hempdustry.util.ModTags;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.warlonmhite.hempdustry.registry.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.world.level.storage.loot.LootContext;

/**
 * Dud Weed, the cannabinoid-free plant: Purple Kush's body on farmland, the seed crop's harvest, a
 * smoke with nothing in it, found as a sport of ripe Industrial Hemp and in shipwrecks, and a joke
 * advancement for smoking it anyway. Each guard fails quietly: a seed that went down on grass, a
 * harvest one leaf too generous, a Hunger from a plant with no THC, an oven that bakes it into butter
 * that does nothing, a sport that never fires or fires under Fortune, its seeds in every meadow, a
 * potency line that contradicts the chemotype above it.
 */
public final class DudWeedGameTest {
    private static final BlockPos SOIL = new BlockPos(2, 1, 2);
    private static final BlockPos CROP = SOIL.above();
    private static final long SEED_SOURCE = 0xD0D5EEDL;

    /** Farmland and a bed take its seed, grass and dirt do not; it keeps the light and mildew records. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void dudWeedPlantsOnFarmland(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos soil = context.absolutePos(SOIL);
        BlockPos crop = context.absolutePos(CROP);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                context.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                context.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        context.setBlock(SOIL.east(2), Blocks.WATER);

        ServerPlayer player = Players.survival(context);
        ItemStack seeds = new ItemStack(ModItems.DUD_WEED_SEEDS, 8);
        for (Block ok : new Block[]{Blocks.FARMLAND, ModBlocks.GROW_POT, ModBlocks.HYDRO_TRAY}) {
            context.setBlock(SOIL, ok);
            int before = seeds.getCount();
            plant(player, world, soil, seeds);
            context.assertTrue(world.getBlockState(crop).is(ModBlocks.DUD_WEED_CROP), "a seed would not go down on " + ok);
            Line.equal(context, seeds.getCount(), before - 1, "seeds left after planting on " + ok);
            context.setBlock(CROP, Blocks.AIR);
        }
        for (Block no : new Block[]{Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.PODZOL, Blocks.SAND}) {
            context.setBlock(SOIL, no);
            int before = seeds.getCount();
            plant(player, world, soil, seeds);
            context.assertTrue(!world.getBlockState(crop).is(ModBlocks.DUD_WEED_CROP), "a seed went down on " + no);
            Line.equal(context, seeds.getCount(), before, "seeds left after " + no + " refused one");
        }

        BlockState seedling = ModBlocks.DUD_WEED_CROP.defaultBlockState();
        context.assertTrue(seedling.hasProperty(GrowLight.PROPERTY),
                "Dud Weed keeps no light record, so its light gene would mean nothing");
        context.assertTrue(ModBlocks.DUD_WEED_CROP instanceof Mildew.Host host && host.catchesMildew(),
                "Dud Weed does not catch Powdery Mildew, so its mildew gene would mean nothing");

        // No wild plant: the strain's "flower" is its own crop, which nothing generates.
        Strain dud = strain(world, ModStrains.DUD_WEED).value();
        context.assertTrue(dud.wildFlower().filter(f -> f == ModBlocks.DUD_WEED_CROP).isPresent(),
                "Dud Weed's wild flower is " + dud.wildFlower());
        context.assertTrue(world.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY).keySet().stream()
                        .noneMatch(id -> id.getPath().contains("dud_weed")),
                "a feature grows Dud Weed wild");
        context.succeed();
    }

    /**
     * The seed crop's harvest: 2 buds, 5 seeds, 3 leaves, 2 stems untouched; worked all three ways, 4
     * buds and no leaves, as many leaves in all as untouched. Each count is a base plus Fortune's
     * binomial, which rolls even with no Fortune (vanilla's wheat-seed rule: n = level + extra), so
     * over many harvests the least is the base and the most the base plus the extra. Purple Kush
     * beside it keeps its 3 seeds and 5 leaves.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void dudWeedHarvestsSeeds(GameTestHelper context) {
        // Grown in the sun: a lit record adds the light ladder's buds on top.
        BlockState ripe = Defoliation.unworked(ModBlocks.DUD_WEED_CROP.defaultBlockState()
                .setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER).setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE))
                .setValue(GrowLight.PROPERTY, GrowLight.NATURAL);
        context.setBlock(SOIL, Blocks.FARMLAND);
        // {buds and schwag, seeds, leaves, stems}: base, extra
        expectRange(context, "an untouched Dud Weed", ripe, new int[][]{{2, 2}, {5, 3}, {3, 3}, {2, 3}});
        BlockState worked = ripe.setValue(Defoliation.TRIMMED_EARLY, true).setValue(Defoliation.TRIMMED_LATE, true)
                .setValue(Defoliation.RUBBED, true);
        // Its leaves' base is 0: the three it gave while growing came back off its harvest, or it hands
        // a free one over.
        expectRange(context, "a Dud Weed trimmed twice and rubbed", worked, new int[][]{{4, 2}, {5, 3}, {0, 3}, {2, 3}});
        BlockState kush = Defoliation.unworked(ModBlocks.INDICA_CROP.defaultBlockState()
                .setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER).setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE))
                .setValue(GrowLight.PROPERTY, GrowLight.NATURAL);
        expectRange(context, "an untouched Purple Kush", kush, new int[][]{{2, 2}, {3, 3}, {5, 3}, {2, 3}});
        context.succeed();
    }

    private static void expectRange(GameTestHelper context, String what, BlockState state, int[][] want) {
        String[] names = {"buds", "seeds", "leaves", "stems"};
        int[] least = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] most = new int[4];
        Random seeds = new Random(SEED_SOURCE);
        for (int i = 0; i < 400; i++) {
            int[] got = harvest(context, state, seeds.nextLong(), 0);
            int[] four = {got[0] + got[4], got[1], got[2], got[3]};
            for (int k = 0; k < 4; k++) {
                least[k] = Math.min(least[k], four[k]);
                most[k] = Math.max(most[k], four[k]);
            }
        }
        for (int k = 0; k < 4; k++) {
            context.assertTrue(least[k] == want[k][0] && most[k] > want[k][0] && most[k] <= want[k][0] + want[k][1],
                    what + "'s " + names[k] + " ran " + least[k] + ".." + most[k] + " over 400 harvests, expected "
                            + want[k][0] + " plus up to " + want[k][1]);
        }
    }

    /**
     * Type V in play: a bowl of it is THC dose 0 and grants nothing, the oven refuses its bud and no
     * oven page exists for it, its kief presses into stamped hash that smokes at dose 0, and its
     * schwag keeps Poison and loses Hunger.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void dudWeedSmokesNothing(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Holder<Strain> dud = strain(world, ModStrains.DUD_WEED);
        context.assertTrue(dud.value().traits().chemotype() == Chemotype.CANNABINOID_FREE, "Dud Weed is not cannabinoid-free");
        Line.equal(context, dud.value().traits().terpene(), Optional.of(Terpene.HUMULENE), "Dud Weed's terpene");
        Line.equal(context, dud.value().traits().potency(), Bands.odds(60, 40, 0, 0), "Dud Weed's potency odds");
        Line.equal(context, Dosing.thcDose(SmokeContents.of(dud, 3)), 0, "a bong of Dud Weed's THC dose");

        ServerPlayer smoker = Players.survival(context);
        // The harsh smoke's Nausea is every smoke's, Dud Weed's too: the device rolls it on each hit, whatever the
        // dose (Nausea I for seven seconds). Nothing else may come of a hit, and that roll is not this test's to pin.
        for (int hit = 0; hit < 20; hit++) {
            smoke(smoker, world, dud);
        }
        context.assertTrue(smoker.getActiveEffects().stream().allMatch(effect -> effect.getEffect() == MobEffects.CONFUSION
                        && effect.getAmplifier() == 0 && effect.getDuration() <= 140),
                "twenty Dud Weed hits gave " + smoker.getActiveEffects() + ", more than the harsh smoke's Nausea");

        ItemStack bud = new ItemStack(ModItems.DUD_WEED_BUDS);
        context.assertTrue(Chemotype.ofMatter(bud, DataRegistries.of(world)) == Chemotype.CANNABINOID_FREE,
                "a Dud Weed bud reads " + Chemotype.ofMatter(bud, DataRegistries.of(world)) + " to a machine");
        context.assertTrue(DecarboxylatorBlockEntity.resultFor(world, bud).isEmpty(), "the oven baked a Dud Weed bud");
        context.assertTrue(world.getRecipeManager().getAllRecipesFor(ModRecipes.DECARBOXYLATING_TYPE).stream()
                        .noneMatch(recipe -> recipe.ingredient().test(bud)),
                "an oven recipe takes Dud Weed buds, a page in a viewer that the oven refuses");
        context.assertTrue(world.getRecipeManager().getRecipeFor(ModRecipes.DECARBOXYLATING_TYPE, new SimpleContainer(
                        new ItemStack(ModItems.INDICA_BUDS)), world).isPresent(), "the control, Purple Kush, has no oven recipe");
        Line.equal(context, Dosing.thcDose(Dosing.load(strain(world, ModStrains.HASHISH), 2, Chemotype.CANNABINOID_FREE)), 0,
                "cannabinoid-free hash's THC dose");

        // Hash or scorched hemp stamped cannabinoid-free has none of its strain's own effects, where the
        // THC-dominant one has them; nothing makes such hash, but a command or an older world can.
        Random always = Line.lowest();
        for (ResourceKey<Strain> key : ImmutableList.of(ModStrains.HASHISH, ModStrains.CHARAS, ModStrains.SCORCHED_HEMP)) {
            Strain resin = strain(world, key).value();
            List<MobEffectInstance> typeV = new ArrayList<>(Dosing.effects(resin, 1, Chemotype.CANNABINOID_FREE, 700, false, 0, always));
            typeV.addAll(Dosing.effects(resin, 1, Chemotype.CANNABINOID_FREE, 700, true, 0, always));
            context.assertTrue(typeV.isEmpty(), "cannabinoid-free " + key.location().getPath() + " gave " + typeV);
            context.assertTrue(!Dosing.effects(resin, 1, Chemotype.THC_DOMINANT, 700, false, 0, always).isEmpty()
                            || !Dosing.effects(resin, 1, Chemotype.THC_DOMINANT, 700, true, 0, always).isEmpty(),
                    "the control, THC-dominant " + key.location().getPath() + ", gave nothing");
        }

        // Its schwag: Poison is the smoke's own and stays, Hunger is the THC's and goes.
        Strain schwag = strain(world, ModStrains.SCHWAG).value();
        List<MobEffectInstance> dudSchwag = Dosing.effects(schwag, 1, Chemotype.CANNABINOID_FREE, 700, false, 0, always);
        context.assertTrue(dudSchwag.stream().anyMatch(e -> e.getEffect() == MobEffects.POISON), "Dud Weed's schwag lost its Poison");
        context.assertTrue(dudSchwag.stream().noneMatch(e -> e.getEffect() == MobEffects.HUNGER), "Dud Weed's schwag gave Hunger");
        context.assertTrue(Dosing.effects(schwag, 1, Chemotype.THC_DOMINANT, 700, false, 0, always).stream()
                .anyMatch(e -> e.getEffect() == MobEffects.HUNGER), "the control, THC schwag, gave no Hunger");
        context.succeed();
    }

    /**
     * No cannabinoids, no resin: the Sifting Box takes neither Dud Weed's buds nor its leaves (and its
     * buds are in no siftable tag, so no viewer page offers them), a rub of a ripe plant pays its leaf
     * and never charas, and the Press takes no cannabinoid-free resin. Purple Kush beside it sifts.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void dudWeedHasNoResin(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        ServerPlayer player = Players.survival(context);
        context.assertTrue(!new ItemStack(ModItems.DUD_WEED_BUDS).getItem().is(ModTags.Items.SIFTABLE_FLOWER)
                        && !new ItemStack(ModItems.DUD_WEED_BUDS).getItem().is(ModTags.Items.SIFTABLE_RESINOUS),
                "Dud Weed's buds are in a siftable tag");

        BlockPos boxAt = SOIL.east(2);
        context.setBlock(boxAt, ModBlocks.SIFTING_BOX);
        BlockPos box = context.absolutePos(boxAt);
        BlockHitResult boxHit = new BlockHitResult(Vec3.atCenterOf(box), Direction.UP, box, false);
        for (ItemStack matter : ImmutableList.of(new ItemStack(ModItems.DUD_WEED_BUDS, 8),
                Chemotypes.stamp(new ItemStack(ModItems.HEMP_LEAF, 64), Chemotype.CANNABINOID_FREE))) {
            int before = matter.getCount();
            for (int i = 0; i < 8; i++) {
                Line.useItemOn(world.getBlockState(box), matter, world, player, InteractionHand.MAIN_HAND, boxHit);
            }
            Line.equal(context, world.getBlockState(box).getValue(SiftingBoxBlock.LEVEL), 0, "the box level after " + matter);
            Line.equal(context, matter.getCount(), before, "what the box left of " + matter.getItem());
        }
        Line.useItemOn(world.getBlockState(box), new ItemStack(ModItems.INDICA_BUDS), world, player, InteractionHand.MAIN_HAND, boxHit);
        Line.equal(context, world.getBlockState(box).getValue(SiftingBoxBlock.LEVEL), 1, "the control, a Purple Kush bud, sifted to");

        context.setBlock(SOIL, Blocks.FARMLAND);
        BlockPos crop = context.absolutePos(CROP);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(crop), Direction.UP, crop, false);
        int rubs = 48; // at one in four, a plant with resin pays none in 48 rubs once in a million
        for (int i = 0; i < rubs; i++) {
            context.setBlock(CROP, Defoliation.unworked(ModBlocks.DUD_WEED_CROP.defaultBlockState()
                    .setValue(IndicaCropBlock.HALF, DoubleBlockHalf.LOWER).setValue(IndicaCropBlock.AGE, Defoliation.RUB_MAX_AGE)));
            ItemStack shears = new ItemStack(Items.SHEARS);
            player.setItemInHand(InteractionHand.MAIN_HAND, shears);
            Line.useItemOn(world.getBlockState(crop), shears, world, player, InteractionHand.MAIN_HAND, hit);
        }
        int charas = 0;
        int leaves = 0;
        for (ItemEntity item : world.getEntitiesOfClass(ItemEntity.class, new AABB(crop).inflate(4))) {
            if (item.getItem().getItem() == ModItems.CHARAS) {
                charas += item.getItem().getCount();
            } else if (item.getItem().getItem() == ModItems.HEMP_LEAF) {
                leaves += item.getItem().getCount();
            }
        }
        Line.equal(context, leaves, rubs, "sugar leaves off " + rubs + " rubs of ripe Dud Weed");
        Line.equal(context, charas, 0, "charas off " + rubs + " rubs of ripe Dud Weed");

        for (Item resin : ImmutableList.of(ModItems.KIEF, ModItems.BUBBLE_HASH, ModItems.FILTERED_KIEF, ModItems.FILTERED_HASHISH)) {
            context.assertTrue(HempPressBlockEntity.resultFor(world, Chemotypes.stamp(new ItemStack(resin), Chemotype.CANNABINOID_FREE)).isEmpty(),
                    "the Press took cannabinoid-free " + resin);
            context.assertTrue(!HempPressBlockEntity.resultFor(world, new ItemStack(resin)).isEmpty(), "the control, plain " + resin + ", did not press");
        }
        context.assertTrue(!HempPressBlockEntity.resultFor(world, new ItemStack(ModItems.RETTED_HEMP_STEM)).isEmpty(),
                "the Press refused a retted stem");
        context.succeed();
    }

    /**
     * A Type V bud shows no potency line, whatever band it carries; a CBD bud of the same band keeps
     * its line. Its seeds read cannabinoid-free, then humulene, and join the seed foods' tag.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void dudWeedShowsNoPotency(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        for (PotencyBand band : PotencyBand.values()) {
            List<String> dud = keys(context, Bands.stamp(new ItemStack(ModItems.DUD_WEED_BUDS), band));
            context.assertTrue(dud.stream().noneMatch(key -> key.startsWith("hempdustry.potency.")),
                    "a " + band + " Dud Weed bud shows a potency line: " + dud);
            context.assertTrue(dud.contains("hempdustry.chemotype.cannabinoid_free"), "a Dud Weed bud does not say what it is: " + dud);
            context.assertTrue(dud.contains("hempdustry.terpene.humulene"), "a Dud Weed bud names no terpene: " + dud);
            List<String> cherry = keys(context, Bands.stamp(new ItemStack(ModItems.CHERRY_WINE_BUDS), band));
            context.assertTrue(cherry.contains(band.getTranslationKey()), "a " + band + " Cherry Wine bud lost its potency line");
        }
        List<String> seeds = keys(context, new ItemStack(ModItems.DUD_WEED_SEEDS));
        int chemotype = seeds.indexOf("hempdustry.chemotype.cannabinoid_free");
        context.assertTrue(chemotype > 0 && seeds.indexOf("hempdustry.terpene.humulene") == chemotype + 1,
                "Dud Weed seeds do not read cannabinoid-free then humulene: " + seeds);
        context.assertTrue(new ItemStack(ModItems.DUD_WEED_SEEDS).getItem().is(ModTags.Items.HEMP_SEEDS),
                "Dud Weed seeds are not in #hempdustry:hemp_seeds, so no seed food takes them");
        context.succeed();
    }

    /**
     * One ripe Industrial Hemp harvest in 64 drops one Dud Weed seed, never more, Fortune or not; an
     * unripe plant, an upper segment and Ditchweed never do.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void industrialHempSportsDudWeed(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockState ripe = ModBlocks.INDUSTRIAL_HEMP_CROP.defaultBlockState()
                .setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.LOWER).setValue(SativaCropBlock.AGE, SativaCropBlock.MAX_AGE);
        int harvests = 6400;
        for (int fortune : new int[]{0, 3}) {
            Random seeds = new Random(SEED_SOURCE + fortune);
            int sports = 0;
            for (int i = 0; i < harvests; i++) {
                int got = harvest(context, ripe, seeds.nextLong(), fortune)[5];
                context.assertTrue(got <= 1, "one Industrial Hemp harvest gave " + got + " Dud Weed seeds");
                sports += got;
            }
            // 1 in 64 of 6400 is 100, with a standard deviation near 10.
            context.assertTrue(sports >= 65 && sports <= 135, sports + " of " + harvests + " ripe Industrial Hemp harvests"
                    + " with Fortune " + fortune + " gave a Dud Weed seed, expected about 100 (1 in 64)");
        }
        Random seeds = new Random(SEED_SOURCE);
        for (int i = 0; i < 1000; i++) {
            long seed = seeds.nextLong();
            Line.equal(context, harvest(context, ripe.setValue(SativaCropBlock.AGE, 0), seed, 0)[5], 0,
                    "an unripe Industrial Hemp gave a Dud Weed seed");
            Line.equal(context, harvest(context, ripe.setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.UPPER), seed, 0)[5], 0,
                    "an upper segment gave a Dud Weed seed, so a tall plant would sport twice");
        }
        context.assertTrue(!encode(world, ModBlocks.DITCHWEED.getLootTable()).contains("\"hempdustry:dud_weed_seeds\""),
                "Ditchweed sports Dud Weed");
        context.succeed();
    }

    /**
     * Its seeds come out of a shipwreck's supply chest one wreck in ten, one or two of them, and out of
     * no grass, shared chest or village house.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void dudWeedSeedsComeFromWrecks(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        String seeds = "\"hempdustry:dud_weed_seeds\"";
        for (ResourceLocation none : ImmutableList.of(Blocks.TALL_GRASS.getLootTable(),
                Blocks.LARGE_FERN.getLootTable(), BuiltInLootTables.SIMPLE_DUNGEON,
                BuiltInLootTables.ABANDONED_MINESHAFT, BuiltInLootTables.WOODLAND_MANSION, BuiltInLootTables.PILLAGER_OUTPOST,
                BuiltInLootTables.VILLAGE_PLAINS_HOUSE, BuiltInLootTables.VILLAGE_TAIGA_HOUSE, BuiltInLootTables.SHIPWRECK_TREASURE)) {
            String json = encode(world, none);
            context.assertTrue(!json.contains(seeds), none + " names Dud Weed seeds");
        }
        context.assertTrue(encode(world, BuiltInLootTables.SIMPLE_DUNGEON).contains("\"hempdustry:indica_seeds\""),
                "the control, the dungeon, names no Purple Kush seeds");

        LootTable wreck = world.getServer().getLootTables().get(BuiltInLootTables.SHIPWRECK_SUPPLY);
        LootContext.Builder params = new LootContext.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(context.absolutePos(SOIL)));
        Random random = new Random(SEED_SOURCE);
        int chests = 2000;
        int found = 0;
        for (int i = 0; i < chests; i++) {
            int count = Line.roll(wreck, params, LootContextParamSets.CHEST, random.nextLong()).stream()
                    .filter(stack -> stack.getItem() == ModItems.DUD_WEED_SEEDS).mapToInt(ItemStack::getCount).sum();
            context.assertTrue(count <= 2, "a shipwreck held " + count + " Dud Weed seeds");
            if (count > 0) {
                found++;
            }
        }
        // 10 % of 2000 is 200, with a standard deviation near 13.
        context.assertTrue(found >= 160 && found <= 240, found + " of " + chests
                + " shipwreck supply chests held Dud Weed seeds, expected about 200 (10 %)");
        context.succeed();
    }

    /** "Damp Squib": loaded, hidden, under First Contact; a Dud Weed hit grants it, Purple Kush does not. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void dampSquib(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Advancement squib = world.getServer().getAdvancements().getAdvancement(new ResourceLocation("hempdustry", "damp_squib"));
        context.assertTrue(squib != null, "hempdustry:damp_squib is not loaded");
        context.assertTrue((squib.getDisplay() != null && squib.getDisplay().isHidden()), "Damp Squib is not hidden");
        context.assertTrue((squib.getParent() != null && squib.getParent().getId().equals(new ResourceLocation("hempdustry", "first_contact"))),
                "Damp Squib does not hang under First Contact");
        ServerPlayer dud = Players.survival(context);
        smoke(dud, world, strain(world, ModStrains.DUD_WEED));
        context.assertTrue(dud.getAdvancements().getOrStartProgress(squib).isDone(), "a Dud Weed hit did not grant Damp Squib");
        ServerPlayer kush = Players.survival(context);
        smoke(kush, world, strain(world, ModStrains.INDICA));
        context.assertTrue(!kush.getAdvancements().getOrStartProgress(squib).isDone(), "a Purple Kush hit granted Damp Squib");
        // A spliff of Dud Weed and THC hashish goes off: it is no damp squib.
        ServerPlayer laced = Players.survival(context);
        smoke(laced, world, new SmokeContents(ImmutableList.of(new SmokeContents.Entry(strain(world, ModStrains.DUD_WEED), 1),
                new SmokeContents.Entry(strain(world, ModStrains.HASHISH), 1))));
        context.assertTrue(!laced.getAdvancements().getOrStartProgress(squib).isDone(),
                "a hit of Dud Weed with THC hashish granted Damp Squib");
        context.succeed();
    }

    // ----- helpers -----

    private static Holder<Strain> strain(ServerLevel world, ResourceKey<Strain> key) {
        return DataRegistries.of(world).lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(key);
    }

    private static List<String> keys(GameTestHelper context, ItemStack stack) {
        List<Component> lines = Line.tooltip(context, stack);
        return lines.stream()
                .map(line -> line instanceof TranslatableComponent translatable ? translatable.getKey() : "")
                .collect(Collectors.toList());
    }

    /** {Dud Weed buds, Dud Weed seeds, leaves, stems, schwag, Dud Weed seeds off another plant} from one roll. */
    private static int[] harvest(GameTestHelper context, BlockState state, long seed, int fortune) {
        ServerLevel world = context.getLevel();
        LootTable table = world.getServer().getLootTables().get(state.getBlock().getLootTable());
        ItemStack tool = new ItemStack(Items.DIAMOND_HOE);
        if (fortune > 0) {
            Enchantment enchantment = Enchantments.BLOCK_FORTUNE;
            tool.enchant(enchantment, fortune);
        }
        LootContext.Builder params = new LootContext.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(context.absolutePos(CROP)))
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, tool);
        boolean dud = state.is(ModBlocks.DUD_WEED_CROP);
        Item buds = dud ? ModItems.DUD_WEED_BUDS : ModItems.INDICA_BUDS;
        Item seeds = dud ? ModItems.DUD_WEED_SEEDS : ModItems.INDICA_SEEDS;
        int[] counts = new int[6];
        for (ItemStack stack : Line.roll(table, params, LootContextParamSets.BLOCK, seed)) {
            if (stack.getItem() == buds) {
                counts[0] += stack.getCount();
            } else if (stack.getItem() == seeds) {
                counts[1] += stack.getCount();
            } else if (stack.getItem() == ModItems.HEMP_LEAF) {
                counts[2] += stack.getCount();
            } else if (stack.getItem() == ModItems.HEMP_STEM) {
                counts[3] += stack.getCount();
            } else if (stack.getItem() == ModItems.SCHWAG) {
                counts[4] += stack.getCount();
            }
            if (!dud && stack.getItem() == ModItems.DUD_WEED_SEEDS) {
                counts[5] += stack.getCount();
            }
        }
        return counts;
    }

    private static void plant(ServerPlayer player, ServerLevel world, BlockPos soil, ItemStack seeds) {
        player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
        player.gameMode.useItemOn(player, world, seeds, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
    }

    private static void smoke(ServerPlayer player, ServerLevel world, Holder<Strain> strain) {
        smoke(player, world, SmokeContents.of(strain, 1));
    }

    private static void smoke(ServerPlayer player, ServerLevel world, SmokeContents load) {
        ItemStack pipe = new ItemStack(ModItems.WOODEN_PIPE);
        ModComponents.SMOKE_CONTENTS.set(pipe, load);
        ModComponents.CHARGES.set(pipe, DeviceType.PIPE.builtInBowl().hits());
        player.setItemInHand(InteractionHand.MAIN_HAND, pipe);
        Line.clearCooldown(player, ModItems.WOODEN_PIPE);
        Players.smoke(player, InteractionHand.MAIN_HAND);
    }

    private static String encode(ServerLevel world, ResourceLocation key) {
        LootTable table = world.getServer().getLootTables().get(key);
        return LootTables.serialize(table).toString();
    }
}
