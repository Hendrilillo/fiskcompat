package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.data.DataStore;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.block.Blocks;

/** Pruebas sueltas: mantener una tecla apuntando a un zombi y mirar daño y aspecto en 3ª y 1ª persona. vars = "tecla[,vars a mirar...]" */
final class IssueTest {
   private static IronGolem zombie;

   private IssueTest() {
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

   private static String chest(net.minecraft.world.entity.player.Player p) {
      net.minecraft.world.item.ItemStack c = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
      return com.hendrilillo.fiskcompat.item.SuitItem.heroId(c) + " " + c.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
   }

   /** Gantry de Sind: meter las 4 piezas de un traje, ponerse sobre pistones y pulsar la tecla 1. */
   private static void gantry(Minecraft mc, int t) {
      String suit = System.getProperty("vars").contains(",") ? System.getProperty("vars").split(",")[1] : "sind:mark3";
      if (t == 0) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> {
            sp.getInventory().items.replaceAll(i -> net.minecraft.world.item.ItemStack.EMPTY);
            for (int x = -2; x <= 2; x++) {
               for (int z = -2; z <= 2; z++) {
                  sp.level().setBlockAndUpdate(sp.blockPosition().offset(x, -1, z), Blocks.PISTON.defaultBlockState());
               }
            }
         });
      }

      for (int i = 0; i < 4; i++) {
         int piece = i;
         if (t == 10 + i * 6) {
            server(mc, sp -> {
               sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.hendrilillo.fiskcompat.item.ModItems.suitItems()[piece].create(suit));
            });
         }

         // Como un jugador: pulsar la tecla de equipo de verdad
         if (t == 13 + i * 6) {
            KeyMapping.click(ClientKeys.EQUIP.getKey());
         }

         if (t == 14 + i * 6 && i == 1) {
            AutoTestClient.shot(mc, "gantry_stored.png");
         }

         if (t == 15 + i * 6) {
            server(mc, sp -> log("gantry: tras la tecla {}, mano={} pecho={}", piece, sp.getMainHandItem(), chest(sp)));
         }
      }

      if (t == 36) {
         server(mc, sp -> sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE)));
      }

      if (t == 38) {
         KeyMapping.click(ClientKeys.EQUIP.getKey());
      }

      if (t == 43) {
         AutoTestClient.shot(mc, "gantry_msg.png");
         server(mc, sp -> sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY));
      }

      if (t == 45) {
         AutoTestClient.shot(mc, "gantry_keys.png");
         server(mc, sp -> log("gantry: antes de pulsar pecho={}", chest(sp)));
         KeyMapping k = ClientKeys.ABILITIES[0];
         KeyMapping.click(k.getKey());
         k.setDown(true);
      }

      if (t == 50) {
         ClientKeys.ABILITIES[0].setDown(false);
      }

      if (t == 150) {
         AutoTestClient.shot(mc, "gantry_mid.png");
      }

      if (t == 60 || t == 150 || t == 290) {
         server(mc, sp -> log("gantry: summon={} timer={} pecho={}", DataStore.get(sp, "sind:dyn/summon"), DataStore.get(sp, "sind:dyn/summon_timer"), chest(sp)));
      }

      if (t == 295) {
         AutoTestClient.shot(mc, "gantry_done.png");
         server(mc, sp -> {
            // sacar el mini traje del equipo
            com.hendrilillo.fiskcompat.hero.SuitEquipment.toggle(sp);
            log("gantry: al sacar del equipo, mano={}", sp.getMainHandItem());
         });
      }

      if (t == 310) {
         mc.stop();
      }
   }

   private static int[] SWEEP = new int[]{0, 1, 2, 3, 4, 5, 4, 3, 5, 4, 3, 5, 4};

   static {
      String[] v = System.getProperty("vars", "").split(",");
      if (v.length > 1 && v[0].equals("sweep")) {
         SWEEP = new int[v.length - 1];
         for (int i = 1; i < v.length; i++) {
            SWEEP[i - 1] = Integer.parseInt(v[i]);
         }
      }
   }
   private static java.util.Map<String, Object> before;

   /** Prueba cada tecla del traje: la mantiene con clics contra un gólem y apunta el daño y lo que se activa. */
   private static void sweep(Minecraft mc, int t) {
      if (t == 0) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> {
            int y = sp.blockPosition().getY();
            for (int x = -8; x <= 8; x++) {
               for (int z = -6; z <= 16; z++) {
                  sp.level().setBlockAndUpdate(new BlockPos(sp.getBlockX() + x, y - 1, sp.getBlockZ() + z), Blocks.STONE.defaultBlockState());
               }
            }

            sp.getInventory().items.replaceAll(i -> net.minecraft.world.item.ItemStack.EMPTY);
            for (net.minecraft.world.entity.Entity old : sp.level().getEntities(sp, sp.getBoundingBox().inflate(60.0), x -> !(x instanceof net.minecraft.world.entity.player.Player))) {
               old.discard();
            }

            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), 0.0F, 10.0F);
            IronGolem g = EntityType.IRON_GOLEM.create(sp.serverLevel());
            g.setNoAi(true);
            g.setPos(sp.getX(), sp.getY(), sp.getZ() + 3.0);
            g.setPersistenceRequired();
            sp.level().addFreshEntity(g);
            zombie = g;
         });
      }

      int step = (t - 30) / 70;
      int at = (t - 30) % 70;
      if (t >= 30 && step < SWEEP.length) {
         int slot = SWEEP[step];
         KeyMapping key = slot == 0 ? null : ClientKeys.ABILITIES[slot - 1];
         if (at == 0) {
            server(mc, sp -> {
               zombie.setHealth(zombie.getMaxHealth());
               zombie.invulnerableTime = 0;
               sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), 0.0F, 10.0F);
               before = new java.util.HashMap<>(DataStore.all(sp));
               var hero0 = com.hendrilillo.fiskcompat.hero.ActiveHero.of(sp);
               var js0 = com.hendrilillo.fiskcompat.api.JSEntity.of(sp);
               StringBuilder ks = new StringBuilder();
               for (int sl = 1; sl <= 5; sl++) {
                  ks.append(" ").append(sl).append("=").append(hero0 == null ? "-" : hero0.keysInSlot(js0, sl));
               }

               var nbt = sp.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
               log("sweep: inicio paso {} teclas:{} | nanites2={} timer2={} counter={} slot={} swapper={}", step, ks, DataStore.get(sp, "sind:dyn/nanites2"), DataStore.get(sp, "sind:dyn/nanite_timer2"), DataStore.get(sp, "sind:dyn/nanite_counter"), DataStore.get(sp, "sind:dyn/slot"), nbt == null ? null : nbt.copyTag().getByte("Swapper"));
            });
            if (key != null) {
               KeyMapping.click(key.getKey());
               key.setDown(true);
            }
         }

         if (at > 4 && at < 45 && at % 4 == 0) {
            KeyMapping.click(mc.options.keyAttack.getKey());
         }

         if (at == 3) {
            mc.options.keyUse.setDown(true);
         }

         if (at == 25) {
            AutoTestClient.shot(mc, "sweep_" + step + "_k" + slot + ".png");
         }

         if (at == 45) {
            if (key != null) {
               key.setDown(false);
            }

            mc.options.keyUse.setDown(false);
            server(mc, sp -> {
               StringBuilder changed = new StringBuilder();
               DataStore.all(sp).forEach((k, v) -> {
                  Object o = before.get(k);
                  if (!java.util.Objects.equals(o, v) && !k.contains("prev") && !(v instanceof Float f && o instanceof Float of && Math.abs(f - of) < 0.05F)) {
                     changed.append(' ').append(k).append('=').append(v);
                  }
               });
               var hero = com.hendrilillo.fiskcompat.hero.ActiveHero.of(sp);
               var js = com.hendrilillo.fiskcompat.api.JSEntity.of(sp);
               StringBuilder keys = new StringBuilder();
               if (hero != null && slot > 0) {
                  keys.append(hero.keysInSlot(js, slot));
               }

               log("sweep: paso {} tecla {} {} daño={} cambios:{}", step, slot, keys, zombie.getMaxHealth() - zombie.getHealth(), changed);
            });
         }
      }

      if (t == 30 + SWEEP.length * 70 + 10) {
         mc.stop();
      }
   }

   private static int count(ServerPlayer sp, boolean hostile) {
      return sp.level().getEntitiesOfClass(com.hendrilillo.fiskcompat.entity.HeroNpcEntity.class, sp.getBoundingBox().inflate(80.0), n -> n.isHostile() == hostile).size();
   }

   private static com.hendrilillo.fiskcompat.entity.HeroNpcEntity villain;
   private static com.hendrilillo.fiskcompat.entity.HeroNpcEntity friend;
   private static net.minecraft.world.entity.LivingEntity victim;

   /** NPC con traje: villano contra un gólem y amigo contra un zombi. vars = npc,trajeVillano,trajeAmigo */
   private static void npcTest(Minecraft mc, int t) {
      if (System.getProperty("vars").startsWith("npcspawn")) {
         if (t == 0) {
            server(mc, sp -> {
               try {
                  java.nio.file.Files.writeString(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("fiskcompat-npcs.txt"), "villanos=true\ncada_segundos=5\nprobabilidad=1\nmaximo_cerca=8\nsolo_de_noche=true\n");
               } catch (Exception e) {
               }

               var cmds = sp.server.getCommands();
               var src = sp.server.createCommandSourceStack().withPosition(sp.position()).withLevel(sp.serverLevel()).withPermission(4);
               cmds.performPrefixedCommand(src, "time set midnight");
               cmds.performPrefixedCommand(src, "gamerule doMobSpawning true");
               cmds.performPrefixedCommand(src, "fiskcompat npc \"sind:mark3\" amigo");
               cmds.performPrefixedCommand(src, "fiskcompat npc \"secretheroes:vibe\" enemigo");
               cmds.performPrefixedCommand(src, "fiskcompat npc \"nope:nada\"");
               cmds.performPrefixedCommand(src, "fiskcompat villano");
               log("npcspawn: tras comandos amigos={} enemigos={}", count(sp, false), count(sp, true));
            });
         }

         if (t == 300) {
            server(mc, sp -> {
               log("npcspawn: tras 15 s de noche amigos={} enemigos={}", count(sp, false), count(sp, true));
               for (var n : sp.level().getEntitiesOfClass(com.hendrilillo.fiskcompat.entity.HeroNpcEntity.class, sp.getBoundingBox().inflate(80.0))) {
                  log("npcspawn:   {} enemigo={} a {} bloques", n.getName().getString(), n.isHostile(), (int)n.distanceTo(sp));
               }
            });
            AutoTestClient.shot(mc, "npcspawn.png");
         }

         if (t == 310) {
            server(mc, sp -> {
               try {
                  java.nio.file.Files.deleteIfExists(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("fiskcompat-npcs.txt"));
               } catch (Exception e) {
               }
            });
            mc.stop();
         }

         return;
      }

      String[] v = System.getProperty("vars").split(",");
      String bad = v.length > 1 ? v[1] : "sind:mark13";
      String good = v.length > 2 ? v[2] : "sind:mark3";
      if (t == 0) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> {
            sp.getInventory().items.replaceAll(i -> net.minecraft.world.item.ItemStack.EMPTY);
            for (int x = -12; x <= 12; x++) {
               for (int z = -4; z <= 24; z++) {
                  sp.level().setBlockAndUpdate(new BlockPos(sp.getBlockX() + x, sp.getBlockY() - 1, sp.getBlockZ() + z), Blocks.STONE.defaultBlockState());
               }
            }

            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), 0.0F, 15.0F);
            villain = com.hendrilillo.fiskcompat.entity.HeroNpcEntity.spawn(sp.serverLevel(), sp.position().add(-4.0, 0.0, 6.0), bad, true, 0.0F);
            IronGolem g = EntityType.IRON_GOLEM.create(sp.serverLevel());
            g.setPos(sp.getX() - 4.0, sp.getY(), sp.getZ() + 16.0);
            g.setNoAi(true);
            sp.level().addFreshEntity(g);
            victim = g;
            villain.setTarget(g);
            for (net.minecraft.world.entity.Entity old : sp.level().getEntities(sp, sp.getBoundingBox().inflate(60.0), x -> x != villain && x != g && !(x instanceof net.minecraft.world.entity.player.Player))) {
               old.discard();
            }

            friend = good.equals("none") ? villain : com.hendrilillo.fiskcompat.entity.HeroNpcEntity.spawn(sp.serverLevel(), sp.position().add(5.0, 0.0, 6.0), good, false, 0.0F);
            for (int i = 0; i < (good.equals("none") ? 0 : 2); i++) {
               net.minecraft.world.entity.monster.Zombie z = EntityType.ZOMBIE.create(sp.serverLevel());
               z.setPos(sp.getX() + 5.0 + i, sp.getY(), sp.getZ() + 14.0);
               z.setPersistenceRequired();
               sp.level().addFreshEntity(z);
            }
         });
      }

      if (t > 0 && t % 20 == 0 && t <= 300) {
         server(mc, sp -> {
            var zs = sp.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, sp.getBoundingBox().inflate(40.0));
            log(
               "npc t={} villano={} vida={} objetivo={} teclas={} volando={} | golem vida={} | amigo={} vida={} objetivo={} | zombis vivos={}",
               t,
               villain.getName().getString(),
               villain.getHealth(),
               villain.getTarget() == null ? null : villain.getTarget().getType().toShortString(),
               com.hendrilillo.fiskcompat.hero.KeyState.get(villain),
               villain.isFlying(),
               victim.getHealth(),
               friend.getName().getString(),
               friend.getHealth(),
               friend.getTarget() == null ? null : friend.getTarget().getType().toShortString(),
               zs.size()
            );
         });
      }

      if (t == 60 || t == 90 || t == 130 || t == 200) {
         AutoTestClient.shot(mc, "npc_" + t + ".png");
      }

      if (t == 320) {
         mc.stop();
      }
   }

   static void tick(Minecraft mc, int t) {
      if (t < 40) {
         return;
      }

      t -= 40;
      if (System.getProperty("vars", "").startsWith("farweb") || System.getProperty("vars", "").startsWith("farswing")) {
         String[] fv = System.getProperty("vars").split(",");
         int off = fv.length > 2 ? 400 : 0;
         if (t == 200 + 0 && fv.length > 2) {
            AutoTestClient.shot(mc, "farweb_wait.png");
         }

         if (t == 0 && fv.length > 2) {
            server(mc, sp -> {
               var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(fv[2]));
               net.minecraft.server.level.ServerLevel dim = sp.server.getLevel(key);
               log("farweb: dimension {} = {}", fv[2], dim);
               if (dim != null) {
                  sp.teleportTo(dim, Double.parseDouble(fv[1]) + 0.5, 200.0, Double.parseDouble(fv[1]) + 0.5, 0.0F, -25.0F);
               }
            });
         }

         if (t == (fv.length > 2 ? 340 : 0)) {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(mc, sp -> {
               log("farweb: en {} y={}", sp.level().dimension().location(), sp.getY());
               var src = sp.server.createCommandSourceStack().withLevel(sp.serverLevel()).withPermission(4);
               sp.server.getCommands().performPrefixedCommand(src, "time set noon");
               sp.server.getCommands().performPrefixedCommand(src, "weather clear 99999");
               double far = System.getProperty("vars").contains(",") ? Double.parseDouble(System.getProperty("vars").split(",")[1]) : 1000000.0;
               net.minecraft.server.level.ServerLevel lv = sp.serverLevel();
               lv.getChunkAt(BlockPos.containing(far, 0, far));
               double surface = fv.length > 2 ? lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int)Math.floor(far), (int)Math.floor(far)) + 3 : sp.getY();
               log("farweb: superficie {}", surface);
               BlockPos base = BlockPos.containing(far, surface, far);
               for (int x = -4; x <= 4; x++) {
                  for (int z = -2; z <= 30; z++) {
                     lv.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
                  }
               }

               for (int x = -6; x <= 6; x++) {
                  for (int y = 0; y <= 20; y++) {
                     lv.setBlockAndUpdate(base.offset(x, y, 24), Blocks.STONE_BRICKS.defaultBlockState());
                  }
               }

               sp.connection.teleport(far + 0.5, (double)base.getY(), far + 0.5, 0.0F, -25.0F);
            });
         }

         if (t == 60 + off) {
            server(mc, sp -> {
               if (fv[0].equals("farswing")) {
                  // Balanceo: en el aire (volando en creativo) para que la cuerda no se suelte al tocar el suelo
                  sp.getAbilities().flying = true;
                  sp.onUpdateAbilities();
                  sp.connection.teleport(sp.getX(), sp.getY() + 6.0, sp.getZ(), 0.0F, -20.0F);
                  com.hendrilillo.fiskcompat.data.DataStore.set(sp, "fiskheroes:web_swinging", true);
                  sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                  com.hendrilillo.fiskcompat.power.WebSwinging.shoot(sp);
               } else
               com.hendrilillo.fiskcompat.power.WebSwinging.zip(sp);
               var ropes = sp.level().getEntitiesOfClass(com.hendrilillo.fiskcompat.entity.WebRopeEntity.class, sp.getBoundingBox().inflate(64.0));
               log("farweb: zip -> cuerdas={} {}", ropes.size(), ropes.isEmpty() ? "" : ropes.get(0).position());
            });
         }

         if (fv.length > 2 && t > 60 + off && t < 160 + off && t % 5 == 0) {
            log("farweb: t={} fps={}", t - off, mc.getFps());
         }

         if (t == 63 + off) {
            log("farweb: cliente ve cuerdas={}", mc.level.getEntitiesOfClass(com.hendrilillo.fiskcompat.entity.WebRopeEntity.class, mc.player.getBoundingBox().inflate(64.0)).size());
         }

         if (fv.length > 2 ? t == 70 + off || t == 90 + off : t == 62 + off || t == 64 + off) {
            AutoTestClient.shot(mc, "farweb_" + (t - off) + ".png");
         }

         if (t == (fv.length > 2 ? 95 : 66) + off) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, sp -> com.hendrilillo.fiskcompat.power.WebSwinging.zip(sp));
         }

         if (t == (fv.length > 2 ? 120 : 69) + off) {
            AutoTestClient.shot(mc, "farweb_tp.png");
         }

         if (t == (fv.length > 2 ? 140 : 80) + off) {
            mc.stop();
         }

         return;
      }

      if (System.getProperty("vars", "").startsWith("tspsuit")) {
         String[] fv = System.getProperty("vars").split(",");
         if (t == 0) {
            server(mc, sp -> {
               var dim = sp.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse("tsp:space")));
               com.hendrilillo.fiskcompat.item.SuitItem[] items = com.hendrilillo.fiskcompat.item.ModItems.suitItems();
               net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
               for (int i = 0; i < 4; i++) {
                  sp.setItemSlot(slots[i], items[i].create(fv[1]));
               }
               sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
               sp.getAbilities().flying = false;
               sp.teleportTo(dim, 182754.5, 1490.0, -43910.5, 0.0F, 0.0F);
            });
         }

         if (fv.length > 2 && t == 300) {
            server(mc, sp -> DataStore.set(sp, "fiskheroes:mask_open", true));
         }

         if (t > 0 && t % 50 == 0 && t <= 500) {
            final int tt = t;
            server(mc, sp -> log("tspsuit: {} t={} en {} oxígeno={} temperatura={} congelado={} vida={} casco_abierto={}", fv[1], tt, sp.level().dimension().location(),
               String.format("%.2f", sp.getPersistentData().getFloat("tsp_oxygen")), String.format("%.2f", sp.getPersistentData().getFloat("tsp_temperature")),
               sp.getTicksFrozen(), sp.getHealth(), DataStore.get(sp, "fiskheroes:mask_open")));
         }

         if (t == 510) {
            mc.stop();
         }

         return;
      }

      if (System.getProperty("vars", "").startsWith("tspfly")) {
         String[] fv = System.getProperty("vars").split(",");
         if (t == 0) {
            mc.options.setCameraType(fv.length > 5 && fv[5].equals("front") ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = true;
            mc.options.particles().set(net.minecraft.client.ParticleStatus.MINIMAL);
            server(mc, sp -> {
               var key2 = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(fv[1]));
               var dim = sp.server.getLevel(key2);
               com.hendrilillo.fiskcompat.item.SuitItem[] items = com.hendrilillo.fiskcompat.item.ModItems.suitItems();
               net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
               for (int i = 0; i < 4; i++) {
                  sp.setItemSlot(slots[i], items[i].create(fv[2]));
               }
               sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
               if (dim != null) {
                  sp.teleportTo(dim, 182754.5, fv.length > 4 ? Double.parseDouble(fv[4]) : 1490.0, -43910.5, 142.5F, fv.length > 5 && (fv[5].equals("front") || fv[5].equals("backlevel")) ? 10.0F : 43.5F);
               }
            });
         }

         if (t >= 20 && t <= 60 && mc.player != null && !Boolean.TRUE.equals(DataStore.get(mc.player, "fiskheroes:flying"))) {
            DataStore.set(mc.player, "fiskheroes:flying", true);
            server(mc, sp -> DataStore.set(sp, "fiskheroes:flying", true));
         }

         boolean fwd = fv.length > 3 && fv[3].equals("fwd");
         if (fwd && t == 90) {
            mc.options.keyUp.setDown(true);
            if (fv.length > 6 && fv[6].equals("sprint")) {
               mc.options.keySprint.setDown(true);
               mc.player.setSprinting(true);
            }
         }

         if (t >= 70 && t <= 160 && mc.player != null) {
            var p = mc.player;
            if (t % 10 == 0) log("tspfly: t={} dim={} pos={} {} {} dm={} yRot={} body={} head={} xRot={} pose={} flying={} noGrav={} onGround={} grav={} frozen={} boost={} r={} l={}",
               t, p.level().dimension().location(), String.format("%.3f", p.getX()), String.format("%.3f", p.getY()), String.format("%.3f", p.getZ()),
               p.getDeltaMovement(), String.format("%.1f", p.getYRot()), String.format("%.1f", p.yBodyRot), String.format("%.1f", p.yHeadRot), String.format("%.1f", p.getXRot()),
               p.getPose(), DataStore.get(p, "fiskheroes:flying"), p.isNoGravity(), p.onGround(), p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY), p.getTicksFrozen(),
               DataStore.get(p, "fiskheroes:dyn/booster_timer"), DataStore.get(p, "fiskheroes:dyn/booster_r_timer"), DataStore.get(p, "fiskheroes:dyn/booster_l_timer"));
         }

         if (t == 100 || t == 101 || t == 130 || t == 131 || t == 150) {
            AutoTestClient.shot(mc, "tspfly_" + t + ".png");
         }

         if (t == 170) {
            mc.stop();
         }

         return;
      }

      if (System.getProperty("vars", "").startsWith("tspexit")) {
         if (t == 0) {
            server(mc, sp -> {
               var key2 = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(System.getProperty("vars").split(",")[1]));
               var dim = sp.server.getLevel(key2);
               log("tspexit: dimensión {} = {}", key2.location(), dim != null);
               sp.getAbilities().flying = true;
               sp.onUpdateAbilities();
               if (dim != null) {
                  sp.teleportTo(dim, 0.5, 2400.0, 0.5, 0.0F, 0.0F);
               }
            });
         }

         if (t == 60) {
            server(mc, sp -> {
               log("tspexit: antes en {} y={}", sp.level().dimension().location(), (int)sp.getY());
               sp.connection.teleport(sp.getX(), 2600.0, sp.getZ(), 0.0F, 0.0F);
            });
         }

         if (t == 100 || t == 200) {
            final int tt = t;
            server(mc, sp -> log("tspexit: t={} en {} y={}", tt, sp.level().dimension().location(), (int)sp.getY()));
         }

         if (t == 210) {
            mc.stop();
         }

         return;
      }

      if (System.getProperty("vars", "").startsWith("aviate")) {
         if (t == 10 || t == 40) {
            String suit = t == 10 ? System.getProperty("vars").split(",")[1] : System.getProperty("vars").split(",")[2];
            server(mc, sp -> {
               com.hendrilillo.fiskcompat.item.SuitItem[] items = com.hendrilillo.fiskcompat.item.ModItems.suitItems();
               net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
               for (int i = 0; i < 4; i++) {
                  sp.setItemSlot(slots[i], items[i].create(suit));
               }

               sp.setTicksFrozen(0);
            });
         }

         if (t == 20 || t == 50) {
            server(mc, sp -> {
               try {
                  Class<?> om = Class.forName("tizio.dev.tsp.core.handlers.oxygen.OxygenManager");
                  log("tizio: traje espacial={} piezas={}", om.getMethod("hasFullSpaceSuit", net.minecraft.world.entity.LivingEntity.class).invoke(null, sp), om.getMethod("getEquippedSpaceSuitPieces", net.minecraft.world.entity.LivingEntity.class).invoke(null, sp));
               } catch (Throwable e) {
                  log("tizio: no está ({})", e.toString());
               }
               for (int i = 0; i < 20; i++) {
                  com.cappe.aviate.content.AltitudeCold.chill(sp);
               }

               var hero = com.hendrilillo.fiskcompat.hero.ActiveHero.of(sp);
               log("aviate: traje {} frío acumulado={} (0 = protegido)", hero == null ? null : hero.def.id(), sp.getTicksFrozen());
            });
         }

         if (t == 60) {
            mc.stop();
         }

         return;
      }

      if (System.getProperty("vars", "").startsWith("sweep")) {
         sweep(mc, t);
         return;
      }

      if (System.getProperty("vars", "").startsWith("npc")) {
         npcTest(mc, t);
         return;
      }

      if (System.getProperty("vars", "").startsWith("gantry")) {
         gantry(mc, t);
         return;
      }

      String[] vars = System.getProperty("vars", "5").split(",");
      KeyMapping key = ClientKeys.ABILITIES[Integer.parseInt(vars[0]) - 1];
      double farAt = 0.0;
      long bigTime = -1L;
      for (String v : vars) {
         if (v.startsWith("far:")) {
            farAt = Double.parseDouble(v.substring(4));
         }

         if (v.startsWith("time:")) {
            bigTime = Long.parseLong(v.substring(5));
         }
      }

      String dimTok = null;
      for (String v : vars) {
         if (v.startsWith("dim:")) {
            dimTok = v.substring(4);
         }
      }

      if (dimTok != null) {
         final String dname = dimTok;
         final double fa = farAt;
         if (t == 0) {
            server(mc, sp -> {
               var key2 = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(dname));
               var dim = sp.server.getLevel(key2);
               if (dim != null) {
                  sp.teleportTo(dim, fa + 0.5, 200.0, fa + 0.5, 0.0F, 0.0F);
               }
            });
         }

         if (t < 300) {
            return;
         }

         t -= 300;
         if (t == 0) {
            server(mc, sp -> {
               var lv = sp.serverLevel();
               int top = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, sp.getBlockX(), sp.getBlockZ()) + 2;
               sp.connection.teleport(sp.getX(), (double)top, sp.getZ(), 0.0F, 0.0F);
               var src = sp.server.createCommandSourceStack().withLevel(lv).withPermission(4);
               sp.server.getCommands().performPrefixedCommand(src, "time set noon");
               sp.server.getCommands().performPrefixedCommand(src, "weather clear 99999");
            });
            farAt = 0.0;
         }
      }

      final double farF = dimTok != null ? 0.0 : farAt;
      final long timeF = bigTime;
      if (t == 0) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> {
            if (timeF >= 0L) {
               ((net.minecraft.world.level.storage.ServerLevelData)sp.serverLevel().getLevelData()).setGameTime(timeF);
            }

            if (farF != 0.0) {
               sp.connection.teleport(farF + 0.5, sp.getY(), farF + 0.5, 0.0F, 0.0F);
               sp.serverLevel().getChunkAt(sp.blockPosition());
            }

            int y = sp.blockPosition().getY();
            for (int x = -6; x <= 6; x++) {
               for (int z = -6; z <= 12; z++) {
                  sp.level().setBlockAndUpdate(new BlockPos(sp.getBlockX() + x, y - 1, sp.getBlockZ() + z), Blocks.STONE.defaultBlockState());
               }
            }

            sp.getInventory().items.replaceAll(i -> net.minecraft.world.item.ItemStack.EMPTY);
            for (net.minecraft.world.entity.Entity old : sp.level().getEntities(sp, sp.getBoundingBox().inflate(40.0), x -> x instanceof IronGolem || x instanceof net.minecraft.world.entity.decoration.ArmorStand)) {
               old.discard();
            }

            sp.setYRot(0.0F);
            sp.setXRot(0.0F);
            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), 0.0F, 0.0F);
            IronGolem z = EntityType.IRON_GOLEM.create(sp.serverLevel());
            z.setNoAi(true);
            z.setPos(sp.getX(), sp.getY(), sp.getZ() + 5.0);
            z.setPersistenceRequired();
            sp.level().addFreshEntity(z);
            zombie = z;
         });
      }

      String pre = System.getProperty("fiskcompat.pre");
      if (pre != null) {
         KeyMapping pk = ClientKeys.ABILITIES[Integer.parseInt(pre) - 1];
         if (t == 3) {
            KeyMapping.click(pk.getKey());
            pk.setDown(true);
         }

         if (t == 6) {
            pk.setDown(false);
         }
      }

      if (t == 20) {
         log("issue: antes vida zombi {}", zombie == null ? null : zombie.getHealth());
         KeyMapping.click(key.getKey());
         key.setDown(true);
      }

      if (t > 20 && t < 140 && t % 10 == 0) {
         StringBuilder sb = new StringBuilder();
         for (int i = 1; i < vars.length; i++) {
            if (vars[i].contains(":") && (vars[i].startsWith("far:") || vars[i].startsWith("time:") || vars[i].startsWith("dim:"))) {
               continue;
            }

            sb.append(' ').append(vars[i]).append('=').append(DataStore.get(mc.player, vars[i]));
         }

         log("issue: t={} vida zombi {}{}", t, zombie == null ? null : zombie.getHealth(), sb);
      }

      if (t == 30 || t == 33) {
         AutoTestClient.shot(mc, "issue_tp_" + t + ".png");
      }

      if (t == 40) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }

      if (t >= 50 && t <= 57) {
         AutoTestClient.shot(mc, "issue_fp_" + t + ".png");
      }

      if (t == 140) {
         key.setDown(false);
      }

      if (t == 160) {
         mc.stop();
      }
   }
}
