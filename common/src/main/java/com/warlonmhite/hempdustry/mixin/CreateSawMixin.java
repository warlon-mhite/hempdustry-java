package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps Create Fly from reading the hemp stem as a log. As the game starts it writes sawing recipes for every wood it
 * recognises by name, and a {@code hemp_stem} beside {@code hemp_planks} is a log and its planks to it: one stem made
 * six planks in the saw, where ours take twelve stems a plank. Its recipes sit in a pack above every mod's, so
 * a recipe of ours under the same id does not replace them; ours has an id of its own instead (the saw strips the
 * stem into its fibre).
 *
 * <p>Optional on both counts, as {@link CreateCrafterMixin} is.
 */
@Pseudo
@Mixin(targets = "com.zurrtum.create.foundation.pack.RuntimeDataGenerator")
abstract class CreateSawMixin {

    @Inject(method = "cuttingRecipes", require = 0, cancellable = true, at = @At("HEAD"))
    private static void hempdustry$aStemIsNoLog(Identifier recipeType, Identifier item, CallbackInfo info) {
        if (item.getNamespace().equals(Hempdustry.MOD_ID)) {
            info.cancel();
        }
    }
}
