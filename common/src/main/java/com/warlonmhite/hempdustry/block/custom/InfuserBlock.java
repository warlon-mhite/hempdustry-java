package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.entity.NamedMachineBlockEntity;
import net.minecraft.world.entity.LivingEntity;
import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import com.warlonmhite.hempdustry.block.ItemUse;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.client.sound.InfuserSoundInstance;
import com.warlonmhite.hempdustry.particle.ModParticles;
import com.warlonmhite.hempdustry.platform.Menus;
import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The Infuser — a hempcrete tub built around a cauldron, which simmers decarboxylated hemp into a
 * bucket of milk. All the interesting behaviour lives in {@link InfuserBlockEntity}; this class is
 * the shell, its three states, and the ambience that teaches the mechanic without a word of text.
 *
 * <p><b>The spout ({@link #FACING}) exists because heat-from-below claimed the extraction face.</b>
 * A hopper pulls from the inventory above it, through that inventory's <em>down</em> face — which is
 * exactly the block the Infuser reads its heat from. Campfire below means no hopper; hopper below
 * means no heat. So output automation is impossible by the normal route, and the tub pushes a
 * finished batch out of a spout instead. Making that a visible spout rather than an invisible
 * "pushes to any adjacent container" rule is the point: nothing else in the game would tell you.
 *
 * <p><b>Two states, because the block has two different things to say</b>, and conflating them was
 * the original mistake: a single {@code heated} property meant a tub sitting on a campfire with
 * nothing in it looked and sounded like a working one.
 * <ul>
 *   <li>{@link #FILLED} — there is milk in the tub. This is what the <b>model</b> keys off — the
 *       blockstate lays a milk surface into the pot as a multipart part — and it is deliberately
 *       independent of heat: what makes a tub look full is liquid being in it.</li>
 *   <li>{@link #INFUSING} — a batch is actually simmering. This is what the <b>bubbling and steam</b>
 *       key off, so the ambience only ever means "something is happening in here", and stops when
 *       the batch finishes.</li>
 * </ul>
 * Between them they still teach heat-from-below without a word of text — put a filled tub on a
 * campfire and it starts working in front of you — which is the "you are not wearing a HUD"
 * principle doing real work.
 *
 * <p><b>Milk is poured in by hand, the way a cauldron takes water</b> — right-click with a bucket
 * of milk and the tub fills and hands the empty back. Everything else about a right-click opens the
 * screen, which is the lectern's rule: a book in hand places it, anything else opens it to read. So
 * the pour and the GUI share one button without clashing. See {@link #useItemOn}.
 *
 * <p>Deliberately absent from {@code FlammableBlockRegistry}, like the rest of the mod's machinery.
 */
public class InfuserBlock extends BaseEntityBlock implements ItemUse {

    /**
     * Which way the spout points. <b>This is the block teaching its own automation rule.</b> The
     * Infuser cannot be drained by a hopper underneath — that block is where its heat comes from —
     * so instead it pushes a finished batch out of the spout into whatever inventory is against that
     * face. A hidden "pushes to some adjacent container" rule would be unguessable; a spout you can
     * see is not. See {@link InfuserBlockEntity#pushOutput}.
     */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Milk is in the tub. Drives the model. Set by the block entity, never by the player. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    /** A batch is simmering right now. Drives the particles. Set by the block entity. */
    public static final BooleanProperty INFUSING = BooleanProperty.create("infusing");

    public InfuserBlock(Properties settings) {
        super(settings);
        // The booleans are spelled out: an omitted BooleanProperty defaults to *true* (its value set
        // is ImmutableSet.of(true, false) and the default state is states.get(0)).
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(FILLED, false)
                .setValue(INFUSING, false));
    }

    /** Spout away from the player, so you place the tub facing the chest you are looking at. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILLED, INFUSING);
    }

    // ----- block entity -----

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InfuserBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.INFUSER,
                (tickWorld, pos, tickState, blockEntity) -> blockEntity.tick(tickWorld, pos, tickState));
    }

    /** 1.20.1's one {@code use}, played out as the two halves the newer game asks for. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.dispatch(useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit), hand,
                () -> useWithoutItem(state, level, pos, player, hit));
    }

    /**
     * Pours a bucket of milk into an empty tub and hands the empty back — vanilla's cauldron fill,
     * down to {@link ItemUtils#createFilledResult}'s creative rule (the full bucket is kept, and the empty
     * is only added if the player has none).
     *
     * <p><b>A full tub, or anything that is not milk, falls through to {@link #useWithoutItem} and opens the
     * screen.</b> That is the lectern's rule, and it is what lets a player with milk in hand still
     * look inside a busy tub. The fall-through has to be {@code super}, not {@code PASS}: since
     * 1.20.5 {@code useWithoutItem} only runs after {@code PASS_TO_DEFAULT_BLOCK_INTERACTION}, and plain
     * {@code PASS} would swallow the click.
     *
     * <p>The client predicts from the synced {@link #FILLED} state and the synced recipe, so the arm
     * swings at once; the server decides from the block entity, and if the two ever disagree the
     * server's refusal falls through to the screen like any other.
     */
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(FILLED) || !InfuserBlockEntity.isMilk(world, stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!world.isClientSide()) {
            if (!(world.getBlockEntity(pos) instanceof InfuserBlockEntity infuser) || !infuser.fill(stack, player)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            Item milk = stack.getItem();
            player.setItemInHand(hand,
                    ItemUtils.createFilledResult(stack, player, InfuserBlockEntity.emptiedContainer(stack)));
            player.awardStat(Stats.ITEM_USED.get(milk));
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide());
    }

    public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide()) {
            MenuProvider factory = state.getMenuProvider(world, pos);
            if (factory != null && player instanceof ServerPlayer serverPlayer) {
                // The position rides along, so the client's screen can find this block entity.
                Services.MENUS.open(serverPlayer, factory, Menus.Data.BLOCK_POS, pos);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public MenuProvider getMenuProvider(BlockState state, Level world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof InfuserBlockEntity be ? be : null;
    }

    @Override
    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (world.getBlockEntity(pos) instanceof InfuserBlockEntity be) {
                // Order matters. The preview is not a real item, so it goes in the bin first —
                // otherwise breaking a ready tub would drop the cannabutter *and* refund the hemp
                // below. What a spilled batch gives back is its ingredients.
                be.discardPreview();
                Containers.dropContents(world, pos, be);
                // Hemp already drawn into a running batch has left the slots, so it has to be
                // spilled separately or breaking a simmering tub would destroy it.
                Containers.dropContents(world, pos, be.getBatchItems());
                world.updateNeighbourForOutputSignal(pos, this);
            }
            super.onRemove(state, world, pos, newState, moved);
        }
    }

    // ----- comparator -----

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /**
     * Reports <b>batch progress</b> rather than how full the container is — see
     * {@link InfuserBlockEntity#getComparatorOutput()} for why fill level would tell a player
     * nothing useful here.
     */
    @Override
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof InfuserBlockEntity infuser
                ? infuser.getComparatorOutput()
                : 0;
    }

    // ----- ambience -----

    /**
     * Steam and a soft bubbling <b>only while a batch is actually simmering</b> — not merely because
     * something hot is underneath. A heated but empty tub is silent and still, which is the honest
     * signal: the noise means work is being done.
     *
     * <p>Note the glow is deliberately <em>not</em> emitted by this block: the light comes from
     * whatever is heating it, so a lit Infuser looks lit because of the campfire under it.
     * Self-illuminating would quietly undercut the whole heat-from-below idea.
     */
    @Override
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (!state.getValue(INFUSING)) {
            return;
        }
        double x = pos.getX() + 0.5D;
        // 15/16: the brew's surface in the model, so the bubbles break on it rather than under it.
        double y = pos.getY() + 0.9375D;
        double z = pos.getZ() + 0.5D;
        // The simmer is a twenty-second loop, so it is started once and left to end itself rather
        // than fired per roll — see InfuserSoundInstance for what that buys and why a one-shot at
        // this length layers itself into a mess. This is the only client-only reference in this
        // class, and it is safe: animateTick is called from ClientLevel and from nowhere else,
        // so a dedicated server never resolves the class.
        InfuserSoundInstance.startIfNeeded(pos);
        for (int i = 0; i < 2; i++) {
            // Scattered across the pot's mouth, which is the middle 10 pixels of the block.
            world.addParticle(ParticleTypes.BUBBLE_POP,
                    x + (random.nextDouble() - 0.5D) * 0.5D, y,
                    z + (random.nextDouble() - 0.5D) * 0.5D, 0.0D, 0.0D, 0.0D);
        }
        // The mod's vapour, not vanilla's cloud: that one sinks to the feet of anyone within two blocks.
        world.addParticle(ModParticles.VAPOUR,
                x + (random.nextDouble() - 0.5D) * 0.3D, y + 0.15D,
                z + (random.nextDouble() - 0.5D) * 0.3D, 0.0D, 0.03D, 0.0D);
    }

    /** The machine keeps the placed item's anvil name ({@link NamedMachineBlockEntity}). */
    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        NamedMachineBlockEntity.nameFromItem(world, pos, stack);
    }
}
