package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import com.warlonmhite.hempdustry.block.ItemUse;
import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.CauldronBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import com.warlonmhite.hempdustry.util.BlockFlags;

/**
 * The Dehumidifier: a grow room's dry air, in a grey cabinet with a sight tube on the front. Powered by redstone
 * as the Grow Lamp is, it dries every roofed plant in its reach two humidity steps ({@link Climate#humidity}):
 * a hydro room's damp is gone, a greenhouse's normal air is dry. Under the open sky it can do nothing — the
 * weather is not a room.
 *
 * <p>The water it takes out of the air is the plants' own: each growth step of a plant it dries is one step
 * of condensate ({@link DehumidifierBlockEntity}), and enough steps fill a level of its three ({@link #LEVEL},
 * the sight tube). A level drips straight into a cauldron under it, if one stands there with room, as a pointed
 * dripstone's water does ({@code PointedDripstoneBlock#maybeTransferFluid}, then the cauldron's
 * {@code receiveStalactiteDrip}: a level at a time). Otherwise it stays in the tank, to be taken out as a cauldron's
 * water is ({@code CauldronInteraction}), a bottle a level or a bucket when full, or by a pipe, any amount of it
 * (what is left of a level a pipe started on waits in the {@link DehumidifierBlockEntity}). <b>Full, with nowhere to
 * drip, it stops</b>, and the room goes back to its own air.
 *
 * <p>Every change of the tank tells the comparators around it, as a cauldron's does, which reads its level
 * ({@code LayeredCauldronBlock#getAnalogOutputSignal}). No ticking: it fills from
 * the plants' steps, and drains when its neighbour below changes.
 */
public class DehumidifierBlock extends Block implements EntityBlock, ItemUse {
    public static final int MAX_LEVEL = 3;
    /** Condensate in the tank, as the sight tube shows it. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public DehumidifierBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false)
                .setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, LEVEL);
    }

    /** Facing the player who sets it down, its sight tube towards them; running if the spot is already powered. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockGetter world) {
        return new DehumidifierBlockEntity();
    }

    /**
     * The signal switches it at once; and whatever changed, a tank with water in it tries the block below.
     *
     * <p>This version runs a neighbour update inside the write that caused it, so filling the cauldron below comes back
     * here before {@link #drip} returns. Each level so leaves the tank before it lands, and the tank is read again
     * after: a level counted twice would be water made of nothing.
     */
    @Override
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block block,
                                   BlockPos fromPos, boolean movedByPiston) {
        if (world.isClientSide()) {
            return;
        }
        boolean powered = world.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            world.setBlock(pos, state.setValue(POWERED, powered), BlockFlags.UPDATE_CLIENTS);
        }
        boolean dripped = false;
        BlockState now = world.getBlockState(pos);
        while (now.is(this) && now.getValue(LEVEL) > 0 && dripsInto(world, pos.below())) {
            world.setBlock(pos, now.setValue(LEVEL, now.getValue(LEVEL) - 1), BlockFlags.UPDATE_CLIENTS);
            drip(world, pos.below());
            dripped = true;
            now = world.getBlockState(pos);
        }
        if (dripped && now.is(this)) {
            // A tank that changed tells its comparators, which only a neighbour update reaches.
            world.updateNeighborsAt(pos, this);
            world.updateNeighbourForOutputSignal(pos, this);
        }
    }

    /**
     * Whether the Dehumidifier standing as {@code state} at {@code pos} is drying the air: powered, and with room
     * for what it takes out — a level free in its tank, or a cauldron with room under it.
     */
    public static boolean working(BlockGetter world, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof DehumidifierBlock && state.getValue(POWERED)
                && (state.getValue(LEVEL) < MAX_LEVEL || takesADrip(world.getBlockState(pos.below())));
    }

    /**
     * A level of condensate made at {@code pos}: dripped into the block below if it takes one, else into the tank.
     * Nothing is kept where water boils away, as the Hydro Tray keeps none there.
     */
    public static void condense(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof DehumidifierBlock) || HydroTrayBlock.boilsAway(world, pos)) {
            return;
        }
        if (!drip(world, pos.below()) && state.getValue(LEVEL) < MAX_LEVEL) {
            int levels = state.getValue(LEVEL) + 1;
            if (levels == MAX_LEVEL && world.getBlockEntity(pos) instanceof DehumidifierBlockEntity tank) {
                // The top level fills what a pipe left of the one it started on; the rest has no room.
                tank.forgetPart();
            }
            world.setBlock(pos, state.setValue(LEVEL, levels), BlockFlags.UPDATE_ALL);
        }
    }

    /**
     * Whether {@code below} takes a drop of condensate: a cauldron that is empty or holds water short of full, as a
     * pointed dripstone fills one. Nothing else — a Hydro Tray under a Dehumidifier could carry no plant, so a tank
     * dripping into it would be only another tank.
     */
    public static boolean takesADrip(BlockState below) {
        // 1.16.5's one cauldron, empty at level 0
        return below.is(Blocks.CAULDRON) && below.getValue(CauldronBlock.LEVEL) < 3;
    }

    /** Whether a level would drip into the block at {@code at}. */
    private static boolean dripsInto(Level world, BlockPos at) {
        return takesADrip(world.getBlockState(at)) && !HydroTrayBlock.boilsAway(world, at);
    }

    /** Drips one level into the block at {@code at}, if it takes one; whether it did. */
    private static boolean drip(Level world, BlockPos at) {
        if (!dripsInto(world, at)) {
            return false;
        }
        BlockState below = world.getBlockState(at);
        world.setBlock(at, below.setValue(CauldronBlock.LEVEL, below.getValue(CauldronBlock.LEVEL) + 1), BlockFlags.UPDATE_ALL);
        // pointed dripstone's drip, which later versions play here, came with 1.17
        world.playSound(null, at, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    /** 1.20.1's one {@code use}, played out as the two halves the newer game asks for. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.dispatch(useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit), hand,
                () -> InteractionResult.PASS);
    }

    /**
     * Taken out as a cauldron's water is: a glass bottle takes a level as a water bottle, a bucket a full tank as a
     * water bucket. Anything else falls through to {@code super}, never a bare pass, which would swallow the click.
     */
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        int level = state.getValue(LEVEL);
        if (stack.getItem() == Items.GLASS_BOTTLE && level > 0) {
            if (!world.isClientSide()) {
                ItemStack water = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, water));
                player.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
                world.setBlock(pos, state.setValue(LEVEL, level - 1), BlockFlags.UPDATE_ALL);
                world.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(world.isClientSide());
        }
        if (stack.getItem() == Items.BUCKET && level == MAX_LEVEL) {
            if (!world.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.WATER_BUCKET)));
                player.awardStat(Stats.ITEM_USED.get(Items.BUCKET));
                if (world.getBlockEntity(pos) instanceof DehumidifierBlockEntity tank) {
                    tank.forgetPart();
                }
                world.setBlock(pos, state.setValue(LEVEL, 0), BlockFlags.UPDATE_ALL);
                world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(world.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** A comparator reads the tank, a level to a step, as it reads a cauldron. */
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos) {
        return state.getValue(LEVEL);
    }
}
