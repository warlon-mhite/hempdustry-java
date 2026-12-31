package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.world.ModPlacedFeatures;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.storage.loot.LootTables;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.balance.DeviceStats;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.GrowLight;
import com.warlonmhite.hempdustry.block.custom.HempGrowth;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.DeviceType;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.util.ModTags;
import com.warlonmhite.hempdustry.world.ModConfiguredFeatures;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.warlonmhite.hempdustry.registry.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.google.common.collect.ImmutableList;
import java.util.Random;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.world.level.storage.loot.LootContext;

/**
 * Ruderalis: the one plant nothing accelerates, and a strain of the cold, found in an igloo's cellar and a
 * snowy village. Every guard here fails in the generous direction and silently -- a crop that took bone meal, sat
 * on farmland or in a pot, kept a lamp record, paid out more with Fortune, or dropped its seeds from
 * tall grass would all look like working content.
 */
public final class RuderalisGameTest {
    private static final BlockPos SOIL = new BlockPos(2, 1, 2);
    private static final BlockPos CROP = SOIL.above();
    private static final int ROLLS = 40;
    private static final long SEED_SOURCE = 0x2D0E2A115L;
    /** Chests to sample: enough that a 50% pool firing at 40% or 60%, or a 10% one at 5% or 15%, is plainly out. */
    private static final int CHESTS = 1000;

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void ruderalisGrowsOnWildGround(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        CropBlock ruderalis = (CropBlock) ModBlocks.RUDERALIS_CROP;
        BlockPos crop = context.absolutePos(CROP);
        BlockState seedling = ruderalis.defaultBlockState();

        // Soil: the taiga's dirts, and nothing else -- no farmland, no bed of ours.
        for (Block soil : new Block[]{Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.COARSE_DIRT}) {
            context.setBlock(SOIL, soil);
            context.assertTrue(seedling.canSurvive(world, crop), "Ruderalis cannot be planted on " + soil);
        }
        for (Block soil : new Block[]{Blocks.FARMLAND, Blocks.MYCELIUM, Blocks.SAND, Blocks.GRAVEL,
                ModBlocks.GROW_POT, ModBlocks.HYDRO_TRAY}) {
            context.setBlock(SOIL, soil);
            context.assertTrue(!seedling.canSurvive(world, crop), "Ruderalis can be planted on " + soil);
        }

        // The rule is #hempdustry:ruderalis_soil: on every ground of the game made of dirt or grass the plant
        // stands exactly where the tag says.
        java.util.Set<Block> grounds = new java.util.LinkedHashSet<>();
        for (Block block : Registry.BLOCK) {
            BlockState ground = block.defaultBlockState();
            if (ground.getMaterial() == Material.DIRT || ground.getMaterial() == Material.GRASS
                    || ground.is(ModTags.Blocks.RUDERALIS_SOIL)) {
                grounds.add(block);
            }
        }
        context.assertTrue(grounds.size() >= 7, "saw only " + grounds.size() + " grounds to plant Ruderalis on");
        for (Block ground : grounds) {
            context.setBlock(SOIL, ground);
            boolean soil = ground.defaultBlockState().is(ModTags.Blocks.RUDERALIS_SOIL);
            context.assertTrue(seedling.canSurvive(world, crop) == soil, "Ruderalis " + (soil ? "refuses " : "stands on ")
                    + ground + ", which #hempdustry:ruderalis_soil " + (soil ? "holds" : "does not hold"));
        }

        // What another mod's taiga is made of may be named beside them, optionally, and never a farmland or a path.
        java.nio.file.Path file = Sweep.modFiles().get("data/hempdustry/tags/blocks/ruderalis_soil.json");
        context.assertTrue(file != null, "no data/hempdustry/tags/blocks/ruderalis_soil.json in the mod");
        java.util.Map<String, Boolean> named = new java.util.TreeMap<>();
        for (com.google.gson.JsonElement entry : Sweep.json(file).getAsJsonObject().getAsJsonArray("values")) {
            if (entry.isJsonObject()) {
                named.put(entry.getAsJsonObject().get("id").getAsString(), entry.getAsJsonObject().get("required").getAsBoolean());
            } else {
                named.put(entry.getAsString(), true);
            }
        }
        for (String id : named.keySet()) {
            context.assertTrue(!id.contains("farmland") && !id.contains("path"), "#hempdustry:ruderalis_soil names " + id);
            context.assertTrue(id.startsWith("#") || id.startsWith("minecraft:") || !named.get(id),
                    "#hempdustry:ruderalis_soil requires " + id + ", another mod's block");
        }

        // Planted through the real click: seeds on grass take, seeds on farmland stay in the hand.
        ServerPlayer player = Players.survival(context);
        context.setBlock(CROP, Blocks.AIR);
        context.setBlock(SOIL, Blocks.FARMLAND);
        ItemStack seeds = new ItemStack(ModItems.RUDERALIS_SEEDS, 2);
        plant(player, world, context.absolutePos(SOIL), seeds);
        context.assertTrue(context.getBlockState(CROP).isAir() && seeds.getCount() == 2,
                "Ruderalis seeds were planted in farmland");
        context.setBlock(SOIL, Blocks.GRASS_BLOCK);
        plant(player, world, context.absolutePos(SOIL), seeds);
        context.assertTrue(context.getBlockState(CROP).is(ModBlocks.RUDERALIS_CROP) && seeds.getCount() == 1,
                "Ruderalis seeds did not plant on grass");

        // Speed: 1-in-4, however it is packed -- there is no farmland under it to be crowded on.
        float odds = HempGrowth.chance(3.0F, 1.0F, 1.0);
        context.assertTrue(Math.abs(odds - 0.25F) < 1e-6, "Ruderalis grows at " + odds + " a tick, expected 1-in-4");
        int grown = 0;
        java.util.Random random = new java.util.Random(4L);
        for (int i = 0; i < 4000; i++) {
            context.setBlock(CROP, seedling);
            world.getBlockState(crop).randomTick(world, crop, random);
            if (world.getBlockState(crop).getValue(CropBlock.AGE) == 1) {
                grown++;
            }
        }
        context.assertTrue(grown > 850 && grown < 1150, "Ruderalis grew on " + grown + " of 4000 random ticks, expected about 1000");

        // Nothing accelerates it: bone meal refused and kept, no bees, no light record at all.
        context.setBlock(CROP, seedling);
        ItemStack meal = new ItemStack(Items.BONE_MEAL, 4);
        context.assertTrue(!BoneMealItem.growCrop(meal, world, crop), "Ruderalis took bone meal");
        context.assertTrue(meal.getCount() == 4, "Ruderalis ate the bone meal it refused");
        context.assertTrue(!seedling.is(BlockTags.BEE_GROWABLES), "bees can grow Ruderalis");
        context.assertTrue(!seedling.hasProperty(GrowLight.PROPERTY), "Ruderalis keeps a light record");
        context.assertTrue(seedling.is(ModTags.Blocks.HEMP_CROPS), "Ruderalis is not a hemp crop");

        // Shears do nothing to it: no trim, no rub, no leaf.
        BlockState ripe = seedling.setValue(CropBlock.AGE, 7);
        context.setBlock(CROP, ripe);
        ItemStack shears = new ItemStack(Items.SHEARS);
        player.inventory.clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);
        player.gameMode.useItemOn(player, world, shears, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(crop), Direction.NORTH, crop, false));
        context.assertTrue(context.getBlockState(CROP) == ripe, "shears changed a Ruderalis plant");
        context.assertTrue(!player.inventory.contains(new ItemStack(ModItems.HEMP_LEAF))
                        && !player.inventory.contains(new ItemStack(ModItems.CHARAS)),
                "shears took something off a Ruderalis plant");
        context.succeed();
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void ruderalisHarvestsSeedHeavy(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Vec3 origin = Vec3.atCenterOf(context.absolutePos(CROP));
        LootTable table = world.getServer().getLootTables().get(ModBlocks.RUDERALIS_CROP.getLootTable());
        BlockState seedling = ModBlocks.RUDERALIS_CROP.defaultBlockState();
        BlockState ripe = seedling.setValue(CropBlock.AGE, 7);
        ItemStack fortune = new ItemStack(Items.DIAMOND_HOE);
        fortune.enchant(Enchantments.BLOCK_FORTUNE, 3);

        // Flat, on every seed and with any tool: 1 bud, 4 seeds, 1 leaf, 1 stem. Unripe, one seed.
        java.util.Random seeds = new java.util.Random(SEED_SOURCE);
        for (int roll = 0; roll < ROLLS; roll++) {
            long seed = seeds.nextLong();
            for (ItemStack tool : ImmutableList.of(ItemStack.EMPTY, fortune)) {
                int[] got = harvest(table, world, origin, ripe, tool, seed);
                context.assertTrue(got[0] == 1 && got[1] == 4 && got[2] == 1 && got[3] == 1,
                        "a ripe Ruderalis paid buds/seeds/leaves/stems " + got[0] + "/" + got[1] + "/" + got[2] + "/" + got[3]
                                + (tool.isEmpty() ? "" : " with Fortune III") + ", expected 1/4/1/1");
                int[] young = harvest(table, world, origin, seedling.setValue(CropBlock.AGE, 6), tool, seed);
                context.assertTrue(young[0] == 0 && young[1] == 1 && young[2] == 0 && young[3] == 0,
                        "an unripe Ruderalis paid " + young[0] + "/" + young[1] + "/" + young[2] + "/" + young[3]);
            }
        }

        // A mid Ruderalis bud bakes like any strain's, its base 4: the plant is weak by its bands (half
        // its plants roll low), no longer by a half-price oven. Purple Kush's is the control.
        context.assertTrue(decarboxylates(context, ModItems.RUDERALIS_BUDS) == 4,
                "a Ruderalis bud decarboxylates to " + decarboxylates(context, ModItems.RUDERALIS_BUDS) + ", expected 4");
        context.assertTrue(decarboxylates(context, ModItems.INDICA_BUDS) == 4, "a Purple Kush bud no longer decarboxylates to 4");
        context.assertTrue(new ItemStack(ModItems.RUDERALIS_BUDS).getItem().is(ModTags.Items.SIFTABLE_FLOWER),
                "Ruderalis buds do not sift as flower");
        context.assertTrue(new ItemStack(ModItems.RUDERALIS_SEEDS).getItem().is(ModTags.Items.HEMP_SEEDS), "Ruderalis seeds are not hemp seeds");
        context.succeed();
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void ruderalisSmokesLucky(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Holder<Strain> ruderalis = DataRegistries.of(world).lookupOrThrow(Strain.REGISTRY_KEY)
                .getOrThrow(ModStrains.RUDERALIS);
        Strain strain = ruderalis.value();
        context.assertTrue(strain.modelIndex() == 9, "Ruderalis wears art slot " + strain.modelIndex() + ", expected 9");
        context.assertTrue(strain.greenOutFactor() == 2.0F, "Ruderalis does not green you out at half the odds");
        context.assertTrue(strain.coughFactor() == 0.5F, "Ruderalis does not cough at twice the odds");

        // Nothing scales: a bong of three is the pipe of one.
        List<MobEffectInstance> three = strain.effects(3, DeviceStats.of(DataRegistries.of(world), DeviceType.BONG).durationTicks(), false,
                new java.util.Random(0L));
        context.assertTrue(three.size() == 2, "a Ruderalis hit applies " + three);
        for (MobEffectInstance effect : three) {
            context.assertTrue(effect.getAmplifier() == 0, "a bong of three Ruderalis gave " + effect);
            context.assertTrue(effect.getEffect().equals(MobEffects.LUCK) || effect.getEffect().equals(MobEffects.HUNGER),
                    "a Ruderalis hit gave " + effect);
        }

        // And a real pipe hit lands Luck for the pipe's whole duration.
        int pipeTicks = DeviceStats.of(DataRegistries.of(world), DeviceType.PIPE).durationTicks();
        ServerPlayer smoker = Players.survival(context);
        ItemStack pipe = new ItemStack(ModItems.WOODEN_PIPE);
        ModComponents.SMOKE_CONTENTS.set(pipe, SmokeContents.of(ruderalis, 1));
        ModComponents.CHARGES.set(pipe, DeviceStats.bowl(DataRegistries.of(world), DeviceType.PIPE).hits());
        smoker.setItemInHand(InteractionHand.MAIN_HAND, pipe);
        Line.clearCooldown(smoker, ModItems.WOODEN_PIPE);
        Players.smoke(smoker, InteractionHand.MAIN_HAND);
        MobEffectInstance luck = smoker.getEffect(MobEffects.LUCK);
        context.assertTrue(luck != null && luck.getDuration() == pipeTicks && luck.getAmplifier() == 0,
                "a pipe of Ruderalis did not give " + pipeTicks + " ticks of Luck I: " + luck);
        context.succeed();
    }

    /** Never in grass or the chests the farm strains share; in one igloo's chest in five and one snowy village house's in thirty, a single seed. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void ruderalisSeedsAreFoundInTheCold(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        String seeds = "hempdustry:ruderalis_seeds";
        expect(context, world, Blocks.TALL_GRASS.getLootTable(), seeds, false, "hempdustry:sativa_seeds");
        expect(context, world, Blocks.LARGE_FERN.getLootTable(), seeds, false, "hempdustry:sativa_seeds");
        for (ResourceLocation chest : ImmutableList.of(BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.SHIPWRECK_SUPPLY,
                BuiltInLootTables.WOODLAND_MANSION, BuiltInLootTables.ABANDONED_MINESHAFT, BuiltInLootTables.PILLAGER_OUTPOST,
                BuiltInLootTables.VILLAGE_TAIGA_HOUSE)) {
            expect(context, world, chest, seeds, false, "hempdustry:indica_seeds");
        }

        int igloo = held(context, BuiltInLootTables.IGLOO_CHEST);
        context.assertTrue(igloo > CHESTS * 0.16 && igloo < CHESTS * 0.24,
                igloo + " of " + CHESTS + " igloo chests held a Ruderalis seed, expected about a fifth");
        int snowy = held(context, BuiltInLootTables.VILLAGE_SNOWY_HOUSE);
        context.assertTrue(snowy > CHESTS * 0.01 && snowy < CHESTS * 0.05,
                snowy + " of " + CHESTS + " snowy village houses' chests held a Ruderalis seed, expected about 3 in 100");
        context.succeed();
    }

    /** How many of {@link #CHESTS} chests of {@code table} hold a Ruderalis seed, never more than one, and no other hemp seed. */
    private static int held(GameTestHelper context, ResourceLocation table) {
        ServerLevel world = context.getLevel();
        LootTable chest = world.getServer().getLootTables().get(table);
        LootContext.Builder params = new LootContext.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(context.absolutePos(CROP)));
        java.util.Random rolls = new java.util.Random(SEED_SOURCE);
        int found = 0;
        for (int i = 0; i < CHESTS; i++) {
            int seeds = 0;
            for (ItemStack stack : Line.roll(chest, params, LootContextParamSets.CHEST, rolls.nextLong())) {
                if (stack.getItem() == ModItems.RUDERALIS_SEEDS) {
                    seeds += stack.getCount();
                } else {
                    context.assertTrue(!stack.getItem().is(ModTags.Items.HEMP_SEEDS), table + " held " + stack);
                }
            }
            context.assertTrue(seeds <= 1, table + " held " + seeds + " Ruderalis seeds at once");
            found += seeds > 0 ? 1 : 0;
        }
        return found;
    }

    /**
     * The wild stand: a relict patch in the taigas, ripe, and only where the plant could live. It is
     * the one strain whose wild plant is a bonus rather than a source, so this guards the shape of
     * the patch rather than a rate — the rate is a rarity filter, measured in real terrain.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void wildRuderalisGrowsRipe(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                context.setBlock(new BlockPos(x, 1, z), x < 5 ? Blocks.PODZOL : Blocks.STONE);
                context.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        }
        var feature = Wild.feature(world, ModConfiguredFeatures.RUDERALIS_KEY);
        java.util.Random random = new java.util.Random(9L);
        var generator = world.getChunkSource().getGenerator();

        // The soil filter, asked directly: a live world's shape updates pop a plant off stone at once,
        // and real chunk generation runs none, so counting blocks afterwards cannot see it.
        var plant = Wild.onePlant(feature);
        context.assertTrue(!plant.place(world, generator, random, context.absolutePos(new BlockPos(7, 2, 8))),
                "the wild Ruderalis feature accepted a spot on stone");
        context.assertTrue(plant.place(world, generator, random, context.absolutePos(new BlockPos(1, 2, 8))),
                "the wild Ruderalis feature refused a clear spot on podzol");
        // And it never writes over what is already standing there -- a taiga is full of ferns.
        context.setBlock(new BlockPos(2, 2, 8), Blocks.LARGE_FERN);
        context.assertTrue(!plant.place(world, generator, random, context.absolutePos(new BlockPos(2, 2, 8))),
                "the wild Ruderalis feature replaced a fern");
        context.setBlock(new BlockPos(1, 2, 8), Blocks.AIR);
        context.setBlock(new BlockPos(2, 2, 8), Blocks.AIR);

        for (int i = 0; i < 20; i++) {
            feature.place(world, generator, random, context.absolutePos(new BlockPos(4, 2, 4)));
        }
        int placed = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                BlockState state = context.getBlockState(new BlockPos(x, 2, z));
                if (!state.is(ModBlocks.RUDERALIS_CROP)) {
                    continue;
                }
                placed++;
                context.assertTrue(x < 5, "wild Ruderalis grew on stone at x " + x);
                context.assertTrue(state.getValue(CropBlock.AGE) == 7,
                        "wild Ruderalis was placed unripe: " + state);
            }
        }
        context.assertTrue(placed > 0, "twenty Ruderalis patches on podzol placed nothing");

        // Each taiga takes one stand, at its own rate: the plain one 1 in 384 chunks, the snowy one 1 in 200.
        ResourceLocation plainStand = ModPlacedFeatures.RUDERALIS_PLACED_KEY.location();
        ResourceLocation snowyStand = ModPlacedFeatures.RUDERALIS_SNOWY_PLACED_KEY.location();
        for (var taiga : ImmutableList.of(Biomes.TAIGA, Biomes.TAIGA_HILLS, Biomes.TAIGA_MOUNTAINS)) {
            context.assertTrue(Wild.grows(world, ModTags.Biomes.RUDERALIS_GEN, taiga)
                            && !Wild.grows(world, ModTags.Biomes.RUDERALIS_SNOWY_GEN, taiga)
                            && Wild.decorations(world, taiga).contains(plainStand) && !Wild.decorations(world, taiga).contains(snowyStand),
                    taiga.location() + " does not take the plain Ruderalis stand alone");
        }
        for (var taiga : ImmutableList.of(Biomes.SNOWY_TAIGA, Biomes.SNOWY_TAIGA_HILLS, Biomes.SNOWY_TAIGA_MOUNTAINS)) {
            context.assertTrue(Wild.grows(world, ModTags.Biomes.RUDERALIS_SNOWY_GEN, taiga)
                            && !Wild.grows(world, ModTags.Biomes.RUDERALIS_GEN, taiga)
                            && Wild.decorations(world, taiga).contains(snowyStand) && !Wild.decorations(world, taiga).contains(plainStand),
                    taiga.location() + " does not take the snowy Ruderalis stand alone");
        }
        context.assertTrue(Wild.feature(world, ModPlacedFeatures.RUDERALIS_SNOWY_PLACED_KEY).getFeatures()
                        .anyMatch(inside -> inside.config() == feature.config()),
                "the snowy Ruderalis stand does not place the Ruderalis stand");
        context.succeed();
    }

    /**
     * The dark: a wild stand under a canopy, or a plant a player roofs over, <b>stops and waits</b>.
     * Vanilla's crop rule would break it off the block instead, and that is the half this overrides —
     * growth still wants light 9, which is the control here.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void ruderalisWaitsOutTheDark(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos crop = context.absolutePos(CROP);
        BlockState seedling = ModBlocks.RUDERALIS_CROP.defaultBlockState();
        context.setBlock(SOIL, Blocks.PODZOL);
        context.setBlock(CROP, seedling);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    context.setBlock(CROP.offset(dx, dy, dz), Blocks.STONE);
                }
                if (dx != 0 || dz != 0) {
                    context.setBlock(CROP.offset(dx, 0, dz), Blocks.STONE);
                }
            }
        }
        context.runAtTickTime(20, () -> {
            context.assertTrue(world.getRawBrightness(crop, 0) < 8,
                    "the sealed box is lit at " + world.getRawBrightness(crop, 0));
            // Purple Kush is the control: vanilla's rule breaks it off in the same box.
            context.assertTrue(!ModBlocks.INDICA_CROP.defaultBlockState().canSurvive(world, crop),
                    "Purple Kush survives the dark — the control proves nothing");
            context.assertTrue(seedling.canSurvive(world, crop), "Ruderalis broke off in the dark");
            context.assertTrue(context.getBlockState(CROP).is(ModBlocks.RUDERALIS_CROP),
                    "the Ruderalis plant did not survive being sealed in");
            // It waits, though: no light, no growth, however long it stands there.
            for (int i = 0; i < 2000; i++) {
                world.getBlockState(crop).randomTick(world, crop, world.getRandom());
            }
            context.assertTrue(world.getBlockState(crop).getValue(CropBlock.AGE) == 0,
                    "Ruderalis grew in the dark, at age " + world.getBlockState(crop).getValue(CropBlock.AGE));
            context.succeed();
        });
    }

    // ----- helpers -----

    private static void plant(ServerPlayer player, ServerLevel world, BlockPos soil, ItemStack seeds) {
        player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
        player.gameMode.useItemOn(player, world, seeds, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
    }

    /**
     * {buds, seeds, leaves, stems} from one roll. A bud that went to schwag is still the bud the plant
     * grew, so it counts as one; {@code SchwagGameTest} owns the split.
     */
    private static int[] harvest(LootTable table, ServerLevel world, Vec3 origin, BlockState state, ItemStack tool, long seed) {
        LootContext.Builder params = new LootContext.Builder(world)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, tool);
        int[] counts = new int[4];
        for (ItemStack stack : Line.roll(table, params, LootContextParamSets.BLOCK, seed)) {
            int slot = stack.getItem() == ModItems.RUDERALIS_BUDS || stack.getItem() == ModItems.SCHWAG ? 0
                    : stack.getItem() == ModItems.RUDERALIS_SEEDS ? 1
                    : stack.getItem() == ModItems.HEMP_LEAF ? 2 : stack.getItem() == ModItems.HEMP_STEM ? 3 : -1;
            if (slot < 0) {
                throw new AssertionError("a Ruderalis harvest dropped " + stack);
            }
            counts[slot] += stack.getCount();
        }
        return counts;
    }

    private static int decarboxylates(GameTestHelper context, Item input) {
        return DecarboxylatorBlockEntity.resultFor(context.getLevel(), new ItemStack(input)).getCount();
    }

    private static com.google.gson.JsonElement encode(ServerLevel world, ResourceLocation key) {
        LootTable table = world.getServer().getLootTables().get(key);
        return LootTables.serialize(table);
    }

    /** As in WarpedKushGameTest: the encoded table names {@code item}, or does not, beside a control that it must. */
    private static void expect(GameTestHelper context, ServerLevel world, ResourceLocation key, String item,
                               boolean present, String control) {
        String json = encode(world, key).toString();
        context.assertTrue(json.contains("\"" + item + "\"") == present,
                key + (present ? " does not name " : " names ") + item);
        if (control != null) {
            context.assertTrue(json.contains("\"" + control + "\""), key + " does not name its control " + control);
        }
    }
}
