package com.hendrilillo.fiskcompat.compat.sable;

import com.hendrilillo.fiskcompat.compat.Sable;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class SableImpl implements Sable.Impl {
   public SableImpl() {
   }

   private static SableCompanion api() {
      return SableCompanion.INSTANCE;
   }

   private static SubLevelAccess at(Level level, Vec3 pos) {
      SubLevelAccess s = api().getContaining(level, pos);
      if (s instanceof SubLevel sl && sl.isRemoved()) {
         return null;
      }

      return s;
   }

   @Override
   public boolean inPlot(Level level, Vec3 pos) {
      return api().isInPlotGrid(level, pos);
   }

   @Override
   public boolean alive(Level level, Vec3 plotPos) {
      return !api().isInPlotGrid(level, plotPos) || at(level, plotPos) != null;
   }

   @Override
   public Vec3 toWorld(Level level, Vec3 pos) {
      SubLevelAccess s = at(level, pos);
      return s == null ? pos : s.logicalPose().transformPosition(pos);
   }

   @Override
   public Vec3 toWorldRender(Level level, Vec3 pos, float pt) {
      if (!level.isClientSide) {
         return this.toWorld(level, pos);
      } else {
         ClientSubLevelAccess s = api().getContainingClient(pos);
         return s == null ? pos : s.renderPose(pt).transformPosition(pos);
      }
   }

   @Override
   public Vec3 toPlot(Level level, Vec3 plotRef, Vec3 world) {
      SubLevelAccess s = at(level, plotRef);
      return s == null ? world : s.logicalPose().transformPositionInverse(world);
   }

   @Override
   public Vec3 normalToWorld(Level level, Vec3 plotRef, Vec3 normal) {
      SubLevelAccess s = at(level, plotRef);
      return s == null ? normal : s.logicalPose().transformNormal(normal);
   }

   @Override
   public List<Vec3> plotPointsNear(Level level, AABB worldBox, Vec3 world) {
      List<Vec3> list = new ArrayList<>();

      for (SubLevelAccess s : api().getAllIntersecting(level, new BoundingBox3d(worldBox))) {
         if (!(s instanceof SubLevel sl) || !sl.isRemoved()) {
            list.add(s.logicalPose().transformPositionInverse(world));
         }
      }

      return list;
   }

   @Override
   public void impulse(Level level, Vec3 plotPoint, Vec3 worldImpulse) {
      if (at(level, plotPoint) instanceof ServerSubLevel s) {
         Vec3 var7 = s.logicalPose().transformNormalInverse(worldImpulse);
         RigidBodyHandle h = RigidBodyHandle.of(s);
         if (h != null && h.isValid()) {
            h.applyImpulseAtPoint(plotPoint, var7);
         }
      }
   }

   @Override
   public Vec3 velocity(Level level, Vec3 point) {
      Vec3 v = api().getVelocity(level, point);
      return v == null ? Vec3.ZERO : v.scale(0.05);
   }

   @Override
   public double mass(Level level, Vec3 plotPoint) {
      if (at(level, plotPoint) instanceof ServerSubLevel s) {
         MassData m = s.getMassTracker();
         return m == null ? 0.0 : m.getMass();
      } else {
         return 0.0;
      }
   }

   @Override
   public Quaternionf renderRotation(Level level, Vec3 plotPoint, float pt) {
      if (!level.isClientSide) {
         return null;
      } else {
         ClientSubLevelAccess s = api().getContainingClient(plotPoint);
         return s == null ? null : new Quaternionf(s.renderPose(pt).orientation());
      }
   }

   @Override
   public boolean assemble(ServerLevel level, BlockPos anchor, BlockPos min, BlockPos max) {
      List<BlockPos> blocks = new ArrayList<>();

      for (BlockPos p : BlockPos.betweenClosed(min, max)) {
         if (!level.getBlockState(p).isAir()) {
            blocks.add(p.immutable());
         }
      }

      return blocks.isEmpty() ? false : SubLevelAssemblyHelper.assembleBlocks(level, anchor, blocks, new BoundingBox3i(min, max)) != null;
   }
}
