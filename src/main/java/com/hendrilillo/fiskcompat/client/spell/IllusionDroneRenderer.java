package com.hendrilillo.fiskcompat.client.spell;

import com.hendrilillo.fiskcompat.entity.IllusionDroneEntity;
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
import org.joml.Matrix4f;

public class IllusionDroneRenderer extends EntityRenderer<IllusionDroneEntity> {
   private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

   public IllusionDroneRenderer(Context ctx) {
      super(ctx);
      this.shadowRadius = 0.5F;
   }

   public ResourceLocation getTextureLocation(IllusionDroneEntity e) {
      return WHITE;
   }

   public void render(IllusionDroneEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      float fade = Math.min(e.isTargetless() ? 10.0F - ((float)e.cloakTimer + pt) : (float)e.tickCount + pt, 10.0F) / 10.0F;
      if (!(fade <= 0.0F)) {
         pose.pushPose();
         pose.translate(0.0, 0.4, 0.0);
         pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, e.yRotO, e.getYRot())));
         pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pt, e.xRotO, e.getXRot())));
         VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(WHITE));
         int ov = OverlayTexture.pack(0.0F, e.hurtTime > 0);
         box(pose, body, -0.25F, -0.15F, -0.25F, 0.25F, 0.15F, 0.25F, 0.55F, 0.57F, 0.6F, fade, light, ov);
         box(pose, body, -0.32F, -0.04F, -0.32F, 0.32F, 0.04F, 0.32F, 0.3F, 0.31F, 0.34F, fade, light, ov);
         float spin = ((float)e.tickCount + pt) * 60.0F;

         for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float)(45 + i * 90)));
            box(pose, body, -0.03F, -0.03F, 0.25F, 0.03F, 0.03F, 0.55F, 0.35F, 0.36F, 0.4F, fade, light, ov);
            pose.translate(0.0, 0.06, 0.55);
            pose.mulPose(Axis.YP.rotationDegrees(spin));
            box(pose, body, -0.18F, 0.0F, -0.02F, 0.18F, 0.01F, 0.02F, 0.2F, 0.2F, 0.22F, fade * 0.8F, light, ov);
            pose.popPose();
         }

         for (int s = -1; s <= 1; s += 2) {
            box(pose, body, (float)s * 0.2F - 0.03F, -0.2F, 0.05F, (float)s * 0.2F + 0.03F, -0.14F, 0.4F, 0.25F, 0.25F, 0.28F, fade, light, ov);
         }

         VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
         box(pose, glow, -0.08F, -0.06F, 0.25F, 0.08F, 0.06F, 0.27F, 0.3F, 1.0F, 0.45F, fade, 15728880, OverlayTexture.NO_OVERLAY);
         if (e.isShooting()) {
            float flash = ((float)e.tickCount + pt) % 2.5F / 2.5F;

            for (int s = -1; s <= 1; s += 2) {
               float w = 0.05F + flash * 0.07F;
               box(
                  pose,
                  glow,
                  (float)s * 0.2F - w,
                  -0.17F - w,
                  0.4F,
                  (float)s * 0.2F + w,
                  -0.17F + w,
                  0.4F + 0.2F * flash,
                  1.0F,
                  0.85F,
                  0.4F,
                  fade * (1.0F - flash),
                  15728880,
                  OverlayTexture.NO_OVERLAY
               );
            }
         }

         pose.popPose();
         super.render(e, yaw, pt, pose, buffers, light);
      }
   }

   private static void box(
      PoseStack pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b, float a, int light, int overlay
   ) {
      Matrix4f m = pose.last().pose();
      Pose n = pose.last();
      float[][] f = new float[][]{
         {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0.0F, 0.0F, -1.0F},
         {x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, 0.0F, 0.0F, 1.0F},
         {x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1.0F, 0.0F, 0.0F},
         {x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1.0F, 0.0F, 0.0F},
         {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0.0F, 1.0F, 0.0F},
         {x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0.0F, -1.0F, 0.0F}
      };

      for (float[] q : f) {
         float shade = q[13] > 0.0F ? 1.0F : (q[13] < 0.0F ? 0.5F : 0.8F);

         for (int i = 0; i < 4; i++) {
            vc.addVertex(m, q[i * 3], q[i * 3 + 1], q[i * 3 + 2])
               .setColor(r * shade, g * shade, b * shade, a)
               .setUv(0.0F, 0.0F)
               .setOverlay(overlay)
               .setLight(light)
               .setNormal(n, q[12], q[13], q[14]);
         }
      }
   }
}
