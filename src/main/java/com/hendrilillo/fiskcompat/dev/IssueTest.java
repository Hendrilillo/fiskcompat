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

   static void tick(Minecraft mc, int t) {
      if (t < 40) {
         return;
      }

      t -= 40;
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
