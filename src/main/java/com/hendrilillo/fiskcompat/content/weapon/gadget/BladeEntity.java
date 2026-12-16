package com.hendrilillo.fiskcompat.content.weapon.gadget;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

public class BladeEntity extends AbstractArrow {
   private static final EntityDataAccessor<Boolean> STAR = SynchedEntityData.defineId(BladeEntity.class, EntityDataSerializers.BOOLEAN);
   public static final String BATARANG_PROFILE = "{\"damage\":8,\"types\":{\"SHURIKEN\":1},\"properties\":{\"DAMAGE_DROPOFF\":0.6,\"HIT_COOLDOWN\":0}}";
   private JsonObject profile;
   public float spin;
   public float prevSpin;
   private int groundTicks;

   public BladeEntity(EntityType<? extends BladeEntity> type, Level level) {
      super(type, level);
      this.pickup = Pickup.DISALLOWED;
   }

   public static BladeEntity shoot(LivingEntity owner, boolean star, JsonObject profile) {
      BladeEntity b = new BladeEntity((EntityType<? extends BladeEntity>)FiskContent.BLADE.get(), owner.level());
      b.entityData.set(STAR, star);
      b.setOwner(owner);
      b.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
      b.profile = profile;
      b.pickup = Pickup.DISALLOWED;
      b.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0.0F, b.velocity(), 1.0F);
      return b;
   }

   public boolean star() {
      return (Boolean)this.entityData.get(STAR);
   }

   private float velocity() {
      return this.star() ? 2.5F : 3.5F;
   }

   protected void defineSynchedData(Builder b) {
      super.defineSynchedData(b);
      b.define(STAR, false);
   }

   protected double getDefaultGravity() {
      return 0.03;
   }

   protected ItemStack getDefaultPickupItem() {
      return new ItemStack(Items.ARROW);
   }

   public void tick() {
      super.tick();
      this.prevSpin = this.spin;
      if (this.spin == 0.0F) {
         this.prevSpin = this.spin = this.random.nextFloat() * 100.0F;
      }

      if (!this.inGround) {
         this.spin = this.spin + (float)this.getDeltaMovement().length();
      }

      if (this.inGround && !this.level().isClientSide && ++this.groundTicks > 100) {
         this.discard();
      }
   }

   protected void tickDespawn() {
   }

   protected SoundEvent getDefaultHitGroundSoundEvent() {
      return SoundEvents.ARROW_HIT;
   }

   protected void onHitEntity(EntityHitResult hit) {
      Entity target = hit.getEntity();
      LivingEntity owner = this.getOwner() instanceof LivingEntity l ? l : null;
      float scale = Math.min((float)this.getDeltaMovement().length() / this.velocity() / 0.96F, 1.0F);
      DamageProfile p = DamageProfile.of(
         this.profile != null
            ? this.profile
            : JsonParser.parseString("{\"damage\":8,\"types\":{\"SHURIKEN\":1},\"properties\":{\"DAMAGE_DROPOFF\":0.6,\"HIT_COOLDOWN\":0}}").getAsJsonObject()
      );
      if (scale > 0.0F && owner != null && p.apply(target, owner, scale, DamageProfile.sourceFor(p, this, owner))) {
         this.playSound(SoundEvents.ARROW_HIT, 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
         this.discard();
      } else {
         this.setDeltaMovement(this.getDeltaMovement().scale(-0.1));
         this.setYRot(this.getYRot() + 180.0F);
         this.yRotO += 180.0F;
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("Star", this.star());
      if (this.profile != null) {
         tag.putString("DamageProfile", this.profile.toString());
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.entityData.set(STAR, tag.getBoolean("Star"));
      if (tag.contains("DamageProfile")) {
         try {
            this.profile = JsonParser.parseString(tag.getString("DamageProfile")).getAsJsonObject();
         } catch (Exception var3) {
         }
      }
   }
}
