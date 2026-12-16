package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.packs.HeroPacksScreen;
import com.hendrilillo.fiskcompat.client.packs.UrlInstallScreen;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;

/** Prueba de "Descargar todos los heropacks compatibles". */
@EventBusSubscriber(modid = "fiskcompat", value = {Dist.CLIENT})
final class CatalogTest {
   private static int t = -1;
   private static int doneAt = -1;

   private CatalogTest() {
   }

   @SubscribeEvent
   public static void tick(Post event) {
      if (AutoTest.ENABLED && AutoTest.MODE.equals("catalog")) {
         Minecraft mc = Minecraft.getInstance();
         if (t < 0) {
            if (mc.level != null) {
               mc.level.disconnect();
               mc.disconnect(new TitleScreen());
               t = 0;
            }
         } else if (mc.getOverlay() == null) {
            t++;
            if (t == 40) {
               HeroPacksScreen s = new HeroPacksScreen(mc.screen);
               mc.setScreen(s);
               mc.setScreen(new UrlInstallScreen(s));
            }

            if (t == 50) {
               AutoTestClient.shot(mc, "catalog_before.png");
            }

            if (t == 55 && mc.screen instanceof UrlInstallScreen u) {
               u.startAll();
            }

            if (t > 60 && doneAt < 0 && mc.screen instanceof UrlInstallScreen u && !u.busy()) {
               doneAt = t;
            }

            if (doneAt > 0 && t == doneAt + 20) {
               AutoTestClient.shot(mc, "catalog_done.png");
            }

            if (doneAt > 0 && t == doneAt + 25 && mc.screen instanceof UrlInstallScreen u) {
               u.onClose();
            }

            if (doneAt > 0 && t == doneAt + 30 && mc.screen instanceof HeroPacksScreen s) {
               AutoTestClient.shot(mc, "catalog_list.png");
            }

            if (doneAt > 0 && t == doneAt + 35 && mc.screen instanceof HeroPacksScreen s) {
               s.onClose();
            }

            if (doneAt > 0 && t == doneAt + 80) {
               FiskCompat.LOGGER.info("[autotest] catalog: al final {} trajes, {} errores", HeroRegistry.all().size(), HeroRegistry.errors().size());
               mc.stop();
            }
         }
      }
   }
}
