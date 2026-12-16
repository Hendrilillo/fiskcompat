package com.hendrilillo.fiskcompat.entity;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import com.hendrilillo.fiskcompat.power.Spells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EarthCrackEntity extends Entity {
   private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(EarthCrackEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(EarthCrackEntity.class, EntityDataSerializers.INT);
   private DamageProfile profile = DamageProfile.of((JsonObject)null);

   public EarthCrackEntity(EntityType<? extends EarthCrackEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public static EarthCrackEntity create(LivingEntity caster, LivingEntity target, DamageProfile profile) {
      EarthCrackEntity e = new EarthCrackEntity((EntityType<? extends EarthCrackEntity>)ModEntities.EARTH_CRACK.get(), caster.level());
      e.entityData.set(CASTER, caster.getId());
      e.entityData.set(TARGET, target.getId());
      e.profile = profile;
      Level l = caster.level();
      int x = Mth.floor(target.getX());
      int y = Mth.floor(target.getY()) - 1;
      int z = Mth.floor(target.getZ());

      while (y > l.getMinBuildHeight() && !l.getBlockState(new BlockPos(x, y, z)).isFaceSturdy(l, new BlockPos(x, y, z), Direction.UP)) {
         y--;
      }

      double top = (double)y + Math.max(l.getBlockState(new BlockPos(x, y, z)).getCollisionShape(l, new BlockPos(x, y, z)).max(Axis.Y), 0.0);
      e.setPos((double)x + 0.5, top, (double)z + 0.5);
      return e;
   }

   public static boolean isTarget(LivingEntity e) {
      return !e.level().getEntitiesOfClass(EarthCrackEntity.class, e.getBoundingBox().inflate(32.0), c -> c.target() == e).isEmpty();
   }

   public LivingEntity caster() {
      return this.level().getEntity((Integer)this.entityData.get(CASTER)) instanceof LivingEntity l ? l : null;
   }

   public LivingEntity target() {
      return this.level().getEntity((Integer)this.entityData.get(TARGET)) instanceof LivingEntity l ? l : null;
   }

   protected void defineSynchedData(Builder b) {
      b.define(CASTER, -1);
      b.define(TARGET, -1);
   }

   public void tick() {
      super.tick();
      LivingEntity target = this.target();
      int ticks = 60;
      if (target != null) {
         Vec3 v = target.getDeltaMovement();
         double vy = v.y;
         if ((float)this.tickCount < (float)ticks / 2.5F) {
            vy += 0.075 + 0.04 * Math.sin((double)Math.min((float)this.tickCount * 2.5F / (float)ticks, 1.0F) * Math.PI / 2.0);
         } else if (this.tickCount < ticks - 5) {
            vy = vy * 0.9 + 0.075;
         } else {
            vy -= 0.65;
            target.fallDistance = 0.0F;
         }

         target.setDeltaMovement(0.0, vy, 0.0);
         target.hurtMarked = true;
      }

      if (this.tickCount > 60 || target != null && !target.isAlive()) {
         if (target != null && target.isAlive() && !this.level().isClientSide) {
            LivingEntity caster = this.caster();
            Spells.earthCrackHit(target, caster != null ? caster : target, this.profile);
         }

         if (!this.level().isClientSide) {
            this.discard();
         }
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
