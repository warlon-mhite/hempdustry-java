package com.warlonmhite.hempdustry.world.gen;

import com.mojang.serialization.Codec;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;

/**
 * A patch of a wild plant whose spot vanilla's random patch cannot describe: a plant of several blocks, set
 * down whole, or one that wants something else than air and ground.
 *
 * <p>The newer lines build these from vanilla parts, a random patch of a block column with a filter on each
 * plant. Minecraft 1.16.5 has neither the column nor the filter, so this feature asks the same questions in
 * the same order: {@code count} tries (the configuration), each a random offset within {@code spread}
 * across and {@code ySpread} up or down, and a plant wherever {@link Plant#fits} says so.
 *
 * <p>The spot is asked for directly rather than through {@code canSurvive}: a crop's survival also reads light,
 * and worldgen has none yet.
 */
public class WildPatchFeature extends Feature<CountConfiguration> {

    /** One wild plant: where it may stand, and the blocks it is made of. */
    public interface Plant {
        boolean fits(WorldGenLevel level, BlockPos pos);

        void place(WorldGenLevel level, BlockPos pos);
    }

    private final int spread;
    private final int ySpread;
    private final Plant plant;

    public WildPatchFeature(Codec<CountConfiguration> codec, int spread, int ySpread, Plant plant) {
        super(codec);
        this.spread = spread;
        this.ySpread = ySpread;
        this.plant = plant;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, Random random, BlockPos origin,
                         CountConfiguration config) {
        int tries = config.count().sample(random);
        int placed = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            pos.setWithOffset(origin, offset(random, spread), offset(random, ySpread), offset(random, spread));
            if (plant.fits(level, pos)) {
                plant.place(level, pos.immutable());
                placed++;
            }
        }
        return placed > 0;
    }

    /** Vanilla's own scatter: most tries near the centre. */
    private static int offset(Random random, int spread) {
        return random.nextInt(spread + 1) - random.nextInt(spread + 1);
    }

    /** Whether {@code pos} is plain air, which no plant of a patch grows over. */
    static boolean isAir(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.AIR);
    }

    /** Sets a block of a plant with vanilla's worldgen flags: no neighbour updates while the chunk is built. */
    static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }
}
