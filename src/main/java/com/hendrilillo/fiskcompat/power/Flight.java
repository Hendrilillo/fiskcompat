package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Flight {
   public static final String HOVERING = "fiskheroes:hovering";
   public static final String JETPACKING = "fiskheroes:jetpacking";
   private static final EntityMap<LivingEntity, Boolean> PREV_GROUND = new EntityMap<>();

   private Flight() {
   }

   private static boolean hovering(LivingEntity e) {
      if (DataStore.get(e, "fiskheroes:hovering") instanceof Boolean b && b) {
         return true;
      }

      return false;
   }

   private static float scale(LivingEntity e) {
      if (DataStore.get(e, "fiskheroes:scale") instanceof Number n && n.floatValue() > 0.0F) {
         return n.floatValue();
      }

      return 1.0F;
   }

   private static boolean creativeFlying(LivingEntity e) {
      if (e instanceof Player p && p.getAbilities().flying) {
         return true;
      }

      return false;
   }

   private static void addY(LivingEntity e, double dy) {
      Vec3 v = e.getDeltaMovement();
      e.setDeltaMovement(v.x, v.y + dy, v.z);
   }

   private static void setY(LivingEntity e, double y) {
      Vec3 v = e.getDeltaMovement();
      e.setDeltaMovement(v.x, y, v.z);
   }

   public static void flight(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         boolean prevGround = PREV_GROUND.getOrDefault(e, true);
         PREV_GROUND.put(e, e.onGround());
         boolean air = !e.onGround() && !creativeFlying(e);
         if (air) {
            if (e.level().isClientSide && prevGround) {
               Flight.Net2.sound(e, m, "TAKEOFF");
            }

            boolean hovering = hovering(e);
            if (!e.isInWater()) {
               Vec3 v = e.getDeltaMovement();
               if (hovering) {
                  float scale = scale(e);
                  float f = Math.max(scale, 1.0F);
                  if (v.y < (double)(-0.125F * f)) {
                     addY(e, (double)(0.125F * f));
                  } else if (v.y > (double)(0.05F * f)) {
                     addY(e, (double)(-0.05F * f));
                  } else {
                     if (scale < 1.0F) {
                        scale = (1.0F - scale) / 2.0F;
                     }

                     setY(e, (double)(Mth.sin((float)e.tickCount / 15.0F) * 0.025F * scale));
                  }
               } else if (v.y < 0.0) {
                  addY(e, 0.07);
               }
            }

            if (c.local) {
               float f = (float)m.num("speed", 0.1) / 0.1F;
               if (hovering) {
                  f *= 0.2F;
               }

               if (SuperSpeed.speeding(e)) {
                  f *= (float)SuperSpeed.speed(e) * 1.1F;
               }

               if (e.isSprinting()) {
                  f *= 1.2F;
               }

               if (e instanceof Player p) {
                  e.moveRelative(0.075F * f, new Vec3((double)p.xxa, 0.0, (double)p.zza));
               }

               f = 1.0F + (f - 1.0F) / 3.0F;
               if ((c.keys & 128) != 0) {
                  addY(e, (double)((hovering ? 0.2F : 0.125F) * f));
               }

               if (e.isShiftKeyDown()) {
                  addY(e, (double)(-(hovering ? 0.125F : 0.075F) * f));
               }
            }
         } else if (e.level().isClientSide && e.onGround() && !prevGround) {
            Flight.Net2.sound(e, m, "LAND");
         }

         e.fallDistance = 0.0F;
      }
   }

   public static void hover(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled && c.local && !m.isToggle()) {
         boolean key = c.keyPressed("HOVER");
         if (key != hovering(c.entity)) {
            c.set("fiskheroes:hovering", key);
            c.setLocal("fiskheroes:hovering", key);
         }
      }

      if (!enabled && hovering(c.entity) && !c.hero.hasModifier("fiskheroes:propelled_flight")) {
         c.set("fiskheroes:hovering", false);
         c.setLocal("fiskheroes:hovering", false);
      }
   }

   public static void propelled(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         if (c.local) {
            boolean jet;
            boolean var10001;
            label48: {
               jet = (c.keys & 128) != 0 && !creativeFlying(e);
               if (DataStore.get(e, "fiskheroes:jetpacking") instanceof Boolean b && b) {
                  var10001 = true;
                  break label48;
               }

               var10001 = false;
            }

            if (jet != var10001) {
               c.set("fiskheroes:jetpacking", jet);
               c.setLocal("fiskheroes:jetpacking", jet);
            }
         }

         if (applyMotion(c, e) || e.getDeltaMovement().y >= 0.0) {
            e.fallDistance = 0.0F;
         }
      }

      boolean on = DataStore.get(e, "fiskheroes:jetpacking") instanceof Boolean b && b || hovering(e);
      DataManagerApi.incr(e, "fiskheroes:jetpacking_timer", 2.0, 2.0, on, !on);
   }

   private static boolean applyMotion(ModifierContext c, LivingEntity e) {
      if (hovering(e)) {
         float scale = scale(e);
         float f = Math.max(scale, 1.0F);
         Vec3 v = e.getDeltaMovement();
         if (v.y < (double)(-0.15F * f)) {
            addY(e, (double)(0.15F * f));
         } else if (v.y > (double)(0.05F * f)) {
            addY(e, (double)(-0.05F * f));
         } else {
            if (scale < 1.0F) {
               scale = (1.0F - scale) / 2.0F;
            }

            setY(e, (double)(Mth.sin((float)e.tickCount / 10.0F) * 0.025F * scale));
         }

         return true;
      } else {
         if (DataStore.get(e, "fiskheroes:jetpacking") instanceof Boolean b && b) {
            addY(e, e.getDeltaMovement().y < 0.0 ? 0.18 : 0.12);
            if (c.local && e instanceof Player p) {
               e.moveRelative(0.15F, new Vec3((double)p.xxa, 0.0, (double)p.zza));
            }

            return true;
         }

         return false;
      }
   }

   static final class Net2 {
      Net2() {
      }

      static void sound(LivingEntity e, ModifierEntry m, String trigger) {
         if (e.level().isClientSide) {
            Net.clientSound(e, m.type, trigger);
         }
      }
   }
}
