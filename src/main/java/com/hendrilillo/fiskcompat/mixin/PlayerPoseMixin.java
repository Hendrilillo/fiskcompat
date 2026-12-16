package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.WallCrawling;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Player.class})
public abstract class PlayerPoseMixin {
   public PlayerPoseMixin() {
   }

   @Inject(
      method = {"canPlayerFitWithinBlocksAndEntitiesWhen"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fiskcompat$fit(Pose pose, CallbackInfoReturnable<Boolean> cir) {
      if (pose == Pose.STANDING && WallCrawling.side((Player)(Object)this) == 0) {
         cir.setReturnValue(true);
      }
   }
}
