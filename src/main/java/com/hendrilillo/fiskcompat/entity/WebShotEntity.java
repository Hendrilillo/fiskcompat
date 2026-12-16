package com.hendrilillo.fiskcompat.entity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.compat.ShipAnchor;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class WebShotEntity extends Entity implements IEntityWithComplexSpawn {
   private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(WebShotEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> HIT = SynchedEntityData.defineId(WebShotEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> SIDE = SynchedEntityData.defineId(WebShotEntity.class, EntityDataSerializers.BYTE);
   private static final ShipAnchor SHIP = ShipAnchor.define(WebShotEntity.class);
   private static final int IN_GROUND = 1;
   private static final int BOUNCED = 2;
   private static final ResourceLocation SLOW_ID = ResourceLocation.fromNamespaceAndPath("fiskcompat", "web_slowness");
   private static final Map<LivingEntity, Integer> SLOWNESS = new HashMap<>();
   private static final Map<LivingEntity, Boolean> SLOWED = new WeakHashMap<>();
   public WebShotEntity.Kind kind = WebShotEntity.Kind.IMPACT;
   private int shooterId = -1;
   private int shootSide = 0;
   private int lifespan = 120;
   private float shootYaw;
   private float shootPitch;
   private boolean velocityInitialized;
   private boolean localGround;
   private JsonObject profile;
   public float grappleTimer;
   public float prevGrappleTimer;
   public Vec3 hitOffset;
   public float yawOffset;
   private Vec3 localPlot;

   public WebShotEntity(EntityType<? extends WebShotEntity> type, Level level) {
      super(type, level);
   }

   public static WebShotEntity shoot(LivingEntity shooter, WebShotEntity.Kind kind, JsonObject profile, int side, int lifespan) {
      WebShotEntity e = new WebShotEntity((EntityType<? extends WebShotEntity>)ModEntities.WEB_SHOT.get(), shooter.level());
      e.kind = kind;
      e.profile = profile;
      e.shooterId = shooter.getId();
      e.shootSide = side;
      e.lifespan = lifespan;
      e.shootYaw = shooter.getYRot();
      e.shootPitch = shooter.getXRot();
      float f = (float)(side == 0 ? 1 : -1) * 0.17F;
      double x = shooter.getX() - (double)(Mth.cos(e.shootYaw * (float) (Math.PI / 180.0)) * f);
      double y = shooter.getBoundingBox().minY + (double)shooter.getBbHeight() * 0.8 - 0.1;
      double z = shooter.getZ() - (double)(Mth.sin(e.shootYaw * (float) (Math.PI / 180.0)) * f);
      e.moveTo(x, y, z, e.shootYaw, e.shootPitch);
      return e;
   }

   protected void defineSynchedData(Builder b) {
      b.define(FLAGS, (byte)0);
      b.define(HIT, -1);
      b.define(SIDE, (byte)1);
      SHIP.defineData(b);
   }

   private boolean flag(int f) {
      return ((Byte)this.entityData.get(FLAGS) & f) != 0;
   }

   private void setFlag(int f) {
      this.entityData.set(FLAGS, (byte)((Byte)this.entityData.get(FLAGS) | f));
   }

   public boolean inGround() {
      return this.flag(1) || this.localGround;
   }

   public Vec3 plotAnchor() {
      Vec3 v = SHIP.get(this.entityData);
      return v != null ? v : this.localPlot;
   }

   public int blockSide() {
      return (Byte)this.entityData.get(SIDE);
   }

   public Entity hitEntity() {
      int id = (Integer)this.entityData.get(HIT);
      return id < 0 ? null : this.level().getEntity(id);
   }

   public Entity getShooter() {
      return this.level().getEntity(this.shooterId);
   }

   public int lifespan() {
      return this.lifespan;
   }

   private float velocityFactor() {
      return this.kind == WebShotEntity.Kind.RICOCHET ? 6.0F : 7.5F;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public void tick() {
      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      super.tick();
      if (!this.velocityInitialized) {
         this.velocityInitialized = true;
         Random rand = new Random((long)this.getId());
         rand.setSeed(rand.nextLong());
         float f = (this.kind == WebShotEntity.Kind.RAPID ? 0.75F : 0.25F) * 8.0F;
         float yaw = (this.shootYaw + (0.5F - rand.nextFloat()) * f) * (float) (Math.PI / 180.0);
         float pitch = (this.shootPitch + (0.5F - rand.nextFloat()) * f) * (float) (Math.PI / 180.0);
         this.setDeltaMovement(
            new Vec3((double)(-Mth.sin(yaw) * Mth.cos(pitch)), (double)(-Mth.sin(pitch)), (double)(Mth.cos(yaw) * Mth.cos(pitch)))
               .scale((double)this.velocityFactor())
         );
      }

      this.prevGrappleTimer = this.grappleTimer;
      Entity hit = this.hitEntity();
      if ((this.inGround() || hit != null) && this.grappleTimer < 1.0F) {
         this.grappleTimer = Math.min(this.grappleTimer + 0.5F, 1.0F);
      }

      if (hit != null) {
         if (!hit.isAlive()) {
            if (!this.level().isClientSide) {
               this.discard();
            }

            return;
         }

         this.setPos(hit.getX(), hit.getBoundingBox().minY + (double)(hit.getBbHeight() / 2.0F), hit.getZ());
         this.setDeltaMovement(Vec3.ZERO);
         if (!this.level().isClientSide && this.hitOffset != null && this.hitOffset.y < 0.5 && hit instanceof LivingEntity le) {
            synchronized (SLOWNESS) {
               SLOWNESS.merge(le, 1, Integer::sum);
            }
         }
      } else if (!this.inGround()) {
         this.fly();
      } else {
         Vec3 plot = this.plotAnchor();
         if (plot != null) {
            if (!Sable.alive(this.level(), plot)) {
               if (!this.level().isClientSide) {
                  this.discard();
               }

               return;
            }

            this.setPos(Sable.toWorld(this.level(), plot));
         }
      }

      if (this.tickCount > this.lifespan && !this.level().isClientSide) {
         this.discard();
      }
   }

   private void fly() {
      Vec3 from = this.position();
      Vec3 motion = this.getDeltaMovement();
      Vec3 to = from.add(motion);
      BlockHitResult block = this.level().clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this));
      if (block.getType() != Type.MISS) {
         to = Sable.toWorld(this.level(), block.getLocation());
      }

      Entity shooter = this.getShooter();
      if (!this.level().isClientSide) {
         Entity best = null;
         double bestD = 0.0;
         AABB box = this.getBoundingBox().expandTowards(motion).inflate(1.0);

         for (Entity e : this.level()
            .getEntities(this, box, t -> t != shooter && t.isPickable() && !t.isSpectator() && !(t instanceof WebShotEntity) && !(t instanceof WebRopeEntity))) {
            Optional<Vec3> h = e.getBoundingBox().inflate(0.3).clip(from, to);
            if (!h.isEmpty()) {
               double d = from.distanceTo(h.get());
               if (best == null || d < bestD) {
                  best = e;
                  bestD = d;
               }
            }
         }

         if (best != null) {
            this.hitEntity(best, from.add(motion.normalize().scale(bestD)));
            if (!this.isAlive() || this.hitEntity() != null) {
               return;
            }
         }
      }

      if (block.getType() == Type.BLOCK) {
         this.hitBlock(block);
      } else {
         this.setPos(to.x, to.y, to.z);
         double drag = this.isInWater() ? 0.8 : 0.99;
         this.setDeltaMovement(this.getDeltaMovement().scale(drag).add(0.0, -0.02, 0.0));
      }
   }

   private void hitEntity(Entity target, Vec3 where) {
      Entity shooter = this.getShooter();
      if (this.kind == WebShotEntity.Kind.STICKY) {
         if (target instanceof LivingEntity le && target != shooter) {
            this.yawOffset = le.yBodyRot;
            Vec3 off = new Vec3(where.x - target.getX(), where.y - target.getBoundingBox().minY, where.z - target.getZ());
            double y = off.y;
            Vec3 h = new Vec3(off.x, 0.0, off.z);
            h = h.lengthSqr() > 0.0 ? h.normalize() : h;
            this.hitOffset = new Vec3(h.x, Math.max(Math.min(y, (double)target.getBbHeight() - 0.4), 0.0), h.z);
            this.entityData.set(HIT, target.getId());
            return;
         }
      } else {
         float vel = (float)this.getDeltaMovement().length();
         float dmg = Math.min(vel / this.velocityFactor() / 0.96F, 1.0F);
         if (!(dmg <= 0.0F)) {
            DamageProfile p = this.profile != null
               ? DamageProfile.of(this.profile)
               : DamageProfile.of(
                  JsonParser.parseString("{\"damage\":5.0,\"types\":{\"BLUNT\":1.0},\"properties\":{\"DAMAGE_DROPOFF\":0.4,\"HIT_COOLDOWN\":0}}")
                     .getAsJsonObject()
               );
            if (shooter instanceof LivingEntity ls && p.apply(target, ls, dmg)) {
               this.discard();
               return;
            }

            if (target.isAlive()) {
               this.setDeltaMovement(this.getDeltaMovement().scale(-0.1));
            }
         }
      }
   }

   private void hitBlock(BlockHitResult hit) {
      Direction dir = hit.getDirection();
      BlockPos pos = hit.getBlockPos();
      BlockState state = this.level().getBlockState(pos);
      if (this.kind == WebShotEntity.Kind.RICOCHET
         && !this.flag(2)
         && !state.getCollisionShape(this.level(), pos).isEmpty()
         && this.level().getBlockState(pos.relative(dir)).isAir()) {
         float f = 0.6F;
         Vec3 m = this.getDeltaMovement();
         Vec3 loc = hit.getLocation();
         if (Sable.inPlot(this.level(), loc)) {
            Vec3 n = Sable.normalToWorld(this.level(), loc, Vec3.atLowerCornerOf(dir.getNormal()));
            Sable.impulse(this.level(), loc, n.scale(n.dot(m)));
            this.setDeltaMovement(m.subtract(n.scale(2.0 * m.dot(n))).scale((double)f));
            this.setPos(Sable.toWorld(this.level(), loc));
         } else {
            this.setDeltaMovement(
               m.x * (double)(1 - Math.abs(dir.getStepX()) * 2) * (double)f,
               m.y * (double)(1 - Math.abs(dir.getStepY()) * 2) * (double)f,
               m.z * (double)(1 - Math.abs(dir.getStepZ()) * 2) * (double)f
            );
            this.setPos(loc);
         }

         if (!this.level().isClientSide) {
            this.setFlag(2);
            this.playSound(SoundEvents.SLIME_BLOCK_HIT, 1.0F, 0.75F + this.random.nextFloat() * 0.5F);
            if (this.level() instanceof ServerLevel sl) {
               sl.sendParticles(
                  new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState()),
                  this.getX(),
                  this.getY(),
                  this.getZ(),
                  4,
                  0.05,
                  0.05,
                  0.05,
                  0.05
               );
            }
         }
      } else {
         VoxelShape shape = state.getCollisionShape(this.level(), pos);
         AABB b = shape.isEmpty() ? new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0) : shape.bounds();
         double x = hit.getLocation().x;
         double y = hit.getLocation().y;
         double z = hit.getLocation().z;
         float w = this.getBbWidth();
         float h = this.getBbHeight();
         if (dir.getStepX() != 0) {
            x = (double)pos.getX() + (dir.getStepX() > 0 ? b.maxX : b.minX) + (double)((float)dir.getStepX() * w / 2.0F);
         }

         if (dir.getStepY() != 0) {
            y = (double)pos.getY() + (dir.getStepY() > 0 ? b.maxY : b.minY - (double)h);
         }

         if (dir.getStepZ() != 0) {
            z = (double)pos.getZ() + (dir.getStepZ() > 0 ? b.maxZ : b.minZ) + (double)((float)dir.getStepZ() * w / 2.0F);
         }

         if (Sable.inPlot(this.level(), pos)) {
            Vec3 plot = new Vec3(x, y, z);
            this.localPlot = plot;
            if (!this.level().isClientSide) {
               SHIP.set(this.entityData, plot);
            }

            Sable.impulse(this.level(), plot, this.getDeltaMovement().scale(0.5));
            Vec3 wp = Sable.toWorld(this.level(), plot);
            x = wp.x;
            y = wp.y;
            z = wp.z;
         }

         this.setPos(x, y, z);
         this.setDeltaMovement(Vec3.ZERO);
         this.localGround = true;
         if (!this.level().isClientSide) {
            this.entityData.set(SIDE, (byte)dir.get3DDataValue());
            this.setFlag(1);
         }
      }
   }

   public static void applySlowness(ServerLevel level) {
      Map<LivingEntity, Integer> now;
      synchronized (SLOWNESS) {
         now = new HashMap<>(SLOWNESS);
         SLOWNESS.clear();
      }

      for (LivingEntity e : new ArrayList<>(SLOWED.keySet())) {
         if (!now.containsKey(e) && e.level() == level) {
            AttributeInstance a = e.getAttribute(Attributes.MOVEMENT_SPEED);
            if (a != null) {
               a.removeModifier(SLOW_ID);
            }

            SLOWED.remove(e);
         }
      }

      now.forEach((ex, n) -> {
         SLOWED.put(ex, Boolean.TRUE);
         if (ex.level() == level) {
            AttributeInstance ax = ex.getAttribute(Attributes.MOVEMENT_SPEED);
            if (ax != null) {
               double d = (1.0 / (double)(1 + n) - 1.0) / 1.25;
               AttributeModifier cur = ax.getModifier(SLOW_ID);
               if (cur == null || cur.amount() != d) {
                  ax.removeModifier(SLOW_ID);
                  ax.addTransientModifier(new AttributeModifier(SLOW_ID, d, Operation.ADD_MULTIPLIED_TOTAL));
               }
            }
         }
      });
   }

   public void writeSpawnData(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.shooterId);
      buf.writeByte(this.kind.ordinal());
      buf.writeByte(this.shootSide);
      buf.writeVarInt(this.lifespan);
      buf.writeFloat(this.shootYaw);
      buf.writeFloat(this.shootPitch);
   }

   public void readSpawnData(RegistryFriendlyByteBuf buf) {
      this.shooterId = buf.readVarInt();
      this.kind = WebShotEntity.Kind.values()[Math.min(buf.readByte(), WebShotEntity.Kind.values().length - 1)];
      this.shootSide = buf.readByte();
      this.lifespan = buf.readVarInt();
      this.shootYaw = buf.readFloat();
      this.shootPitch = buf.readFloat();
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public static enum Kind {
      IMPACT,
      RAPID,
      RICOCHET,
      STICKY;

      private Kind() {
      }
   }
}
