package com.hendrilillo.fiskcompat.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.compat.ShipAnchor;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.Tentacles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.joml.Vector3f;

public class TentacleEntity extends Entity implements IEntityWithComplexSpawn {
   public static final int STATE = 3;
   public static final int CHARGE = 1;
   public static final int LUNGE = 2;
   public static final int TYPE = 12;
   public static final int GRAB = 4;
   public static final int STRIKE = 8;
   private static final EntityDataAccessor<Byte> JAB = SynchedEntityData.defineId(TentacleEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Integer> HOOKED = SynchedEntityData.defineId(TentacleEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> ANCHOR_SIDE = SynchedEntityData.defineId(TentacleEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Vector3f> ANCHOR = SynchedEntityData.defineId(TentacleEntity.class, EntityDataSerializers.VECTOR3);
   private int casterId = -1;
   private int index;
   private LivingEntity caster;
   private ModifierEntry entry;
   private Vec3 idleOffset = Vec3.ZERO;
   private int[] zone = new int[]{0, 0, 0};
   private float reachRange = 8.0F;
   private float climbRange;
   private float climbTolerance = 4.0F;
   private int maxStrikeCharge = 20;
   private boolean breakGlass;
   private DamageProfile jabProfile;
   private DamageProfile strikeProfile;
   public Vec3 anchorDir = Vec3.ZERO;
   private BlockPos anchorBlock;
   private static final ShipAnchor SHIP = ShipAnchor.define(TentacleEntity.class);
   private int anchorCooldown;
   private boolean anchorSet;
   public int strikeCharge;
   private boolean strikeFinished;
   private double casterPrevX;
   private double casterPrevY;
   private double casterPrevZ;
   public float grabTimer;
   public float prevGrabTimer;
   public float strikeTimer;
   public float prevStrikeTimer;
   public float anchorTimer;
   public float prevAnchorTimer;

   public TentacleEntity(EntityType<? extends TentacleEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.noCulling = true;
   }

   public static TentacleEntity create(LivingEntity caster, ModifierEntry m, Vec3 offset, int i) {
      TentacleEntity t = new TentacleEntity((EntityType<? extends TentacleEntity>)ModEntities.TENTACLE.get(), caster.level());
      t.caster = caster;
      t.casterId = caster.getId();
      t.entry = m;
      t.idleOffset = offset;
      t.index = i;
      t.readModifier(m);
      Vec3 v = t.yawOffset(caster);
      t.moveTo(v.x, v.y, v.z, 0.0F, 0.0F);
      t.casterPrevX = caster.getX();
      t.casterPrevY = caster.getY();
      t.casterPrevZ = caster.getZ();
      return t;
   }

   private void readModifier(ModifierEntry m) {
      JsonObject c = m.obj("climbing");
      if (c != null) {
         this.climbRange = c.has("range") ? c.get("range").getAsFloat() : 3.0F;
         this.climbTolerance = c.has("tolerance") ? c.get("tolerance").getAsFloat() : 4.0F;
         JsonElement zones = c.get("anchorPointZones");
         if (zones != null && zones.isJsonArray() && this.index < zones.getAsJsonArray().size() && zones.getAsJsonArray().get(this.index).isJsonArray()) {
            for (JsonElement z : (JsonArray)zones.getAsJsonArray().get(this.index)) {
               String var6 = z.getAsString();
               switch (var6) {
                  case "RIGHT":
                     this.zone[0] = 1;
                     break;
                  case "LEFT":
                     this.zone[0] = -1;
                     break;
                  case "TOP":
                     this.zone[1] = 1;
                     break;
                  case "BOTTOM":
                     this.zone[1] = -1;
                     break;
                  case "FRONT":
                     this.zone[2] = 1;
                     break;
                  case "BACK":
                     this.zone[2] = -1;
               }
            }
         }
      }

      this.reachRange = (float)m.num("range", 8.0);
      this.breakGlass = m.bool("canBreakGlass", false);
      JsonObject jab = m.obj("damageProfile");
      this.jabProfile = DamageProfile.of(jab != null ? jab : Tentacles.defaultJab());
      JsonObject strike = m.obj("tentacleStrike");
      this.maxStrikeCharge = strike != null && strike.has("chargeTime") ? strike.get("chargeTime").getAsInt() : 20;
      this.strikeProfile = DamageProfile.of(strike != null && strike.has("damageProfile") ? strike.getAsJsonObject("damageProfile") : Tentacles.defaultStrike());
   }

   protected void defineSynchedData(Builder b) {
      b.define(JAB, (byte)0);
      b.define(HOOKED, -1);
      b.define(ANCHOR_SIDE, (byte)-1);
      b.define(ANCHOR, new Vector3f());
      SHIP.defineData(b);
   }

   public LivingEntity getCaster() {
      if (this.caster == null || this.caster.isRemoved()) {
         this.caster = this.level().getEntity(this.casterId) instanceof LivingEntity l ? l : null;
      }

      return this.caster;
   }

   public int getIndex() {
      return this.index;
   }

   public int getJabbing() {
      return (Byte)this.entityData.get(JAB);
   }

   public boolean isGrabbing() {
      return (this.getJabbing() & 12) == 4;
   }

   public boolean isStriking() {
      return (this.getJabbing() & 12) == 8;
   }

   public boolean isAvailable() {
      return this.anchorCooldown == 0 && this.getJabbing() == 0;
   }

   public Entity hooked() {
      int id = (Integer)this.entityData.get(HOOKED);
      return id < 0 ? null : this.level().getEntity(id);
   }

   public Vec3 anchorPoint() {
      if ((Byte)this.entityData.get(ANCHOR_SIDE) < 0) {
         return null;
      } else {
         Vector3f v = (Vector3f)this.entityData.get(ANCHOR);
         return new Vec3((double)v.x, (double)v.y, (double)v.z);
      }
   }

   public boolean isAnchored() {
      return this.anchorPoint() != null && (this.level().isClientSide || this.anchorCooldown == 0);
   }

   public float grabTimer(float pt) {
      return Mth.lerp(pt, this.prevGrabTimer, this.grabTimer);
   }

   public float strikeTimer(float pt) {
      return Mth.lerp(pt, this.prevStrikeTimer, this.strikeTimer);
   }

   public float anchorTimer(float pt) {
      return Mth.lerp(pt, this.prevAnchorTimer, this.anchorTimer);
   }

   private void sound(String trigger) {
      LivingEntity c = this.getCaster();
      if (c != null && !this.level().isClientSide) {
         Net.soundTrigger(c, "fiskheroes:tentacles", trigger);
      }
   }

   public void hook(Entity e) {
      LivingEntity c = this.getCaster();
      Entity prev = this.hooked();
      if (e != null && c != null) {
         Tentacles.forEach(c, t -> t != this && t.hooked() != e, t -> t.entityData.set(HOOKED, -1));
         float range = this.reachRange * scale(c);
         DataStore.set(c, "fiskheroes:grab_distance", Math.max(c.distanceTo(e) - 2.0F, 0.0F) / range);
         DataStore.set(e, "fiskheroes:grabbed_by", c.getId());
         DataStore.set(c, "fiskheroes:grab_id", e.getId());
         this.setJabbing(4);
      } else {
         if (c != null && prev != null && Tentacles.count(c, t -> t != this && t.hooked() == prev) == 0) {
            DataStore.set(c, "fiskheroes:grab_id", -1);
            DataStore.set(prev, "fiskheroes:grabbed_by", -1);
         }

         this.setJabbing(0);
      }

      this.entityData.set(HOOKED, e == null ? -1 : e.getId());
      if (e != null || prev != null) {
         this.sound(e != null ? "GRAB" : "RELEASE");
      }
   }

   private static float scale(Entity e) {
      if (DataStore.get(e, "fiskheroes:scale") instanceof Number n && n.floatValue() > 0.0F) {
         return n.floatValue();
      }

      return 1.0F;
   }

   private Vec3 yawOffset(LivingEntity c) {
      Vec3 o = this.idleOffset.yRot(-c.getYRot() * (float) (Math.PI / 180.0));
      return new Vec3(c.getX() + o.x, c.getEyeY() + o.y, c.getZ() + o.z);
   }

   private static Vec3 offsetCoords(LivingEntity c, double x, double y, double z) {
      Vec3 o = new Vec3(x, y, z).xRot(-c.getXRot() * (float) (Math.PI / 180.0)).yRot(-c.getYRot() * (float) (Math.PI / 180.0));
      return new Vec3(c.getX() + o.x, c.getEyeY() + o.y, c.getZ() + o.z);
   }

   public boolean isPickable() {
      return this.getJabbing() > 0;
   }

   public boolean hurt(DamageSource source, float amount) {
      LivingEntity c = this.getCaster();
      if (!this.level().isClientSide && source.getEntity() != null && c != null && source.getEntity() != c && this.isPickable()) {
         if (this.hooked() != null) {
            this.hook(null);
         }

         this.setJabbing(0);
         return c.hurt(source, amount / 2.0F);
      } else {
         return false;
      }
   }

   public boolean fireImmune() {
      return true;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public void tick() {
      this.xo = this.getX();
      this.yo = this.getY();
      this.zo = this.getZ();
      super.tick();
      this.prevGrabTimer = this.grabTimer;
      this.prevStrikeTimer = this.strikeTimer;
      this.prevAnchorTimer = this.anchorTimer;
      LivingEntity c = this.getCaster();
      if (c != null && c.isAlive()) {
         this.update(c);
         if (!this.level().isClientSide) {
            Vec3 motion = this.getDeltaMovement();
            if ((this.getJabbing() & 3) == 2) {
               this.lunge(c, motion);
            }

            if (this.isAlive()) {
               double drag = this.isInWater() ? 0.8 : 0.99;
               this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
               this.setDeltaMovement(motion.scale(drag));
            }
         }
      } else {
         if (!this.level().isClientSide && this.tickCount > 2) {
            this.discard();
         }
      }
   }

   private void update(LivingEntity c) {
      boolean server = !this.level().isClientSide;
      if (!server || c.level() == this.level() && !(this.distanceToSqr(c) > 4096.0)) {
         Entity hooked = this.hooked();
         if (server
            && hooked != null
            && (!hooked.isAlive() || !this.canImpact(hooked) || this.distanceToSqr(hooked) > (double)((this.reachRange + 32.0F) * (this.reachRange + 32.0F)))) {
            this.hook(null);
            hooked = null;
         }

         if (this.anchorCooldown > 0 && --this.anchorCooldown == 0 && this.anchorSet) {
            this.sound("ANCHOR");
            this.anchorSet = false;
         }

         Vec3 v;
         boolean var10000;
         label205: {
            v = this.yawOffset(c);
            if (DataStore.get(c, "fiskheroes:tentacles_retracting") instanceof Boolean b && b) {
               var10000 = true;
               break label205;
            }

            var10000 = false;
         }

         boolean extended = !var10000;
         boolean lift = this.climbRange > 0.0F && DataStore.get(c, "fiskheroes:tentacle_lift") instanceof Boolean b && b;
         if (this.level().isClientSide) {
            label191: {
               if (DataStore.get(c, "fiskheroes:tentacle_lift") instanceof Boolean bx && bx) {
                  var10000 = true;
                  break label191;
               }

               var10000 = false;
            }

            lift = var10000;
         }

         int jab = this.getJabbing();
         boolean available = this.level().isClientSide ? jab == 0 : this.isAvailable();
         if (!extended || (!lift || !available) && hooked == null && (jab & 12) <= 0) {
            this.grabTimer -= 0.33333334F;
         } else {
            this.grabTimer += 0.33333334F;
         }

         if (extended && this.strikeCharge >= this.maxStrikeCharge) {
            this.strikeTimer += 0.33333334F;
         } else {
            this.strikeTimer -= 0.33333334F;
         }

         Vec3 anchor = this.anchorPoint();
         if (extended && lift && anchor != null && available) {
            this.anchorTimer += 0.2F;
         } else {
            this.anchorTimer -= 0.2F;
         }

         if (!this.isStriking()) {
            this.strikeCharge = 0;
         } else if ((jab & 3) == 1 && ++this.strikeCharge == this.maxStrikeCharge) {
            this.sound("STRIKE_CHARGED");
         }

         if (jab == 0 && lift) {
            if (server) {
               this.followShip();
               if (anchor != null && this.anchorBlock != null && this.level().getBlockState(this.anchorBlock).isAir()) {
                  this.setAnchor(null);
               }

               Vec3 src = c.getBoundingBox().getCenter();
               float f = this.climbTolerance * this.climbTolerance;
               float f1 = 6.0F;
               src = src.add(
                  (c.getX() - this.casterPrevX) * (double)f1, (c.getY() - this.casterPrevY) * (double)f1 / 2.0, (c.getZ() - this.casterPrevZ) * (double)f1
               );
               anchor = this.anchorPoint();
               if (anchor == null
                  || this.isAnchored() && anchor.distanceToSqr(src) > (double)f && anchor.distanceToSqr(c.getBoundingBox().getCenter()) > (double)f) {
                  this.setAnchor(this.findAnchorPoint(c, src, this.climbRange));
               }

               anchor = this.anchorPoint();
            }

            if (anchor != null && this.isAnchored()) {
               v = anchor;
            }
         } else if (jab > 0) {
            this.anchorCooldown = 15;
            if (hooked != null) {
               Vec3 o = new Vec3(0.0, 0.0, (double)(-(Math.min(hooked.getBbWidth(), hooked.getBbHeight()) + this.getBbWidth()) / 2.0F))
                  .xRot(-c.getXRot() * (float) (Math.PI / 180.0))
                  .yRot(-c.getYRot() * (float) (Math.PI / 180.0));
               v = new Vec3(hooked.getX() + o.x, hooked.getY() + (double)((hooked.getBbHeight() - this.getBbHeight()) / 2.0F) + o.y, hooked.getZ() + o.z);
            } else {
               if (this.isStriking()) {
                  v = offsetCoords(c, 0.5 * (double)(this.idleOffset.x > 0.0 ? 1 : -1), 0.0, 0.5);
               }

               if (server) {
                  this.setAnchor(null);
                  if ((jab & 3) == 2) {
                     double range = (double)(this.reachRange * scale(c));
                     if (c.getBoundingBox().getCenter().distanceToSqr(this.position()) > range * range) {
                        jab = this.setJabbing(0);
                     }
                  } else if (!this.isStriking() && v.distanceToSqr(this.position()) < 1.0) {
                     jab = this.setJabbing(2 | jab & 12);
                  }
               }
            }
         }

         if (server && (jab & 3) != 2) {
            Vec3 m = this.getDeltaMovement().scale(0.4);
            this.setDeltaMovement(m.add(v.subtract(this.position()).scale(0.2)));
         }

         int side = (Byte)this.entityData.get(ANCHOR_SIDE);
         if (side >= 0) {
            Direction d = Direction.from3DDataValue(side);
            float f = 0.2F;
            Vec3 n = new Vec3((double)(-d.getStepX()), (double)(-d.getStepY()), (double)(-d.getStepZ()));
            Vec3 plot = SHIP.get(this.entityData);
            if (plot != null) {
               n = Sable.normalToWorld(this.level(), plot, n);
            }

            this.anchorDir = this.anchorDir.add(n.subtract(this.anchorDir).scale((double)f));
         }

         if (this.strikeFinished) {
            this.setJabbing(10);
            this.strikeFinished = false;
         }

         this.grabTimer = Mth.clamp(this.grabTimer, 0.0F, 1.0F);
         this.strikeTimer = Mth.clamp(this.strikeTimer, 0.0F, 1.0F);
         this.anchorTimer = Mth.clamp(this.anchorTimer, 0.0F, 1.0F);
         this.casterPrevX = c.getX();
         this.casterPrevY = c.getY();
         this.casterPrevZ = c.getZ();
      } else {
         Tentacles.remove(c);
         this.discard();
      }
   }

   private void lunge(LivingEntity c, Vec3 motion) {
      Vec3 src = this.position();
      Vec3 dst = src.add(motion);
      BlockHitResult bh = this.level().clip(new ClipContext(src, dst, Block.COLLIDER, Fluid.NONE, this));
      HitResult hit = bh.getType() == Type.MISS ? null : bh;
      if (hit != null) {
         dst = Sable.toWorld(this.level(), hit.getLocation());
      }

      float f = this.isGrabbing() ? 0.6F : 0.3F;
      Entity best = null;
      double bestD = 0.0;

      for (Entity e : this.level().getEntities(this, this.getBoundingBox().expandTowards(motion).inflate(1.0), t -> t != c && this.canImpact(t))) {
         Optional<Vec3> h = e.getBoundingBox().inflate((double)f).clip(src, dst);
         if (!h.isEmpty()) {
            double d = src.distanceTo(h.get());
            if (best == null || d < bestD) {
               best = e;
               bestD = d;
            }
         }
      }

      if (best != null) {
         hit = new EntityHitResult(best);
      }

      if (hit != null) {
         this.onImpact(c, hit);
      }
   }

   public boolean canImpact(Entity e) {
      if (e instanceof TentacleEntity) {
         return false;
      } else if (this.isGrabbing()) {
         return scale(e) < 0.25F
            ? false
            : e.isAlive()
               && !e.isSpectator()
               && (!(e instanceof Player p) || !p.isCreative())
               && (e instanceof LivingEntity || e instanceof ItemEntity || e.isPickable());
      } else {
         return e.isPickable();
      }
   }

   private void onImpact(LivingEntity c, HitResult hit) {
      int type = this.getJabbing() & 12;
      if (hit instanceof BlockHitResult bh) {
         BlockPos pos = bh.getBlockPos();
         BlockState state = this.level().getBlockState(pos);
         boolean flag = true;
         Vec3 loc = bh.getLocation();
         if (Sable.inPlot(this.level(), loc)) {
            Vec3 push = this.getDeltaMovement();
            if (type == 4) {
               push = c.getBoundingBox().getCenter().subtract(Sable.toWorld(this.level(), loc)).normalize().scale(1.5);
            } else if (type == 8) {
               push = push.scale(4.0);
            }

            Sable.impulse(this.level(), loc, push.scale(15.0));
         }

         if (type != 4) {
            if (this.breakGlass && state.getSoundType() == SoundType.GLASS && this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
               this.level().destroyBlock(pos, true, c);
            }
         } else if (c instanceof ServerPlayer sp) {
            state.useWithoutItem(this.level(), sp, bh);
            this.setJabbing(0);
            flag = false;
         }

         if (flag && state.getCollisionShape(this.level(), pos).isEmpty()) {
            return;
         }
      }

      this.sound(type == 8 ? "STRIKE_IMPACT" : (type == 4 ? "GRAB_IMPACT" : "JAB_IMPACT"));
      if (hit instanceof EntityHitResult eh) {
         if (type == 4) {
            this.hook(eh.getEntity());
            return;
         }

         DamageProfile profile = this.jabProfile;
         float mult = 1.0F;
         if (type == 8) {
            mult = Math.min((float)this.strikeCharge / (float)this.maxStrikeCharge, 1.0F);
            mult *= mult;
            profile = this.strikeProfile;
         }

         profile.apply(eh.getEntity(), c, mult);
      }

      this.setJabbing(0);
   }

   public void startJab(int type) {
      if (!this.level().isClientSide && this.getJabbing() == 0) {
         LivingEntity c = this.getCaster();
         if (type != 8 || c == null || Tentacles.count(c, TentacleEntity::isStriking) <= 0) {
            this.setJabbing(1 | type);
         }
      }
   }

   public void finishStrike() {
      if (!this.level().isClientSide) {
         this.strikeFinished = true;
      }
   }

   public int setJabbing(int i) {
      if ((i & 3) == 2) {
         LivingEntity c = this.getCaster();
         if (c == null) {
            return this.getJabbing();
         }

         this.sound((i & 12) == 8 ? "STRIKE_START" : ((i & 12) == 4 ? "GRAB_START" : "JAB_START"));
         float f = 2.0F;
         double range = (double)(this.reachRange * scale(c));
         Vec3 eye = c.getEyePosition();
         Vec3 end = eye.add(c.getLookAngle().scale(range));
         Vec3 v = end;
         BlockHitResult bh = this.level().clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, c));
         if (bh.getType() != Type.MISS) {
            v = Sable.toWorld(this.level(), bh.getLocation());
         }

         for (Entity e : this.level()
            .getEntities(c, c.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0), t -> t.isPickable() && !(t instanceof TentacleEntity))) {
            Optional<Vec3> h = e.getBoundingBox().inflate((double)e.getPickRadius()).clip(eye, v);
            if (h.isPresent()) {
               v = h.get();
            }
         }

         if ((i & 12) == 8) {
            f = Math.min((float)this.strikeCharge / (float)this.maxStrikeCharge, 1.0F);
            f *= f;
            if (f <= 0.3F) {
               return this.setJabbing(0);
            }

            f = 1.5F + f * 2.0F;
         }

         this.setDeltaMovement(v.subtract(this.position()).normalize().scale((double)f));
      }

      this.entityData.set(JAB, (byte)i);
      return i;
   }

   private void followShip() {
      Vec3 plot = SHIP.get(this.entityData);
      if (plot != null) {
         if (!Sable.alive(this.level(), plot)) {
            this.setAnchor(null);
         } else {
            Vec3 w = Sable.toWorld(this.level(), plot);
            Vector3f cur = (Vector3f)this.entityData.get(ANCHOR);
            if (w.distanceToSqr((double)cur.x, (double)cur.y, (double)cur.z) > 1.0E-6) {
               this.entityData.set(ANCHOR, new Vector3f((float)w.x, (float)w.y, (float)w.z));
            }

            LivingEntity c = this.getCaster();
            if (c != null && !c.onGround() && this.isAnchored()) {
               int n = Math.max(Tentacles.count(c, TentacleEntity::isAnchored), 1);
               Sable.impulse(this.level(), plot, new Vec3(0.0, -2.4000000000000004 / (double)n, 0.0));
            }
         }
      }
   }

   private void setAnchor(BlockHitResult hit) {
      Vec3 v = hit == null ? null : hit.getLocation();
      Vec3 plot = null;
      if (v != null && Sable.inPlot(this.level(), v)) {
         plot = v;
         v = Sable.toWorld(this.level(), v);
      }

      int side = hit == null ? -1 : hit.getDirection().get3DDataValue();
      Vec3 cur = this.anchorPoint();
      if (side != (Byte)this.entityData.get(ANCHOR_SIDE) || (v == null ? cur != null : !v.equals(cur))) {
         if (cur != null) {
            this.anchorCooldown = 3;
         }

         this.anchorBlock = hit == null ? null : hit.getBlockPos();
         SHIP.set(this.entityData, plot);
         this.entityData.set(ANCHOR, v == null ? new Vector3f() : new Vector3f((float)v.x, (float)v.y, (float)v.z));
         this.entityData.set(ANCHOR_SIDE, (byte)side);
         this.anchorSet = v != null;
         if (v == null || this.anchorCooldown == 0) {
            this.sound(v == null ? "UNANCHOR" : "ANCHOR");
         }
      }
   }

   private BlockHitResult findAnchorPoint(LivingEntity c, Vec3 src, float radius) {
      List<BlockHitResult> list = new ArrayList<>();
      int r = Mth.floor(radius);
      this.scanAnchors(list, src, r);

      for (Vec3 local : Sable.plotPointsNear(this.level(), new AABB(src, src).inflate((double)(radius + 1.0F)), src)) {
         this.scanAnchors(list, local, r);
      }

      if (list.isEmpty()) {
         return null;
      } else {
         Vec3 p = new Vec3((double)((float)this.zone[0] * radius), (double)((float)this.zone[1] * radius), (double)((float)this.zone[2] * radius))
            .yRot(-c.getYRot() * (float) (Math.PI / 180.0))
            .add(src);
         list.sort(Comparator.comparingDouble(t -> Sable.toWorld(this.level(), t.getLocation()).distanceToSqr(p)));
         return list.get(Mth.floor((float)this.random.nextInt(list.size()) * this.random.nextFloat() * this.random.nextFloat() * this.random.nextFloat()));
      }
   }

   private void scanAnchors(List<BlockHitResult> list, Vec3 src, int r) {
      int x = Mth.floor(src.x);
      int y = Mth.floor(src.y);
      int z = Mth.floor(src.z);

      for (int i = -r; i <= r; i++) {
         for (int j = -r; j <= r; j++) {
            for (int k = -r; k <= r; k++) {
               BlockPos pos = new BlockPos(x + i, y + j, z + k);
               if (!this.level().getBlockState(pos).isAir()) {
                  BlockHitResult hit = this.level().clip(new ClipContext(src, Vec3.atCenterOf(pos), Block.COLLIDER, Fluid.NONE, this));
                  if (hit.getType() == Type.BLOCK) {
                     list.add(hit);
                  }
               }
            }
         }
      }
   }

   public void remove(RemovalReason reason) {
      LivingEntity c = this.getCaster();
      Entity h = this.hooked();
      if (!this.level().isClientSide && c != null && h != null && h.getId() == (DataStore.get(c, "fiskheroes:grab_id") instanceof Number n ? n.intValue() : -1)
         )
       {
         DataStore.set(c, "fiskheroes:grab_id", -1);
         DataStore.set(h, "fiskheroes:grabbed_by", -1);
      }

      super.remove(reason);
   }

   public void writeSpawnData(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.casterId);
      buf.writeByte(this.index);
      buf.writeFloat((float)this.idleOffset.x);
      buf.writeFloat((float)this.idleOffset.y);
      buf.writeFloat((float)this.idleOffset.z);
      buf.writeFloat(this.climbRange);
      buf.writeShort(this.maxStrikeCharge);
   }

   public void readSpawnData(RegistryFriendlyByteBuf buf) {
      this.casterId = buf.readVarInt();
      this.index = buf.readByte();
      this.idleOffset = new Vec3((double)buf.readFloat(), (double)buf.readFloat(), (double)buf.readFloat());
      this.climbRange = buf.readFloat();
      this.maxStrikeCharge = buf.readShort();
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }
}
