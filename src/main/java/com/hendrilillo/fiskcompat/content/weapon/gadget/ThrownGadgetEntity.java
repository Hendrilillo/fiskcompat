package com.hendrilillo.fiskcompat.content.weapon.gadget;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowEntity;
import com.hendrilillo.fiskcompat.entity.PowerProjectile;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownGadgetEntity extends ThrowableProjectile {
   private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(ThrownGadgetEntity.class, EntityDataSerializers.BYTE);
   public static final String FREEZE_PROFILE = "{\"damage\":16,\"types\":{\"COLD\":0.5,\"EXPLOSION\":0.6}}";
   public static final String GRENADE_PROFILE = "{\"damage\":30,\"types\":{\"EXPLOSION\":1}}";
   private JsonObject profile;
   private boolean instant;
   private boolean affectsUser = true;
   private int fuse = 50;
   private float radius = 8.0F;
   private boolean resting;
   public float spinX;
   public float spinY;
   public float prevSpinX;
   public float prevSpinY;
   private final float angle = (float)(Math.random() * Math.PI * 2.0);

   public ThrownGadgetEntity(EntityType<? extends ThrownGadgetEntity> type, Level level) {
      super(type, level);
   }

   public static ThrownGadgetEntity shoot(LivingEntity owner, ThrownGadgetEntity.Kind kind, JsonObject json) {
      ThrownGadgetEntity t = new ThrownGadgetEntity((EntityType<? extends ThrownGadgetEntity>)FiskContent.THROWN_GADGET.get(), owner.level());
      t.entityData.set(KIND, (byte)kind.ordinal());
      t.setOwner(owner);
      t.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
      if (json != null) {
         if (json.has("damageProfile") && json.get("damageProfile").isJsonObject()) {
            t.profile = json.getAsJsonObject("damageProfile");
         }

         if (json.has("isInstant")) {
            t.instant = json.get("isInstant").getAsBoolean();
         }

         if (json.has("affectsUser")) {
            t.affectsUser = json.get("affectsUser").getAsBoolean();
         }

         if (json.has("fuseTime")) {
            t.fuse = Math.round(json.get("fuseTime").getAsFloat());
         }

         if (json.has("radius")) {
            t.radius = json.get("radius").getAsFloat();
         }
      }

      t.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0.0F, kind.speed, 1.0F);
      return t;
   }

   public ThrownGadgetEntity.Kind kind() {
      ThrownGadgetEntity.Kind[] all = ThrownGadgetEntity.Kind.values();
      return all[Mth.clamp((Byte)this.entityData.get(KIND), 0, all.length - 1)];
   }

   protected void defineSynchedData(Builder b) {
      b.define(KIND, (byte)0);
   }

   protected double getDefaultGravity() {
      return this.resting ? 0.0 : this.kind().gravity;
   }

   public void tick() {
      if (this.resting && this.level().noCollision(this, this.getBoundingBox().move(0.0, -0.05, 0.0))) {
         this.resting = false;
      }

      super.tick();
      if (this.level().isClientSide && this.kind() == ThrownGadgetEntity.Kind.GRENADE) {
         this.prevSpinX = this.spinX;
         this.prevSpinY = this.spinY;
         float v = (float)this.getDeltaMovement().length();
         this.spinX = this.spinX - v * Mth.cos(this.angle);
         this.spinY = this.spinY - v * Mth.sin(this.angle);
      }

      if (!this.level().isClientSide) {
         if (this.kind() == ThrownGadgetEntity.Kind.GRENADE && this.tickCount > this.fuse) {
            this.explode();
         } else if (this.kind() == ThrownGadgetEntity.Kind.FREEZE_GRENADE && this.tickCount > 1200) {
            this.discard();
         }
      }
   }

   protected boolean canHitEntity(Entity e) {
      return super.canHitEntity(e) && (this.kind() != ThrownGadgetEntity.Kind.GRENADE || !this.resting);
   }

   protected void onHit(HitResult hit) {
      if (this.kind() != ThrownGadgetEntity.Kind.GRENADE) {
         super.onHit(hit);
         if (this.level() instanceof ServerLevel sl && this.isAlive()) {
            Vec3 at = hit.getLocation();
            if (this.kind() == ThrownGadgetEntity.Kind.SMOKE_PELLET) {
               TrickArrowEntity.smokeExplosion(sl, at);
            } else {
               LivingEntity owner = this.getOwner() instanceof LivingEntity l ? l : null;
               DamageProfile p = DamageProfile.of(
                  this.profile != null ? this.profile : JsonParser.parseString("{\"damage\":16,\"types\":{\"COLD\":0.5,\"EXPLOSION\":0.6}}").getAsJsonObject()
               );
               PowerProjectile.freezeBlast(sl, at, 3.0F, owner, p, this);
            }

            this.discard();
         }
      } else if (this.instant) {
         this.setPos(hit.getLocation());
         if (!this.level().isClientSide) {
            this.explode();
         }
      } else {
         Vec3 v = this.getDeltaMovement();
         if (hit instanceof BlockHitResult bh) {
            Direction d = bh.getDirection();
            Vec3 at = hit.getLocation().add((double)d.getStepX() * 0.05, (double)d.getStepY() * 0.05, (double)d.getStepZ() * 0.05);
            this.setPos(at);
            v = new Vec3(
               d.getAxis() == Axis.X ? -v.x * 0.3 : v.x * 0.6, d.getAxis() == Axis.Y ? -v.y * 0.3 : v.y * 0.6, d.getAxis() == Axis.Z ? -v.z * 0.3 : v.z * 0.6
            );
            if (v.length() < 0.1 && d == Direction.UP) {
               v = Vec3.ZERO;
               this.resting = true;
            } else if (v.length() > 0.15) {
               this.playSound(SoundEvents.STONE_HIT, 0.5F, 1.5F);
            }
         } else if (hit instanceof EntityHitResult) {
            v = v.scale(-0.2);
         }

         this.setDeltaMovement(v);
      }
   }

   private void explode() {
      if (this.level() instanceof ServerLevel sl) {
         LivingEntity owner = this.getOwner() instanceof LivingEntity l ? l : null;
         DamageProfile p = DamageProfile.of(
            this.profile != null ? this.profile : JsonParser.parseString("{\"damage\":30,\"types\":{\"EXPLOSION\":1}}").getAsJsonObject()
         );
         Vec3 at = this.position();
         float r = this.radius;

         for (Entity e : sl.getEntities(this, new AABB(at, at).inflate((double)(r + 1.0F)))) {
            if (this.affectsUser || e != owner) {
               double d = Math.sqrt(e.distanceToSqr(at)) / (double)r;
               if (!(d > 1.0)) {
                  Vec3 dir = new Vec3(e.getX() - at.x, e.getEyeY() - at.y, e.getZ() - at.z);
                  if (dir.length() != 0.0) {
                     double impact = (1.0 - d) * (double)Explosion.getSeenPercent(at, e);
                     if (!(impact <= 0.0)) {
                        if (e instanceof LivingEntity) {
                           LivingEntity le = (LivingEntity)e;
                           if (owner != null && le != owner) {
                              p.apply(le, owner, (float)impact, DamageProfile.sourceFor(p, this, owner));
                           } else {
                              JsonObject j = this.profile != null
                                 ? this.profile
                                 : JsonParser.parseString("{\"damage\":30,\"types\":{\"EXPLOSION\":1}}").getAsJsonObject();
                              le.hurt(
                                 sl.damageSources().explosion(this, null), (float)(j.has("damage") ? j.get("damage").getAsDouble() * impact : 30.0 * impact)
                              );
                           }
                        }

                        double kb = e instanceof LivingEntity le ? impact * (1.0 - le.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE)) : impact;
                        e.setDeltaMovement(e.getDeltaMovement().add(dir.normalize().scale(kb)));
                        e.hurtMarked = true;
                     }
                  }
               }
            }
         }

         sl.playSound(
            null,
            at.x,
            at.y,
            at.z,
            (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(),
            SoundSource.BLOCKS,
            4.0F,
            (1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F) * 0.7F
         );
         sl.sendParticles(r >= 2.0F ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
         sl.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 30, (double)(r / 4.0F), (double)(r / 4.0F), (double)(r / 4.0F), 0.05);
         this.discard();
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putByte("Kind", (Byte)this.entityData.get(KIND));
      tag.putBoolean("Instant", this.instant);
      tag.putBoolean("AffectsUser", this.affectsUser);
      tag.putInt("FuseTime", this.fuse);
      tag.putFloat("Radius", this.radius);
      if (this.profile != null) {
         tag.putString("DamageProfile", this.profile.toString());
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.entityData.set(KIND, tag.getByte("Kind"));
      this.instant = tag.getBoolean("Instant");
      this.affectsUser = !tag.contains("AffectsUser") || tag.getBoolean("AffectsUser");
      if (tag.contains("FuseTime")) {
         this.fuse = tag.getInt("FuseTime");
      }

      if (tag.contains("Radius")) {
         this.radius = tag.getFloat("Radius");
      }

      if (tag.contains("DamageProfile")) {
         try {
            this.profile = JsonParser.parseString(tag.getString("DamageProfile")).getAsJsonObject();
         } catch (Exception var3) {
         }
      }
   }

   public static enum Kind {
      SMOKE_PELLET(0.025, 1.25F),
      FREEZE_GRENADE(0.05, 1.25F),
      GRENADE(0.075, 1.75F);

      final double gravity;
      final float speed;

      private Kind(double gravity, float speed) {
         this.gravity = gravity;
         this.speed = speed;
      }
   }
}
