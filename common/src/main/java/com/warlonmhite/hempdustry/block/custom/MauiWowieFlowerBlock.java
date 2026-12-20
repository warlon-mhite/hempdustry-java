package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * Wild Maui Wowie: a one-tile flower of Wild Purple Kush's kind that lives under water, holding its own water as
 * seagrass does. It is planted only into a full water source, on the sea floor its crop takes
 * ({@code #hempdustry:maui_wowie_soil}); whatever takes it leaves the water behind, and a sponge takes it with its
 * drops, as it takes seagrass. Shears give the flower, breaking it gives seeds (its loot table). No flower pot
 * holds it, as none holds seagrass.
 */
public class MauiWowieFlowerBlock extends UncommonFlower implements LiquidBlockContainer {

    public MauiWowieFlowerBlock(Holder<MobEffect> stewEffect, float effectLengthInSeconds, Properties settings) {
        super(stewEffect, effectLengthInSeconds, settings);
    }

    @Override
    protected boolean mayPlaceOn(BlockState floor, BlockGetter world, BlockPos pos) {
        return floor.is(ModTags.Blocks.MAUI_WOWIE_SOIL);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        return fluid.is(FluidTags.WATER) && fluid.getAmount() == 8 ? super.getStateForPlacement(context) : null;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor world,
                                     BlockPos pos, BlockPos neighborPos) {
        BlockState shaped = super.updateShape(state, direction, neighbor, world, pos, neighborPos);
        if (!shaped.isAir()) {
            world.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        }
        return shaped;
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player user, BlockGetter world, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor world, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }
}
