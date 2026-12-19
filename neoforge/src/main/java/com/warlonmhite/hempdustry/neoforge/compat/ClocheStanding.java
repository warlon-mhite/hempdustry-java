package com.warlonmhite.hempdustry.neoforge.compat;

import blusunrize.immersiveengineering.api.crafting.ClocheRenderFunction;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Transformation;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.custom.TallHemp;
import malte0811.dualcodecs.DualCodecs;
import malte0811.dualcodecs.DualMapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Immersive Engineering's Garden Cloche drawing a plant of ours whole, block by block as it stands in the field
 * ({@link TallHemp#standing}). The cloche's own renders draw two blocks at most, the second always the upper half of
 * a two-block plant, so a plant of three blocks or more came out as its bare foot. The plant is pressed down to the
 * height of the cloche's own two-block crops, never narrower, and grows at the cloche's own pace: the age is the
 * growth times the oldest age, rounded, as the cloche's crop render reads it. Registered as {@code hempdustry:standing},
 * the type the cloche recipes of those plants name; loaded only when Immersive Engineering is.
 */
public record ClocheStanding(Block crop) implements ClocheRenderFunction {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "standing");
    private static final DualMapCodec<RegistryFriendlyByteBuf, ClocheStanding> CODEC =
            DualCodecs.registryEntry(BuiltInRegistries.BLOCK).fieldOf("block").map(ClocheStanding::new, ClocheStanding::crop);
    /** The scale the cloche draws its own crops at. */
    private static final float SCALE = 0.6875F;
    /** How many blocks high the cloche's own tallest crops stand, before that scale. */
    private static final float HEIGHT = 2.0F;

    /** Adds the render to the cloche's. The recipes read it when a world loads, after the mods have set up. */
    public static void register() {
        ClocheRenderFunction.RENDER_FUNCTION_FACTORIES.put(ID, CODEC);
    }

    @Override
    public float getScale(ItemStack seed, float growth) {
        return SCALE;
    }

    @Override
    public Collection<Pair<BlockState, Transformation>> getBlocks(ItemStack seed, float growth) {
        int maxAge = this.crop instanceof CropBlock plant ? plant.getMaxAge() : 0;
        int age = Math.min(maxAge, Math.round(maxAge * growth));
        float height = Math.min(1.0F, HEIGHT / TallHemp.standing(this.crop, maxAge).size());
        List<BlockState> standing = TallHemp.standing(this.crop, age);
        List<Pair<BlockState, Transformation>> blocks = new ArrayList<>(standing.size());
        for (int block = 0; block < standing.size(); block++) {
            blocks.add(Pair.of(standing.get(block), new Transformation(new Vector3f(0.0F, block * height, 0.0F), null,
                    new Vector3f(1.0F, height, 1.0F), null)));
        }
        return blocks;
    }

    @Override
    public DualMapCodec<? super RegistryFriendlyByteBuf, ? extends ClocheRenderFunction> codec() {
        return CODEC;
    }
}
