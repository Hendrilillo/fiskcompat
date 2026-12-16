package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.data.DataProxy;
import com.hendrilillo.fiskcompat.power.Spells;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidType;

public class SpellDuplicateEntity extends LivingEntity implements DataProxy {
   private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SpellDuplicateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(SpellDuplicateEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> OFFSET = SynchedEntityData.defineId(SpellDuplicateEntity.class, EntityDataSerializers.FLOAT);
   private float spread;
   private float prevSpread;

   public SpellDuplicateEntity(EntityType<? extends SpellDuplicateEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public static Builder createAttributes() {
      return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.ATTACK_DAMAGE, 1.0);
   }

   public static SpellDuplicateEntity create(LivingEntity owner, LivingEntity target, float offset) {
      SpellDuplicateEntity d = new SpellDuplicateEntity((EntityType<? extends SpellDuplicateEntity>)ModEntities.SPELL_DUPLICATE.get(), owner.level());
      d.entityData.set(OWNER, owner.getId());
      d.entityData.set(TARGET, target.getId());
      d.entityData.set(OFFSET, Mth.wrapDegrees(offset));
      d.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
      return d;
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
      super.defineSynchedData(b);
      b.define(OWNER, -1);
      b.define(TARGET, -1);
      b.define(OFFSET, 0.0F);
   }

   public LivingEntity owner() {
      return this.level().getEntity((Integer)this.entityData.get(OWNER)) instanceof LivingEntity l ? l : null;
   }

   public LivingEntity target() {
      return this.level().getEntity((Integer)this.entityData.get(TARGET)) instanceof LivingEntity l ? l : null;
   }

   @Override
   public Entity dataOwner() {
      return this.owner();
   }

   public float mirroredRotation(float pt) {
      float rot = (Float)this.entityData.get(OFFSET);
      if (rot == 0.0F) {
         return 0.0F;
      } else {
         float f = (float)(rot < 0.0F ? -1 : 1) * Mth.lerp(pt, this.prevSpread, this.spread) / rot;
         return (float)((Math.sin((double)(f * 2.0F - 1.0F) * Math.PI / 2.0) + 1.0) / 2.0) * rot;
      }
   }

   public void tick() {
      super.tick();
      float rotation = Math.abs((Float)this.entityData.get(OFFSET));
      this.prevSpread = this.spread;
      if (this.spread < rotation) {
         this.spread += 10.0F;
      }

      this.spread = Mth.clamp(this.spread, 0.0F, rotation);
      LivingEntity owner = this.owner();
      LivingEntity target = this.target();
      this.fallDistance = 0.0F;
      if (owner == null) {
         if (!this.level().isClientSide && this.tickCount > 5) {
            this.discard();
         }
      } else {
         if (target != null) {
            float offset = this.mirroredRotation(1.0F);
            float rad = (float)Math.toRadians((double)offset);
            float c = Mth.cos(rad);
            float s = Mth.sin(rad);
            double cx = target.getX();
            double cz = target.getZ();
            double x = (owner.getX() - cx) * (double)c + (owner.getZ() - cz) * (double)s + cx;
            double z = (owner.getZ() - cz) * (double)c - (owner.getX() - cx) * (double)s + cz;
            this.setXRot(owner.getXRot());
            this.setYRot(owner.getYRot() - offset);
            this.yHeadRot = owner.yHeadRot - offset;
            this.yBodyRot = owner.yBodyRot - offset;
            this.swinging = owner.swinging;
            this.swingTime = owner.swingTime;
            this.attackAnim = owner.attackAnim;
            this.oAttackAnim = owner.oAttackAnim;
            this.setShiftKeyDown(owner.isShiftKeyDown());
            this.setSprinting(owner.isSprinting());
            this.setPos(x, owner.getBoundingBox().minY, z);
            this.walkAnimation.setSpeed(owner.walkAnimation.speed());
         }

         if (!this.level().isClientSide) {
            if (target == null) {
               this.discard();
            } else if (!target.isAlive() || !owner.isAlive() || this.distanceTo(target) > 32.0F || Spells.modifier(owner) == null) {
               this.setHealth(0.0F);
            }
         }
      }
   }

   public boolean hurt(DamageSource s, float amount) {
      if (s.is(DamageTypes.IN_FIRE)
         || s.is(DamageTypes.ON_FIRE)
         || s.is(DamageTypes.IN_WALL)
         || s.is(DamageTypes.LAVA)
         || s.is(DamageTypes.DROWN)
         || s.is(DamageTypes.CACTUS)
         || s.is(DamageTypes.FALL)) {
         return false;
      } else if (super.hurt(s, amount)) {
         this.setHealth(0.0F);
         return true;
      } else {
         return false;
      }
   }

   protected void tickDeath() {
      if (++this.deathTime >= 4 && !this.level().isClientSide) {
         this.remove(RemovalReason.KILLED);
      }
   }

   public Component getName() {
      LivingEntity o = this.owner();
      return o != null ? o.getName() : super.getName();
   }

   public boolean isInvisible() {
      LivingEntity o = this.owner();
      return o != null ? o.isInvisible() : super.isInvisible();
   }

   public boolean isInvisibleTo(Player p) {
      LivingEntity o = this.owner();
      return o != p && (o != null ? o.isInvisibleTo(p) : super.isInvisibleTo(p));
   }

   public Iterable<ItemStack> getArmorSlots() {
      LivingEntity o = this.owner();
      return (Iterable<ItemStack>)(o != null ? o.getArmorSlots() : NonNullList.withSize(4, ItemStack.EMPTY));
   }

   public ItemStack getItemBySlot(EquipmentSlot slot) {
      LivingEntity o = this.owner();
      return o != null ? o.getItemBySlot(slot) : ItemStack.EMPTY;
   }

   public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
   }

   public HumanoidArm getMainArm() {
      LivingEntity o = this.owner();
      return o != null ? o.getMainArm() : HumanoidArm.RIGHT;
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity e) {
   }

   public boolean isAlliedTo(Entity e) {
      LivingEntity o = this.owner();
      return e == o || o != null && o.isAlliedTo(e) || super.isAlliedTo(e);
   }

   public boolean canDrownInFluidType(FluidType type) {
      return false;
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.discard();
   }

   public boolean shouldBeSaved() {
      return false;
   }
}
