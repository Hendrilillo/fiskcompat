package com.hendrilillo.fiskcompat.power.modifier;

import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ControlledFlight {
   public static final String FLYING = "fiskheroes:flying";
   private static final EntityMap<Player, ControlledFlight.Input> INPUT = new EntityMap<>();
   private static final EntityMap<Player, Integer> LAST_JUMP = new EntityMap<>();
   private static final EntityMap<Entity, ModifierEntry> ACTIVE = new EntityMap<>();

   private ControlledFlight() {
   }

   public static void setInput(Player p, ControlledFlight.Input in) {
      INPUT.put(p, in);
   }

   public static void beginTick(Entity e) {
      ACTIVE.remove(e);
   }

   static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled && !ACTIVE.containsKey(c.entity)) {
         ACTIVE.put(c.entity, m);
      }
   }

   public static void endTick(ModifierContext c) {
      ModifierEntry m = ACTIVE.get(c.entity);
      boolean flying = c.bool("fiskheroes:flying");
      if (m == null) {
         if (flying) {
            c.set("fiskheroes:flying", false);
            if (c.local) {
               c.setLocal("fiskheroes:flying", false);
            }
         }
      } else if (c.local && c.entity instanceof Player p) {
         flying = controlLocal(c, m, p, flying);
      }

      flying = c.bool("fiskheroes:flying");
      boolean boosting = flying && c.entity.isSprinting() && (m == null || m.bool("canBoost", true));
      DataManagerApi.incr(c.entity, "fiskheroes:flight_timer", 10.0, 10.0, flying, !flying);
      DataManagerApi.incr(c.entity, "fiskheroes:flight_boost_timer", 10.0, 10.0, boosting, !boosting);
      if (flying) {
         c.entity.fallDistance = 0.0F;
         c.entity.setNoGravity(true);
      } else if (c.entity.isNoGravity() && c.num("fiskheroes:flight_timer") <= 0.1) {
         c.entity.setNoGravity(false);
      }
   }

   private static boolean controlLocal(ModifierContext c, ModifierEntry m, Player p, boolean flying) {
      ControlledFlight.Input in = INPUT.getOrDefault(p, new ControlledFlight.Input(0.0F, 0.0F, false, false, false));
      int since = LAST_JUMP.getOrDefault(p, 100);
      if (in.jumpPressed()) {
         if (since <= 7 && !p.onGround() && !p.getAbilities().flying) {
            flying = !flying;
            c.setLocal("fiskheroes:flying", flying);
            since = 100;
         } else {
            since = 0;
         }
      } else {
         since++;
      }

      LAST_JUMP.put(p, since);
      if (flying && (p.onGround() && !in.jump() || p.isPassenger() || p.getAbilities().flying || p.isInWater() && !in.jump())) {
         flying = false;
         c.setLocal("fiskheroes:flying", false);
      }

      if (!flying) {
         return false;
      } else {
         double speed = m.num("speed", 0.065);
         double boost = m.num("boostSpeed", speed * 2.0);
         boolean boosting = p.isSprinting() && m.bool("canBoost", true);
         double accel = boosting ? boost : speed;
         Vec3 v = p.getDeltaMovement();
         Vec3 look = p.getLookAngle();
         Vec3 add = Vec3.ZERO;
         if (in.forward() != 0.0F) {
            add = add.add(look.scale(accel * (double)in.forward()));
         }

         if (in.strafe() != 0.0F) {
            Vec3 side = new Vec3(look.z, 0.0, -look.x).normalize();
            add = add.add(side.scale(speed * (double)in.strafe()));
         }

         if (in.jump()) {
            add = add.add(0.0, speed, 0.0);
         }

         if (in.sneak()) {
            add = add.add(0.0, -speed, 0.0);
         }

         if (in.forward() == 0.0F && in.strafe() == 0.0F && !in.jump() && !in.sneak()) {
            v = v.scale(0.85);
         }

         p.setDeltaMovement(v.add(add));
         return true;
      }
   }

   public static record Input(float forward, float strafe, boolean jump, boolean sneak, boolean jumpPressed) {
   }
}
