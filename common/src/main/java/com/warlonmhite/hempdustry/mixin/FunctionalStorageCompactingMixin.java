package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.warlonmhite.hempdustry.recipe.CompactingTiers;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets Functional Storage's compacting drawers hand back the pieces a block was packed from, chemotype and all
 * ({@link CompactingTiers}): the drawer takes the piece off the block's recipe, plain. This version of Functional
 * Storage has no tag that keeps an item out of its drawers.
 *
 * <p>Optional on both counts, and the call named without its descriptor, as {@link CreateCrafterMixin}.
 */
@Pseudo
@Mixin(targets = "com.buuz135.functionalstorage.util.CompactingUtil", remap = false)
abstract class FunctionalStorageCompactingMixin {

    @ModifyExpressionValue(method = "findLowerTier", require = 0, remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/buuz135/functionalstorage/util/CompactingUtil;tryMatch"))
    private ItemStack hempdustry$stampThePiece(ItemStack piece, @Local(argsOnly = true) ItemStack block) {
        return CompactingTiers.pieceOf(block, piece);
    }
}
