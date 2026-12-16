package com.hendrilillo.fiskcompat.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class LightsRender {
   private LightsRender() {
   }

   public static RenderType type(ResourceLocation tex) {
      return RenderType.entityTranslucentEmissive(tex);
   }

   public static int fade(float a) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | 16777215;
   }
}
