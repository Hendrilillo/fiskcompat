package com.hendrilillo.fiskcompat.entity;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class PowerProjectile extends ThrowableProjectile {
   private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(PowerProjectile.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(PowerProjectile.class, EntityDataSerializers.INT);
   private DamageProfile profile = DamageProfile.of((JsonObject)null);
   private float radius;
   private float knockback;
   private boolean explosive;
   private boolean breakGlass;

   public PowerProjectile(EntityType<? extends PowerProjectile> type, Level level) {
      super(type, level);
   }

   public static PowerProjectile shoot(LivingEntity owner, PowerProjectile.Kind kind, DamageProfile profile) {
      PowerProjectile p = new PowerProjectile((EntityType<? extends PowerProjectile>)ModEntities.POWER_PROJECTILE.get(), owner.level());
      p.setOwner(owner);
      p.entityData.set(KIND, (byte)kind.ordinal());
      p.profile = profile;
      p.setPos(owner.getX(), owner.getEyeY() - (kind == PowerProjectile.Kind.SONIC_WAVE ? 0.2 : 0.1), owner.getZ());
      p.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0.0F, kind.speed, kind == PowerProjectile.Kind.SONIC_WAVE ? 1.0F : 1.0F);
      if (kind == PowerProjectile.Kind.SONIC_WAVE) {
         p.noCulling = true;
      }

      return p;
   }

   public PowerProjectile radius(float r) {
      this.radius = r;
      return this;
   }

   public PowerProjectile explosive(boolean b) {
      this.explosive = b;
      return this;
   }

   public PowerProjectile knockback(float k, boolean glass) {
      this.knockback = k;
      this.breakGlass = glass;
      return this;
   }

   public PowerProjectile color(int rgb) {
      this.entityData.set(COLOR, rgb);
      return this;
   }

   public PowerProjectile.Kind kind() {
      int i = (Byte)this.entityData.get(KIND);
      return PowerProjectile.Kind.values()[Mth.clamp(i, 0, PowerProjectile.Kind.values().length - 1)];
   }

   public int color() {
      return (Integer)this.entityData.get(COLOR);
   }

   protected void defineSynchedData(Builder b) {
      b.define(KIND, (byte)0);
      b.define(COLOR, -1);
   }

   protected double getDefaultGravity() {
      return (double)this.kind().gravity;
   }

   public float waveRadius(float pt) {
      float f = (float)this.tickCount + pt;
      return Math.max(f / (4.0F + f * f / 20.0F) - 0.25F, 0.125F);
   }

   public void tick() {
      super.tick();
      PowerProjectile.Kind k = this.kind();
      if (this.tickCount > k.life) {
         this.discard();
      } else if (!this.level().isClientSide) {
         if (k == PowerProjectile.Kind.SONIC_WAVE) {
            this.sonicTick();
         }
      } else {
         if (k == PowerProjectile.Kind.FIREBALL) {
            for (int i = 0; i < 2; i++) {
               this.level()
                  .addParticle(
                     ParticleTypes.FLAME,
                     this.xo + ((double)this.random.nextFloat() - 0.5) * 0.1,
                     this.yo + ((double)this.random.nextFloat() - 0.5) * 0.1,
                     this.zo + ((double)this.random.nextFloat() - 0.5) * 0.1,
                     ((double)this.random.nextFloat() - 0.5) * 0.2,
                     ((double)this.random.nextFloat() - 0.5) * 0.2,
                     ((double)this.random.nextFloat() - 0.5) * 0.2
                  );
               this.level()
                  .addParticle(
                     ParticleTypes.LARGE_SMOKE,
                     this.xo,
                     this.yo,
                     this.zo,
                     ((double)this.random.nextFloat() - 0.5) * 0.1,
                     ((double)this.random.nextFloat() - 0.5) * 0.1,
                     ((double)this.random.nextFloat() - 0.5) * 0.1
                  );
            }
         }
      }
   }

   private void sonicTick() {
      if (this.tickCount < this.k().life - 4) {
         float r = this.waveRadius(0.0F);
         AABB box = this.getBoundingBox().inflate((double)r);
         Entity owner = this.getOwner();
         if (this.breakGlass && this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            for (BlockPos pos : BlockPos.betweenClosed(
               Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ), Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ)
            )) {
               BlockState state = this.level().getBlockState(pos);
               if ((state.is(BlockTags.IMPERMEABLE) || state.is(Blocks.GLASS_PANE) || state.is(net.neoforged.neoforge.common.Tags.Blocks.GLASS_PANES))
                  && this.random.nextInt(10 * Math.max(1, Mth.ceil(Math.sqrt(this.distanceToSqr(Vec3.atCenterOf(pos)))))) == 0) {
                  this.level().destroyBlock(pos, true, owner);
               }
            }
         }

         for (Entity e : this.level()
            .getEntities(this, box, ex -> ex != owner && (!(ex instanceof PowerProjectile pp) || pp.kind() != PowerProjectile.Kind.SONIC_WAVE))) {
            if (e instanceof PowerProjectile pp && pp.kind() == PowerProjectile.Kind.ICICLE) {
               pp.shatter();
               continue;
            }

            if (e instanceof LivingEntity && owner instanceof LivingEntity lo) {
               float f = 1.0F - (float)this.tickCount / (float)this.k().life * 0.6F;
               this.profile.apply(e, lo, f, DamageProfile.sourceFor(this.profile, this, lo));
            }

            float mass = e.getBbWidth() * e.getBbWidth() * e.getBbHeight();
            float f = this.knockback / Mth.sqrt(Math.max(mass, 0.01F)) * (1.0F - (float)this.tickCount / (float)this.k().life);
            Vec3 v = this.getDeltaMovement();
            e.push(v.x * (double)f, v.y * (double)f, v.z * (double)f);
            e.hurtMarked = true;
         }
      }
   }

   private PowerProjectile.Kind k() {
      return this.kind();
   }

   public void shatter() {
      this.level().playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1.0F, 0.9F + this.random.nextFloat() * 0.1F);
      if (this.level() instanceof ServerLevel sl) {
         sl.sendParticles(
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), this.getX(), this.getY(), this.getZ(), 8, 0.1, 0.1, 0.1, 0.05
         );
      }

      this.discard();
   }

   protected boolean canHitEntity(Entity target) {
      return super.canHitEntity(target) && !(target instanceof PowerProjectile);
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (!this.level().isClientSide) {
         PowerProjectile.Kind k = this.kind();
         Entity target = hit.getEntity();
         LivingEntity owner = this.getOwner() instanceof LivingEntity l ? l : null;
         if (owner == null) {
            this.discard();
         } else {
            switch (k) {
               case FIREBALL:
                  this.explode(hit.getLocation(), target);
                  break;
               case ICICLE:
                  if (this.random.nextBoolean()) {
                     target.invulnerableTime = 0;
                  }

                  this.profile.apply(target, owner, 1.0F, DamageProfile.sourceFor(this.profile, this, owner));
                  this.shatter();
                  break;
               case SPIKE:
                  if (this.random.nextBoolean()) {
                     target.invulnerableTime = 0;
                  }

                  if (this.profile.apply(target, owner, 1.0F, DamageProfile.sourceFor(this.profile, this, owner))) {
                     this.discard();
                  }
                  break;
               case ENERGY_BOLT:
                  target.invulnerableTime = 0;
                  this.profile.apply(target, owner, 1.0F, DamageProfile.sourceFor(this.profile, this, owner));
                  this.boltImpact(hit.getLocation());
               case SONIC_WAVE:
               default:
                  break;
               case COLD_BALL:
                  this.freezeExplosion(hit.getLocation());
            }
         }
      }
   }

   private void freezeExplosion(Vec3 at) {
      if (this.level() instanceof ServerLevel sl) {
         freezeBlast(sl, at, Math.max(1.0F, this.radius) + 1.0F, this.getOwner() instanceof LivingEntity l ? l : null, this.profile, this);
      }

      this.discard();
   }

   public static void freezeBlast(ServerLevel sl, Vec3 at, float r, LivingEntity owner, DamageProfile profile, Entity direct) {
      for (Entity e : sl.getEntities(direct, new AABB(at, at).inflate((double)r))) {
         if (e instanceof LivingEntity) {
            LivingEntity le = (LivingEntity)e;
            if (!(e.distanceToSqr(at) > (double)(r * r))) {
               if (owner != null) {
                  profile.apply(le, owner, 1.0F, DamageProfile.sourceFor(profile, direct, owner));
               }

               le.setTicksFrozen(Math.max(le.getTicksFrozen(), le.getTicksRequiredToFreeze() + 100));
            }
         }
      }

      if (sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         BlockPos c = BlockPos.containing(at);
         int ri = (int)Math.ceil((double)r);

         for (BlockPos p : BlockPos.betweenClosed(c.offset(-ri, -ri, -ri), c.offset(ri, ri, ri))) {
            if (!(p.distToCenterSqr(at) > (double)(r * r))) {
               BlockState st = sl.getBlockState(p);
               if (st.getFluidState().is(FluidTags.WATER) && st.getFluidState().isSource()) {
                  sl.setBlockAndUpdate(p, Blocks.ICE.defaultBlockState());
               } else if (st.canBeReplaced() && !st.liquid() && Blocks.SNOW.defaultBlockState().canSurvive(sl, p) && st.isAir()) {
                  sl.setBlockAndUpdate(p, Blocks.SNOW.defaultBlockState());
               }
            }
         }
      }

      sl.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 40, (double)(r / 2.0F), (double)(r / 2.0F), (double)(r / 2.0F), 0.05);
      sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), at.x, at.y, at.z, 20, 0.3, 0.3, 0.3, 0.1);
      sl.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (!this.level().isClientSide) {
         Vec3 at = Sable.toWorld(this.level(), hit.getLocation());
         Sable.impulse(this.level(), hit.getLocation(), this.getDeltaMovement().scale(1.0));
         switch (this.kind()) {
            case FIREBALL:
               this.explode(at, null);
               break;
            case ICICLE:
               this.shatter();
               break;
            case SPIKE:
               this.discard();
               break;
            case ENERGY_BOLT:
               this.boltImpact(at);
               break;
            case SONIC_WAVE:
               this.discard();
               break;
            case COLD_BALL:
               this.freezeExplosion(at);
         }
      }
   }

   private void boltImpact(Vec3 at) {
      if (this.explosive) {
         this.level().explode(this.getOwner(), at.x, at.y, at.z, 1.25F, ExplosionInteraction.NONE);
      } else if (this.level() instanceof ServerLevel sl) {
         sl.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 8, 0.05, 0.05, 0.05, 0.02);
      }

      this.discard();
   }

   private void explode(Vec3 at, Entity direct) {
      LivingEntity owner = this.getOwner() instanceof LivingEntity l ? l : null;
      if (owner != null) {
         float dmg = this.profile.damage;
         if (direct != null) {
            this.profile.apply(direct, owner, 1.0F, DamageProfile.sourceFor(this.profile, this, owner));
         }

         int r = Mth.ceil(this.radius);

         for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-r, -r, -r), BlockPos.containing(at).offset(r, r, r))) {
            if (at.distanceToSqr(Vec3.atCenterOf(pos)) < (double)(this.radius * this.radius) && this.level().getBlockState(pos).is(Blocks.SNOW)) {
               this.level().removeBlock(pos, false);
            }
         }

         for (Entity e : this.level().getEntities(this, new AABB(at, at).inflate((double)this.radius))) {
            if (e != owner && e != direct) {
               double dist = e.getBoundingBox().getCenter().distanceTo(at);
               if (!(dist > (double)this.radius)) {
                  float f = (float)(1.0 - dist / (double)this.radius);
                  this.profile.apply(e, owner, Math.max(dmg * f, 1.0F) / Math.max(dmg, 0.01F), DamageProfile.sourceFor(this.profile, this, owner));
               }
            }
         }
      }

      if (this.level() instanceof ServerLevel sl) {
         sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 60, 0.75, 0.75, 0.75, 0.1);
         sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
      }

      this.level().playSound(null, at.x, at.y, at.z, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.5F, 0.9F);
      this.discard();
   }

   public boolean isOnFire() {
      return false;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public static enum Kind {
      FIREBALL(1.5F, 0.01F, 1200),
      ICICLE(4.0F, 0.025F, 200),
      SPIKE(4.5F, 0.0175F, 200),
      ENERGY_BOLT(4.0F, 0.001F, 120),
      SONIC_WAVE(1.0F, 0.0F, 15),
      COLD_BALL(1.5F, 0.03F, 1200);

      public final float speed;
      public final float gravity;
      public final int life;

      private Kind(float speed, float gravity, int life) {
         this.speed = speed;
         this.gravity = gravity;
         this.life = life;
      }
   }
}
