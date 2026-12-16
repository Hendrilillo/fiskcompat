package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.content.AutoFiskItems;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class GalleryTest {
   private static List<String> list;
   private static final int STEP = 40;

   private GalleryTest() {
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         if (list == null) {
            String prefix = AutoTest.suits()[0].trim();
            list = HeroRegistry.all().stream().map(hx -> hx.id()).filter(idx -> idx.startsWith(prefix)).sorted().toList();
            FiskCompat.LOGGER.info("[autotest] galería: {} trajes", list.size());
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.player.setXRot(10.0F);
            IntegratedServer sv0 = mc.getSingleplayerServer();
            sv0.execute(() -> {
               ServerPlayer p = (ServerPlayer)sv0.getPlayerList().getPlayers().get(0);
               int slot = 0;

               for (String n : AutoFiskItems.CREATED.keySet()) {
                  if (slot >= 8) {
                     break;
                  }

                  Item it = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("fiskheroes", n));
                  p.getInventory().setItem(slot++, new ItemStack(it));
               }
            });
         }

         int i = t / 40;
         int k = t % 40;
         if (i >= list.size()) {
            if (k == 0) {
               for (String line : com.hendrilillo.fiskcompat.js.AutoFix.report()) {
                  FiskCompat.LOGGER.info("[autotest][informe] {}", line);
               }

               mc.stop();
            }
         } else {
            String id = list.get(i);
            KeyMapping[] keys = ClientKeys.ABILITIES;
            if (k == 0) {
               IntegratedServer sv = mc.getSingleplayerServer();
               sv.execute(() -> {
                  ServerPlayer p = (ServerPlayer)sv.getPlayerList().getPlayers().get(0);

                  for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                     p.setItemSlot(slot, ItemStack.EMPTY);
                  }

                  p.removeAllEffects();

                  for (Entity e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(48.0))) {
                     e.discard();
                  }
               });
            }

            if (k == 4) {
               FiskCompat.LOGGER.info("[autotest] ===== traje {}", id);
               IntegratedServer sv = mc.getSingleplayerServer();
               sv.execute(() -> {
                  ServerPlayer p = (ServerPlayer)sv.getPlayerList().getPlayers().get(0);
                  p.setDeltaMovement(Vec3.ZERO);
                  AutoTest.equip(p, id);
                  p.setHealth(p.getMaxHealth());
                  p.teleportTo(0.5, p.getY(), -4.5);
               });
            }

            for (int j = 0; j < Math.min(keys.length, 5); j++) {
               int at = 18 + j * 3;
               if (k == at) {
                  KeyMapping.click(keys[j].getKey());
                  keys[j].setDown(true);
               }

               if (k == at + 1) {
                  keys[j].setDown(false);
               }
            }

            if (k == 13) {
               LocalPlayer pl = mc.player;
               FiskCompat.LOGGER
                  .info(
                     "[autotest] {} foto: y={} alto={} invisible={} escala={} ceguera={} efectos={} cam={}",
                     new Object[]{
                        id,
                        String.format("%.2f", pl.getY()),
                        pl.getBbHeight(),
                        pl.isInvisible(),
                        DataStore.get(pl, "fiskheroes:scale"),
                        pl.hasEffect(MobEffects.BLINDNESS),
                        pl.getActiveEffects(),
                        mc.gameRenderer.getMainCamera().getPosition()
                     }
                  );
            }

            if (k == 14) {
               AutoTestClient.shot(mc, "gallery_" + id.replace(':', '_').replace('/', '_') + ".png");
            }

            if (k == 36) {
               ActiveHero h = ActiveHero.of(mc.player);
               FiskCompat.LOGGER.info("[autotest] {} activo={} renderer={}", new Object[]{id, h == null ? null : h.suitId, ClientHeroes.renderer(id) != null});
            }
         }
      }
   }
}
