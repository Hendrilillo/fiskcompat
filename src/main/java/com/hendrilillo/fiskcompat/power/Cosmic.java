package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.entity.GravityWaveEntity;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.entity.TentacleEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.common.NeoForge;

public final class Cosmic {
   private static final ResourceLocation GRAVITY_MOD = ResourceLocation.fromNamespaceAndPath("fiskcompat", "gravity_wave");
   private static final Map<Entity, float[]> GRAVITY = new WeakHashMap<>();

   private Cosmic() {
   }

   public static void init() {
      NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
         if (e.getLevel() instanceof ServerLevel sl) {
            tickGravity(sl);
         }
      });
   }

   public static synchronized void setGravity(Entity e, float factor) {
      GRAVITY.put(e, new float[]{factor, 16.0F});
      apply(e, factor);
   }

   public static synchronized float gravity(Entity e) {
      float[] g = GRAVITY.get(e);
      return g == null ? 1.0F : g[0];
   }

   private static synchronized void tickGravity(ServerLevel level) {
      Iterator<Entry<Entity, float[]>> it = GRAVITY.entrySet().iterator();

      while (it.hasNext()) {
         Entry<Entity, float[]> en = it.next();
         Entity e = en.getKey();
         if (e.level() == level) {
            float[] g = en.getValue();
            if (!(--g[1] < 0.0F) && !e.isRemoved()) {
               if (!(e instanceof LivingEntity) && !e.isNoGravity()) {
                  double base = e instanceof ItemEntity ? 0.04 : 0.03;
                  e.setDeltaMovement(e.getDeltaMovement().add(0.0, -base * (double)(g[0] - 1.0F), 0.0));
                  e.hurtMarked = true;
               }

               if (g[0] < 0.0F && e.getDeltaMovement().y >= 0.0) {
                  e.fallDistance = 0.0F;
               }
            } else {
               apply(e, 1.0F);
               it.remove();
            }
         }
      }
   }

   private static void apply(Entity e, float factor) {
      if (e instanceof LivingEntity le) {
         AttributeInstance a = le.getAttribute(Attributes.GRAVITY);
         if (a != null) {
            a.removeModifier(GRAVITY_MOD);
            if (factor != 1.0F) {
               a.addTransientModifier(new AttributeModifier(GRAVITY_MOD, (double)(factor - 1.0F), Operation.ADD_MULTIPLIED_TOTAL));
            }
         }
      }
   }

   public static void gravityManipulation(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         boolean on = c.bool("fiskheroes:gravity_manip");
         if (!e.level().isClientSide && on && e.tickCount % 8 == 0) {
            float radius = (float)m.num("radius", 16.0);
            if (radius > 0.0F) {
               float range = (float)m.num("range", 24.0);
               HitResult hit = Attacks.raytrace(e, (double)range);
               float f = (float)c.num("fiskheroes:gravity_amount");
               float amount = 1.0F;
               if (f > 0.0F) {
                  amount = Mth.lerp(f, 1.0F, (float)m.num("maxGravity", 2.0));
               } else if (f < 0.0F) {
                  amount = Mth.lerp(-f, 1.0F, (float)m.num("minGravity", 1.0));
               }

               Vec3 at = hit.getLocation();
               Direction side = Direction.UP;
               if (hit instanceof EntityHitResult eh) {
                  at = new Vec3(at.x, eh.getEntity().getBoundingBox().minY, at.z);
               } else if (hit instanceof BlockHitResult bh && bh.getType() == Type.BLOCK) {
                  side = bh.getDirection();
                  if (side != Direction.UP) {
                     at = at.add((double)side.getStepX() * 0.1, (double)side.getStepY() * 0.1, (double)side.getStepZ() * 0.1);
                  }
               }

               e.level().addFreshEntity(GravityWaveEntity.create(e, at, side, radius, amount, m.bool("affectsUser", false)));
               Net.soundTrigger(e, m.type, "WAVE");
            }
         }

         if (c.local && !m.isToggle()) {
            boolean key = c.keyPressed("GRAVITY_MANIPULATION");
            if (key != on) {
               c.set("fiskheroes:gravity_manip", key);
               c.setLocal("fiskheroes:gravity_manip", key);
            }
         }
      }
   }

   public static boolean scrollGravity(Player p, int dir) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero == null) {
         return false;
      } else {
         JSEntity js = JSEntity.of(p);
         ModifierEntry m = hero.enabledModifier(js, "fiskheroes:gravity_manipulation");
         if (m != null && hero.isKeyPressed(js, p, "GRAVITY_MANIPULATION", HeroTicker.localKeys.getAsInt())) {
            float f = DataStore.get(p, "fiskheroes:gravity_amount") instanceof Number n ? n.floatValue() : 0.0F;
            float now = Mth.clamp(f + (float)dir / 3.0F, -1.0F, 1.0F);
            DataStore.set(p, "fiskheroes:gravity_amount", now);
            Sync.setLocal(p, "fiskheroes:gravity_amount", now);
            Net.clientSound(p, m.type, "SWITCH");
            return true;
         } else {
            return false;
         }
      }
   }

   private static boolean canGrab(ModifierEntry m, Entity t) {
      if (!(t instanceof HangingEntity) && !(t instanceof TentacleEntity)) {
         if (t instanceof AbstractArrow a && a.getDeltaMovement().lengthSqr() < 1.0E-6) {
            return false;
         }

         if (t instanceof Player p && p.isSpectator()) {
            return false;
         }

         JsonObject g = m.obj("canGrab");
         boolean mobs = flag(g, "mobs");
         boolean items = flag(g, "items");
         boolean projectiles = flag(g, "projectiles");
         boolean inanimates = flag(g, "inanimates");
         if (t instanceof LivingEntity) {
            return mobs;
         } else if (t instanceof ItemEntity) {
            return items;
         } else {
            return t instanceof Projectile ? projectiles : inanimates;
         }
      } else {
         return false;
      }
   }

   private static boolean flag(JsonObject o, String k) {
      return o == null || !o.has(k) || o.get(k).getAsBoolean();
   }

   private static boolean perm(ModifierEntry m, String k) {
      return flag(m.obj("telekinesis"), k);
   }

   private static float scale(LivingEntity e) {
      return DataStore.get(e, "fiskheroes:scale") instanceof Number n ? n.floatValue() : 1.0F;
   }

   public static Entity grabbed(LivingEntity e) {
      int id = DataStore.get(e, "fiskheroes:grab_id") instanceof Number n ? n.intValue() : -1;
      return id < 0 ? null : e.level().getEntity(id);
   }

   public static void telekinesis(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (!enabled) {
         if (!e.level().isClientSide && grabbed(e) != null) {
            c.set("fiskheroes:grab_id", -1);
         }
      } else {
         boolean on = c.bool("fiskheroes:telekinesis");
         float scale = scale(e);
         float range = (float)m.num("range", 10.0) * scale;
         if (on) {
            Entity grabbed = grabbed(e);
            if (grabbed != null && (grabbed.isRemoved() || !grabbed.isAlive() && grabbed instanceof LivingEntity)) {
               grabbed = null;
            }

            if (grabbed != null) {
               if (!e.level().isClientSide) {
                  hold(e, m, grabbed, range, scale);
               } else {
                  PowerHooks.telekinesisParticles(e, grabbed);
               }
            } else if (!e.level().isClientSide) {
               Entity target = pick(e, m, range);
               int id = -1;
               if (target != null) {
                  id = target.getId();
                  c.set("fiskheroes:grab_distance", Math.max(e.distanceTo(target) - 2.0F, 0.0F) / range);
                  DataStore.set(target, "fiskheroes:grabbed_by", e.getId());
               }

               if (id != (int)c.num("fiskheroes:grab_id")) {
                  c.set("fiskheroes:grab_id", id);
               }
            }
         } else if (!e.level().isClientSide && c.num("fiskheroes:grab_id") >= 0.0) {
            Entity g = grabbed(e);
            if (g != null) {
               DataStore.set(g, "fiskheroes:grabbed_by", -1);
            }

            c.set("fiskheroes:grab_id", -1);
         }

         if (c.local) {
            boolean key = c.keyPressed("TELEKINESIS");
            if (key != on) {
               c.set("fiskheroes:telekinesis", key);
               c.setLocal("fiskheroes:telekinesis", key);
            }
         }
      }
   }

   private static void hold(LivingEntity e, ModifierEntry m, Entity grabbed, float range, float scale) {
      float dist = (float)(DataStore.get(e, "fiskheroes:grab_distance") instanceof Number n ? n.doubleValue() : 0.0);
      double d = (double)Mth.lerp(dist * scale, 2.0F * scale, range);
      Vec3 target = e.getEyePosition().add(e.getViewVector(1.0F).scale(d));
      Vec3 center = grabbed.getBoundingBox().getCenter();
      Vec3 v = grabbed.getDeltaMovement().scale(0.2).add(target.subtract(center).scale(0.2));
      grabbed.setDeltaMovement(v);
      grabbed.hurtMarked = true;
      if (e.isShiftKeyDown()) {
         crush(e, m, grabbed);
      }

      grabbed.fallDistance = 0.0F;
   }

   private static void crush(LivingEntity e, ModifierEntry m, Entity g) {
      RandomSource rand = e.getRandom();
      if (perm(m, "crushThrowables") && g instanceof ThrowableProjectile tp) {
         if (tp instanceof ThrowableItemProjectile || tp instanceof PowerProjectile) {
            g.discard();
         }
      } else if (perm(m, "explodeCreepers") && g instanceof Creeper creeper) {
         g.setDeltaMovement(g.getDeltaMovement().add((rand.nextDouble() - 0.5) * 0.7, (rand.nextDouble() - 0.5) * 0.7, (rand.nextDouble() - 0.5) * 0.7));
         if (rand.nextFloat() < 0.1F) {
            creeper.ignite();
         }
      } else if (perm(m, "squeezeChickens") && g instanceof Chicken chicken) {
         g.setDeltaMovement(g.getDeltaMovement().add((rand.nextDouble() - 0.5) * 0.2, (rand.nextDouble() - 0.5) * 0.2, (rand.nextDouble() - 0.5) * 0.2));
         if ((chicken.eggTime -= 400) <= 0) {
            chicken.hurt(e.damageSources().inWall(), 1.0F);
         }
      } else if (perm(m, "crushMelons") && g instanceof ItemEntity item) {
         ItemStack stack = item.getItem();
         if (stack.is(Items.MELON)) {
            for (int i = 0; i < stack.getCount(); i++) {
               ItemEntity slices = new ItemEntity(
                  e.level(),
                  g.getX() + (double)rand.nextFloat() * 1.6 - 0.8,
                  g.getY() + (double)rand.nextFloat() * 1.6 - 0.8,
                  g.getZ() + (double)rand.nextFloat() * 0.8 + 0.1,
                  new ItemStack(Items.MELON_SLICE, 9)
               );
               slices.setDeltaMovement(rand.nextGaussian() * 0.05, rand.nextGaussian() * 0.05 + 0.2, rand.nextGaussian() * 0.05);
               e.level().addFreshEntity(slices);
            }

            g.discard();
         }
      } else if (perm(m, "destroyInanimates") && !(g instanceof LivingEntity) && !(g instanceof ItemEntity)) {
         g.hurt(e.damageSources().inWall(), 1.0F);
      }
   }

   private static Entity pick(LivingEntity e, ModifierEntry m, float range) {
      Vec3 src = e.getEyePosition();
      Vec3 look = e.getViewVector(1.0F);
      Vec3 dest = src.add(look.scale((double)range));
      HitResult block = Sable.clip(e.level(), new ClipContext(src, dest, Block.COLLIDER, Fluid.NONE, e));
      double length = block.getType() == Type.MISS ? (double)range : block.getLocation().distanceTo(src);
      Entity best = null;
      double bestDist = length;

      for (Entity t : e.level().getEntities(e, e.getBoundingBox().expandTowards(look.scale((double)range)).inflate(1.0))) {
         if (canGrab(m, t) && t != e.getVehicle()) {
            AABB box = t.getBoundingBox().inflate(0.2);
            if (box.contains(src)) {
               return t;
            }

            Optional<Vec3> clip = box.clip(src, dest);
            if (clip.isPresent()) {
               double d = src.distanceTo(clip.get());
               if (d < bestDist) {
                  bestDist = d;
                  best = t;
               }
            }
         }
      }

      return best;
   }

   public static boolean scrollTelekinesis(Player p, int dir) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero != null && DataStore.get(p, "fiskheroes:telekinesis") instanceof Boolean b && b) {
         ModifierEntry m = hero.enabledModifier(JSEntity.of(p), "fiskheroes:telekinesis");
         if (m == null) {
            return false;
         } else {
            float f = DataStore.get(p, "fiskheroes:grab_distance") instanceof Number n ? n.floatValue() : 0.0F;
            float now = Mth.clamp(f + (float)dir / (float)m.num("range", 10.0) * 2.0F, 0.0F, 1.0F);
            DataStore.set(p, "fiskheroes:grab_distance", now);
            Sync.setLocal(p, "fiskheroes:grab_distance", now);
            return true;
         }
      } else {
         return false;
      }
   }
}
