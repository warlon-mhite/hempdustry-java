package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.entity.custom.HandWorkedBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A work block with no screen and no clock: a click puts a batch in, four strokes work it, a click takes what it
 * came to, and holding the use key does all of it. What is in it is what the block shows, so a finished batch can
 * be left standing there.
 *
 * <p>A redstone pulse is one stroke, and only on a full batch: a clock beside a hopper would otherwise strike the
 * first piece that lands, alone.
 */
public abstract class HandWorkedBlock extends BaseEntityBlock {

    /** The working side, turned to whoever places the block. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the tool is down on the batch. It lifts again by itself, {@link #TOOL_DOWN} ticks on. */
    public static final BooleanProperty STRUCK = BooleanProperty.create("struck");
    /** Whether redstone powers the block, so a lever left on is one stroke. */
    public static final BooleanProperty TRIGGERED = BlockStateProperties.TRIGGERED;

    private static final int TOOL_DOWN = 4;

    protected HandWorkedBlock(Properties settings) {
        super(settings);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(STRUCK, false)
                .setValue(TRIGGERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STRUCK, TRIGGERED);
    }

    /** Whether {@code state} shows a batch, being worked or finished. */
    protected abstract boolean busy(BlockState state);

    /** Whether the block would ever take {@code stack}, asked on both sides. */
    protected abstract boolean takes(Level world, ItemStack stack);

    /** The sound and the bits that fly at a stroke; {@code first} is the one that starts a batch. */
    protected abstract void strikeEffects(ServerLevel world, BlockPos pos, HandWorkedBlockEntity work, boolean first);

    // ----- placing -----

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(TRIGGERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // ----- by hand -----

    /**
     * Take what is finished, else put in what is held, else strike. The client is told only what the block shows
     * and not how much is in it, so it answers yes to all three and leaves the choice to the server.
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        boolean ours = takes(world, stack);
        if (stack.isEmpty() || !busy(state) && !ours) {
            return super.useItemOn(stack, state, world, pos, player, hand, hit);
        }
        if (world instanceof ServerLevel server && world.getBlockEntity(pos) instanceof HandWorkedBlockEntity work) {
            Item item = stack.getItem();
            int put = ours ? work.load(stack) : 0;
            if (put == 0) {
                return takeOrStrike(server, pos, player, work);
            }
            stack.consume(put, player);
            player.awardStat(Stats.ITEM_USED.get(item));
            world.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 0.8F);
            world.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** The empty hand: the same, and crouching it takes back a batch no stroke has touched. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!busy(state)) {
            return InteractionResult.PASS;
        }
        if (world instanceof ServerLevel server && world.getBlockEntity(pos) instanceof HandWorkedBlockEntity work) {
            if (player.isSecondaryUseActive() && !work.finished()) {
                ItemStack batch = work.takeBatch();
                if (batch.isEmpty()) {
                    return InteractionResult.CONSUME;
                }
                give(server, pos, player, List.of(batch));
                return InteractionResult.SUCCESS;
            }
            return takeOrStrike(server, pos, player, work);
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult takeOrStrike(ServerLevel world, BlockPos pos, Player player, HandWorkedBlockEntity work) {
        // The tool is still down: a held key asks twice a stroke, and a batch is taken once it has lifted.
        if (!work.toolIsUp()) {
            return InteractionResult.CONSUME;
        }
        if (work.finished()) {
            give(world, pos, player, work.takeResults());
            return InteractionResult.SUCCESS;
        }
        if (strike(world, pos, work)) {
            return InteractionResult.SUCCESS;
        }
        Component refusal = work.refusal();
        if (refusal != null) {
            player.sendOverlayMessage(refusal);
        }
        return InteractionResult.CONSUME;
    }

    private static void give(ServerLevel world, BlockPos pos, Player player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        }
        world.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 1.2F);
        world.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    }

    // ----- the stroke -----

    private boolean strike(ServerLevel world, BlockPos pos, HandWorkedBlockEntity work) {
        boolean first = work.strokes() == 0;
        if (!work.strike(world)) {
            return false;
        }
        world.setBlock(pos, world.getBlockState(pos).setValue(STRUCK, true), Block.UPDATE_ALL);
        world.scheduleTick(pos, this, TOOL_DOWN);
        strikeEffects(world, pos, work, first);
        if (work.finished()) {
            world.playSound(null, pos, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return true;
    }

    /** The tool lifts. */
    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (state.getValue(STRUCK)) {
            world.setBlock(pos, state.setValue(STRUCK, false), Block.UPDATE_ALL);
        }
    }

    // ----- redstone -----

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        boolean powered = world.hasNeighborSignal(pos);
        if (powered == state.getValue(TRIGGERED)) {
            return;
        }
        world.setBlock(pos, state.setValue(TRIGGERED, powered), Block.UPDATE_CLIENTS);
        if (powered && world instanceof ServerLevel server
                && world.getBlockEntity(pos) instanceof HandWorkedBlockEntity work
                && work.batch().getCount() >= HandWorkedBlockEntity.BATCH) {
            strike(server, pos, work);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, Direction side) {
        return world.getBlockEntity(pos) instanceof HandWorkedBlockEntity work ? work.signal() : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos, boolean moved) {
        Containers.updateNeighboursAfterDestroy(state, world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }
}
