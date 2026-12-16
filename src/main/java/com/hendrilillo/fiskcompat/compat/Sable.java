package com.hendrilillo.fiskcompat.compat;

import com.hendrilillo.fiskcompat.FiskCompat;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.fml.ModList;
import org.joml.Quaternionf;

public final class Sable {
   private static final Sable.Impl IMPL = load();

   private Sable() {
   }

   private static Sable.Impl load() {
      if (!ModList.get().isLoaded("sable")) {
         return null;
      } else {
         try {
            Sable.Impl impl = (Sable.Impl)Class.forName("com.hendrilillo.fiskcompat.compat.sable.SableImpl").getDeclaredConstructor().newInstance();
            FiskCompat.LOGGER.info("Compatibilidad con Sable activada");
            return impl;
         } catch (Throwable var1) {
            FiskCompat.LOGGER.warn("No se pudo activar la compatibilidad con Sable", var1);
            return null;
         }
      }
   }

   public static boolean loaded() {
      return IMPL != null;
   }

   public static boolean inPlot(Level level, Vec3 pos) {
      return IMPL != null && pos != null && IMPL.inPlot(level, pos);
   }

   public static boolean inPlot(Level level, BlockPos pos) {
      return IMPL != null && pos != null && IMPL.inPlot(level, Vec3.atCenterOf(pos));
   }

   public static boolean alive(Level level, Vec3 plotPos) {
      return IMPL == null || IMPL.alive(level, plotPos);
   }

   public static Vec3 toWorld(Level level, Vec3 pos) {
      return IMPL != null && pos != null ? IMPL.toWorld(level, pos) : pos;
   }

   public static Vec3 toWorldRender(Level level, Vec3 pos, float pt) {
      return IMPL != null && pos != null ? IMPL.toWorldRender(level, pos, pt) : pos;
   }

   public static Vec3 toPlot(Level level, Vec3 plotRef, Vec3 world) {
      return IMPL == null ? world : IMPL.toPlot(level, plotRef, world);
   }

   public static Vec3 normalToWorld(Level level, Vec3 plotRef, Vec3 normal) {
      return IMPL == null ? normal : IMPL.normalToWorld(level, plotRef, normal);
   }

   public static List<Vec3> plotPointsNear(Level level, AABB worldBox, Vec3 world) {
      return IMPL == null ? List.of() : IMPL.plotPointsNear(level, worldBox, world);
   }

   public static void impulse(Level level, Vec3 plotPoint, Vec3 worldImpulse) {
      if (IMPL != null && !level.isClientSide && plotPoint != null && worldImpulse.lengthSqr() > 1.0E-8) {
         try {
            IMPL.impulse(level, plotPoint, worldImpulse);
         } catch (Throwable var4) {
            FiskCompat.LOGGER.debug("Sable impulse", var4);
         }
      }
   }

   public static void impulseAt(Level level, BlockPos plotBlock, Vec3 world, Vec3 worldImpulse) {
      if (IMPL != null && !level.isClientSide && plotBlock != null && inPlot(level, plotBlock)) {
         impulse(level, IMPL.toPlot(level, Vec3.atCenterOf(plotBlock), world), worldImpulse);
      }
   }

   public static Vec3 velocity(Level level, Vec3 point) {
      return IMPL != null && point != null ? IMPL.velocity(level, point) : Vec3.ZERO;
   }

   public static double mass(Level level, Vec3 plotPoint) {
      return IMPL == null ? 0.0 : IMPL.mass(level, plotPoint);
   }

   public static Quaternionf renderRotation(Level level, Vec3 plotPoint, float pt) {
      return IMPL != null && plotPoint != null ? IMPL.renderRotation(level, plotPoint, pt) : null;
   }

   public static boolean assemble(ServerLevel level, BlockPos anchor, BlockPos min, BlockPos max) {
      return IMPL != null && IMPL.assemble(level, anchor, min, max);
   }

   public static BlockHitResult clip(Level level, ClipContext ctx) {
      BlockHitResult hit = level.clip(ctx);
      return worldHit(level, hit);
   }

   public static BlockHitResult worldHit(Level level, BlockHitResult hit) {
      if (IMPL != null && hit.getType() != Type.MISS && inPlot(level, hit.getLocation())) {
         Vec3 w = IMPL.toWorld(level, hit.getLocation());
         return new BlockHitResult(w, hit.getDirection(), hit.getBlockPos(), hit.isInside());
      } else {
         return hit;
      }
   }

   public interface Impl {
      boolean inPlot(Level var1, Vec3 var2);

      boolean alive(Level var1, Vec3 var2);

      Vec3 toWorld(Level var1, Vec3 var2);

      Vec3 toWorldRender(Level var1, Vec3 var2, float var3);

      Vec3 toPlot(Level var1, Vec3 var2, Vec3 var3);

      Vec3 normalToWorld(Level var1, Vec3 var2, Vec3 var3);

      List<Vec3> plotPointsNear(Level var1, AABB var2, Vec3 var3);

      void impulse(Level var1, Vec3 var2, Vec3 var3);

      Vec3 velocity(Level var1, Vec3 var2);

      double mass(Level var1, Vec3 var2);

      Quaternionf renderRotation(Level var1, Vec3 var2, float var3);

      boolean assemble(ServerLevel var1, BlockPos var2, BlockPos var3, BlockPos var4);
   }
}
