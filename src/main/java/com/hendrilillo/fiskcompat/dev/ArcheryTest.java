package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.archery.ArrowType;
import com.hendrilillo.fiskcompat.content.weapon.archery.QuiverItem;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowEntity;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowItem;
import com.hendrilillo.fiskcompat.data.DataStore;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

final class ArcheryTest {
   private ArcheryTest() {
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

   private static ItemStack arrow(ArrowType t, int n) {
      return TrickArrowItem.make((Item)FiskContent.TRICK_ARROW_ITEM.get(), t, n);
   }

   private static void give(ServerPlayer sp, Inventory inv) {
      inv.items.clear();
      inv.setItem(0, new ItemStack((ItemLike)FiskContent.COMPOUND_BOW.get()));
      ItemStack q = new ItemStack((ItemLike)FiskContent.QUIVER.get());
      NonNullList<ItemStack> list = NonNullList.withSize(5, ItemStack.EMPTY);
      list.set(0, arrow(ArrowType.EXPLOSIVE, 16));
      list.set(1, arrow(ArrowType.NORMAL, 32));
      list.set(2, arrow(ArrowType.GRAPPLE, 8));
      list.set(3, arrow(ArrowType.BOXING_GLOVE, 8));
      list.set(4, arrow(ArrowType.SMOKE_BOMB, 8));
      QuiverItem.setContents(q, list);
      inv.setItem(8, q);
      int slot = 1;

      for (ArrowType t : new ArrowType[]{ArrowType.TRIPLE, ArrowType.CACTUS, ArrowType.VIAL, ArrowType.TORCH, ArrowType.PUFFERFISH, ArrowType.ENDER_PEARL}) {
         inv.setItem(slot++, arrow(t, 4));
      }
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         if (t == 0) {
            give(null, mc.player.getInventory());
            server(
               mc,
               sp -> {
                  for (Entity e : sp.level()
                     .getEntities(
                        sp, sp.getBoundingBox().inflate(40.0), ex -> ex instanceof ItemEntity || ex instanceof TrickArrowEntity || ex instanceof ArmorStand
                     )) {
                     e.discard();
                  }

                  give(sp, sp.getInventory());
                  BlockPos base = sp.blockPosition();

                  for (int x = -6; x <= 6; x++) {
                     for (int y = 0; y <= 5; y++) {
                        sp.level().setBlockAndUpdate(base.offset(x, y, 9), Blocks.OAK_PLANKS.defaultBlockState());
                     }
                  }

                  sp.setYRot(0.0F);
                  sp.setXRot(0.0F);
                  DataStore.set(sp, "fiskheroes:selected_arrow", (byte)1);
               }
            );
            mc.player.setYRot(0.0F);
            mc.player.setXRot(0.0F);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.getInventory().selected = 0;
            mc.options.hideGui = false;
         }

         if (t == 15) {
            AutoTestClient.shot(mc, "archery_hotbar.png");
         }

         if (t == 20) {
            mc.options.keyUse.setDown(true);
         }

         if (t == 45) {
            AutoTestClient.shot(mc, "archery_draw_fp.png");
         }

         if (t == 46) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 52) {
            AutoTestClient.shot(mc, "archery_draw_tp.png");
         }

         if (t == 53) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == 55) {
            mc.options.keyUse.setDown(false);
         }

         if (t == 57) {
            server(mc, sp -> log("flechas tras disparar: {}", sp.level().getEntitiesOfClass(TrickArrowEntity.class, sp.getBoundingBox().inflate(40.0)).size()));
         }

         if (t == 70) {
            server(
               mc,
               sp -> {
                  ServerLevel level = sp.serverLevel();
                  ArrowType[] types = ArrowType.values();
                  int i = 0;

                  for (ArrowType ty : types) {
                     if (ty != ArrowType.EXPLOSIVE
                        && ty != ArrowType.TRIPLE_EXPLOSIVE
                        && ty != ArrowType.CACTUS
                        && ty != ArrowType.ENDER_PEARL
                        && ty != ArrowType.SMOKE_BOMB
                        && ty != ArrowType.FIREWORK
                        && ty != ArrowType.EXPL_PUFFERFISH
                        && !ty.isGrapple()) {
                        float yaw0 = sp.getYRot();
                        double ox = (double)(-5 + i % 11);
                        double oy = 0.8 + (double)(i / 11) * 1.2;
                        sp.teleportTo(sp.getX(), sp.getY(), sp.getZ());
                        TrickArrowEntity a = TrickArrowEntity.shoot(level, sp, new ItemStack((ItemLike)FiskContent.COMPOUND_BOW.get()), arrow(ty, 1), 0.5F);
                        if (a != null) {
                           a.setPos(sp.getX() + ox, sp.getY() + oy, sp.getZ() + 6.0);
                           a.setDeltaMovement(0.0, 0.0, 1.0);
                           a.setYRot(0.0F);
                           a.yRotO = 0.0F;
                           a.setXRot(0.0F);
                           a.xRotO = 0.0F;
                        }

                        sp.setYRot(yaw0);
                        i++;
                     }
                  }
               }
            );
         }

         if (t == 95) {
            mc.player.setXRot(10.0F);
            AutoTestClient.shot(mc, "archery_wall.png");
         }

         if (t == 100) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.getInventory().selected = 7;
            server(mc, sp -> sp.getInventory().selected = 7);
         }

         if (t == 110) {
            AutoTestClient.shot(mc, "archery_quiver_back.png");
         }

         if (t == 111) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 118) {
            AutoTestClient.shot(mc, "archery_quiver_front.png");
         }

         if (t == 120) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(
               mc,
               sp -> {
                  TrickArrowEntity a = TrickArrowEntity.shoot(
                     sp.serverLevel(), sp, new ItemStack((ItemLike)FiskContent.COMPOUND_BOW.get()), arrow(ArrowType.SMOKE_BOMB, 1), 1.0F
                  );
                  log("humo lanzado: {}", a != null);
               }
            );
         }

         if (t == 138) {
            AutoTestClient.shot(mc, "archery_smoke.png");
         }

         if (t == 140) {
            mc.player.getInventory().selected = 8;
            server(mc, sp -> sp.getInventory().selected = 8);
         }

         if (t == 142) {
            KeyMapping.click(mc.options.keyUse.getKey());
         }

         if (t == 149) {
            log("pantalla: {}", mc.screen == null ? null : mc.screen.getClass().getSimpleName());
            AutoTestClient.shot(mc, "archery_quiver_gui.png");
         }

         if (t == 150 && mc.screen != null) {
            mc.player.closeContainer();
         }

         if (t == 150) {
            server(
               mc,
               sp -> {
                  for (Entity e : sp.level()
                     .getEntities(sp, sp.getBoundingBox().inflate(40.0), ex -> ex instanceof TrickArrowEntity || ex instanceof ItemEntity)) {
                     e.discard();
                  }

                  sp.teleportTo(sp.getX(), sp.getY(), sp.getZ() - 3.0);
                  int i = 0;

                  for (ArrowType ty : ArrowType.values()) {
                     TrickArrowEntity a = TrickArrowEntity.shoot(
                        sp.serverLevel(), sp, new ItemStack((ItemLike)FiskContent.COMPOUND_BOW.get()), arrow(ty, 1), 0.01F
                     );
                     if (a != null) {
                        a.setNoGravity(true);
                        a.setDeltaMovement(0.0, 0.0, 0.0);
                        a.setPos(sp.getX() - 3.5 + (double)(i % 7) * 1.15, sp.getY() + 0.6 + (double)(i / 7) * 0.55, sp.getZ() + 3.5);
                        a.setYRot(90.0F);
                        a.yRotO = 90.0F;
                        a.setXRot(0.0F);
                        a.xRotO = 0.0F;
                        i++;
                     }
                  }
               }
            );
         }

         if (t == 151) {
            mc.player.setXRot(0.0F);
            mc.player.setYRot(0.0F);
            mc.options.hideGui = true;
         }

         if (t == 160) {
            AutoTestClient.shot(mc, "archery_types.png");
         }

         if (t == 165) {
            log("errores del int\u00e9rprete: {}", FiskVM.reported());
            mc.stop();
         }
      }
   }
}
