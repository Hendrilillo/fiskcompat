package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.power.Cosmic;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class GravityWaveEntity extends Entity {
   private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(GravityWaveEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Byte> SIDE = SynchedEntityData.defineId(GravityWaveEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(GravityWaveEntity.class, EntityDataSerializers.INT);
   private float gravity = 1.0F;
   private boolean includeCaster;

   public GravityWaveEntity(EntityType<? extends GravityWaveEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public static GravityWaveEntity create(LivingEntity caster, Vec3 at, Direction side, float radius, float gravity, boolean includeCaster) {
      GravityWaveEntity w = new GravityWaveEntity((EntityType<? extends GravityWaveEntity>)ModEntities.GRAVITY_WAVE.get(), caster.level());
      w.setPos(at);
      w.entityData.set(RADIUS, radius);
      w.entityData.set(SIDE, (byte)(side == null ? 1 : side.get3DDataValue()));
      w.entityData.set(CASTER, caster.getId());
      w.gravity = gravity;
      w.includeCaster = includeCaster;
      return w;
   }

   public float radius() {
      return (Float)this.entityData.get(RADIUS);
   }

   public int side() {
      return (Byte)this.entityData.get(SIDE);
   }

   public Entity caster() {
      return this.level().getEntity((Integer)this.entityData.get(CASTER));
   }

   protected void defineSynchedData(Builder b) {
      b.define(RADIUS, 0.0F);
      b.define(SIDE, (byte)1);
      b.define(CASTER, -1);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.tickCount == 1) {
         float r = this.radius();
         Entity caster = this.caster();

         for (Entity e : this.level().getEntities(this, this.getBoundingBox().inflate((double)r))) {
            if (this.includeCaster || e != caster && e.getVehicle() != caster) {
               Cosmic.setGravity(e, this.gravity);
            }
         }
      }

      if (this.tickCount > 30) {
         this.discard();
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 16384.0;
   }
}
