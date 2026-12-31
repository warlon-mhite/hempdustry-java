package com.warlonmhite.hempdustry.test;

import java.util.Arrays;
import com.warlonmhite.hempdustry.block.custom.RecordOnTheRoot;
import com.warlonmhite.hempdustry.world.gen.WildPatchFeature;
import com.warlonmhite.hempdustry.world.gen.BeldiaPatchFeature;
import net.minecraft.world.level.chunk.ChunkBiomeContainer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.DecorationContext;
import net.minecraft.world.level.levelgen.placement.ConfiguredDecorator;
import net.minecraft.world.level.levelgen.placement.BaseHeightmapDecorator;
import net.minecraft.world.level.levelgen.feature.configurations.DecoratedFeatureConfiguration;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceKey;
import com.warlonmhite.hempdustry.world.ModPlacedFeatures;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import com.google.common.collect.ImmutableList;
import java.util.Random;
import com.warlonmhite.hempdustry.util.BlockFlags;
import net.minecraft.core.Registry;

/**
 * A wild plant of several blocks, generated with its chunk, loads without a word in the log, and its root
 * keeps its record.
 *
 * <p>A live world never shows this: placing a feature in a loaded level, as the other wild-plant tests do,
 * goes through {@code LevelChunk}, which asks the block for its block entity at once. Real chunk generation
 * writes into a {@link ProtoChunk} through a {@link WorldGenRegion} instead, and there vanilla only leaves a
 * placeholder ({@code "DUMMY"}) for every block that can hold a block entity, to be made when the chunk
 * goes live. A plant keeps its record on its root alone, so a placeholder on any other of its blocks finds
 * no block entity to make and vanilla warns, once per block, when the chunk loads.
 *
 * <p>Two writes on one block (overlapping features) must not leave a root's placeholder under another block of a
 * plant either: vanilla clears an older one only under a block that says it keeps none.
 *
 * <p>So this test generates the real thing, as far as a test can: a fresh nether proto-chunk, the mod's own
 * multi-block wild plants placed into it by their own features through vanilla's {@link WorldGenRegion}, then the
 * chunk made live the way vanilla makes it ({@link LevelChunk} from the proto-chunk, every placeholder
 * promoted), with the log read the while. The region holds the one chunk, and the chunk is never added to the world.
 */
public final class WildPlantChunkGameTest {
    /** What both of vanilla's warnings for a placeholder with nothing under it start with. */
    private static final String WARNING = "Tried to load a ";

    private WildPlantChunkGameTest() {
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aWildPlantLoadsWithoutAWarning(GameTestHelper context) {
        ServerLevel nether = context.getLevel().getServer().getLevel(Level.NETHER);
        context.assertTrue(nether != null, "this server has no Nether, so this proves nothing");
        List<String> warnings = new ArrayList<>();
        List<String> checked = new ArrayList<>();
        var appender = new AbstractAppender("hempdustry-wild-plant-chunk", null, null) {
            @Override
            public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.contains(WARNING) && line.contains("block entity") && line.contains(Hempdustry.MOD_ID + ":")) {
                    warnings.add(line);
                }
            }
        };
        appender.start();
        Logger root = (Logger) LogManager.getRootLogger();
        root.addAppender(appender);
        try {
            int chunk = 0;
            for (var feature : nether.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY).entrySet()) {
                if (!feature.getKey().location().getNamespace().equals(Hempdustry.MOD_ID)) {
                    continue;
                }
                String name = feature.getKey().location().getPath();
                ConfiguredFeature<?, ?> patch = feature.getValue();
                if (patch.feature() instanceof WildPatchFeature) {
                    // The plant alone, without the questions the patch asks of its spot: the chunk is empty.
                    checked.add(name);
                    WildPatchFeature.Plant plant = Wild.plantOf(patch);
                    generateAndLoad(context, nether, name, new ChunkPos(20000 + 2 * chunk++, 20000), (region, origin) -> {
                        plant.place(region, origin);
                        return true;
                    });
                } else if (patch.feature() instanceof BeldiaPatchFeature) {
                    // Its feature asks and plants in one, so its one good spot is laid out for it: sand beside water.
                    checked.add(name);
                    generateAndLoad(context, nether, name, new ChunkPos(20000 + 2 * chunk++, 20000), (region, origin) -> {
                        region.setBlock(origin.below(), Blocks.SAND.defaultBlockState(), 2);
                        region.setBlock(origin.below().east(), Blocks.WATER.defaultBlockState(), 2);
                        boolean placed = false;
                        for (int i = 0; i < 200 && !placed; i++) {
                            placed = patch.place(region, nether.getChunkSource().getGenerator(), region.getRandom(), origin);
                        }
                        return placed;
                    });
                }
            }
            overwriteARoot(context, nether, new ChunkPos(20000 + 2 * chunk, 20000));
        } finally {
            root.removeAppender(appender);
            appender.stop();
        }
        context.assertTrue(checked.containsAll(ImmutableList.of("warped_kush", "crimson", "ender_haze", "beldia")),
                "the wild plants of several blocks are not all patches of the mod's own features any more, so this test misses some: "
                        + checked);
        context.assertTrue(warnings.isEmpty(), "a wild plant generated with its chunk warns when the chunk loads ("
                + warnings.size() + " lines), first: " + (warnings.isEmpty() ? "" : warnings.get(0)));
        context.succeed();
    }

    /** The ground under the roof in {@link #aWildPatchStartsUnderTheCanopy}, and the leaves' lowest layer. */
    private static final int GROUND = 64;
    private static final int CANOPY = 70;

    /**
     * A wild flower of the jungle, the swamp, the flower forest or the savanna starts its patch on the ground under the
     * trees, never on their leaves. A patch scatters its plants a few blocks up or down from where it starts, so one started on a
     * canopy's top reaches only leaves and air, and the whole patch places nothing: the {@code MOTION_BLOCKING}
     * heightmap counts leaves, {@code MOTION_BLOCKING_NO_LEAVES} does not.
     *
     * <p>Generated as chunk generation does it: a fresh proto-chunk of grass under a closed roof of leaves, its
     * heightmaps primed as the features step primes them, and each strain's real placement asked for its start
     * through its own heightmap, then its patch placed there. Its chunk spread and rarity roll are left out (they
     * decide only which column and how often).
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aWildPatchStartsUnderTheCanopy(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        var generator = level.getChunkSource().getGenerator();
        List<ResourceKey<ConfiguredFeature<?, ?>>> underTrees = ImmutableList.of(ModPlacedFeatures.INDICA_PLACED_KEY,
                ModPlacedFeatures.CHERRY_WINE_PLACED_KEY, ModPlacedFeatures.SATIVA_PLACED_KEY);
        int chunk = 0;
        for (ResourceKey<ConfiguredFeature<?, ?>> key : underTrees) {
            // A placement on 1.16.5 is the patch inside its decorators, the outermost (the rarity) first.
            List<ConfiguredDecorator<?>> heightmaps = new ArrayList<>();
            ConfiguredFeature<?, ?> inside = Wild.feature(level, key);
            while (inside.config() instanceof DecoratedFeatureConfiguration decorated) {
                if (Wild.decoratorOf(decorated.decorator) instanceof BaseHeightmapDecorator) {
                    heightmaps.add(decorated.decorator);
                }
                inside = decorated.feature.get();
            }
            ConfiguredFeature<?, ?> patch = inside;
            context.assertTrue(heightmaps.size() == 1, key + " starts on " + heightmaps.size()
                    + " heightmaps, so this test does not know where it starts");
            Block flower = patch.config() instanceof RandomFeatureConfiguration
                    && Wild.small(patch).config() instanceof RandomPatchConfiguration small
                    ? small.stateProvider.getState(new Random(0L), BlockPos.ZERO).getBlock() : null;
            context.assertTrue(flower != null, key + " is not a small-or-big patch of one flower any more");

            ProtoChunk proto = protoChunk(level, new ChunkPos(-20000 - 2 * chunk++, 20000));
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = GROUND - 4; y < GROUND; y++) {
                        proto.setBlockState(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), false);
                    }
                    proto.setBlockState(new BlockPos(x, GROUND, z), Blocks.GRASS_BLOCK.defaultBlockState(), false);
                    for (int y = CANOPY; y < CANOPY + 2; y++) {
                        proto.setBlockState(new BlockPos(x, y, z), Blocks.JUNGLE_LEAVES.defaultBlockState(), false);
                    }
                }
            }
            Heightmap.primeHeightmaps(proto, EnumSet.of(Heightmap.Types.MOTION_BLOCKING,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE));
            WorldGenRegion region = regionOf(level, proto);
            DecorationContext placing = new DecorationContext(region, generator);
            Random random = new Random(7L);
            // The chunk's middle: a patch spreads six blocks round its start, so it stays inside the one chunk.
            BlockPos middle = Wild.middle(proto.getPos(), 0);
            for (int i = 0; i < 20; i++) {
                heightmaps.get(0).getPositions(placing, random, middle)
                        .forEach(start -> patch.place(region, generator, random, start));
            }

            int onTheGround = 0;
            List<BlockPos> elsewhere = new ArrayList<>();
            List<BlockPos> halves = new ArrayList<>();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = GROUND - 4; y <= CANOPY + 6; y++) {
                        BlockPos pos = new BlockPos(proto.getPos().getMinBlockX() + x, y, proto.getPos().getMinBlockZ() + z);
                        if (proto.getBlockState(pos).is(flower)) {
                            // A two-tall flower set down as one block is its foot alone, for as long as nothing touches it.
                            if (flower instanceof DoublePlantBlock
                                    && proto.getBlockState(pos).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER
                                    && !proto.getBlockState(pos.above()).is(flower)) {
                                halves.add(pos);
                            }
                            if (y == GROUND + 1 || y == GROUND + 2 && proto.getBlockState(pos.below()).is(flower)
                                    && proto.getBlockState(pos).hasProperty(DoublePlantBlock.HALF)) {
                                onTheGround++;
                            } else {
                                elsewhere.add(pos);
                            }
                        }
                    }
                }
            }
            context.assertTrue(elsewhere.isEmpty(), "wild " + key + " grew off the ground at " + elsewhere);
            context.assertTrue(halves.isEmpty(), "wild " + key + " grew without its top half at " + halves);
            context.assertTrue(onTheGround > 0, "twenty wild " + key.location()
                    + " patches under a closed roof of leaves placed nothing on the grass below it");
        }
        context.succeed();
    }

    /** Sets a wild plant down at a spot through a region, as its feature does; whether it stands there. */
    @FunctionalInterface
    private interface Planting {
        boolean plant(WorldGenRegion region, BlockPos origin);
    }

    /** Plants {@code name} in a fresh proto-chunk at {@code at} as chunk generation does, then makes it live. */
    private static void generateAndLoad(GameTestHelper context, ServerLevel level, String name, ChunkPos at, Planting planting) {
        ProtoChunk proto = protoChunk(level, at, Biomes.DESERT);
        WorldGenRegion region = regionOf(level, proto);
        BlockPos origin = Wild.middle(at, 100);
        context.assertTrue(planting.plant(region, origin), "the wild " + name + " feature placed nothing in an empty chunk");

        List<BlockPos> roots = new ArrayList<>();
        List<BlockPos> plant = new ArrayList<>();
        for (int dy = -8; dy <= 8; dy++) {
            BlockPos pos = origin.above(dy);
            BlockState state = proto.getBlockState(pos);
            if (state.getBlock() instanceof RecordOnTheRoot crop) {
                plant.add(pos);
                if (crop.holdsRecord(state)) {
                    roots.add(pos);
                }
            }
        }
        context.assertTrue(plant.size() > 1, "the wild " + name + " is one block tall, so this proves nothing");
        context.assertTrue(roots.size() == 1, "the wild " + name + " has " + roots.size() + " blocks that keep a record");

        LevelChunk live = new LevelChunk(level, proto);
        for (BlockPos pos : plant) {
            BlockEntity entity = live.getBlockEntity(pos);
            boolean isRoot = pos.equals(roots.get(0));
            context.assertTrue(isRoot == entity instanceof PlantRecordBlockEntity,
                    "the wild " + name + "'s " + (isRoot ? "root has no record" : "block at " + pos + " has " + entity)
                            + " once its chunk is live");
        }
    }

    /**
     * Two generation writes on one block, as overlapping features make them: a plant's root, then another block
     * of a plant. The root's placeholder goes with it, as vanilla takes one away under a block that keeps none.
     */
    private static void overwriteARoot(GameTestHelper context, ServerLevel level, ChunkPos at) {
        ProtoChunk proto = protoChunk(level, at);
        WorldGenRegion region = regionOf(level, proto);
        BlockPos pos = Wild.middle(at, 100);
        BlockState root = ModBlocks.INDICA_CROP.defaultBlockState();
        region.setBlock(pos, root, BlockFlags.UPDATE_ALL);
        context.assertTrue(proto.getBlockEntityNbt(pos) != null, "test setup: a plant's root left no placeholder in its proto-chunk");
        region.setBlock(pos, root.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER), BlockFlags.UPDATE_ALL);
        context.assertTrue(proto.getBlockEntityNbt(pos) == null,
                "a plant's tip written over its root in generation kept the root's placeholder");
        new LevelChunk(level, proto);
    }

    /** A fresh proto-chunk of plains at {@code at}, one step short of its features, as chunk generation hands it over. */
    static ProtoChunk protoChunk(ServerLevel level, ChunkPos at) {
        return protoChunk(level, at, Biomes.PLAINS);
    }

    private static ProtoChunk protoChunk(ServerLevel level, ChunkPos at, ResourceKey<Biome> biome) {
        ProtoChunk proto = new ProtoChunk(at, UpgradeData.EMPTY);
        Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY);
        Biome[] cells = new Biome[ChunkBiomeContainer.BIOMES_SIZE];
        Arrays.fill(cells, biomes.getOrThrow(biome));
        proto.setBiomes(new ChunkBiomeContainer(biomes, cells));
        proto.setStatus(ChunkStatus.FEATURES.getParent());
        return proto;
    }

    /**
     * Vanilla's {@link WorldGenRegion} for the features step of {@code proto} alone: what a feature and its
     * placement see while that chunk generates. Its neighbours are out of reach.
     */
    static WorldGenRegion regionOf(ServerLevel level, ProtoChunk proto) {
        // The one chunk as a square of one, as this version's chunk generation hands its seventeen by seventeen over.
        return new WorldGenRegion(level, ImmutableList.of(proto));
    }
}
