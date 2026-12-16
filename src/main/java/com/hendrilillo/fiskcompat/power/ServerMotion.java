package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class ServerMotion {
   private static final EntityMap<Entity, Vec3[]> POS = new EntityMap<>();

   private ServerMotion() {
   }

   public static void tick(Entity e) {
      Vec3[] p = POS.computeIfAbsent(e, k -> new Vec3[]{k.position(), Vec3.ZERO});
      p[1] = e.position().subtract(p[0]);
      p[0] = e.position();
   }

   public static Vec3 velocity(Entity e) {
      Vec3[] p = POS.get(e);
      return p == null ? e.getDeltaMovement() : p[1];
   }
}
