package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.client.power.DisguiseSkins;
import com.hendrilillo.fiskcompat.power.ShapeShift;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractClientPlayer.class})
public abstract class PlayerSkinMixin {
   public PlayerSkinMixin() {
   }

   @Inject(
      method = {"getSkin"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fiskcompat$disguise(CallbackInfoReturnable<PlayerSkin> cir) {
      String d = ShapeShift.disguise((AbstractClientPlayer)(Object)this);
      if (d != null) {
         cir.setReturnValue(DisguiseSkins.get(d));
      }
   }
}
