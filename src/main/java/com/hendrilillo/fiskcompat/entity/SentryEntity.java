package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.modifier.Repulsor;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SentryEntity extends PathfinderMob implements RangedAttackMob, OwnableEntity {
   private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(SentryEntity.class, EntityDataSerializers.OPTIONAL_UUID);
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   public int exitTimer;
   private int aggroTimer;

   public SentryEntity(EntityType<? extends SentryEntity> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
      this.setCanPickUpLoot(false);

      for (EquipmentSlot s : ARMOR) {
         this.setDropChance(s, 2.0F);
      }
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 20.0)
         .add(Attributes.MOVEMENT_SPEED, 0.275)
         .add(Attributes.ATTACK_DAMAGE, 1.0)
         .add(Attributes.FOLLOW_RANGE, 32.0);
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(OWNER, Optional.empty());
   }

   protected void registerGoals() {
      this.goalSelector.addGoal(1, new FloatGoal(this));
      this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 30, 40, 30.0F) {
         public boolean canUse() {
            return !SentryEntity.this.isSuitOpen() && SentryEntity.this.hasRepulsor() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !SentryEntity.this.isSuitOpen() && super.canContinueToUse();
         }
      });
      this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true) {
         public boolean canUse() {
            return !SentryEntity.this.isSuitOpen() && super.canUse();
         }
      });
      this.goalSelector.addGoal(4, new SentryEntity.FollowOwnerGoal(8.0F, 2.0F));
      this.targetSelector.addGoal(1, new SentryEntity.OwnerTargetGoal(true));
      this.targetSelector.addGoal(2, new SentryEntity.OwnerTargetGoal(false));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(4, new NearestAttackableTargetGoal(this, Mob.class, 10, true, false, e -> e instanceof Enemy));
   }

   public void setOwner(UUID uuid) {
      this.entityData.set(OWNER, Optional.ofNullable(uuid));
   }

   @Nullable
   public UUID getOwnerUUID() {
      return (UUID)((Optional)this.entityData.get(OWNER)).orElse(null);
   }

   public boolean isAlliedTo(Entity other) {
      LivingEntity owner = this.getOwner();
      if (other == owner) {
         return true;
      } else {
         return owner != null && owner.isAlliedTo(other) ? true : super.isAlliedTo(other);
      }
   }

   public boolean canAttack(LivingEntity target) {
      return target != this.getOwner() && !this.isAlliedTo(target) && super.canAttack(target);
   }

   public boolean isSuitOpen() {
      if (DataStore.get(this, "fiskheroes:suit_open") instanceof Boolean b && b) {
         return true;
      }

      return false;
   }

   public boolean isFlying() {
      if (DataStore.get(this, "fiskheroes:flying") instanceof Boolean b && b) {
         return true;
      }

      return false;
   }

   private int suitTimer() {
      return DataStore.get(this, "fiskheroes:suit_open_timer") instanceof Number n ? n.intValue() : 0;
   }

   private boolean hasRepulsor() {
      ActiveHero hero = ActiveHero.of(this);
      return hero != null && hero.enabledModifier(JSEntity.of(this), "fiskheroes:repulsor_blast") != null;
   }

   public Component getName() {
      if (this.hasCustomName()) {
         return super.getName();
      } else {
         ActiveHero hero = ActiveHero.of(this);
         return (Component)(hero != null ? Component.literal(hero.def.plainName()) : super.getName());
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.isAlive()) {
         if (this.exitTimer > 0 && --this.exitTimer == 0) {
            DataStore.set(this, "fiskheroes:suit_open", false);
         }

         LivingEntity owner = this.getOwner();
         boolean open = this.isSuitOpen();
         if (open) {
            if (this.exitTimer == 0
               && owner instanceof Player player
               && player.isAlive()
               && contains(this.getBoundingBox().inflate(0.25), player.getBoundingBox())) {
               this.enter(player);
               return;
            }

            if (owner != null) {
               this.setYRot(owner.yBodyRot);
               this.yBodyRot = owner.yBodyRot;
               this.yHeadRot = owner.yBodyRot;
            }

            this.getNavigation().stop();
         }

         if (this.getTarget() != null) {
            this.aggroTimer = 30;
         } else if (this.aggroTimer > 0) {
            this.aggroTimer--;
         }

         DataStore.set(this, "fiskheroes:aiming", this.aggroTimer > 0 && !open);
         if (this.isFlying() && this.onGround()) {
            DataStore.set(this, "fiskheroes:flying", false);
         }

         if (this.isFlying()) {
            this.steerFlight(owner, open);
         }

         HeroTicker.tickEntity(this);
      }
   }

   private static boolean contains(AABB a, AABB b) {
      return a.minX <= b.minX && a.minY <= b.minY && a.minZ <= b.minZ && a.maxX >= b.maxX && a.maxY >= b.maxY && a.maxZ >= b.maxZ;
   }

   private void steerFlight(@Nullable LivingEntity owner, boolean open) {
      Vec3 v = this.getDeltaMovement();
      Vec3 want = null;
      LivingEntity target = this.getTarget();
      if (!open && target != null && target.isAlive()) {
         Vec3 t = target.position().add(0.0, (double)target.getBbHeight() + 1.5, 0.0);
         Vec3 d = this.position().subtract(t);
         double dist = d.length();
         want = dist > 0.001 ? t.add(d.scale(Math.min(dist, 8.0) / dist)) : t;
      } else if (owner != null) {
         Vec3 o = owner.position().add(0.0, open ? 0.0 : 1.5, 0.0);
         if (open || this.position().distanceTo(o) > 3.0) {
            want = o;
         }
      }

      if (want != null) {
         Vec3 d = want.subtract(this.position());
         double len = d.length();
         if (len > 0.5) {
            Vec3 add = d.scale(Math.min(0.06, len * 0.02) / len);
            v = v.add(add);
            if (!open) {
               this.lookAtFlight(d);
            }
         }
      }

      v = v.scale(0.9);
      if (open && owner != null) {
         double dist = (double)this.distanceTo(owner);
         v = new Vec3(v.x, v.y * (1.0 - Mth.clamp(2.0 - dist * 0.75, 0.0, 1.0)), v.z);
      }

      this.setDeltaMovement(v);
   }

   private void lookAtFlight(Vec3 d) {
      if (this.getTarget() == null) {
         float yaw = (float)(Mth.atan2(d.z, d.x) * (180.0 / Math.PI)) - 90.0F;
         this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 10.0F));
         this.yBodyRot = this.getYRot();
         this.yHeadRot = this.getYRot();
      }
   }

   public void travel(Vec3 input) {
      if (this.isFlying() && this.isControlledByLocalInstance()) {
         this.moveRelative(this.getSpeed() * 0.4F, input);
         this.move(MoverType.SELF, this.getDeltaMovement());
         this.calculateEntityAnimation(false);
      } else {
         super.travel(input);
      }
   }

   private void enter(Player player) {
      String suitId = SuitItem.heroId(this.getItemBySlot(EquipmentSlot.CHEST));

      for (EquipmentSlot s : ARMOR) {
         ItemStack mine = this.getItemBySlot(s);
         if (!mine.isEmpty()) {
            ItemStack theirs = player.getItemBySlot(s);
            if (!theirs.isEmpty() && !player.getInventory().add(theirs)) {
               player.drop(theirs, false);
            }

            player.setItemSlot(s, mine);
            this.setItemSlot(s, ItemStack.EMPTY);
         }
      }

      Net.soundTrigger(player, suitId, "fiskheroes:sentry_mode", "ENTER");
      DataStore.set(player, "fiskheroes:suit_open", false);
      DataStore.set(player, "fiskheroes:suit_open_timer", (byte)7);
      DataStore.set(player, "fiskheroes:mask_open", false);
      DataStore.setNoInterp(player, "fiskheroes:mask_open_timer", 0);
      DataStore.setNoInterp(player, "fiskheroes:mask_open_timer2", 0.0F);
      this.discard();
   }

   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND || player != this.getOwner()) {
         return InteractionResult.PASS;
      } else if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         if (player.isShiftKeyDown()) {
            boolean flying = this.isFlying();
            if (!flying && this.onGround()) {
               this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.7, 0.0));
            }

            DataStore.set(this, "fiskheroes:flying", !flying);
         } else {
            int t = this.suitTimer();
            if (t == 0 || t == 5) {
               DataStore.set(this, "fiskheroes:suit_open", !this.isSuitOpen());
            }
         }

         return InteractionResult.SUCCESS;
      }
   }

   public void performRangedAttack(LivingEntity target, float velocity) {
      double dx = target.getX() - this.getX();
      double dy = target.getY() + (double)target.getBbHeight() * 0.75 - (this.getY() + (double)this.getEyeHeight() - 0.1);
      double dz = target.getZ() - this.getZ();
      double h = Math.sqrt(dx * dx + dz * dz);
      if (h >= 1.0E-7) {
         this.setYRot((float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F);
         this.setXRot((float)(-(Mth.atan2(dy, h) * (180.0 / Math.PI))));
         this.yHeadRot = this.getYRot();
      }

      ActiveHero hero = ActiveHero.of(this);
      ModifierEntry m = hero == null ? null : hero.enabledModifier(JSEntity.of(this), "fiskheroes:repulsor_blast");
      if (m != null) {
         Repulsor.fire(this, m);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!source.is(DamageTypes.DROWN)
         && !source.is(DamageTypes.STARVE)
         && !source.is(DamageTypes.CACTUS)
         && !source.is(DamageTypes.FALLING_ANVIL)
         && !source.is(DamageTypes.IN_WALL)) {
         return source.getEntity() == this.getOwner() && source.getEntity() != null ? false : super.hurt(source, amount);
      } else {
         return false;
      }
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean isPushable() {
      return this.tickCount > 10;
   }

   protected void doPush(Entity other) {
      if (this.tickCount > 10 && (!this.isSuitOpen() || other != this.getOwner())) {
         super.doPush(other);
      }
   }

   public void push(Entity other) {
      if (this.tickCount > 10 && (!this.isSuitOpen() || other != this.getOwner())) {
         super.push(other);
      }
   }

   public boolean removeWhenFarAway(double dist) {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      UUID owner = this.getOwnerUUID();
      if (owner != null) {
         tag.putUUID("Owner", owner);
      }

      tag.putBoolean("SuitOpen", this.isSuitOpen());
      tag.putBoolean("Flying", this.isFlying());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.hasUUID("Owner")) {
         this.setOwner(tag.getUUID("Owner"));
      }

      boolean open = tag.getBoolean("SuitOpen");
      DataStore.set(this, "fiskheroes:suit_open", open);
      DataStore.setNoInterp(this, "fiskheroes:suit_open_timer", (byte)(open ? 5 : 0));
      DataStore.set(this, "fiskheroes:flying", tag.getBoolean("Flying"));
   }

   private final class FollowOwnerGoal extends Goal {
      private final float min;
      private final float max;
      private LivingEntity owner;
      private int timer;

      FollowOwnerGoal(float min, float max) {
         this.min = min;
         this.max = max;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity o = SentryEntity.this.getOwner();
         if (o != null && !o.isSpectator() && !SentryEntity.this.isSuitOpen() && !(SentryEntity.this.distanceToSqr(o) < (double)(this.min * this.min))) {
            this.owner = o;
            return true;
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return !SentryEntity.this.isSuitOpen()
            && this.owner != null
            && this.owner.isAlive()
            && SentryEntity.this.distanceToSqr(this.owner) > (double)(this.max * this.max)
            && (SentryEntity.this.isFlying() || !SentryEntity.this.getNavigation().isDone());
      }

      public void start() {
         this.timer = 0;
      }

      public void stop() {
         this.owner = null;
         SentryEntity.this.getNavigation().stop();
      }

      public void tick() {
         SentryEntity.this.getLookControl().setLookAt(this.owner, 10.0F, (float)SentryEntity.this.getMaxHeadXRot());
         if (--this.timer <= 0) {
            this.timer = 10;
            if (!SentryEntity.this.isFlying()) {
               if (!SentryEntity.this.getNavigation().moveTo(this.owner, 1.0)
                  && !SentryEntity.this.isLeashed()
                  && SentryEntity.this.distanceToSqr(this.owner) >= 144.0) {
                  this.teleportNear(this.owner);
               }
            }
         }
      }

      private void teleportNear(LivingEntity o) {
         BlockPos base = o.blockPosition();

         for (int i = 0; i < 10; i++) {
            int dx = SentryEntity.this.random.nextIntBetweenInclusive(-3, 3);
            int dz = SentryEntity.this.random.nextIntBetweenInclusive(-3, 3);
            if (Math.abs(dx) >= 2 || Math.abs(dz) >= 2) {
               BlockPos p = base.offset(dx, 0, dz);
               if (SentryEntity.this.level().getBlockState(p.below()).isSolidRender(SentryEntity.this.level(), p.below())
                  && SentryEntity.this.level()
                     .noCollision(SentryEntity.this, SentryEntity.this.getBoundingBox().move(Vec3.atBottomCenterOf(p).subtract(SentryEntity.this.position())))) {
                  SentryEntity.this.moveTo(
                     (double)p.getX() + 0.5, (double)p.getY(), (double)p.getZ() + 0.5, SentryEntity.this.getYRot(), SentryEntity.this.getXRot()
                  );
                  SentryEntity.this.getNavigation().stop();
                  return;
               }
            }
         }
      }
   }

   private final class OwnerTargetGoal extends TargetGoal {
      private final boolean hurtBy;
      private LivingEntity found;
      private int timestamp;

      OwnerTargetGoal(boolean hurtBy) {
         super(SentryEntity.this, false);
         this.hurtBy = hurtBy;
         this.setFlags(EnumSet.of(Flag.TARGET));
      }

      public boolean canUse() {
         LivingEntity o = SentryEntity.this.getOwner();
         if (o == null) {
            return false;
         } else {
            this.found = this.hurtBy ? o.getLastHurtByMob() : o.getLastHurtMob();
            int ts = this.hurtBy ? o.getLastHurtByMobTimestamp() : o.getLastHurtMobTimestamp();
            return this.found != null && ts != this.timestamp && this.canAttack(this.found, TargetingConditions.DEFAULT) && this.found != SentryEntity.this;
         }
      }

      public void start() {
         this.mob.setTarget(this.found);
         LivingEntity o = SentryEntity.this.getOwner();
         if (o != null) {
            this.timestamp = this.hurtBy ? o.getLastHurtByMobTimestamp() : o.getLastHurtMobTimestamp();
         }

         super.start();
      }
   }
}
