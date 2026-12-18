package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.client.particle.ParticleEmitters;
import com.hendrilillo.fiskcompat.client.sound.SoundEventDef;
import com.hendrilillo.fiskcompat.client.sound.SoundPacks;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.entity.SentryEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.item.ModParticles;
import com.hendrilillo.fiskcompat.power.modifier.SentryMode;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class AutoTestClient {
   private static int ticks;

   private AutoTestClient() {
   }

   @SubscribeEvent
   public static void tick(Post event) {
      if (AutoTest.ENABLED) {
         Minecraft mc = Minecraft.getInstance();
         // Aviso de "ajustes experimentales" (mods que añaden dimensiones): aceptarlo sin copia
         if (mc.screen != null && mc.player == null) {
            for (var w : mc.screen.children()) {
               if (w instanceof net.minecraft.client.gui.components.Button b
                  && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                  && tc.getKey().equals("selectWorld.backupJoinSkipButton")) {
                  b.onPress();
                  break;
               }
            }
         }

         if (mc.player != null && mc.level != null) {
            ticks++;
            if (AutoTest.MODE.equals("fp")) {
               firstPersonTest(mc);
            } else if (AutoTest.MODE.equals("attacks")) {
               attacks(mc);
            } else if (AutoTest.MODE.equals("summon7")) {
               KeyMapping[] keys = ClientKeys.ABILITIES;
               if (ticks == 5) {
                  mc.options.hideGui = true;
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               }

               if (ticks == 40) {
                  KeyMapping.click(keys[0].getKey());
                  keys[0].setDown(true);
               }

               if (ticks == 43) {
                  keys[0].setDown(false);
               }

               if (ticks > 40 && ticks <= 100 && ticks % 3 == 0) {
                  FiskCompat.LOGGER.info("[autotest] t={} summon7_timer={}", ticks, DataStore.get(mc.player, "sind:dyn/summon7_timer"));
                  shot(mc, "summon7_" + ticks + ".png");
               }

               if (ticks == 105) {
                  mc.stop();
               }
            } else if (AutoTest.MODE.equals("boost")) {
               boost(mc);
            } else if (AutoTest.MODE.equals("flamer")) {
               KeyMapping[] keysx = ClientKeys.ABILITIES;
               if (ticks == 5) {
                  mc.options.hideGui = false;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  mc.player.setXRot(0.0F);
                  mc.player.getInventory().items.clear();
                  IntegratedServer sv = mc.getSingleplayerServer();
                  sv.execute(() -> ((ServerPlayer)sv.getPlayerList().getPlayers().get(0)).getInventory().items.clear());
               }

               if (ticks == 60) {
                  KeyMapping.click(keysx[0].getKey());
                  keysx[0].setDown(true);
               }

               if (ticks == 89) {
                  FiskCompat.LOGGER
                     .info(
                        "[autotest] teclas={} aiming={} t={}",
                        new Object[]{
                           Arrays.stream(keysx).map(k -> k.getName()).toList(),
                           DataStore.get(mc.player, "fiskheroes:aiming"),
                           DataStore.get(mc.player, "fiskheroes:aiming_timer")
                        }
                     );
               }

               if (ticks == 90) {
                  shot(mc, "flamer_fp.png");
               }

               if (ticks == 91) {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               }

               if (ticks == 100) {
                  shot(mc, "flamer_back.png");
               }

               if (ticks == 101) {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                  mc.player.setYRot(mc.player.getYRot() + 90.0F);
               }

               if (ticks == 110) {
                  shot(mc, "flamer_side.png");
               }

               if (ticks == 115) {
                  keysx[0].setDown(false);
                  mc.stop();
               }
            } else if (AutoTest.MODE.equals("nanobeam")) {
               nanoBeam(mc);
            } else if (AutoTest.MODE.equals("ispider")) {
               ironSpider(mc);
            } else if (AutoTest.MODE.equals("sentry2")) {
               sentryReload(mc);
            } else if (AutoTest.MODE.equals("sentry")) {
               sentry(mc);
            } else if (AutoTest.MODE.equals("hud")) {
               hud(mc);
            } else if (AutoTest.MODE.equals("fparm")) {
               FpArmTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("gallery")) {
               GalleryTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("sable")) {
               SableTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("spider")) {
               SpiderTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("powers")) {
               PowersTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("flameball")) {
               if (ticks == 5) {
                  mc.options.hideGui = true;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  mc.player.setXRot(0.0F);
               }

               if (ticks >= 40 && ticks < 60) {
                  Vec3 look = mc.player.getLookAngle();
                  Vec3 p = mc.player.getEyePosition().add(look.scale(2.5));

                  for (int i = 0; i < 6; i++) {
                     mc.level
                        .addParticle(
                           (ParticleOptions)ModParticles.FLAME_BALL.get(), p.x - 0.6 + Math.random() * 0.2, p.y + Math.random() * 0.2, p.z, 0.0, -0.05, 0.0
                        );
                     mc.level.addParticle(ParticleTypes.FLAME, p.x + 0.6 + Math.random() * 0.2, p.y + Math.random() * 0.2, p.z, 0.0, -0.02, 0.0);
                  }
               }

               if (ticks == 55) {
                  shot(mc, "flameball.png");
               }

               if (ticks == 60) {
                  mc.stop();
               }
            } else if (AutoTest.MODE.equals("issue")) {
               IssueTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("look")) {
               LookTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("dual")) {
               DualTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("belt")) {
               BeltTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("guns2")) {
               GunsTest2.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("guns")) {
               GunsTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("archery")) {
               ArcheryTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("weapons")) {
               WeaponsTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("fab")) {
               FabTest.tick(mc, ticks);
            } else if (AutoTest.MODE.equals("loadall")) {
               if (ticks == 5) {
                  int ok = 0;
                  int bad = 0;
                  Map<String, Integer> byPack = new TreeMap<>();

                  for (HeroDefinition h : HeroRegistry.all()) {
                     String id = h.id();
                     HeroRendererScript r = ClientHeroes.renderer(id);
                     if (r != null) {
                        ok++;
                     } else {
                        bad++;
                        byPack.merge(id.substring(0, id.indexOf(58)), 1, Integer::sum);
                     }
                  }

                  FiskCompat.LOGGER.info("[autotest] renderers: {} bien, {} mal {}", new Object[]{ok, bad, byPack});
                  FiskCompat.LOGGER.info("[autotest] heroes con error: {}", HeroRegistry.errors().size());

                  for (String line : com.hendrilillo.fiskcompat.js.AutoFix.report()) {
                     FiskCompat.LOGGER.info("[autotest][informe] {}", line);
                  }
               }

               if (ticks == 8) {
                  mc.stop();
               }
            } else if (AutoTest.MODE.equals("nano")) {
               nano(mc);
            } else {
               if (ticks == 5) {
                  mc.options.hideGui = true;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
               }

               if (ticks == 110) {
                  mc.options.fov().set(30);
               }

               if (ticks == 115) {
                  shot(mc, "fiskcompat_zoom.png");
               }

               if (ticks == 118) {
                  mc.options.fov().set(70);
               }

               if (ticks == 120) {
                  shot(mc, "fiskcompat_stands.png");
               }

               if (ticks == 125) {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               }

               if (ticks == 160) {
                  shot(mc, "fiskcompat_player_front.png");
               }

               if (ticks == 165) {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               }

               if (ticks == 200) {
                  shot(mc, "fiskcompat_player_back.png");
               }

               if (ticks == 205) {
                  mc.options.hideGui = false;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  mc.player.getInventory().selected = 0;
                  mc.player.getInventory().setItem(0, mc.player.getItemBySlot(EquipmentSlot.HEAD).copy());
                  mc.player.getInventory().setItem(1, mc.player.getItemBySlot(EquipmentSlot.CHEST).copy());
                  mc.player.getInventory().setItem(2, mc.player.getItemBySlot(EquipmentSlot.LEGS).copy());
                  mc.player.getInventory().setItem(3, mc.player.getItemBySlot(EquipmentSlot.FEET).copy());
               }

               if (ticks == 240) {
                  shot(mc, "fiskcompat_hotbar.png");
               }

               if (ticks == 245) {
                  mc.player.getInventory().selected = 6;
               }

               if (ticks == 270) {
                  shot(mc, "fiskcompat_arm.png");
               }

               if (ticks == 275) {
                  mc.options.hideGui = false;
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                  Sync.setLocal(mc.player, "fiskcompat:dummy", 0);
                  Sync.setLocal(mc.player, "fiskheroes:mask_open", true);
                  Sync.setLocal(mc.player, "fiskheroes:flying", true);
                  mc.player.setPos(mc.player.getX(), mc.player.getY() + 6.0, mc.player.getZ());
               }

               if (ticks == 300) {
                  shot(mc, "fiskcompat_flying_mask.png");
               }

               if (ticks == 301) {
                  mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                  mc.options.keyUp.setDown(true);
                  mc.options.keySprint.setDown(true);
               }

               if (ticks == 322) {
                  shot(mc, "fiskcompat_flying_boost.png");
               }

               if (ticks == 323) {
                  mc.player.setYRot(mc.player.getYRot() + 90.0F);
                  mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               }

               if (ticks == 330) {
                  shot(mc, "fiskcompat_flying_side.png");
               }

               if (ticks == 331) {
                  mc.options.keyUp.setDown(false);
                  mc.options.keySprint.setDown(false);
               }

               if (ticks == 345) {
                  Sync.setLocal(mc.player, "fiskheroes:flying", false);
               }

               if (ticks == 346) {
                  Sync.setLocal(mc.player, "fiskheroes:mask_open", false);
               }

               if (ticks == 370) {
                  boolean var10000;
                  label285: {
                     mc.options.hideGui = true;
                     mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                     mc.options.fov().set(30);
                     if (DataStore.get(mc.player, "sind:dyn/nanites") instanceof Boolean b && b) {
                        var10000 = true;
                        break label285;
                     }

                     var10000 = false;
                  }

                  boolean n = var10000;
                  Sync.setLocal(mc.player, "sind:dyn/nanites", !n);
               }

               if (ticks == 374) {
                  shot(mc, "fiskcompat_nano_mid.png");
               }

               if (ticks == 395) {
                  shot(mc, "fiskcompat_nano_end.png");
               }

               if (ticks == 396) {
                  Sync.setLocal(mc.player, "fiskheroes:mask_open", true);
               }

               if (ticks == 425) {
                  shot(mc, "fiskcompat_mask_zoom.png");
               }

               if (ticks == 426) {
                  mc.player.setYRot(mc.player.getYRot() + 60.0F);
               }

               if (ticks == 428) {
                  mc.player.setYBodyRot(mc.player.getYRot());
               }

               if (ticks == 429) {
                  shot(mc, "fiskcompat_mask_side.png");
               }

               if (ticks == 432) {
                  FiskCompat.LOGGER
                     .info(
                        "[autotest] flying={} y={} timer={}",
                        new Object[]{DataStore.get(mc.player, "fiskheroes:flying"), mc.player.getY(), DataStore.get(mc.player, "fiskheroes:flight_timer")}
                     );
                  mc.stop();
               }
            }
         }
      }
   }

   private static void logNano(Minecraft mc, String what) {
      LocalPlayer p = mc.player;
      Function<String, Object> d = v -> DataStore.get(p, v);
      FiskCompat.LOGGER
         .info(
            "[autotest] {} nanites2={} charging={} charge={} shooting={} shoot_t={} shield={} shield_t={} slot={} swapper={} keys2={} keys3={} keys4={}",
            new Object[]{
               what,
               d.apply("sind:dyn/nanites2"),
               d.apply("fiskheroes:beam_charging"),
               d.apply("fiskheroes:beam_charge"),
               d.apply("fiskheroes:beam_shooting"),
               d.apply("fiskheroes:beam_shooting_timer"),
               d.apply("fiskheroes:shield"),
               d.apply("fiskheroes:shield_timer"),
               d.apply("sind:dyn/slot"),
               JSEntity.of(p).getWornChestplate().nbt(),
               hero(mc).keysInSlot(JSEntity.of(p), 2),
               hero(mc).keysInSlot(JSEntity.of(p), 3),
               hero(mc).keysInSlot(JSEntity.of(p), 4)
            }
         );
   }

   private static ActiveHero hero(Minecraft mc) {
      return ActiveHero.of(mc.player);
   }

   private static void smashTest(Minecraft mc, KeyMapping[] keys, int t) {
      if (t == 0) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         mc.options.fov().set(90);
      }

      if (t == 5) {
         KeyMapping.click(keys[2].getKey());
         keys[2].setDown(true);
      }

      if (t == 15 || t == 30) {
         logNano(mc, "smash");
         shot(mc, "fiskcompat_nano_smash" + t + ".png");
      }

      if (t == 40) {
         keys[2].setDown(false);
      }

      if (t == 60) {
         shot(mc, "fiskcompat_nano_smash60.png");
      }

      if (t == 80) {
         KeyMapping.click(keys[4].getKey());
         keys[4].setDown(true);
      }

      if (t == 90 || t == 105) {
         logNano(mc, "quake");
         shot(mc, "fiskcompat_nano_quake" + t + ".png");
      }

      if (t == 115) {
         keys[4].setDown(false);
      }

      if (t == 140) {
         shot(mc, "fiskcompat_nano_quake140.png");
      }

      if (t == 150) {
         mc.options.keyAttack.setDown(true);
      }

      if (t == 153) {
         mc.options.keyAttack.setDown(false);
         shot(mc, "fiskcompat_nano_punch.png");
      }

      if (t == 200) {
         mc.options.fov().set(70);
      }
   }

   private static void nano(Minecraft mc) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (ticks == 5) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 10) {
         Sync.setLocal(mc.player, "sind:dyn/nanites", true);
      }

      if (ticks == 60) {
         logNano(mc, "desplegado");
      }

      if (ticks == 62) {
         KeyMapping.click(keys[1].getKey());
         keys[1].setDown(true);
      }

      if (ticks == 80 || ticks == 100) {
         logNano(mc, "cargando");
      }

      if (ticks == 95) {
         shot(mc, "fiskcompat_nano_beam_back.png");
      }

      if (ticks == 96) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 102) {
         shot(mc, "fiskcompat_nano_beam_front.png");
      }

      if (ticks == 130) {
         keys[1].setDown(false);
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 190) {
         logNano(mc, "antes escudo");
         KeyMapping.click(keys[2].getKey());
         keys[2].setDown(true);
      }

      if (ticks == 193) {
         keys[2].setDown(false);
      }

      if (ticks == 215) {
         logNano(mc, "escudo");
         shot(mc, "fiskcompat_nano_shield.png");
      }

      if (ticks == 216) {
         mc.options.keyUse.setDown(true);
      }

      if (ticks == 225 && mc.getSingleplayerServer() != null) {
         IntegratedServer server = mc.getSingleplayerServer();
         server.execute(
            () -> {
               ServerPlayer p = (ServerPlayer)server.getPlayerList().getPlayers().get(0);
               Zombie z = (Zombie)EntityType.ZOMBIE.create(p.serverLevel());
               Vec3 front = p.position().add(p.getLookAngle().multiply(2.0, 0.0, 2.0));
               z.moveTo(front.x, p.getY(), front.z, 0.0F, 0.0F);
               z.setNoAi(true);
               p.serverLevel().addFreshEntity(z);
               p.setGameMode(GameType.SURVIVAL);
               float before = p.getHealth();
               p.invulnerableTime = 0;
               boolean hit = p.hurt(p.damageSources().mobAttack(z), 6.0F);
               p.invulnerableTime = 0;
               boolean hit2 = p.hurt(p.damageSources().mobAttack(z), 6.0F);
               FiskCompat.LOGGER.info("[autotest] segundo golpe {} vida {}", hit2, p.getHealth());
               p.setGameMode(GameType.CREATIVE);
               FiskCompat.LOGGER
                  .info(
                     "[autotest] golpe con escudo: dañado={} vida {} -> {} daño_escudo={} bloqueando={}",
                     new Object[]{hit, before, p.getHealth(), DataStore.get(p, "fiskheroes:shield_damage"), DataStore.get(p, "fiskheroes:shield_blocking")}
                  );
               z.discard();
            }
         );
      }

      if (ticks == 228) {
         mc.player.setYRot(mc.player.getYRot() - 60.0F);
         mc.player.setYBodyRot(mc.player.getYRot());
      }

      if (ticks == 230) {
         logNano(mc, "escudo bloqueando");
         shot(mc, "fiskcompat_nano_shield_block.png");
      }

      if (ticks == 231) {
         mc.player.setYRot(mc.player.getYRot() + 60.0F);
         mc.options.keyUse.setDown(false);
      }

      if (ticks == 235) {
         KeyMapping.click(keys[2].getKey());
         keys[2].setDown(true);
      }

      if (ticks == 238) {
         keys[2].setDown(false);
      }

      if (ticks == 250) {
         logNano(mc, "antes swap");
         KeyMapping.click(keys[4].getKey());
         keys[4].setDown(true);
      }

      if (ticks == 253) {
         keys[4].setDown(false);
      }

      if (ticks == 270) {
         logNano(mc, "swap");
         KeyMapping.click(keys[3].getKey());
         keys[3].setDown(true);
      }

      if (ticks == 273) {
         keys[3].setDown(false);
      }

      if (ticks == 295) {
         logNano(mc, "blunt");
         shot(mc, "fiskcompat_nano_blunt.png");
      }

      if (ticks >= 296 && ticks < 520) {
         smashTest(mc, keys, ticks - 296);
      } else {
         if (ticks == 520) {
            KeyMapping.click(keys[3].getKey());
            keys[3].setDown(true);
         }

         if (ticks == 523) {
            keys[3].setDown(false);
         }

         if (ticks == 544) {
            logNano(mc, "mazo");
            shot(mc, "fiskcompat_nano_mallet.png");
         }

         if (ticks == 550) {
            mc.stop();
         }
      }
   }

   private static void hud(Minecraft mc) {
      if (ticks == 5) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         mc.player.getInventory().selected = 8;
         mc.player.setXRot(0.0F);
      }

      if (ticks == 10) {
         Sync.setLocal(mc.player, "sind:dyn/jarvis", true);
      }

      if (ticks == 60) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (ticks == 100) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 109) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (ticks == 90) {
         shot(mc, "fiskcompat_hud.png");
      }

      if (ticks == 91) {
         Sync.setLocal(mc.player, "fiskheroes:flying", true);
         mc.player.setPos(mc.player.getX(), mc.player.getY() + 5.0, mc.player.getZ());
      }

      if (ticks == 110) {
         shot(mc, "fiskcompat_hud_flying.png");
      }

      if (ticks == 50 || ticks == 108 || ticks == 130) {
         FiskCompat.LOGGER
            .info(
               "[autotest] pierna dcha={} izda={} cabeza={} yaw={} cam={}",
               new Object[]{
                  ParticleEmitters.debugPoint(mc.player, "rightLeg", 0.0F, 0.75F, 0.0F),
                  ParticleEmitters.debugPoint(mc.player, "leftLeg", 0.0F, 0.75F, 0.0F),
                  ParticleEmitters.debugPoint(mc.player, "head", 0.0F, 0.0F, 0.0F),
                  mc.player.yBodyRot,
                  mc.options.getCameraType()
               }
            );
      }

      if (ticks == 111) {
         mc.options.keyUp.setDown(true);
         mc.options.keySprint.setDown(true);
      }

      if (ticks == 125) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 135) {
         shot(mc, "fiskcompat_particles_back.png");
      }

      if (ticks == 136) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 146) {
         shot(mc, "fiskcompat_particles_front.png");
      }

      if (ticks == 147) {
         mc.options.keyUp.setDown(false);
         mc.options.keySprint.setDown(false);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (ticks == 160) {
         shot(mc, "fiskcompat_hud_fp_particles.png");
      }

      if (ticks == 162) {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server != null) {
            server.execute(() -> server.overworld().setDayTime(18000L));
         }

         Sync.setLocal(mc.player, "fiskheroes:flying", false);
      }

      if (ticks == 180) {
         shot(mc, "fiskcompat_night_closed.png");
      }

      if (ticks == 181) {
         Sync.setLocal(mc.player, "fiskheroes:mask_open", true);
      }

      if (ticks == 205) {
         shot(mc, "fiskcompat_night_open.png");
      }

      if (ticks == 210) {
         mc.stop();
      }
   }

   private static void boost(Minecraft mc) {
      if (ticks == 5) {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 20) {
         mc.player.setPos(mc.player.getX(), mc.player.getY() + 8.0, mc.player.getZ());
         Sync.setLocal(mc.player, "fiskheroes:flying", true);
      }

      if (ticks == 40) {
         shot(mc, "boost_hover.png");
      }

      if (ticks == 41) {
         mc.options.keyUp.setDown(true);
         mc.options.keySprint.setDown(true);
      }

      if (ticks == 60) {
         shot(mc, "boost_back.png");
      }

      if (ticks == 61) {
         mc.options.fov().set(30);
         mc.player.setXRot(60.0F);
      }

      if (ticks == 66) {
         shot(mc, "boost_zoom.png");
      }

      if (ticks == 67) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         mc.player.setXRot(0.0F);
      }

      if (ticks == 72) {
         shot(mc, "boost_front.png");
      }

      if (ticks == 73) {
         mc.options.keyUp.setDown(false);
         mc.options.keySprint.setDown(false);
      }

      if (ticks == 80) {
         mc.stop();
      }
   }

   private static void nanoBeam(Minecraft mc) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      Consumer<String> log = w -> FiskCompat.LOGGER
            .info(
               "[autotest] {} aiming={} heat={} heat_t={}",
               new Object[]{
                  w,
                  DataStore.get(mc.player, "fiskheroes:aiming_timer"),
                  DataStore.get(mc.player, "fiskheroes:heat_vision"),
                  DataStore.get(mc.player, "fiskheroes:heat_vision_timer")
               }
            );
      if (ticks == 5) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 10) {
         Sync.setLocal(mc.player, "sind:dyn/nanites", true);
      }

      if (ticks == 60) {
         KeyMapping.click(keys[0].getKey());
         keys[0].setDown(true);
      }

      if (ticks == 80) {
         mc.options.keyAttack.setDown(true);
      }

      if (ticks == 95) {
         log.accept("disparando");
         shot(mc, "nanobeam_on.png");
      }

      if (ticks == 96) {
         keys[0].setDown(false);
      }

      if (ticks == 110) {
         log.accept("sin C");
         shot(mc, "nanobeam_off.png");
      }

      if (ticks == 111) {
         mc.options.keyAttack.setDown(false);
      }

      if (ticks == 120) {
         mc.stop();
      }
   }

   private static void ironSpider(Minecraft mc) {
      BiConsumer<String, Object> set = (k, v) -> Sync.setLocal(mc.player, k, v);
      if (ticks == 5) {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 10) {
         set.accept("sind:dyn/nanites", true);
      }

      if (ticks == 50) {
         set.accept("sind:dyn/tentacles", true);
      }

      if (ticks == 60) {
         shot(mc, "ispider_mid.png");
      }

      if (ticks == 90) {
         shot(mc, "ispider_back.png");
      }

      if (ticks == 91) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 96) {
         shot(mc, "ispider_front.png");
      }

      if (ticks == 97) {
         mc.player.setYRot(mc.player.getYRot() + 90.0F);
         mc.player.setYBodyRot(mc.player.getYRot());
         mc.player.yBodyRotO = mc.player.getYRot();
      }

      if (ticks == 100) {
         shot(mc, "ispider_side.png");
      }

      if (ticks == 101) {
         mc.player.setYRot(mc.player.getYRot() - 90.0F);
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         mc.options.keyUp.setDown(true);
      }

      if (ticks == 115) {
         shot(mc, "ispider_walk.png");
      }

      if (ticks == 116) {
         mc.options.keyUp.setDown(false);
         mc.options.keyShift.setDown(true);
      }

      if (ticks == 135) {
         shot(mc, "ispider_sneak.png");
      }

      if (ticks == 136) {
         mc.options.keyShift.setDown(false);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
      }

      if (ticks == 145) {
         shot(mc, "ispider_fp.png");
      }

      if (ticks == 146) {
         FiskCompat.LOGGER
            .info(
               "[autotest] tentacles_timer={} nanite_timer={} tentacles={}",
               new Object[]{
                  DataStore.get(mc.player, "sind:dyn/tentacles_timer"),
                  DataStore.get(mc.player, "sind:dyn/nanite_timer"),
                  DataStore.get(mc.player, "fiskheroes:tentacles")
               }
            );
      }

      if (ticks == 150) {
         mc.stop();
      }
   }

   private static void sentryReload(Minecraft mc) {
      if (ticks >= 40) {
         List<SentryEntity> list = mc.level.getEntitiesOfClass(SentryEntity.class, mc.player.getBoundingBox().inflate(30.0));
         if (ticks == 40) {
            FiskCompat.LOGGER.info("[autotest] centinelas al cargar={}", list.size());
            ActiveHero mine = ActiveHero.of(mc.player);
            if (!list.isEmpty()
               && mine != null
               && list.stream().noneMatch(x -> ActiveHero.of(x) != null && mine.suitId.equals(ActiveHero.of(x).suitId))
               && mc.getSingleplayerServer() != null) {
               IntegratedServer srv = mc.getSingleplayerServer();
               srv.execute(
                  () -> srv.overworld()
                        .getEntitiesOfClass(SentryEntity.class, ((ServerPlayer)srv.getPlayerList().getPlayers().get(0)).getBoundingBox().inflate(40.0))
                        .forEach(Entity::discard)
               );
               list = List.of();
            }

            if (list.isEmpty()) {
               SentryMode.keyPressed(mc.player);
            }
         }

         if (ticks == 50 && !list.isEmpty()) {
            SentryEntity s = list.get(0);
            FiskCompat.LOGGER
               .info(
                  "[autotest] centinela equipo={} open={} timer={} sentry_timer={} vars={}",
                  new Object[]{
                     List.of(s.getItemBySlot(EquipmentSlot.HEAD), s.getItemBySlot(EquipmentSlot.CHEST), s.getItemBySlot(EquipmentSlot.LEGS)),
                     DataStore.get(s, "fiskheroes:suit_open"),
                     DataStore.get(s, "fiskheroes:suit_open_timer"),
                     DataStore.get(s, "sind:dyn/sentry_timer"),
                     ActiveHero.of(s) == null ? null : ActiveHero.of(s).suitId
                  }
               );
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setPos(s.getX(), s.getY(), s.getZ() - 4.0);
            mc.player.setYRot(0.0F);
            mc.player.setXRot(10.0F);
         }

         if (ticks == 60 && !list.isEmpty()) {
            shot(mc, "sentry_reload.png");
         }

         if (ticks == 90 && list.isEmpty() && mc.getSingleplayerServer() != null) {
            mc.getSingleplayerServer()
               .execute(
                  () -> ((ServerPlayer)mc.getSingleplayerServer().getPlayerList().getPlayers().get(0))
                        .teleportTo(mc.player.getX(), mc.player.getY(), mc.player.getZ() - 4.0)
               );
         }

         if (ticks == 120) {
            mc.stop();
         }
      }
   }

   private static void sentry(Minecraft mc) {
      IntegratedServer server = mc.getSingleplayerServer();
      if (ticks == 5) {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 30) {
         SoundManager sm = mc.getSoundManager();

         for (String n : new String[]{"sind:unibeam", "sind:beep", "fiskheroes:suit.ironman.beam.loop", "fiskheroes:suit.ironman.boost.loop"}) {
            WeighedSoundEvents ev = sm.getSoundEvent(ResourceLocation.parse(n));
            FiskCompat.LOGGER.info("[autotest] sonido registrado {} -> {}", n, ev == null ? "NO" : ev.getSound(RandomSource.create()).getLocation());
         }

         FiskCompat.LOGGER.info("[autotest] zips de sonidos: {}", SoundPacks.namespaces());
         int ok = 0;
         int bad = 0;
         Map<ResourceLocation, Resource> res = mc.getResourceManager().listResources("events/sounds", rlx -> rlx.getPath().endsWith(".json"));

         for (ResourceLocation rl : res.keySet()) {
            String id = rl.getNamespace() + ":" + rl.getPath().substring("events/sounds/".length(), rl.getPath().length() - 5);
            SoundEventDef def = SoundEventDef.get(id);
            if (def == null) {
               if (!id.endsWith("sound_base")) {
                  bad++;
               }
            } else {
               def.shouldStart(mc.player, null);
               def.shouldContinue(mc.player, null);
               def.volume(mc.player, null);
               def.pitch(mc.player, null);
               if (mc.getSoundManager().getSoundEvent(ResourceLocation.parse(def.sound())) == null) {
                  FiskCompat.LOGGER.info("[autotest] evento {} usa un sonido que no existe: {}", id, def.sound());
                  bad++;
               } else {
                  ok++;
               }
            }
         }

         FiskCompat.LOGGER.info("[autotest] eventos de sonido: {} bien, {} mal", ok, bad);
      }

      if (ticks == 40) {
         Sync.setLocal(mc.player, "fiskheroes:mask_open", true);
      }

      if (ticks == 55) {
         Sync.setLocal(mc.player, "fiskheroes:mask_open", false);
      }

      if (ticks == 75) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         SentryMode.keyPressed(mc.player);
      }

      if (ticks == 79) {
         shot(mc, "fiskcompat_sentry_opening.png");
      }

      if ((ticks == 78 || ticks == 82 || ticks == 95) && server != null) {
         server.execute(
            () -> {
               ServerPlayer p = (ServerPlayer)server.getPlayerList().getPlayers().get(0);
               ActiveHero h = ActiveHero.of(p);
               FiskCompat.LOGGER
                  .info(
                     "[autotest] servidor: open={} timer={} mask={} hero={} sentryMod={}",
                     new Object[]{
                        DataStore.get(p, "fiskheroes:suit_open"),
                        DataStore.get(p, "fiskheroes:suit_open_timer"),
                        DataStore.get(p, "fiskheroes:mask_open_timer"),
                        h == null ? null : h.suitId,
                        h == null ? null : h.enabledModifier(JSEntity.of(p), "fiskheroes:sentry_mode")
                     }
                  );
            }
         );
      }

      if (ticks == 110) {
         List<SentryEntity> sentries = mc.level.getEntitiesOfClass(SentryEntity.class, mc.player.getBoundingBox().inflate(20.0));
         FiskCompat.LOGGER
            .info(
               "[autotest] centinelas={} pecho_jugador={} open={} timer={}",
               new Object[]{
                  sentries.size(),
                  mc.player.getItemBySlot(EquipmentSlot.CHEST),
                  sentries.isEmpty() ? "-" : DataStore.get((Entity)sentries.get(0), "fiskheroes:suit_open"),
                  sentries.isEmpty() ? "-" : DataStore.get((Entity)sentries.get(0), "fiskheroes:suit_open_timer")
               }
            );
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.player.setXRot(15.0F);
         mc.player.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ() - 2.5);
      }

      if (ticks == 114) {
         shot(mc, "fiskcompat_sentry_open.png");
      }

      if (ticks == 115 && server != null) {
         server.execute(() -> {
            for (SentryEntity s : server.overworld().getEntitiesOfClass(SentryEntity.class, new AABB(-50.0, -100.0, -50.0, 50.0, 400.0, 50.0))) {
               DataStore.set(s, "fiskheroes:suit_open", false);
            }
         });
      }

      if (ticks == 116 && server != null) {
         server.execute(() -> {
            for (SentryEntity se : server.overworld().getEntitiesOfClass(SentryEntity.class, new AABB(-50.0, -100.0, -50.0, 50.0, 400.0, 50.0))) {
               Zombie z = (Zombie)EntityType.ZOMBIE.create(server.overworld());
               if (z != null) {
                  z.moveTo(se.getX() + 7.0, se.getY(), se.getZ(), 0.0F, 0.0F);
                  z.setNoAi(true);
                  z.setPersistenceRequired();
                  server.overworld().addFreshEntity(z);
               }
            }
         });
      }

      if (ticks == 132 || ticks == 139) {
         shot(mc, "fiskcompat_sentry_aim" + ticks + ".png");
         for (SentryEntity se : mc.level.getEntitiesOfClass(SentryEntity.class, mc.player.getBoundingBox().inflate(20.0))) {
            FiskCompat.LOGGER.info("[autotest] centinela cliente: aiming={} aiming_timer={} target?", DataStore.get(se, "fiskheroes:aiming"), DataStore.get(se, "fiskheroes:aiming_timer"));
         }
      }

      if (ticks == 135) {
         shot(mc, "fiskcompat_sentry_closed.png");
      }

      if (ticks == 158 && server != null) {
         server.execute(
            () -> {
               for (SentryEntity se : server.overworld().getEntitiesOfClass(SentryEntity.class, new AABB(-50.0, -100.0, -50.0, 50.0, 400.0, 50.0))) {
                  List<Zombie> zs = server.overworld().getEntitiesOfClass(Zombie.class, se.getBoundingBox().inflate(20.0));
                  FiskCompat.LOGGER
                     .info(
                        "[autotest] centinela objetivo={} apuntando={} zombi={}",
                        new Object[]{
                           se.getTarget(),
                           DataStore.get(se, "fiskheroes:aiming"),
                           zs.stream().map(z -> z.getHealth() + (z.isAlive() ? "" : " muerto")).toList()
                        }
                     );
               }
            }
         );
      }

      if (ticks == 136) {
         FiskCompat.LOGGER
            .info(
               "[autotest] centinela cerrado: {}",
               mc.level
                  .getEntitiesOfClass(SentryEntity.class, mc.player.getBoundingBox().inflate(20.0))
                  .stream()
                  .map(e -> DataStore.get(e, "fiskheroes:suit_open_timer") + "/" + e.getHealth())
                  .toList()
            );
      }

      if (ticks == 140 && server != null) {
         server.execute(() -> {
            for (SentryEntity s : server.overworld().getEntitiesOfClass(SentryEntity.class, new AABB(-50.0, -100.0, -50.0, 50.0, 400.0, 50.0))) {
               DataStore.set(s, "fiskheroes:suit_open", true);
            }
         });
      }

      if (ticks == 145) {
         for (SentryEntity se : mc.level.getEntitiesOfClass(SentryEntity.class, mc.player.getBoundingBox().inflate(20.0))) {
            mc.player.setPos(se.getX(), se.getY(), se.getZ() + 3.0);
            mc.player.setYRot(180.0F);
            mc.player.setXRot(15.0F);
         }
      }

      if (ticks == 150 || ticks == 154) {
         for (SentryEntity se : mc.level.getEntitiesOfClass(SentryEntity.class, mc.player.getBoundingBox().inflate(20.0))) {
            FiskCompat.LOGGER.info("[autotest] centinela cliente: open={} timer={} sentry_timer={} interp={}", DataStore.get(se, "fiskheroes:suit_open"), DataStore.get(se, "fiskheroes:suit_open_timer"), DataStore.get(se, "sind:dyn/sentry_timer"), DataStore.getInterpolated(se, "sind:dyn/sentry_timer", 1.0F));
         }
      }

      if (ticks == 155) {
         shot(mc, "fiskcompat_sentry_front_open.png");
      }

      if (ticks == 160 && server != null) {
         server.execute(() -> {
            ServerPlayer p = (ServerPlayer)server.getPlayerList().getPlayers().get(0);

            for (SentryEntity s : server.overworld().getEntitiesOfClass(SentryEntity.class, new AABB(-50.0, -100.0, -50.0, 50.0, 400.0, 50.0))) {
               p.teleportTo(s.getX(), s.getY(), s.getZ());
            }
         });
      }

      if (ticks == 185) {
         List<SentryEntity> sentries = mc.level.getEntitiesOfClass(SentryEntity.class, mc.player.getBoundingBox().inflate(20.0));
         FiskCompat.LOGGER
            .info(
               "[autotest] tras entrar: centinelas={} pecho_jugador={} timer={}",
               new Object[]{sentries.size(), mc.player.getItemBySlot(EquipmentSlot.CHEST), DataStore.get(mc.player, "fiskheroes:suit_open_timer")}
            );
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 190) {
         shot(mc, "fiskcompat_sentry_back_in.png");
      }

      if (ticks == 200) {
         mc.options.keyUp.setDown(true);
         FiskCompat.LOGGER.info("[autotest] andar desde {} suelo={}", mc.player.position(), mc.player.onGround());
      }

      if (ticks == 214) {
         FiskCompat.LOGGER.info("[autotest] andar hasta {}", mc.player.position());
      }

      if (ticks == 215) {
         mc.options.keyUp.setDown(false);
      }

      if (ticks == 220) {
         Sync.setLocal(mc.player, "fiskheroes:flying", true);
         mc.player.setPos(mc.player.getX(), mc.player.getY() + 4.0, mc.player.getZ());
      }

      if (ticks == 240) {
         Sync.setLocal(mc.player, "fiskheroes:flying", false);
      }

      if (ticks == 270) {
         mc.stop();
      }
   }

   private static void set(Entity e, String var, Object v) {
      DataStore.set(e, var, v);
      DataStore.snapshot(e);
   }

   private static void log(Minecraft mc, String what) {
      List<IronGolem> golems = mc.level.getEntitiesOfClass(IronGolem.class, mc.player.getBoundingBox().inflate(40.0));
      FiskCompat.LOGGER
         .info(
            "[autotest] {} aiming={} aim_t={} charging={} charge={} shooting={} heat={} golem={}",
            new Object[]{
               what,
               DataStore.get(mc.player, "fiskheroes:aiming"),
               DataStore.get(mc.player, "fiskheroes:aiming_timer"),
               DataStore.get(mc.player, "fiskheroes:beam_charging"),
               DataStore.get(mc.player, "fiskheroes:beam_charge"),
               DataStore.get(mc.player, "fiskheroes:beam_shooting_timer"),
               DataStore.get(mc.player, "fiskheroes:heat_vision_timer"),
               golems.isEmpty() ? "-" : golems.get(0).getHealth()
            }
         );
   }

   private static void logNbt(Minecraft mc, String what) {
      ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
      CustomData data = (CustomData)chest.get(DataComponents.CUSTOM_DATA);
      FiskCompat.LOGGER
         .info(
            "[autotest] {} hand={} armgun={} armtimer={} nbt={}",
            new Object[]{
               what, mc.player.getMainHandItem(), DataStore.get(mc.player, "sind:dyn/armgun_bool"), DataStore.get(mc.player, "sind:dyn/armrockets_timer"), data
            }
         );
   }

   private static void firstPersonTest(Minecraft mc) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      if (ticks == 5) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 40) {
         for (ArmorStand st : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(20.0))) {
            set(st, "sind:dyn/armgun_timer", 1.0F);
            set(st, "sind:dyn/armrockets_timer", 1.0F);
            set(st, "sind:dyn/armgun_bool", true);
         }

         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.fov().set(30);
      }

      if (ticks == 50) {
         shot(mc, "fiskcompat_fp_stands.png");
      }

      if (ticks == 51) {
         mc.options.fov().set(70);
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 60) {
         shot(mc, "fiskcompat_fp_front.png");
      }

      if (ticks == 61) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         keys[0].setDown(true);
      }

      if (ticks == 80) {
         shot(mc, "fiskcompat_fp_aim.png");
      }

      if (ticks == 81) {
         keys[0].setDown(false);
      }

      if (ticks == 90) {
         keys[4].setDown(true);
      }

      if (ticks == 110) {
         shot(mc, "fiskcompat_fp_key5.png");
      }

      if (ticks == 111) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 125) {
         shot(mc, "fiskcompat_fp_key5_front.png");
      }

      if (ticks == 126) {
         keys[4].setDown(false);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (ticks == 140) {
         mc.stop();
      }
   }

   private static void attacks(Minecraft mc) {
      KeyMapping[] keys = ClientKeys.ABILITIES;
      List<ArmorStand> stands = mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(20.0));
      ArmorStand stand = stands.isEmpty() ? null : stands.get(0);
      if (ticks == 5) {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (ticks == 60 && stand != null) {
         set(stand, "fiskheroes:beam_charging", true);
         set(stand, "fiskheroes:beam_charge", 1.0F);
         set(stand, "fiskheroes:beam_shooting_timer", 1.0F);
      }

      if (ticks == 64) {
         shot(mc, "fiskcompat_stand_unibeam.png");
      }

      if (ticks == 65 && stand != null) {
         set(stand, "fiskheroes:beam_shooting_timer", 0.0F);
         set(stand, "fiskheroes:heat_vision", true);
         set(stand, "fiskheroes:heat_vision_timer", 1.0F);
         set(stand, "fiskheroes:aiming_timer", 1.0F);
      }

      if (ticks == 69) {
         shot(mc, "fiskcompat_stand_laser.png");
      }

      if (ticks == 70 && stand != null) {
         set(stand, "fiskheroes:heat_vision_timer", 0.0F);
         set(stand, "fiskheroes:aiming_timer", 0.0F);
         set(stand, "fiskheroes:energy_projection_timer", 1.0F);
      }

      if (ticks == 74) {
         shot(mc, "fiskcompat_stand_energy.png");
      }

      if (ticks == 75 && stand != null) {
         set(stand, "fiskheroes:energy_projection_timer", 0.0F);
      }

      if (ticks == 80) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         keys[0].setDown(true);
      }

      if (ticks == 95) {
         log(mc, "aim");
         mc.options.keyUse.setDown(true);
      }

      if (ticks == 102) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 100 || ticks == 104 || ticks == 108) {
         FiskCompat.LOGGER.info("[autotest] shot tick {}", mc.level.getGameTime());
         shot(mc, "fiskcompat_repulsor_back" + ticks + ".png");
      }

      if (ticks == 97) {
         mc.options.keyUse.setDown(false);
      }

      if (ticks == 120) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 125) {
         shot(mc, "fiskcompat_aim_back.png");
      }

      if (ticks == 130) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.keyUse.setDown(true);
      }

      if (ticks == 134 || ticks == 138) {
         shot(mc, "fiskcompat_repulsor_fp" + ticks + ".png");
      }

      if (ticks == 131) {
         mc.options.keyUse.setDown(false);
      }

      if (ticks == 140) {
         keys[0].setDown(false);
         log(mc, "after repulsor");
      }

      if (ticks == 150) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         KeyMapping.click(keys[1].getKey());
         keys[1].setDown(true);
      }

      if (ticks == 170) {
         log(mc, "charging");
      }

      if (ticks == 215) {
         log(mc, "unibeam");
         shot(mc, "fiskcompat_unibeam_back.png");
      }

      if (ticks == 216) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (ticks == 222) {
         shot(mc, "fiskcompat_unibeam_fp.png");
      }

      if (ticks == 260) {
         keys[1].setDown(false);
         log(mc, "after unibeam");
      }

      if (ticks == 330) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         keys[4].setDown(true);
      }

      if (ticks == 345) {
         log(mc, "laser");
         shot(mc, "fiskcompat_laser_back.png");
      }

      if (ticks == 346) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (ticks == 350) {
         shot(mc, "fiskcompat_laser_fp.png");
      }

      if (ticks == 380) {
         keys[4].setDown(false);
         log(mc, "end laser");
      }

      if (ticks == 385) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         keys[0].setDown(true);
      }

      if (ticks == 400) {
         shot(mc, "fiskcompat_aim_fp.png");
      }

      if (ticks == 401) {
         keys[0].setDown(false);
      }

      if (ticks == 410) {
         shot(mc, "fiskcompat_noaim_fp.png");
      }

      if (ticks == 415) {
         mc.player.getInventory().selected = 0;
         IntegratedServer server = mc.getSingleplayerServer();
         UUID uuid = mc.player.getUUID();
         server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            sp.getInventory().selected = 0;
            sp.getInventory().setItem(0, new ItemStack(Items.TNT, 8));
         });
      }

      if (ticks == 418) {
         KeyMapping.click(ClientKeys.EQUIP.getKey());
      }

      if (ticks == 425) {
         logNbt(mc, "stored");
         KeyMapping.click(keys[3].getKey());
      }

      if (ticks == 435) {
         logNbt(mc, "reloaded");
         keys[3].setDown(true);
      }

      if (ticks == 470) {
         logNbt(mc, "deployed");
         mc.options.keyUse.setDown(true);
      }

      if (ticks == 472) {
         mc.options.keyUse.setDown(false);
      }

      if (ticks == 474) {
         shot(mc, "fiskcompat_armrocket_fp.png");
      }

      if (ticks == 480) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      }

      if (ticks == 500) {
         mc.options.keyUse.setDown(true);
      }

      if (ticks == 502) {
         mc.options.keyUse.setDown(false);
      }

      if (ticks == 504) {
         shot(mc, "fiskcompat_armrocket_front.png");
      }

      if (ticks == 506) {
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      if (ticks == 512) {
         shot(mc, "fiskcompat_armrocket_back.png");
      }

      if (ticks == 520) {
         keys[3].setDown(false);
         logNbt(mc, "after rockets");
         log(mc, "end");
      }

      if (ticks == 530) {
         mc.stop();
      }
   }

   static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> FiskCompat.LOGGER.info("[autotest] {}", msg.getString()));
   }
}
