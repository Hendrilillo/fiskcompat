package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.data.DataStore;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class HeroMovement {
   private HeroMovement() {
   }

   public static boolean travel(LivingEntity e, Vec3 input) {
      return WallCrawling.travel(e, input) || Gliding.travel(e, input);
   }

   public static boolean invertMouse(Entity p) {
      if (WallCrawling.isInverted(p)) {
         return true;
      } else {
         if (DataStore.get(p, "fiskheroes:web_rappel_timer") instanceof Number n && n.floatValue() > 0.0F) {
            return true;
         }

         return false;
      }
   }

   public static float cameraRoll(Entity p, float pt) {
      float f = WallCrawling.invertTimer(p, pt);
      float f1 = DataStore.getInterpolated(p, "fiskheroes:web_rappel_timer", pt) instanceof Number n ? n.floatValue() : 0.0F;
      return (f + f1) * 180.0F;
   }
}
