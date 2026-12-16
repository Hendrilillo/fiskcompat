package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.entity.GravityWaveEntity;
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
import org.joml.Matrix4f;

public class GravityWaveRenderer extends EntityRenderer<GravityWaveEntity> {
   private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

   public GravityWaveRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(GravityWaveEntity e) {
      return WHITE;
   }

   private static int color(GravityWaveEntity e) {
      if (e.caster() instanceof LivingEntity c) {
         ActiveHero hero = ActiveHero.of(c);
         HeroRendererScript r = hero == null ? null : ClientHeroes.renderer(hero.suitId);
         if (r != null) {
            for (Object o : r.properties()) {
               if (o instanceof PropertyBinding pb && pb.type.equals("fiskheroes:gravity_manipulation")) {
                  return pb.color.rgb;
               }
            }
         }
      }

      return 3334399;
   }

   public void render(GravityWaveEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      float progress = Math.min(((float)e.tickCount + pt) / 16.0F, 1.0F);
      float alpha = (1.0F - progress) / 2.0F;
      if (!(alpha <= 0.0F)) {
         int c = color(e);
         float r = (float)(c >> 16 & 0xFF) / 255.0F;
         float g = (float)(c >> 8 & 0xFF) / 255.0F;
         float b = (float)(c & 0xFF) / 255.0F;
         float r1 = e.radius() / 2.0F * progress;
         float r0 = r1 / 1.5F;
         pose.pushPose();
         pose.translate(0.0F, e.getBbHeight() / 2.0F, 0.0F);
         int side = e.side();
         if (side == 2 || side == 3) {
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
         } else if (side > 3) {
            pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
         }

         VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
         Pose n = pose.last();
         Matrix4f m = pose.last().pose();

         for (int i = 0; i < 36; i++) {
            float a0 = (float)(i * 10) * (float) (Math.PI / 180.0);
            float a1 = (float)((i + 1) * 10) * (float) (Math.PI / 180.0);
            float s0 = Mth.sin(a0);
            float c0 = Mth.cos(a0);
            float s1 = Mth.sin(a1);
            float c1 = Mth.cos(a1);

            for (int face = 0; face < 2; face++) {
               if (face == 0) {
                  vc.addVertex(m, s0 * r1, 0.0F, c0 * r1)
                     .setColor(r, g, b, alpha)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
                  vc.addVertex(m, s1 * r1, 0.0F, c1 * r1)
                     .setColor(r, g, b, alpha)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
                  vc.addVertex(m, s1 * r0, 0.0F, c1 * r0)
                     .setColor(r, g, b, 0.0F)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
                  vc.addVertex(m, s0 * r0, 0.0F, c0 * r0)
                     .setColor(r, g, b, 0.0F)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
               } else {
                  vc.addVertex(m, s0 * r0, 0.0F, c0 * r0)
                     .setColor(r, g, b, 0.0F)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
                  vc.addVertex(m, s1 * r0, 0.0F, c1 * r0)
                     .setColor(r, g, b, 0.0F)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
                  vc.addVertex(m, s1 * r1, 0.0F, c1 * r1)
                     .setColor(r, g, b, alpha)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
                  vc.addVertex(m, s0 * r1, 0.0F, c0 * r1)
                     .setColor(r, g, b, alpha)
                     .setUv(0.0F, 0.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(15728880)
                     .setNormal(n, 0.0F, 1.0F, 0.0F);
               }
            }
         }

         pose.popPose();
      }
   }
}
