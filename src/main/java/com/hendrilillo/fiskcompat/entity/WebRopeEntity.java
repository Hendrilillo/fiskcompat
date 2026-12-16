package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.anim.PlayerAnim;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.compat.ShipAnchor;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroAttributes;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.ServerMotion;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import java.util.Iterator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class WebRopeEntity extends Entity implements IEntityWithComplexSpawn {
   private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(WebRopeEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(WebRopeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> HOOKED = SynchedEntityData.defineId(WebRopeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> SIDE = SynchedEntityData.defineId(WebRopeEntity.class, EntityDataSerializers.BYTE);
   private static final ShipAnchor SHIP = ShipAnchor.define(WebRopeEntity.class);
   public static final double SHIP_PULL_MASS = 1.5;
   private static final int DISCONNECTED = 1;
   private static final int CUT = 2;
   private static final int IN_GROUND = 4;
   public PlayerAnim animation;
   public boolean isPullWeb;
   public float pullRange;
   public float targetLength = -1.0F;
   private int shooterId = -1;
   private Entity shooter;
   private Vec3 prevShooterPos;
   private boolean velocityInitialized;
   private float shootYaw;
   private float shootPitch;
   public int pullTicks;
   public int ticksDetached;
   public int rappelDirection;
   public float tension = 1.0F;
   public float prevTension;
   public float grappleTimer;
   public float prevGrappleTimer;
   private Vec3 endMotion = Vec3.ZERO;
   public double endX;
   public double endY;
   public double endZ;
   public double prevEndX;
   public double prevEndY;
   public double prevEndZ;
   private boolean localGround;
   private Vec3 localPlot;

   public WebRopeEntity(EntityType<? extends WebRopeEntity> type, Level level) {
      super(type, level);
      this.noCulling = true;
   }

   public static WebRopeEntity shoot(LivingEntity shooter, PlayerAnim anim, boolean pull, float range) {
      WebRopeEntity e = new WebRopeEntity((EntityType<? extends WebRopeEntity>)ModEntities.WEB_ROPE.get(), shooter.level());
      e.shooter = shooter;
      e.shooterId = shooter.getId();
      e.animation = anim;
      e.isPullWeb = pull;
      e.pullRange = range;
      e.shootYaw = shooter.getYRot();
      e.shootPitch = shooter.getXRot();
      double x = shooter.getX() - (double)Mth.cos(e.shootYaw * (float) (Math.PI / 180.0)) * 0.16;
      double y = shooter.getEyeY() - 0.1;
      double z = shooter.getZ() - (double)Mth.sin(e.shootYaw * (float) (Math.PI / 180.0)) * 0.16;
      e.moveTo(x, y, z, e.shootYaw, e.shootPitch);
      return e;
   }

   protected void defineSynchedData(Builder b) {
      b.define(FLAGS, (byte)0);
      b.define(LENGTH, -1.0F);
      b.define(HOOKED, -1);
      b.define(SIDE, (byte)1);
      SHIP.defineData(b);
   }

   private boolean flag(int f) {
      return ((Byte)this.entityData.get(FLAGS) & f) != 0;
   }

   private void setFlag(int f, boolean on) {
      byte b = (Byte)this.entityData.get(FLAGS);
      this.entityData.set(FLAGS, (byte)(on ? b | f : b & ~f));
   }

   public boolean isDisconnected() {
      return this.flag(1);
   }

   public void setDisconnected(boolean b) {
      this.setFlag(1, b);
   }

   public boolean isCut() {
      return this.flag(2);
   }

   public boolean inGround() {
      return this.flag(4);
   }

   public float getLength() {
      return (Float)this.entityData.get(LENGTH);
   }

   public void setLength(float l) {
      this.entityData.set(LENGTH, l);
   }

   public int blockSide() {
      return (Byte)this.entityData.get(SIDE);
   }

   public Vec3 plotAnchor() {
      Vec3 v = SHIP.get(this.entityData);
      return v != null ? v : this.localPlot;
   }

   private void setPlotAnchor(Vec3 v) {
      this.localPlot = v;
      if (!this.level().isClientSide) {
         SHIP.set(this.entityData, v);
      }
   }

   private void followShip() {
      Vec3 plot = this.plotAnchor();
      if (plot != null) {
         if (!Sable.alive(this.level(), plot)) {
            if (!this.level().isClientSide) {
               this.setPlotAnchor(null);
               this.setDisconnected(true);
            }
         } else {
            Vec3 w = Sable.toWorld(this.level(), plot);
            this.setPos(w.x, w.y, w.z);
         }
      }
   }

   public Entity getShooter() {
      if (this.shooter == null || this.shooter.isRemoved() && this.shooter.getId() != this.shooterId) {
         this.shooter = this.level().getEntity(this.shooterId);
      }

      return this.shooter;
   }

   public Entity hooked() {
      int id = (Integer)this.entityData.get(HOOKED);
      return id < 0 ? null : this.level().getEntity(id);
   }

   private void hook(Entity e) {
      this.entityData.set(HOOKED, e == null ? -1 : e.getId());
   }

   public boolean isDetached() {
      return this.isPullWeb && (this.inGround() || this.hooked() != null) || this.isDisconnected();
   }

   public boolean rappel(int direction) {
      if (this.getLength() != -1.0F) {
         if (direction > 0 && this.targetLength != -1.0F && this.targetLength <= 0.5F) {
            return false;
         }

         direction = Mth.clamp(this.rappelDirection + direction, -1, 1);
         if (this.rappelDirection != direction) {
            this.rappelDirection = direction;
            return true;
         }
      }

      return false;
   }

   public double getShooterVelocity() {
      Entity s = this.getShooter();
      return this.prevShooterPos != null && s != null ? this.prevShooterPos.distanceTo(s.getBoundingBox().getCenter()) : 0.0;
   }

   public boolean isPickable() {
      return this.hooked() != null;
   }

   public boolean hurt(DamageSource source, float amount) {
      Entity s = this.getShooter();
      if (source.getEntity() != null && s != null && source.getEntity() != s && this.isPickable()) {
         this.hook(null);
         this.setFlag(2, true);
         if (!this.level().isClientSide) {
            this.playSound(SoundEvents.SHEEP_SHEAR, 1.0F, 1.0F);
         }
      }

      return false;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 16384.0;
   }

   public void tick() {
      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      super.tick();
      this.prevGrappleTimer = this.grappleTimer;
      Entity s = this.getShooter();
      if (s != null && s.isAlive()) {
         if (!this.inGround() && !this.localGround && this.hooked() == null) {
            this.fly(s);
         }

         if (this.isAlive()) {
            if (this.inGround() || this.localGround) {
               this.followShip();
            }

            this.updateInternal(s);
            if (this.tickCount > 6000 && !this.level().isClientSide) {
               this.discard();
            }
         }
      } else {
         if (!this.level().isClientSide && (s == null && this.tickCount > 2 || s != null)) {
            this.discard();
         }
      }
   }

   private void fly(Entity s) {
      Vec3 from = this.position();
      Vec3 motion = this.getDeltaMovement();
      Vec3 to = from.add(motion);
      BlockHitResult block = this.level().clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this));
      if (block.getType() != Type.MISS) {
         to = Sable.toWorld(this.level(), block.getLocation());
      }

      EntityHitResult ent = null;
      if (!this.level().isClientSide) {
         AABB box = this.getBoundingBox().expandTowards(motion).inflate(1.0);
         double best = 0.0;

         for (Entity e : this.level().getEntities(this, box, t -> t != s && !(t instanceof WebRopeEntity) && t.isPickable() && !t.isSpectator())) {
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.3).clip(from, to);
            if (!hit.isEmpty()) {
               double d = from.distanceTo(hit.get());
               if (ent == null || d < best) {
                  ent = new EntityHitResult(e, hit.get());
                  best = d;
               }
            }
         }
      }

      if (ent != null) {
         this.onImpactEntity(ent.getEntity());
      } else if (block.getType() == Type.BLOCK) {
         this.onImpactBlock(block);
         return;
      }

      this.setPos(to.x, to.y, to.z);
      if (this.hooked() == null) {
         double drag = this.isInWater() ? 0.8 : 0.99;
         this.setDeltaMovement(motion.scale(drag).add(0.0, -0.01, 0.0));
      }
   }

   private void onImpactBlock(BlockHitResult hit) {
      if (this.isPullWeb && this.isDisconnected()) {
         this.endMotion = this.getDeltaMovement();
      }

      Direction dir = hit.getDirection();
      BlockPos pos = hit.getBlockPos();
      BlockState state = this.level().getBlockState(pos);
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
         y = (double)pos.getY() + (dir.getStepY() > 0 ? b.maxY + 0.03125 : b.minY - (double)h);
      }

      if (dir.getStepZ() != 0) {
         z = (double)pos.getZ() + (dir.getStepZ() > 0 ? b.maxZ : b.minZ) + (double)((float)dir.getStepZ() * w / 2.0F);
      }

      if (Sable.inPlot(this.level(), pos)) {
         Vec3 plot = new Vec3(x, y, z);
         this.setPlotAnchor(plot);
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
         this.setFlag(4, true);
      }
   }

   private void onImpactEntity(Entity e) {
      if (!this.level().isClientSide && this.hooked() == null && e != this.getShooter() && !(e instanceof WebRopeEntity)) {
         if (canBeHeld(e)) {
            this.hook(e);
         }
      }
   }

   private static boolean canBeHeld(Entity e) {
      return e.isAlive() && (!(e instanceof Player p) || !p.isCreative()) && !e.isSpectator();
   }

   private void updateInternal(Entity s) {
      if (!this.velocityInitialized) {
         this.velocityInitialized = true;
         float yaw = this.shootYaw * (float) (Math.PI / 180.0);
         float pitch = this.shootPitch * (float) (Math.PI / 180.0);
         Vec3 dir = new Vec3((double)(-Mth.sin(yaw) * Mth.cos(pitch)), (double)(-Mth.sin(pitch)), (double)(Mth.cos(yaw) * Mth.cos(pitch)));
         if (!this.inGround()) {
            this.setDeltaMovement(dir.scale(12.0));
         }

         if (this.animation != null && this.level().isClientSide) {
            AnimState st = AnimState.of(s);
            st.removeIf(PlayerAnim.SWINGS);
            AnimState.add(s, this.animation == PlayerAnim.SWING_LEFT ? PlayerAnim.SWING_SHOOT_LEFT : PlayerAnim.SWING_SHOOT_RIGHT, 15, null, 0, false);
            AnimState.add(s, this.animation, -1, null, 0, false);
         }
      }

      if (!this.isDisconnected()) {
         if (!this.isPullWeb && !WebSwinging.canSwing(s)) {
            if (!this.level().isClientSide) {
               this.setDisconnected(true);
            }
         } else {
            if (!this.level().isClientSide) {
               for (WebRopeEntity r : this.level().getEntitiesOfClass(WebRopeEntity.class, s.getBoundingBox().inflate(256.0))) {
                  if (r != this && r.tickCount > this.tickCount && !r.isDisconnected() && r.getShooter() == s) {
                     r.setDisconnected(true);
                  }
               }
            }

            this.prevShooterPos = s.getBoundingBox().getCenter();
         }
      }

      this.prevTension = this.tension;
      Entity hooked = this.hooked();
      if ((this.inGround() || hooked != null) && this.grappleTimer < 1.0F) {
         this.grappleTimer = Math.min(this.grappleTimer + 0.5F, 1.0F);
      }

      if (hooked != null) {
         if (hooked.isAlive() && canBeHeld(hooked)) {
            double dx = s.getX() - hooked.getX();
            double dz = s.getZ() - hooked.getZ();
            double off = (double)(-(hooked.getBbWidth() + this.getBbWidth()) / 4.0F);
            double ang = -(Math.atan2(dz, dx) + (Math.PI / 2));
            Vec3 v = new Vec3(0.0, 0.0, off).yRot((float)ang);
            this.setPos(hooked.getX() + v.x, hooked.getY() + (double)((hooked.getBbHeight() - this.getBbHeight()) / 2.0F), hooked.getZ() + v.z);
            this.setDeltaMovement(Vec3.ZERO);
            if (!this.isPullWeb && !this.isDisconnected() && !(hooked instanceof Player) && !this.level().isClientSide) {
               this.updateHookedEntity(hooked);
            }
         } else if (!this.level().isClientSide) {
            this.hook(null);
            this.setFlag(2, true);
         }
      }

      if (this.getLength() < 0.0F && (this.isPullWeb || hooked == null) && (this.inGround() || hooked != null)) {
         this.setLength((float)Math.sqrt(this.distanceToSqr(s.getX(), s.getBoundingBox().minY + (double)s.getBbHeight(), s.getZ())));
      }

      if (this.rappelDirection != 0) {
         if (num(s, "fiskheroes:web_rappel_timer") < 1.0) {
            this.rappelDirection = 0;
         }

         if (this.targetLength == -1.0F) {
            this.targetLength = this.getLength();
         }

         float f = Math.max(this.targetLength - 0.1F * (float)this.rappelDirection, 0.5F);
         if (this.targetLength != f) {
            this.targetLength = f;
         } else {
            this.rappelDirection = 0;
         }
      }

      if (this.targetLength != -1.0F && !this.level().isClientSide) {
         this.setLength(this.targetLength + (this.targetLength - this.getLength()) / 10.0F);
         if (s.onGround()) {
            this.setDisconnected(true);
         }
      }

      if (this.isDetached()) {
         if (this.ticksDetached == 0) {
            this.endX = s.getX();
            this.endY = s.getY();
            this.endZ = s.getZ();
            if (!this.isPullWeb || !this.inGround() && hooked == null) {
               this.endMotion = s.getDeltaMovement();
            }
         }

         this.prevEndX = this.endX;
         this.prevEndY = this.endY;
         this.prevEndZ = this.endZ;
         if (!this.inGround() && this.isDisconnected()) {
            this.applyMotion(this, this.getX(), this.getY(), this.getZ(), this.endX, this.endY, this.endZ, 0.0F, 0.0F);
         }

         Vec3 a = new Vec3(this.endX, this.endY, this.endZ);
         Vec3 b = a.add(this.endMotion);
         BlockHitResult hit = Sable.clip(this.level(), new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, this));
         if (hit.getType() == Type.BLOCK) {
            this.endMotion = this.endMotion.scale(-0.3);
         }

         double d = 0.7;
         if (this.inGround()) {
            this.endMotion = this.endMotion.scale(d).add(0.0, -0.02, 0.0);
         }

         this.setDeltaMovement(this.getDeltaMovement().scale(d).add(0.0, -0.01, 0.0));
         this.endX = this.endX + this.endMotion.x;
         this.endY = this.endY + this.endMotion.y;
         this.endZ = this.endZ + this.endMotion.z;
         if (++this.ticksDetached > 60) {
            this.discard();
         }
      } else if (this.isPullWeb && !this.level().isClientSide && this.distanceToSqr(s) > (double)(this.pullRange * this.pullRange)) {
         this.setDisconnected(true);
      }

      double length = this.isDetached()
         ? Math.sqrt(this.distanceToSqr(this.endX, this.endY, this.endZ))
         : Math.sqrt(
            this.distanceToSqr(
               s.getX(), s.getBoundingBox().minY + (double)(!this.isPullWeb && hooked == null ? s.getBbHeight() : s.getBbHeight() / 2.0F), s.getZ()
            )
         );
      float target = this.inGround() ? (float)Math.min((length + 1.0) / (double)this.getLength(), 1.0) : 1.0F;
      this.tension = this.tension - (this.tension - target) / 4.0F;
   }

   private static double num(Entity e, String var) {
      return DataStore.get(e, var) instanceof Number n ? n.doubleValue() : 0.0;
   }

   private void updateHookedEntity(Entity e) {
      Entity s = this.getShooter();
      if (s != null) {
         if (this.tickCount > 10 && s instanceof LivingEntity ls && ls.attackAnim > 0.0F) {
            double d0 = s.getX() - this.getX();
            double d1 = s.getY() - this.getY();
            double d2 = s.getZ() - this.getZ();
            double d3 = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
            e.setDeltaMovement(e.getDeltaMovement().add(d0 / d3 * 2.0, d1 / d3 * 1.5, d2 / d3 * 2.0));
            e.hurtMarked = true;
            if (!this.level().isClientSide) {
               this.setDisconnected(true);
            }

            return;
         }

         double px = s.getX();
         double py = s.getBoundingBox().minY + (double)(s.getBbHeight() / 2.0F);
         double pz = s.getZ();
         if (this.getLength() < 0.0F) {
            this.setLength((float)Math.sqrt(this.distanceToSqr(px, py, pz)));
         }

         Vec3 v = this.restrictMotion(px, py, pz, e.getX(), e.getY() + (double)(e.getBbHeight() / 2.0F), e.getZ(), 0.2);
         if (v != null) {
            e.move(MoverType.SELF, v);
            e.setDeltaMovement(e.getDeltaMovement().add(v));
            e.hurtMarked = true;
            e.fallDistance = 0.0F;
         }
      }
   }

   public void updateAll(Player player) {
      if (!this.isDisconnected() && this.isAlive()) {
         Entity s = this.getShooter();
         boolean controls = player.isControlledByLocalInstance();
         if (!this.level().isClientSide && !this.isPullWeb && player == s && !WebSwinging.canSwing(player)) {
            this.setDisconnected(true);
         } else {
            Entity hooked = this.hooked();
            if (!this.level().isClientSide && player == s && !this.isPullWeb && hooked == null && this.inGround() && player.attackAnim <= 0.0F) {
               this.shipTension(player);
            }

            if (!this.isPullWeb && hooked != null) {
               if (player == hooked && controls) {
                  this.updateHookedEntity(player);
               }
            } else if (player == s) {
               if (this.isPullWeb) {
                  if (hooked != null && ++this.pullTicks <= 10) {
                     Vec3 src = player.getBoundingBox().getCenter();
                     Vec3 v = hooked.getBoundingBox().getCenter().subtract(src).normalize().scale(0.5);
                     if (controls) {
                        player.setDeltaMovement(player.getDeltaMovement().add(v));
                        player.fallDistance = 0.0F;
                     }

                     if (!this.level().isClientSide) {
                        this.zipImpact(player, src);
                     }
                  } else if (this.inGround() && ++this.pullTicks <= 5) {
                     Entity e = player;
                     double d1 = 0.4;
                     if (hooked != null) {
                        e = hooked;
                        d1 *= -0.7;
                     }

                     Vec3 vx = new Vec3(this.getX() - player.getX(), this.getY() - player.getY(), this.getZ() - player.getZ()).normalize().scale(d1);
                     if (!this.level().isClientSide && e == player) {
                        Sable.impulse(this.level(), this.plotAnchor(), vx.scale(-30.0));
                     }

                     if (e == player ? controls : !this.level().isClientSide) {
                        e.setDeltaMovement(e.getDeltaMovement().add(vx.x, vx.y + 0.15, vx.z));
                        e.fallDistance = 0.0F;
                        e.hurtMarked = true;
                     }
                  }
               } else if (player.attackAnim > 0.0F && this.tickCount > 10) {
                  if (this.inGround()) {
                     if (controls) {
                        Vec3 m = player.getDeltaMovement();
                        Vec3 vxx = new Vec3(m.x, m.y + Mth.clamp((this.getY() - player.getY()) * 0.1, -1.0, 1.0), m.z);
                        player.setDeltaMovement(m.scale(0.9).add(vxx));
                        if (!player.onGround() && this.prevShooterPos != null && this.prevShooterPos.distanceToSqr(player.getBoundingBox().getCenter()) > 2.0) {
                           PlayerAnim anim = PlayerAnim.SWING_TRICK;
                           if (this.animation != PlayerAnim.SWING_DEFAULT && this.random.nextDouble() > 0.3) {
                              anim = this.animation == PlayerAnim.SWING_RIGHT ? PlayerAnim.SWING_TRICK_RIGHT : PlayerAnim.SWING_TRICK_LEFT;
                           }

                           double f = Math.sqrt(this.prevShooterPos.distanceToSqr(player.getX(), this.prevShooterPos.y, player.getZ()));
                           AnimState.add(player, anim, (int)(30.0 - Math.min(f + 0.5, 3.0) * 4.0), PlayerAnim.SWING_DIVE, 5, true);
                           Net.clientSound(player, "fiskheroes:web_swinging", "RELEASE");
                        }
                     }

                     if (!this.level().isClientSide) {
                        this.pullLever(player);
                     }
                  }

                  if (!this.level().isClientSide || controls) {
                     this.setDisconnected(true);
                  }
               } else if (this.inGround() && controls) {
                  if (this.tension >= 1.0F) {
                     player.fallDistance = 0.0F;
                  }

                  this.applyMotion(
                     player, this.getX(), this.getY(), this.getZ(), player.getX(), player.getBoundingBox().maxY, player.getZ(), player.xxa, player.zza
                  );
               }
            }
         }
      }
   }

   private void shipTension(Player player) {
      Vec3 plot = this.plotAnchor();
      if (plot != null && !this.level().isClientSide && !player.onGround()) {
         Vec3 anchor = this.position();
         Vec3 body = new Vec3(player.getX(), player.getBoundingBox().maxY, player.getZ());
         Vec3 d = body.subtract(anchor);
         double len = d.length();
         double rope = (double)this.getLength();
         if (!(rope <= 0.0) && !(len < rope * 0.97) && !(len < 0.5)) {
            Vec3 dir = d.scale(1.0 / len);
            Vec3 vel = ServerMotion.velocity(player).subtract(Sable.velocity(this.level(), plot));
            Vec3 perp = vel.subtract(dir.scale(vel.dot(dir)));
            double t = Math.max(0.0, -0.08 * dir.y) + perp.lengthSqr() / len;
            Sable.impulse(this.level(), plot, dir.scale(t * 20.0 * 1.5));
         }
      }
   }

   private void pullLever(Player player) {
      BlockPos pos = this.blockPosition();
      AABB box = this.getBoundingBox();
      Vec3 plot = this.plotAnchor();
      if (plot != null) {
         pos = BlockPos.containing(plot);
         box = box.move(plot.subtract(this.position()));
      }

      BlockState state = this.level().getBlockState(pos);
      if (state.getBlock() instanceof LeverBlock lever && state.getShape(this.level(), pos).bounds().move(pos).intersects(box)) {
         lever.pull(state, this.level(), pos, player);
      }
   }

   private void zipImpact(Player player, Vec3 src) {
      Entity target = null;
      Iterator vel3 = this.level().getEntities(player, player.getBoundingBox(), t -> t.isPickable() && !(t instanceof WebRopeEntity)).iterator();
      if (vel3.hasNext()) {
         Entity t = (Entity)vel3.next();
         target = t;
      }

      Vec3 vel3x = ServerMotion.velocity(player);
      if (target == null) {
         BlockHitResult b = Sable.clip(this.level(), new ClipContext(src, src.add(vel3x), Block.COLLIDER, Fluid.NONE, player));
         Vec3 end = b.getType() == Type.MISS ? src.add(vel3x) : b.getLocation();

         for (Entity t : this.level()
            .getEntities(player, player.getBoundingBox().expandTowards(vel3x).inflate(0.3), tx -> tx.isPickable() && !(tx instanceof WebRopeEntity))) {
            if ((!(t instanceof Player p) || !p.isCreative() && player.canHarmPlayer(p)) && t.getBoundingBox().inflate(0.3).clip(src, end).isPresent()) {
               target = t;
               break;
            }
         }
      }

      if (target != null) {
         double vel = vel3x.length();
         float damage = (float)vel * 3.0F - 1.0F;
         if (damage > 0.0F) {
            damage += 3.0F;
            ActiveHero hero = ActiveHero.of(player);
            if (hero != null) {
               damage = (float)HeroAttributes.impactDamage(player, hero, JSEntity.of(player), (double)damage);
            }

            double knockback = 0.75;
            if (target != player && target.hurt(player.damageSources().playerAttack(player), damage)) {
               target.setDeltaMovement(target.getDeltaMovement().add(vel3x.x * knockback, vel3x.y * knockback + 0.1, vel3x.z * knockback));
               target.hurtMarked = true;
               player.invulnerableTime = 20;
               player.fallDistance = 0.0F;
               Net.soundTrigger(player, "fiskheroes:web_swinging", "IMPACT");
            }
         }

         this.setDisconnected(true);
      }
   }

   private void applyMotion(Entity e, double px, double py, double pz, double x, double y, double z, float strafe, float forward) {
      double stiffness = 0.2;
      float speed = 1.0F;
      Vec3 v = this.restrictMotion(px, py, pz, x, y, z, stiffness);
      if (v != null) {
         Vec3 proxy;
         if (e == this) {
            this.endX = this.endX + v.x;
            this.endY = this.endY + v.y;
            this.endZ = this.endZ + v.z;
            this.endMotion = this.endMotion.add(v);
            proxy = this.endMotion;
         } else {
            Vec3 m = e.getDeltaMovement();
            float vel = (float)m.length();
            e.moveRelative(Math.min(vel, 2.0F * speed) / 12.0F * speed, new Vec3((double)strafe, 0.0, (double)forward));
            e.move(MoverType.SELF, v);
            e.setDeltaMovement(e.getDeltaMovement().add(v));
            proxy = e.getDeltaMovement();
         }

         Vec3 v1 = this.restrictMotion(px, py, pz, x + proxy.x, y + proxy.y, z + proxy.z, stiffness);
         if (v1 != null) {
            Vec3 add = v.subtract(v1);
            if (e == this) {
               this.endMotion = this.endMotion.add(add);
            } else {
               e.setDeltaMovement(e.getDeltaMovement().add(add));
            }

            proxy = proxy.add(add);
         }

         if (proxy.y >= 0.0 || v.y >= 0.0 || v1 != null && v.y - v1.y >= 0.0) {
            e.fallDistance = 0.0F;
         }
      }
   }

   private Vec3 restrictMotion(double px, double py, double pz, double x, double y, double z, double stiffness) {
      Entity s = this.getShooter();
      double dx = px - x;
      double dy = py - y;
      double dz = pz - z;
      double d = dx * dx + dy * dy + dz * dz;
      double rappel = s == null ? 0.0 : num(s, "fiskheroes:web_rappel_timer") * (double)s.getBbHeight();
      double dist = Math.max((double)this.getLength() - rappel, this.targetLength != -1.0F ? 0.0 : 1.0);
      return d > dist * dist ? new Vec3(dx, dy, dz).normalize().scale((Math.sqrt(d) - dist) * stiffness) : null;
   }

   public void remove(RemovalReason reason) {
      super.remove(reason);
      Entity s = this.getShooter();
      if (s != null && !this.level().isClientSide && num(s, "fiskheroes:web_rope_id") == (double)this.getId()) {
         DataStore.set(s, "fiskheroes:web_rope_id", -1);
      }
   }

   public void writeSpawnData(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.shooterId);
      buf.writeVarInt(this.animation == null ? -1 : this.animation.ordinal());
      buf.writeBoolean(this.isPullWeb);
      buf.writeFloat(this.pullRange);
      buf.writeFloat(this.shootYaw);
      buf.writeFloat(this.shootPitch);
      buf.writeBoolean(this.velocityInitialized);
   }

   public void readSpawnData(RegistryFriendlyByteBuf buf) {
      this.shooterId = buf.readVarInt();
      int a = buf.readVarInt();
      this.animation = a >= 0 && a < PlayerAnim.values().length ? PlayerAnim.values()[a] : null;
      this.isPullWeb = buf.readBoolean();
      this.pullRange = buf.readFloat();
      this.shootYaw = buf.readFloat();
      this.shootPitch = buf.readFloat();
      this.velocityInitialized = buf.readBoolean();
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public Vec3 endMotion() {
      return this.endMotion;
   }
}
