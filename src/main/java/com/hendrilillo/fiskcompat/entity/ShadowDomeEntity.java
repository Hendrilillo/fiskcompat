package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;

public class ShadowDomeEntity extends Entity {
   private static final EntityDataAccessor<Float> CAST = SynchedEntityData.defineId(ShadowDomeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> DISSOLVING = SynchedEntityData.defineId(ShadowDomeEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(ShadowDomeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(ShadowDomeEntity.class, EntityDataSerializers.INT);
   private int duration = 1200;
   public float prevCast;

   public ShadowDomeEntity(EntityType<? extends ShadowDomeEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public static ShadowDomeEntity create(LivingEntity caster, float radius, int duration) {
      ShadowDomeEntity d = new ShadowDomeEntity((EntityType<? extends ShadowDomeEntity>)ModEntities.SHADOW_DOME.get(), caster.level());
      d.moveTo(caster.getX(), caster.getBoundingBox().minY, caster.getZ(), caster.getYRot(), caster.getXRot());
      d.entityData.set(RADIUS, radius);
      d.entityData.set(CASTER, caster.getId());
      d.duration = duration;
      return d;
   }

   protected void defineSynchedData(Builder b) {
      b.define(CAST, 0.0F);
      b.define(DISSOLVING, false);
      b.define(RADIUS, 24.0F);
      b.define(CASTER, -1);
   }

   public float radius() {
      return (Float)this.entityData.get(RADIUS);
   }

   public float cast(float pt) {
      return this.prevCast + ((Float)this.entityData.get(CAST) - this.prevCast) * pt;
   }

   public float darkness(float pt) {
      return Math.min(this.cast(pt) * 2.0F, 1.0F);
   }

   public float currentRadius(float pt) {
      return this.darkness(pt) * (this.radius() + 1.0F);
   }

   public LivingEntity caster() {
      return this.level().getEntity((Integer)this.entityData.get(CASTER)) instanceof LivingEntity l ? l : null;
   }

   private void setDissolving() {
      if (!(Boolean)this.entityData.get(DISSOLVING)) {
         this.entityData.set(DISSOLVING, true);
         LivingEntity c = this.caster();
         if (c != null) {
            Net.soundTrigger(c, "fiskheroes:shadowdome", "DISSOLVE");
         }
      }
   }

   public void tick() {
      super.tick();
      float cast = (Float)this.entityData.get(CAST);
      this.prevCast = cast;
      float step = 0.5F / Math.max(this.radius(), 1.0F);
      if ((Boolean)this.entityData.get(DISSOLVING)) {
         if (cast == 0.0F) {
            if (!this.level().isClientSide) {
               this.discard();
            }

            return;
         }

         if (!this.level().isClientSide) {
            this.entityData.set(CAST, Math.max(cast - step, 0.0F));
         }
      } else if (cast < 1.0F && !this.level().isClientSide) {
         this.entityData.set(CAST, Math.min(cast + step, 1.0F));
      }

      if (!this.level().isClientSide) {
         LivingEntity c = this.caster();
         boolean keep = c != null
            && c.isAlive()
            && ActiveHero.of(c) != null
            && ActiveHero.of(c).enabledModifier(JSEntity.of(c), "fiskheroes:shadowdome") != null;
         if (this.tickCount > this.duration || !keep) {
            this.setDissolving();
         }
      }
   }

   public void remove(RemovalReason reason) {
      super.remove(reason);
      LivingEntity c = this.caster();
      if (!this.level().isClientSide && c != null && DataStore.get(c, "fiskheroes:lightsout_id") instanceof Number n && n.intValue() == this.getId()) {
         DataStore.set(c, "fiskheroes:lightsout_id", -1);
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
      return true;
   }
}
