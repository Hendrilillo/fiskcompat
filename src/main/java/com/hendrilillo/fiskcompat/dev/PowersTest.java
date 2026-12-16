package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.client.HeroOpacity;
import com.hendrilillo.fiskcompat.client.power.SpellClient;
import com.hendrilillo.fiskcompat.client.trail.TrailFx;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.CactusEntity;
import com.hendrilillo.fiskcompat.entity.GravityWaveEntity;
import com.hendrilillo.fiskcompat.entity.IllusionDroneEntity;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.entity.ShadowDomeEntity;
import com.hendrilillo.fiskcompat.entity.SpellDuplicateEntity;
import com.hendrilillo.fiskcompat.entity.SpellWhipEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.Attacks;
import com.hendrilillo.fiskcompat.power.Cosmic;
import com.hendrilillo.fiskcompat.power.ShapeShift;
import com.hendrilillo.fiskcompat.power.Size;
import com.hendrilillo.fiskcompat.power.Spells;
import com.hendrilillo.fiskcompat.power.SuperSpeed;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class PowersTest {
   private PowersTest() {
   }

   private static int y0() {
      return SpiderTest.baseY;
   }

   static void log(String fmt, Object... a) {
      FiskCompat.LOGGER.info("[autotest] " + fmt, a);
   }

   private static Object d(Minecraft mc, String v) {
      return DataStore.get(mc.player, v);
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

   private static String pos(Minecraft mc) {
      LocalPlayer p = mc.player;
      return String.format("(%.2f, %.2f, %.2f)", p.getX(), p.getY() - (double)y0(), p.getZ());
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         ActiveHero h = ActiveHero.of(mc.player);
         String suit = h == null ? "" : h.suitId;
         if (t == 0) {
            server(mc, sp -> {
               for (int x = -8; x <= 8; x++) {
                  for (int z = -12; z <= 44; z++) {
                     sp.level().setBlockAndUpdate(new BlockPos(x, y0() - 1, z), Blocks.STONE.defaultBlockState());
                     sp.level().setBlockAndUpdate(new BlockPos(x, y0() - 2, z), Blocks.STONE.defaultBlockState());
                  }
               }
            });
         }

         if (t == 1) {
            log("h\u00e9roe {} modificadores {}", suit, h == null ? null : h.modifiers.stream().map(m -> m.type).toList());
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = false;
            server(mc, sp -> {
               sp.setGameMode(GameType.SURVIVAL);
               sp.getInventory().items.replaceAll(i -> ItemStack.EMPTY);
               sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 10));
               sp.addEffect(new MobEffectInstance(MobEffects.SATURATION, 6000, 1));
            });
         }

         if (System.getProperty("fiskcompat.autotest.look") == null
            && !Set.of(
                  "fiskheroes:godspeed_comics",
                  "fiskheroes:the_tick",
                  "fiskheroes:reverse_flash",
                  "fiskheroes:colossus_xmen",
                  "fiskheroes:citizen_steel",
                  "fiskheroes:killer_frost_base",
                  "fiskheroes:batman_dceu",
                  "fiskheroes:shazam_dceu",
                  "fiskheroes:chronos",
                  "fiskheroes:rupture",
                  "fiskheroes:crossbones_look"
               )
               .contains(suit)) {
            if (suit.startsWith("fiskheroes:the_flash") || suit.equals("cwheropack:the_flash") || suit.equals("jmctheroes:flash")) {
               flash(mc, t);
            } else if (suit.startsWith("fiskheroes:ant_man")) {
               antMan(mc, t);
            } else if (suit.startsWith("fiskheroes:martian_manhunter_comics")) {
               shapeShift(mc, t);
            } else if (suit.startsWith("fiskheroes:martian_manhunter")) {
               martian(mc, t);
            } else if (suit.startsWith("fiskheroes:spectre")) {
               spectre(mc, t);
            } else if (suit.startsWith("fiskheroes:killer_frost")) {
               killerFrost(mc, t);
            } else if (suit.startsWith("fiskheroes:firestorm")) {
               firestorm(mc, t);
            } else if (suit.startsWith("fiskheroes:black_canary")) {
               canary(mc, t);
            } else if (suit.startsWith("fiskheroes:geomancer")) {
               geomancer(mc, t);
            } else if (suit.startsWith("fiskheroes:crossbones")) {
               crossbones(mc, t);
            } else if (suit.startsWith("fiskheroes:senor_cactus")) {
               cactus(mc, t);
            } else if (suit.startsWith("fiskheroes:iron_man_mk50")) {
               mk50(mc, t);
            } else if (suit.startsWith("fiskheroes:rupture")) {
               rupture(mc, t);
            } else if (suit.startsWith("fiskheroes:trajectory")) {
               trajectory(mc, t);
            } else if (suit.startsWith("fiskheroes:harbinger")) {
               harbinger(mc, t);
            } else if (suit.startsWith("fiskheroes:iron_man") || suit.startsWith("sind:")) {
               visuals(mc, t, suit);
            } else if (suit.startsWith("fiskheroes:doctor_strange")) {
               strange(mc, t);
            } else if (suit.startsWith("fiskheroes:mysterio")) {
               mysterio(mc, t);
            } else if (suit.startsWith("fiskheroes:the_monitor")) {
               monitor(mc, t);
            } else if (suit.startsWith("fiskheroes:obsidian")) {
               obsidian(mc, t);
            } else if (suit.startsWith("fiskheroes:anti_monitor")) {
               antiMonitor(mc, t);
            } else if (suit.startsWith("fiskheroes:vision")) {
               vision(mc, t);
            } else if (suit.startsWith("fiskheroes:falcon") || suit.startsWith("fiskheroes:captain_america_sam")) {
               visuals(mc, t, suit);
            }

            if (t == 400) {
               mc.stop();
            }
         } else {
            look(mc, t, suit);
         }
      }
   }

   private static void flash(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      Options o = mc.options;
      LocalPlayer p = mc.player;
      if (t == 5) {
         p.setYRot(180.0F);
         p.setXRot(0.0F);
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 12.5));
      }

      press(keys[0], t, 10, 2);
      if (t == 20) {
         log(
            "velocidad: speeding={} speed={} sprinting={} mov={}",
            d(mc, "fiskheroes:speeding"),
            d(mc, "fiskheroes:speed"),
            d(mc, "fiskheroes:speed_sprinting"),
            p.getAttributeValue(Attributes.MOVEMENT_SPEED)
         );
      }

      if (t == 22) {
         o.keyUp.setDown(true);
         o.keySprint.setDown(true);
      }

      Vec3[] start = new Vec3[1];
      if (t == 30) {
         PowersTest.PowerState.start = p.position();
      }

      if (t == 50) {
         double dist = p.position().distanceTo(PowersTest.PowerState.start);
         log(
            "corriendo 20 ticks: {} bloques ({} km/h aprox) pos={} esprinta={}",
            String.format("%.1f", dist),
            String.format("%.0f", dist / 20.0 * 20.0 * 3.6),
            pos(mc),
            p.isSprinting()
         );
      }

      if (t == 40) {
         AutoTestClient.shot(mc, "fiskcompat_flash_run.png");
         int[] c = TrailFx.debugCounts(p);
         log("estela: instantaneas={} chispas={}", c[0], c[1]);
      }

      if (t == 44) {
         o.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 47) {
         AutoTestClient.shot(mc, "fiskcompat_flash_trail_front.png");
      }

      if (t == 49) {
         o.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (t == 52) {
         o.keyUp.setDown(false);
         o.keySprint.setDown(false);
      }

      if (t == 60) {
         keys[0].setDown(true);
      }

      if (t == 63) {
         SuperSpeed.scroll(p, -1);
         SuperSpeed.scroll(p, -1);
      }

      if (t == 66) {
         keys[0].setDown(false);
      }

      if (t == 70) {
         log(
            "tras la rueda: speeding={} speed={} mov={}",
            d(mc, "fiskheroes:speeding"),
            d(mc, "fiskheroes:speed"),
            p.getAttributeValue(Attributes.MOVEMENT_SPEED)
         );
      }

      if (t == 75) {
         server(mc, sp -> {
            for (int x = -6; x <= 6; x++) {
               for (int z = -10; z <= 12; z++) {
                  sp.level().setBlockAndUpdate(new BlockPos(x, y0() - 1, z), Blocks.WATER.defaultBlockState());
                  sp.level().setBlockAndUpdate(new BlockPos(x, y0() - 2, z), Blocks.STONE.defaultBlockState());
               }
            }

            sp.teleportTo(0.5, (double)y0(), 13.0);
            sp.setDeltaMovement(Vec3.ZERO);
         });
      }

      if (t == 77) {
         keys[0].setDown(true);
      }

      if (t == 79) {
         SuperSpeed.scroll(p, 1);
         SuperSpeed.scroll(p, 1);
      }

      if (t == 81) {
         keys[0].setDown(false);
      }

      if (t == 84) {
         p.setYRot(180.0F);
         o.keyUp.setDown(true);
         o.keySprint.setDown(true);
      }

      if (t >= 86 && t <= 100 && t % 3 == 0) {
         log("sobre el agua: pos={} enAgua={} speed={} esprinta={}", pos(mc), p.isInWater(), d(mc, "fiskheroes:speed"), p.isSprinting());
      }

      if (t == 92) {
         AutoTestClient.shot(mc, "fiskcompat_flash_water.png");
      }

      if (t == 101) {
         o.keyUp.setDown(false);
         o.keySprint.setDown(false);
      }

      press(keys[0], t, 110, 2);
      if (t == 120) {
         log("desactivada: speeding={} mov={}", d(mc, "fiskheroes:speeding"), p.getAttributeValue(Attributes.MOVEMENT_SPEED));
      }

      if (t == 125) {
         mc.stop();
      }
   }

   private static void antMan(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      LocalPlayer p = mc.player;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 8.5));
      }

      if (t == 10) {
         keys[0].setDown(true);
      }

      if (t == 12) {
         log("encoger: rueda={}", Size.scroll(p, -1));
      }

      if (t == 14) {
         keys[0].setDown(false);
      }

      if (t >= 15 && t <= 30 && t % 3 == 0) {
         log(
            "encogiendo: escala={} estado={} caja={}x{} atributo={}",
            d(mc, "fiskheroes:scale"),
            d(mc, "fiskheroes:size_state"),
            p.getBbWidth(),
            p.getBbHeight(),
            p.getAttributeValue(Attributes.SCALE)
         );
      }

      if (t == 35) {
         AutoTestClient.shot(mc, "fiskcompat_antman_small.png");
      }

      if (t == 38) {
         server(mc, sp -> log("estado servidor={} cliente={}", DataStore.get(sp, "fiskheroes:size_state"), d(mc, "fiskheroes:size_state")));
      }

      if (t == 40) {
         keys[0].setDown(true);
      }

      if (t == 42) {
         log("crecer: rueda={}", Size.scroll(p, 1));
      }

      if (t == 44) {
         keys[0].setDown(false);
      }

      if (t == 60) {
         log("normal: escala={} caja={}x{}", d(mc, "fiskheroes:scale"), p.getBbWidth(), p.getBbHeight());
      }

      press(keys[1], t, 65, 2);
      if (t >= 70 && t <= 100 && t % 6 == 0) {
         log(
            "gigante: escala={} modo={} caja={}x{} vida={}/{}",
            d(mc, "fiskheroes:scale"),
            d(mc, "fiskheroes:dyn/giant_mode"),
            p.getBbWidth(),
            p.getBbHeight(),
            p.getHealth(),
            p.getMaxHealth()
         );
      }

      if (t == 100) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 110) {
         AutoTestClient.shot(mc, "fiskcompat_antman_giant.png");
      }

      press(keys[1], t, 115, 2);
      if (t == 140) {
         log("vuelta: escala={} modo={}", d(mc, "fiskheroes:scale"), d(mc, "fiskheroes:dyn/giant_mode"));
      }

      if (t == 145) {
         mc.stop();
      }
   }

   private static void martian(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      Options o = mc.options;
      LocalPlayer p = mc.player;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 9.5));
         p.setYRot(0.0F);
         p.setXRot(0.0F);
      }

      if (t == 10) {
         o.keyJump.setDown(true);
      }

      if (t == 30) {
         o.keyJump.setDown(false);
         log("volando: pos={} vel={}", pos(mc), p.getDeltaMovement());
      }

      if (t == 40) {
         log("cayendo despacio: pos={} vel={}", pos(mc), p.getDeltaMovement());
      }

      if (t == 42) {
         AutoTestClient.shot(mc, "fiskcompat_martian_flight.png");
      }

      if (t == 60) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 9.5));
      }

      press(keys[3], t, 62, 2);
      if (t == 75) {
         server(mc, sp -> log("invisible: var={} servidor={}", DataStore.get(sp, "fiskheroes:invisible"), sp.isInvisible()));
         o.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 80) {
         AutoTestClient.shot(mc, "fiskcompat_martian_invisible.png");
      }

      press(keys[3], t, 82, 2);
      if (t == 90) {
         o.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> log("visible otra vez: var={} servidor={}", DataStore.get(sp, "fiskheroes:invisible"), sp.isInvisible()));
      }

      press(keys[2], t, 95, 2);
      if (t == 100) {
         log("intangible: {}", d(mc, "fiskheroes:intangible"));
         o.keyUp.setDown(true);
      }

      if (t >= 102 && t <= 130 && t % 4 == 0) {
         log("atravesando: pos={} tierra={}", pos(mc), p.onGround());
      }

      if (t == 115) {
         AutoTestClient.shot(mc, "fiskcompat_martian_phase.png");
      }

      if (t == 131) {
         o.keyUp.setDown(false);
         server(
            mc,
            sp -> log(
                  "servidor: pos=({}, {}, {}) vida={}",
                  String.format("%.2f", sp.getX()),
                  String.format("%.2f", sp.getY() - (double)y0()),
                  String.format("%.2f", sp.getZ()),
                  sp.getHealth()
               )
         );
      }

      press(keys[2], t, 135, 2);
      if (t == 150) {
         log("s\u00f3lido otra vez: intangible={} pos={}", d(mc, "fiskheroes:intangible"), pos(mc));
      }

      if (t == 155) {
         mc.stop();
      }
   }

   private static void spectre(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      LocalPlayer p = mc.player;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), -4.5));
         p.setYRot(0.0F);
         p.setXRot(20.0F);
      }

      if (t == 10) {
         log("antes: pos={}", pos(mc));
      }

      press(keys[1], t, 12, 2);
      if (t == 12) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (t == 19) {
         AutoTestClient.shot(mc, "fiskcompat_spectre_teleport.png");
      }

      if (t == 17) {
         log("particulas={}", mc.particleEngine.countParticles());
      }

      if (t >= 14 && t <= 26 && t % 2 == 0) {
         log("teletransporte: pos={} retraso={} timer={}", pos(mc), d(mc, "fiskheroes:teleport_delay"), d(mc, "fiskheroes:teleport_timer"));
      }

      if (t == 30) {
         mc.stop();
      }
   }

   private static void target(Minecraft mc, double z) {
      server(mc, sp -> {
         sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0)).forEach(Entity::discard);
         sp.level().getEntitiesOfClass(CactusEntity.class, sp.getBoundingBox().inflate(60.0)).forEach(Entity::discard);
         Zombie zb = (Zombie)EntityType.ZOMBIE.create(sp.level());
         zb.moveTo(0.5, (double)y0(), z, 180.0F, 0.0F);
         zb.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6000, 255));
         zb.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 6000, 255));
         zb.setPersistenceRequired();
         sp.level().addFreshEntity(zb);
      });
   }

   private static void targetLog(Minecraft mc, String what) {
      server(
         mc,
         sp -> {
            List<Zombie> list = sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0));
            long proj = (long)sp.level().getEntitiesOfClass(PowerProjectile.class, sp.getBoundingBox().inflate(60.0)).size();
            log(
               "{}: zombi={} proyectiles={}",
               what,
               list.isEmpty()
                  ? "muerto"
                  : String.format(
                     "vida %.1f pos (%.2f, %.2f, %.2f)", list.get(0).getHealth(), list.get(0).getX(), list.get(0).getY() - (double)y0(), list.get(0).getZ()
                  ),
               proj
            );
         }
      );
   }

   private static void face(Minecraft mc, float pitch) {
      mc.player.setYRot(0.0F);
      mc.player.setXRot(pitch);
      mc.player.yRotO = 0.0F;
      mc.player.xRotO = pitch;
   }

   private static void rightClick(Minecraft mc) {
      KeyMapping.click(mc.options.keyUse.getKey());
   }

   private static void killerFrost(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 8.5);
      }

      if (t == 10) {
         keys[0].setDown(true);
      }

      if (t >= 12 && t <= 36 && t % 6 == 0) {
         log("cargando fr\u00edo: charging={} carga={}", d(mc, "fiskheroes:cryo_charging"), d(mc, "fiskheroes:cryo_charge"));
      }

      if (t == 36) {
         keys[0].setDown(false);
      }

      if (t == 40) {
         face(mc, 0.0F);
         log("quiere clic={} mano={} pantalla={}", Attacks.wantsRightClick(mc.player, false), mc.player.getMainHandItem(), mc.screen);
         rightClick(mc);
      }

      if (t == 42) {
         targetLog(mc, "car\u00e1mbanos disparados");
      }

      if (t == 43) {
         AutoTestClient.shot(mc, "fiskcompat_frost_icicles.png");
      }

      if (t == 50) {
         targetLog(mc, "tras los car\u00e1mbanos");
      }

      if (t == 51) {
         log("carga tras disparar={}", d(mc, "fiskheroes:cryo_charge"));
      }

      if (t == 60) {
         mc.stop();
      }
   }

   private static void firestorm(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 10.5);
      }

      if (t == 10) {
         rightClick(mc);
      }

      if (t == 12) {
         targetLog(mc, "bola de fuego");
      }

      if (t == 13) {
         AutoTestClient.shot(mc, "fiskcompat_firestorm_fireball.png");
      }

      if (t == 25) {
         targetLog(mc, "tras la bola");
      }

      if (t == 30) {
         target(mc, 6.5);
      }

      if (t == 35) {
         keys[0].setDown(true);
      }

      if (t == 45) {
         log("apuntando={} timer={}", d(mc, "fiskheroes:aiming"), d(mc, "fiskheroes:aiming_timer"));
      }

      if (t == 55) {
         AutoTestClient.shot(mc, "fiskcompat_firestorm_flames.png");
      }

      if (t == 60) {
         targetLog(mc, "tras la llamarada");
      }

      if (t == 61) {
         keys[0].setDown(false);
      }

      if (t == 70) {
         mc.stop();
      }
   }

   private static void canary(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 5.5);
      }

      if (t == 10) {
         keys[0].setDown(true);
      }

      if (t == 14) {
         log("grito: sonic_waves={}", d(mc, "fiskheroes:sonic_waves"));
      }

      if (t == 16) {
         targetLog(mc, "gritando");
      }

      if (t == 18) {
         AutoTestClient.shot(mc, "fiskcompat_canary_cry.png");
      }

      if (t == 30) {
         targetLog(mc, "tras el grito");
      }

      if (t == 31) {
         keys[0].setDown(false);
      }

      if (t == 36) {
         log("fin del grito: sonic_waves={}", d(mc, "fiskheroes:sonic_waves"));
      }
   }

   private static void geomancer(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 60.0F);
         target(mc, 3.0);
      }

      if (t == 10) {
         keys[1].setDown(true);
      }

      if (t == 12) {
         face(mc, 60.0F);
         log("golpe al suelo: mirando a {}", mc.hitResult == null ? null : mc.hitResult.getType());
         rightClick(mc);
      }

      if (t == 13) {
         keys[1].setDown(false);
      }

      if (t == 16) {
         AutoTestClient.shot(mc, "fiskcompat_geomancer_smash.png");
      }

      if (t == 20) {
         targetLog(mc, "tras el golpe al suelo");
      }

      if (t == 30) {
         target(mc, 6.5);
      }

      if (t == 34) {
         keys[0].setDown(true);
      }

      if (t == 36) {
         face(mc, 60.0F);
         rightClick(mc);
      }

      if (t == 37) {
         keys[0].setDown(false);
      }

      if (t == 60) {
         AutoTestClient.shot(mc, "fiskcompat_geomancer_quake.png");
      }

      if (t == 80) {
         targetLog(mc, "tras el terremoto");
      }

      if (t == 90) {
         mc.stop();
      }
   }

   private static void crossbones(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 2.0);
      }

      press(keys[0], t, 10, 2);
      if (t == 15) {
         log("modo pu\u00f1etazo={}", d(mc, "fiskheroes:punchmode"));
         mc.options.keyShift.setDown(true);
      }

      if (t >= 20 && t <= 60 && t % 10 == 0) {
         log("cargando: carga={} cargado={}", d(mc, "fiskheroes:punch_charge"), d(mc, "fiskheroes:punch_charged"));
      }

      if (t == 61) {
         mc.options.keyShift.setDown(false);
      }

      if (t == 65) {
         face(mc, 10.0F);
         KeyMapping.click(mc.options.keyAttack.getKey());
      }

      if (t == 70) {
         targetLog(mc, "tras el pu\u00f1etazo");
         log("cargado tras golpear={}", d(mc, "fiskheroes:punch_charged"));
      }

      if (t == 75) {
         mc.stop();
      }
   }

   private static void cactus(Minecraft mc, int t) {
      if (t >= 40) {
         cactusRecruit(mc, t);
      } else {
         if (t == 5) {
            server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
            face(mc, 0.0F);
            target(mc, 6.5);
         }

         if (t == 10) {
            rightClick(mc);
         }

         if (t == 12) {
            targetLog(mc, "pinchos");
         }

         if (t == 13) {
            AutoTestClient.shot(mc, "fiskcompat_cactus_spikes.png");
         }

         if (t == 25) {
            targetLog(mc, "tras los pinchos");
         }

         if (t == 30) {
            server(
               mc,
               sp -> {
                  List<Zombie> list = sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0));
                  if (!list.isEmpty()) {
                     sp.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                     sp.setInvulnerable(false);
                     float before = list.get(0).getHealth();
                     boolean ok = sp.hurt(sp.damageSources().mobAttack((LivingEntity)list.get(0)), 4.0F);
                     log(
                        "espinas: zombi {} -> {} (golpe={} dificultad={} invul={})",
                        before,
                        list.get(0).getHealth(),
                        ok,
                        sp.level().getDifficulty(),
                        sp.invulnerableTime
                     );
                  }
               }
            );
         }
      }
   }

   private static void cactusRecruit(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 40) {
         server(mc, sp -> {
            sp.setInvulnerable(true);
            sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0)).forEach(Entity::discard);
            sp.level().setBlockAndUpdate(new BlockPos(0, y0() - 1, 5), Blocks.SAND.defaultBlockState());

            for (int i = 0; i < 3; i++) {
               sp.level().setBlockAndUpdate(new BlockPos(0, y0() + i, 5), Blocks.CACTUS.defaultBlockState());
            }

            sp.teleportTo(0.5, (double)y0(), 0.5);
         });
      }

      if (t == 44) {
         face(mc, 10.0F);
      }

      if (t == 45) {
         keys[0].setDown(true);
      }

      if (t == 52) {
         face(mc, 10.0F);
         log("apuntando={} mirando={}", d(mc, "fiskheroes:aiming"), mc.hitResult == null ? null : mc.hitResult.getType());
         rightClick(mc);
      }

      if (t == 54) {
         keys[0].setDown(false);
      }

      if (t == 58) {
         server(
            mc,
            sp -> {
               List<CactusEntity> list = sp.level().getEntitiesOfClass(CactusEntity.class, sp.getBoundingBox().inflate(20.0));
               log(
                  "cactus reclutados: {} tama\u00f1o={} bloque={}",
                  list.size(),
                  list.isEmpty() ? 0 : list.get(0).cactusSize(),
                  sp.level().getBlockState(new BlockPos(0, y0(), 5)).getBlock()
               );
               Zombie z = (Zombie)EntityType.ZOMBIE.create(sp.level());
               z.moveTo(0.5, (double)y0(), 12.5, 0.0F, 0.0F);
               sp.level().addFreshEntity(z);
            }
         );
      }

      if (t == 62) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 70) {
         AutoTestClient.shot(mc, "fiskcompat_cactus_recruit.png");
      }

      if (t == 140) {
         server(mc, sp -> {
            List<Zombie> z = sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0));
            List<CactusEntity> c = sp.level().getEntitiesOfClass(CactusEntity.class, sp.getBoundingBox().inflate(40.0));
            log("pelea: zombi={} cactus={}", z.isEmpty() ? "muerto" : z.get(0).getHealth(), c.isEmpty() ? "-" : c.get(0).position());
         });
      }

      if (t == 145) {
         mc.stop();
      }
   }

   private static void shapeShift(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      press(keys[0], t, 10, 2);
      if (t == 14) {
         log("pantalla de disfraz: {}", mc.screen == null ? null : mc.screen.getClass().getSimpleName());
         if (mc.screen != null) {
            mc.setScreen(null);
         }

         ShapeShift.startDisguise(mc.player, "Notch");
      }

      if (t == 30) {
         log("cambiando: timer={} disfraz={} escala={}", d(mc, "fiskheroes:shape_shift_timer"), d(mc, "fiskheroes:disguise"), d(mc, "fiskheroes:scale"));
      }

      if (t == 70) {
         server(mc, sp -> log("servidor: disfraz={} timer={}", DataStore.get(sp, "fiskheroes:disguise"), DataStore.get(sp, "fiskheroes:shape_shift_timer")));
         log("cliente: disfraz={} escala={} piel={}", d(mc, "fiskheroes:disguise"), d(mc, "fiskheroes:scale"), mc.player.getSkin().texture());
      }

      if (t == 72) {
         AutoTestClient.shot(mc, "fiskcompat_martian_disguise.png");
      }

      press(keys[1], t, 80, 2);
      if (t == 140) {
         log("vuelta: disfraz={} piel={}", d(mc, "fiskheroes:disguise"), mc.player.getSkin().texture());
      }

      if (t == 142) {
         AutoTestClient.shot(mc, "fiskcompat_martian_normal.png");
      }

      if (t == 145) {
         mc.stop();
      }
   }

   private static void mk50(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 9.5);
      }

      press(keys[4], t, 8, 2);
      if (t == 60) {
         keys[0].setDown(true);
      }

      if (t == 80) {
         log("apuntando={} aimed_timer={}", d(mc, "fiskheroes:aiming"), d(mc, "fiskheroes:aimed_timer"));
         face(mc, 0.0F);
         rightClick(mc);
      }

      if (t == 82) {
         AutoTestClient.shot(mc, "fiskcompat_mk50_bolt.png");
      }

      if (t == 95) {
         targetLog(mc, "tras el rayo de energ\u00eda");
      }

      if (t == 96) {
         keys[0].setDown(false);
      }

      if (t == 100) {
         mc.stop();
      }
   }

   private static void rupture(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 8.5);
      }

      if (t == 10) {
         keys[0].setDown(true);
      }

      if (t == 30) {
         log("cargando energ\u00eda: charging={} carga={}", d(mc, "fiskheroes:energy_charging"), d(mc, "fiskheroes:energy_charge"));
      }

      if (t == 31) {
         keys[0].setDown(false);
      }

      if (t == 34) {
         face(mc, 0.0F);
         rightClick(mc);
      }

      if (t == 35) {
         AutoTestClient.shot(mc, "fiskcompat_rupture_discharge.png");
      }

      if (t == 40) {
         targetLog(mc, "tras la descarga");
         log("carga tras descargar={}", d(mc, "fiskheroes:energy_charge"));
      }

      if (t == 45) {
         mc.stop();
      }
   }

   private static void trajectory(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      Options o = mc.options;
      if (t == 5) {
         server(mc, sp -> {
            for (int x = -2; x <= 2; x++) {
               for (int z = 60; z <= 400; z++) {
                  sp.level().setBlockAndUpdate(new BlockPos(x, y0() - 1, z), Blocks.STONE.defaultBlockState());

                  for (int y = 0; y <= 3; y++) {
                     sp.level().setBlockAndUpdate(new BlockPos(x, y0() + y, z), Blocks.AIR.defaultBlockState());
                  }
               }
            }

            sp.teleportTo(0.5, (double)y0(), 61.5);
            sp.setInvulnerable(false);
            sp.removeEffect(MobEffects.DAMAGE_RESISTANCE);
         });
         face(mc, 0.0F);
      }

      press(keys[0], t, 10, 2);
      if (t == 16) {
         keys[0].setDown(true);
      }

      if (t == 19) {
         for (int i = 0; i < 4; i++) {
            SuperSpeed.scroll(mc.player, 1);
         }
      }

      if (t == 22) {
         keys[0].setDown(false);
      }

      if (t == 25) {
         log("velocidad={} nivel={} vida={}", d(mc, "fiskheroes:speeding"), d(mc, "fiskheroes:speed"), mc.player.getHealth());
         o.keyUp.setDown(true);
         o.keySprint.setDown(true);
      }

      if (t > 16 && t % 10 == 0) {
         server(mc, sp -> log("corriendo: vida={} z={}", sp.getHealth(), String.format("%.1f", sp.getZ())));
      }

      if (t == 101) {
         o.keyUp.setDown(false);
         o.keySprint.setDown(false);
      }

      if (t == 105) {
         mc.stop();
      }
   }

   private static void zombieLog(Minecraft mc, String what) {
      server(
         mc,
         sp -> {
            List<Zombie> list = sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0));
            if (list.isEmpty()) {
               log("{}: sin zombi", what);
            } else {
               Zombie z = list.get(0);
               log(
                  "{}: zombi pos ({}, {}, {}) vel={} gravedad={} vida={}",
                  what,
                  String.format("%.2f", z.getX()),
                  String.format("%.2f", z.getY() - (double)y0()),
                  String.format("%.2f", z.getZ()),
                  z.getDeltaMovement(),
                  z.getAttributeValue(Attributes.GRAVITY),
                  z.getHealth()
               );
            }
         }
      );
   }

   private static void harbinger(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 35.0F);
         target(mc, 4.5);
      }

      if (t == 10) {
         keys[1].setDown(true);
      }

      if (t == 13) {
         for (int i = 0; i < 3; i++) {
            log("rueda gravedad: {}", Cosmic.scrollGravity(mc.player, -1));
         }
      }

      if (t == 16) {
         log("gravedad: manip={} cantidad={}", d(mc, "fiskheroes:gravity_manip"), d(mc, "fiskheroes:gravity_amount"));
      }

      if (t == 19) {
         server(mc, sp -> log("servidor: ondas={}", sp.level().getEntitiesOfClass(GravityWaveEntity.class, sp.getBoundingBox().inflate(40.0)).size()));
      }

      if (t == 19) {
         log("cliente: ondas={}", mc.level.getEntitiesOfClass(GravityWaveEntity.class, mc.player.getBoundingBox().inflate(40.0)).size());
      }

      if (t == 20) {
         AutoTestClient.shot(mc, "fiskcompat_harbinger_wave.png");
      }

      if (t == 25 || t == 40) {
         zombieLog(mc, "gravedad baja");
      }

      if (t == 41) {
         keys[1].setDown(false);
      }

      if (t == 80) {
         zombieLog(mc, "gravedad normal otra vez");
      }

      if (t == 85) {
         mc.stop();
      }
   }

   private static void monitor(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 15.0F);
         target(mc, 5.5);
      }

      if (t == 10) {
         keys[1].setDown(true);
      }

      if (t == 14) {
         log("telequinesis={} agarrado={}", d(mc, "fiskheroes:telekinesis"), d(mc, "fiskheroes:grab_id"));
      }

      if (t == 15) {
         face(mc, -30.0F);
      }

      if (t == 30) {
         zombieLog(mc, "levantado");
         AutoTestClient.shot(mc, "fiskcompat_monitor_telekinesis.png");
      }

      if (t == 32) {
         log("rueda: {}", Cosmic.scrollTelekinesis(mc.player, 3));
      }

      if (t == 45) {
         zombieLog(mc, "m\u00e1s lejos");
      }

      if (t == 46) {
         keys[1].setDown(false);
      }

      if (t == 50) {
         log("soltado: agarrado={}", d(mc, "fiskheroes:grab_id"));
      }

      if (t == 55) {
         mc.stop();
      }
   }

   private static void obsidian(Minecraft mc, int t) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 2.5);
      }

      press(keys[0], t, 10, 2);
      if (t == 20) {
         server(mc, sp -> log("forma de sombra: var={} invisible={}", DataStore.get(sp, "fiskheroes:shadowform"), sp.isInvisible()));
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 24) {
         AutoTestClient.shot(mc, "fiskcompat_obsidian_shadowform.png");
      }

      if (t == 26) {
         server(mc, sp -> {
            sp.setInvulnerable(false);
            sp.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            List<Zombie> z = sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0));
            boolean hit = !z.isEmpty() && sp.hurt(sp.damageSources().mobAttack((LivingEntity)z.get(0)), 4.0F);
            log("golpe de zombi en forma de sombra: da\u00f1o={} vida={}", hit, sp.getHealth());
         });
      }

      press(keys[0], t, 30, 2);
      if (t == 36) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> log("sin forma de sombra: var={} invisible={}", DataStore.get(sp, "fiskheroes:shadowform"), sp.isInvisible()));
      }

      if (t == 40) {
         keys[2].setDown(true);
      }

      if (t == 60) {
         log("cargando c\u00fapula: lightsout={} timer={}", d(mc, "fiskheroes:lightsout"), d(mc, "fiskheroes:lightsout_timer"));
      }

      if (t == 90) {
         keys[2].setDown(false);
      }

      if (t == 92) {
         server(
            mc,
            sp -> log(
                  "c\u00fapula: id={} entidades={}",
                  DataStore.get(sp, "fiskheroes:lightsout_id"),
                  sp.level().getEntitiesOfClass(ShadowDomeEntity.class, sp.getBoundingBox().inflate(40.0)).size()
               )
         );
      }

      if (t == 140) {
         AutoTestClient.shot(mc, "fiskcompat_obsidian_dome_inside.png");
      }

      if (t == 142) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 40.5));
      }

      if (t == 150) {
         face(mc, 0.0F);
         mc.player.setYRot(180.0F);
      }

      if (t == 160) {
         AutoTestClient.shot(mc, "fiskcompat_obsidian_dome_outside.png");
      }

      if (t == 165) {
         mc.stop();
      }
   }

   private static void antiMonitor(Minecraft mc, int t) {
      Options o = mc.options;
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 10.0F);
         o.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 10) {
         ClientKeys.ABILITIES[3].setDown(true);
      }

      if (t == 25) {
         log("bloqueando: timer={}", d(mc, "fiskheroes:shield_blocking_timer"));
      }

      if (t == 27) {
         AutoTestClient.shot(mc, "fiskcompat_anti_monitor_forcefield.png");
      }

      if (t == 30) {
         ClientKeys.ABILITIES[3].setDown(false);
         server(mc, sp -> DataStore.set(sp, "fiskheroes:shadowform", true));
      }

      if (t == 45) {
         log("sombra: timer={} opacidad={}", d(mc, "fiskheroes:shadowform_timer"), HeroOpacity.min(mc.player));
         AutoTestClient.shot(mc, "fiskcompat_anti_monitor_shadow.png");
      }

      if (t == 48) {
         server(mc, sp -> DataStore.set(sp, "fiskheroes:shadowform", false));
      }

      if (t == 50) {
         server(mc, sp -> DataStore.set(sp, "fiskheroes:size_state", (byte)1));
      }

      if (t == 62) {
         int[] c = TrailFx.debugCounts(mc.player);
         log("tama\u00f1o={} chispas={}", d(mc, "fiskheroes:size_state"), c[1]);
         AutoTestClient.shot(mc, "fiskcompat_anti_monitor_flicker.png");
      }

      if (t == 66) {
         mc.stop();
      }
   }

   private static void vision(Minecraft mc, int t) {
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 10.0F);
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 12) {
         AutoTestClient.shot(mc, "fiskcompat_vision_solid.png");
      }

      if (t == 14) {
         server(mc, sp -> DataStore.set(sp, "fiskheroes:intangible", true));
      }

      if (t == 30) {
         log("intangible: timer={} opacidad={}", d(mc, "fiskheroes:intangibility_timer"), HeroOpacity.min(mc.player));
         AutoTestClient.shot(mc, "fiskcompat_vision_intangible.png");
      }

      if (t == 34) {
         mc.stop();
      }
   }

   private static void spell(Minecraft mc, int t, int at, int keySlot, int index) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      Class<SpellClient> sc = SpellClient.class;
      if (t == at) {
         SpellClient.testKeepOpen(true);
         KeyMapping.click(keys[keySlot].getKey());
      }

      if (t == at + 2) {
         log("men\u00fa: {}", mc.screen == null ? null : mc.screen.getClass().getSimpleName());
         log("elegido {}: {}", index, SpellClient.testChoose(index));
      }

      if (t > at + 2 && t <= at + 14) {
         List<Spells.Spell> list = Spells.spells(mc.player);
         String seq = list.get(index).sequence();
         int k = t - at - 3;
         if (k < seq.length()) {
            SpellClient.testPress(seq.charAt(k));
         }

         if (k == 1) {
            log("fracci\u00f3n={}", d(mc, "fiskheroes:spell_fraction"));
         }
      }
   }

   private static void strange(Minecraft mc, int t) {
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 7.5);
      }

      spell(mc, t, 10, 1, 0);
      if (t == 29) {
         face(mc, 30.0F);
         List<SpellWhipEntity> ws = mc.level.getEntitiesOfClass(SpellWhipEntity.class, mc.player.getBoundingBox().inflate(30.0));
         log("cliente: l\u00e1tigos={} enganchado={} caster={}", ws.size(), ws.isEmpty() ? null : ws.get(0).hooked(), ws.isEmpty() ? null : ws.get(0).caster());
      }

      if (t == 30) {
         AutoTestClient.shot(mc, "fiskcompat_strange_whip.png");
         server(mc, sp -> log("l\u00e1tigos={}", sp.level().getEntitiesOfClass(SpellWhipEntity.class, sp.getBoundingBox().inflate(30.0)).size()));
         zombieLog(mc, "l\u00e1tigo");
      }

      if (t == 34) {
         KeyMapping.click(mc.options.keyAttack.getKey());
      }

      if (t == 45) {
         zombieLog(mc, "tir\u00f3n del l\u00e1tigo");
      }

      if (t == 50) {
         target(mc, 5.5);
      }

      spell(mc, t, 52, 1, 1);
      if (t == 62) {
         AutoTestClient.shot(mc, "fiskcompat_strange_atmospheric.png");
      }

      if (t == 70) {
         zombieLog(mc, "atmosf\u00e9rico");
      }

      if (t == 75) {
         target(mc, 8.5);
      }

      if (t == 77) {
         face(mc, 15.0F);
      }

      spell(mc, t, 78, 1, 2);
      if (t == 105) {
         AutoTestClient.shot(mc, "fiskcompat_strange_earth.png");
      }

      if (t == 106) {
         zombieLog(mc, "levantado por el tragatierra");
      }

      if (t == 150) {
         zombieLog(mc, "tras el tragatierra");
      }

      if (t == 152) {
         target(mc, 6.5);
         face(mc, 5.0F);
      }

      spell(mc, t, 156, 1, 3);
      if (t == 180) {
         server(mc, sp -> log("duplicados={}", sp.level().getEntitiesOfClass(SpellDuplicateEntity.class, sp.getBoundingBox().inflate(30.0)).size()));
         face(mc, 30.0F);
      }

      if (t == 195) {
         AutoTestClient.shot(mc, "fiskcompat_strange_duplicates.png");
      }

      if (t == 196) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         face(mc, 0.0F);
      }

      press(ClientKeys.ABILITIES[0], t, 197, 2);
      if (t == 212) {
         AutoTestClient.shot(mc, "fiskcompat_strange_mandala.png");
      }

      if (t == 215) {
         mc.stop();
      }
   }

   private static void mysterio(Minecraft mc, int t) {
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
         target(mc, 7.5);
      }

      spell(mc, t, 10, 2, 0);
      if (t == 30) {
         server(mc, sp -> log("drones={}", sp.level().getEntitiesOfClass(IllusionDroneEntity.class, sp.getBoundingBox().inflate(30.0)).size()));
      }

      if (t == 50) {
         AutoTestClient.shot(mc, "fiskcompat_mysterio_drones.png");
      }

      if (t == 90) {
         zombieLog(mc, "disparado por los drones");
      }

      if (t == 92) {
         server(mc, sp -> sp.level().getEntitiesOfClass(IllusionDroneEntity.class, sp.getBoundingBox().inflate(40.0)).forEach(Entity::discard));
         target(mc, 7.5);
         face(mc, 5.0F);
      }

      spell(mc, t, 95, 2, 2);
      if (t == 115) {
         server(mc, sp -> {
            List<Zombie> z = sp.level().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(40.0));
            log("ceguera: {}", z.isEmpty() ? "sin zombi" : z.get(0).hasEffect(MobEffects.BLINDNESS));
         });
      }

      if (t == 120) {
         mc.stop();
      }
   }

   private static void visuals(Minecraft mc, int t, String suit) {
      Options o = mc.options;
      String name = suit.replace(':', '_');
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 0.0F);
      }

      press(o.keyJump, t, 10, 2);
      if (t == 15) {
         o.keyJump.setDown(true);
      }

      if (t == 30) {
         o.keyJump.setDown(false);
      }

      if (t == 32) {
         log("volando={} booster={}", d(mc, "fiskheroes:flying"), d(mc, "fiskheroes:dyn/booster_timer"));
      }

      if (t == 34) {
         o.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 40) {
         AutoTestClient.shot(mc, "fiskcompat_fx_" + name + "_fly.png");
      }

      if (t == 42) {
         o.setCameraType(CameraType.THIRD_PERSON_BACK);
         o.keyUp.setDown(true);
         o.keySprint.setDown(true);
      }

      if (t == 55) {
         AutoTestClient.shot(mc, "fiskcompat_fx_" + name + "_boost.png");
      }

      if (t == 56) {
         o.keyUp.setDown(false);
         o.keySprint.setDown(false);
      }

      if (t == 58) {
         server(mc, sp -> {
            DataStore.set(sp, "fiskheroes:flying", false);
            sp.teleportTo(0.5, (double)y0(), 0.5);
         });
      }

      if (t == 60) {
         o.setCameraType(CameraType.THIRD_PERSON_BACK);
         face(mc, 20.0F);
      }

      if (t == 75) {
         AutoTestClient.shot(mc, "fiskcompat_fx_" + name + "_back.png");
      }

      if (t == 76) {
         o.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 85) {
         AutoTestClient.shot(mc, "fiskcompat_fx_" + name + "_front.png");
      }

      if (t == 90) {
         mc.stop();
      }
   }

   private static void look(Minecraft mc, int t, String suit) {
      String name = suit.replace(':', '_');
      if (t == 5) {
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), 0.5));
         face(mc, 15.0F);
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (t == 15) {
         AutoTestClient.shot(mc, "fiskcompat_look_" + name + "_front.png");
      }

      if (t == 17) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> sp.teleportTo(0.5, (double)y0(), -8.5));
      }

      if (t == 25) {
         AutoTestClient.shot(mc, "fiskcompat_look_" + name + "_back.png");
      }

      if (t == 27) {
         mc.options.keyUp.setDown(true);
         mc.options.keySprint.setDown(true);
      }

      if (t == 40) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         AutoTestClient.shot(mc, "fiskcompat_look_" + name + "_run.png");
      }

      if (t == 42) {
         mc.options.keyUp.setDown(false);
         mc.options.keySprint.setDown(false);
      }

      if (t == 45) {
         mc.stop();
      }
   }

   static final class PowerState {
      static Vec3 start = Vec3.ZERO;

      PowerState() {
      }
   }
}
