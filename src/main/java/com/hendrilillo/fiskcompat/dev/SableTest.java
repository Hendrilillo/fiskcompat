package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.entity.TentacleEntity;
import com.hendrilillo.fiskcompat.entity.WebRopeEntity;
import com.hendrilillo.fiskcompat.entity.WebShotEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import com.hendrilillo.fiskcompat.power.Tentacles;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class SableTest {
   static int baseY;
   static volatile Vec3 topPlot;
   static TentacleEntity unused;

   private SableTest() {
   }

   static void build(ServerLevel level, ServerPlayer player) {
      int y = level.getHeight(Types.MOTION_BLOCKING, 0, 10);
      baseY = y;

      for (int x = -8; x <= 8; x++) {
         for (int z = -6; z <= 20; z++) {
            for (int dy = 0; dy <= 25; dy++) {
               BlockPos p = new BlockPos(x, y + dy, z);
               if (!level.getBlockState(p).isAir()) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }

      for (int x = -8; x <= 8; x++) {
         for (int z = -6; z <= 20; z++) {
            level.setBlockAndUpdate(new BlockPos(x, y - 1, z), Blocks.STONE.defaultBlockState());
         }
      }

      for (int x = -2; x <= 2; x++) {
         for (int z = 8; z <= 12; z++) {
            level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.OAK_PLANKS.defaultBlockState());
         }
      }

      for (int dyx = 1; dyx <= 10; dyx++) {
         level.setBlockAndUpdate(new BlockPos(0, y + dyx, 10), Blocks.OAK_LOG.defaultBlockState());
      }

      for (int x = -3; x <= 3; x++) {
         level.setBlockAndUpdate(new BlockPos(x, y + 11, 10), Blocks.OAK_PLANKS.defaultBlockState());
      }

      level.setBlockAndUpdate(new BlockPos(1, y + 2, 10), (BlockState)Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACING, Direction.EAST));
      boolean ok = Sable.assemble(level, new BlockPos(0, y, 10), new BlockPos(-3, y, 8), new BlockPos(3, y + 11, 12));
      FiskCompat.LOGGER.info("[autotest] sable cargado={} barco={}", Sable.loaded(), ok);
      player.teleportTo(0.5, (double)y, 2.5);
      player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4000, 10));
      player.setGameMode(GameType.SURVIVAL);
   }

   private static void server(Minecraft mc, Consumer<ServerPlayer> c) {
      IntegratedServer server = mc.getSingleplayerServer();
      if (server != null) {
         server.execute(() -> c.accept((ServerPlayer)server.getPlayerList().getPlayers().get(0)));
      }
   }

   private static void press(KeyMapping k, int t, int at, int len) {
      if (t == at) {
         KeyMapping.click(k.getKey());
         k.setDown(true);
      }

      if (t == at + len) {
         k.setDown(false);
      }
   }

   private static String v(Vec3 v) {
      return v == null ? "-" : String.format("(%.2f, %.2f, %.2f)", v.x, v.y - (double)baseY, v.z);
   }

   private static void ship(Minecraft mc, String what) {
      server(
         mc,
         sp -> {
            ServerLevel l = sp.serverLevel();
            if (topPlot == null) {
               List<Vec3> list = Sable.plotPointsNear(
                  l, new AABB(-4.0, (double)baseY, 7.0, 5.0, (double)(baseY + 13), 14.0), new Vec3(0.5, (double)baseY + 11.5, 10.5)
               );
               if (!list.isEmpty()) {
                  topPlot = list.get(0);
               }
            }

            Vec3 top = topPlot == null ? null : Sable.toWorld(l, topPlot);
            String ropes = l.getEntitiesOfClass(WebRopeEntity.class, sp.getBoundingBox().inflate(64.0))
               .stream()
               .map(
                  r -> "ground="
                        + r.inGround()
                        + " pos="
                        + v(r.position())
                        + " plot="
                        + (r.plotAnchor() != null)
                        + (r.plotAnchor() != null ? " mundo=" + v(Sable.toWorld(l, r.plotAnchor())) : "")
                        + " det="
                        + r.isDetached()
               )
               .toList()
               .toString();
            String shots = l.getEntitiesOfClass(WebShotEntity.class, sp.getBoundingBox().inflate(64.0))
               .stream()
               .map(r -> "ground=" + r.inGround() + " pos=" + v(r.position()) + " plot=" + (r.plotAnchor() != null))
               .toList()
               .toString();
            String tents = Tentacles.tentacles(sp).stream().map(t -> t.getJabbing() + "/" + v(t.anchorPoint())).toList().toString();
            FiskCompat.LOGGER
               .info(
                  "[autotest] {}: torre={} vel={} masa={} jugador={} vel={} cuerdas={} tiros={} tent\u00e1culos={}",
                  new Object[]{
                     what,
                     v(top),
                     topPlot == null ? "-" : Sable.velocity(l, topPlot),
                     topPlot == null ? 0.0 : Sable.mass(l, topPlot),
                     v(sp.position()),
                     sp.getDeltaMovement(),
                     ropes,
                     shots,
                     tents
                  }
               );
         }
      );
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         ActiveHero hero = ActiveHero.of(mc.player);
         if (hero != null && hero.suitId.startsWith("fiskheroes:doctor_octopus")) {
            octopus(mc, t);
         } else {
            KeyMapping[] keys = ClientKeys.ABILITIES;
            Options o = mc.options;
            LocalPlayer p = mc.player;
            if (t == 0) {
               o.hideGui = false;
               o.setCameraType(CameraType.THIRD_PERSON_BACK);
               p.getInventory().selected = 8;
               server(mc, sp -> sp.serverLevel().setDayTime(6000L));
            }

            if (t == 5) {
               ship(mc, "inicio");
            }

            if (t == 8) {
               AutoTestClient.shot(mc, "fiskcompat_sable_tower.png");
            }

            if (t == 10) {
               server(mc, sp -> {
                  sp.teleportTo(0.5, (double)(baseY + 7), 4.5);
                  sp.setDeltaMovement(Vec3.ZERO);
               });
            }

            press(keys[2], t, 10, 2);
            if (t == 12) {
               p.setYRot(0.0F);
               p.setXRot(-27.0F);
            }

            press(o.keyUse, t, 14, 1);
            if (t >= 16 && t <= 44 && t % 4 == 0) {
               ship(mc, "columpio");
            }

            if (t == 26) {
               AutoTestClient.shot(mc, "fiskcompat_sable_swing.png");
            }

            if (t == 27) {
               o.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }

            if (t == 32) {
               AutoTestClient.shot(mc, "fiskcompat_sable_swing_front.png");
            }

            if (t == 33) {
               o.setCameraType(CameraType.THIRD_PERSON_BACK);
            }

            if (t == 45) {
               p.setYRot(180.0F);
            }

            press(o.keyAttack, t, 46, 2);
            if (t == 56) {
               ship(mc, "soltado");
            }

            if (t == 60) {
               server(mc, sp -> {
                  sp.teleportTo(0.5, (double)baseY, 2.5);
                  sp.setDeltaMovement(Vec3.ZERO);
               });
               p.setYRot(0.0F);
               p.setXRot(-10.0F);
            }

            if (t == 64) {
               ship(mc, "antes del zip");
            }

            press(keys[1], t, 66, 2);
            if (t >= 68 && t <= 84 && t % 4 == 0) {
               ship(mc, "zip");
            }

            if (t == 74) {
               AutoTestClient.shot(mc, "fiskcompat_sable_zip.png");
            }

            if (t == 90) {
               server(mc, sp -> {
                  sp.teleportTo(0.5, (double)baseY, 1.5);
                  sp.setDeltaMovement(Vec3.ZERO);
               });
               p.setYRot(0.0F);
               p.setXRot(-8.0F);
            }

            press(keys[0], t, 92, 3);
            if (t == 96) {
               Sync.setLocal(p, "fiskheroes:utility_belt_type", (byte)1);
            }

            press(o.keyUse, t, 98, 1);
            press(o.keyUse, t, 102, 1);
            if (t == 108 || t == 120) {
               ship(mc, "telara\u00f1as");
            }

            if (t == 110) {
               AutoTestClient.shot(mc, "fiskcompat_sable_shots.png");
            }

            if (t == 112) {
               server(mc, sp -> {
                  if (topPlot != null) {
                     Sable.impulse(sp.serverLevel(), topPlot, new Vec3(-60.0, 0.0, 0.0));
                  }
               });
            }

            if (t == 124) {
               ship(mc, "tras empujar");
            }

            if (t == 126) {
               AutoTestClient.shot(mc, "fiskcompat_sable_shots_moved.png");
            }

            if (t == 135) {
               FiskCompat.LOGGER.info("[autotest] sin implementar: {}", Unimplemented.snapshot());
               mc.stop();
            }
         }
      }
   }

   static void octopus(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      Options o = mc.options;
      LocalPlayer p = mc.player;
      if (t == 0) {
         o.hideGui = false;
         o.setCameraType(CameraType.THIRD_PERSON_BACK);
         p.getInventory().selected = 8;
         server(mc, sp -> {
            sp.serverLevel().setDayTime(6000L);
            sp.teleportTo(0.5, (double)baseY, 7.0);
            sp.setDeltaMovement(Vec3.ZERO);
         });
         p.setYRot(0.0F);
         p.setXRot(-20.0F);
      }

      if (t == 2) {
         ship(mc, "inicio");
      }

      press(keys[4], t, 4, 2);
      press(o.keyJump, t, 20, 2);
      press(o.keyJump, t, 24, 2);
      if (t == 30) {
         o.keyJump.setDown(true);
      }

      if (t >= 32 && t <= 56 && t % 6 == 0) {
         ship(mc, "trepando");
      }

      if (t == 50) {
         AutoTestClient.shot(mc, "fiskcompat_sable_ock_climb.png");
      }

      if (t == 57) {
         o.keyJump.setDown(false);
      }

      if (t == 62) {
         ship(mc, "colgado");
      }

      press(keys[4], t, 66, 2);
      if (t == 80) {
         server(mc, sp -> {
            sp.teleportTo(0.5, (double)baseY, 4.5);
            sp.setDeltaMovement(Vec3.ZERO);
         });
         p.setYRot(0.0F);
         p.setXRot(-15.0F);
      }

      press(keys[4], t, 82, 2);
      if (t == 98) {
         ship(mc, "antes del pinchazo");
      }

      press(keys[0], t, 100, 2);
      if (t == 104) {
         AutoTestClient.shot(mc, "fiskcompat_sable_ock_jab.png");
      }

      if (t == 112) {
         ship(mc, "tras pinchazo");
      }

      press(keys[1], t, 116, 2);
      if (t == 128) {
         ship(mc, "tras agarrar");
      }

      if (t == 140) {
         FiskCompat.LOGGER.info("[autotest] sin implementar: {}", Unimplemented.snapshot());
         mc.stop();
      }
   }

   static Object d(Minecraft mc, String var) {
      return DataStore.get(mc.player, var);
   }
}
