package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.entity.TentacleEntity;
import com.hendrilillo.fiskcompat.entity.WebRopeEntity;
import com.hendrilillo.fiskcompat.entity.WebShotEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import com.hendrilillo.fiskcompat.power.Tentacles;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class SpiderTest {
   static int baseY;

   private SpiderTest() {
   }

   static void buildArena(ServerLevel level, ServerPlayer player) {
      int y = level.getHeight(Types.MOTION_BLOCKING, 10, -10);
      baseY = y;
      player.teleportTo(0.5, (double)y, -4.5);

      for (int x = -6; x <= 6; x++) {
         for (int z = -10; z <= 42; z++) {
            for (int dy = 0; dy <= 60; dy++) {
               BlockPos p = new BlockPos(x, y + dy, z);
               if (!level.getBlockState(p).isAir()) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }

      for (Entity old : level.getEntities((Entity)null, player.getBoundingBox().inflate(64.0), e -> e instanceof Zombie || e instanceof ArmorStand)) {
         old.discard();
      }

      for (int x = -2; x <= 2; x++) {
         for (int z = -7; z <= -2; z++) {
            level.setBlockAndUpdate(new BlockPos(x, y + 3, z), Blocks.STONE.defaultBlockState());
         }
      }

      for (int z = -4; z <= 40; z++) {
         level.setBlockAndUpdate(new BlockPos(0, y + 30, z), Blocks.STONE.defaultBlockState());
      }

      for (int x = -4; x <= 4; x++) {
         for (int dyx = 0; dyx <= 10; dyx++) {
            level.setBlockAndUpdate(new BlockPos(x, y + dyx, 14), Blocks.STONE.defaultBlockState());
         }
      }
   }

   private static Object d(Minecraft mc, String var) {
      return DataStore.get(mc.player, var);
   }

   private static void log(Minecraft mc, String what) {
      LocalPlayer p = mc.player;
      WebRopeEntity r = WebSwinging.rope(p);
      FiskCompat.LOGGER
         .info(
            "[autotest] {} pos=({}, {}, {}) vel={} ground={} side={} swing={} swingT={} rappelT={} since={} glide={} glideT={} wingT={} belt={} rope={}",
            new Object[]{
               what,
               String.format("%.2f", p.getX()),
               String.format("%.2f", p.getY() - (double)baseY),
               String.format("%.2f", p.getZ()),
               p.getDeltaMovement(),
               p.onGround(),
               d(mc, "fiskcompat:crawl_side"),
               d(mc, "fiskheroes:web_swinging"),
               d(mc, "fiskheroes:web_swinging_timer"),
               d(mc, "fiskheroes:web_rappel_timer"),
               d(mc, "fiskheroes:ticks_since_swinging"),
               d(mc, "fiskheroes:gliding"),
               d(mc, "fiskheroes:gliding_timer"),
               d(mc, "fiskheroes:wing_animation_timer"),
               d(mc, "fiskheroes:utility_belt_type"),
               r == null ? "-" : "ground=" + r.inGround() + " len=" + r.getLength() + " tension=" + r.tension + " detached=" + r.isDetached()
            }
         );
      AnimState anims = AnimState.peek(p);
      if (anims != null) {
         FiskCompat.LOGGER.info("[autotest]   animaciones: {}", anims.entries().stream().map(e -> e.anim + "@" + e.timer).toList());
      }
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

   static void ironSpider(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         KeyMapping[] keys = ClientKeys.ABILITIES;
         Options o = mc.options;
         LocalPlayer p = mc.player;
         if (t == 5) {
            o.hideGui = false;
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            p.getInventory().selected = 8;
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)baseY, 13.2);
               sp.setDeltaMovement(Vec3.ZERO);
               sp.setGameMode(GameType.SURVIVAL);
               sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000, 10));
            });
         }

         if (t == 8) {
            p.setYRot(0.0F);
            p.setXRot(0.0F);
         }

         if (t == 9) {
            FiskCompat.LOGGER.info("[autotest] teclas5={} nanites={}", ActiveHero.of(p).keysInSlot(JSEntity.of(p), 5), d(mc, "sind:dyn/nanites"));
         }

         press(keys[4], t, 10, 2);
         if (t == 11) {
            FiskCompat.LOGGER.info("[autotest] pantalla={} abajo={} teclas={}", new Object[]{mc.screen, keys[4].isDown(), HeroTicker.localKeys.getAsInt()});
         }

         if (t == 14) {
            FiskCompat.LOGGER.info("[autotest] tras pulsar 5: nanites={}", d(mc, "sind:dyn/nanites"));
         }

         if (t == 30) {
            FiskCompat.LOGGER
               .info(
                  "[autotest] nanobots={} timer={} teclas4={}",
                  new Object[]{d(mc, "sind:dyn/nanites"), d(mc, "sind:dyn/nanite_timer"), ActiveHero.of(p).keysInSlot(JSEntity.of(p), 4)}
               );
         }

         press(keys[3], t, 32, 2);
         if (t >= 36 && t <= 60 && t % 4 == 0) {
            FiskCompat.LOGGER
               .info(
                  "[autotest] patas={} lift={} extend={} agarres={} vuela={} y={} vel={}",
                  new Object[]{
                     d(mc, "fiskheroes:tentacles"),
                     d(mc, "fiskheroes:tentacle_lift"),
                     d(mc, "fiskheroes:tentacle_extend_timer"),
                     d(mc, "fiskcompat:tentacles_anchored"),
                     d(mc, "fiskheroes:flying"),
                     String.format("%.2f", p.getY() - (double)baseY),
                     p.getDeltaMovement()
                  }
               );
         }

         if (t == 50) {
            o.keyJump.setDown(true);
         }

         if (t >= 64 && t <= 84 && t % 4 == 0) {
            FiskCompat.LOGGER
               .info(
                  "[autotest] trepando y={} patas={} agarres={} vel={} perfil={}",
                  new Object[]{
                     String.format("%.2f", p.getY() - (double)baseY),
                     d(mc, "fiskheroes:tentacles"),
                     d(mc, "fiskcompat:tentacles_anchored"),
                     p.getDeltaMovement(),
                     d(mc, "sind:dyn/wall_crawl_timer")
                  }
               );
         }

         if (t == 70) {
            AutoTestClient.shot(mc, "fiskcompat_ironspider_climb_back.png");
         }

         if (t == 71) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 76) {
            AutoTestClient.shot(mc, "fiskcompat_ironspider_climb_front.png");
         }

         if (t == 86) {
            o.keyJump.setDown(false);
         }

         if (t == 90) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            FiskCompat.LOGGER.info("[autotest] quieto en la pared y={} vel={}", String.format("%.2f", p.getY() - (double)baseY), p.getDeltaMovement());
         }

         if (t >= 88 && t <= 100) {
            FiskCompat.LOGGER
               .info(
                  "[autotest] sigue en la pared t={} y={} vel={} teclas={} saltar={} nograv={} flying={} lift={} agarres={}",
                  new Object[]{
                     t,
                     String.format("%.2f", p.getY() - (double)baseY),
                     p.getDeltaMovement(),
                     HeroTicker.localKeys.getAsInt(),
                     p.input.jumping,
                     p.isNoGravity(),
                     d(mc, "fiskheroes:flying"),
                     d(mc, "fiskheroes:tentacle_lift"),
                     d(mc, "fiskcompat:tentacles_anchored")
                  }
               );
         }

         if (t == 110) {
            o.keyShift.setDown(false);
            o.keyJump.setDown(false);
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)baseY, -4.5);
               sp.setDeltaMovement(Vec3.ZERO);
               Zombie z = (Zombie)EntityType.ZOMBIE.create(sp.serverLevel());
               z.moveTo(0.5, (double)baseY, -2.0, 180.0F, 0.0F);
               z.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4000, 10));
               z.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4000, 10));
               z.setPersistenceRequired();
               sp.serverLevel().addFreshEntity(z);
            });
         }

         if (t == 113) {
            p.setYRot(0.0F);
            p.setXRot(10.0F);
         }

         press(keys[4], t, 116, 2);
         if (t == 140) {
            FiskCompat.LOGGER
               .info(
                  "[autotest] pinzas={} timer={} perfil? teclas4={}",
                  new Object[]{d(mc, "sind:dyn/tentacles"), d(mc, "sind:dyn/tentacles_timer"), ActiveHero.of(p).keysInSlot(JSEntity.of(p), 4)}
               );
         }

         if (t == 141) {
            AutoTestClient.shot(mc, "fiskcompat_ironspider_pincers_back.png");
         }

         if (t == 142) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);
            p.setYRot(-90.0F);
            p.setYBodyRot(-90.0F);
         }

         if (t == 146) {
            AutoTestClient.shot(mc, "fiskcompat_ironspider_pincers_front.png");
         }

         if (t == 147) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            p.setYRot(0.0F);
         }

         press(o.keyAttack, t, 150, 2);
         if (t == 153) {
            AutoTestClient.shot(mc, "fiskcompat_ironspider_pincers_punch.png");
         }

         if (t == 160) {
            zombies(mc, "tras pinzas");
            FiskCompat.LOGGER.info("[autotest] golpe pinzas: fake_punch={} decider={}", d(mc, "sind:dyn/fake_punch_timer"), d(mc, "sind:dyn/punch_decider"));
         }

         if (t == 162) {
            server(mc, sp -> {
               for (Zombie z : sp.serverLevel().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(20.0))) {
                  z.teleportTo(0.5, (double)baseY, -2.5);
                  z.setHealth(20.0F);
               }
            });
         }

         press(keys[3], t, 165, 2);
         if (t == 175) {
            FiskCompat.LOGGER.info("[autotest] instant\u00e1nea: rep={} drop={}", d(mc, "sind:dyn/rep"), d(mc, "sind:dyn/drop_timer"));
         }

         if (t == 190) {
            zombies(mc, "tras modo instant\u00e1neo");
         }

         if (t == 195) {
            FiskCompat.LOGGER.info("[autotest] sin implementar: {}", Unimplemented.snapshot());
            mc.stop();
         }
      }
   }

   private static void logOck(Minecraft mc, String what) {
      LocalPlayer p = mc.player;
      List<TentacleEntity> ts = Tentacles.tentacles(p);
      FiskCompat.LOGGER
         .info(
            "[autotest] {} patas={} extend={} lift={} agarres={} grab={} dist={} y={} estados={}",
            new Object[]{
               what,
               d(mc, "fiskheroes:tentacles"),
               d(mc, "fiskheroes:tentacle_extend_timer"),
               d(mc, "fiskheroes:tentacle_lift"),
               d(mc, "fiskcompat:tentacles_anchored"),
               d(mc, "fiskheroes:grab_id"),
               d(mc, "fiskheroes:grab_distance"),
               String.format("%.2f", p.getY() - (double)baseY),
               ts.stream().map(x -> x.getJabbing() + "/" + (x.hooked() != null) + "/" + String.format("%.1f", x.distanceTo(p))).toList()
            }
         );
   }

   private static void zombies(Minecraft mc, String what) {
      server(
         mc,
         sp -> {
            for (Zombie z : sp.serverLevel().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(20.0))) {
               FiskCompat.LOGGER
                  .info(
                     "[autotest] {}: zombi vida={} pos=({}, {}, {})",
                     new Object[]{
                        what, z.getHealth(), String.format("%.1f", z.getX()), String.format("%.1f", z.getY() - (double)baseY), String.format("%.1f", z.getZ())
                     }
                  );
            }
         }
      );
   }

   static void octopus(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         KeyMapping[] keys = ClientKeys.ABILITIES;
         Options o = mc.options;
         LocalPlayer p = mc.player;
         if (t == 0) {
            o.hideGui = false;
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            p.getInventory().selected = 8;
            server(mc, sp -> {
               sp.serverLevel().setDayTime(6000L);
               sp.teleportTo(0.5, (double)baseY, -4.5);
               sp.setDeltaMovement(Vec3.ZERO);

               for (int ix = 0; ix < 2; ix++) {
                  Zombie z = (Zombie)EntityType.ZOMBIE.create(sp.serverLevel());
                  z.moveTo(0.5 + (double)(ix * 3), (double)baseY, 1.5, 180.0F, 0.0F);
                  z.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4000, 10));
                  z.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4000, 10));
                  z.setPersistenceRequired();
                  sp.serverLevel().addFreshEntity(z);
               }
            });
            p.setYRot(0.0F);
            p.setXRot(5.0F);
         }

         press(keys[4], t, 4, 2);
         if (t == 20) {
            logOck(mc, "brazos fuera");
         }

         if (t == 22) {
            AutoTestClient.shot(mc, "fiskcompat_ock_back.png");
         }

         if (t == 23) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 28) {
            AutoTestClient.shot(mc, "fiskcompat_ock_front.png");
         }

         if (t == 29) {
            o.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == 34) {
            AutoTestClient.shot(mc, "fiskcompat_ock_fp.png");
         }

         if (t == 35) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         press(keys[0], t, 40, 2);
         if (t == 44 || t == 48) {
            logOck(mc, "pinchazo");
         }

         if (t == 45) {
            AutoTestClient.shot(mc, "fiskcompat_ock_jab.png");
         }

         if (t == 60) {
            zombies(mc, "tras pinchazo");
         }

         press(keys[1], t, 62, 2);
         if (t == 66 || t == 72 || t == 80) {
            logOck(mc, "agarrando");
         }

         if (t == 80) {
            zombies(mc, "agarrado");
         }

         if (t == 81) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);

            for (int i = 0; i < 4; i++) {
               Tentacles.scroll(p, 1);
            }
         }

         if (t == 92) {
            AutoTestClient.shot(mc, "fiskcompat_ock_grab.png");
            zombies(mc, "alejado");
            logOck(mc, "alejado");
         }

         press(keys[1], t, 95, 2);
         if (t == 105) {
            logOck(mc, "soltado");
         }

         if (t == 108) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            p.setYRot(0.0F);
            p.setXRot(5.0F);
         }

         if (t == 110) {
            KeyMapping.click(keys[2].getKey());
            keys[2].setDown(true);
         }

         if (t == 125) {
            logOck(mc, "cargando");
         }

         if (t == 128) {
            AutoTestClient.shot(mc, "fiskcompat_ock_charge.png");
         }

         if (t == 135) {
            keys[2].setDown(false);
         }

         if (t == 138 || t == 142) {
            logOck(mc, "golpe");
         }

         if (t == 150) {
            zombies(mc, "tras golpe");
         }

         if (t == 155) {
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)baseY, 12.5);
               sp.setDeltaMovement(Vec3.ZERO);
            });
         }

         if (t == 158) {
            p.setYRot(0.0F);
            p.setXRot(-20.0F);
         }

         press(o.keyJump, t, 162, 2);
         press(o.keyJump, t, 166, 2);
         if (t == 175) {
            logOck(mc, "agarre a la pared");
         }

         if (t == 176) {
            o.keyJump.setDown(true);
         }

         if (t == 190 || t == 200) {
            logOck(mc, "trepando");
         }

         if (t == 195) {
            AutoTestClient.shot(mc, "fiskcompat_ock_climb.png");
         }

         if (t == 201) {
            o.keyJump.setDown(false);
         }

         if (t == 215) {
            logOck(mc, "colgado");
         }

         press(keys[4], t, 220, 2);
         if (t == 240) {
            logOck(mc, "recogidos");
         }

         if (t == 245) {
            FiskCompat.LOGGER.info("[autotest] sin implementar: {}", Unimplemented.snapshot());
            mc.stop();
         }
      }
   }

   static void tick(Minecraft mc, int t) {
      if (ActiveHero.of(mc.player) != null && ActiveHero.of(mc.player).suitId.startsWith("fiskheroes:doctor_octopus")) {
         octopus(mc, t);
      } else if (ActiveHero.of(mc.player) != null && ActiveHero.of(mc.player).suitId.startsWith("sind:ironspider")) {
         ironSpider(mc, t);
      } else {
         KeyMapping[] keys = ClientKeys.ABILITIES;
         Options o = mc.options;
         LocalPlayer p = mc.player;
         if (t == 5) {
            o.hideGui = false;
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            p.getInventory().selected = 8;
            p.setYRot(0.0F);
            p.setXRot(0.0F);
         }

         if (t == 10) {
            server(mc, sp -> sp.addEffect(new MobEffectInstance(MobEffects.POISON, 200)));
         }

         if (t == 13) {
            server(mc, sp -> FiskCompat.LOGGER.info("[autotest] veneno tras inmunidad: {}", sp.hasEffect(MobEffects.POISON)));
         }

         if (t == 15) {
            server(mc, sp -> {
               Arrow a = new Arrow(EntityType.ARROW, sp.level());
               Vec3 from = sp.getEyePosition().add(sp.getLookAngle().scale(5.0));
               a.setPos(from.x, from.y - 0.3, from.z);
               a.setDeltaMovement(sp.getEyePosition().subtract(from).normalize().scale(1.5));
               sp.level().addFreshEntity(a);
            });
         }

         if (t == 22) {
            server(mc, sp -> FiskCompat.LOGGER.info("[autotest] mano tras la flecha: {}", sp.getMainHandItem()));
         }

         if (t == 23) {
            server(mc, sp -> sp.getInventory().setItem(sp.getInventory().selected, ItemStack.EMPTY));
         }

         if (t == 25) {
            p.setXRot(-70.0F);
            o.keyShift.setDown(true);
         }

         press(o.keyJump, t, 26, 2);
         if (t == 32 || t == 36) {
            log(mc, "saltando al techo");
         }

         if (t == 45) {
            log(mc, "en el techo");
         }

         if (t == 46) {
            AutoTestClient.shot(mc, "fiskcompat_spider_ceiling_back.png");
         }

         if (t == 47) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 52) {
            AutoTestClient.shot(mc, "fiskcompat_spider_ceiling_front.png");
         }

         if (t == 53) {
            o.setCameraType(CameraType.FIRST_PERSON);
            o.keyShift.setDown(false);
            o.keyUp.setDown(true);
         }

         if (t == 60) {
            AutoTestClient.shot(mc, "fiskcompat_spider_ceiling_fp.png");
         }

         if (t >= 50 && t <= 66) {
            FiskCompat.LOGGER
               .info(
                  "[autotest] techo t={} y={} side={} pose={} ground={} bb={}",
                  new Object[]{t, p.getY() - (double)baseY, d(mc, "fiskcompat:crawl_side"), p.getPose(), p.onGround(), p.getBoundingBox().getYsize()}
               );
         }

         if (t == 66) {
            o.keyUp.setDown(false);
            log(mc, "andando por el techo");
         }

         press(o.keyJump, t, 70, 2);
         if (t == 80) {
            log(mc, "soltado del techo");
         }

         if (t == 85) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)(baseY + 18), -4.5);
               sp.setDeltaMovement(Vec3.ZERO);
            });
         }

         press(keys[2], t, 85, 2);
         if (t == 88) {
            p.setYRot(0.0F);
            p.setXRot(-45.0F);
            log(mc, "antes de disparar");
         }

         press(o.keyUse, t, 90, 1);
         if (t >= 92 && t <= 120 && t % 4 == 0) {
            log(mc, "columpio");
         }

         if (t == 104) {
            AutoTestClient.shot(mc, "fiskcompat_spider_swing_back.png");
         }

         if (t == 105) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 110) {
            AutoTestClient.shot(mc, "fiskcompat_spider_swing_front.png");
         }

         if (t == 111) {
            o.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == 116) {
            AutoTestClient.shot(mc, "fiskcompat_spider_swing_fp.png");
         }

         if (t == 118) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
         }

         press(o.keyAttack, t, 122, 2);
         if (t == 124 || t == 128) {
            log(mc, "soltando");
         }

         if (t == 127) {
            AutoTestClient.shot(mc, "fiskcompat_spider_release.png");
         }

         if (t == 132) {
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)(baseY + 25), -4.5);
               sp.setDeltaMovement(Vec3.ZERO);
            });
            p.setXRot(10.0F);
         }

         press(keys[4], t, 136, 2);
         if (t >= 140 && t <= 156 && t % 4 == 0) {
            log(mc, "planeando");
         }

         if (t == 150) {
            AutoTestClient.shot(mc, "fiskcompat_spider_glide_back.png");
         }

         if (t == 151) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 156) {
            AutoTestClient.shot(mc, "fiskcompat_spider_glide_front.png");
         }

         if (t == 157) {
            p.setYRot(p.getYRot() + 70.0F);
         }

         if (t == 159) {
            AutoTestClient.shot(mc, "fiskcompat_spider_glide_side.png");
         }

         if (t == 160) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)baseY, -4.5);
               sp.setDeltaMovement(Vec3.ZERO);
            });
            Sync.setLocal(p, "fiskheroes:gliding", false);
         }

         if (t == 166) {
            p.setYRot(0.0F);
            p.setXRot(-5.0F);
            log(mc, "antes del zip");
         }

         press(keys[1], t, 168, 2);
         if (t >= 170 && t <= 186 && t % 4 == 0) {
            log(mc, "zip");
         }

         if (t == 178) {
            AutoTestClient.shot(mc, "fiskcompat_spider_zip.png");
         }

         if (t == 190) {
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)baseY, -4.5);
               sp.setDeltaMovement(Vec3.ZERO);
               Zombie z = (Zombie)EntityType.ZOMBIE.create(sp.serverLevel());
               z.moveTo(0.5, (double)baseY, -0.5, 180.0F, 0.0F);
               z.setNoAi(true);
               z.setPersistenceRequired();
               sp.serverLevel().addFreshEntity(z);
            });
            p.setYRot(0.0F);
            p.setXRot(15.0F);
         }

         press(keys[0], t, 194, 3);
         if (t == 200) {
            log(mc, "cintur\u00f3n");
         }

         press(o.keyUse, t, 202, 1);
         if (t == 214) {
            server(
               mc,
               sp -> {
                  for (Zombie z : sp.serverLevel().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(10.0))) {
                     FiskCompat.LOGGER
                        .info(
                           "[autotest] zombi: vida={} velocidad={} telara\u00f1as={}",
                           new Object[]{
                              z.getHealth(),
                              z.getAttributeValue(Attributes.MOVEMENT_SPEED),
                              sp.serverLevel().getEntitiesOfClass(WebShotEntity.class, z.getBoundingBox().inflate(2.0)).size()
                           }
                        );
                  }
               }
            );
         }

         if (t == 215) {
            AutoTestClient.shot(mc, "fiskcompat_spider_sticky.png");
         }

         if (t == 216) {
            Sync.setLocal(p, "fiskheroes:utility_belt_type", (byte)1);
         }

         press(o.keyUse, t, 220, 1);
         if (t == 226) {
            server(mc, sp -> {
               for (Zombie z : sp.serverLevel().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(10.0))) {
                  FiskCompat.LOGGER.info("[autotest] zombi tras telara\u00f1a de impacto: vida={}", z.getHealth());
               }
            });
         }

         if (t == 227) {
            AutoTestClient.shot(mc, "fiskcompat_spider_impact.png");
         }

         if (t == 228) {
            Sync.setLocal(p, "fiskheroes:utility_belt_type", (byte)-1);
         }

         if (t == 232) {
            keys[3].setDown(true);
         }

         if (t == 240) {
            server(
               mc,
               sp -> FiskCompat.LOGGER
                     .info(
                        "[autotest] c\u00e1mara lenta: tickrate={} slow={}",
                        sp.server.tickRateManager().tickrate(),
                        DataStore.get(sp, "fiskheroes:slow_motion")
                     )
            );
         }

         if (t == 241) {
            keys[3].setDown(false);
         }

         if (t == 250) {
            server(mc, sp -> FiskCompat.LOGGER.info("[autotest] sin c\u00e1mara lenta: tickrate={}", sp.server.tickRateManager().tickrate()));
         }

         if (t == 255) {
            p.setYRot(180.0F);
            p.setXRot(0.0F);
            o.keySprint.setDown(true);
            o.keyUp.setDown(true);
         }

         if (t == 262) {
            press(o.keyJump, t, 262, 2);
         }

         if (t == 265 || t == 268) {
            log(mc, "salto");
         }

         if (t == 270) {
            o.keySprint.setDown(false);
            o.keyUp.setDown(false);
         }

         if (t == 285) {
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, sp -> {
               sp.teleportTo(0.5, (double)(baseY + 22), 10.5);
               sp.setDeltaMovement(Vec3.ZERO);
            });
            p.setYRot(0.0F);
            p.setXRot(-90.0F);
         }

         press(keys[2], t, 286, 2);
         press(o.keyUse, t, 290, 1);
         if (t == 310) {
            p.setXRot(0.0F);
            o.keyShift.setDown(true);
         }

         if (t == 320 || t == 330) {
            log(mc, "rappel");
         }

         if (t == 324) {
            AutoTestClient.shot(mc, "fiskcompat_spider_rappel_back.png");
         }

         if (t == 325) {
            o.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 329) {
            AutoTestClient.shot(mc, "fiskcompat_spider_rappel_front.png");
         }

         if (t == 331) {
            o.setCameraType(CameraType.FIRST_PERSON);

            for (int i = 0; i < 3; i++) {
               WebSwinging.scroll(p, -1);
            }
         }

         if (t == 340) {
            AutoTestClient.shot(mc, "fiskcompat_spider_rappel_fp.png");
         }

         if (t == 350) {
            log(mc, "rappel bajando");
         }

         if (t == 351) {
            o.keyShift.setDown(false);
         }

         if (t == 355) {
            FiskCompat.LOGGER.info("[autotest] sin implementar: {}", Unimplemented.snapshot());
            mc.stop();
         }
      }
   }
}
