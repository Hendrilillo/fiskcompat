package com.hendrilillo.fiskcompat.client.anim;

import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.WebRopeEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class BodyRotations {
   private BodyRotations() {
   }

   private static float interp(LivingEntity e, String var, float pt) {
      return DataStore.getInterpolated(e, var, pt) instanceof Number n ? n.floatValue() : 0.0F;
   }

   static float curve(float f) {
      return (float)((Math.sin((double)(f * 2.0F - 1.0F) * Math.PI / 2.0) + 1.0) / 2.0);
   }

   public static void apply(LivingEntity e, PoseStack pose, float pt) {
      if (e instanceof Player) {
         Vec3 motion = new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo);
         gliding(e, motion, pose, pt);
         WebRopeEntity rope = WebSwinging.rope(e);
         float timer = interp(e, "fiskheroes:web_swinging_timer", pt) * (1.0F - interp(e, "fiskheroes:web_rappel_timer", pt));
         if (rope != null && timer > 0.0F) {
            double dx = Mth.lerp((double)pt, rope.xo, rope.getX()) - Mth.lerp((double)pt, e.xo, e.getX());
            double dy = Mth.lerp((double)pt, rope.yo, rope.getY())
               + (double)(rope.getBbHeight() / 2.0F)
               - Mth.lerp((double)pt, e.yo, e.getY())
               - (double)e.getEyeHeight();
            double dz = Mth.lerp((double)pt, rope.zo, rope.getZ()) - Mth.lerp((double)pt, e.zo, e.getZ());
            webSwing(e, motion, pose, dx, dy, dz, timer, pt);
         }
      }
   }

   private static void gliding(LivingEntity e, Vec3 motion, PoseStack pose, float pt) {
      float f = interp(e, "fiskheroes:gliding_timer", pt);
      if (!(f <= 0.0F)) {
         f = curve(f);
         Vec3 look = e.getViewVector(pt);
         double vel = motion.x * motion.x + motion.z * motion.z;
         double dir = look.x * look.x + look.z * look.z;
         pose.mulPose(Axis.XP.rotationDegrees(f * -(e.getXRot() + 90.0F)));
         if (vel > 0.0 && dir > 0.0) {
            double d = (motion.x * look.x + motion.z * look.z) / Math.sqrt(vel * dir);
            double d1 = motion.x * look.z - motion.z * look.x;
            pose.mulPose(Axis.YP.rotationDegrees((float)(Math.signum(d1) * Math.acos(Mth.clamp(d, -1.0, 1.0)) * 180.0 / Math.PI)));
         }
      }
   }

   private static void webSwing(LivingEntity e, Vec3 motion, PoseStack pose, double dx, double dy, double dz, float timer, float pt) {
      double yaw = Math.toRadians((double)Mth.lerp(pt, e.yRotO, e.getYRot()));
      double l = motion.length();
      Vec3 v = rotY(new Vec3(0.0, 0.0, 1.0), yaw);
      Vec3 m = (l > 0.0 ? motion.normalize() : Vec3.ZERO).add(e.getViewVector(pt));
      double k = Math.min(l, 1.0);
      m = m.scale(k).add(v.scale(1.0 - k));
      double vert = Math.sqrt(m.x * m.x + m.z * m.z);
      float yOffset = 1.62F;
      timer = curve(timer);
      pose.translate(0.0F, yOffset, 0.0F);
      pose.mulPose(Axis.XP.rotationDegrees((float)(Math.toDegrees(Math.atan2(m.y, vert)) * (double)timer)));
      double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      Vec3 h = new Vec3(dx, 0.0, dz);
      h = h.lengthSqr() > 0.0 ? h.normalize().scale(len) : h;
      pose.mulPose(Axis.ZP.rotationDegrees((float)(rotY(h, yaw).x * k * (double)timer)));
      pose.translate(0.0F, -yOffset, 0.0F);
   }

   public static void glidingPose(LivingEntity e, HumanoidModel<?> model, float pt) {
      float t = interp(e, "fiskheroes:gliding_timer", pt);
      if (!(t <= 0.0F) && e instanceof Player) {
         ActiveHero hero = ActiveHero.of(e);
         HeroRendererScript r = hero == null ? null : ClientHeroes.renderer(hero.suitId);
         if (r != null) {
            t = curve(t);
            float f = e.getAttackAnim(pt);
            f = 1.0F - (f > 0.5F ? 1.0F - f : f) * 2.0F;
            float f1 = 1.0F;
            Vec3 motion = new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo);
            if (motion.y < 0.0) {
               f1 = 1.0F - (float)Math.pow(-motion.normalize().y, 1.5);
            }

            model.head.xRot = model.head.xRot * (1.0F - t) - t * (float) (Math.PI / 4);
            model.hat.xRot = model.head.xRot;
            boolean wingsuit = r.hasEffect("fiskheroes:wingsuit");
            float f2 = f1 * -1.570796F - (1.0F - f1) * 0.261799F;
            boolean right = e.getMainHandItem().isEmpty();
            boolean left = e.getOffhandItem().isEmpty();
            if (!r.hasEffect("fiskheroes:cape")) {
               if (wingsuit) {
                  model.rightArm.zRot -= t * f2 * 0.8F * f;
                  model.rightArm.xRot += t * 0.25F * f;
                  model.leftArm.zRot += t * f2 * 0.8F;
                  model.leftArm.xRot += t * 0.25F;
                  if (!left) {
                     model.leftArm.xRot += (float) (Math.PI / 10);
                  }

                  if (!right) {
                     model.rightArm.xRot += (float) (Math.PI / 10);
                  }

                  model.rightLeg.zRot -= t * f2 * 0.1F * f;
                  model.rightLeg.xRot += t * 0.15F * f;
                  model.leftLeg.zRot += t * f2 * 0.1F;
                  model.leftLeg.xRot += t * 0.15F;
               } else {
                  float f3 = Mth.wrapDegrees(Mth.lerp(pt, e.yRotO, e.getYRot()) - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)) / 180.0F;
                  if (right) {
                     model.rightArm.zRot -= t * f2 * 0.8F * f;
                     model.rightArm.xRot += (t * 0.2F - f3 * 0.4F) * f;
                  }

                  if (left) {
                     model.leftArm.zRot += t * f2 * 0.8F;
                     model.leftArm.xRot += t * 0.2F + f3 * 0.4F;
                  }
               }
            } else {
               if (right) {
                  model.rightArm.zRot -= t * f2 * 0.8F * f;
                  model.rightArm.xRot -= t * 0.025F * f;
               }

               if (left) {
                  model.leftArm.zRot += t * f2 * 0.8F;
                  model.leftArm.xRot -= t * 0.025F;
               }
            }
         }
      }
   }

   private static Vec3 rotY(Vec3 v, double angle) {
      double c = Math.cos(angle);
      double s = Math.sin(angle);
      return new Vec3(v.x * c + v.z * s, v.y, v.z * c - v.x * s);
   }
}
