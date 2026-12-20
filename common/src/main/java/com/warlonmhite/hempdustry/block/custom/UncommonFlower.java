package com.warlonmhite.hempdustry.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wild flower that is found only where its own rules put it: White Widow's in the pale garden, Maui Wowie's on the
 * sea floor. It is shaped, offset and stewed exactly as a vanilla {@link FlowerBlock} (the same box, the same
 * stew effect and length), but it is not one.
 *
 * <p>Other mods find "every flower in the game" by asking for {@code FlowerBlock} or {@code #minecraft:small_flowers}.
 * Random Bone Meal Flowers does, and swaps each flower bone meal grows on grass for one drawn from that list, set down
 * with no survival check; so a field-only White Widow could come up in any meadow, and a Maui Wowie on dry grass.
 * Vanilla itself never asks whether a block is a {@code FlowerBlock} (only its registration names the class; Forge
 * asks once, for the plant type every other bush gets too), and our wild flowers are in neither flower tag on purpose
 * (bees work the crop), so leaving the class changes nothing in the game. Purple Kush's and Cherry Wine's flowers stay
 * {@link IndicaFlower}s, a lucky find for bone meal there.
 */
public class UncommonFlower extends BushBlock implements SuspiciousEffectHolder {
    /** {@code FlowerBlock}'s own box. */
    private static final VoxelShape SHAPE = box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0);

    private final MobEffect stewEffect;
    private final int stewTicks;

    /** The length is in seconds, but for an instant effect in ticks, as {@code FlowerBlock} counts it. */
    public UncommonFlower(MobEffect stewEffect, int effectLengthInSeconds, Properties settings) {
        super(settings);
        this.stewEffect = stewEffect;
        this.stewTicks = stewEffect.isInstantenous() ? effectLengthInSeconds : effectLengthInSeconds * 20;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(world, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    @Override
    public MobEffect getSuspiciousEffect() {
        return this.stewEffect;
    }

    @Override
    public int getEffectDuration() {
        return this.stewTicks;
    }
}
