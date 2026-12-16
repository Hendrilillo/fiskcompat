package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.Intangibility;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ServerGamePacketListenerImpl.class})
public abstract class ServerMoveCheckMixin {
   @Shadow
   public ServerPlayer player;

   public ServerMoveCheckMixin() {
   }

   @Inject(
      method = {"isPlayerCollidingWithAnythingNew"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fiskcompat$phase(CallbackInfoReturnable<Boolean> cir) {
      if (Intangibility.phasing(this.player)) {
         cir.setReturnValue(false);
      }
   }
}
