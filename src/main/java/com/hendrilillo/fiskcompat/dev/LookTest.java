package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;

final class LookTest {
   private LookTest() {
   }

   private static Object parse(String v) {
      if (!v.equals("true") && !v.equals("false")) {
         try {
            return Float.parseFloat(v);
         } catch (NumberFormatException var2) {
            return v;
         }
      } else {
         return Boolean.parseBoolean(v);
      }
   }

   private static void setVars(Minecraft mc) {
      String vars = System.getProperty("vars", "");
      if (!vars.isEmpty()) {
         IntegratedServer sv = mc.getSingleplayerServer();

         for (String kv : vars.split(",")) {
            String[] p = kv.split("=", 2);
            if (p.length >= 2) {
               Object v = parse(p[1]);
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
            mc.options.hideGui = true;
            mc.options.fov().set(40);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.player.setXRot(10.0F);
            IntegratedServer sv = mc.getSingleplayerServer();
            sv.execute(() -> ((ServerPlayer)sv.getPlayerList().getPlayers().get(0)).getInventory().items.clear());
         }

         if (t == 10) {
            AutoTestClient.shot(mc, "look_plain.png");
         }

         if (t == 11 || t == 13 || t == 15) {
            setVars(mc);
         }

         if (t == 40) {
            AutoTestClient.shot(mc, "look_vars.png");
         }

         if (t == 41) {
            IntegratedServer sv = mc.getSingleplayerServer();
            sv.execute(() -> {
               ((BooleanValue)sv.overworld().getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, sv);
               sv.overworld().setDayTime(18000L);
            });
         }

         if (t == 70) {
            AutoTestClient.shot(mc, "look_night.png");
         }

         if (t == 71) {
            IntegratedServer sv = mc.getSingleplayerServer();
            sv.execute(() -> sv.overworld().setDayTime(6000L));
         }

         if (t == 72) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(70);
            mc.player.setYRot(180.0F);
            mc.player.setXRot(30.0F);
            mc.options.hideGui = false;
         }

         if (t == 80) {
            AutoTestClient.shot(mc, "look_fp.png");
         }

         if (t == 81) {
            setVars(mc);
         }

         if (t == 90) {
            AutoTestClient.shot(mc, "look_fp2.png");
         }

         if (t == 95) {
            mc.stop();
         }
      }
   }
}
