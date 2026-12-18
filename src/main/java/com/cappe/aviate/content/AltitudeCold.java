package com.cappe.aviate.content;

import net.minecraft.world.entity.LivingEntity;

/** SOLO PARA PRUEBAS (no va en el jar): imita la función de frío de altura de Create: Aviate. */
public final class AltitudeCold {
   private AltitudeCold() {
   }

   public static void chill(LivingEntity entity) {
      if (entity.canFreeze()) {
         entity.setTicksFrozen(entity.getTicksFrozen() + 5);
      }
   }
}
