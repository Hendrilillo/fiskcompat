package com.hendrilillo.fiskcompat.hero;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.StatusEffects;
import com.hendrilillo.fiskcompat.fab.Fab;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.power.JSModifier;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.PowerRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class ActiveHero {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final Set<String> REPORTED = new HashSet<>();
   public final HeroDefinition def;
   public final String suitId;
   public final List<ModifierEntry> modifiers;
   private static final Map<String, ActiveHero> CACHE = new ConcurrentHashMap<>();

   private ActiveHero(HeroDefinition def, String suitId) {
      this.def = def;
      this.suitId = suitId;
      List<ModifierEntry> mods = new ArrayList<>();

      for (String p : def.powers()) {
         PowerRegistry.Power power = PowerRegistry.get(p);
         if (power != null) {
            mods.addAll(power.modifiers());
         }
      }

      this.modifiers = mods;
   }

   public static void clearCache() {
      CACHE.clear();
   }

   public static ActiveHero of(LivingEntity e) {
      String suitId = SuitItem.heroId(e.getItemBySlot(EquipmentSlot.CHEST));
      if (suitId == null) {
         suitId = SuitItem.heroId(e.getItemBySlot(EquipmentSlot.HEAD));
         if (suitId == null) {
            return null;
         }
      }

      String base = SuitItem.baseHeroId(suitId);
      HeroDefinition def = HeroRegistry.get(base);
      if (def == null) {
         return null;
      } else {
         for (int i = 0; i < 4; i++) {
            if (def.piece(i) != null) {
               String worn = SuitItem.heroId(e.getItemBySlot(SLOTS[i]));
               if (worn == null || !base.equals(SuitItem.baseHeroId(worn))) {
                  return null;
               }

               if (e instanceof Player p && !Fab.canUse(p, e.getItemBySlot(SLOTS[i]))) {
                  return null;
               }
            }
         }

         return CACHE.computeIfAbsent(suitId, id -> new ActiveHero(def, id));
      }
   }

   public static ActiveHero forSuit(String suitId) {
      if (suitId == null) {
         return null;
      } else {
         HeroDefinition def = HeroRegistry.get(SuitItem.baseHeroId(suitId));
         return def == null ? null : CACHE.computeIfAbsent(suitId, id -> new ActiveHero(def, id));
      }
   }

   private static void report(String what, Throwable t) {
      if (REPORTED.add(what)) {
         FiskCompat.LOGGER.error("[FiskCompat] Error en {}: {}", what, t.getMessage());
         com.hendrilillo.fiskcompat.js.ScriptGuard.learn(what, t);
      }
   }

   private static boolean truthy(Object o) {
      if (o instanceof Boolean b) {
         return b;
      } else {
         return o instanceof Number n ? n.doubleValue() != 0.0 : o != null;
      }
   }

   public boolean isModifierEnabled(JSEntity e, ModifierEntry m) {
      if (this.def.modifierEnabledFunc == null) {
         return true;
      } else {
         try {
            return truthy(this.def.modifierEnabledFunc.apply(e, new JSModifier(m)));
         } catch (Throwable var4) {
            report(this.def.id() + " isModifierEnabled", var4);
            return true;
         }
      }
   }

   public boolean isKeyBindEnabled(JSEntity e, String key) {
      if (this.def.keyBindEnabledFunc == null) {
         return true;
      } else {
         try {
            return truthy(this.def.keyBindEnabledFunc.apply(e, key));
         } catch (Throwable var4) {
            report(this.def.id() + " isKeyBindEnabled", var4);
            return true;
         }
      }
   }

   public boolean hasProperty(JSEntity e, String property) {
      if (this.def.hasPropertyFunc == null) {
         return false;
      } else {
         try {
            return truthy(this.def.hasPropertyFunc.apply(e, property));
         } catch (Throwable var4) {
            report(this.def.id() + " hasProperty", var4);
            return false;
         }
      }
   }

   public void tick(JSEntity e, Object manager) {
      if (this.def.tickHandler != null) {
         try {
            this.def.tickHandler.apply(e, manager);
         } catch (Throwable var4) {
            report(this.def.id() + " tickHandler", var4);
         }
      }
   }

   public boolean isKeyPressed(JSEntity e, LivingEntity mc, String key, int held) {
      if (key == null) {
         return false;
      } else {
         HeroDefinition.KeyBind kb = this.def.keyBinds().get(key);
         if (kb == null) {
            return false;
         } else {
            int bit = KeyState.slotBit(kb.slot());
            return mc != null && StatusEffects.has(mc, "tutridium") ? false : bit != 0 && (held & bit) != 0 && this.isKeyBindEnabled(e, key);
         }
      }
   }

   public boolean usesAttackKey(JSEntity e) {
      return !this.keysInSlot(e, -1).isEmpty();
   }

   public ModifierEntry enabledModifier(JSEntity e, String type) {
      for (ModifierEntry m : this.modifiers) {
         if (m.type.equals(type) && this.isModifierEnabled(e, m)) {
            return m;
         }
      }

      return null;
   }

   public boolean hasModifier(String type) {
      for (ModifierEntry m : this.modifiers) {
         if (m.type.equals(type)) {
            return true;
         }
      }

      return false;
   }

   public boolean funcBoolean(JSEntity e, String name, boolean def) {
      Object f = this.def.functions.get(name);
      if (f == null) {
         return def;
      } else {
         try {
            if (f instanceof JSObject o && o.isFunction()) {
               return truthy(o.call(null, new Object[]{e}));
            }

            return truthy(f);
         } catch (Throwable var6) {
            report(this.def.id() + " " + name, var6);
            return def;
         }
      }
   }

   public boolean hasPermission(JSEntity e, String permission) {
      if (this.def.hasPermissionFunc == null) {
         return false;
      } else {
         try {
            return truthy(this.def.hasPermissionFunc.apply(e, permission));
         } catch (Throwable var4) {
            report(this.def.id() + " hasPermission", var4);
            return false;
         }
      }
   }

   public static boolean hasPermission(LivingEntity e, String permission) {
      ActiveHero h = of(e);
      return h != null && h.hasPermission(JSEntity.of(e), permission);
   }

   public List<String> keysInSlot(JSEntity e, int slot) {
      List<String> out = new ArrayList<>();

      for (HeroDefinition.KeyBind kb : this.def.keyBinds().values()) {
         if (kb.slot() == slot && this.isKeyBindEnabled(e, kb.key())) {
            out.add(kb.key());
         }
      }

      return out;
   }
}
