package com.warlonmhite.hempdustry.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Wild White Widow: a one-tile flower of Wild Purple Kush's kind that keeps the eyeblossom's hours.
 * Closed by day, its white buds shut; open at night, its orange hairs out. It keeps the hours the
 * eyeblossom keeps on newer versions ({@link #opensAt}), and turns on a random tick, silently: this
 * version has no eyeblossom sounds to borrow.
 *
 * <p>The look only: it drops the same at any hour (its loot table), so no one has to wait up for it.
 */
public class WhiteWidowFlowerBlock extends UncommonFlower {
    /** Open at night. Set explicitly in the default state: a boolean left out of it reads {@code true}. */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public WhiteWidowFlowerBlock(Holder<MobEffect> stewEffect, float effectLengthInSeconds, Properties settings) {
        super(stewEffect, effectLengthInSeconds, settings);
        this.registerDefaultState(this.stateDefinition.any().setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(OPEN, opensAt(context.getLevel(), context.getClickedPos(), false));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        turn(state, world, pos);
    }

    /**
     * Opens or closes {@code state} at {@code pos} to match the night; shared with the potted flower. Returns whether it turned.
     */
    static boolean turn(BlockState state, ServerLevel world, BlockPos pos) {
        boolean open = state.getValue(OPEN);
        boolean night = opensAt(world, pos, open);
        if (night == open) {
            return false;
        }
        // Silent: the eyeblossom, whose sounds it would borrow, is newer than this version.
        world.setBlock(pos, state.setValue(OPEN, night), Block.UPDATE_ALL);
        return true;
    }

    /**
     * Whether a flower at {@code pos} should stand open: the eyeblossom's hours, from tick
     * {@value #OPENS_AT} of a day to tick {@value #CLOSES_AT} ({@code minecraft:timeline/day} on newer
     * versions; this one has no eyeblossom, so they are written out), wherever days pass. Where they
     * do not (the Nether, the End) the flower stays as it is ({@code current}).
     */
    static boolean opensAt(LevelReader world, BlockPos pos, boolean current) {
        if (!(world instanceof Level level) || level.dimensionType().hasFixedTime()) {
            return current;
        }
        long time = level.getDayTime() % 24000L;
        return time >= OPENS_AT && time < CLOSES_AT;
    }

    /** The tick of the day the eyeblossom opens at, and the one it closes at. */
    private static final int OPENS_AT = 12600;
    private static final int CLOSES_AT = 23401;
}
