package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.entity.custom.HandWorkedBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.MortarTroughBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.MixingRecipe;
import com.warlonmhite.hempdustry.util.ModTags;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Mortar Trough: a hempcrete tub on hemp-brick feet, where hemp, water and lime are worked into hempcrete with a
 * mortar hoe. Water first, then the lime, then the hemp, as on a building site. What a batch comes to is a
 * {@link MixingRecipe}.
 *
 * <p><b>Mixed cold, so it needs no heat and no wait</b>: it does by hand what the grid does in one click, and for a
 * bucket of water it does it better.
 */
public class MortarTroughBlock extends HandWorkedBlock {
    public static final MapCodec<MortarTroughBlock> CODEC = simpleCodec(MortarTroughBlock::new);

    /** What is in the tub, for the model. {@link MortarTroughBlockEntity} holds how much. */
    public enum Stage implements StringRepresentable {
        EMPTY, STEMS, HURDS, MIXED, DONE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    /** The batches there is water for. */
    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, MortarTroughBlockEntity.STORE);
    /** Whether there is lime in it: the water is white then, and so is the mix. */
    public static final BooleanProperty LIMED = BooleanProperty.create("limed");

    private static final Map<Direction, VoxelShape> SHAPES = HorizontalShapes.of(new double[][]{
            {0, 0, 2, 3, 11, 14},
            {13, 0, 2, 16, 11, 14},
            {3, 3, 2, 13, 5, 14},
            {3, 5, 2, 13, 9, 4},
            {3, 5, 12, 13, 9, 14}});

    public MortarTroughBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(STAGE, Stage.EMPTY).setValue(WATER, 0).setValue(LIMED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STAGE, WATER, LIMED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MortarTroughBlockEntity(pos, state);
    }

    @Override
    protected boolean busy(BlockState state) {
        return state.getValue(STAGE) != Stage.EMPTY;
    }

    @Override
    protected boolean takes(Level world, ItemStack stack) {
        return stack.is(ModTags.Items.LIME_SOURCES) || MixingRecipe.of(world, stack).isPresent();
    }

    // ----- water and lime -----

    /** Pours a bucket in, to the top, if there is room; the tray's and the pot's rule for the Nether holds here. */
    public static boolean fill(Level world, BlockPos pos) {
        if (!(world.getBlockEntity(pos) instanceof MortarTroughBlockEntity trough)
                || trough.fill(MortarTroughBlockEntity.STORE) == 0) {
            return false;
        }
        world.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        world.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        slake(world, pos, trough);
        return true;
    }

    /** Lime meeting water boils: a hiss and a puff of steam. */
    private static void slake(Level world, BlockPos pos, MortarTroughBlockEntity trough) {
        if (world instanceof ServerLevel server && trough.slaking()) {
            server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.4F);
            server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    8, 0.2, 0.05, 0.15, 0.02);
        }
    }

    /**
     * A water bucket first: a full trough answers it with {@code CONSUME}, since anything short of accepted pours the
     * bucket into the world. Where water boils away the bucket goes through, for vanilla to hiss it off.
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.WATER_BUCKET) && !HydroTrayBlock.boilsAway(world, pos)) {
            if (state.getValue(WATER) >= MortarTroughBlockEntity.STORE) {
                return ItemInteractionResult.CONSUME;
            }
            if (!world.isClientSide() && fill(world, pos)) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                player.awardStat(Stats.ITEM_USED.get(Items.WATER_BUCKET));
            }
            return ItemInteractionResult.sidedSuccess(world.isClientSide());
        }
        boolean lime = stack.is(ModTags.Items.LIME_SOURCES);
        int before = stack.getCount();
        ItemInteractionResult result = super.useItemOn(stack, state, world, pos, player, hand, hit);
        if (lime && (stack.getCount() < before || player.hasInfiniteMaterials() && !state.getValue(LIMED))
                && world.getBlockEntity(pos) instanceof MortarTroughBlockEntity trough) {
            slake(world, pos, trough);
        }
        return result;
    }

    @Override
    protected void strikeEffects(ServerLevel world, BlockPos pos, HandWorkedBlockEntity work, boolean first) {
        float pitch = 0.75F + world.getRandom().nextFloat() * 0.2F;
        world.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 1.0F, pitch);
        world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.HEMPCRETE)),
                pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 5, 0.25, 0.05, 0.2, 0.03);
    }
}
