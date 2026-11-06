package com.warlonmhite.hempdustry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.warlonmhite.hempdustry.item.ModItems;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A hoglin breeds on Crimson Weed seeds, as on the crimson fungus they hang over. 1.20.1 names the
 * fungus in {@code Hoglin#isFood} itself; the newer lines join {@code #minecraft:hoglin_food} instead.
 * Breeding is all it is: a hoglin follows no food.
 *
 * <p>{@code @ModifyReturnValue} adds to whatever the method returns, so another mod's hoglin food stands.
 */
@Mixin(Hoglin.class)
public abstract class HoglinFoodMixin {
    @ModifyReturnValue(method = "isFood", at = @At("RETURN"))
    private boolean hempdustry$hoglinsEatCrimsonSeeds(boolean original, ItemStack stack) {
        return original || stack.is(ModItems.CRIMSON_SEEDS);
    }
}
