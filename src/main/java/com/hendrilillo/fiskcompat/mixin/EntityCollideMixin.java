package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.Intangibility;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public abstract class EntityCollideMixin {
   public EntityCollideMixin() {
   }

   @Inject(
      method = {"collide"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fiskcompat$phase(Vec3 move, CallbackInfoReturnable<Vec3> cir) {
      Entity self = (Entity)(Object)this;
      if (Intangibility.phasing(self)) {
         cir.setReturnValue(Intangibility.collide(self, move));
      }
   }
}
