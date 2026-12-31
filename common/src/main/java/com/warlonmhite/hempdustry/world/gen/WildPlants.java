package com.warlonmhite.hempdustry.world.gen;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.EnderHazeCropBlock;
import com.warlonmhite.hempdustry.block.custom.IndicaCropBlock;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;

/** The wild plants {@link WildPatchFeature} sets down: each one's spot and its blocks, ripe. */
public final class WildPlants {

    /** The water over a wild Maui Wowie: at least this deep, so its crop has room for its three blocks... */
    public static final int MAUI_WOWIE_MIN_DEPTH = 3;
    /** ...and at most this deep, the deepest its crop grows under open sky (light 9). */
    public static final int MAUI_WOWIE_MAX_DEPTH = 6;

    /** Warped Kush: the ripe crop, both halves, on warped nylium. */
    public static final WildPatchFeature.Plant WARPED_KUSH = new WildPatchFeature.Plant() {
        @Override
        public boolean fits(WorldGenLevel level, BlockPos pos) {
            return WildPatchFeature.isAir(level, pos) && WildPatchFeature.isAir(level, pos.above())
                    && level.getBlockState(pos.below()).is(Blocks.WARPED_NYLIUM);
        }

        @Override
        public void place(WorldGenLevel level, BlockPos pos) {
            WildPatchFeature.set(level, pos, ripeHalf(ModBlocks.WARPED_KUSH_CROP, DoubleBlockHalf.LOWER));
            WildPatchFeature.set(level, pos.above(), ripeHalf(ModBlocks.WARPED_KUSH_CROP, DoubleBlockHalf.UPPER));
        }
    };

    /** Crimson Weed: the ripe crop hung from the crimson canopy, its root (the upper half) against it. */
    public static final WildPatchFeature.Plant CRIMSON = new WildPatchFeature.Plant() {
        @Override
        public boolean fits(WorldGenLevel level, BlockPos pos) {
            return WildPatchFeature.isAir(level, pos) && WildPatchFeature.isAir(level, pos.below())
                    && level.getBlockState(pos.above()).is(ModTags.Blocks.CRIMSON_CANOPY);
        }

        @Override
        public void place(WorldGenLevel level, BlockPos pos) {
            WildPatchFeature.set(level, pos, ripeHalf(ModBlocks.CRIMSON_CROP, DoubleBlockHalf.UPPER));
            WildPatchFeature.set(level, pos.below(), ripeHalf(ModBlocks.CRIMSON_CROP, DoubleBlockHalf.LOWER));
        }
    };

    /** Ender Haze: the ripe crop, all five blocks of it, on end stone. */
    public static final WildPatchFeature.Plant ENDER_HAZE = new WildPatchFeature.Plant() {
        @Override
        public boolean fits(WorldGenLevel level, BlockPos pos) {
            if (!level.getBlockState(pos.below()).is(ModTags.Blocks.ENDER_HAZE_SOIL)) {
                return false;
            }
            for (int segment = 0; segment < EnderHazeCropBlock.HEIGHT; segment++) {
                if (!WildPatchFeature.isAir(level, pos.above(segment))) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void place(WorldGenLevel level, BlockPos pos) {
            BlockState ripe = ModBlocks.ENDER_HAZE_CROP.defaultBlockState()
                    .setValue(EnderHazeCropBlock.AGE, EnderHazeCropBlock.MAX_AGE);
            for (int segment = 0; segment < EnderHazeCropBlock.HEIGHT; segment++) {
                WildPatchFeature.set(level, pos.above(segment), ripe.setValue(EnderHazeCropBlock.SEGMENT, segment));
            }
        }
    };

    /**
     * Maui Wowie's wild flower: in plain still water on its soil, with water to {@link #MAUI_WOWIE_MIN_DEPTH}
     * blocks over the soil and something that is not water within {@link #MAUI_WOWIE_MAX_DEPTH} + 1 -- the
     * sea's surface, read off the column's shape.
     */
    public static final WildPatchFeature.Plant MAUI_WOWIE = new WildPatchFeature.Plant() {
        @Override
        public boolean fits(WorldGenLevel level, BlockPos pos) {
            if (!level.getBlockState(pos).is(Blocks.WATER)
                    || !level.getBlockState(pos.below()).is(ModTags.Blocks.MAUI_WOWIE_SOIL)) {
                return false;
            }
            for (int height = 0; height < MAUI_WOWIE_MIN_DEPTH; height++) {
                if (level.getFluidState(pos.above(height)).getType() != Fluids.WATER) {
                    return false;
                }
            }
            for (int depth = MAUI_WOWIE_MIN_DEPTH; depth <= MAUI_WOWIE_MAX_DEPTH; depth++) {
                if (level.getFluidState(pos.above(depth)).getType() != Fluids.WATER) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public void place(WorldGenLevel level, BlockPos pos) {
            WildPatchFeature.set(level, pos, ModBlocks.MAUI_WOWIE_FLOWER.defaultBlockState());
        }
    };

    private static BlockState ripeHalf(Block crop, DoubleBlockHalf half) {
        return crop.defaultBlockState().setValue(IndicaCropBlock.AGE, IndicaCropBlock.MAX_AGE)
                .setValue(IndicaCropBlock.HALF, half);
    }

    private WildPlants() {
    }
}
