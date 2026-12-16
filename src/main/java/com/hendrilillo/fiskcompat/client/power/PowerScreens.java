package com.hendrilillo.fiskcompat.client.power;

import com.hendrilillo.fiskcompat.power.PowerHooks;
import com.hendrilillo.fiskcompat.power.ShapeShift;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class PowerScreens {
   private PowerScreens() {
   }

   public static void init() {
      PowerHooks.localKey = PowerScreens::key;
   }

   private static void key(Player p, String key) {
      Minecraft mc = Minecraft.getInstance();
      if (p == mc.player && mc.screen == null) {
         if (key.equals("SHAPE_SHIFT") && ShapeShift.active(p)) {
            mc.setScreen(new DisguiseScreen());
         }

         if (key.equals("SPELL_MENU")) {
            SpellClient.openMenu(p);
         }
      }
   }

   @SubscribeEvent
   public static void nameTag(RenderNameTagEvent event) {
      if (event.getEntity() instanceof Player p) {
         String d = ShapeShift.disguise(p);
         if (d != null) {
            event.setContent(Component.literal(d));
         }
      }
   }
}
