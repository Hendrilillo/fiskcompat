package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowEntity;
import com.hendrilillo.fiskcompat.content.weapon.gun.AmmoBagItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressBlock;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressMenu;
import com.hendrilillo.fiskcompat.content.weapon.gun.Bullets;
import com.hendrilillo.fiskcompat.content.weapon.gun.GunItem;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.SentryEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

final class GunsTest {
   private GunsTest() {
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

   private static void give(Inventory inv) {
      inv.items.clear();
      inv.setItem(0, new ItemStack((ItemLike)FiskContent.DESERT_EAGLE.get()));
      inv.setItem(1, new ItemStack((ItemLike)FiskContent.BERETTA_93R.get()));
      inv.setItem(2, Weapons.makeDual(new ItemStack((ItemLike)FiskContent.DESERT_EAGLE.get())));
      inv.setItem(3, Bullets.create(Bullets.hash(0, 0, 0), 64));
      inv.setItem(4, Bullets.create(Bullets.hash(2, 3, 3), 16));
      ItemStack bag = new ItemStack((ItemLike)FiskContent.AMMO_BAG.get());
      NonNullList<ItemStack> l = NonNullList.withSize(5, ItemStack.EMPTY);
      l.set(0, Bullets.create(Bullets.hash(1, 1, 1), 32));
      AmmoBagItem.setContents(bag, l);
      inv.setItem(5, bag);
      inv.setItem(6, new ItemStack((ItemLike)FiskContent.BULLET_PRESS.get()));
      inv.setItem(9, new ItemStack(Items.DIAMOND, 8));
      inv.setItem(10, new ItemStack((ItemLike)FiskContent.TITANIUM_INGOT.get(), 8));
      inv.setItem(11, new ItemStack(Items.BLAZE_POWDER, 8));
   }

   private static void select(Minecraft mc, int slot) {
      mc.player.getInventory().selected = slot;
      server(mc, sp -> sp.getInventory().selected = slot);
   }

   private static Object ammo(Minecraft mc) {
      ItemStack s = mc.player.getMainHandItem();
      return GunItem.ammo(s) + " tipo " + GunItem.ammoType(s);
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         KeyMapping[] keys = ClientKeys.ABILITIES;
         if (t == 0) {
            give(mc.player.getInventory());
            server(
               mc,
               sp -> {
                  for (Entity e : sp.level()
                     .getEntities(
                        sp,
                        sp.getBoundingBox().inflate(40.0),
                        ex -> ex instanceof ItemEntity
                              || ex instanceof Zombie
                              || ex instanceof SentryEntity
                              || ex instanceof TrickArrowEntity
                              || ex instanceof ArmorStand
                     )) {
                     e.discard();
                  }

                  give(sp.getInventory());
                  sp.setYRot(0.0F);
                  sp.setXRot(0.0F);
                  Zombie z = (Zombie)EntityType.ZOMBIE.create(sp.level());
                  if (z != null) {
                     z.moveTo(sp.getX(), sp.getY(), sp.getZ() + 7.0, 180.0F, 0.0F);
                     z.setNoAi(true);
                     z.setPersistenceRequired();
                     sp.level().addFreshEntity(z);
                  }

                  sp.level().setBlockAndUpdate(sp.blockPosition().offset(2, 0, 2), ((BulletPressBlock)FiskContent.BULLET_PRESS.get()).defaultBlockState());
               }
            );
            mc.player.setYRot(0.0F);
            mc.player.setXRot(0.0F);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            select(mc, 0);
         }

         if (t == 10) {
            AutoTestClient.shot(mc, "guns_hotbar.png");
            ActiveHero h = ActiveHero.of(mc.player);
            JSEntity js = JSEntity.of(mc.player);
            log(
               "h\u00e9roe={} teclas1={} teclas-1={} isGun={}",
               h == null ? null : h.suitId,
               h == null ? null : h.keysInSlot(js, 1),
               h == null ? null : h.keysInSlot(js, -1),
               js.getHeldItem().isGun()
            );
         }

         if (t == 12) {
            KeyMapping.click(keys[0].getKey());
            keys[0].setDown(true);
         }

         if (t == 14) {
            keys[0].setDown(false);
         }

         if (t == 20) {
            AutoTestClient.shot(mc, "guns_reloading.png");
         }

         if (t == 40) {
            log("tras recargar: {} recarga={}", ammo(mc), DataStore.get(mc.player, "fiskheroes:reload_timer"));
         }

         if (t == 42) {
            mc.options.keyAttack.setDown(true);
         }

         if (t == 50) {
            AutoTestClient.shot(mc, "guns_aim_fp.png");
            log("apuntando={} timer={}", DataStore.get(mc.player, "fiskheroes:aiming"), DataStore.get(mc.player, "fiskheroes:aiming_timer"));
            server(mc, sp -> log("servidor apuntando={} permiso={}", DataStore.get(sp, "fiskheroes:aiming"), ActiveHero.hasPermission(sp, "USE_GUN")));
         }

         for (int i = 0; i < 4; i++) {
            if (t == 52 + i * 10) {
               KeyMapping.click(mc.options.keyUse.getKey());
               log(
                  "antes de clic: blanco={} rompiendo={} usando={}",
                  mc.hitResult instanceof EntityHitResult eh ? eh.getEntity() : mc.hitResult,
                  mc.gameMode.isDestroying(),
                  mc.player.isUsingItem()
               );
            }
         }

         if (t == 54) {
            AutoTestClient.shot(mc, "guns_shot_fp.png");
         }

         if (t == 55) {
            AutoTestClient.shot(mc, "guns_shot_fp2.png");
         }

         if (t == 95) {
            server(
               mc,
               sp -> log(
                     "zombi tras 4 tiros: {}",
                     sp.level()
                        .getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(20.0))
                        .stream()
                        .map(z -> z.getHealth() + (z.isAlive() ? "" : " muerto"))
                        .toList()
                  )
            );
         }

         if (t == 96) {
            log("munici\u00f3n: {}", ammo(mc));
         }

         if (t == 97) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 104) {
            AutoTestClient.shot(mc, "guns_aim_tp.png");
         }

         if (t == 105) {
            KeyMapping.click(mc.options.keyUse.getKey());
         }

         if (t == 107) {
            AutoTestClient.shot(mc, "guns_shot_tp.png");
         }

         if (t == 110) {
            mc.options.keyAttack.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            select(mc, 1);
         }

         if (t == 115) {
            KeyMapping.click(keys[0].getKey());
            keys[0].setDown(true);
         }

         if (t == 117) {
            keys[0].setDown(false);
         }

         if (t == 140) {
            log("beretta recargada: {} bolsa={}", ammo(mc), ((ItemStack)AmmoBagItem.contents(mc.player.getInventory().getItem(5)).get(0)).getCount());
         }

         if (t == 142) {
            mc.options.keyAttack.setDown(true);
         }

         if (t == 150) {
            KeyMapping.click(mc.options.keyUse.getKey());
         }

         if (t == 152) {
            AutoTestClient.shot(mc, "guns_burst.png");
         }

         if (t == 165) {
            log("beretta tras r\u00e1faga: {}", ammo(mc));
         }

         if (t == 170) {
            mc.options.keyAttack.setDown(false);
            select(mc, 2);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 172) {
            KeyMapping.click(keys[0].getKey());
            keys[0].setDown(true);
         }

         if (t == 174) {
            keys[0].setDown(false);
         }

         if (t == 195) {
            mc.options.keyAttack.setDown(true);
         }

         if (t == 200) {
            KeyMapping.click(mc.options.keyUse.getKey());
         }

         if (t == 206) {
            KeyMapping.click(mc.options.keyUse.getKey());
         }

         if (t == 202) {
            AutoTestClient.shot(mc, "guns_dual_tp.png");
         }

         if (t == 210) {
            log("dobles: {}", ammo(mc));
            mc.options.keyAttack.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == 212) {
            mc.player.setYRot(-45.0F);
            mc.player.setXRot(40.0F);
            server(mc, sp -> {
               sp.setYRot(-45.0F);
               sp.setXRot(40.0F);
            });
         }

         if (t == 218) {
            AutoTestClient.shot(mc, "guns_press_world.png");
         }

         if (t == 220) {
            server(mc, sp -> {
               BlockPos p = sp.blockPosition().offset(2, 0, 2);
               BlockState st = sp.level().getBlockState(p);
               st.useWithoutItem(sp.level(), sp, new BlockHitResult(p.getCenter(), Direction.UP, p, false));
            });
         }

         if (t == 226 && mc.player.containerMenu instanceof BulletPressMenu m) {
            for (int ix = 4; ix < m.slots.size(); ix++) {
               ItemStack s = ((Slot)m.slots.get(ix)).getItem();
               if (s.is(Items.DIAMOND) || s.is((Item)FiskContent.TITANIUM_INGOT.get()) || s.is(Items.BLAZE_POWDER)) {
                  mc.gameMode.handleInventoryMouseClick(m.containerId, ix, 0, ClickType.QUICK_MOVE, mc.player);
               }
            }
         }

         if (t == 232) {
            log(
               "pantalla: {} resultado={}",
               mc.screen == null ? null : mc.screen.getClass().getSimpleName(),
               mc.player.containerMenu.slots.size() > 3 ? ((Slot)mc.player.containerMenu.slots.get(3)).getItem() : null
            );
            AutoTestClient.shot(mc, "guns_press_gui.png");
         }

         if (t == 234 && mc.player.containerMenu instanceof BulletPressMenu m) {
            mc.gameMode.handleInventoryMouseClick(m.containerId, 3, 0, ClickType.QUICK_MOVE, mc.player);
         }

         if (t == 236) {
            AutoTestClient.shot(mc, "guns_press_after.png");
         }

         if (t == 238) {
            mc.player.closeContainer();
         }

         if (t == 240) {
            mc.options.hideGui = true;
         }

         if (t == 241) {
            AutoTestClient.shot(mc, "guns_press_pressing.png");
         }

         if (t == 245) {
            mc.options.hideGui = false;
            mc.player.setXRot(0.0F);
            select(mc, 5);
         }

         if (t == 248) {
            KeyMapping.click(mc.options.keyUse.getKey());
         }

         if (t == 255) {
            AutoTestClient.shot(mc, "guns_bag_gui.png");
         }

         if (t == 256 && mc.screen != null) {
            mc.player.closeContainer();
         }

         if (t == 260) {
            int bullets = 0;

            for (ItemStack s : mc.player.getInventory().items) {
               if (Bullets.isBullet(s)) {
                  bullets += s.getCount();
               }
            }

            log("balas en el inventario: {}", bullets);
            log("errores del int\u00e9rprete: {}", FiskVM.reported());
            mc.stop();
         }
      }
   }
}
