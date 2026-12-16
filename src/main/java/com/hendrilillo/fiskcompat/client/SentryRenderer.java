package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.entity.SentryEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class SentryRenderer extends HumanoidMobRenderer<SentryEntity, HumanoidModel<SentryEntity>> {
   private static final ResourceLocation EMPTY = ResourceLocation.fromNamespaceAndPath("fiskcompat", "textures/entity/empty.png");

   public SentryRenderer(Context ctx) {
      super(ctx, new HumanoidModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
   }

   public ResourceLocation getTextureLocation(SentryEntity entity) {
      return EMPTY;
   }
}
