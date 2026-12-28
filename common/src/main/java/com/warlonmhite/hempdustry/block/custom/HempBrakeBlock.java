package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.entity.custom.HandWorkedBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempBrakeBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.BreakingRecipe;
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
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Hemp Brake: a hinged wooden jaw that falls between fixed blades and cracks a stalk's woody core out of its
 * fibre, with a comb on the front the fibre is drawn through. What it makes of a stalk is a {@link BreakingRecipe}.
 */
public class HempBrakeBlock extends HandWorkedBlock {
    public static final MapCodec<HempBrakeBlock> CODEC = simpleCodec(HempBrakeBlock::new);

    /** What lies on the blades, for the model. {@link HempBrakeBlockEntity} holds how much. */
    public enum Stage implements StringRepresentable {
        EMPTY, RAW, RETTED, BROKEN, DONE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);

    /** Legs, blades and the comb, and the jaw where it lies closed; open, it stands a little over this. */
    private static final Map<Direction, VoxelShape> SHAPES = HorizontalShapes.of(new double[][]{
            {1, 0, 2, 15, 10, 14},
            {3, 10, 2, 13, 12, 3},
            {1, 10, 3, 15, 13, 13}});

    public HempBrakeBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(STAGE, Stage.EMPTY));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HempBrakeBlockEntity(pos, state);
    }

    @Override
    protected boolean busy(BlockState state) {
        return state.getValue(STAGE) != Stage.EMPTY;
    }

    @Override
    protected boolean takes(Level world, ItemStack stack) {
        return BreakingRecipe.of(world, stack).isPresent();
    }

    @Override
    protected void strikeEffects(ServerLevel world, BlockPos pos, HandWorkedBlockEntity work, boolean first) {
        float pitch = 0.75F + world.getRandom().nextFloat() * 0.15F;
        world.playSound(null, pos, SoundEvents.BAMBOO_WOOD_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.9F, pitch);
        world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.HEMP_HURDS)),
                pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 5, 0.25, 0.05, 0.25, 0.03);
    }
}
