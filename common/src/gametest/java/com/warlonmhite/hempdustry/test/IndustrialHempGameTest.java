package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.GrowLight;
import com.warlonmhite.hempdustry.block.custom.PlantStress;
import com.warlonmhite.hempdustry.block.custom.SativaCropBlock;
import com.warlonmhite.hempdustry.block.custom.TriplePlantSegment;
import com.warlonmhite.hempdustry.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/**
 * Industrial Hemp: a fibre crop that must stay one. Every guard here fails in the generous
 * direction and silently — a trimmable plant, a bud in the harvest, a field that crowds like the
 * others or a pot that takes it would all look like working content.
 */
public final class IndustrialHempGameTest {
    private static final BlockPos SOIL = new BlockPos(2, 1, 2);
    private static final BlockPos CROP = SOIL.above();
    private static final int ROLLS = 60;
    private static final long SEED_SOURCE = 0x1DB5EEDL;

    public static void industrialHempIsAFieldCrop(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos crop = context.absolutePos(CROP);

        // Crowding: a plant in the middle of a moist 3x3 of its own kind reads full moisture, where
        // Lemon Haze in the same field is halved.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                context.setBlock(SOIL.offset(dx, 0, dz),
                        Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
            }
        }
        context.setBlock(CROP.east(2), Blocks.GLOWSTONE);
        float alone = fieldMoisture(context, ModBlocks.INDUSTRIAL_HEMP_CROP, false);
        float packed = fieldMoisture(context, ModBlocks.INDUSTRIAL_HEMP_CROP, true);
        context.assertTrue(alone == 10.0F, "a lone Industrial Hemp plant on moist farmland reads moisture " + alone);
        context.assertTrue(packed == alone, "Industrial Hemp in a packed field reads moisture " + packed
                + " against " + alone + " alone — it is sown dense and must not be crowded");
        float sativaPacked = fieldMoisture(context, ModBlocks.SATIVA_CROP, true);
        context.assertTrue(sativaPacked == alone / 2, "Lemon Haze in a packed field reads " + sativaPacked
                + " — the control lost its crowding penalty");

        // Farmland only: no bed of ours takes it.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                context.setBlock(CROP.offset(dx, 0, dz), Blocks.AIR);
            }
        }
        BlockState seedling = ModBlocks.INDUSTRIAL_HEMP_CROP.defaultBlockState();
        context.assertTrue(seedling.canSurvive(world, crop), "Industrial Hemp cannot be planted on farmland");
        context.setBlock(SOIL, ModBlocks.GROW_POT);
        context.assertTrue(!seedling.canSurvive(world, crop), "Industrial Hemp can be planted in a Grow Pot");
        context.setBlock(SOIL, ModBlocks.HYDRO_TRAY);
        context.assertTrue(!seedling.canSurvive(world, crop), "Industrial Hemp can be planted in a Hydro Tray");
        context.setBlock(SOIL, Blocks.FARMLAND);

        // Shears: nothing to trim, nothing to rub. The click falls through, no flag is set, no leaf drops.
        Player player = context.makeMockPlayer(GameType.SURVIVAL);
        AABB area = AABB.encapsulatingFullBlocks(crop.offset(-3, -2, -3), crop.offset(3, 4, 3));
        for (int age : new int[]{Defoliation.EARLY_MIN_AGE, 5, SativaCropBlock.MAX_AGE}) {
            world.getEntitiesOfClass(ItemEntity.class, area, e -> true).forEach(Entity::discard);
            context.setBlock(CROP, seedling.setValue(SativaCropBlock.AGE, age));
            ItemStack shears = new ItemStack(Items.SHEARS);
            player.setItemInHand(InteractionHand.MAIN_HAND, shears);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(crop), Direction.UP, crop, false);
            InteractionResult result = world.getBlockState(crop).useItemOn(shears, world, player, InteractionHand.MAIN_HAND, hit);
            BlockState after = world.getBlockState(crop);
            context.assertTrue(!result.consumesAction(), "shears were accepted by Industrial Hemp at age " + age);
            context.assertTrue(after == seedling.setValue(SativaCropBlock.AGE, age),
                    "shears changed Industrial Hemp's state at age " + age + ": " + after);
            context.assertTrue(world.getEntitiesOfClass(ItemEntity.class, area, e -> true).isEmpty(),
                    "shears took something off Industrial Hemp at age " + age);
        }
        context.succeed();
    }

    public static void industrialHempHarvestsStemsNotBuds(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Vec3 origin = Vec3.atCenterOf(context.absolutePos(CROP));
        LootTable table = world.getServer().reloadableRegistries()
                .getLootTable(ModBlocks.INDUSTRIAL_HEMP_CROP.getLootTable().orElseThrow());
        BlockState ripe = ModBlocks.INDUSTRIAL_HEMP_CROP.defaultBlockState()
                .setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.LOWER)
                .setValue(SativaCropBlock.AGE, SativaCropBlock.MAX_AGE);
        ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
        hoe.enchant(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FORTUNE), 3);

        java.util.Random seeds = new java.util.Random(SEED_SOURCE);
        int stems = 0, fortuneStems = 0, leafPaid = 0, fortuneLeaves = 0, maxFortuneStems = 0;
        for (int roll = 0; roll < ROLLS; roll++) {
            long seed = seeds.nextLong();
            int[] plain = harvest(context, table, world, origin, ripe, ItemStack.EMPTY, seed);
            int[] fortune = harvest(context, table, world, origin, ripe, hoe, seed);
            context.assertTrue(plain[1] >= 5 && plain[1] <= 8, "a ripe plant dropped " + plain[1] + " stems, expected 5-8");
            context.assertTrue(plain[2] <= 1 && fortune[2] <= 1, "a ripe plant dropped more than one leaf");
            context.assertTrue(plain[3] >= 1 && plain[3] <= 4, "a ripe plant dropped " + plain[3] + " seeds, expected 1-4");
            context.assertTrue(fortune[1] >= 5 && fortune[1] <= 11, "Fortune III dropped " + fortune[1] + " stems, expected 5-11");
            stems += plain[1];
            fortuneStems += fortune[1];
            maxFortuneStems = Math.max(maxFortuneStems, fortune[1]);
            leafPaid += plain[2];
            fortuneLeaves += fortune[2];
        }
        context.assertTrue(leafPaid > 0 && leafPaid < ROLLS,
                "the leaf paid " + leafPaid + " times in " + ROLLS + " — it has to be a coin flip");
        context.assertTrue(fortuneStems > stems && maxFortuneStems > 8,
                "Fortune III did not raise the stems: " + fortuneStems + " against " + stems + " (best " + maxFortuneStems + ")");
        context.assertTrue(fortuneLeaves < ROLLS * 3 / 4,
                "Fortune III paid " + fortuneLeaves + " leaves in " + ROLLS + " — Fortune must not touch the leaf");

        // Unripe: one seed back and nothing else. Any segment but the LOWER: nothing at all.
        int[] unripe = harvest(context, table, world, origin, ripe.setValue(SativaCropBlock.AGE, 3), ItemStack.EMPTY, 1L);
        context.assertTrue(unripe[1] == 0 && unripe[2] == 0 && unripe[3] == 1 && unripe[4] == 0,
                "an unripe plant dropped stems/leaves/seeds/other " + unripe[1] + "/" + unripe[2] + "/" + unripe[3] + "/" + unripe[4]);
        int[] upper = harvest(context, table, world, origin,
                ripe.setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.UPPER), ItemStack.EMPTY, 1L);
        context.assertTrue(upper[1] + upper[2] + upper[3] + upper[4] == 0, "the UPPER segment rolled loot of its own");
        context.succeed();
    }

    /**
     * Schwag is the fibre crop's only flower, so it is an extra drop read off the light record, which
     * Fortune never touches: always under a Grow Lamp, a roll under a lamp, glowstone or the sun. And
     * the plant is never stressed — not by a lost lamp, not by bone-dry ground, not by a bee — with
     * Lemon Haze in the same spot as the control. Ditchweed gives schwag when broken, never lifted.
     */
    public static void industrialHempGivesSchwagAndIsNeverStressed(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Vec3 origin = Vec3.atCenterOf(context.absolutePos(CROP));
        LootTable table = world.getServer().reloadableRegistries()
                .getLootTable(ModBlocks.INDUSTRIAL_HEMP_CROP.getLootTable().orElseThrow());
        BlockState ripe = ModBlocks.INDUSTRIAL_HEMP_CROP.defaultBlockState()
                .setValue(SativaCropBlock.SEGMENT, TriplePlantSegment.LOWER)
                .setValue(SativaCropBlock.AGE, SativaCropBlock.MAX_AGE);
        ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
        hoe.enchant(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FORTUNE), 3);
        java.util.Random seeds = new java.util.Random(SEED_SOURCE);
        int[] paid = new int[GrowLight.values().length];
        for (int roll = 0; roll < ROLLS; roll++) {
            long seed = seeds.nextLong();
            for (GrowLight light : new GrowLight[]{GrowLight.NATURAL, GrowLight.AMBIENT, GrowLight.LAMP, GrowLight.GROW_LAMP}) {
                int schwag = harvest(context, table, world, origin, ripe.setValue(GrowLight.PROPERTY, light), ItemStack.EMPTY, seed)[4];
                int fortune = harvest(context, table, world, origin, ripe.setValue(GrowLight.PROPERTY, light), hoe, seed)[4];
                context.assertTrue(schwag <= 1 && fortune <= 1, "a " + light + " plant dropped " + schwag + "/" + fortune
                        + " schwag — one at most, and Fortune never adds to it");
                if (light == GrowLight.GROW_LAMP) {
                    context.assertTrue(schwag == 1 && fortune == 1, "a Grow Lamp plant dropped no schwag");
                }
                paid[light.ordinal()] += schwag;
            }
        }
        for (GrowLight light : new GrowLight[]{GrowLight.NATURAL, GrowLight.AMBIENT, GrowLight.LAMP}) {
            context.assertTrue(paid[light.ordinal()] > 0 && paid[light.ordinal()] < ROLLS, "a " + light
                    + " plant paid schwag " + paid[light.ordinal()] + " times in " + ROLLS + " — it has to be a roll");
        }
        context.assertTrue(paid[GrowLight.NATURAL.ordinal()] < paid[GrowLight.LAMP.ordinal()],
                "the sun paid as much schwag as a lamp: " + paid[GrowLight.NATURAL.ordinal()] + " against "
                        + paid[GrowLight.LAMP.ordinal()] + " (one in four against one in two)");

        // Never stressed. Each step is decided to hit, and Lemon Haze takes the same step as the control.
        BlockPos crop = context.absolutePos(CROP);
        for (net.minecraft.world.level.block.Block block : new net.minecraft.world.level.block.Block[]{ModBlocks.SATIVA_CROP, ModBlocks.INDUSTRIAL_HEMP_CROP}) {
            boolean control = block == ModBlocks.SATIVA_CROP;
            GrowLight dry = stepOn(context, block, Blocks.FARMLAND.defaultBlockState(), GrowLight.NATURAL);
            GrowLight lampLost = stepOn(context, block, moist(), GrowLight.GROW_LAMP);
            BlockState current = world.getBlockState(crop).setValue(GrowLight.PROPERTY, GrowLight.NATURAL);
            context.setBlock(SOIL, Blocks.FARMLAND);
            BlockState bee = PlantStress.beeStep(world, crop, current,
                    ((CropBlock) block).getStateForAge(current.getValue(SativaCropBlock.AGE) + 1), HIT);
            GrowLight expected = control ? GrowLight.STRESSED : GrowLight.NATURAL;
            String what = control ? "Lemon Haze (the control)" : "Industrial Hemp";
            context.assertTrue(dry == expected, what + " flowering on bone-dry farmland was left " + dry);
            context.assertTrue(lampLost == expected, what + " losing its Grow Lamp while flowering was left " + lampLost);
            context.assertTrue(bee.getValue(GrowLight.PROPERTY) == expected, what + " grown by a bee on bone-dry farmland was left "
                    + bee.getValue(GrowLight.PROPERTY));
        }

        // Ditchweed: schwag when broken, one time in four; none when lifted with shears.
        LootTable ditchweed = world.getServer().reloadableRegistries()
                .getLootTable(ModBlocks.DITCHWEED.getLootTable().orElseThrow());
        BlockState lower = ModBlocks.DITCHWEED.defaultBlockState();
        int broken = 0;
        for (int roll = 0; roll < ROLLS; roll++) {
            long seed = seeds.nextLong();
            broken += count(ditchweed, world, origin, lower, ItemStack.EMPTY, seed);
            context.assertTrue(count(ditchweed, world, origin, lower, new ItemStack(Items.SHEARS), seed) == 0,
                    "Ditchweed lifted with shears dropped schwag");
            context.assertTrue(count(ditchweed, world, origin,
                    lower.setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),
                    ItemStack.EMPTY, seed) == 0, "the top half of Ditchweed dropped schwag — it would pay twice");
        }
        context.assertTrue(broken > 0 && broken < ROLLS / 2, "broken Ditchweed gave schwag " + broken + " times in "
                + ROLLS + ", expected about a quarter");
        context.succeed();
    }

    private static final net.minecraft.util.RandomSource HIT = new net.minecraft.world.level.levelgen.SingleThreadedRandomSource(0L) {
        @Override
        public float nextFloat() {
            return 0.0F;
        }
    };

    private static BlockState moist() {
        return Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
    }

    /**
     * One bone meal step from age 4 on {@code soil}, the roll decided to hit. With {@code record} a Grow
     * Lamp's, no lamp hangs overhead, so the step also loses the light.
     */
    private static GrowLight stepOn(GameTestHelper context, net.minecraft.world.level.block.Block block, BlockState soil, GrowLight record) {
        for (int y = 3; y >= 1; y--) {
            context.setBlock(CROP.above(y), Blocks.AIR);
        }
        context.setBlock(SOIL, soil);
        context.setBlock(CROP, block.defaultBlockState().setValue(SativaCropBlock.AGE, GrowLight.FLOWERING_AGE)
                .setValue(GrowLight.PROPERTY, record));
        Genes.neutral(context, CROP);
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(CROP);
        ((CropBlock) block).performBonemeal(world, HIT, pos, world.getBlockState(pos), net.minecraft.world.level.block.BonemealSource.INTERACTION);
        return world.getBlockState(pos).getValue(GrowLight.PROPERTY);
    }

    private static int count(LootTable table, ServerLevel world, Vec3 origin, BlockState state, ItemStack tool, long seed) {
        LootParams params = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, tool)
                .create(LootContextParamSets.BLOCK);
        int schwag = 0;
        for (ItemStack stack : table.getRandomItems(params, seed)) {
            if (stack.is(ModItems.SCHWAG)) {
                schwag += stack.getCount();
            }
        }
        return schwag;
    }

    /**
     * The Ditchweed patch places, and only beside water. Sugar cane's filter on a two-block plant is
     * new ground for this mod, and a patch whose predicate never passes generates nothing, silently.
     */
    public static void ditchweedGrowsBesideWater(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        // A 9x9 of grass at y 1 with a water channel down the middle, open air above.
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                context.setBlock(new BlockPos(x, 1, z), x == 4 ? Blocks.WATER : Blocks.GRASS_BLOCK);
                context.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                context.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        var feature = wildPatch(world, com.warlonmhite.hempdustry.world.ModPlacedFeatures.DITCHWEED_PLACED_KEY, -1);
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(42L);
        for (int i = 0; i < 20; i++) {
            feature.place(world, world.getChunkSource().getGenerator(), random, context.absolutePos(new BlockPos(4, 2, 4)));
        }
        int placed = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                BlockState state = context.getBlockState(new BlockPos(x, 2, z));
                if (state.is(ModBlocks.DITCHWEED)) {
                    placed++;
                    context.assertTrue(x == 3 || x == 5, "Ditchweed grew at x " + x + ", away from the water");
                    context.assertTrue(context.getBlockState(new BlockPos(x, 3, z)).is(ModBlocks.DITCHWEED),
                            "Ditchweed was placed without its top half");
                }
            }
        }
        context.assertTrue(placed > 0, "twenty Ditchweed patches beside a river placed nothing");
        context.succeed();
    }

    /**
     * Along a river whose biome covers only the middle of the channel (Climate Rivers' rivers, whose banks belong to
     * the land beside them), Ditchweed's river patch is taken from the water to the nearest bank of dirt at the
     * water's height, and grows there; from the same start without that step it reaches no bank. The field patch
     * there takes the same step. Climate Rivers' three rivers take those placements and vanilla's river keeps its own.
     */
    public static void ditchweedFindsTheBankOfAWideRiver(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        // A channel seven blocks wide (x 0..6) with a bank of grass one column wide at x 7, open air above.
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                context.setBlock(new BlockPos(x, 1, z), x < 7 ? Blocks.WATER : Blocks.GRASS_BLOCK);
                context.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                context.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        var placed = world.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(com.warlonmhite.hempdustry.world.ModPlacedFeatures.DITCHWEED_WIDE_RIVER_PLACED_KEY).value();
        var toBank = placed.placement().stream()
                .filter(modifier -> modifier instanceof com.warlonmhite.hempdustry.world.ModPlacementModifiers.ToBankPlacement)
                .findFirst().orElse(null);
        context.assertTrue(toBank != null, "the wide-river Ditchweed patch has no step to the bank: " + placed.placement());
        var field = world.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(com.warlonmhite.hempdustry.world.ModPlacedFeatures.DITCHWEED_WIDE_RIVER_FIELD_PLACED_KEY).value();
        context.assertTrue(field.feature().is(com.warlonmhite.hempdustry.world.ModConfiguredFeatures.DITCHWEED_FIELD_KEY)
                        && field.placement().stream().anyMatch(modifier -> modifier instanceof com.warlonmhite.hempdustry.world.ModPlacementModifiers.ToBankPlacement),
                "the wide-river Ditchweed field patch is not the field patch taken to the bank: " + field);
        // The patch itself, from wherever its start was taken.
        var feature = new net.minecraft.world.level.levelgen.placement.PlacedFeature(placed.feature(),
                placed.placement().subList(placed.placement().indexOf(toBank) + 1, placed.placement().size()));
        var generator = world.getChunkSource().getGenerator();
        var where = new net.minecraft.world.level.levelgen.placement.PlacementContext(world, generator, java.util.Optional.empty());

        // Started on the water six blocks out, past the patch's own reach of four.
        BlockPos start = context.absolutePos(new BlockPos(1, 2, 4));
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(42L);
        for (int i = 0; i < 20; i++) {
            feature.place(world, generator, random, start);
        }
        context.assertTrue(ditchweed(context) == 0, "a patch started six blocks out on the water reached the bank by itself");

        // Twenty starts taken to the bank first (a bank with a plant on it is no longer open air), then planted.
        List<BlockPos> taken = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            List<BlockPos> banks = new ArrayList<>();
            toBank.modify(where, random, start, banks::add);
            context.assertTrue(banks.size() == 1, "the step to the bank gave " + banks + " from " + start);
            // Compared in absolute positions: relativePos does not undo the room's rotation.
            BlockPos bank = banks.getFirst();
            boolean onTheBank = false;
            for (int z = 0; z < 8; z++) {
                onTheBank |= bank.equals(context.absolutePos(new BlockPos(7, 2, z)));
            }
            context.assertTrue(onTheBank, "the step to the bank went to " + bank + ", not onto the bank at x 7");
            taken.add(bank);
        }
        for (BlockPos bank : taken) {
            feature.place(world, generator, random, bank);
        }
        int grown = ditchweed(context);
        context.assertTrue(grown > 0, "twenty patches taken to the bank grew " + grown + " Ditchweed");

        // Which rivers take it: Climate Rivers' three, and not vanilla's, which keeps the plain patch.
        var biomes = world.registryAccess().lookupOrThrow(Registries.BIOME);
        java.util.Map<String, Boolean> wide = new java.util.TreeMap<>();
        for (var entry : Sweep.json(Sweep.modFiles().get("data/hempdustry/tags/worldgen/biome/ditchweed_wide_river_gen.json"))
                .getAsJsonObject().getAsJsonArray("values")) {
            wide.put(entry.isJsonObject() ? entry.getAsJsonObject().get("id").getAsString() : entry.getAsString(),
                    !entry.isJsonObject() || entry.getAsJsonObject().get("required").getAsBoolean());
        }
        for (String river : new String[]{"climaterivers:cold_river", "climaterivers:lukewarm_river", "climaterivers:warm_river"}) {
            context.assertTrue(Boolean.FALSE.equals(wide.get(river)), "#hempdustry:ditchweed_wide_river_gen does not name "
                    + river + " optionally");
        }
        String plain = Sweep.json(Sweep.modFiles().get("data/hempdustry/tags/worldgen/biome/ditchweed_gen.json")).toString();
        context.assertTrue(!plain.contains("climaterivers:"), "Climate Rivers' rivers are in #hempdustry:ditchweed_gen too");
        var river = biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.RIVER);
        context.assertTrue(river.is(com.warlonmhite.hempdustry.util.ModTags.Biomes.DITCHWEED_GEN)
                        && !river.is(com.warlonmhite.hempdustry.util.ModTags.Biomes.DITCHWEED_WIDE_RIVER_GEN),
                "vanilla's river left #hempdustry:ditchweed_gen or took the wide rivers' patch");
        context.succeed();
    }

    private static int ditchweed(GameTestHelper context) {
        int found = 0;
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                if (context.getBlockState(new BlockPos(x, 2, z)).is(ModBlocks.DITCHWEED)) {
                    found++;
                }
            }
        }
        return found;
    }

    /**
     * Ditchweed is the commonest wild strain, so it grows on the open plains too, far from any water: of the
     * features the plains carry, those that place Ditchweed together put whole plants on dry grass. Each is the
     * real feature, placed into a fresh proto-chunk the way chunk generation places it (no shape update there to
     * hide a plant that could not stand), twenty times from the middle of a flat field.
     */
    public static void ditchweedGrowsOnDryOpenGround(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var plains = level.registryAccess().lookupOrThrow(Registries.BIOME)
                .getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value();
        List<net.minecraft.world.level.levelgen.placement.PlacedFeature> ditchweed = new ArrayList<>();
        for (var step : plains.getGenerationSettings().features()) {
            for (var feature : step) {
                if (WildPlantChunkGameTest.flowerOf(level, feature.value()) == ModBlocks.DITCHWEED) {
                    ditchweed.add(feature.value());
                }
            }
        }
        context.assertTrue(!ditchweed.isEmpty(), "the plains carry no wild Ditchweed at all");

        int ground = 64;
        net.minecraft.world.level.chunk.ProtoChunk proto = WildPlantChunkGameTest.protoChunk(level,
                new net.minecraft.world.level.ChunkPos(-20000, -20000));
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = ground - 4; y < ground; y++) {
                    proto.setBlockState(new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState());
                }
                proto.setBlockState(new BlockPos(x, ground, z), Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        WildPlantChunkGameTest.primeHeightmaps(proto);
        var region = WildPlantChunkGameTest.regionOf(level, proto);
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(42L);
        BlockPos middle = proto.getPos().getMiddleBlockPosition(ground + 1);
        for (var feature : ditchweed) {
            var patch = WildPlantChunkGameTest.fromItsStart(feature);
            for (int i = 0; i < 20; i++) {
                patch.place(region, generator, random, middle);
            }
        }
        int placed = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = ground - 2; y <= ground + 4; y++) {
                    BlockPos pos = new BlockPos(proto.getPos().getBlockX(x), y, proto.getPos().getBlockZ(z));
                    BlockState state = proto.getBlockState(pos);
                    if (state.is(ModBlocks.DITCHWEED) && state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF)
                            == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
                        placed++;
                        context.assertTrue(y == ground + 1, "Ditchweed grew at y " + y + ", off the grass at y " + (ground + 1));
                        context.assertTrue(proto.getBlockState(pos.above()).is(ModBlocks.DITCHWEED),
                                "Ditchweed was placed without its top half");
                    }
                }
            }
        }
        context.assertTrue(placed > 0, "twenty of each of the plains' " + ditchweed.size()
                + " wild Ditchweed feature(s) on dry open grass placed nothing");
        context.succeed();
    }

    /** The moisture Industrial Hemp or {@code block} reads at CROP, alone or with its own kind all round. */
    private static float fieldMoisture(GameTestHelper context, net.minecraft.world.level.block.Block block, boolean packed) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                context.setBlock(CROP.offset(dx, 0, dz),
                        (dx == 0 && dz == 0) || packed ? block.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
        }
        return ((SativaCropBlock) block).fieldMoisture(context.getLevel(), context.absolutePos(CROP));
    }

    /**
     * {buds, stems, leaves, seeds, anything else} from one roll. "Buds" is any item whose id ends in
     * {@code _buds}, so a bud of any strain — or of a strain added later — fails the fibre crop.
     */
    private static int[] harvest(GameTestHelper context, LootTable table, ServerLevel world, Vec3 origin,
                                 BlockState state, ItemStack tool, long seed) {
        LootParams params = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, tool)
                .create(LootContextParamSets.BLOCK);
        int[] counts = new int[5];
        for (ItemStack stack : table.getRandomItems(params, seed)) {
            if (BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().endsWith("_buds")) {
                counts[0] += stack.getCount();
            } else if (stack.is(ModItems.HEMP_STEM)) {
                counts[1] += stack.getCount();
            } else if (stack.is(ModItems.HEMP_LEAF)) {
                counts[2] += stack.getCount();
            } else if (stack.is(ModItems.INDUSTRIAL_HEMP_SEEDS)) {
                counts[3] += stack.getCount();
            } else if (!stack.is(ModItems.DUD_WEED_SEEDS)) {
                // Everything else is schwag, but for the sport's seed, a pool of its own
                // (DudWeedGameTest#industrialHempSportsDudWeed).
                counts[4] += stack.getCount();
            }
        }
        context.assertTrue(counts[0] == 0, "Industrial Hemp dropped " + counts[0] + " buds");
        return counts;
    }

    /**
     * A wild patch as 26.1 writes it: the placed feature from {@code from} placement steps before its
     * scatter on. {@code -1} keeps the tries, so it is the patch from its centre; {@code +1} starts
     * after the scatter, so it is one plant and the filters it must pass.
     */
    private static net.minecraft.world.level.levelgen.placement.PlacedFeature wildPatch(ServerLevel world,
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> key, int from) {
        var placed = world.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(key).value();
        int scatter = 0;
        while (!(placed.placement().get(scatter) instanceof net.minecraft.world.level.levelgen.placement.OffsetPlacement)) {
            scatter++;
        }
        return new net.minecraft.world.level.levelgen.placement.PlacedFeature(placed.feature(),
                placed.placement().subList(scatter + from, placed.placement().size()));
    }
}
