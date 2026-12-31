package com.warlonmhite.hempdustry.world;

import com.mojang.serialization.Codec;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.util.ModTags;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneDecoratorConfiguration;
import net.minecraft.world.level.levelgen.placement.BaseHeightmapDecorator;
import net.minecraft.world.level.levelgen.placement.DecorationContext;
import net.minecraft.world.level.levelgen.placement.FeatureDecorator;

/** The placements of the newer lines that 1.16.5's vanilla decorators do not have. */
public class ModPlacementModifiers {

    /** The ground under the leaves: vanilla decorates on the heightmap that counts them, and on no other. */
    public static final FeatureDecorator<NoneDecoratorConfiguration> UNDER_CANOPY = register("under_canopy",
            new UnderCanopyDecorator(NoneDecoratorConfiguration.CODEC));

    /** Just under a crimson canopy, found by scanning up from random points of the chunk. */
    public static final FeatureDecorator<CountConfiguration> UNDER_CRIMSON_CANOPY = register("under_crimson_canopy",
            new CrimsonCanopyDecorator(CountConfiguration.CODEC));

    public static void registerPlacementModifiers() {
        Hempdustry.LOGGER.info("Registering Placement Modifiers for " + Hempdustry.MOD_ID);
    }

    private static <D extends FeatureDecorator<?>> D register(String name, D decorator) {
        return Registry.register(Registry.DECORATOR, new ResourceLocation(Hempdustry.MOD_ID, name), decorator);
    }

    /** Vanilla's heightmap decorator, on the terrain below the leaves. */
    private static final class UnderCanopyDecorator extends BaseHeightmapDecorator<NoneDecoratorConfiguration> {
        private UnderCanopyDecorator(Codec<NoneDecoratorConfiguration> codec) {
            super(codec);
        }

        @Override
        protected Heightmap.Types type(NoneDecoratorConfiguration config) {
            return Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        }
    }

    /**
     * {@code count} scans in the chunk, each from a random point of the column straight up through air, for the
     * first canopy block within {@value #REACH}; the position is one block under it. A scan that meets anything
     * else first (netherrack, a stem, roots) finds nothing. It is how the newer lines' vanilla places its cave
     * vines, which 1.16.5 has no decorator for.
     */
    private static final class CrimsonCanopyDecorator extends FeatureDecorator<CountConfiguration> {
        private static final int REACH = 12;

        private CrimsonCanopyDecorator(Codec<CountConfiguration> codec) {
            super(codec);
        }

        @Override
        public Stream<BlockPos> getPositions(DecorationContext context, Random random, CountConfiguration config,
                                             BlockPos origin) {
            return IntStream.range(0, config.count().sample(random)).mapToObj(scan -> {
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(origin.getX() + random.nextInt(16),
                        random.nextInt(256), origin.getZ() + random.nextInt(16));
                for (int step = 0; step <= REACH && pos.getY() < 256; step++) {
                    if (context.getBlockState(pos).is(ModTags.Blocks.CRIMSON_CANOPY)) {
                        return step == 0 ? null : pos.below().immutable();
                    }
                    if (!context.getBlockState(pos).isAir()) {
                        return null;
                    }
                    pos.move(0, 1, 0);
                }
                return null;
            }).filter(pos -> pos != null);
        }
    }
}
