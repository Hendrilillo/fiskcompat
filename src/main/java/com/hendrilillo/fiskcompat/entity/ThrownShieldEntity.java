package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class ThrownShieldEntity extends Projectile {
   private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(ThrownShieldEntity.class, EntityDataSerializers.ITEM_STACK);
   private static final EntityDataAccessor<Boolean> RETURN = SynchedEntityData.defineId(ThrownShieldEntity.class, EntityDataSerializers.BOOLEAN);
   private boolean griefing;
   private int age;
   public float spinTime;
   public float prevSpinTime;

   public ThrownShieldEntity(EntityType<? extends ThrownShieldEntity> type, Level level) {
      super(type, level);
   }

   public ThrownShieldEntity(Level level, LivingEntity thrower, ItemStack stack, boolean griefing) {
      this((EntityType<? extends ThrownShieldEntity>)ModEntities.THROWN_SHIELD.get(), level);
      this.setOwner(thrower);
      this.griefing = griefing;
      this.setShieldItem(stack);
      this.setPos(thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ());
      this.shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0.0F, 2.5F, 1.0F);
      Vec3 m = thrower.getDeltaMovement();
      this.setDeltaMovement(this.getDeltaMovement().add(m.x / 2.0, m.y / 2.0, m.z / 2.0));
   }

   protected void defineSynchedData(Builder b) {
      b.define(ITEM, ItemStack.EMPTY);
      b.define(RETURN, false);
   }

   public ItemStack getShieldItem() {
      return (ItemStack)this.entityData.get(ITEM);
   }

   public void setShieldItem(ItemStack s) {
      this.entityData.set(ITEM, s == null ? ItemStack.EMPTY : s);
   }

   public boolean shouldReturn() {
      return (Boolean)this.entityData.get(RETURN);
   }

   private boolean electromagnetic() {
      return Weapons.isElectromagnetic(this.getShieldItem());
   }

   public void tick() {
      Entity owner = this.getOwner();
      if (this.level().isClientSide || owner != null && owner.isAlive()) {
         this.age++;
         super.tick();
         Vec3 m = this.getDeltaMovement();
         double speed = m.length();
         if (this.shouldReturn() && owner instanceof Player p) {
            double dist = (double)this.distanceTo(p);
            if (this.electromagnetic() && this.age > 50) {
               Vec3 to = new Vec3(p.getX() - this.getX(), p.getBoundingBox().minY - this.getY() + (double)p.getBbHeight() * 0.6, p.getZ() - this.getZ())
                  .normalize();
               double v = 0.2 + (double)this.age / 15.0;
               m = to.scale(v);
               this.setDeltaMovement(m);
               this.noPhysics = true;
               speed = m.length();
            }

            if (!this.level().isClientSide && dist <= Mth.clamp(speed * 3.0, 1.0, 5.0)) {
               this.giveBack(p);
               this.discard();
               return;
            }
         }

         this.prevSpinTime = this.spinTime;
         if (this.spinTime == 0.0F) {
            this.prevSpinTime = this.spinTime = this.random.nextFloat() * 100.0F;
         }

         this.spinTime += (float)speed;
         Vec3 pos = this.position();
         Vec3 next = pos.add(m);
         HitResult hit = Sable.clip(this.level(), new ClipContext(pos, next, Block.COLLIDER, Fluid.NONE, this));
         if (hit.getType() != Type.MISS) {
            next = hit.getLocation();
         }

         EntityHitResult eh = ProjectileUtil.getEntityHitResult(
            this.level(),
            this,
            pos,
            next,
            this.getBoundingBox().expandTowards(m).inflate(1.0),
            e -> e.isPickable() && !e.isSpectator() && (e != owner || this.age >= 5)
         );
         if (eh != null) {
            hit = eh;
         }

         if (hit.getType() != Type.MISS && !this.noPhysics) {
            this.impact(hit);
         } else if (hit.getType() == Type.ENTITY) {
            this.impact(hit);
         }

         if (!this.isRemoved()) {
            m = this.getDeltaMovement();
            double h = m.horizontalDistance();
            float yaw = (float)(Mth.atan2(m.x, m.z) * 180.0F / (float)Math.PI);
            float pitch = (float)(Mth.atan2(m.y, h) * 180.0F / (float)Math.PI);
            this.setYRot(lerpRotation(this.yRotO, yaw));
            this.setXRot(lerpRotation(this.xRotO, pitch));
            this.setPos(this.getX() + m.x, this.getY() + m.y, this.getZ() + m.z);
            float drag = 0.99F;
            if (this.isInWater()) {
               for (int i = 0; i < 4; i++) {
                  this.level().addParticle(ParticleTypes.BUBBLE, this.getX() - m.x * 0.25, this.getY() - m.y * 0.25, this.getZ() - m.z * 0.25, m.x, m.y, m.z);
               }

               drag = 0.8F;
            }

            m = m.scale((double)drag);
            if (!this.noPhysics) {
               m = m.subtract(0.0, 0.03, 0.0);
            }

            this.setDeltaMovement(m);
         }
      } else {
         this.dropAndDiscard();
      }
   }

   private void impact(HitResult hit) {
      Entity owner = this.getOwner();
      if (hit instanceof BlockHitResult bh) {
         BlockPos bp;
         BlockState state;
         boolean var10000;
         label130: {
            bp = bh.getBlockPos();
            state = this.level().getBlockState(bp);
            if (this.level() instanceof ServerLevel sl && sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
               var10000 = true;
               break label130;
            }

            var10000 = false;
         }

         boolean rules = var10000;
         if (isGlass(state)) {
            if (!this.level().isClientSide && this.griefing && rules && state.getDestroySpeed(this.level(), bp) >= 0.0F) {
               this.breakGlass(bp, bh.getDirection());
            }
         } else if (state.getCollisionShape(this.level(), bp).isEmpty()) {
            if (!this.level().isClientSide && this.griefing && rules && (state.is(Blocks.VINE) || state.is(BlockTags.REPLACEABLE_BY_TREES))) {
               this.level().destroyBlock(bp, true);
            }

            return;
         }
      }

      EntityHitResult eh = hit instanceof EntityHitResult e ? e : null;
      if (owner != null && (eh == null || eh.getEntity() != owner)) {
         float speed = (float)this.getDeltaMovement().length();
         if (eh != null) {
            Entity target = eh.getEntity();
            ItemStack stack = this.getShieldItem();
            float dmg = 7.0F;
            DamageSource src = this.damageSources().thrown(this, owner);
            if (this.level() instanceof ServerLevel sl) {
               dmg = EnchantmentHelper.modifyDamage(sl, stack, target, src, dmg);
            }

            dmg *= 1.5F;
            if (target.hurt(src, Mth.clamp(dmg * speed, 0.0F, dmg))) {
               int fire = this.level()
                  .registryAccess()
                  .lookup(Registries.ENCHANTMENT)
                  .flatMap(r -> r.get(Enchantments.FIRE_ASPECT))
                  .map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack))
                  .orElse(0);
               if (fire > 0) {
                  target.igniteForSeconds((float)(fire * 2));
               }

               if (!this.level().isClientSide && owner instanceof LivingEntity le && !stack.isEmpty()) {
                  ItemStack copy = stack.copy();
                  copy.hurtAndBreak(1, (ServerLevel)this.level(), le, i -> {
                  });
                  this.setShieldItem(copy.isEmpty() ? ItemStack.EMPTY : copy);
               }
            }

            Vec3 back = centerOf(owner).subtract(centerOf(target)).scale((double)speed * 0.75 / 10.0);
            this.setDeltaMovement(back.x, back.y + 0.175, back.z);
         } else if (hit instanceof BlockHitResult bh) {
            BlockPos at = BlockPos.containing(this.getX(), this.getEyeY(), this.getZ());
            if (speed < 0.75F && this.electromagnetic() && this.age < 50) {
               this.age = 50;
            } else if (!this.level().isEmptyBlock(at) && this.level().getBlockState(at).isSolidRender(this.level(), at)) {
               if (this.electromagnetic()) {
                  if (this.age < 50) {
                     this.age = 50;
                  }
               } else if (!this.level().isClientSide) {
                  this.dropAndDiscard();
               }
            } else if (speed > 0.5F) {
               Direction side = bh.getDirection();
               BlockPos bpx = bh.getBlockPos();
               BlockState statex = this.level().getBlockState(bpx);
               if (!statex.isAir()) {
                  statex.entityInside(this.level(), bpx, this);
               }

               Sable.impulseAt(this.level(), bpx, bh.getLocation(), this.getDeltaMovement().scale(2.0));
               if (!statex.getCollisionShape(this.level(), bpx).isEmpty() && this.level().isEmptyBlock(bpx.relative(side))) {
                  Vec3 m = this.getDeltaMovement();
                  this.setDeltaMovement(
                     m.x * (double)(1 - Math.abs(side.getStepX()) * 2) * 0.75,
                     m.y * (double)(1 - Math.abs(side.getStepY()) * 2) * 0.75,
                     m.z * (double)(1 - Math.abs(side.getStepZ()) * 2) * 0.75
                  );
               }
            } else if (this.electromagnetic()) {
               if (this.age < 50) {
                  this.age = 50;
               }
            } else if (!this.level().isClientSide) {
               this.dropAndDiscard();
            }
         }
      }

      if (!this.level().isClientSide) {
         this.level()
            .playSound(
               null, this.getX(), this.getY(), this.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.0F + (this.random.nextFloat() - 0.5F) * 0.2F
            );
         this.entityData.set(RETURN, true);
      }
   }

   private static boolean isGlass(BlockState s) {
      return s.is(net.neoforged.neoforge.common.Tags.Blocks.GLASS_BLOCKS) || s.is(net.neoforged.neoforge.common.Tags.Blocks.GLASS_PANES);
   }

   private void breakGlass(BlockPos center, Direction face) {
      for (int a = -1; a <= 1; a++) {
         for (int b = -1; b <= 1; b++) {
            BlockPos p = switch (face.getAxis()) {
               case X -> center.offset(0, a, b);
               case Y -> center.offset(a, 0, b);
               case Z -> center.offset(a, b, 0);
               default -> throw new MatchException(null, null);
            };
            BlockState s = this.level().getBlockState(p);
            if (isGlass(s) && s.getDestroySpeed(this.level(), p) >= 0.0F) {
               this.level().destroyBlock(p, true);
            }
         }
      }
   }

   private static Vec3 centerOf(Entity e) {
      return e.getBoundingBox().getCenter();
   }

   private void giveBack(Player p) {
      ItemStack s = this.getShieldItem();
      if (!s.isEmpty()) {
         if (p.getMainHandItem().isEmpty()) {
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
         } else if (!p.getInventory().add(s)) {
            return;
         }

         this.setShieldItem(ItemStack.EMPTY);
      }
   }

   private void dropAndDiscard() {
      ItemStack s = this.getShieldItem();
      if (!s.isEmpty() && this.getOwner() instanceof Player p && p.isAlive() && this.distanceTo(p) <= 5.0F) {
         this.giveBack(p);
      }

      s = this.getShieldItem();
      if (!s.isEmpty()) {
         this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), s));
         this.setShieldItem(ItemStack.EMPTY);
      }

      this.discard();
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      if (!this.getShieldItem().isEmpty()) {
         tag.put("Item", this.getShieldItem().save(this.registryAccess()));
      }

      tag.putBoolean("Return", this.shouldReturn());
      tag.putBoolean("Griefing", this.griefing);
      tag.putInt("Age", this.age);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.setShieldItem(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("Item")));
      this.entityData.set(RETURN, tag.getBoolean("Return"));
      this.griefing = tag.getBoolean("Griefing");
      this.age = tag.getInt("Age");
   }

   public boolean shouldRenderAtSqrDistance(double d) {
      return d < 16384.0;
   }
}
