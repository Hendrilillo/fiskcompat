package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

final class DualTest {
   private DualTest() {
   }

   private static ItemStack[] items() {
      return new ItemStack[]{
         Weapons.makeDual(new ItemStack((ItemLike)FiskContent.KATANA.get())),
         Weapons.makeDual(new ItemStack((ItemLike)FiskContent.TACTICAL_TONFA.get())),
         new ItemStack((ItemLike)FiskContent.KATANA.get()),
         new ItemStack((ItemLike)FiskContent.COMPOUND_BOW.get()),
         new ItemStack((ItemLike)FiskContent.QUIVER.get()),
         new ItemStack((ItemLike)FiskContent.SUIT_FABRICATOR.get()),
         new ItemStack((ItemLike)FiskContent.COSMIC_SUIT_FABRICATOR.get()),
         new ItemStack((ItemLike)FiskContent.SUIT_DATABASE.get())
      };
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         String[] names = new String[]{"katana", "tonfa", "single"};
         if (t == 0) {
            IntegratedServer sv = mc.getSingleplayerServer();
            sv.execute(() -> {
               ServerPlayer sp = (ServerPlayer)sv.getPlayerList().getPlayers().get(0);
               sp.getInventory().items.clear();
               ItemStack[] it = items();

               for (int ix = 0; ix < it.length; ix++) {
                  sp.getInventory().setItem(ix, it[ix]);
               }

               sp.teleportTo(sp.getX(), sp.getY() + 3.0, sp.getZ());
            });
            mc.options.hideGui = false;
            mc.options.fov().set(40);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         for (int i = 0; i < 3; i++) {
            int at = 10 + i * 30;
            if (t == at) {
               int k = i;
               mc.player.getInventory().selected = k;
               mc.getSingleplayerServer()
                  .execute(() -> ((ServerPlayer)mc.getSingleplayerServer().getPlayerList().getPlayers().get(0)).getInventory().selected = k);
               mc.player.setYRot(0.0F);
               mc.player.setXRot(10.0F);
            }

            if (t == at + 12) {
               AutoTestClient.shot(mc, "dual_" + names[i] + "_front.png");
            }

            if (t == at + 13) {
               mc.player.setYRot(60.0F);
            }

            if (t == at + 18) {
               AutoTestClient.shot(mc, "dual_" + names[i] + "_side.png");
            }

            if (t == at + 19) {
               mc.player.setYRot(-60.0F);
            }

            if (t == at + 24) {
               AutoTestClient.shot(mc, "dual_" + names[i] + "_side2.png");
            }
         }

         if (t == 100) {
            mc.player.getInventory().selected = 5;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == 106) {
            AutoTestClient.shot(mc, "dual_fabricator_hand.png");
         }

         if (t == 107) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 112) {
            AutoTestClient.shot(mc, "dual_fabricator_tp.png");
         }

         if (t == 115) {
            mc.stop();
         }
      }
   }
}
