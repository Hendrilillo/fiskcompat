package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.client.weapon.FiskItemRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandRenderer.class})
public abstract class HeldItemEntityMixin {
   public HeldItemEntityMixin() {
   }

   @Inject(
      method = {"renderItem"},
      at = {@At("HEAD")},
      require = 0
   )
   private void fiskcompat$holder(
      LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci
   ) {
      FiskItemRenderer.holder = entity;
   }

   @Inject(
      method = {"renderItem"},
      at = {@At("RETURN")},
      require = 0
   )
   private void fiskcompat$holderEnd(
      LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci
   ) {
      FiskItemRenderer.holder = null;
   }
}
