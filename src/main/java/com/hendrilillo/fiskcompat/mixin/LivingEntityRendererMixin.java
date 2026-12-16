package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.client.anim.BodyAnimator;
import com.hendrilillo.fiskcompat.client.anim.BodyRotations;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LivingEntityRenderer.class})
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
   @Shadow
   protected M model;

   public LivingEntityRendererMixin() {
   }

   @Inject(
      method = {"setupRotations"},
      at = {@At("TAIL")}
   )
   private void fiskcompat$rotations(T entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale, CallbackInfo ci) {
      BodyRotations.apply(entity, poseStack, partialTick);
   }

   @Inject(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"
      )}
   )
   private void fiskcompat$resetParts(T entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light, CallbackInfo ci) {
      if (this.model instanceof HumanoidModel<?> h) {
         h.head.resetPose();
         h.hat.resetPose();
         h.body.resetPose();
         h.rightArm.resetPose();
         h.leftArm.resetPose();
         h.rightLeg.resetPose();
         h.leftLeg.resetPose();
      }
   }

   @Inject(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
         shift = Shift.AFTER
      )}
   )
   private void fiskcompat$bodyAnimations(T entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light, CallbackInfo ci) {
      if (this.model instanceof HumanoidModel<?> humanoid) {
         BodyRotations.glidingPose(entity, humanoid, partialTicks);
         BodyAnimator.apply(entity, humanoid, poseStack, partialTicks);
      }
   }
}
