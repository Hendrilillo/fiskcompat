package com.hendrilillo.fiskcompat.content.weapon;

import com.hendrilillo.fiskcompat.data.DataStore;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class Weapons {
   public static final String TONFA_STATE = "fiskheroes:tonfa_state";
   private static final String[] COOLDOWNS = new String[]{"SHIELD_THROW"};

   private Weapons() {
   }

   public static CompoundTag tag(ItemStack s) {
      CustomData d = (CustomData)s.get(DataComponents.CUSTOM_DATA);
      return d == null ? new CompoundTag() : d.copyTag();
   }

   public static boolean flag(ItemStack s, String key) {
      CustomData d = (CustomData)s.get(DataComponents.CUSTOM_DATA);
      return d != null && d.copyTag().getBoolean(key);
   }

   public static ItemStack setFlag(ItemStack s, String key, boolean value) {
      CompoundTag t = tag(s);
      if (value) {
         t.putBoolean(key, true);
      } else {
         t.remove(key);
      }

      if (t.isEmpty()) {
         s.remove(DataComponents.CUSTOM_DATA);
      } else {
         s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
      }

      return s;
   }

   public static boolean isDual(ItemStack s) {
      return !s.isEmpty() && s.getItem() instanceof Weapons.DualOptional && flag(s, "Dual");
   }

   public static ItemStack makeDual(ItemStack s) {
      setFlag(s, "Dual", true);
      int max = s.getItem().getDefaultInstance().getMaxDamage();
      if (max > 0) {
         s.set(DataComponents.MAX_DAMAGE, Math.round((float)max * 1.5F));
      }

      return s;
   }

   public static boolean isElectromagnetic(ItemStack s) {
      return flag(s, "Electromagnetic");
   }

   public static ItemStack visualOffhand(LivingEntity e) {
      ItemStack off = e.getOffhandItem();
      if (!off.isEmpty()) {
         return off;
      } else {
         ItemStack main = e.getMainHandItem();
         return isDual(main) ? main : off;
      }
   }

   public static boolean tonfaFlipped(Entity e, boolean left) {
      int v = DataStore.get(e, "fiskheroes:tonfa_state") instanceof Number n ? n.intValue() : 0;
      return (v & (left ? 2 : 1)) != 0;
   }

   public static void flipTonfa(Entity e, boolean left) {
      int v = DataStore.get(e, "fiskheroes:tonfa_state") instanceof Number n ? n.intValue() : 0;
      DataStore.set(e, "fiskheroes:tonfa_state", (byte)(v ^ (left ? 2 : 1)));
   }

   private static String cooldownVar(String name) {
      return "fiskcompat:cooldown_" + name.toLowerCase(Locale.ROOT);
   }

   private static String cooldownLen(String name) {
      return "fiskcompat:cooldown_len_" + name.toLowerCase(Locale.ROOT);
   }

   public static float cooldownProgress(LivingEntity e, String name) {
      return DataStore.get(e, cooldownVar(name)) instanceof Number n ? n.floatValue() : 0.0F;
   }

   public static boolean cooldownAvailable(LivingEntity e, String name) {
      return cooldownProgress(e, name) <= 0.0F;
   }

   public static void setCooldown(LivingEntity e, String name, int ticks) {
      if (ticks > 0) {
         DataStore.set(e, cooldownLen(name), ticks);
         DataStore.set(e, cooldownVar(name), 1.0F);
      }
   }

   @SubscribeEvent
   public static void tick(Post event) {
      if (event.getEntity() instanceof Player e && !e.level().isClientSide) {
         for (String name : COOLDOWNS) {
            float p = cooldownProgress(e, name);
            if (!(p <= 0.0F)) {
               int len = DataStore.get(e, cooldownLen(name)) instanceof Number n ? Math.max(1, n.intValue()) : 20;
               DataStore.set(e, cooldownVar(name), Math.max(0.0F, p - 1.0F / (float)len));
            }
         }

         return;
      }
   }

   public interface DualOptional {
   }
}
