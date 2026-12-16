package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.compat.Sable;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class BeamCast {
   private BeamCast() {
   }

   public static BeamCast.Hit cast(Level level, Entity shooter, Vec3 from, Vec3 dir, double range, double radius) {
      Vec3 to = from.add(dir.scale(range));
      BlockHitResult block = Sable.clip(
         level, new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, shooter == null ? CollisionContext.empty() : CollisionContext.of(shooter))
      );
      Vec3 end = block.getType() == Type.MISS ? to : block.getLocation();
      Entity best = null;
      double bestDist = from.distanceToSqr(end);
      Vec3 bestPoint = end;
      double r = Math.max(0.0, radius);
      AABB area = new AABB(from, end).inflate(r + 1.0);

      for (Entity e : level.getEntities(shooter, area, ex -> ex.isPickable() && !ex.isSpectator() && (shooter == null || ex != shooter.getVehicle()))) {
         AABB box = e.getBoundingBox().inflate(r + (double)e.getPickRadius());
         Optional<Vec3> hit = box.contains(from) ? Optional.of(from) : box.clip(from, end);
         if (!hit.isEmpty()) {
            double d = from.distanceToSqr(hit.get());
            if (d < bestDist) {
               bestDist = d;
               best = e;
               bestPoint = hit.get();
            }
         }
      }

      return best != null ? new BeamCast.Hit(bestPoint, best, null) : new BeamCast.Hit(end, null, block.getType() == Type.MISS ? null : block);
   }

   public static BeamCast.Hit fromEyes(LivingEntity shooter, double range, double radius, float partialTicks) {
      return cast(shooter.level(), shooter, shooter.getEyePosition(partialTicks), shooter.getViewVector(partialTicks), range, radius);
   }

   public static record Hit(Vec3 end, Entity entity, BlockHitResult block) {
      public double distance(Vec3 from) {
         return this.end.distanceTo(from);
      }
   }
}
