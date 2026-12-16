package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.item.SuitItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class AutoTest {
   public static final boolean ENABLED = Boolean.getBoolean("fiskcompat.autotest");
   public static final String MODE = System.getProperty("fiskcompat.autotest.mode", "suits");

   private AutoTest() {
   }

   public static String[] suits() {
      return System.getProperty("fiskcompat.autotest.suits", "sind:mark2,sind:mark3,sind:mark5,sind:mark7,sind:mark42,sind:mark43,sind:mark46,sind:mark50")
         .split(",");
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (ENABLED && event.getEntity() instanceof ServerPlayer player) {
         ServerLevel var10 = player.serverLevel();
         player.setGameMode(GameType.CREATIVE);
         player.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
         var10.setDayTime(6000L);
         ((BooleanValue)var10.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, var10.getServer());
         ((BooleanValue)var10.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, var10.getServer());
         double y = player.getY();
         player.teleportTo(var10, 0.5, y, -4.5, 0.0F, 0.0F);
         if (MODE.equals("fab")) {
            FabTest.setup(var10, player);
         } else if (!MODE.equals("gallery") && !MODE.equals("fparm")) {
            String[] suits = suits();
            equip(player, suits[0]);
            if (MODE.equals("sable")) {
               SableTest.build(var10, player);
            } else if (MODE.equals("spider") || MODE.equals("powers")) {
               SpiderTest.buildArena(var10, player);
            } else if (!MODE.equals("attacks") && !MODE.equals("issue")) {
               for (int i = 0; i < suits.length; i++) {
                  ArmorStand stand = (ArmorStand)EntityType.ARMOR_STAND.create(var10);
                  if (stand != null) {
                     double x = ((double)i - (double)(suits.length - 1) / 2.0) * 1.4 + 0.5;
                     stand.moveTo(x, y, 0.5, 180.0F, 0.0F);
                     equip(stand, suits[i]);
                     var10.addFreshEntity(stand);
                  }
               }
            } else {
               for (Entity old : var10.getEntities((Entity)null, player.getBoundingBox().inflate(64.0), e -> e instanceof ArmorStand || e instanceof IronGolem)) {
                  old.discard();
               }

               ArmorStand stand = (ArmorStand)EntityType.ARMOR_STAND.create(var10);
               if (stand != null) {
                  stand.moveTo(4.0, y, 1.5, 90.0F, 0.0F);
                  stand.setYHeadRot(90.0F);
                  equip(stand, suits[0]);
                  var10.addFreshEntity(stand);
               }

               IronGolem golem = (IronGolem)EntityType.IRON_GOLEM.create(var10);
               if (golem != null) {
                  golem.moveTo(0.5, y, 12.5, 180.0F, 0.0F);
                  golem.setNoAi(true);
                  var10.addFreshEntity(golem);
               }
            }
         } else {
            for (Entity old : var10.getEntities((Entity)null, player.getBoundingBox().inflate(64.0), e -> !(e instanceof ServerPlayer))) {
               old.discard();
            }

            var10.setWeatherParameters(6000, 0, false, false);
            if (MODE.equals("fparm")) {
               equip(player, suits()[0]);
            }
         }
      }
   }

   static void equip(LivingEntity e, String suit) {
      EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
      SuitItem[] items = ModItems.suitItems();

      for (int i = 0; i < 4; i++) {
         ItemStack s = items[i].create(suit.trim());
         e.setItemSlot(slots[i], s);
      }
   }
}
