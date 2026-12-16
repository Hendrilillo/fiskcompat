package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.weapon.gadget.BladeEntity;
import com.hendrilillo.fiskcompat.content.weapon.gadget.ThrownGadgetEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.power.Equipment;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Projectile;

final class BeltTest {
   private BeltTest() {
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

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         if (t == 0) {
            mc.player.getInventory().items.clear();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = false;
            mc.player.setYRot(16.0F);
            mc.player.setXRot(-5.0F);
         }

         int i = t / 70;
         int s = t % 70;
         if (i >= 5) {
            if (s == 0) {
               server(
                  mc,
                  sp -> {
                     for (Zombie e : sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0))) {
                        e.discard();
                     }

                     for (int k = 0; k < 5; k++) {
                        Projectile p = (Projectile)(k < 2
                           ? BladeEntity.shoot(sp, k == 1, null)
                           : ThrownGadgetEntity.shoot(sp, ThrownGadgetEntity.Kind.values()[k - 2], null));
                        p.setNoGravity(true);
                        p.setDeltaMovement(0.0, 0.0, 1.0E-4);
                        p.setPos(sp.getX() + 2.0 - (double)k, sp.getEyeY(), sp.getZ() + 2.5);
                        sp.level().addFreshEntity(p);
                     }
                  }
               );
            }

            if (s == 1) {
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.player.setYRot(0.0F);
               mc.player.setXRot(0.0F);
            }

            if (s == 10) {
               AutoTestClient.shot(mc, "belt_closeup.png");
            }

            if (s == 11) {
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }

            if (s == 16) {
               AutoTestClient.shot(mc, "belt_closeup_front.png");
            }

            if (s == 18) {
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               ClientKeys.ABILITIES[0].setDown(true);
            }

            if (s == 27) {
               AutoTestClient.shot(mc, "belt_wheel.png");
            }

            if (s == 28) {
               ClientKeys.ABILITIES[0].setDown(false);
            }

            if (s == 30) {
               log("errores del int\u00e9rprete: {}", FiskVM.reported());
               mc.stop();
            }
         } else {
            if (s == 0) {
               server(mc, sp -> {
                  sp.getInventory().items.clear();

                  for (Zombie e : sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0))) {
                     e.discard();
                  }

                  Zombie z = (Zombie)EntityType.ZOMBIE.create(sp.level());
                  if (z != null) {
                     z.moveTo(sp.getX() - 2.0, sp.getY(), sp.getZ() + 7.0, 180.0F, 0.0F);
                     z.setNoAi(true);
                     z.setPersistenceRequired();
                     sp.level().addFreshEntity(z);
                  }

                  sp.setYRot(16.0F);
                  sp.setXRot(-5.0F);
                  DataStore.set(sp, "fiskheroes:utility_belt_type", (byte)i);
               });
               Sync.setLocal(mc.player, "fiskheroes:utility_belt_type", (byte)i);
            }

            if (s == 5) {
               Equipment.HudInfo info = Equipment.hud(mc.player, 0.0F);
               log("aparato {}: {}", i, info);
               if (info == null) {
                  return;
               }

               server(mc, Equipment::use);
            }

            if (s == 6 || s == 7 || s == 9 || s == 15 || s == 30) {
               server(
                  mc,
                  sp -> log(
                        "t={} proyectiles: {}",
                        s,
                        sp.level()
                           .getEntities(sp, sp.getBoundingBox().inflate(40.0), e -> e instanceof Projectile)
                           .stream()
                           .map(e -> e.getType().toShortString() + "@" + e.position() + " v=" + e.getDeltaMovement())
                           .toList()
                     )
               );
            }

            if (s == 8 || s == 12) {
               AutoTestClient.shot(mc, "belt_" + i + "_fly" + s + ".png");
            }

            if (s == 45) {
               AutoTestClient.shot(mc, "belt_" + i + "_end.png");
            }

            if (s == 60) {
               server(
                  mc,
                  sp -> log(
                        "zombi tras aparato {}: {}",
                        i,
                        sp.level()
                           .getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(20.0))
                           .stream()
                           .map(z -> z.getHealth() + (z.isAlive() ? "" : " muerto") + " helado=" + z.getTicksFrozen())
                           .toList()
                     )
               );
            }
         }
      }
   }
}
