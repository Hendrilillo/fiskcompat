package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.Intangibility;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LocalPlayer.class})
public abstract class LocalPushOutMixin {
   public LocalPushOutMixin() {
   }

   @Inject(
      method = {"moveTowardsClosestSpace"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fiskcompat$phase(double x, double z, CallbackInfo ci) {
      if (Intangibility.phasing((LocalPlayer)(Object)this)) {
         ci.cancel();
      }
   }
}
