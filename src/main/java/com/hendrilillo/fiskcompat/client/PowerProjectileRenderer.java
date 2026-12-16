package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class PowerProjectileRenderer extends EntityRenderer<PowerProjectile> {
   private static final ResourceLocation ICE = ResourceLocation.withDefaultNamespace("textures/block/ice.png");
   private static final ResourceLocation CACTUS = ResourceLocation.withDefaultNamespace("textures/block/cactus_side.png");
   private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

   public PowerProjectileRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(PowerProjectile e) {
      return WHITE;
   }

   public void render(PowerProjectile e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      PowerProjectile.Kind k = e.kind();
      if (k != PowerProjectile.Kind.FIREBALL) {
         pose.pushPose();
         if (k == PowerProjectile.Kind.SONIC_WAVE) {
            float r = e.waveRadius(pt);
            float alpha = 0.2F * (1.0F - ((float)e.tickCount + pt) / (float)k.life);
            sphere(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)), r, 0.85F, 0.9F, 1.0F, Math.max(alpha, 0.0F));
            pose.popPose();
         } else {
            Vec3 v = e.getDeltaMovement();
            float yRot = (float)(Mth.atan2(v.x, v.z) * 180.0F / (float)Math.PI);
            float xRot = (float)(Mth.atan2(v.y, v.horizontalDistance()) * 180.0F / (float)Math.PI);
            pose.mulPose(Axis.YP.rotationDegrees(yRot));
            pose.mulPose(Axis.XP.rotationDegrees(-xRot));
            switch (k) {
               case ICICLE:
                  box(pose, buffers.getBuffer(RenderType.entityTranslucent(ICE)), 0.05F, 0.5F, 1.0F, 1.0F, 1.0F, 0.9F, light);
                  break;
               case SPIKE:
                  box(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CACTUS)), 0.02F, 0.35F, 0.8F, 1.0F, 0.6F, 1.0F, light);
                  break;
               case COLD_BALL: {
                  VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                  box(pose, vc, 0.15F, 0.3F, 0.6F, 0.85F, 1.0F, 0.5F, 15728880);
                  box(pose, vc, 0.08F, 0.16F, 0.9F, 1.0F, 1.0F, 0.9F, 15728880);
                  break;
               }
               case ENERGY_BOLT: {
                  int c = boltColor(e);
                  float r = (float)(c >> 16 & 0xFF) / 255.0F;
                  float g = (float)(c >> 8 & 0xFF) / 255.0F;
                  float b = (float)(c & 0xFF) / 255.0F;
                  VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                  box(pose, vc, 0.06F, 0.8F, r, g, b, 0.5F, 15728880);
                  box(pose, vc, 0.025F, 0.75F, Math.min(1.0F, r + 0.6F), Math.min(1.0F, g + 0.6F), Math.min(1.0F, b + 0.6F), 1.0F, 15728880);
               }
            }

            pose.popPose();
         }
      }
   }

   private static int boltColor(PowerProjectile e) {
      if (e.color() != -1) {
         return e.color();
      } else {
         if (e.getOwner() instanceof LivingEntity ls) {
            ActiveHero hero = ActiveHero.of(ls);
            HeroRendererScript r = hero == null ? null : ClientHeroes.renderer(hero.suitId);
            if (r != null) {
               for (Object o : r.properties()) {
                  if (o instanceof PropertyBinding pb && pb.type.equals("fiskheroes:energy_bolt")) {
                     return pb.color.rgb;
                  }
               }
            }
         }

         return 16711680;
      }
   }

   private static void box(PoseStack pose, VertexConsumer vc, float w, float len, float r, float g, float b, float a, int light) {
      Matrix4f m = pose.last().pose();
      Pose n = pose.last();
      float z0 = -len / 2.0F;
      float z1 = len / 2.0F;
      float[][] faces = new float[][]{
         {-w, -w, z0, w, -w, z0, w, w, z0, -w, w, z0, 0.0F, 0.0F, -1.0F},
         {-w, w, z1, w, w, z1, w, -w, z1, -w, -w, z1, 0.0F, 0.0F, 1.0F},
         {-w, -w, z1, -w, -w, z0, -w, w, z0, -w, w, z1, -1.0F, 0.0F, 0.0F},
         {w, w, z1, w, w, z0, w, -w, z0, w, -w, z1, 1.0F, 0.0F, 0.0F},
         {-w, w, z0, w, w, z0, w, w, z1, -w, w, z1, 0.0F, 1.0F, 0.0F},
         {-w, -w, z1, w, -w, z1, w, -w, z0, -w, -w, z0, 0.0F, -1.0F, 0.0F}
      };
      float[][] uv = new float[][]{{0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}};

      for (float[] f : faces) {
         for (int i = 0; i < 4; i++) {
            vc.addVertex(m, f[i * 3], f[i * 3 + 1], f[i * 3 + 2])
               .setColor(r, g, b, a)
               .setUv(uv[i][0], uv[i][1])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(n, f[12], f[13], f[14]);
         }
      }
   }

   private static void sphere(PoseStack pose, VertexConsumer vc, float rad, float r, float g, float b, float a) {
      Matrix4f m = pose.last().pose();
      Pose n = pose.last();
      int lat = 10;
      int lon = 16;

      for (int i = 0; i < lat; i++) {
         float t0 = (float) Math.PI * (float)i / (float)lat - (float) (Math.PI / 2);
         float t1 = (float) Math.PI * (float)(i + 1) / (float)lat - (float) (Math.PI / 2);

         for (int j = 0; j < lon; j++) {
            float p0 = (float) (Math.PI * 2) * (float)j / (float)lon;
            float p1 = (float) (Math.PI * 2) * (float)(j + 1) / (float)lon;
            float[][] pts = new float[][]{{t0, p0}, {t0, p1}, {t1, p1}, {t1, p0}};

            for (float[] q : pts) {
               float x = Mth.cos(q[0]) * Mth.cos(q[1]);
               float y = Mth.sin(q[0]);
               float z = Mth.cos(q[0]) * Mth.sin(q[1]);
               vc.addVertex(m, x * rad, y * rad, z * rad)
                  .setColor(r, g, b, a)
                  .setUv(0.0F, 0.0F)
                  .setOverlay(OverlayTexture.NO_OVERLAY)
                  .setLight(15728880)
                  .setNormal(n, x, y, z);
            }
         }
      }
   }
}
