package com.hendrilillo.fiskcompat.client.weapon;

import java.util.function.BiFunction;
import net.minecraft.world.entity.Entity;

public final class WeaponLivery {
   public static BiFunction<Entity, String, FiskItemRenderer.TexPair> lookup = (e, t) -> null;

   private WeaponLivery() {
   }

   public static FiskItemRenderer.TexPair find(Entity e, String weaponType) {
      if (e != null && weaponType != null) {
         try {
            return lookup.apply(e, weaponType);
         } catch (Throwable var3) {
            return null;
         }
      } else {
         return null;
      }
   }
}
