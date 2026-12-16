package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroAttributes;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Gliding {
   public static final String TYPE = "fiskheroes:gliding";
   public static final String VAR = "fiskheroes:gliding";
   private static final EntityMap<LivingEntity, int[]> TOGGLE = new EntityMap<>();

   private Gliding() {
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      boolean gliding = c.bool("fiskheroes:gliding");
      if (enabled && c.local) {
         boolean powered = m.bool("isPowered", false);
         int[] t = TOGGLE.computeIfAbsent(e, k -> new int[2]);
         if (t[0] > 0) {
            t[0]--;
         }

         boolean jump = (c.keys & 128) != 0;
         if (shouldDisable(e, powered)) {
            if (gliding) {
               c.setLocal("fiskheroes:gliding", false);
            }
         } else if (jump && t[1] == 0) {
            if (t[0] > 0 || !gliding && (e.getDeltaMovement().y < 0.0 || e.isInWater()) && m.bool("canJumpActivate", true)) {
               c.setLocal("fiskheroes:gliding", !gliding);
            }

            if (t[0] == 0) {
               t[0] = 7;
            }
         }

         t[1] = jump ? 1 : 0;
         if (gliding && powered && e instanceof Player p) {
            p.setSprinting(p.zza > 0.0F);
         }
      }

      gliding = c.bool("fiskheroes:gliding");
      if (!enabled && gliding && !e.level().isClientSide) {
         c.set("fiskheroes:gliding", false);
      }

      DataManagerApi.incr(e, "fiskheroes:jetpacking_timer", 2.0, 2.0, gliding && e.isSprinting(), !gliding || !e.isSprinting());
      DataManagerApi.incr(e, "fiskheroes:wing_animation_timer", 6.0, 6.0, gliding, !gliding);
      DataManagerApi.incr(e, "fiskheroes:gliding_timer", 10.0, 6.0, gliding, !gliding);
      if (!e.level().isClientSide && gliding) {
         collideEntities(c, m);
      }
   }

   private static boolean shouldDisable(LivingEntity e, boolean powered) {
      if (e instanceof Player p && p.getAbilities().flying) {
         return true;
      }

      return e.onGround() || e.isShiftKeyDown() || e.isPassenger() || !powered && e.isInWater();
   }

   private static float prop(ModifierEntry m, String name, float def) {
      JsonObject g = m == null ? null : m.obj("gliding");
      return g != null && g.has(name) ? g.get(name).getAsFloat() : def;
   }

   public static boolean travel(LivingEntity e, Vec3 input) {
      if (!(DataStore.get(e, "fiskheroes:gliding") instanceof Boolean b) || !b || e.isInLava()) {
         return false;
      }

      if (!e.isControlledByLocalInstance()) {
         e.calculateEntityAnimation(false);
         return true;
      } else {
         ActiveHero hero = ActiveHero.of(e);
         ModifierEntry m = hero == null ? null : hero.enabledModifier(JSEntity.of(e), "fiskheroes:gliding");
         boolean powered = m != null && m.bool("isPowered", false);
         float speed = prop(m, "speed", 1.0F);
         float lift = prop(m, "lift", 1.0F);
         float gravity = prop(m, "gravity", 1.0F);
         float stall = prop(m, "stall", 0.0F);
         Vec3 v = e.getDeltaMovement();
         double mx = v.x;
         double my = v.y;
         double mz = v.z;
         double prevMY = my;
         Vec3 look = e.getLookAngle();
         float pitch = e.getXRot() * 0.01745329F;
         float cosPitch = Mth.cos(pitch);
         if (powered && e.isSprinting() && m != null) {
            double d = 0.98;
            double d1 = m.num("boostSpeed", 0.0);
            if (pitch < 0.0F) {
               d1 += (double)(1.0F - cosPitch) * 0.1;
            }

            mx = mx * d + look.x * d1;
            my = my * d + look.y * d1;
            mz = mz * d + look.z * d1;
         }

         double vel = Math.sqrt(mx * mx + mz * mz);
         if (stall > 0.0F) {
            double v0 = Math.min(vel / 2.0, 1.0);
            lift = (float)((double)lift * (1.0 - (1.0 - v0) * (double)stall));
            gravity = (float)((double)gravity * ((double)stall * (1.0 - v0) + 1.0));
         }

         if (prevMY > -0.5 * (double)gravity) {
            e.fallDistance = 0.0F;
         }

         my -= 0.08 - (double)(cosPitch * cosPitch) * (0.08 - 0.02 * (double)gravity);
         if (cosPitch > 0.0F) {
            if (my < 0.0) {
               double d = my * -0.1 * (double)cosPitch;
               my += d * (double)cosPitch;
               mx += look.x * d;
               mz += look.z * d;
            }

            if (pitch < 0.0F) {
               double d = vel * (double)Mth.sin(pitch) * 0.04 * (double)lift;
               my -= d * 3.2;
               mx += look.x * d / (double)cosPitch * (double)speed;
               mz += look.z * d / (double)cosPitch * (double)speed;
            }

            mx += (look.x / (double)cosPitch * vel - mx) * 0.1 * (double)speed;
            mz += (look.z / (double)cosPitch * vel - mz) * 0.1 * (double)speed;
         }

         mx *= 0.99;
         my *= 0.98;
         mz *= 0.99;
         e.setDeltaMovement(mx, my, mz);
         e.move(MoverType.SELF, e.getDeltaMovement());
         collideBlocks(e, m, vel);
         e.calculateEntityAnimation(false);
         return true;
      }
   }

   private static void collideBlocks(LivingEntity e, ModifierEntry m, double vel) {
      if (e.horizontalCollision && !e.noPhysics) {
         JsonObject blocks = collision(m, "blocks");
         boolean damage = blocks == null || !blocks.has("takeDamage") || blocks.get("takeDamage").getAsBoolean();
         boolean stop = blocks == null || !blocks.has("stopFlying") || blocks.get("stopFlying").getAsBoolean();
         Vec3 now = e.getDeltaMovement();
         double newVel = now.length();
         float f = (float)((vel - newVel) * 10.0 - 3.0);
         if (!(f <= 0.0F)) {
            if (stop) {
               DataStore.set(e, "fiskheroes:gliding", false);
               Sync.setLocal(e, "fiskheroes:gliding", false);
            }

            if (e.level().isClientSide) {
               PacketDistributor.sendToServer(new Net.Fire(damage ? 4 : 5), new CustomPacketPayload[0]);
            } else {
               wallImpact(e, damage ? f : 0.0F);
            }
         }
      }
   }

   private static JsonObject collision(ModifierEntry m, String what) {
      JsonObject c = m == null ? null : m.obj("collision");
      return c != null && c.has(what) && c.get(what).isJsonObject() ? c.getAsJsonObject(what) : null;
   }

   public static void wallImpact(LivingEntity e, float damageHint) {
      double vel = ServerMotion.velocity(e).length();
      float f = damageHint > 0.0F ? (float)Math.max(vel * 10.0 - 3.0, 1.0) : 0.0F;
      if (f > 0.0F) {
         e.playSound(f > 4.0F ? SoundEvents.PLAYER_BIG_FALL : SoundEvents.PLAYER_SMALL_FALL, 1.0F, 1.0F);
         e.hurt(e.damageSources().flyIntoWall(), f);
      }

      Net.soundTrigger(e, "fiskheroes:gliding", "IMPACT_BLOCK");
   }

   private static void collideEntities(ModifierContext c, ModifierEntry m) {
      LivingEntity e = c.entity;
      if (!e.noPhysics) {
         JsonObject ents = collision(m, "entities");
         boolean damage = ents == null || !ents.has("dealDamage") || ents.get("dealDamage").getAsBoolean();
         boolean stop = ents == null || !ents.has("stopFlying") || ents.get("stopFlying").getAsBoolean();
         if (damage) {
            Vec3 motion = ServerMotion.velocity(e);
            float dmg = (float)motion.length() * 5.0F - 2.0F;
            if (!(dmg <= 0.0F)) {
               dmg = (float)HeroAttributes.impactDamage(e, c.hero, c.js, (double)dmg);
               float knockback = (float)m.num("knockback", 0.75);
               AABB box = e.getBoundingBox().inflate((double)e.getBbWidth(), 0.0, (double)e.getBbWidth());
               boolean hit = false;

               for (LivingEntity t : e.level().getEntitiesOfClass(LivingEntity.class, box, tx -> tx != e && tx.isAlive() && !tx.isSpectator())) {
                  DamageSource src = e instanceof Player p ? e.damageSources().playerAttack(p) : e.damageSources().mobAttack(e);
                  if (t.hurt(src, dmg)) {
                     if (knockback > 0.0F) {
                        t.setDeltaMovement(
                           t.getDeltaMovement().add(motion.x * (double)knockback, motion.y * (double)knockback + 0.1, motion.z * (double)knockback)
                        );
                        t.hurtMarked = true;
                     }

                     hit = true;
                  }
               }

               if (hit) {
                  e.fallDistance = 0.0F;
                  if (stop) {
                     c.set("fiskheroes:gliding", false);
                  }

                  Net.soundTrigger(e, "fiskheroes:gliding", "IMPACT_ENTITY");
               }
            }
         }
      }
   }
}
