package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class Size {
   public static final String TYPE = "fiskheroes:size_manipulation";
   public static final String KEY = "SIZE_MANIPULATION";
   public static final String SCALE = "fiskheroes:scale";
   public static final String STATE = "fiskheroes:size_state";
   private static final ResourceLocation MOD = ResourceLocation.fromNamespaceAndPath("fiskcompat", "hero_scale");

   private Size() {
   }

   public static float scale(LivingEntity e) {
      if (DataStore.get(e, "fiskheroes:scale") instanceof Number n && n.floatValue() > 0.0F) {
         return n.floatValue();
      }

      return 1.0F;
   }

   private static int state(LivingEntity e) {
      return DataStore.get(e, "fiskheroes:size_state") instanceof Number n ? n.intValue() : 0;
   }

   public static float defaultScale(LivingEntity e, ActiveHero hero) {
      if (hero != null && hero.def.defaultScaleFunc != null) {
         try {
            if (hero.def.defaultScaleFunc.apply(JSEntity.of(e)) instanceof Number n && n.floatValue() > 0.0F) {
               return ShapeShift.defaultScale(e, n.floatValue());
            }

            return ShapeShift.defaultScale(e, 1.0F);
         } catch (Throwable var4) {
            return 1.0F;
         }
      } else {
         return 1.0F;
      }
   }

   private static boolean fits(LivingEntity e, float from, float to) {
      double w = (double)(e.getBbWidth() / from * to);
      double h = (double)(e.getBbHeight() / from * to);
      double dw = (w - (double)e.getBbWidth()) / 2.0;
      double dh = h - (double)e.getBbHeight();
      AABB box = e.getBoundingBox().inflate(Math.max(dw, 0.0), 0.0, Math.max(dw, 0.0)).expandTowards(0.0, Math.max(dh, 0.0), 0.0);
      return e.level().noCollision(e, box) || e.level().noCollision(e, box.move(0.0, -dh / 2.0, 0.0));
   }

   public static void heroTick(ModifierContext c) {
      LivingEntity e = c.entity;
      boolean has = false;

      for (ModifierEntry m : c.hero.modifiers) {
         if (m.type.equals("fiskheroes:size_manipulation") && c.hero.isModifierEnabled(c.js, m)) {
            has = true;
         }
      }

      if (!has && !e.level().isClientSide) {
         float def = defaultScale(e, c.hero);
         float cur = scale(e);
         if ((double)Math.abs(def - cur) > 1.0E-4 && fits(e, cur, def)) {
            DataStore.set(e, "fiskheroes:scale", def);
         }
      }

      apply(e, scale(e));
   }

   public static void apply(LivingEntity e, float scale) {
      AttributeInstance inst = e.getAttribute(Attributes.SCALE);
      if (inst != null) {
         double amount = (double)(scale - 1.0F);
         AttributeModifier cur = inst.getModifier(MOD);
         if (Math.abs(amount) < 1.0E-4) {
            if (cur != null) {
               inst.removeModifier(MOD);
            }
         } else {
            if (cur == null || Math.abs(cur.amount() - amount) > 1.0E-5) {
               inst.removeModifier(MOD);
               inst.addTransientModifier(new AttributeModifier(MOD, amount, Operation.ADD_VALUE));
            }
         }
      }
   }

   public static void remove(LivingEntity e) {
      AttributeInstance inst = e.getAttribute(Attributes.SCALE);
      if (inst != null) {
         inst.removeModifier(MOD);
      }
   }

   private static double healthScale(float scale) {
      return Math.pow((double)Math.max(scale, 1.0F), 0.3333333333333333);
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled && e instanceof Player p && !e.level().isClientSide) {
         float min = (float)m.num("minSize", 0.5);
         float max = (float)m.num("maxSize", 1.0);
         boolean instant = m.bool("isInstant", true);
         float inc = instant ? (max - min) / 7.0F : (max - min) / 60.0F;
         float scale = scale(e);
         int st = state(e);
         if (!instant && st <= 0) {
            inc *= 2.0F;
         }

         if (st > 0) {
            if (scale >= max) {
               setState(e, 0);
            } else if (fits(e, scale, scale + inc)) {
               float next = scale + inc;
               if ((double)Math.abs(max - next) < 1.0E-4) {
                  next = max;
               }

               p.setHealth((float)((double)p.getHealth() * (healthScale(next) / healthScale(scale))));
               DataStore.set(e, "fiskheroes:scale", next);
               scale = next;
            }
         } else if (st < 0) {
            if (scale > min) {
               float next = scale - inc;
               if ((double)Math.abs(min - next) < 1.0E-4) {
                  next = min;
               }

               p.setHealth((float)((double)p.getHealth() * (healthScale(next) / healthScale(scale))));
               DataStore.set(e, "fiskheroes:scale", next);
               scale = next;
            } else {
               setState(e, 0);
            }
         }

         float clamped = Mth.clamp(scale, min, max);
         if (clamped != scale) {
            DataStore.set(e, "fiskheroes:scale", clamped);
         }

         return;
      }
   }

   private static void setState(LivingEntity e, int s) {
      DataStore.set(e, "fiskheroes:size_state", (byte)s);
   }

   public static boolean scroll(Player p, int dir) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero == null) {
         return false;
      } else {
         JSEntity js = JSEntity.of(p);
         ModifierEntry m = null;

         for (ModifierEntry e : hero.modifiers) {
            if (e.type.equals("fiskheroes:size_manipulation") && hero.isModifierEnabled(js, e)) {
               m = e;
            }
         }

         if (m != null && hero.isKeyPressed(js, p, "SIZE_MANIPULATION", HeroTicker.localKeys.getAsInt())) {
            int prev = state(p);
            if (prev == dir) {
               return true;
            } else {
               float scale = scale(p);
               float max = (float)m.num("maxSize", 1.0);
               float min = (float)m.num("minSize", 0.5);
               if (m.bool("isInstant", true)) {
                  if (prev != 0) {
                     return true;
                  }

                  if (dir > 0 && !fits(p, scale, max)) {
                     return true;
                  }
               }

               if ((dir <= 0 || !(scale >= max)) && (dir >= 0 || !(scale <= min))) {
                  int now = Mth.clamp(prev + dir, -1, 1);
                  DataStore.set(p, "fiskheroes:size_state", (byte)now);
                  Sync.setLocal(p, "fiskheroes:size_state", (byte)now);
                  return true;
               } else {
                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   public static boolean dodges(LivingEntity e, DamageSource source) {
      if (e instanceof Player && !(source.getEntity() instanceof Player) && source.getEntity() != null && source.getDirectEntity() == source.getEntity()) {
         ActiveHero hero = ActiveHero.of(e);
         ModifierEntry m = hero == null ? null : hero.enabledModifier(JSEntity.of(e), "fiskheroes:size_manipulation");
         float scale = scale(e);
         return m != null && scale < 0.25F && (double)scale < m.num("maxSize", 1.0) && e.getRandom().nextInt(3) != 0;
      } else {
         return false;
      }
   }

   public static float damageDealt(LivingEntity attacker, float amount) {
      ActiveHero hero = ActiveHero.of(attacker);
      ModifierEntry m = hero == null ? null : hero.enabledModifier(JSEntity.of(attacker), "fiskheroes:size_manipulation");
      if (m == null) {
         return amount;
      } else {
         float scale = scale(attacker);
         return scale < 1.0F ? amount * (1.0F + (float)m.num("minSize", 0.5) / scale * 0.25F) : amount * scale;
      }
   }
}
