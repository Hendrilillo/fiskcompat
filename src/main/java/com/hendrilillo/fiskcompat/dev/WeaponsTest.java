package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.entity.ThrownShieldEntity;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

final class WeaponsTest {
   private static final String[] NAMES = new String[]{"shield", "katana", "dual_katana", "chokuto", "scimitar", "dual_tonfa", "bo_staff", "scythe", "emshield"};

   private WeaponsTest() {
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

   private static ItemStack[] hotbar() {
      return new ItemStack[]{
         new ItemStack((ItemLike)FiskContent.CAPTAIN_AMERICAS_SHIELD.get()),
         new ItemStack((ItemLike)FiskContent.KATANA.get()),
         Weapons.makeDual(new ItemStack((ItemLike)FiskContent.KATANA.get())),
         new ItemStack((ItemLike)FiskContent.CHOKUTO.get()),
         new ItemStack((ItemLike)FiskContent.SCIMITAR.get()),
         Weapons.makeDual(new ItemStack((ItemLike)FiskContent.TACTICAL_TONFA.get())),
         new ItemStack((ItemLike)FiskContent.BO_STAFF.get()),
         new ItemStack((ItemLike)FiskContent.RUPTURES_SCYTHE.get()),
         Weapons.setFlag(new ItemStack((ItemLike)FiskContent.CAPTAIN_AMERICAS_SHIELD.get()), "Electromagnetic", true)
      };
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         if (t == 0) {
            ItemStack[] items = hotbar();

            for (int i = 0; i < items.length; i++) {
               mc.player.getInventory().setItem(i, items[i].copy());
            }

            server(
               mc,
               sp -> {
                  for (Entity e : sp.level()
                     .getEntities(
                        sp, sp.getBoundingBox().inflate(30.0), ex -> ex instanceof ItemEntity || ex instanceof ArmorStand || ex instanceof ThrownShieldEntity
                     )) {
                     e.discard();
                  }

                  ItemStack[] it = hotbar();

                  for (int ixx = 0; ixx < it.length; ixx++) {
                     sp.getInventory().setItem(ixx, it[ixx]);
                  }

                  for (int ix = 0; ix < 4; ix++) {
                     ItemEntity e = new ItemEntity(sp.level(), sp.getX() - 1.5 + (double)ix, sp.getY(), sp.getZ() + 3.0, hotbar()[ix * 2]);
                     e.setNoPickUpDelay();
                     e.setPickUpDelay(32767);
                     sp.level().addFreshEntity(e);
                  }
               }
            );
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.getInventory().selected = 0;
         }

         for (int i = 0; i < NAMES.length; i++) {
            int at = 20 + i * 12;
            if (t == at) {
               mc.player.getInventory().selected = i;
               server(mc, sp -> sp.getInventory().selected = mc.player.getInventory().selected);
            }

            if (t == at + 10) {
               AutoTestClient.shot(mc, "weapons_fp_" + NAMES[i] + ".png");
            }
         }

         int base = 20 + NAMES.length * 12;
         if (t == base) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         for (int i = 0; i < NAMES.length; i++) {
            int atx = base + 5 + i * 12;
            if (t == atx) {
               mc.player.getInventory().selected = i;
               server(mc, sp -> sp.getInventory().selected = mc.player.getInventory().selected);
            }

            if (t == atx + 10) {
               AutoTestClient.shot(mc, "weapons_tp_" + NAMES[i] + ".png");
            }
         }

         base += 5 + NAMES.length * 12;
         if (t == base) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setXRot(40.0F);
            mc.player.getInventory().selected = 8;
         }

         if (t == base + 15) {
            AutoTestClient.shot(mc, "weapons_ground.png");
         }

         if (t == base + 16) {
            server(mc, sp -> {
               ItemStack[] it = hotbar();

               for (int ix = 0; ix < 7; ix++) {
                  ArmorStand stand = new ArmorStand(sp.level(), sp.getX() - 4.5 + (double)ix * 1.5, sp.getY(), sp.getZ() + 5.0);
                  stand.setShowArms(true);
                  stand.setYRot(135.0F);
                  stand.setYBodyRot(135.0F);
                  stand.setYHeadRot(135.0F);
                  stand.setItemInHand(InteractionHand.MAIN_HAND, it[new int[]{0, 1, 2, 4, 5, 6, 7}[ix]]);
                  sp.level().addFreshEntity(stand);
               }
            });
         }

         if (t == base + 17) {
            mc.player.setXRot(15.0F);
         }

         if (t == base + 19) {
            AutoTestClient.shot(mc, "weapons_side.png");
         }

         if (t == base + 20) {
            mc.player.setXRot(0.0F);
            mc.player.getInventory().selected = 0;
            server(mc, sp -> {
               sp.getInventory().selected = 0;
               sp.startUsingItem(InteractionHand.MAIN_HAND);
            });
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.keyUse.setDown(true);
         }

         if (t == base + 40) {
            AutoTestClient.shot(mc, "weapons_block_tp.png");
         }

         if (t == base + 41) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == base + 50) {
            AutoTestClient.shot(mc, "weapons_block_fp.png");
         }

         if (t == base + 51) {
            mc.options.keyUse.setDown(false);
            log("bloqueando: {}", mc.player.isBlocking());
         }

         if (t == base + 60) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, sp -> {
               ItemStack s = sp.getMainHandItem();
               ThrownShieldEntity e = new ThrownShieldEntity(sp.level(), sp, s.copy(), true);
               sp.level().addFreshEntity(e);
               sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
               log("escudo lanzado");
            });
         }

         if (t == base + 63) {
            AutoTestClient.shot(mc, "weapons_thrown.png");
         }

         if (t == base + 120) {
            server(mc, sp -> log("escudo de vuelta en la mano: {}", sp.getMainHandItem().getItem() == FiskContent.CAPTAIN_AMERICAS_SHIELD.get()));
            log("errores del int\u00e9rprete: {}", FiskVM.reported());
         }

         if (t == base + 125) {
            server(
               mc,
               sp -> {
                  for (Entity e : sp.level().getEntities(sp, sp.getBoundingBox().inflate(30.0), ex -> ex instanceof ArmorStand)) {
                     e.discard();
                  }

                  String[] suits = new String[]{
                     "fiskheroes:captain_america",
                     "fiskheroes:deadpool_xmen",
                     "fiskheroes:rupture",
                     "fiskheroes:black_canary",
                     "fiskheroes:deathstroke_dceu",
                     "fiskheroes:batman_dceu"
                  };

                  for (int ix = 0; ix < suits.length; ix++) {
                     for (int k = 0; k < 2; k++) {
                        ArmorStand stand = new ArmorStand(sp.level(), sp.getX() - 3.75 + (double)ix * 1.5, sp.getY(), sp.getZ() + 3.0 + (double)k * 2.5);
                        stand.setShowArms(true);
                        float yaw = k == 0 ? 0.0F : 180.0F;
                        stand.setYRot(yaw);
                        stand.setYBodyRot(yaw);
                        stand.setYHeadRot(yaw);
                        AutoTest.equip(stand, suits[ix]);
                        sp.level().addFreshEntity(stand);
                     }
                  }

                  sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
               }
            );
         }

         if (t == base + 128) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setXRot(20.0F);
            mc.player.setYRot(0.0F);
         }

         if (t == base + 135) {
            AutoTestClient.shot(mc, "weapons_suits.png");
         }

         if (t == base + 136) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         if (t == base + 145) {
            AutoTestClient.shot(mc, "weapons_back.png");
         }

         if (t == base + 150) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.setYRot(180.0F);
            mc.player.setXRot(0.0F);
            mc.player.getInventory().selected = 0;
            mc.player.getInventory().setItem(0, new ItemStack((ItemLike)FiskContent.CAPTAIN_AMERICAS_SHIELD.get()));
            server(mc, sp -> {
               sp.getInventory().selected = 0;
               sp.getInventory().setItem(0, new ItemStack((ItemLike)FiskContent.CAPTAIN_AMERICAS_SHIELD.get()));
            });
            ClientKeys.ABILITIES[0].setDown(true);
         }

         if (t == base + 160) {
            KeyMapping.click(mc.options.keyAttack.getKey());
         }

         if (t == base + 163) {
            AutoTestClient.shot(mc, "weapons_throw_key.png");
         }

         if (t == base + 165) {
            ClientKeys.ABILITIES[0].setDown(false);
            server(
               mc,
               sp -> log(
                     "escudos en el aire tras la tecla: {}, en la mano: {}",
                     sp.level().getEntities(sp, sp.getBoundingBox().inflate(60.0), e -> e instanceof ThrownShieldEntity).size(),
                     sp.getMainHandItem()
                  )
            );
         }

         if (t == base + 175) {
            mc.stop();
         }
      }
   }
}
