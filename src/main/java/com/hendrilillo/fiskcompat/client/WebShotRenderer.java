package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.entity.WebShotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WebShotRenderer extends EntityRenderer<WebShotEntity> {
   private static final ResourceLocation STICKY = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/web_24.png");
   private static final int[] ROT = new int[]{0, 0, 2, 0, 3, 1};

   public WebShotRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(WebShotEntity e) {
      return e.kind == WebShotEntity.Kind.STICKY ? STICKY : WebRopeRenderer.TEXTURE;
   }

   public void render(WebShotEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      Entity lightFrom = e.hitEntity() != null ? e.hitEntity() : null;
      if (lightFrom != null) {
         light = this.entityRenderDispatcher.getPackedLightCoords(lightFrom, pt);
      } else if (e.inGround()) {
         Direction dir = Direction.from3DDataValue(e.blockSide());
         BlockPos bp = (e.plotAnchor() != null ? BlockPos.containing(e.plotAnchor()) : e.blockPosition()).relative(dir);
         light = LevelRenderer.getLightColor(e.level(), bp);
      }

      float size = e.kind == WebShotEntity.Kind.STICKY ? 12.0F : 8.0F;
      float grapple = Mth.lerp(pt, e.prevGrappleTimer, e.grappleTimer);
      float in = Mth.lerp(grapple, 8.0F, -1.5F) / 16.0F;
      float w = Mth.lerp(grapple, 2.0F, size) / 32.0F;
      float alpha = Math.min(1.0F, 1.0F - ((float)e.tickCount + pt - 20.0F) / (float)(e.lifespan() - 20));
      if (!(alpha <= 0.0F)) {
         pose.pushPose();
         Entity hit = e.hitEntity();
         if (hit != null) {
            Vec3 now = e.getPosition(pt);
            Vec3 at = hit.getPosition(pt);
            pose.translate(at.x - now.x, at.y - now.y, at.z - now.z);
            float bodyYaw = hit instanceof LivingEntity le ? Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot) : hit.getYRot();
            pose.mulPose(Axis.YP.rotationDegrees(-(bodyYaw - 180.0F)));
            if (e.hitOffset != null) {
               float r = hit.getBbWidth() / 2.0F;
               pose.translate(e.hitOffset.x * (double)r, e.hitOffset.y, e.hitOffset.z * (double)r);
               pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(e.hitOffset.x, e.hitOffset.z))));
            }
         } else {
            Vec3 plot = e.inGround() ? e.plotAnchor() : null;
            if (plot != null) {
               Vec3 now = e.getPosition(pt);
               Vec3 at = Sable.toWorldRender(e.level(), plot, pt);
               pose.translate(at.x - now.x, at.y - now.y, at.z - now.z);
            }

            pose.translate(0.0F, e.getBbHeight() / 2.0F, 0.0F);
            if (plot != null) {
               Quaternionf q = Sable.renderRotation(e.level(), plot, pt);
               if (q != null) {
                  pose.mulPose(q);
               }
            }

            if (e.inGround()) {
               Direction dir = Direction.from3DDataValue(e.blockSide());
               if (dir.getStepY() != 0) {
                  pose.mulPose(Axis.XP.rotationDegrees((float)(-90 * dir.getStepY())));
               } else {
                  pose.mulPose(Axis.YP.rotationDegrees((float)(90 * ROT[dir.ordinal()])));
               }
            } else {
               Vec3 m = e.getDeltaMovement();
               float yRot = (float)Math.toDegrees(Math.atan2(m.x, m.z));
               float xRot = (float)Math.toDegrees(Math.atan2(m.y, m.horizontalDistance()));
               pose.mulPose(Axis.YP.rotationDegrees(yRot + 180.0F));
               pose.mulPose(Axis.XP.rotationDegrees(xRot));
            }
         }

         pose.mulPose(Axis.ZP.rotationDegrees((float)(e.getId() * 20)));
         pose.translate(0.0F, 0.0F, -0.05875F);
         VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(this.getTextureLocation(e)));
         Pose p = pose.last();
         int c = (int)(alpha * 255.0F) << 24 | 16777215;
         float[][] quads = new float[][]{
            {-w, 0.0F, in, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F, 0.0F, w, in, 0.5F, 0.0F, -w, w, in, 0.0F, 0.0F},
            {w, 0.0F, in, 1.0F, 0.5F, w, w, in, 1.0F, 0.0F, 0.0F, w, in, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F},
            {-w, 0.0F, in, 0.0F, 0.5F, -w, -w, in, 0.0F, 1.0F, 0.0F, -w, in, 0.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F},
            {0.0F, -w, in, 0.5F, 1.0F, w, -w, in, 1.0F, 1.0F, w, 0.0F, in, 1.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F}
         };
         Matrix4f m4 = p.pose();
         Vector3f n = p.normal().transform(new Vector3f(0.0F, 0.0F, 1.0F));

         for (float[] q : quads) {
            for (int i = 0; i < 4; i++) {
               Vector3f v = m4.transformPosition(q[i * 5], q[i * 5 + 1], q[i * 5 + 2], new Vector3f());
               vc.addVertex(v.x, v.y, v.z, c, q[i * 5 + 3], q[i * 5 + 4], OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
            }
         }

         pose.popPose();
      }
   }
}
