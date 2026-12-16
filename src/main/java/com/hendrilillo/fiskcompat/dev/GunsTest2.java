package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.entity.SentryEntity;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class GunsTest2 {
   private GunsTest2() {
   }

   private static void log(String fmt, Object... a) {
      FiskCompat.LOGGER.info("[autotest] " + fmt, a);
   }

   private static void server(Minecraft mc, Consumer<ServerPlayer> c) {
      IntegratedServer server = mc.getSingleplayerServer();
      if (server != null) {
         server.execute(() -> c.accept((ServerPlayer)server.getPlayerList().getPlayers().get(0)));
      }
   }

   private static Item item() {
      String suit = AutoTest.suits()[0];
      if (suit.contains("captain_cold")) {
         return (Item)FiskContent.COLD_GUN.get();
      } else if (suit.contains("heatwave")) {
         return (Item)FiskContent.HEAT_GUN.get();
      } else if (suit.contains("rip_hunter")) {
         return (Item)FiskContent.RIP_HUNTERS_GUN.get();
      } else {
         return suit.contains("chronos") ? (Item)FiskContent.CHRONOS_RIFLE.get() : (Item)FiskContent.GRAPPLING_GUN.get();
      }
   }

   private static boolean beam() {
      return item() == FiskContent.COLD_GUN.get() || item() == FiskContent.HEAT_GUN.get();
   }

   private static boolean grapple() {
      return item() == FiskContent.GRAPPLING_GUN.get();
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         String name = BuiltInRegistries.ITEM.getKey(item()).getPath();
         if (t == 0) {
            mc.player.getInventory().items.clear();
            mc.player.getInventory().setItem(0, new ItemStack(item()));
            mc.player.getInventory().setItem(1, new ItemStack(item()));
            server(
               mc,
               sp -> {
                  for (Entity e : sp.level()
                     .getEntities(
                        sp,
                        sp.getBoundingBox().inflate(40.0),
                        ex -> ex instanceof ItemEntity || ex instanceof Zombie || ex instanceof ArmorStand || ex instanceof SentryEntity
                     )) {
                     e.discard();
                  }

                  sp.getInventory().items.clear();
                  sp.getInventory().setItem(0, new ItemStack(item()));
                  sp.getInventory().setItem(1, new ItemStack(item()));
                  sp.getInventory().selected = 0;
                  sp.setYRot(0.0F);
                  sp.setXRot(0.0F);
                  if (!grapple()) {
                     Zombie z = (Zombie)EntityType.ZOMBIE.create(sp.level());
                     if (z != null) {
                        z.moveTo(sp.getX(), sp.getY(), sp.getZ() + 6.0, 180.0F, 0.0F);
                        z.setNoAi(true);
                        z.setPersistenceRequired();
                        sp.level().addFreshEntity(z);
                     }
                  }
               }
            );
            mc.player.setYRot(0.0F);
            mc.player.setXRot(grapple() ? -20.0F : 0.0F);
            mc.player.getInventory().selected = 0;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
         }

         if (t == 10) {
            AutoTestClient.shot(mc, "guns2_" + name + "_hold.png");
         }

         if (t == 12 && !grapple()) {
            mc.options.keyAttack.setDown(true);
         }

         if (t == 25) {
            if (beam()) {
               mc.options.keyUse.setDown(true);
            } else {
               KeyMapping.click(mc.options.keyUse.getKey());
            }

            log("pos antes: {}", mc.player.position());
         }

         if (t == 27 && !beam()) {
            AutoTestClient.shot(mc, "guns2_" + name + "_shot_fp.png");
         }

         if (t == 45) {
            AutoTestClient.shot(mc, "guns2_" + name + "_fire_fp.png");
         }

         if (t == 46) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 52) {
            AutoTestClient.shot(mc, "guns2_" + name + "_fire_tp.png");
         }

         if (t == 53) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         if (t == 58) {
            AutoTestClient.shot(mc, "guns2_" + name + "_fire_back.png");
         }

         if (t == 70) {
            mc.options.keyUse.setDown(false);
            log("pos despu\u00e9s: {}", mc.player.position());
            server(
               mc,
               sp -> log(
                     "zombi: {}",
                     sp.level()
                        .getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(20.0))
                        .stream()
                        .map(z -> z.getHealth() + (z.isAlive() ? "" : " muerto") + " helado=" + z.getTicksFrozen())
                        .toList()
                  )
            );
         }

         if (t == 75) {
            mc.options.keyAttack.setDown(false);
            log("errores del int\u00e9rprete: {}", FiskVM.reported());
            mc.stop();
         }
      }
   }
}
