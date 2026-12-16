package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.HeroMovement;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LivingEntity.class})
public abstract class LivingTravelMixin {
   public LivingTravelMixin() {
   }

   @Inject(
      method = {"travel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fiskcompat$travel(Vec3 input, CallbackInfo ci) {
      if (HeroMovement.travel((LivingEntity)(Object)this, input)) {
         ci.cancel();
      }
   }
}
