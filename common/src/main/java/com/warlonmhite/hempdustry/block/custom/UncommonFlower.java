package com.warlonmhite.hempdustry.block.custom;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * A wild flower that is found only where its own rules put it: White Widow's in the pale garden, Maui Wowie's on the
 * sea floor. It is shaped, offset and stewed exactly as a vanilla {@link FlowerBlock} (the same box, the same
 * stew-effect list), but it is not one.
 *
 * <p>Other mods find "every flower in the game" by asking for {@code FlowerBlock} or {@code #minecraft:small_flowers}.
 * Random Bone Meal Flowers does, and swaps each flower bone meal grows on grass for one drawn from that list, set down
 * with no survival check; so a field-only White Widow could come up in any meadow, and a Maui Wowie on dry grass.
 * Vanilla itself never asks whether a block is a {@code FlowerBlock} (only its registration and its codec name the
 * class), and our wild flowers are in neither flower tag on purpose (bees work the crop), so leaving the class
 * changes nothing in the game. Purple Kush's and Cherry Wine's flowers stay {@link IndicaFlower}s, a lucky find for
 * bone meal there.
 */
public class UncommonFlower extends BushBlock implements SuspiciousEffectHolder {
    public static final MapCodec<UncommonFlower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SuspiciousStewEffects.CODEC.fieldOf("suspicious_stew_effects").forGetter(UncommonFlower::getSuspiciousEffects),
            propertiesCodec()).apply(instance, UncommonFlower::new));
    /** {@code FlowerBlock}'s own box. */
    private static final VoxelShape SHAPE = box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0);

    private final SuspiciousStewEffects suspiciousStewEffects;

    public UncommonFlower(Holder<MobEffect> stewEffect, float effectLengthInSeconds, Properties settings) {
        this(new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(stewEffect, Mth.floor(effectLengthInSeconds * 20.0F)))),
                settings);
    }

    public UncommonFlower(SuspiciousStewEffects suspiciousStewEffects, Properties settings) {
        super(settings);
        this.suspiciousStewEffects = suspiciousStewEffects;
    }

    @Override
    protected MapCodec<? extends UncommonFlower> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(world, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    @Override
    public SuspiciousStewEffects getSuspiciousEffects() {
        return this.suspiciousStewEffects;
    }
}
