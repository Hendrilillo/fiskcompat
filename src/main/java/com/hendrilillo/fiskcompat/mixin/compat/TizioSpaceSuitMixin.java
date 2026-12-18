package com.hendrilillo.fiskcompat.mixin.compat;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tizio's Space Project (opcional): un traje de heropack que puede respirar en el espacio (propiedad BREATHE_SPACE de
 * Fisk, la que usan los Iron Man con el casco cerrado, Superman...) cuenta como traje espacial completo: da oxígeno y
 * aísla del frío y el calor del espacio. Si el mod no está instalado, esto no hace nada.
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
      if (entity == null) {
         return false;
      } else {
         ActiveHero hero = ActiveHero.of(entity);

         try {
            return hero != null && hero.hasProperty(JSEntity.of(entity), "BREATHE_SPACE");
         } catch (Throwable var3) {
            return false;
         }
      }
   }
}
