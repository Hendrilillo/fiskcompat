package com.hendrilillo.fiskcompat.power.modifier;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.BeamCast;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.util.EntityMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class Repulsor {
   public static final String TYPE = "fiskheroes:repulsor_blast";
   public static final String AIMING = "fiskheroes:aiming";
   private static final List<Repulsor.Ray> RAYS = new ArrayList<>();
   private static final EntityMap<LivingEntity, Long> LAST_SHOT = new EntityMap<>();

   private Repulsor() {
   }

   public static int cooldown(ModifierEntry m) {
      return (int)m.num("cooldownTime", 20.0);
   }

   public static void shoot(ServerPlayer p) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero != null && DataStore.get(p, "fiskheroes:aiming") instanceof Boolean b && b) {
         ModifierEntry m = hero.enabledModifier(JSEntity.of(p), "fiskheroes:repulsor_blast");
         if (m != null) {
            long now = p.level().getGameTime();
            Long last = LAST_SHOT.get(p);
            if (last == null || now - last >= (long)Math.max(0, cooldown(m) - 2)) {
               LAST_SHOT.put(p, now);
               fire(p, m);
            }
         }
      }
   }

   public static void fire(LivingEntity p, ModifierEntry m) {
      double var10000;
      label16: {
         if (DataStore.get(p, "fiskheroes:scale") instanceof Number n && n.doubleValue() > 0.0) {
            var10000 = n.doubleValue();
            break label16;
         }

         var10000 = 1.0;
      }

      double scale = var10000;
      double range = m.num("range", 32.0) * scale;
      double speed = Math.max(0.5, m.num("speed", 10.0) * scale);
      double radius = m.num("radius", 0.1) * scale;
      double spread = m.num("spread", 0.0);
      Vec3 dir = p.getLookAngle();
      if (spread > 0.0) {
         RandomSource rnd = p.getRandom();
         dir = dir.xRot((float)Math.toRadians(((double)rnd.nextFloat() - 0.5) * spread))
            .yRot((float)Math.toRadians(((double)rnd.nextFloat() - 0.5) * spread))
            .normalize();
      }

      Vec3 eye = p.getEyePosition();
      RAYS.add(new Repulsor.Ray(p, eye, dir, speed, range, radius, DamageProfile.of(m)));
      Net.RepulsorShot msg = new Net.RepulsorShot(
         p.getId(), eye.x, eye.y, eye.z, (float)dir.x, (float)dir.y, (float)dir.z, (float)speed, (float)range, (float)radius
      );
      PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, msg, new CustomPacketPayload[0]);
   }

   @SubscribeEvent
   public static void tick(Post event) {
      Iterator<Repulsor.Ray> it = RAYS.iterator();

      while (it.hasNext()) {
         Repulsor.Ray r = it.next();
         if (r.shooter.isRemoved()) {
            it.remove();
         } else {
            double step = Math.min(r.speed, r.remaining);
            BeamCast.Hit hit = BeamCast.cast(r.shooter.level(), r.shooter, r.pos, r.dir, step, r.radius);
            if (hit.entity() != null) {
               r.damage.apply(hit.entity(), r.shooter, 1.0F);
               it.remove();
            } else if (hit.block() != null) {
               it.remove();
            } else {
               r.pos = hit.end();
               r.remaining -= step;
               if (r.remaining <= 0.001) {
                  it.remove();
               }
            }
         }
      }
   }

   private static final class Ray {
      final LivingEntity shooter;
      Vec3 pos;
      final Vec3 dir;
      final double speed;
      final double radius;
      double remaining;
      final DamageProfile damage;

      Ray(LivingEntity shooter, Vec3 pos, Vec3 dir, double speed, double range, double radius, DamageProfile damage) {
         this.shooter = shooter;
         this.pos = pos;
         this.dir = dir;
         this.speed = speed;
         this.remaining = range;
         this.radius = radius;
         this.damage = damage;
      }
   }
}
