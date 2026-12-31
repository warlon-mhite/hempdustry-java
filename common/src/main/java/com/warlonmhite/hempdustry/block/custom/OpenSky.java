package com.warlonmhite.hempdustry.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The open sky as the later lines read it, on a line whose End has none. Minecraft 1.21.1 builds the End with no
 * sky light ({@code DimensionType#hasSkyLight} false; true from 1.21.2), so vanilla's {@code canSeeSky} and raw
 * brightness read every block of it as a cave: Ender Haze, which lives by the open End's sky, could neither be
 * planted nor stand on open end stone, and every plant there read shade and still air.
 *
 * <p>In the End a block sees the sky when full sky light would reach it, by vanilla's own rule for where the
 * column of full sky light stops ({@code ChunkSkyLightSources#isEdgeOccluded}): walking down from the top, the
 * light stops at the first block that dims light at all ({@code getLightBlock}: leaves, water and solid blocks
 * do, air and glass do not), or where the face between two blocks is closed by their occlusion shapes (a slab's
 * or a stair's full face). Its raw brightness is then the full sky's. The column is walked from the world-surface
 * heightmap down to the block, so an open plant costs a read or two.
 *
 * <p>Only a dimension of the End's own type ({@code minecraft:the_end}) is read this way: that type is the one
 * the later Minecrafts gave sky light. Any other dimension, a modded one with neither sky light nor a ceiling
 * included, reads exactly as vanilla's here, as it does on the later lines.
 */
public final class OpenSky {
    /** The raw brightness of the open sky, by day; the End's clock stands still, so it is day there. */
    public static final int FULL_SKY = 15;

    private OpenSky() {
    }

    /** {@code canSeeSky}, with the open sky of this Minecraft's unlit End counted. */
    public static boolean sees(LevelReader world, BlockPos pos) {
        return world.canSeeSky(pos) || unlitEnd(world) && columnClear(world, pos);
    }

    /** {@code getRawBrightness(pos, 0)}, with the open sky of this Minecraft's unlit End read as the full sky. */
    public static int rawBrightness(LevelReader world, BlockPos pos) {
        int raw = world.getRawBrightness(pos, 0);
        return raw < FULL_SKY && unlitEnd(world) && columnClear(world, pos) ? FULL_SKY : raw;
    }

    private static boolean unlitEnd(LevelReader world) {
        // The dimension type that holds the dragon's fight is the End's; 1.16.5 gives its key to no reader of a chunk.
        DimensionType type = world.dimensionType();
        return !type.hasSkyLight() && type.createDragonFight();
    }

    private static boolean columnClear(LevelReader world, BlockPos pos) {
        int top = world.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos(pos.getX(), top, pos.getZ());
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
        BlockState aboveState = world.getBlockState(above);
        for (int y = top - 1; y >= pos.getY(); y--) {
            below.set(pos.getX(), y, pos.getZ());
            BlockState belowState = world.getBlockState(below);
            if (edgeOccluded(world, above, aboveState, below, belowState)) {
                return false;
            }
            above.set(below);
            aboveState = belowState;
        }
        return true;
    }

    /** Vanilla's {@code ChunkSkyLightSources#isEdgeOccluded}: whether full sky light stops between two blocks. */
    private static boolean edgeOccluded(BlockGetter world, BlockPos above, BlockState aboveState, BlockPos below,
                                        BlockState belowState) {
        return belowState.getLightBlock(world, below) != 0
                || Shapes.faceShapeOccludes(occlusionShape(world, above, aboveState, Direction.DOWN),
                        occlusionShape(world, below, belowState, Direction.UP));
    }

    /** Vanilla's light engine's own: the face a block shuts light out by, empty for one that shapes no light. */
    private static VoxelShape occlusionShape(BlockGetter world, BlockPos pos, BlockState state, Direction side) {
        return state.canOcclude() && state.useShapeForLightOcclusion() ? state.getFaceOcclusionShape(world, pos, side)
                : Shapes.empty();
    }
}
