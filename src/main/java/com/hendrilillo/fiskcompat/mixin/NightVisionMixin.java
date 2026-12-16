package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.client.HeroCamera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({LightTexture.class})
public abstract class NightVisionMixin {
   public NightVisionMixin() {
   }

   @Redirect(
      method = {"updateLightTexture"},
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z"
      )
   )
   private boolean fiskcompat$hasEffect(LocalPlayer player, Holder<MobEffect> effect) {
      return effect == MobEffects.NIGHT_VISION && HeroCamera.nightVision >= 0.0F ? true : player.hasEffect(effect);
   }

   @Redirect(
      method = {"updateLightTexture"},
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;getNightVisionScale(Lnet/minecraft/world/entity/LivingEntity;F)F"
      )
   )
   private float fiskcompat$scale(LivingEntity entity, float partialTicks) {
      return HeroCamera.nightVision >= 0.0F && !entity.hasEffect(MobEffects.NIGHT_VISION)
         ? HeroCamera.nightVision
         : GameRenderer.getNightVisionScale(entity, partialTicks);
   }
}
