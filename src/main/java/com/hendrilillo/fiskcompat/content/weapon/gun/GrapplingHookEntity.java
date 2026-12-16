package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.compat.ShipAnchor;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class GrapplingHookEntity extends ThrowableProjectile {
   private static final EntityDataAccessor<Integer> HOOKED = SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.INT);
   private static final ShipAnchor SHIP = ShipAnchor.define(GrapplingHookEntity.class);
   private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.BOOLEAN);

   public GrapplingHookEntity(EntityType<? extends GrapplingHookEntity> type, Level level) {
      super(type, level);
   }

   public static GrapplingHookEntity shoot(LivingEntity owner) {
      GrapplingHookEntity h = new GrapplingHookEntity((EntityType<? extends GrapplingHookEntity>)FiskContent.GRAPPLING_HOOK.get(), owner.level());
      h.setOwner(owner);
      h.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
      h.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0.0F, 4.0F, 0.5F);
      return h;
   }

   protected void defineSynchedData(Builder b) {
      b.define(HOOKED, -1);
      b.define(STUCK, false);
      SHIP.defineData(b);
   }

   protected double getDefaultGravity() {
      return 0.02;
   }

   public Entity hooked() {
      int id = (Integer)this.entityData.get(HOOKED);
      return id < 0 ? null : this.level().getEntity(id);
   }

   public boolean stuck() {
      return (Boolean)this.entityData.get(STUCK);
   }

   public void tick() {
      if (!this.stuck() && this.hooked() == null) {
         super.tick();
         if (this.tickCount > 40) {
            this.discard();
         }
      } else {
         Entity h = this.hooked();
         this.xo = this.getX();
         this.yo = this.getY();
         this.zo = this.getZ();
         if (h != null) {
            this.setPos(h.getX(), h.getY() + (double)(h.getBbHeight() / 2.0F), h.getZ());
         }

         Vec3 plot = SHIP.get(this.entityData);
         if (plot != null) {
            if (!Sable.alive(this.level(), plot)) {
               if (!this.level().isClientSide) {
                  this.discard();
               }

               return;
            }

            this.setPos(Sable.toWorld(this.level(), plot));
         }

         this.setDeltaMovement(Vec3.ZERO);
      }

      if (!this.level().isClientSide) {
         if (this.getOwner() instanceof Player p && p.isAlive() && p.level() == this.level() && this.valid(p)) {
            this.pull(p);
            return;
         }

         this.discard();
      }
   }

   private boolean valid(Player p) {
      return p.getMainHandItem().is((Item)FiskContent.GRAPPLING_GUN.get())
         && ActiveHero.hasPermission(p, "USE_GRAPPLING_GUN")
         && (!(DataStore.get(p, "fiskheroes:gliding") instanceof Boolean g) || !g)
         && (!p.swinging || p.swingTime > 1)
         && this.distanceTo(p) < 64.0F;
   }

   private void pull(Player p) {
      Entity h = this.hooked();
      if (this.stuck() || h != null) {
         Vec3 dir = this.position().subtract(p.position()).normalize();
         Entity target = (Entity)(h != null ? h : p);
         double k = 0.35 * (h != null ? -0.7 : 1.0) * (double)Math.min(this.distanceTo(p) / 4.0F, 1.0F);
         Vec3 m = target.getDeltaMovement().scale(0.9).add(dir.scale(k));
         target.setDeltaMovement(m);
         target.hurtMarked = true;
         if (h == null) {
            Sable.impulse(this.level(), SHIP.get(this.entityData), dir.scale(-k * 20.0 * 1.5));
         }

         if (m.y >= 0.0 || dir.y >= 0.0) {
            target.fallDistance = 0.0F;
         }
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (!this.level().isClientSide) {
         Vec3 loc = hit.getLocation();
         if (Sable.inPlot(this.level(), loc)) {
            SHIP.set(this.entityData, loc);
            loc = Sable.toWorld(this.level(), loc);
         }

         this.setPos(loc);
         this.entityData.set(STUCK, true);
         this.playSound(SoundEvents.CHAIN_PLACE, 1.0F, 1.2F);
      }
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (!this.level().isClientSide && hit.getEntity() != this.getOwner()) {
         this.entityData.set(HOOKED, hit.getEntity().getId());
         this.playSound(SoundEvents.CHAIN_HIT, 1.0F, 1.2F);
      }
   }

   protected boolean canHitEntity(Entity e) {
      return super.canHitEntity(e) && !(e instanceof GrapplingHookEntity);
   }
}
