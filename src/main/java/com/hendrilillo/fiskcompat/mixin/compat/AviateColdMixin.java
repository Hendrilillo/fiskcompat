package com.hendrilillo.fiskcompat.mixin.compat;

import com.hendrilillo.fiskcompat.hero.ActiveHero;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create: Aviate (opcional): el frío de altura no afecta a quien lleva un traje que vuela. Solo se toca el frío de
 * altura de Aviate; la nieve polvo sigue congelando igual. Si Aviate no está instalado, esto no hace nada.
 */
@Pseudo
@Mixin(targets = "com.cappe.aviate.content.AltitudeCold", remap = false)
public abstract class AviateColdMixin {
   @Inject(method = "chill", at = @At("HEAD"), cancellable = true, require = 0)
   private static void fiskcompat$flyingSuitsAreWarm(LivingEntity entity, CallbackInfo ci) {
      if (canFly(entity)) {
         ci.cancel();
      }
   }

   private static boolean canFly(LivingEntity entity) {
      ActiveHero hero = ActiveHero.of(entity);
      return hero != null
         && (
            hero.hasModifier("fiskheroes:controlled_flight")
               || hero.hasModifier("fiskheroes:propelled_flight")
               || hero.hasModifier("fiskheroes:flight")
               || hero.hasModifier("fiskheroes:hover")
               || hero.hasModifier("fiskheroes:levitation")
               || hero.hasModifier("fiskheroes:gliding")
         );
   }
}
