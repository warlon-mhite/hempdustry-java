package com.warlonmhite.hempdustry.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.Random;

/**
 * A wild flower that is found only where its own rules put it: White Widow's, which no biome of this Minecraft grows,
 * and Maui Wowie's, on the sea floor. It is shaped and offset exactly as a vanilla {@link FlowerBlock}, but it is not one
 * (1.16.5 stews only a {@code FlowerBlock} from the flower tag, so there is no stew effect to name).
 *
 * <p>Other mods find "every flower in the game" by asking for {@code FlowerBlock} or {@code #minecraft:small_flowers}.
 * Random Bone Meal Flowers does, and swaps each flower bone meal grows on grass for one drawn from that list, set down
 * with no survival check; so a field-only White Widow could come up in any meadow, and a Maui Wowie on dry grass.
 * Vanilla itself never asks whether a block is a {@code FlowerBlock} (only its registration names the class; Forge
 * asks once, for the plant type every other bush gets too), and our wild flowers are in neither flower tag on purpose
 * (bees work the crop), so leaving the class changes nothing in the game. Purple Kush's and Cherry Wine's flowers stay
 * {@link IndicaFlower}s, a lucky find for bone meal there.
 */
public class UncommonFlower extends BushBlock {
    /** {@code FlowerBlock}'s own box. */
    private static final VoxelShape SHAPE = box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0);

    public UncommonFlower(Properties settings) {
        super(settings);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(world, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    @Override
    public OffsetType getOffsetType() {
        return OffsetType.XZ;
    }
}
