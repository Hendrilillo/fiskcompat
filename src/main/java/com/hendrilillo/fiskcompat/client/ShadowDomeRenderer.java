package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.entity.ShadowDomeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor;
import net.neoforged.neoforge.client.event.ViewportEvent.RenderFog;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public class ShadowDomeRenderer extends EntityRenderer<ShadowDomeEntity> {
   private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

   public ShadowDomeRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(ShadowDomeEntity e) {
      return WHITE;
   }

   public void render(ShadowDomeEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      float r = e.currentRadius(pt);
      float dark = e.darkness(pt);
      if (!(r <= 0.1F) && !(dark <= 0.0F)) {
         VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(WHITE));
         Matrix4f m = pose.last().pose();
         Pose n = pose.last();
         int seg = 32;
         int rings = 12;
         float a = 0.92F * dark;

         for (int i = 0; i < rings; i++) {
            float p0 = (float)i / (float)rings * (float) (Math.PI / 2);
            float p1 = (float)(i + 1) / (float)rings * (float) (Math.PI / 2);

            for (int j = 0; j < seg; j++) {
               float t0 = (float)j / (float)seg * (float) (Math.PI * 2);
               float t1 = (float)(j + 1) / (float)seg * (float) (Math.PI * 2);
               float[][] q = new float[][]{pt(r, p0, t0), pt(r, p0, t1), pt(r, p1, t1), pt(r, p1, t0)};

               for (int k = 0; k < 4; k++) {
                  vert(vc, m, n, q[k], a);
               }

               for (int k = 3; k >= 0; k--) {
                  vert(vc, m, n, q[k], a);
               }
            }
         }
      }
   }

   private static float[] pt(float r, float phi, float theta) {
      return new float[]{Mth.cos(phi) * Mth.cos(theta) * r, Mth.sin(phi) * r, Mth.cos(phi) * Mth.sin(theta) * r};
   }

   private static void vert(VertexConsumer vc, Matrix4f m, Pose n, float[] v, float a) {
      vc.addVertex(m, v[0], v[1], v[2])
         .setColor(0.02F, 0.02F, 0.03F, a)
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(0)
         .setNormal(n, 0.0F, 1.0F, 0.0F);
   }

   public boolean shouldRender(ShadowDomeEntity e, Frustum f, double x, double y, double z) {
      return true;
   }

   static float darknessAt(Vec3 cam, float pt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return 0.0F;
      } else {
         float best = 0.0F;

         for (Entity en : mc.level.entitiesForRendering()) {
            if (en instanceof ShadowDomeEntity) {
               ShadowDomeEntity d = (ShadowDomeEntity)en;
               float r = d.currentRadius(pt);
               double dist = cam.distanceTo(d.getPosition(pt));
               if (dist < (double)r && cam.y >= d.getY() - 1.0) {
                  best = Math.max(best, d.darkness(pt));
               }
            }
         }

         return best;
      }
   }

   @SubscribeEvent
   public static void fogColor(ComputeFogColor event) {
      float d = darknessAt(event.getCamera().getPosition(), (float)event.getPartialTick());
      if (!(d <= 0.0F)) {
         event.setRed(Mth.lerp(d, event.getRed(), 0.01F));
         event.setGreen(Mth.lerp(d, event.getGreen(), 0.01F));
         event.setBlue(Mth.lerp(d, event.getBlue(), 0.015F));
      }
   }

   @SubscribeEvent
   public static void fog(RenderFog event) {
      float d = darknessAt(event.getCamera().getPosition(), (float)event.getPartialTick());
      if (!(d <= 0.0F)) {
         event.setNearPlaneDistance(Mth.lerp(d, event.getNearPlaneDistance(), 0.0F));
         event.setFarPlaneDistance(Mth.lerp(d, event.getFarPlaneDistance(), 10.0F));
         event.setCanceled(true);
      }
   }
}
