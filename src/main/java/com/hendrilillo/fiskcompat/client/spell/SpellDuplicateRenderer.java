package com.hendrilillo.fiskcompat.client.spell;

import com.hendrilillo.fiskcompat.client.SuitLayer;
import com.hendrilillo.fiskcompat.client.SuitModel;
import com.hendrilillo.fiskcompat.entity.SpellDuplicateEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

public class SpellDuplicateRenderer extends LivingEntityRenderer<SpellDuplicateEntity, PlayerModel<SpellDuplicateEntity>> {
   public SpellDuplicateRenderer(Context ctx) {
      super(ctx, new PlayerModel(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
      this.addLayer(new ItemInHandLayer(this, ctx.getItemInHandRenderer()));
      this.addLayer(new SuitLayer(this, new SuitModel(ctx.bakeLayer(SuitModel.LAYER))));
   }

   public ResourceLocation getTextureLocation(SpellDuplicateEntity e) {
      return e.owner() instanceof AbstractClientPlayer p ? p.getSkin().texture() : DefaultPlayerSkin.getDefaultTexture();
   }

   protected boolean shouldShowName(SpellDuplicateEntity e) {
      return false;
   }
}
