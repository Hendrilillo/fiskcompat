package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.HeroMovement;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({MouseHandler.class})
public abstract class MouseTurnMixin {
   public MouseTurnMixin() {
   }

   @Redirect(
      method = {"turnPlayer"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"
      )
   )
   private void fiskcompat$turn(LocalPlayer player, double yRot, double xRot) {
      if (HeroMovement.invertMouse(player)) {
         player.turn(-yRot, -xRot);
      } else {
         player.turn(yRot, xRot);
      }
   }
}
