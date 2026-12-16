package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.power.Intangibility;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent.OverlayType;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class PowerClient {
   private PowerClient() {
   }

   @SubscribeEvent
   public static void blockOverlay(RenderBlockScreenEffectEvent event) {
      if (event.getOverlayType() == OverlayType.BLOCK && Intangibility.phasing(event.getPlayer())) {
         event.setCanceled(true);
      }
   }
}
