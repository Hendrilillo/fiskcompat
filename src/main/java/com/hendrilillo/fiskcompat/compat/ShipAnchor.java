package com.hendrilillo.fiskcompat.compat;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ShipAnchor {
   public final EntityDataAccessor<Optional<BlockPos>> pos;
   public final EntityDataAccessor<Vector3f> off;

   private ShipAnchor(EntityDataAccessor<Optional<BlockPos>> pos, EntityDataAccessor<Vector3f> off) {
      this.pos = pos;
      this.off = off;
   }

   public static ShipAnchor define(Class<? extends Entity> type) {
      return new ShipAnchor(
         SynchedEntityData.defineId(type, EntityDataSerializers.OPTIONAL_BLOCK_POS), SynchedEntityData.defineId(type, EntityDataSerializers.VECTOR3)
      );
   }

   public void defineData(Builder b) {
      b.define(this.pos, Optional.empty());
      b.define(this.off, new Vector3f());
   }

   public Vec3 get(SynchedEntityData d) {
      Optional<BlockPos> p = (Optional<BlockPos>)d.get(this.pos);
      if (p.isEmpty()) {
         return null;
      } else {
         Vector3f o = (Vector3f)d.get(this.off);
         return new Vec3((double)((float)p.get().getX() + o.x), (double)((float)p.get().getY() + o.y), (double)((float)p.get().getZ() + o.z));
      }
   }

   public void set(SynchedEntityData d, Vec3 v) {
      if (v == null) {
         d.set(this.pos, Optional.empty());
      } else {
         BlockPos b = BlockPos.containing(v);
         d.set(this.off, new Vector3f((float)(v.x - (double)b.getX()), (float)(v.y - (double)b.getY()), (float)(v.z - (double)b.getZ())));
         d.set(this.pos, Optional.of(b));
      }
   }
}
