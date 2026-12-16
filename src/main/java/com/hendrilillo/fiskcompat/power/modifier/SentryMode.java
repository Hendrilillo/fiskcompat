package com.hendrilillo.fiskcompat.power.modifier;

import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.entity.ModEntities;
import com.hendrilillo.fiskcompat.entity.SentryEntity;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SentryMode {
   public static final String TYPE = "fiskheroes:sentry_mode";
   public static final String KEY = "SENTRY_MODE";
   public static final String OPEN = "fiskheroes:suit_open";
   public static final String TIMER = "fiskheroes:suit_open_timer";
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final EntityMap<LivingEntity, Long> PUSHED = new EntityMap<>();

   private SentryMode() {
   }

   public static void keyPressed(LivingEntity p) {
      boolean var10000;
      label36: {
         if (DataStore.get(p, "fiskheroes:suit_open") instanceof Boolean b && b) {
            var10000 = true;
            break label36;
         }

         var10000 = false;
      }

      boolean open = var10000;
      int timer = DataStore.get(p, "fiskheroes:suit_open_timer") instanceof Number n ? n.intValue() : 0;
      if (DataStore.get(p, "fiskheroes:mask_open") instanceof Boolean b && b) {
         Sync.setLocal(p, "fiskheroes:mask_open", false);
      }

      if (!open && timer == 0) {
         set(p, true);
      } else if (open && timer == 5) {
         set(p, false);
      }
   }

   private static void set(LivingEntity p, boolean open) {
      Sync.setLocal(p, "fiskheroes:suit_open", open);
   }

   static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      int timer = (int)c.num("fiskheroes:suit_open_timer");
      boolean open = c.bool("fiskheroes:suit_open");
      if (c.num("fiskheroes:mask_open_timer") <= 0.0) {
         if (timer < 5 && open) {
            c.set("fiskheroes:suit_open_timer", (byte)(timer + 1));
         } else if (timer > 0 && !open) {
            c.set("fiskheroes:suit_open_timer", (byte)Math.max(0, timer - 1));
         }
      } else if (open && c.bool("fiskheroes:mask_open")) {
         c.set("fiskheroes:mask_open", false);
         c.setLocal("fiskheroes:mask_open", false);
      }

      if (timer == 5 && open && enabled && !(e instanceof SentryEntity)) {
         if (e instanceof Player p && !p.mayBuild()) {
            return;
         }

         if (!e.level().isClientSide) {
            eject(e);
         }

         long now = e.level().getGameTime();
         Long last = PUSHED.get(e);
         if (last == null || now - last > 20L) {
            PUSHED.put(e, now);
            float yaw = e.yBodyRot * (float) (Math.PI / 180.0);
            Vec3 back = new Vec3((double)Mth.sin(yaw) * 0.25, 0.0, (double)(-Mth.cos(yaw)) * 0.25);
            if (c.local || !(e instanceof Player)) {
               e.setDeltaMovement(back);
            }
         }
      }
   }

   private static void eject(LivingEntity e) {
      if (e.level() instanceof ServerLevel level) {
         SentryEntity s = (SentryEntity)((EntityType)ModEntities.SENTRY.get()).create(level);
         if (s != null) {
            String suitId = SuitItem.heroId(e.getItemBySlot(EquipmentSlot.CHEST));
            s.moveTo(e.getX(), e.getY(), e.getZ(), e.getYRot(), e.getXRot());
            s.yBodyRot = s.yBodyRotO = e.yBodyRot;
            s.yHeadRot = s.yHeadRotO = e.yHeadRot;
            s.setDeltaMovement(e.getDeltaMovement());
            s.exitTimer = 4;

            for (EquipmentSlot slot : ARMOR) {
               s.setItemSlot(slot, e.getItemBySlot(slot).copy());
               e.setItemSlot(slot, ItemStack.EMPTY);
            }

            boolean var10000;
            label33: {
               s.setOwner(e.getUUID());
               if (DataStore.get(e, "fiskheroes:flying") instanceof Boolean b && b) {
                  var10000 = true;
                  break label33;
               }

               var10000 = false;
            }

            boolean flying = var10000;
            DataStore.set(s, "fiskheroes:flying", flying || !e.onGround());
            DataStore.set(s, "fiskheroes:suit_open", true);
            DataStore.setNoInterp(s, "fiskheroes:suit_open_timer", (byte)5);
            level.addFreshEntity(s);
            Net.soundTrigger(e, suitId, "fiskheroes:sentry_mode", "EXIT");
         }
      }
   }
}
