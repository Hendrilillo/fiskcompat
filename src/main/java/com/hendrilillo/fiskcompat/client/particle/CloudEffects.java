package com.hendrilillo.fiskcompat.client.particle;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.PowerHooks;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class CloudEffects {
   private CloudEffects() {
   }

   public static void init() {
      PowerHooks.telekinesisFx = CloudEffects::telekinesis;
      PowerHooks.shadowColumnFx = CloudEffects::shadowColumn;
      Net.onTeleport = CloudEffects::teleport;
   }

   private static void teleport(Net.Teleport m) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.level.getEntity(m.entity()) instanceof LivingEntity e) {
         CloudDef var6 = null;
         Iterator dest = props(e, "fiskheroes:teleportation").iterator();
         if (dest.hasNext()) {
            PropertyBinding pb = (PropertyBinding)dest.next();
            var6 = pb.cloud;
         }

         if (AutoTest.ENABLED) {
            FiskCompat.LOGGER.info("[autotest] teletransporte fx: nube={} destino={}", var6 != null, m.hasDest());
         }

         if (var6 != null) {
            CloudDef cloud = var6;
            breach(mc, e, cloud, () -> e.position().add(0.0, (double)(e.getBbHeight() / 2.0F), 0.0));
            if (m.hasDest()) {
               Vec3 destx = new Vec3((double)m.x() + 0.5, (double)((float)m.y() + e.getBbHeight() / 2.0F), (double)m.z() + 0.5);
               breach(mc, e, cloud, () -> destx);
            }
         }
      }
   }

   private static void breach(Minecraft mc, LivingEntity e, CloudDef cloud, Supplier<Vec3> pos) {
      boolean fp = e == mc.player && mc.options.getCameraType().isFirstPerson();
      int pitch = fp ? 5 : 10;
      int yaw = pitch * 2;
      float scale = e.getBbHeight() / 1.8F;

      for (int i = 0; i < pitch; i++) {
         double polar = Math.PI * (double)(i + 1) / (double)pitch;

         for (int j = 0; j < yaw; j++) {
            double az = (Math.PI * 2) * (double)(j + 1) / (double)yaw;
            double ox = Math.sin(polar) * Math.sin(az) * 1.5;
            double oy = Math.cos(polar) * 1.5;
            double oz = Math.sin(polar) * Math.cos(az) * 1.5;
            mc.particleEngine
               .add(
                  new BreachParticle(mc.level, cloud, pos, ox * (double)e.getBbWidth(), oy * (double)e.getBbHeight() / 2.0, oz * (double)e.getBbWidth(), scale)
               );
         }
      }
   }

   static List<PropertyBinding> props(LivingEntity e, String type) {
      List<PropertyBinding> out = new ArrayList<>();
      ActiveHero hero = ActiveHero.of(e);
      HeroRendererScript r = hero == null ? null : ClientHeroes.renderer(hero.suitId);
      if (r == null) {
         return out;
      } else {
         JSEntity js = null;

         for (Object o : r.properties()) {
            if (o instanceof PropertyBinding) {
               PropertyBinding pb = (PropertyBinding)o;
               if (pb.type.equals(type) && pb.cloud != null) {
                  if (js == null) {
                     js = JSEntity.of(e);
                  }

                  if (pb.test(js)) {
                     out.add(pb);
                  }
               }
            }
         }

         return out;
      }
   }

   @SubscribeEvent
   public static void tick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && !mc.isPaused()) {
         for (Entity en : mc.level.entitiesForRendering()) {
            if (en instanceof LivingEntity) {
               LivingEntity e = (LivingEntity)en;
               if (e.isAlive() && ActiveHero.of(e) != null) {
                  for (PropertyBinding pb : props(e, "fiskheroes:particle_cloud")) {
                     bodyCloud(mc, e, pb.cloud);
                  }
               }
            }
         }
      }
   }

   private static void bodyCloud(Minecraft mc, LivingEntity e, CloudDef cloud) {
      double x = e.getX();
      double y = e.getY() + (double)(e.getBbHeight() / 2.0F);
      double z = e.getZ();
      double spread = 0.2;
      double m = 1.0;
      int thickness = 4;
      if (e == mc.player && mc.options.getCameraType().isFirstPerson()) {
         spread *= 6.0;
         m = -0.5;
         thickness = 1;
      }

      Vec3 v = e.getDeltaMovement();

      for (int i = 0; i < thickness; i++) {
         mc.particleEngine
            .add(
               new CloudParticle(
                  mc.level,
                  cloud,
                  x + (Math.random() * 2.0 - 1.0) * spread,
                  y + (Math.random() * 2.0 - 1.0) * spread,
                  z + (Math.random() * 2.0 - 1.0) * spread,
                  v.x * m,
                  v.y * m,
                  v.z * m,
                  false
               )
            );
      }
   }

   private static void shadowColumn(LivingEntity e) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         CloudDef cloud = CloudDef.get("fiskheroes:shadow_smoke");
         float yaw = e.yBodyRot * (float) (Math.PI / 180.0);
         double sx = e.getX() - (double)Mth.cos(yaw) * 0.5;
         double sz = e.getZ() - (double)Mth.sin(yaw) * 0.5;
         double sy = e.getY() + 0.25;

         for (double p = 0.0; p <= 16.0; p += 0.15) {
            mc.particleEngine.add(new CloudParticle(mc.level, cloud, sx, sy + p, sz, 0.0, 0.1, 0.0, false));
         }
      }
   }

   private static void telekinesis(LivingEntity caster, Entity grabbed) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         List<PropertyBinding> aura = props(caster, "fiskheroes:telekinesis");
         int n = Mth.floor(1.0 + Math.sqrt((double)(grabbed.getBbWidth() * grabbed.getBbHeight())) * 10.0);
         int index = 0;

         for (PropertyBinding pb : aura) {
            Random rand = new Random(253151369061L + (long)(grabbed.tickCount / 6 * ++index) * 7694536L);

            for (int j = 0; j < n; j++) {
               Vec3 rot = new Vec3(rand.nextDouble() * 2.0 - 1.0, rand.nextDouble() * 2.0 - 1.0, rand.nextDouble() * 2.0 - 1.0).normalize();
               Vec3 dir = new Vec3(rand.nextDouble() * 2.0 - 1.0, rand.nextDouble() * 2.0 - 1.0, rand.nextDouble() * 2.0 - 1.0).normalize();
               mc.particleEngine.add(new CloudEffects.Orbit(mc.level, pb.cloud, grabbed, rot, dir));
            }
         }

         boolean fp = caster == mc.player && mc.options.getCameraType().isFirstPerson();
         float scale = DataStore.get(caster, "fiskheroes:scale") instanceof Number s ? s.floatValue() : 1.0F;

         for (PropertyBinding pb : props(caster, "fiskheroes:telekinesis_chain")) {
            Vec3 src = hand(caster, fp ? pb.firstPerson : pb.offset, fp, scale, pb.anchor);
            Vec3 dest = grabbed.getBoundingBox().getCenter();
            float length = (float)src.distanceTo(dest);

            for (float f = 0.0F; f <= length; f += 0.15F) {
               mc.particleEngine.add(new CloudEffects.Chain(mc.level, pb.cloud, caster, grabbed, src, f / length));
            }
         }
      }
   }

   public static Vec3 hand(LivingEntity e, float[] off, boolean firstPerson, float scale) {
      return hand(e, off, firstPerson, scale, null);
   }

   public static Vec3 hand(LivingEntity e, float[] off, boolean firstPerson, float scale, String anchor) {
      Vec3 look = e.getViewVector(1.0F);
      if (firstPerson) {
         Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         Vec3 up = right.cross(look).normalize();
         return e.getEyePosition()
            .add(right.scale((double)(-off[0] / 16.0F * scale)))
            .add(up.scale((double)(-off[1] / 16.0F * scale)))
            .add(look.scale((double)(-off[2] / 16.0F * scale)));
      } else {
         float yaw = e.yBodyRot * (float) (Math.PI / 180.0);
         Vec3 right = new Vec3((double)(-Mth.cos(yaw)), 0.0, (double)(-Mth.sin(yaw)));
         Vec3 fwd = new Vec3((double)(-Mth.sin(yaw)), 0.0, (double)Mth.cos(yaw));
         double shoulder = e.getY() + 1.375 * (double)scale * (double)e.getBbHeight() / 1.8;
         double side = "leftArm".equals(anchor) ? -0.3125 : "head".equals(anchor) || "body".equals(anchor) ? 0.0 : 0.3125;
         Vec3 base = new Vec3(e.getX(), shoulder + ("head".equals(anchor) ? 0.125 * (double)scale : 0.0), e.getZ()).add(right.scale(side * (double)scale));
         return base.add(right.scale((double)(-off[0] / 16.0F * scale)))
            .add(0.0, (double)(-off[1] / 16.0F * scale), 0.0)
            .add(fwd.scale((double)(-off[2] / 16.0F * scale)));
      }
   }

   static final class Chain extends CloudParticle {
      private final LivingEntity caster;
      private final Entity grabbed;
      private final Vec3 src;
      private final float progress;

      Chain(ClientLevel level, CloudDef cloud, LivingEntity caster, Entity grabbed, Vec3 src, float progress) {
         super(level, cloud, src.x, src.y, src.z, 0.0, 0.0, 0.0, false);
         this.caster = caster;
         this.grabbed = grabbed;
         this.src = src;
         this.progress = progress;
         this.quadSize *= 0.35F;
         this.lifetime /= 2;
         this.hasPhysics = false;
         this.follow();
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
      }

      private void follow() {
         Vec3 dest = this.grabbed.getBoundingBox().getCenter();
         Vec3 mid = this.caster.getEyePosition().add(this.caster.getViewVector(1.0F).scale(this.src.distanceTo(dest)));
         float t = this.progress;
         float u = 1.0F - t;
         Vec3 v = this.src.scale((double)(u * u)).add(mid.scale((double)(2.0F * u * t))).add(dest.scale((double)(t * t)));
         this.setPos(v.x, v.y, v.z);
      }

      @Override
      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            this.update(0.0F);
            if (sprite(0) != null) {
               this.setSprite(sprite(10 - this.age));
            }

            this.alpha = this.age < 2 ? 0.0F : Math.min(1.2F - (float)this.age / (float)this.lifetime * 0.6F, 1.0F);
            if (DataStore.get(this.caster, "fiskheroes:telekinesis") instanceof Boolean b && b) {
               this.follow();
               this.xo = this.x;
               this.yo = this.y;
               this.zo = this.z;
            }
         }
      }
   }

   static final class Orbit extends CloudParticle {
      private final Entity origin;
      private Vec3 rotation;
      private final Vec3 direction;

      Orbit(ClientLevel level, CloudDef cloud, Entity origin, Vec3 rot, Vec3 dir) {
         super(level, cloud, origin.getX(), origin.getY(), origin.getZ(), 0.0, 0.0, 0.0, true);
         this.origin = origin;
         this.rotation = rot;
         this.direction = dir;
         this.lifetime = (int)(6.0 / (Math.random() * 0.4 + 0.6));
         this.quadSize = this.quadSize * (0.8F + this.random.nextFloat() * 0.2F);
         this.hasPhysics = false;
         this.place();
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
      }

      private void place() {
         float f = 0.4F;
         this.rotation = this.rotation
            .xRot((float)(this.direction.x * (double)f))
            .yRot((float)(this.direction.y * (double)f))
            .zRot((float)(this.direction.z * (double)f));
         double cx = this.origin.getX();
         double cy = this.origin.getY() + (double)(this.origin.getBbHeight() / 2.0F);
         double cz = this.origin.getZ();
         float s = 2.5F;
         this.setPos(
            cx + this.rotation.x * (double)this.origin.getBbWidth() / 2.0 * (double)s,
            cy + this.rotation.y * (double)this.origin.getBbHeight() / 2.0 * (double)s * 0.6,
            cz + this.rotation.z * (double)this.origin.getBbWidth() / 2.0 * (double)s
         );
      }

      @Override
      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         this.place();
         float f = CloudDef.curveCrests(Math.min((float)this.age / (float)this.lifetime * 2.0F, 1.0F));
         this.rCol = Mth.lerp(f, this.colors[0][0], this.colors[1][0]);
         this.gCol = Mth.lerp(f, this.colors[0][1], this.colors[1][1]);
         this.bCol = Mth.lerp(f, this.colors[0][2], this.colors[1][2]);
         this.alpha = Math.max(0.8F - (float)this.age / (float)this.lifetime * 0.6F, 0.0F);
         if (sprite(0) != null) {
            this.setSprite(sprite(7 - this.age * 8 / Math.max(this.lifetime, 1)));
         }

         if (++this.age > this.lifetime + 1) {
            this.remove();
         }
      }
   }
}
