package com.warlonmhite.hempdustry.block.custom.stash;

import net.minecraft.world.level.material.PushReaction;
import com.warlonmhite.hempdustry.network.PlayerGesture;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.entity.ai.StashSmell;
import com.warlonmhite.hempdustry.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import com.warlonmhite.hempdustry.block.ItemUse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A Stash Jar set down: it is placed upright on a top face that holds a lantern or a rail (a hopper's
 * rim included), then needs nothing more, as a shulker box needs nothing: it stays where it was put
 * when the block below goes, so a fire or an enderman under it never drops it into harm's way. It drops
 * itself with everything inside, as a shulker box does (the loot table copies the contents and an
 * anvil name back onto the item, as this version's shulker box table does). No menu: a storable item clicked on it goes in, as many as fit; an empty hand takes out
 * the last stack put in, letting the jar's smell out ({@link TerpenePuff}); anything else in hand is that item's
 * own use. A hand opening the jar, either way, lifts its lid for everyone near (a block event, as a chest's).
 * Taking buds out leaves the jar smelling for two minutes, and creepers come for the smell ({@link StashSmell}).
 *
 * <p>One block per tier, the capacity its own, so the item a jar drops is the jar it was.
 *
 * <p>Set down in water it keeps the water, as a lantern does, and leaves it behind when broken.
 */
public class StashJarBlock extends BaseEntityBlock implements ItemUse, SimpleWaterloggedBlock {

    // The glass body and the lid, as models/block/stash_jar_*.json draw them.
    private static final VoxelShape SHAPE = Shapes.or(Block.box(4.0, 0.0, 4.0, 12.0, 10.0, 12.0),
            Block.box(5.0, 10.0, 5.0, 11.0, 12.0, 11.0));

    private final int capacity;

    public StashJarBlock(Properties settings, int capacity) {
        super(settings);
        this.capacity = capacity;
        registerDefaultState(defaultBlockState().setValue(StashFill.PROPERTY, StashFill.EMPTY).setValue(BlockStateProperties.WATERLOGGED, false));
    }

    /**
     * Items this jar holds, every item one, whatever its stack size: its slots of
     * {@link StashContents#SLOT}, each kind inside filling whole slots.
     */
    public int capacity() {
        return capacity;
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(StashFill.PROPERTY, BlockStateProperties.WATERLOGGED);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockGetter world) {
        return new StashJarBlockEntity();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /**
     * Upright whatever face was clicked, or not at all where the face below would hold neither a
     * lantern ({@code canSupportCenter}) nor a rail ({@code SupportType.RIGID}, which a hopper's rim
     * gives). Asked only here: once placed, a jar stands on its own.
     */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        StashContents contents = ModComponents.STASH_CONTENTS.getOrDefault(context.getItemInHand(), StashContents.EMPTY);
        BlockState state = defaultBlockState().setValue(StashFill.PROPERTY, StashFill.of(contents.count(), capacity))
                .setValue(BlockStateProperties.WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
        return canStandOn(context.getLevel(), context.getClickedPos().below()) ? state : null;
    }

    // Waterlogging, as vanilla's lantern does it.
    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) level.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    /** Whether a jar may be placed on the block at {@code below}: a lantern's floor or a rail's. */
    public static boolean canStandOn(LevelReader level, BlockPos below) {
        return Block.canSupportCenter(level, below, Direction.UP)
                || level.getBlockState(below).isFaceSturdy(level, below, Direction.UP, SupportType.RIGID);
    }

    /**
     * The item set down gives the jar its stash and its name. 1.20.1 has no item components for a
     * block entity to take on its own, so the block hands them over, as a shulker box takes its name.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StashJarBlockEntity jar) {
            jar.fromItem(stack);
        }
    }

    /** A piston breaks it, contents and all, as it breaks a shulker box. */
    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.DESTROY;
    }

    /** 1.20.1's one {@code use}, played out as the two halves the newer game asks for. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.dispatch(useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit), hand,
                () -> useWithoutItem(state, level, pos, player, hit));
    }

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!StashContents.storable(stack) || !(level.getBlockEntity(pos) instanceof StashJarBlockEntity jar)) {
            // Not ours to take: the empty-hand half below declines too while anything is held, so the
            // item's own use goes ahead.
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }
        // Creative takes no items out of the hand, as with any block it fills.
        ItemStack moving = player.abilities.instabuild ? stack.copy() : stack;
        if (jar.insert(moving) > 0) {
            level.blockEvent(pos, this, StashJarBlockEntity.LID_EVENT,
                    StashJarBlockEntity.lidMotion(StashJarBlockEntity.INSERTED, toward(player, pos)));
            level.playSound(null, pos, ModSounds.STASH_JAR_INSERT, SoundSource.BLOCKS, 0.8F,
                    0.8F + level.getRandom().nextFloat() * 0.4F);
        } else {
            level.playSound(null, pos, ModSounds.STASH_JAR_INSERT_FAIL, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.CONSUME;
    }

    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        // Asked after useItemOn declined, so a held item that is not storable lands here too. Only an
        // empty hand takes a stack out.
        if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(pos) instanceof StashJarBlockEntity jar)
                || jar.shownCount() == 0) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        // The jar's nose is the whole jar's, read before anything leaves it, and so is its Christmas pinene.
        StashNose nose = StashNose.of(jar.contents());
        boolean festive = TerpenePuff.festive((ServerLevel) level, jar.contents());
        ItemStack out = jar.removeLast();
        TerpenePuff.release((ServerLevel) level, pos, nose, festive, out);
        // The smell is out for two minutes, and creepers come for it.
        StashSmell.openPlacedJar((ServerLevel) level, pos, jar, player);
        // The one who opened it leans in to the smell, for everyone who sees them.
        PlayerGesture.send(player, PlayerGesture.Kind.SNIFF, true);
        level.blockEvent(pos, this, StashJarBlockEntity.LID_EVENT,
                StashJarBlockEntity.lidMotion(nose.ordinal(), toward(player, pos)));
        player.setItemInHand(InteractionHand.MAIN_HAND, out);
        level.playSound(null, pos, ModSounds.STASH_JAR_REMOVE, SoundSource.BLOCKS, 0.8F,
                0.8F + level.getRandom().nextFloat() * 0.4F);
        return InteractionResult.SUCCESS;
    }

    /** The side of the jar at {@code pos} that {@code player} stands on, so the lid lifts toward the opener. */
    private static Direction toward(Player player, BlockPos pos) {
        return Direction.getNearest(player.getX() - (pos.getX() + 0.5), 0.0, player.getZ() - (pos.getZ() + 0.5));
    }

    /**
     * A creative player breaking a jar that holds something gets it back, as with a shulker box
     * ({@code ShulkerBoxBlock#playerWillDestroy}); an empty one is gone, as an empty box is.
     */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel && player.isCreative()
                && level.getBlockEntity(pos) instanceof StashJarBlockEntity jar && !jar.contents().isEmpty()) {
            ItemStack dropped = new ItemStack(this);
            jar.toItem(dropped);
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, dropped);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    /** Drawn as its model: on this version a block with a block entity draws nothing unless it says so. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** The shulker box's reading ({@code getRedstoneSignalFromContainer}): 0 empty, 1 with one item, 15 full. */
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof StashJarBlockEntity jar
                ? signal(jar.contents().count(), jar.capacity()) : 0;
    }

    /**
     * {@code count} items of {@code capacity} as a comparator reads them. Items, not slots, as vanilla reads a chest
     * ({@code AbstractContainerMenu#getRedstoneSignalFromContainer}: each slot's count over its stack size, averaged
     * over the slots, which for 64-stacks is this): a jar with every slot taken by a bud or two reads low, as a chest
     * with an item in each slot does, though it takes no new strain. The fill shown on the block ({@link StashFill})
     * and the item's red bar count the same way.
     */
    public static int signal(int count, int capacity) {
        float f = capacity <= 0 ? 0.0F : Math.min(1.0F, (float) count / capacity);
        // 1.21's Mth.lerpDiscrete(f, 0, 15), written out.
        return Mth.floor(f * 14.0F) + (f > 0.0F ? 1 : 0);
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
}
