package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.entity.HeroNpcEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** El NPC con traje: un cuerpo de jugador normal (por si el traje no lo tapa entero) y el traje encima. */
public class HeroNpcRenderer extends HumanoidMobRenderer<HeroNpcEntity, HumanoidModel<HeroNpcEntity>> {
   public HeroNpcRenderer(Context ctx) {
      super(ctx, new HumanoidModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
   }

   public ResourceLocation getTextureLocation(HeroNpcEntity entity) {
      return DefaultPlayerSkin.getDefaultTexture();
   }
}
