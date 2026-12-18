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
      if (System.getProperty("vars", "").startsWith("farweb")) {
         if (t == 0) {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(mc, sp -> {
               double far = System.getProperty("vars").contains(",") ? Double.parseDouble(System.getProperty("vars").split(",")[1]) : 1000000.0;
               net.minecraft.server.level.ServerLevel lv = sp.serverLevel();
               BlockPos base = BlockPos.containing(far, sp.getY(), far);
               lv.getChunkAt(base);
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

               sp.connection.teleport(far + 0.5, sp.getY(), far + 0.5, 0.0F, -25.0F);
            });
         }

         if (t == 60) {
            server(mc, sp -> com.hendrilillo.fiskcompat.power.WebSwinging.zip(sp));
         }

         if (t == 62 || t == 64) {
            AutoTestClient.shot(mc, "farweb_" + t + ".png");
         }

         if (t == 66) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, sp -> com.hendrilillo.fiskcompat.power.WebSwinging.zip(sp));
         }

         if (t == 69) {
            AutoTestClient.shot(mc, "farweb_tp.png");
         }

         if (t == 80) {
            mc.stop();
         }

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
      if (t == 0) {
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(mc, sp -> {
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

      if (t == 50 || t == 52 || t == 54) {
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
