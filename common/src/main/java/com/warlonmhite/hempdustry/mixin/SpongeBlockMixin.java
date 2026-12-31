package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.world.level.block.SpongeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A sponge takes the blocks of {@code #hempdustry:sponge_clears} as it takes kelp and seagrass: with their drops,
 * leaving the water gone. Vanilla knows a water plant by its material, and skips anything else that holds its own
 * water, so a Maui Wowie plant would have stood in a dry hole holding a block of sea.
 *
 * <p>For the sponge's own look at a block, one of the tag's answers as a water plant, and so goes down vanilla's own
 * branch: its drops, then air. Every other block answers with the material it has.
 */
@Mixin(SpongeBlock.class)
public abstract class SpongeBlockMixin {

    @Redirect(method = "removeWaterBreadthFirstSearch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getMaterial()Lnet/minecraft/world/level/material/Material;"))
    private Material hempdustry$clearOurs(BlockState state) {
        return state.is(ModTags.Blocks.SPONGE_CLEARS) ? Material.WATER_PLANT : state.getMaterial();
    }
}
