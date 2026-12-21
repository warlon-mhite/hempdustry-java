package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * What is hot, for the rules that ask: a hot block is no light over a plant ({@link GrowLight}).
 *
 * <p>A fluid answers by its temperature, which every loader keeps for every fluid and every mod sets for its own: lava
 * is 1300 K on both loaders, the molten metals of the packs 1000 to 1300 K, water and the glowing fluids that are no
 * fire (liquid starlight, liquid sunshine) 300 or less. So molten iron, a lava-logged trapdoor and a pool of fake lava
 * are hot without naming one of them, and a new mod's molten fluid is too the day it loads. A mod that left its hot
 * fluid at the default is named in the tags instead.
 */
public final class Heat {
    /** Water boils at 373 K: a fluid hotter than that is hot enough to burn and to cook. */
    public static final int BOILING = 373;

    private Heat() {
    }

    /** Whether {@code state} holds a fluid hotter than boiling water: a hot fluid's own block, or one logged with it. */
    public static boolean hotFluid(BlockState state) {
        FluidState fluid = state.getFluidState();
        return !fluid.isEmpty() && Services.PLATFORM.fluidTemperature(fluid) > BOILING;
    }
}
