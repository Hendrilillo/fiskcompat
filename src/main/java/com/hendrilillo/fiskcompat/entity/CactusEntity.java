package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class CactusEntity extends AbstractGolem {
   private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(CactusEntity.class, EntityDataSerializers.INT);
   public int idlingTick;

   public CactusEntity(EntityType<? extends CactusEntity> type, Level level) {
      super(type, level);
   }

   public static Builder createAttributes() {
      return AbstractGolem.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 5.0)
         .add(Attributes.MOVEMENT_SPEED, 0.35)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.ATTACK_DAMAGE, 2.0)
         .add(Attributes.FOLLOW_RANGE, 32.0);
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
      this.goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 0.9, 32.0F));
      this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
      this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
      this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
      this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 0, false, true, this::isEnemy));
   }

   public boolean isEnemy(LivingEntity e) {
      if (!(e instanceof CactusEntity) && !e.isInvulnerable()) {
         if (e instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return false;
         }

         ActiveHero h = ActiveHero.of(e);
         return h != null && h.enabledModifier(JSEntity.of(e), "fiskheroes:cactus_recruitment") != null
            ? false
            : e instanceof Enemy || !(e instanceof Animal) && !(e instanceof AbstractGolem);
      } else {
         return false;
      }
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
      super.defineSynchedData(b);
      b.define(SIZE, 1);
   }

   public int cactusSize() {
      return (Integer)this.entityData.get(SIZE);
   }

   public void setCactusSize(int size) {
      size = Math.max(size, 1);
      this.entityData.set(SIZE, size);
      this.refreshDimensions();
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue((double)(Math.min(size, 3) * 5));
      this.setHealth(this.getMaxHealth());
      this.xpReward = Math.min(size, 3);
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (SIZE.equals(key)) {
         this.refreshDimensions();
      }
   }

   public EntityDimensions getDefaultDimensions(Pose pose) {
      return EntityDimensions.scalable(0.98F, (float)this.cactusSize()).withEyeHeight((float)this.cactusSize() * 0.85F);
   }

   private float attackStrength() {
      return (float)(Math.min(this.cactusSize(), 3) * 2);
   }

   public boolean doHurtTarget(Entity target) {
      boolean hit = target.hurt(this.damageSources().cactus(), this.attackStrength());
      if (hit) {
         this.swing(InteractionHand.MAIN_HAND);
      }

      return hit;
   }

   public void aiStep() {
      super.aiStep();
      if (this.level() instanceof ServerLevel sl) {
         if (this.isInWaterRainOrBubble() && this.getHealth() < this.getMaxHealth() && this.tickCount % 5 == 0) {
            this.heal(1.0F);
         }

         for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.3), ex -> ex != this)) {
            e.hurt(this.damageSources().cactus(), this.attackStrength());
         }

         if (this.getTarget() == null) {
            if (++this.idlingTick > 600) {
               BlockPos pos = this.blockPosition();
               if (Blocks.CACTUS.defaultBlockState().canSurvive(sl, pos)) {
                  for (int i = 0; i < this.cactusSize(); i++) {
                     if (sl.isEmptyBlock(pos.above(i))) {
                        sl.setBlockAndUpdate(pos.above(i), Blocks.CACTUS.defaultBlockState());
                     }
                  }

                  this.discard();
               } else {
                  this.kill();
               }
            }
         } else {
            this.idlingTick = 0;
         }
      }

      if (this.getDeltaMovement().horizontalDistanceSqr() > 2.5E-7 && this.random.nextInt(5) == 0) {
         BlockPos below = BlockPos.containing(this.getX(), this.getY() - 0.2, this.getZ());
         BlockState state = this.level().getBlockState(below);
         if (!state.isAir()) {
            this.level()
               .addParticle(
                  new BlockParticleOption(ParticleTypes.BLOCK, state),
                  this.getX() + ((double)this.random.nextFloat() - 0.5) * (double)this.getBbWidth(),
                  this.getY() + 0.1,
                  this.getZ() + ((double)this.random.nextFloat() - 0.5) * (double)this.getBbWidth(),
                  4.0 * ((double)this.random.nextFloat() - 0.5),
                  0.5,
                  ((double)this.random.nextFloat() - 0.5) * 4.0
               );
         }
      }
   }

   public boolean isPushable() {
      return true;
   }

   public boolean canBeCollidedWith() {
      return this.isAlive();
   }

   public boolean hurt(DamageSource s, float amount) {
      return s.is(DamageTypes.CACTUS) ? false : super.hurt(s, amount);
   }

   protected void dropCustomDeathLoot(ServerLevel level, DamageSource s, boolean recent) {
      super.dropCustomDeathLoot(level, s, recent);
      int size = this.cactusSize();
      if (size == 1) {
         this.spawnAtLocation(Blocks.CACTUS, 1);
      } else if (size > 3) {
         this.spawnAtLocation(new ItemStack(Blocks.CACTUS, size - 3));
      }
   }

   public void remove(RemovalReason reason) {
      int size = this.cactusSize();
      if (!this.level().isClientSide && size > 1 && reason == RemovalReason.KILLED) {
         for (int j = 0; j < Math.min(size, 3); j++) {
            CactusEntity c = new CactusEntity((EntityType<? extends CactusEntity>)ModEntities.CACTUS.get(), this.level());
            c.setCactusSize(1);
            c.moveTo(this.getX() + (double)(j % 2) - 0.5, this.getY() + 0.5, this.getZ() + (double)(j / 2) - 0.5, this.random.nextFloat() * 360.0F, 0.0F);
            this.level().addFreshEntity(c);
         }
      }

      super.remove(reason);
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putInt("Size", this.cactusSize());
      tag.putInt("Idle", this.idlingTick);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.setCactusSize(tag.getInt("Size"));
      this.idlingTick = tag.getInt("Idle");
   }

   protected SoundEvent getHurtSound(DamageSource s) {
      return null;
   }

   protected SoundEvent getDeathSound() {
      return null;
   }

   protected void playStepSound(BlockPos pos, BlockState state) {
      this.playSound(SoundEvents.WOOL_STEP, 1.0F, 1.0F);
   }

   public boolean removeWhenFarAway(double d) {
      return false;
   }

   static float wobble(float walkPos, float walkSpeed) {
      float f3 = 13.0F;
      float f4 = walkPos + 6.0F;
      return (Math.abs(f4 % f3 - f3 * 0.5F) - f3 * 0.25F) / (f3 * 0.25F) * Mth.clamp(walkSpeed * 100.0F, 0.0F, 1.0F);
   }
}
