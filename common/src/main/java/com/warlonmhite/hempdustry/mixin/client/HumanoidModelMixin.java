package com.warlonmhite.hempdustry.mixin.client;

import com.warlonmhite.hempdustry.client.anim.BodyPoses;
import com.warlonmhite.hempdustry.client.anim.Style;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The mod's poses go on a humanoid model where vanilla's use poses do: after the arms are posed for
 * what they hold and before the swing, the crouch and the idle sway, which then play on top of ours
 * as they do on the crossbow's or the spear's ({@link BodyPoses}). A kick takes the swing's place.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

    @Inject(method = "setupAttackAnimation(Lnet/minecraft/world/entity/LivingEntity;F)V", at = @At("HEAD"), cancellable = true)
    private void hempdustry$poseThenSwing(LivingEntity entity, float ageInTicks, CallbackInfo info) {
        BodyPoses.Body body = BodyPoses.Body.of(entity, ageInTicks);
        BodyPoses.apply((HumanoidModel<?>) (Object) this, body);
        if (BodyPoses.kicking(body) >= 0.0F && Style.now() != null) {
            info.cancel();
        }
    }
}
