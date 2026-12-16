package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.entity.CactusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

public class CactusRenderer extends EntityRenderer<CactusEntity> {
   public CactusRenderer(Context ctx) {
      super(ctx);
      this.shadowRadius = 0.4F;
   }

   public ResourceLocation getTextureLocation(CactusEntity e) {
      return TextureAtlas.LOCATION_BLOCKS;
   }

   public void render(CactusEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      pose.pushPose();
      float body = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot);
      pose.mulPose(Axis.YP.rotationDegrees(180.0F - body));
      float speed = e.walkAnimation.speed(pt);
      if (speed >= 0.01F) {
         float f3 = 13.0F;
         float f4 = e.walkAnimation.position(pt) + 6.0F;
         float f5 = (Math.abs(f4 % f3 - f3 * 0.5F) - f3 * 0.25F) / (f3 * 0.25F);
         pose.mulPose(Axis.ZP.rotationDegrees(6.5F * f5));
      }

      if (e.deathTime > 0) {
         float f = Math.min(Mth.sqrt(((float)e.deathTime + pt - 1.0F) / 20.0F * 1.6F), 1.0F);
         pose.mulPose(Axis.ZP.rotationDegrees(f * 90.0F));
      }

      pose.translate(-0.5, 0.0, -0.5);
      BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
      int overlay = OverlayTexture.pack(0.0F, e.hurtTime > 0 || e.deathTime > 0);

      for (int i = 0; i < e.cactusSize(); i++) {
         dispatcher.renderSingleBlock(Blocks.CACTUS.defaultBlockState(), pose, buffers, light, overlay);
         pose.translate(0.0F, 1.0F, 0.0F);
      }

      pose.popPose();
      super.render(e, yaw, pt, pose, buffers, light);
   }
}
