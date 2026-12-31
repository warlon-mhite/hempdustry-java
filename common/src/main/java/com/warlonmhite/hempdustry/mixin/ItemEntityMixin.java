package com.warlonmhite.hempdustry.mixin;

import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Stash Jar destroyed as an item, by lava, fire or a blast, lets its buds out ({@link StashJarItem#spill}). */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;remove()V"))
    private void hempdustry$spillTheJar(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ItemEntity entity = (ItemEntity) (Object) this;
        if (entity.getItem().getItem() instanceof StashJarItem) {
            StashJarItem.spill(entity);
        }
    }
}
