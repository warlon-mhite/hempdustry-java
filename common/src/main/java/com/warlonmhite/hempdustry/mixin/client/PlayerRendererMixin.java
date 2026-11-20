package com.warlonmhite.hempdustry.mixin.client;

import com.warlonmhite.hempdustry.client.anim.BodyPoses;
import com.warlonmhite.hempdustry.client.anim.Style;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Both hands go to a bong while it is drawn, so whatever the other hand holds is put away for the
 * draw, as Not Enough Animations does for the bow; the stack itself is untouched, only not drawn.
 * Here the other arm leaves the pose its item gave it; the item itself is left out by
 * {@code ItemInHandLayerMixin}, and the poses read that hand as empty ({@code BodyPoses.Body}).
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {

    @Inject(method = "setModelProperties(Lnet/minecraft/client/player/AbstractClientPlayer;)V", at = @At("TAIL"))
    private void hempdustry$bothHandsOnTheBong(AbstractClientPlayer player, CallbackInfo info) {
        BodyPoses.Drawing drawing = BodyPoses.Drawing.of(player);
        if (drawing == null || drawing.hold() != BodyPoses.Hold.BONG || Style.now(false) == null) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) (Object) this).getModel();
        if (drawing.arm() == HumanoidArm.RIGHT) {
            model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        } else {
            model.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        }
    }
}
