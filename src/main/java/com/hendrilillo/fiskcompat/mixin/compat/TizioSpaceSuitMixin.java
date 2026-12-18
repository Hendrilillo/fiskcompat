package com.hendrilillo.fiskcompat.mixin.compat;

import com.hendrilillo.fiskcompat.compat.SpaceSuits;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tizio's Space Project (opcional): un traje de heropack que puede respirar en el espacio (propiedad BREATHE_SPACE de
 * Fisk, la que usan los Iron Man con el casco cerrado, Superman...) cuenta como traje espacial completo: da oxígeno y
 * aísla del frío y el calor del espacio. También cuentan los trajes de config/fiskcompat-espacio.txt (ver SpaceSuits).
 * Si el mod no está instalado, esto no hace nada.
 */
@Pseudo
@Mixin(targets = "tizio.dev.tsp.core.handlers.oxygen.OxygenManager", remap = false)
public abstract class TizioSpaceSuitMixin {
   @Inject(method = "hasFullSpaceSuit", at = @At("HEAD"), cancellable = true, require = 0)
   private static void fiskcompat$heroSuit(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
      if (spaceProof(entity)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "getEquippedSpaceSuitPieces", at = @At("HEAD"), cancellable = true, require = 0)
   private static void fiskcompat$heroSuitPieces(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
      if (spaceProof(entity)) {
         cir.setReturnValue(4);
      }
   }

   private static boolean spaceProof(LivingEntity entity) {
      try {
         return SpaceSuits.protects(entity);
      } catch (Throwable e) {
         return false;
      }
   }
}
