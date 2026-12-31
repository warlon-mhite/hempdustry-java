package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;

/**
 * What is hot, for the rules that ask: a hot block heats the Infuser and the Hemp Press sitting on it, and is no light
 * over a plant ({@link GrowLight}).
 *
 * <p>A fluid answers by its temperature, which every loader keeps for every fluid and every mod sets for its own: lava
 * is 1300 K on both loaders, the molten metals of the packs 1000 to 1300 K, water and the glowing fluids that are no
 * fire (liquid starlight, liquid sunshine) 300 or less. So molten iron, a lava-logged trapdoor and a pool of fake lava
 * are hot without naming one of them, and a new mod's molten fluid is too the day it loads. A mod that left its hot
 * fluid at the default is named in the tags instead.
 *
 * <p>A block in {@code #hempdustry:heat_sources} is hot while it burns. Vanilla says so with {@code lit}; the other
 * mods' burners say it the same way, or with an {@code active} flag (a heater, a smelting factory) or a blaze level
 * (a blaze burner, {@code none} while it holds no blaze). Read by name, so a mod's own property of that name counts
 * as vanilla's does.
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

    /**
     * Whether {@code state} gives heat to the block above: a hot fluid, or a heat source that is burning — lit, active,
     * or holding a blaze, wherever it carries such a state.
     */
    public static boolean heats(BlockState state) {
        if (hotFluid(state)) {
            return true;
        }
        return state.is(ModTags.Blocks.HEAT_SOURCES)
                && !says(state, "lit", "false") && !says(state, "active", "false") && !says(state, "blaze", "none");
    }

    private static boolean says(BlockState state, String name, String value) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
        return property != null && valueName(state, property).equals(value);
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
