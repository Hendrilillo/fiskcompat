package tizio.dev.tsp.core.handlers.oxygen;

import net.minecraft.world.entity.LivingEntity;

/** SOLO PARA PRUEBAS (no va en el jar): imita la comprobación de traje espacial de Tizio's Space Project. */
public final class OxygenManager {
   private OxygenManager() {
   }

   public static boolean hasFullSpaceSuit(LivingEntity entity) {
      return false;
   }

   public static int getEquippedSpaceSuitPieces(LivingEntity entity) {
      return 0;
   }
}
