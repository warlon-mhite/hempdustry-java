package com.warlonmhite.hempdustry.mixin.client;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.warlonmhite.hempdustry.client.anim.BodyPoses;
import com.warlonmhite.hempdustry.client.anim.MouthHold;
import com.warlonmhite.hempdustry.client.anim.Style;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.renderer.block.model.ItemTransforms;

/**
 * A smokeable being drawn is drawn at the mouth, carried by the head, not in the fist ({@link MouthHold}),
 * and the other hand's item is put away while a bong is drawn with both hands ({@code PlayerRendererMixin}).
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @Inject(method = "renderArmWithItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/client/renderer/block/model/ItemTransforms$TransformType;Lnet/minecraft/world/entity/HumanoidArm;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    private void hempdustry$atTheMouth(LivingEntity entity, ItemStack itemStack, ItemTransforms.TransformType displayContext,
                                       HumanoidArm arm, PoseStack poseStack, MultiBufferSource buffers, int light,
                                       CallbackInfo info) {
        if (itemStack.isEmpty()
                || !(((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        BodyPoses.Drawing drawing = BodyPoses.Drawing.of(entity);
        if (drawing == null || Style.now() == null) {
            return;
        }
        if (drawing.arm() != arm) {
            if (drawing.hold() == BodyPoses.Hold.BONG && entity instanceof Player) {
                info.cancel();
            }
            return;
        }
        poseStack.pushPose();
        MouthHold.placeItem(poseStack, model, arm, drawing.hold());
        Minecraft.getInstance().getItemInHandRenderer().renderItem(entity, itemStack, displayContext, arm == HumanoidArm.LEFT, poseStack, buffers, light);
        poseStack.popPose();
        info.cancel();
    }
}
