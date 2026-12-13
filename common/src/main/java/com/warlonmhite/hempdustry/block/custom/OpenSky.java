package com.warlonmhite.hempdustry.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The open sky as the later lines read it, on a line whose End has none. Minecraft 1.21.1 builds the End with no
 * sky light ({@code DimensionType#hasSkyLight} false; true from 1.21.2), so vanilla's {@code canSeeSky} and raw
 * brightness read every block of it as a cave: Ender Haze, which lives by the open End's sky, could neither be
 * planted nor stand on open end stone, and every plant there read shade and still air.
 *
 * <p>In a dimension with neither sky light nor a ceiling (the End) a block sees the sky when it and every block above
 * it let sky light straight down ({@code propagatesSkylightDown}: glass and air do, leaves, water and roofs do not),
 * as sky light 15 would, and its raw brightness is then the full sky's. Everywhere else both read exactly as
 * vanilla's. The column is walked up to the world-surface heightmap only, so an open plant costs no reads.
 */
public final class OpenSky {
    /** The raw brightness of the open sky, by day; the End's clock stands still, so it is day there. */
    public static final int FULL_SKY = 15;

    private OpenSky() {
    }

    /** {@code canSeeSky}, with the open sky of an unlit, open dimension (the End on this line) counted. */
    public static boolean sees(LevelReader world, BlockPos pos) {
        return world.canSeeSky(pos) || unlitAndOpen(world) && columnClear(world, pos);
    }

    /** {@code getRawBrightness(pos, 0)}, with the open sky of an unlit, open dimension read as the full sky. */
    public static int rawBrightness(LevelReader world, BlockPos pos) {
        int raw = world.getRawBrightness(pos, 0);
        return raw < FULL_SKY && unlitAndOpen(world) && columnClear(world, pos) ? FULL_SKY : raw;
    }

    private static boolean unlitAndOpen(LevelReader world) {
        DimensionType type = world.dimensionType();
        return !type.hasSkyLight() && !type.hasCeiling();
    }

    private static boolean columnClear(LevelReader world, BlockPos pos) {
        int top = world.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int y = pos.getY(); y < top; y++) {
            at.setY(y);
            if (!world.getBlockState(at).propagatesSkylightDown(world, at)) {
                return false;
            }
        }
        return true;
    }
}
