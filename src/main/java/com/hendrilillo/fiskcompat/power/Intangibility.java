package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.StatusEffects;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Intangibility {
   public static final String TYPE = "fiskheroes:intangibility";
   public static final String VAR = "fiskheroes:intangible";
   public static final TagKey<Block> UNPHASABLE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("fiskcompat", "unphasable"));

   private Intangibility() {
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         boolean on = c.bool("fiskheroes:intangible");
         DataManagerApi.incr(e, "fiskheroes:intangibility_timer", 10.0, 10.0, on, !on);
         if (c.local && !m.isToggle()) {
            boolean key = c.keyPressed("INTANGIBILITY");
            if (key != on) {
               c.set("fiskheroes:intangible", key);
               c.setLocal("fiskheroes:intangible", key);
            }
         }

         if (on) {
            e.setAirSupply(Math.min(e.getMaxAirSupply(), e.getAirSupply() + 1));
         }
      }
   }

   public static boolean phasing(Entity e) {
      if (!(e instanceof LivingEntity l) || !(DataStore.get(e, "fiskheroes:intangible") instanceof Boolean b) || !b) {
         return false;
      }

      if (StatusEffects.has(e, "disable_phasing")) {
         return false;
      } else {
         ActiveHero hero = ActiveHero.of(l);
         return hero != null && hero.enabledModifier(JSEntity.of(l), "fiskheroes:intangibility") != null;
      }
   }

   private static ModifierEntry entry(LivingEntity e) {
      if (!(DataStore.get(e, "fiskheroes:intangible") instanceof Boolean b) || !b) {
         return null;
      }

      if (StatusEffects.has(e, "disable_phasing")) {
         return null;
      } else {
         ActiveHero hero = ActiveHero.of(e);
         return hero == null ? null : hero.enabledModifier(JSEntity.of(e), "fiskheroes:intangibility");
      }
   }

   public static boolean immune(LivingEntity e, DamageSource s) {
      ModifierEntry m = entry(e);
      if (m == null) {
         return false;
      } else if (s.is(DamageTypes.IN_WALL)) {
         return true;
      } else {
         return !m.bool("isAbsolute", false) ? false : isMelee(s) || s.is(DamageTypeTags.IS_PROJECTILE) || s.is(DamageTypeTags.IS_EXPLOSION);
      }
   }

   public static boolean cannotHit(LivingEntity attacker) {
      ModifierEntry m = entry(attacker);
      return m != null && m.bool("isAbsolute", false);
   }

   public static boolean isMelee(DamageSource s) {
      return s.getEntity() != null && s.getDirectEntity() == s.getEntity() && !s.is(DamageTypeTags.IS_PROJECTILE);
   }

   public static Vec3 collide(Entity e, Vec3 move) {
      if (move.lengthSqr() == 0.0) {
         return move;
      } else {
         AABB box = e.getBoundingBox();
         AABB area = box.expandTowards(move).inflate(1.0E-7);
         List<VoxelShape> shapes = new ArrayList<>();
         CollisionContext ctx = CollisionContext.of(e);

         for (BlockPos pos : BlockPos.betweenClosed(
            BlockPos.containing(area.minX, area.minY - 1.0, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ)
         )) {
            BlockState state = e.level().getBlockState(pos);
            if (state.is(UNPHASABLE)) {
               VoxelShape s = state.getCollisionShape(e.level(), pos, ctx);
               if (!s.isEmpty()) {
                  shapes.add(s.move((double)pos.getX(), (double)pos.getY(), (double)pos.getZ()));
               }
            }
         }

         if (e.level().getWorldBorder().isInsideCloseToBorder(e, area)) {
            shapes.add(e.level().getWorldBorder().getCollisionShape());
         }

         if (shapes.isEmpty()) {
            return move;
         } else {
            double x = move.x;
            double y = move.y;
            double z = move.z;
            if (y != 0.0) {
               y = Shapes.collide(Axis.Y, box, shapes, y);
               if (y != 0.0) {
                  box = box.move(0.0, y, 0.0);
               }
            }

            boolean zFirst = Math.abs(x) < Math.abs(z);
            if (zFirst && z != 0.0) {
               z = Shapes.collide(Axis.Z, box, shapes, z);
               if (z != 0.0) {
                  box = box.move(0.0, 0.0, z);
               }
            }

            if (x != 0.0) {
               x = Shapes.collide(Axis.X, box, shapes, x);
               if (!zFirst && x != 0.0) {
                  box = box.move(x, 0.0, 0.0);
               }
            }

            if (!zFirst && z != 0.0) {
               z = Shapes.collide(Axis.Z, box, shapes, z);
            }

            return new Vec3(x, y, z);
         }
      }
   }
}
