package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.BlockColumnFeature;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.BlockColumnConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import com.warlonmhite.hempdustry.world.ModPlacedFeatures;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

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
 * configured {@code block_column} features (each wild patch's plant) placed into it through vanilla's {@link WorldGenRegion}, then the
 * chunk made live the way vanilla makes it ({@link LevelChunk} from the proto-chunk, every placeholder
 * promoted), with the log read the while. The only stand-in is the chunk holder that hands the region its
 * one chunk; the chunk is never added to the world.
 */
public final class WildPlantChunkGameTest {
    private static final String WARNING = "Tried to load a block entity";

    private WildPlantChunkGameTest() {
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aWildPlantLoadsWithoutAWarning(GameTestHelper context) {
        ServerLevel nether = context.getLevel().getServer().getLevel(Level.NETHER);
        context.assertTrue(nether != null, "this server has no Nether, so this proves nothing");
        List<String> warnings = new ArrayList<>();
        List<String> checked = new ArrayList<>();
        var appender = new AbstractAppender("hempdustry-wild-plant-chunk", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.contains(WARNING) && line.contains(Hempdustry.MOD_ID + ":")) {
                    warnings.add(line);
                }
            }
        };
        appender.start();
        Logger root = (Logger) LogManager.getRootLogger();
        root.addAppender(appender);
        try {
            int chunk = 0;
            for (var feature : nether.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).listElements().toList()) {
                if (!feature.key().location().getNamespace().equals(Hempdustry.MOD_ID)
                        || !(feature.value().config() instanceof RandomPatchConfiguration patch)) {
                    continue;
                }
                ConfiguredFeature<?, ?> plant = patch.feature().value().feature().value();
                if (!(plant.feature() instanceof BlockColumnFeature)) {
                    continue;
                }
                String name = feature.key().location().getPath();
                checked.add(name);
                generateAndLoad(context, nether, plant, name, new ChunkPos(20000 + 2 * chunk++, 20000));
            }
            overwriteARoot(context, nether, new ChunkPos(20000 + 2 * chunk, 20000));
        } finally {
            root.removeAppender(appender);
            appender.stop();
        }
        context.assertTrue(checked.containsAll(List.of("warped_kush", "crimson", "ender_haze", "beldia")),
                "the wild plants of several blocks are not all patches of block columns any more, so this test misses some: "
                        + checked);
        context.assertTrue(warnings.isEmpty(), "a wild plant generated with its chunk warns when the chunk loads ("
                + warnings.size() + " lines), first: " + (warnings.isEmpty() ? "" : warnings.get(0)));
        context.succeed();
    }

    /**
     * A wild plant of several blocks stands whole in a gap exactly as high as it is. Vanilla's block column looks one
     * block past its own end before it places, and cuts the column short when that block is taken: under a low ceiling a
     * plant generated as a lone root, which broke at its first shape update, often as the chunk loaded, and left
     * its record's placeholder on the air. The filter of its patch has already asked for air for every block of it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aWildPlantFitsAGapOfItsOwnHeight(GameTestHelper context) {
        ServerLevel nether = context.getLevel().getServer().getLevel(Level.NETHER);
        context.assertTrue(nether != null, "this server has no Nether, so this proves nothing");
        List<String> cut = new ArrayList<>();
        int checked = 0;
        for (var feature : nether.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).listElements().toList()) {
            if (!feature.key().location().getNamespace().equals(Hempdustry.MOD_ID)
                    || !(feature.value().config() instanceof RandomPatchConfiguration patch)) {
                continue;
            }
            ConfiguredFeature<?, ?> plant = patch.feature().value().feature().value();
            if (!(plant.config() instanceof BlockColumnConfiguration column)) {
                continue;
            }
            ProtoChunk proto = protoChunk(nether, new ChunkPos(20000 + 2 * checked++, 20100));
            BlockPos origin = proto.getPos().getMiddleBlockPosition(100);
            int height = column.layers().size();
            BlockPos past = origin.relative(column.direction(), height);
            proto.setBlockState(past, Blocks.STONE.defaultBlockState(), false);
            WorldGenRegion region = regionOf(nether, proto);
            plant.place(region, nether.getChunkSource().getGenerator(), region.getRandom(), origin);
            int stands = 0;
            while (stands < height && !proto.getBlockState(origin.relative(column.direction(), stands)).isAir()) {
                stands++;
            }
            if (stands < height || !proto.getBlockState(past).is(Blocks.STONE)) {
                cut.add(feature.key().location().getPath() + ": " + stands + " of " + height + " blocks, then "
                        + proto.getBlockState(past));
            }
        }
        context.assertTrue(checked >= 5, "only " + checked + " wild plants are block columns, so this test misses some");
        context.assertTrue(cut.isEmpty(), "wild plants cut short in a gap of their own height: " + cut);
        context.succeed();
    }

    /** The ground under the roof in {@link #aWildPatchStartsUnderTheCanopy}, and the leaves' lowest layer. */
    private static final int GROUND = 64;
    private static final int CANOPY = 70;

    /**
     * A wild flower of the jungle, the swamp, the cherry grove or the savanna starts its patch on the ground under the
     * trees, never on their leaves. A patch scatters its plants a few blocks up or down from where it starts, so one started on a
     * canopy's top reaches only leaves and air, and the whole patch places nothing: the {@code MOTION_BLOCKING}
     * heightmap counts leaves, {@code MOTION_BLOCKING_NO_LEAVES} does not.
     *
     * <p>Generated as chunk generation does it: a fresh proto-chunk of grass under a closed roof of leaves, its
     * heightmaps primed as the features step primes them, and each strain's real placed feature asked for its start
     * through its own heightmap, then placed there. Its chunk spread and rarity roll are left out (they decide only
     * which column and how often), and so is its biome filter, since the proto-chunk is plains.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aWildPatchStartsUnderTheCanopy(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var placedFeatures = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        List<ResourceKey<PlacedFeature>> underTrees = List.of(ModPlacedFeatures.INDICA_PLACED_KEY,
                ModPlacedFeatures.CHERRY_WINE_PLACED_KEY, ModPlacedFeatures.WHITE_WIDOW_PLACED_KEY,
                ModPlacedFeatures.SATIVA_PLACED_KEY);
        int chunk = 0;
        for (ResourceKey<PlacedFeature> key : underTrees) {
            PlacedFeature placed = placedFeatures.getOrThrow(key).value();
            List<HeightmapPlacement> heightmaps = placed.placement().stream()
                    .filter(HeightmapPlacement.class::isInstance).map(HeightmapPlacement.class::cast).toList();
            context.assertTrue(heightmaps.size() == 1, key.location() + " starts on " + heightmaps.size()
                    + " heightmaps, so this test does not know where it starts");
            Block flower = placed.feature().value().config() instanceof RandomFeatureConfiguration selector
                    && selector.defaultFeature.value().feature().value().config() instanceof RandomPatchConfiguration patch
                    && patch.feature().value().feature().value().config() instanceof SimpleBlockConfiguration simple
                    ? simple.toPlace().getState(RandomSource.create(0L), BlockPos.ZERO).getBlock() : null;
            context.assertTrue(flower != null, key.location() + " is not a small-or-big patch of one flower any more");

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
            PlacementContext placing = new PlacementContext(region, generator, Optional.of(placed));
            RandomSource random = RandomSource.create(7L);
            // The chunk's middle: a patch spreads six blocks round its start, so it stays inside the one chunk.
            BlockPos middle = proto.getPos().getMiddleBlockPosition(0);
            for (int i = 0; i < 20; i++) {
                heightmaps.get(0).getPositions(placing, random, middle)
                        .forEach(start -> placed.feature().value().place(region, generator, random, start));
            }

            int onTheGround = 0;
            List<BlockPos> elsewhere = new ArrayList<>();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = GROUND - 4; y <= CANOPY + 6; y++) {
                        BlockPos pos = new BlockPos(proto.getPos().getBlockX(x), y, proto.getPos().getBlockZ(z));
                        if (proto.getBlockState(pos).is(flower)) {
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
            context.assertTrue(elsewhere.isEmpty(), "wild " + key.location() + " grew off the ground at " + elsewhere);
            context.assertTrue(onTheGround > 0, "twenty wild " + key.location()
                    + " patches under a closed roof of leaves placed nothing on the grass below it");
        }
        context.succeed();
    }

    /** Places {@code feature} in a fresh proto-chunk at {@code at} as chunk generation does, then makes it live. */
    private static void generateAndLoad(GameTestHelper context, ServerLevel level,
            ConfiguredFeature<?, ?> feature, String name, ChunkPos at) {
        ProtoChunk proto = protoChunk(level, at);
        WorldGenRegion region = regionOf(level, proto);
        BlockPos origin = at.getMiddleBlockPosition(100);
        context.assertTrue(feature.place(region, level.getChunkSource().getGenerator(), region.getRandom(), origin),
                "the wild " + name + " feature placed nothing in an empty chunk");

        List<BlockPos> roots = new ArrayList<>();
        List<BlockPos> plant = new ArrayList<>();
        for (int dy = -8; dy <= 8; dy++) {
            BlockPos pos = origin.above(dy);
            BlockState state = proto.getBlockState(pos);
            if (!state.isAir()) {
                plant.add(pos);
                if (state.getBlock() instanceof EntityBlock block && block.newBlockEntity(pos, state) != null) {
                    roots.add(pos);
                }
            }
        }
        context.assertTrue(plant.size() > 1, "the wild " + name + " is one block tall, so this proves nothing");
        context.assertTrue(roots.size() == 1, "the wild " + name + " has " + roots.size() + " blocks that keep a record");

        LevelChunk live = new LevelChunk(level, proto, null);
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
        BlockPos pos = at.getMiddleBlockPosition(100);
        BlockState root = ModBlocks.INDICA_CROP.defaultBlockState();
        region.setBlock(pos, root, Block.UPDATE_ALL);
        context.assertTrue(proto.getBlockEntityNbt(pos) != null, "test setup: a plant's root left no placeholder in its proto-chunk");
        region.setBlock(pos, root.setValue(IndicaCropBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        context.assertTrue(proto.getBlockEntityNbt(pos) == null,
                "a plant's tip written over its root in generation kept the root's placeholder");
        new LevelChunk(level, proto, null);
    }

    /** A fresh proto-chunk at {@code at}, one step short of its features, as chunk generation hands it over. */
    static ProtoChunk protoChunk(ServerLevel level, ChunkPos at) {
        ProtoChunk proto = new ProtoChunk(at, UpgradeData.EMPTY, level,
                level.registryAccess().registryOrThrow(Registries.BIOME), null);
        proto.setPersistedStatus(ChunkStatus.FEATURES.getParent());
        return proto;
    }

    /**
     * Vanilla's {@link WorldGenRegion} for the features step of {@code proto} alone: what a feature and its
     * placement see while that chunk generates. Its neighbours are out of reach.
     */
    static WorldGenRegion regionOf(ServerLevel level, ProtoChunk proto) {
        ChunkPos at = proto.getPos();
        GenerationChunkHolder holder = new GenerationChunkHolder(at) {
            @Override
            public ChunkAccess getChunkIfPresentUnchecked(ChunkStatus status) {
                return proto;
            }

            @Override
            public int getTicketLevel() {
                return 0;
            }

            @Override
            public int getQueueLevel() {
                return 0;
            }
        };
        return new WorldGenRegion(level, StaticCache2D.create(at.x, at.z, 0, (x, z) -> holder),
                ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES), proto);
    }
}
