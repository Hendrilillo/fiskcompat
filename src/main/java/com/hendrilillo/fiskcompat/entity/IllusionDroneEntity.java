package com.hendrilillo.fiskcompat.entity;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.power.Attacks;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class IllusionDroneEntity extends FlyingMob implements Enemy {
   private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(IllusionDroneEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(IllusionDroneEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(IllusionDroneEntity.class, EntityDataSerializers.INT);
   public int cloakTimer;
   public int shootCooldown;
   public int shootTimer;
   private DamageProfile profile = DamageProfile.of((JsonObject)null);

   public IllusionDroneEntity(EntityType<? extends IllusionDroneEntity> type, Level level) {
      super(type, level);
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 15.0).add(Attributes.FLYING_SPEED, 0.6);
   }

   public static IllusionDroneEntity create(LivingEntity owner, LivingEntity target, DamageProfile profile) {
      IllusionDroneEntity d = new IllusionDroneEntity((EntityType<? extends IllusionDroneEntity>)ModEntities.ILLUSION_DRONE.get(), owner.level());
      d.entityData.set(OWNER, owner.getId());
      d.entityData.set(TARGET, target.getId());
      d.profile = profile;
      return d;
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
      super.defineSynchedData(b);
      b.define(FLAGS, (byte)0);
      b.define(TARGET, -1);
      b.define(OWNER, -1);
   }

   private boolean flag(int bit) {
      return ((Byte)this.entityData.get(FLAGS) & bit) != 0;
   }

   private void flag(int bit, boolean on) {
      this.entityData.set(FLAGS, (byte)((Byte)this.entityData.get(FLAGS) & ~bit | (on ? bit : 0)));
   }

   public boolean isTargetless() {
      return this.flag(1);
   }

   public boolean isShooting() {
      return this.flag(2);
   }

   public LivingEntity droneTarget() {
      return this.level().getEntity((Integer)this.entityData.get(TARGET)) instanceof LivingEntity l ? l : null;
   }

   public LivingEntity owner() {
      return this.level().getEntity((Integer)this.entityData.get(OWNER)) instanceof LivingEntity l ? l : null;
   }

   public void aiStep() {
      if (this.isTargetless()) {
         if (++this.cloakTimer > 10 && !this.level().isClientSide) {
            this.discard();
         }

         this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
      } else {
         if (this.cloakTimer > 0) {
            this.cloakTimer--;
         }

         if (this.shootTimer > 0) {
            this.shootTimer--;
         } else if (this.shootCooldown > 0) {
            this.shootCooldown--;
         }

         LivingEntity target = this.droneTarget();
         if (!this.level().isClientSide) {
            if (target == null || !target.isAlive()) {
               this.flag(1, true);
               this.flag(2, false);
               return;
            }

            double dist = 144.0;
            boolean visible = !target.isInvisible() && this.hasLineOfSight(target);
            if (this.shootCooldown == 0 && this.isAlive() && !this.isShooting() && visible && this.distanceToSqr(target) < dist) {
               this.shootCooldown = 10 + this.random.nextInt(30);
               this.shootTimer = 40;
               this.flag(2, true);
            }

            if (this.shootTimer == 0 || !this.isAlive() || !visible || this.distanceToSqr(target) > dist) {
               this.flag(2, false);
            }

            int x = Mth.floor(this.getX());
            int z = Mth.floor(this.getZ());
            int y = Mth.floor(this.getY());

            while (y > this.level().getMinBuildHeight() && this.level().isEmptyBlock(new BlockPos(x, y - 1, z))) {
               y--;
            }

            double ground = (double)y;
            Vec3 v = this.getDeltaMovement();
            double vy = v.y;
            if (!target.isInvisible()) {
               if (this.getY() < target.getY()) {
                  vy += 0.05;
               } else if (this.getY() - target.getY() > 2.0 && this.getY() > ground + 2.0) {
                  vy -= 0.03;
               }
            }

            vy += this.getY() < ground + 2.0 ? 0.01 : -0.01;
            this.setDeltaMovement(v.x, vy, v.z);
            if (this.isShooting() && this.tickCount % 3 == 0) {
               this.shoot();
            }
         }

         super.aiStep();
         if (target != null && !target.isInvisible()) {
            double d = 4.0;
            Vec3 tv = target.getDeltaMovement();
            double d0 = target.getX() - tv.x * d - this.getX();
            double d1 = target.getBoundingBox().minY - tv.y * d + (double)(target.getBbHeight() / 2.0F) - this.getY() - (double)this.getEyeHeight();
            double d2 = target.getZ() - tv.z * d - this.getZ();
            double d3 = Math.sqrt(d0 * d0 + d2 * d2);
            this.setYRot((float)(Mth.atan2(d2, d0) * 180.0F / (float)Math.PI) - 90.0F);
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
            this.setXRot((float)(-(Mth.atan2(d1, d3) * 180.0F / (float)Math.PI)));
            if (this.horizontalCollision) {
               this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.1, 0.0));
            }

            if (this.distanceTo(target) > 6.0F) {
               Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
               this.setDeltaMovement(this.getDeltaMovement().add(look.scale(0.04)));
            }
         }
      }
   }

   private void shoot() {
      HitResult hit = Attacks.raytraceFrom(this, 64.0);
      if (hit instanceof EntityHitResult eh && !(eh.getEntity() instanceof IllusionDroneEntity) && eh.getEntity().invulnerableTime < 15) {
         Entity t = eh.getEntity();
         t.invulnerableTime = 0;
         LivingEntity owner = this.owner();
         LivingEntity src = (LivingEntity)(owner != null ? owner : this);
         if (!this.profile.apply(t, src, 1.0F, this.damageSources().mobProjectile(this, src)) && this.level() instanceof ServerLevel sl) {
            Vec3 at = hit.getLocation();
            sl.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 4, 0.05, 0.05, 0.05, 0.1);
         }
      }

      this.level()
         .playSound(
            null, this.getX(), this.getY(), this.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 1.5F, 1.6F / (this.random.nextFloat() * 0.3F + 0.7F)
         );
   }

   public boolean hurt(DamageSource s, float amount) {
      return s.is(DamageTypeTags.IS_FIRE) ? false : super.hurt(s, amount);
   }

   protected SoundEvent getHurtSound(DamageSource s) {
      return SoundEvents.IRON_GOLEM_HURT;
   }

   protected SoundEvent getDeathSound() {
      return null;
   }

   public boolean removeWhenFarAway(double d) {
      return false;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
   }
}
