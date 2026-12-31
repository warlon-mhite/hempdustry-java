package com.warlonmhite.hempdustry.mixin;

import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.warlonmhite.hempdustry.item.ModItems;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A hoglin breeds on Crimson Weed seeds, as on the crimson fungus they hang over. 1.16.5 names the
 * fungus in {@code Hoglin#isFood} itself; the newer lines join {@code #minecraft:hoglin_food} instead.
 * Breeding is all it is: a hoglin follows no food.
 *
 * <p>It answers for our seeds alone and leaves every other stack to the method, so another mod's hoglin food stands.
 */
@Mixin(Hoglin.class)
public abstract class HoglinFoodMixin {
    @Inject(method = "isFood", at = @At("HEAD"), cancellable = true)
    private void hempdustry$hoglinsEatCrimsonSeeds(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() == ModItems.CRIMSON_SEEDS) {
            cir.setReturnValue(true);
        }
    }
}
