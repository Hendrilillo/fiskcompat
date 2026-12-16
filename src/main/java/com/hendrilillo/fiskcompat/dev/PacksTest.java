package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.packs.HeroPacksScreen;
import com.hendrilillo.fiskcompat.client.packs.UrlInstallScreen;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
final class PacksTest {
   private static int t = -1;
   private static int waitUntil;

   private PacksTest() {
   }

   private static long count(String domain) {
      return HeroRegistry.all().stream().filter(h -> h.id().startsWith(domain + ":")).count();
   }

   @SubscribeEvent
   public static void tick(Post event) {
      if (AutoTest.ENABLED && AutoTest.MODE.equals("packs")) {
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
               AutoTestClient.shot(mc, "packs_title.png");
            }

            if (t == 42) {
               FiskCompat.LOGGER.info("[autotest] packs: knights={} trajes", count("knights"));
               mc.setScreen(new HeroPacksScreen(mc.screen));
            }

if (t == 50) {
               AutoTestClient.shot(mc, "packs_screen.png");
            }

            if (t == 52 && mc.screen instanceof HeroPacksScreen s) {
               s.toggleForTest("knights");
            }

            if (t == 56) {
               AutoTestClient.shot(mc, "packs_knights_off.png");
            }

            if (t == 58 && mc.screen instanceof HeroPacksScreen s) {
               s.onClose();
            }

            if (t == 80) {
               FiskCompat.LOGGER.info("[autotest] packs: tras desactivar knights={} trajes, pantalla={}", count("knights"), mc.screen);
               mc.setScreen(new HeroPacksScreen(mc.screen));
            }

            if (t == 84 && mc.screen instanceof HeroPacksScreen s) {
               s.toggleForTest("knights");
            }

            if (t == 86 && mc.screen instanceof HeroPacksScreen s) {
               s.onClose();
            }

            if (t == 110) {
               FiskCompat.LOGGER.info("[autotest] packs: tras activar knights={} trajes", count("knights"));
               String url = System.getProperty("vars", "");
               if (!url.isEmpty()) {
                  HeroPacksScreen s = new HeroPacksScreen(mc.screen);
                  mc.setScreen(s);
                  UrlInstallScreen u = new UrlInstallScreen(s);
                  mc.setScreen(u);
                  u.children().stream().filter(c -> c instanceof EditBox).findFirst().ifPresent(c -> ((EditBox)c).setValue(url));
               }
            }

            if (t == 114) {
               AutoTestClient.shot(mc, "packs_url.png");
            }

            if (t == 116 && mc.screen != null) {
               mc.screen
                  .children()
                  .stream()
                  .filter(
                     c -> {
                        if (c instanceof Button b && b.getMessage().getString().toLowerCase().contains("descargar")
                           || c instanceof Button b2 && b2.getMessage().getString().toLowerCase().contains("download")) {
                           return true;
                        }

                        return false;
                     }
                  )
                  .findFirst()
                  .ifPresent(c -> ((Button)c).onPress());
            }

            if (t == 160) {
               AutoTestClient.shot(mc, "packs_downloaded.png");
               FiskCompat.LOGGER.info("[autotest] packs: pantalla tras descargar={}", mc.screen);
            }

            if (t == 162 && mc.screen instanceof HeroPacksScreen s) {
               s.onClose();
            }

            if (t == 190) {
               FiskCompat.LOGGER.info("[autotest] packs: al final knights={} trajes", count("knights"));
               mc.setScreen(new com.hendrilillo.fiskcompat.client.packs.ReportScreen(mc.screen));
            }

            if (t == 215) {
               AutoTestClient.shot(mc, "packs_report.png");
            }

            if (t == 225) {
               mc.stop();
            }
         }
      }
   }
}
