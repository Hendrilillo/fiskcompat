package com.hendrilillo.fiskcompat.entity;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import com.hendrilillo.fiskcompat.power.Spells;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class SpellWhipEntity extends ThrowableProjectile {
   private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(SpellWhipEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> HOOKED = SynchedEntityData.defineId(SpellWhipEntity.class, EntityDataSerializers.INT);
   public float stretch;
   public float prevStretch;
   public float whipPull;
   public float prevWhipPull;
   private DamageProfile damage = DamageProfile.of((JsonObject)null);
   private DamageProfile burn = this.damage;
   private int burnFrequency = 20;
   private float prevSwing;

   public SpellWhipEntity(EntityType<? extends SpellWhipEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
   }

   public static SpellWhipEntity shoot(LivingEntity caster, DamageProfile damage, DamageProfile burn, int freq) {
      SpellWhipEntity w = new SpellWhipEntity((EntityType<? extends SpellWhipEntity>)ModEntities.SPELL_WHIP.get(), caster.level());
      w.setOwner(caster);
      w.entityData.set(CASTER, caster.getId());
      w.damage = damage;
      w.burn = burn;
      w.burnFrequency = Math.max(freq, 1);
      w.setPos(caster.getX(), caster.getEyeY() - 0.1, caster.getZ());
      w.shootFromRotation(caster, caster.getXRot(), caster.getYRot(), 0.0F, 2.5F, 1.0F);
      return w;
   }

   protected void defineSynchedData(Builder b) {
      b.define(CASTER, -1);
      b.define(HOOKED, -1);
   }

   protected double getDefaultGravity() {
      return 0.025;
   }

   public LivingEntity caster() {
      return this.level().getEntity((Integer)this.entityData.get(CASTER)) instanceof LivingEntity l ? l : null;
   }

   public Entity hooked() {
      int id = (Integer)this.entityData.get(HOOKED);
      return id < 0 ? null : this.level().getEntity(id);
   }

   public void tick() {
      this.prevStretch = this.stretch;
      this.prevWhipPull = this.whipPull;
      LivingEntity caster = this.caster();
      Entity hooked = this.hooked();
      if (hooked == null) {
         super.tick();
      } else {
         this.xo = this.getX();
         this.yo = this.getY();
         this.zo = this.getZ();
         this.tickCount++;
      }

      if (hooked != null && this.stretch < 1.0F) {
         this.stretch += 0.5F;
      }

      if (!(this.whipPull >= 1.0F) && caster != null) {
         if (this.whipPull > 0.0F || caster.swinging && this.tickCount > 10) {
            this.whipPull += 0.25F;
         }

         float swing = caster.getAttackAnim(1.0F);
         if (swing > 0.0F && this.prevSwing == 0.0F && hooked != null) {
            Vec3 d = caster.position().subtract(this.position());
            double len = Math.max(d.length(), 0.01);
            hooked.push(d.x / len * 2.0, d.y / len / 2.0, d.z / len * 2.0);
            hooked.hurtMarked = true;
         }

         this.prevSwing = swing;
         if (!this.level().isClientSide) {
            if (hooked != null) {
               if (this.tickCount % this.burnFrequency == 0) {
                  hooked.invulnerableTime = 0;
                  LivingEntity real = Spells.realCaster(caster);
                  this.burn.apply(hooked, real, 1.0F, real.damageSources().indirectMagic(this, real));
               }

               hooked.setDeltaMovement(hooked.getDeltaMovement().multiply(0.5, 1.0, 0.5));
               hooked.hurtMarked = true;
            }

            if (caster.isRemoved()
               || !caster.isAlive()
               || this.distanceToSqr(caster) > 1024.0
               || !caster.getMainHandItem().isEmpty()
               || DataStore.get(caster, "fiskheroes:shield_blocking") instanceof Boolean b && b) {
               if (this.whipPull == 0.0F) {
                  this.whipPull += 0.25F;
               }

               return;
            }
         }

         if (hooked != null) {
            if (hooked.isAlive() && !hooked.isRemoved()) {
               this.setPos(hooked.getX(), hooked.getBoundingBox().minY + (double)(hooked.getBbHeight() / 2.0F), hooked.getZ());
               this.setDeltaMovement(Vec3.ZERO);
            } else if (!this.level().isClientSide) {
               this.entityData.set(HOOKED, -1);
            }
         }
      } else {
         if (!this.level().isClientSide && (this.whipPull >= 1.0F || caster == null)) {
            this.discard();
         }
      }
   }

   protected boolean canHitEntity(Entity t) {
      LivingEntity caster = this.caster();
      if (t != caster && !(t instanceof SpellWhipEntity)) {
         if (t instanceof SpellDuplicateEntity d && caster != null && (d.owner() == caster || d.owner() == Spells.realCaster(caster))) {
            return false;
         }

         return caster != null && t == Spells.realCaster(caster) ? false : super.canHitEntity(t);
      } else {
         return false;
      }
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (!this.level().isClientSide && this.hooked() == null) {
         LivingEntity caster = this.caster();
         if (caster != null) {
            Entity t = hit.getEntity();
            this.entityData.set(HOOKED, t.getId());
            LivingEntity real = Spells.realCaster(caster);
            this.damage.apply(t, real, 1.0F, real.damageSources().indirectMagic(this, real));
         }
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (this.hooked() == null) {
         this.setDeltaMovement(Vec3.ZERO);
         if (this.whipPull == 0.0F) {
            this.whipPull += 0.25F;
         }
      }
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public boolean isOnFire() {
      return false;
   }
}
