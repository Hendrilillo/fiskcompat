package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

final class FpArmTest {
   private FpArmTest() {
   }

   private static void vars(Minecraft mc) {
      String vars = System.getProperty("vars", "");
      if (!vars.isEmpty()) {
         IntegratedServer sv = mc.getSingleplayerServer();

         for (String kv : vars.split(",")) {
            String[] p = kv.split("=", 2);
            if (p.length >= 2) {
               Object v = !p[1].equals("true") && !p[1].equals("false") ? Float.parseFloat(p[1]) : Boolean.parseBoolean(p[1]);
               sv.execute(() -> DataStore.set((Entity)sv.getPlayerList().getPlayers().get(0), p[0], v));
               Sync.setLocal(mc.player, p[0], v);
            }
         }
      }
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         if (t == 0) {
            IntegratedServer sv = mc.getSingleplayerServer();
            sv.execute(() -> {
               ServerPlayer p = (ServerPlayer)sv.getPlayerList().getPlayers().get(0);
               p.getInventory().items.clear();

               for (Entity e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(48.0))) {
                  e.discard();
               }
            });
            mc.options.hideGui = false;
            mc.options.fov().set(70);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t >= 2 && t <= 50 && t % 2 == 0) {
            vars(mc);
         }

         if (t >= 1) {
            mc.player.setYRot(180.0F);
            mc.player.setXRot(20.0F);
         }

         if (t == 30) {
            AutoTestClient.shot(mc, "fparm_1.png");
         }

         if (t == 34) {
            mc.player.swing(InteractionHand.MAIN_HAND);
         }

         if (t == 36) {
            AutoTestClient.shot(mc, "fparm_swing.png");
         }

         if (t == 40) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 50) {
            AutoTestClient.shot(mc, "fparm_front.png");
         }

         if (t == 55) {
            mc.stop();
         }
      }
   }
}
